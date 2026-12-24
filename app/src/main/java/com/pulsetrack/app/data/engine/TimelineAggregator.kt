package com.pulsetrack.app.data.engine

import com.pulsetrack.app.data.model.AppSessionDetail
import com.pulsetrack.app.data.model.AppUsageItem
import com.pulsetrack.app.data.model.HourlyUsageBucket
import com.pulsetrack.app.data.model.TimelineBlock
import java.util.Calendar

data class RawUsageEvent(
    val packageName: String,
    val eventType: Int,
    val timestampMs: Long
)

object TimelineAggregator {

    const val EVENT_FOREGROUND = 1
    const val EVENT_BACKGROUND = 2
    const val EVENT_SCREEN_ON = 15
    const val EVENT_SCREEN_OFF = 16
    const val EVENT_KEYGUARD_HIDDEN = 18
    const val EVENT_ACTIVITY_STOPPED = 23

    private const val MERGE_GAP_THRESHOLD_MS = 90_000L // 1.5 minutes
    private const val MIN_IDLE_BLOCK_MS = 120_000L // 2 minutes
    private const val MIN_SESSION_MS = 1_000L

    data class AggregationResult(
        val totalActiveMs: Long,
        val totalIdleMs: Long,
        val unlockCount: Int,
        val rawSessions: List<AppSessionDetail>,
        val timelineBlocks: List<TimelineBlock>,
        val longestIdleBlock: TimelineBlock?,
        val hourlyBuckets: List<HourlyUsageBucket>,
        val apps: List<AppUsageItem>
    )

    fun aggregate(
        events: List<RawUsageEvent>,
        dayStartMs: Long,
        dayEndMs: Long,
        appNameResolver: (String) -> String,
        ignoredPackages: Set<String> = emptySet(),
        minIdleBlockMs: Long = MIN_IDLE_BLOCK_MS
    ): AggregationResult {
        if (dayEndMs <= dayStartMs) {
            return AggregationResult(
                totalActiveMs = 0L,
                totalIdleMs = 0L,
                unlockCount = 0,
                rawSessions = emptyList(),
                timelineBlocks = emptyList(),
                longestIdleBlock = null,
                hourlyBuckets = (0..23).map { HourlyUsageBucket(it, 0L, 0L) },
                apps = emptyList()
            )
        }

        val sorted = events.sortedBy { it.timestampMs }
        val rawSessions = mutableListOf<AppSessionDetail>()
        var currentPkg: String? = null
        var currentStart: Long? = null
        var unlockCount = 0

        for (ev in sorted) {
            if (ev.timestampMs > dayEndMs) break

            when (ev.eventType) {
                EVENT_KEYGUARD_HIDDEN -> {
                    if (ev.timestampMs in dayStartMs..dayEndMs) {
                        unlockCount++
                    }
                }

                EVENT_FOREGROUND -> {
                    if (ev.packageName.isBlank()) continue
                    if (ev.packageName in ignoredPackages) {
                        // Close previous session if a launcher/ignored package took foreground
                        if (currentPkg != null && currentStart != null) {
                            closeSession(currentPkg, currentStart, ev.timestampMs, dayStartMs, dayEndMs, rawSessions)
                            currentPkg = null
                            currentStart = null
                        }
                        continue
                    }

                    if (currentPkg != null && currentPkg != ev.packageName && currentStart != null) {
                        closeSession(currentPkg, currentStart, ev.timestampMs, dayStartMs, dayEndMs, rawSessions)
                        currentPkg = ev.packageName
                        currentStart = ev.timestampMs
                    } else if (currentPkg == null) {
                        currentPkg = ev.packageName
                        currentStart = ev.timestampMs
                    }
                }

                EVENT_BACKGROUND, EVENT_ACTIVITY_STOPPED -> {
                    if (ev.packageName.isBlank()) continue
                    if (currentPkg == ev.packageName && currentStart != null) {
                        closeSession(currentPkg, currentStart, ev.timestampMs, dayStartMs, dayEndMs, rawSessions)
                        currentPkg = null
                        currentStart = null
                    }
                }

                EVENT_SCREEN_OFF -> {
                    if (currentPkg != null && currentStart != null) {
                        closeSession(currentPkg, currentStart, ev.timestampMs, dayStartMs, dayEndMs, rawSessions)
                        currentPkg = null
                        currentStart = null
                    }
                }
            }
        }

        // If an app was still open at dayEndMs, close it at dayEndMs
        if (currentPkg != null && currentStart != null) {
            closeSession(currentPkg, currentStart, dayEndMs, dayStartMs, dayEndMs, rawSessions)
        }

        val mergedActive = mergeActiveSessions(rawSessions, appNameResolver)
        val timelineBlocks = buildCompleteTimeline(mergedActive, dayStartMs, dayEndMs, minIdleBlockMs)
        val totalActiveMs = rawSessions.sumOf { it.durationMs }
        val windowTotalMs = (dayEndMs - dayStartMs).coerceAtLeast(0L)
        val totalIdleMs = (windowTotalMs - totalActiveMs).coerceAtLeast(0L)
        val longestIdleBlock = timelineBlocks
            .filter { !it.isActive }
            .maxByOrNull { it.durationMs }

        val hourlyBuckets = computeHourlyBuckets(rawSessions, dayStartMs, dayEndMs)
        val apps = buildPerAppItems(rawSessions, totalActiveMs, appNameResolver)

        return AggregationResult(
            totalActiveMs = totalActiveMs,
            totalIdleMs = totalIdleMs,
            unlockCount = unlockCount,
            rawSessions = rawSessions,
            timelineBlocks = timelineBlocks,
            longestIdleBlock = longestIdleBlock,
            hourlyBuckets = hourlyBuckets,
            apps = apps
        )
    }

