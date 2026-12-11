package com.pulsetrack.app.data.model

data class AppUsageItem(
    val packageName: String,
    val appName: String,
    val totalDurationMs: Long,
    val sessionCount: Int,
    val lastUsedMs: Long,
    val percentage: Float
)

data class AppSessionDetail(
    val packageName: String,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long
)

data class TimelineBlock(
    val startMs: Long,
    val endMs: Long,
    val isActive: Boolean,
    val primaryAppName: String?,
    val primaryPackageName: String?,
    val appNames: List<String>,
    val durationMs: Long
)

data class HourlyUsageBucket(
    val hour: Int,
    val activeMs: Long,
    val idleMs: Long
)

data class DailyScreenTimeSummary(
    val dayOffset: Int,
    val dayStartMs: Long,
    val dayEndMs: Long,
    val totalScreenTimeMs: Long,
    val totalIdleMs: Long,
    val longestIdleBlock: TimelineBlock?,
    val unlockCount: Int,
    val apps: List<AppUsageItem>,
    val appSessions: Map<String, List<AppSessionDetail>>,
    val timelineBlocks: List<TimelineBlock>,
    val hourlyBuckets: List<HourlyUsageBucket>,
    val hasUsagePermission: Boolean
)

enum class ActiveNetworkType(val label: String) {
    WIFI("Wi-Fi"),
    MOBILE("Mobile Data"),
    NONE("Offline")
}

data class LiveNetworkSpeed(
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val networkType: ActiveNetworkType = ActiveNetworkType.NONE,
    val networkName: String = "Offline",
    val networkKey: String = "none",
    val isConnected: Boolean = false,
    val linkSpeedMbps: Int? = null,
    val sampledAtMs: Long = 0L
)

data class NetworkHistoryItem(
    val networkKey: String,
    val displayName: String,
    val networkType: ActiveNetworkType,
    val rxBytes: Long,
    val txBytes: Long,
    val lastSeenMs: Long
) {
    val totalBytes: Long get() = rxBytes + txBytes
}

data class AppDataUsageItem(
    val uid: Int,
    val packageName: String,
    val appName: String,
    val wifiBytes: Long,
    val mobileBytes: Long
) {
    val totalBytes: Long get() = wifiBytes + mobileBytes
}

data class DataUsageSummary(
    val todayWifiRxBytes: Long = 0L,
    val todayWifiTxBytes: Long = 0L,
    val todayMobileRxBytes: Long = 0L,
    val todayMobileTxBytes: Long = 0L,
    val monthWifiBytes: Long = 0L,
    val monthMobileBytes: Long = 0L,
    val connectedNetworkName: String = "Offline",
    val connectedNetworkKey: String = "none",
    val connectedNetworkType: ActiveNetworkType = ActiveNetworkType.NONE,
    val connectedNetworkTotalBytes: Long = 0L,
    val connectedNetworkRxBytes: Long = 0L,
    val connectedNetworkTxBytes: Long = 0L,
    val connectedSessionBytes: Long = 0L,
    val perNetworkTotals: List<NetworkHistoryItem> = emptyList(),
    val perAppData: List<AppDataUsageItem> = emptyList(),
    val hasUsagePermission: Boolean = false
) {
    val todayWifiTotalBytes: Long get() = todayWifiRxBytes + todayWifiTxBytes
    val todayMobileTotalBytes: Long get() = todayMobileRxBytes + todayMobileTxBytes
    val todayTotalBytes: Long get() = todayWifiTotalBytes + todayMobileTotalBytes
}
