package com.pulsetrack.app.data.preferences

import android.content.Context
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.NetworkHistoryItem
import com.pulsetrack.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class CapsuleVerticalZone(val id: String, val label: String) {
    TOP("top", "Top"),
    MIDDLE("middle", "Middle"),
    BOTTOM("bottom", "Bottom");

    companion object {
        fun fromId(id: String?): CapsuleVerticalZone =
            entries.firstOrNull { it.id == id } ?: TOP
    }
}

enum class TopBarAlignment(val id: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right");

    companion object {
        fun fromId(id: String?): TopBarAlignment =
            entries.firstOrNull { it.id == id } ?: CENTER
    }
}

enum class SpeedUnitMode(val id: String, val shortLabel: String) {
    KB_MB("kb_mb", "KB/s & MB/s"),
    KB_ONLY("kb_only", "Only KB/s"),
    MB_ONLY("mb_only", "Only MB/s"),
    KBPS_MBPS("kbps_mbps", "Kbps & Mbps"),
    MBPS_ONLY("mbps_only", "Only Mbps"),
    ALL_BYTES("all_bytes", "B/s, KB/s, MB/s");

    companion object {
        fun fromId(id: String?): SpeedUnitMode =
            entries.firstOrNull { it.id == id } ?: KB_MB
    }
}

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("pulsetrack_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _liveNotificationEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_LIVE_NOTIFICATION, false)
    )
    val liveNotificationEnabled: StateFlow<Boolean> = _liveNotificationEnabled.asStateFlow()

    private val _stickyNotification = MutableStateFlow(
        prefs.getBoolean(KEY_STICKY_NOTIFICATION, false)
    )
    val stickyNotification: StateFlow<Boolean> = _stickyNotification.asStateFlow()

    private val _capsuleVerticalZone = MutableStateFlow(
        CapsuleVerticalZone.fromId(prefs.getString(KEY_CAPSULE_VERTICAL_ZONE, CapsuleVerticalZone.TOP.id))
    )
    val capsuleVerticalZone: StateFlow<CapsuleVerticalZone> = _capsuleVerticalZone.asStateFlow()

    private val _topBarAlignment = MutableStateFlow(
        TopBarAlignment.fromId(prefs.getString(KEY_TOP_BAR_ALIGN, TopBarAlignment.CENTER.id))
    )
    val topBarAlignment: StateFlow<TopBarAlignment> = _topBarAlignment.asStateFlow()

    private val _topBarXOffsetDp = MutableStateFlow(prefs.getInt(KEY_TOP_BAR_X_DP, 0))
    val topBarXOffsetDp: StateFlow<Int> = _topBarXOffsetDp.asStateFlow()

    private val _topBarYOffsetDp = MutableStateFlow(prefs.getInt(KEY_TOP_BAR_Y_DP, 0))
    val topBarYOffsetDp: StateFlow<Int> = _topBarYOffsetDp.asStateFlow()

    private val _topBarCameraGapDp = MutableStateFlow(prefs.getInt(KEY_TOP_BAR_GAP_DP, 52))
    val topBarCameraGapDp: StateFlow<Int> = _topBarCameraGapDp.asStateFlow()

    private val _topBarFixedWidth = MutableStateFlow(prefs.getBoolean(KEY_TOP_BAR_FIXED_W, true))
    val topBarFixedWidth: StateFlow<Boolean> = _topBarFixedWidth.asStateFlow()

    private val _topBarPillBg = MutableStateFlow(prefs.getBoolean(KEY_TOP_BAR_PILL_BG, true))
    val topBarPillBg: StateFlow<Boolean> = _topBarPillBg.asStateFlow()

    private val _topBarTextSizeSp = MutableStateFlow(prefs.getInt(KEY_TOP_BAR_TEXT_SP, 10))
    val topBarTextSizeSp: StateFlow<Int> = _topBarTextSizeSp.asStateFlow()

    // Screen Time section settings
    private val _excludeLaunchers = MutableStateFlow(prefs.getBoolean(KEY_EXCLUDE_LAUNCHERS, true))
    val excludeLaunchers: StateFlow<Boolean> = _excludeLaunchers.asStateFlow()

    private val _idleMinMinutes = MutableStateFlow(prefs.getInt(KEY_IDLE_MIN_MINUTES, 2))
    val idleMinMinutes: StateFlow<Int> = _idleMinMinutes.asStateFlow()

    // Network & Data section settings
    private val _speedUnitMode = MutableStateFlow(
        SpeedUnitMode.fromId(prefs.getString(KEY_SPEED_UNIT_MODE, SpeedUnitMode.KB_MB.id))
    )
    val speedUnitMode: StateFlow<SpeedUnitMode> = _speedUnitMode.asStateFlow()

    private val _networkHistory = MutableStateFlow(loadNetworkHistory())
    val networkHistory: StateFlow<List<NetworkHistoryItem>> = _networkHistory.asStateFlow()

    private val lock = Any()

    private fun loadThemeMode(): ThemeMode =
        ThemeMode.fromId(prefs.getString(KEY_THEME_MODE, ThemeMode.SOFT_DAYLIGHT.id))

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.id).apply()
        _themeMode.value = mode
    }

    fun getThemeModeSync(): ThemeMode = loadThemeMode()

    fun setLiveNotificationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIVE_NOTIFICATION, enabled).apply()
        _liveNotificationEnabled.value = enabled
    }

    fun setStickyNotification(sticky: Boolean) {
        prefs.edit().putBoolean(KEY_STICKY_NOTIFICATION, sticky).apply()
        _stickyNotification.value = sticky
    }

    fun setCapsuleVerticalZone(zone: CapsuleVerticalZone) {
        prefs.edit().putString(KEY_CAPSULE_VERTICAL_ZONE, zone.id).apply()
        _capsuleVerticalZone.value = zone
    }

    fun setTopBarAlignment(alignment: TopBarAlignment) {
        prefs.edit().putString(KEY_TOP_BAR_ALIGN, alignment.id).apply()
        _topBarAlignment.value = alignment
    }

    fun setTopBarXOffsetDp(dp: Int) {
        val clamped = dp.coerceIn(-180, 220)
        prefs.edit().putInt(KEY_TOP_BAR_X_DP, clamped).apply()
        _topBarXOffsetDp.value = clamped
    }

    fun setTopBarYOffsetDp(dp: Int) {
        val clamped = dp.coerceIn(-150, 250)
        prefs.edit().putInt(KEY_TOP_BAR_Y_DP, clamped).apply()
        _topBarYOffsetDp.value = clamped
    }

    fun setTopBarCameraGapDp(dp: Int) {
        val clamped = dp.coerceIn(0, 180)
        prefs.edit().putInt(KEY_TOP_BAR_GAP_DP, clamped).apply()
        _topBarCameraGapDp.value = clamped
    }

    fun setTopBarFixedWidth(fixed: Boolean) {
        prefs.edit().putBoolean(KEY_TOP_BAR_FIXED_W, fixed).apply()
        _topBarFixedWidth.value = fixed
    }

    fun setTopBarPillBg(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TOP_BAR_PILL_BG, enabled).apply()
        _topBarPillBg.value = enabled
    }

    fun setTopBarTextSizeSp(sp: Int) {
        val clamped = sp.coerceIn(8, 14)
        prefs.edit().putInt(KEY_TOP_BAR_TEXT_SP, clamped).apply()
        _topBarTextSizeSp.value = clamped
    }

    fun setExcludeLaunchers(exclude: Boolean) {
        prefs.edit().putBoolean(KEY_EXCLUDE_LAUNCHERS, exclude).apply()
        _excludeLaunchers.value = exclude
    }

    fun setIdleMinMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 30)
        prefs.edit().putInt(KEY_IDLE_MIN_MINUTES, clamped).apply()
        _idleMinMinutes.value = clamped
    }

    fun setSpeedUnitMode(mode: SpeedUnitMode) {
        prefs.edit().putString(KEY_SPEED_UNIT_MODE, mode.id).apply()
        _speedUnitMode.value = mode
    }

    fun recordNetworkTraffic(
        networkKey: String,
        displayName: String,
        networkType: ActiveNetworkType,
        rxDelta: Long,
        txDelta: Long,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (networkKey == "none" || (rxDelta <= 0L && txDelta <= 0L)) return
        synchronized(lock) {
            val root = runCatching {
                JSONObject(prefs.getString(KEY_NETWORK_HISTORY_JSON, "{}") ?: "{}")
            }.getOrDefault(JSONObject())

            val existing = root.optJSONObject(networkKey) ?: JSONObject()
            val newRx = existing.optLong("rx", 0L) + rxDelta.coerceAtLeast(0L)
            val newTx = existing.optLong("tx", 0L) + txDelta.coerceAtLeast(0L)

            val updated = JSONObject().apply {
                put("name", displayName)
                put("type", networkType.name)
                put("rx", newRx)
                put("tx", newTx)
                put("lastSeen", nowMs)
            }
            root.put(networkKey, updated)
            prefs.edit().putString(KEY_NETWORK_HISTORY_JSON, root.toString()).apply()
            _networkHistory.value = parseHistory(root)
        }
    }

    fun getNetworkTotal(networkKey: String): NetworkHistoryItem? {
        return _networkHistory.value.firstOrNull { it.networkKey == networkKey }
    }

    fun clearNetworkHistory() {
        synchronized(lock) {
            prefs.edit().remove(KEY_NETWORK_HISTORY_JSON).apply()
            _networkHistory.value = emptyList()
        }
    }

    fun saveWidgetScreenTimeSnapshot(
        totalText: String,
        idleText: String,
        topAppsSummary: String
    ) {
        prefs.edit()
            .putString(KEY_WIDGET_ST_TOTAL, totalText)
            .putString(KEY_WIDGET_ST_IDLE, idleText)
            .putString(KEY_WIDGET_ST_APPS, topAppsSummary)
            .apply()
    }

    fun getWidgetScreenTimeSnapshot(): Triple<String, String, String> {
        val rawApps = prefs.getString(KEY_WIDGET_ST_APPS, "Tap to inspect apps") ?: "Tap to inspect apps"
        val cleanApps = if (rawApps.contains("Unknown", ignoreCase = true)) {
            "Tap refresh to reload apps"
        } else {
            rawApps
        }
        return Triple(
            prefs.getString(KEY_WIDGET_ST_TOTAL, "0m") ?: "0m",
            prefs.getString(KEY_WIDGET_ST_IDLE, "No data yet") ?: "No data yet",
            cleanApps
        )
    }

    private fun loadNetworkHistory(): List<NetworkHistoryItem> {
        val raw = prefs.getString(KEY_NETWORK_HISTORY_JSON, "{}") ?: "{}"
        val root = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        return parseHistory(root)
    }

    private fun parseHistory(root: JSONObject): List<NetworkHistoryItem> {
        val items = mutableListOf<NetworkHistoryItem>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val obj = root.optJSONObject(key) ?: continue
            val type = runCatching {
                ActiveNetworkType.valueOf(obj.optString("type", ActiveNetworkType.WIFI.name))
            }.getOrDefault(ActiveNetworkType.WIFI)
            items.add(
                NetworkHistoryItem(
                    networkKey = key,
                    displayName = obj.optString("name", key),
                    networkType = type,
                    rxBytes = obj.optLong("rx", 0L),
                    txBytes = obj.optLong("tx", 0L),
                    lastSeenMs = obj.optLong("lastSeen", 0L)
                )
            )
        }
        return items.sortedByDescending { it.lastSeenMs }
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LIVE_NOTIFICATION = "live_notification"
        private const val KEY_STICKY_NOTIFICATION = "sticky_notification"
        private const val KEY_CAPSULE_VERTICAL_ZONE = "capsule_vertical_zone"
        private const val KEY_TOP_BAR_ALIGN = "top_bar_align"
        private const val KEY_TOP_BAR_X_DP = "top_bar_x_dp"
        private const val KEY_TOP_BAR_Y_DP = "top_bar_y_dp"
        private const val KEY_TOP_BAR_GAP_DP = "top_bar_gap_dp"
        private const val KEY_TOP_BAR_FIXED_W = "top_bar_fixed_w"
        private const val KEY_TOP_BAR_PILL_BG = "top_bar_pill_bg"
        private const val KEY_TOP_BAR_TEXT_SP = "top_bar_text_sp"
        private const val KEY_EXCLUDE_LAUNCHERS = "exclude_launchers"
        private const val KEY_IDLE_MIN_MINUTES = "idle_min_minutes"
        private const val KEY_SPEED_UNIT_MODE = "speed_unit_mode"
        private const val KEY_NETWORK_HISTORY_JSON = "network_history_json"
        private const val KEY_WIDGET_ST_TOTAL = "widget_st_total"
        private const val KEY_WIDGET_ST_IDLE = "widget_st_idle"
        private const val KEY_WIDGET_ST_APPS = "widget_st_apps"
    }
}