    private fun closeSession(
        packageName: String,
        startMs: Long,
        endMs: Long,
        dayStartMs: Long,
        dayEndMs: Long,
        out: MutableList<AppSessionDetail>
    ) {
        val clampedStart = maxOf(startMs, dayStartMs)
        val clampedEnd = minOf(endMs, dayEndMs)
        val duration = clampedEnd - clampedStart
        if (duration >= MIN_SESSION_MS) {
            out.add(
                AppSessionDetail(
                    packageName = packageName,
                    startMs = clampedStart,
                    endMs = clampedEnd,
                    durationMs = duration
                )
            )
        }
    }

    private fun mergeActiveSessions(
        sessions: List<AppSessionDetail>,
        appNameResolver: (String) -> String
    ): List<TimelineBlock> {
        if (sessions.isEmpty()) return emptyList()
        val sorted = sessions.sortedBy { it.startMs }
        val result = mutableListOf<TimelineBlock>()

        var blockStart = sorted.first().startMs
        var blockEnd = sorted.first().endMs
        val pkgDurations = mutableMapOf(sorted.first().packageName to sorted.first().durationMs)

        fun flushBlock() {
            val topEntry = pkgDurations.maxByOrNull { it.value }
            val topPkg = topEntry?.key
            val appNames = pkgDurations.entries
                .sortedByDescending { it.value }
                .map { appNameResolver(it.key) }
                .distinct()
            result.add(
                TimelineBlock(
                    startMs = blockStart,
                    endMs = blockEnd,
                    isActive = true,
                    primaryAppName = topPkg?.let(appNameResolver),
                    primaryPackageName = topPkg,
                    appNames = appNames,
                    durationMs = (blockEnd - blockStart).coerceAtLeast(0L)
                )
            )
        }

        for (i in 1 until sorted.size) {
            val s = sorted[i]
            if (s.startMs - blockEnd <= MERGE_GAP_THRESHOLD_MS) {
                blockEnd = maxOf(blockEnd, s.endMs)
                pkgDurations[s.packageName] = (pkgDurations[s.packageName] ?: 0L) + s.durationMs
            } else {
                flushBlock()
                blockStart = s.startMs
                blockEnd = s.endMs
                pkgDurations.clear()
                pkgDurations[s.packageName] = s.durationMs
            }
        }
        flushBlock()
        return result
    }

