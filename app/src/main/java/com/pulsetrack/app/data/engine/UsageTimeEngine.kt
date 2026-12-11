package com.pulsetrack.app.data.engine

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import com.pulsetrack.app.data.model.DailyScreenTimeSummary
import com.pulsetrack.app.data.model.TimelineBlock
import com.pulsetrack.app.util.Formatters
import com.pulsetrack.app.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class UsageTimeEngine(private val context: Context) {

    private val appNameCache = ConcurrentHashMap<String, String>()
    private val appIconCache = ConcurrentHashMap<String, Drawable?>()

    private val ignoredPackages: Set<String> by lazy {
        val pm = context.packageManager
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(homeIntent, 0)
        }.mapNotNull { it.activityInfo?.packageName }

        buildSet {
            add("com.android.systemui")
            addAll(launchers)
        }
    }

    suspend fun loadDailySummary(dayOffset: Int): DailyScreenTimeSummary = withContext(Dispatchers.IO) {
        val hasPermission = PermissionHelper.hasUsageStatsPermission(context)
        val (dayStartMs, dayEndMs) = Formatters.dayBounds(dayOffset)

        if (!hasPermission) {
            return@withContext DailyScreenTimeSummary(
                dayOffset = dayOffset,
                dayStartMs = dayStartMs,
                dayEndMs = dayEndMs,
                totalScreenTimeMs = 0L,
                totalIdleMs = 0L,
                longestIdleBlock = null,
                unlockCount = 0,
                apps = emptyList(),
                appSessions = emptyMap(),
                timelineBlocks = emptyList(),
                hourlyBuckets = emptyList(),
                hasUsagePermission = false
            )
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        if (usageStatsManager == null) {
            return@withContext emptySummary(dayOffset, dayStartMs, dayEndMs, hasPermission = true)
        }

        // Look back 12 hours before midnight so overnight sessions / idle streaks are captured accurately
        val lookbackStart = dayStartMs - 12L * 3_600_000L
        val rawEvents = queryRawEvents(usageStatsManager, lookbackStart, dayEndMs)

        val result = TimelineAggregator.aggregate(
            events = rawEvents,
            dayStartMs = dayStartMs,
            dayEndMs = dayEndMs,
            appNameResolver = ::resolveAppName,
            ignoredPackages = ignoredPackages
        )

        // Check overnight idle streak extending across midnight into this day's first active block
        val overnightIdle = computeOvernightIdleBlock(
            rawEvents = rawEvents,
            dayStartMs = dayStartMs,
            dayEndMs = dayEndMs,
            firstActiveStart = result.timelineBlocks.firstOrNull { it.isActive }?.startMs ?: dayEndMs
        )

        val effectiveLongestIdle = listOfNotNull(result.longestIdleBlock, overnightIdle)
            .maxByOrNull { it.durationMs }

        DailyScreenTimeSummary(
            dayOffset = dayOffset,
            dayStartMs = dayStartMs,
            dayEndMs = dayEndMs,
            totalScreenTimeMs = result.totalActiveMs,
            totalIdleMs = result.totalIdleMs,
            longestIdleBlock = effectiveLongestIdle,
            unlockCount = result.unlockCount,
            apps = result.apps,
            appSessions = result.rawSessions.groupBy { it.packageName },
            timelineBlocks = result.timelineBlocks,
            hourlyBuckets = result.hourlyBuckets,
            hasUsagePermission = true
        )
    }

    private fun computeOvernightIdleBlock(
        rawEvents: List<RawUsageEvent>,
        dayStartMs: Long,
        dayEndMs: Long,
        firstActiveStart: Long
    ): TimelineBlock? {
        val lastEveningActivity = rawEvents
            .filter {
                it.timestampMs < dayStartMs &&
                    it.packageName !in ignoredPackages &&
                    (it.eventType == TimelineAggregator.EVENT_BACKGROUND ||
                        it.eventType == TimelineAggregator.EVENT_ACTIVITY_STOPPED ||
                        it.eventType == TimelineAggregator.EVENT_SCREEN_OFF)
            }
            .maxOfOrNull { it.timestampMs } ?: return null

        val duration = (firstActiveStart - lastEveningActivity).coerceAtLeast(0L)
        if (duration < 30 * 60_000L || firstActiveStart > dayEndMs) return null

        return TimelineBlock(
            startMs = lastEveningActivity,
            endMs = firstActiveStart,
            isActive = false,
            primaryAppName = null,
            primaryPackageName = null,
            appNames = emptyList(),
            durationMs = duration
        )
    }

    private fun queryRawEvents(
        manager: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): List<RawUsageEvent> {
        val usageEvents = manager.queryEvents(startMs, endMs) ?: return emptyList()
        val list = mutableListOf<RawUsageEvent>()
        val event = UsageEvents.Event()
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val mappedType = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> TimelineAggregator.EVENT_FOREGROUND
                UsageEvents.Event.ACTIVITY_PAUSED -> TimelineAggregator.EVENT_BACKGROUND
                UsageEvents.Event.ACTIVITY_STOPPED -> TimelineAggregator.EVENT_ACTIVITY_STOPPED
                UsageEvents.Event.SCREEN_INTERACTIVE -> TimelineAggregator.EVENT_SCREEN_ON
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> TimelineAggregator.EVENT_SCREEN_OFF
                UsageEvents.Event.KEYGUARD_HIDDEN -> TimelineAggregator.EVENT_KEYGUARD_HIDDEN
                else -> -1
            }
            if (mappedType != -1) {
                list.add(
                    RawUsageEvent(
                        packageName = event.packageName ?: "",
                        eventType = mappedType,
                        timestampMs = event.timeStamp
                    )
                )
            }
        }
        return list
    }

    fun resolveAppName(packageName: String): String {
        if (packageName.isBlank()) return "Unknown"
        return appNameCache.getOrPut(packageName) {
            runCatching {
                val pm = context.packageManager
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }
                pm.getApplicationLabel(appInfo).toString()
            }.getOrElse {
                packageName.substringAfterLast('.').replaceFirstChar { c -> c.uppercase() }
            }
        }
    }

    fun resolveAppIcon(packageName: String): Drawable? {
        if (packageName.isBlank()) return null
        if (appIconCache.containsKey(packageName)) return appIconCache[packageName]
        val icon = runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull()
        appIconCache[packageName] = icon
        return icon
    }

    private fun emptySummary(
        dayOffset: Int,
        dayStartMs: Long,
        dayEndMs: Long,
        hasPermission: Boolean
    ): DailyScreenTimeSummary {
        return DailyScreenTimeSummary(
            dayOffset = dayOffset,
            dayStartMs = dayStartMs,
            dayEndMs = dayEndMs,
            totalScreenTimeMs = 0L,
            totalIdleMs = 0L,
            longestIdleBlock = null,
            unlockCount = 0,
            apps = emptyList(),
            appSessions = emptyMap(),
            timelineBlocks = emptyList(),
            hourlyBuckets = emptyList(),
            hasUsagePermission = hasPermission
        )
    }
}
