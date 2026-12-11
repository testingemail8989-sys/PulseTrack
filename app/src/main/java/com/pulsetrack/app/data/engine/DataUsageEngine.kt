package com.pulsetrack.app.data.engine

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.AppDataUsageItem
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.preferences.AppPreferences
import com.pulsetrack.app.util.Formatters
import com.pulsetrack.app.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DataUsageEngine(
    private val context: Context,
    private val preferences: AppPreferences,
    private val usageTimeEngine: UsageTimeEngine
) {

    @Suppress("DEPRECATION")
    suspend fun loadSummary(
        connectedNetworkName: String,
        connectedNetworkKey: String,
        connectedNetworkType: ActiveNetworkType,
        connectedSessionBytes: Long
    ): DataUsageSummary = withContext(Dispatchers.IO) {
        val hasPermission = PermissionHelper.hasUsageStatsPermission(context)
        val history = preferences.networkHistory.value
        val activeNetworkHistory = history.firstOrNull { it.networkKey == connectedNetworkKey }

        if (!hasPermission) {
            return@withContext DataUsageSummary(
                connectedNetworkName = connectedNetworkName,
                connectedNetworkKey = connectedNetworkKey,
                connectedNetworkType = connectedNetworkType,
                connectedNetworkTotalBytes = activeNetworkHistory?.totalBytes ?: 0L,
                connectedNetworkRxBytes = activeNetworkHistory?.rxBytes ?: 0L,
                connectedNetworkTxBytes = activeNetworkHistory?.txBytes ?: 0L,
                connectedSessionBytes = connectedSessionBytes,
                perNetworkTotals = history,
                perAppData = emptyList(),
                hasUsagePermission = false
            )
        }

        val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
        if (nsm == null) {
            return@withContext DataUsageSummary(
                connectedNetworkName = connectedNetworkName,
                connectedNetworkKey = connectedNetworkKey,
                connectedNetworkType = connectedNetworkType,
                connectedNetworkTotalBytes = activeNetworkHistory?.totalBytes ?: 0L,
                connectedNetworkRxBytes = activeNetworkHistory?.rxBytes ?: 0L,
                connectedNetworkTxBytes = activeNetworkHistory?.txBytes ?: 0L,
                connectedSessionBytes = connectedSessionBytes,
                perNetworkTotals = history,
                perAppData = emptyList(),
                hasUsagePermission = true
            )
        }

        val (todayStart, nowMs) = Formatters.dayBounds(0)
        val thirtyDaysAgo = todayStart - 29L * 24L * 3_600_000L

        val todayWifi = queryDeviceTotals(nsm, ConnectivityManager.TYPE_WIFI, todayStart, nowMs)
        val todayMobile = queryDeviceTotals(nsm, ConnectivityManager.TYPE_MOBILE, todayStart, nowMs)
        val monthWifi = queryDeviceTotals(nsm, ConnectivityManager.TYPE_WIFI, thirtyDaysAgo, nowMs)
        val monthMobile = queryDeviceTotals(nsm, ConnectivityManager.TYPE_MOBILE, thirtyDaysAgo, nowMs)

        val perApp = queryPerAppToday(nsm, todayStart, nowMs)
        perApp.forEach { usageTimeEngine.resolveAppIconBitmap(it.packageName) }

        // If no local delta history was accumulated yet for this network, fall back to today's OS total for that transport
        val effectiveNetworkRx = activeNetworkHistory?.rxBytes
            ?: when (connectedNetworkType) {
                ActiveNetworkType.WIFI -> todayWifi.first
                ActiveNetworkType.MOBILE -> todayMobile.first
                ActiveNetworkType.NONE -> 0L
            }
        val effectiveNetworkTx = activeNetworkHistory?.txBytes
            ?: when (connectedNetworkType) {
                ActiveNetworkType.WIFI -> todayWifi.second
                ActiveNetworkType.MOBILE -> todayMobile.second
                ActiveNetworkType.NONE -> 0L
            }

        DataUsageSummary(
            todayWifiRxBytes = todayWifi.first,
            todayWifiTxBytes = todayWifi.second,
            todayMobileRxBytes = todayMobile.first,
            todayMobileTxBytes = todayMobile.second,
            monthWifiBytes = monthWifi.first + monthWifi.second,
            monthMobileBytes = monthMobile.first + monthMobile.second,
            connectedNetworkName = connectedNetworkName,
            connectedNetworkKey = connectedNetworkKey,
            connectedNetworkType = connectedNetworkType,
            connectedNetworkTotalBytes = effectiveNetworkRx + effectiveNetworkTx,
            connectedNetworkRxBytes = effectiveNetworkRx,
            connectedNetworkTxBytes = effectiveNetworkTx,
            connectedSessionBytes = connectedSessionBytes,
            perNetworkTotals = history,
            perAppData = perApp,
            hasUsagePermission = true
        )
    }

    private fun queryDeviceTotals(
        nsm: NetworkStatsManager,
        networkType: Int,
        startMs: Long,
        endMs: Long
    ): Pair<Long, Long> {
        return runCatching {
            val bucket = nsm.querySummaryForDevice(networkType, null, startMs, endMs)
            bucket.rxBytes.coerceAtLeast(0L) to bucket.txBytes.coerceAtLeast(0L)
        }.getOrDefault(0L to 0L)
    }

    private fun queryPerAppToday(
        nsm: NetworkStatsManager,
        startMs: Long,
        endMs: Long
    ): List<AppDataUsageItem> {
        val wifiByUid = mutableMapOf<Int, Long>()
        val mobileByUid = mutableMapOf<Int, Long>()

        accumulateUidTraffic(nsm, ConnectivityManager.TYPE_WIFI, startMs, endMs, wifiByUid)
        accumulateUidTraffic(nsm, ConnectivityManager.TYPE_MOBILE, startMs, endMs, mobileByUid)

        val allUids = (wifiByUid.keys + mobileByUid.keys).toSet()
        val pm = context.packageManager

        return allUids.mapNotNull { uid ->
            if (uid < 10_000) return@mapNotNull null // skip low-level kernel/system UIDs for cleaner list
            val wifi = wifiByUid[uid] ?: 0L
            val mobile = mobileByUid[uid] ?: 0L
            if (wifi + mobile < 1024L) return@mapNotNull null

            val pkgs = pm.getPackagesForUid(uid)
            val pkg = pkgs?.firstOrNull() ?: return@mapNotNull null
            val name = usageTimeEngine.resolveAppName(pkg)

            AppDataUsageItem(
                uid = uid,
                packageName = pkg,
                appName = name,
                wifiBytes = wifi,
                mobileBytes = mobile
            )
        }.sortedByDescending { it.totalBytes }.take(25)
    }

    private fun accumulateUidTraffic(
        nsm: NetworkStatsManager,
        networkType: Int,
        startMs: Long,
        endMs: Long,
        target: MutableMap<Int, Long>
    ) {
        runCatching {
            val stats = nsm.querySummary(networkType, null, startMs, endMs)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val uid = bucket.uid
                val bytes = (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L)
                target[uid] = (target[uid] ?: 0L) + bytes
            }
            stats.close()
        }
    }
}