    private fun buildCompleteTimeline(
        activeBlocks: List<TimelineBlock>,
        dayStartMs: Long,
        dayEndMs: Long,
        minIdleBlockMs: Long
    ): List<TimelineBlock> {
        if (activeBlocks.isEmpty()) {
            val dur = (dayEndMs - dayStartMs).coerceAtLeast(0L)
            return if (dur >= minIdleBlockMs) {
                listOf(
                    TimelineBlock(
                        startMs = dayStartMs,
                        endMs = dayEndMs,
                        isActive = false,
                        primaryAppName = null,
                        primaryPackageName = null,
                        appNames = emptyList(),
                        durationMs = dur
                    )
                )
            } else {
                emptyList()
            }
        }

        val blocks = mutableListOf<TimelineBlock>()
        var cursor = dayStartMs

        for (active in activeBlocks) {
            val idleDur = active.startMs - cursor
            if (idleDur >= minIdleBlockMs) {
                blocks.add(
                    TimelineBlock(
                        startMs = cursor,
                        endMs = active.startMs,
                        isActive = false,
                        primaryAppName = null,
                        primaryPackageName = null,
                        appNames = emptyList(),
                        durationMs = idleDur
                    )
                )
            }
            blocks.add(active)
            cursor = maxOf(cursor, active.endMs)
        }

        val trailingIdle = dayEndMs - cursor
        if (trailingIdle >= minIdleBlockMs) {
            blocks.add(
                TimelineBlock(
                    startMs = cursor,
                    endMs = dayEndMs,
                    isActive = false,
                    primaryAppName = null,
                    primaryPackageName = null,
                    appNames = emptyList(),
                    durationMs = trailingIdle
                )
            )
        }

        return blocks
    }

    private fun computeHourlyBuckets(
        sessions: List<AppSessionDetail>,
        dayStartMs: Long,
        dayEndMs: Long
    ): List<HourlyUsageBucket> {
        val activePerHour = LongArray(24)
        val cal = Calendar.getInstance()

        for (session in sessions) {
            var ptr = session.startMs
            while (ptr < session.endMs) {
                cal.timeInMillis = ptr
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val hourEnd = minOf(cal.timeInMillis + 1L, session.endMs)
                val slice = (hourEnd - ptr).coerceAtLeast(0L)
                if (hour in 0..23) {
                    activePerHour[hour] += slice
                }
                ptr = hourEnd
            }
        }

        return (0..23).map { hour ->
            val hourStart = dayStartMs + hour * 3_600_000L
            val hourEnd = minOf(hourStart + 3_600_000L, dayEndMs)
            val elapsedInHour = (hourEnd - hourStart).coerceAtLeast(0L)
            val active = activePerHour[hour].coerceAtMost(elapsedInHour)
            val idle = (elapsedInHour - active).coerceAtLeast(0L)
            HourlyUsageBucket(
                hour = hour,
                activeMs = active,
                idleMs = idle
            )
        }
    }

    private fun buildPerAppItems(
        sessions: List<AppSessionDetail>,
        totalActiveMs: Long,
        appNameResolver: (String) -> String
    ): List<AppUsageItem> {
        if (sessions.isEmpty()) return emptyList()
        val grouped = sessions.groupBy { it.packageName }
        return grouped.map { (pkg, list) ->
            val sum = list.sumOf { it.durationMs }
            val lastUsed = list.maxOf { it.endMs }
            val pct = if (totalActiveMs > 0L) (sum.toFloat() / totalActiveMs.toFloat()) else 0f
            AppUsageItem(
                packageName = pkg,
                appName = appNameResolver(pkg),
                totalDurationMs = sum,
                sessionCount = list.size,
                lastUsedMs = lastUsed,
                percentage = pct.coerceIn(0f, 1f)
            )
        }.sortedByDescending { it.totalDurationMs }
    }
}
