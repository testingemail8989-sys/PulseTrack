package com.pulsetrack.app.data.preferences

import android.content.Context
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.NetworkHistoryItem
import com.pulsetrack.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class TopBarAlignment(val id: String, val label: String) {
    LEFT("left", "Left (Near Clock)"),
    CENTER("center", "Center"),
    RIGHT("right", "Right (Near Battery & Signals)");

    companion object {
        fun fromId(id: String?): TopBarAlignment =
            entries.firstOrNull { it.id == id } ?: RIGHT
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

    private val _topBarAlignment = MutableStateFlow(
        TopBarAlignment.fromId(prefs.getString(KEY_TOP_BAR_ALIGN, TopBarAlignment.RIGHT.id))
    )
    val topBarAlignment: StateFlow<TopBarAlignment> = _topBarAlignment.asStateFlow()

    private val _topBarXOffsetDp = MutableStateFlow(prefs.getInt(KEY_TOP_BAR_X_DP, 76))
    val topBarXOffsetDp: StateFlow<Int> = _topBarXOffsetDp.asStateFlow()

    private val _topBarYOffsetDp = MutableStateFlow(prefs.getInt(KEY_TOP_BAR_Y_DP, 4))
    val topBarYOffsetDp: StateFlow<Int> = _topBarYOffsetDp.asStateFlow()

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
    private val _useBitsPerSec = MutableStateFlow(prefs.getBoolean(KEY_USE_BITS_PER_SEC, false))
    val useBitsPerSec: StateFlow<Boolean> = _useBitsPerSec.asStateFlow()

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

    fun setTopBarAlignment(alignment: TopBarAlignment) {
        prefs.edit().putString(KEY_TOP_BAR_ALIGN, alignment.id).apply()
        _topBarAlignment.value = alignment
    }

    fun setTopBarXOffsetDp(dp: Int) {
        val clamped = dp.coerceIn(0, 220)
        prefs.edit().putInt(KEY_TOP_BAR_X_DP, clamped).apply()
        _topBarXOffsetDp.value = clamped
    }

    fun setTopBarYOffsetDp(dp: Int) {
        val clamped = dp.coerceIn(-10, 48)
        prefs.edit().putInt(KEY_TOP_BAR_Y_DP, clamped).apply()
        _topBarYOffsetDp.value = clamped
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

    fun setUseBitsPerSec(useBits: Boolean) {
        prefs.edit().putBoolean(KEY_USE_BITS_PER_SEC, useBits).apply()
        _useBitsPerSec.value = useBits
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
        return Triple(
            prefs.getString(KEY_WIDGET_ST_TOTAL, "0m") ?: "0m",
            prefs.getString(KEY_WIDGET_ST_IDLE, "No data yet") ?: "No data yet",
            prefs.getString(KEY_WIDGET_ST_APPS, "Tap to grant Usage Access") ?: "Tap to grant Usage Access"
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
        private const val KEY_TOP_BAR_ALIGN = "top_bar_align"
        private const val KEY_TOP_BAR_X_DP = "top_bar_x_dp"
        private const val KEY_TOP_BAR_Y_DP = "top_bar_y_dp"
        private const val KEY_TOP_BAR_PILL_BG = "top_bar_pill_bg"
        private const val KEY_TOP_BAR_TEXT_SP = "top_bar_text_sp"
        private const val KEY_EXCLUDE_LAUNCHERS = "exclude_launchers"
        private const val KEY_IDLE_MIN_MINUTES = "idle_min_minutes"
        private const val KEY_USE_BITS_PER_SEC = "use_bits_per_sec"
        private const val KEY_NETWORK_HISTORY_JSON = "network_history_json"
        private const val KEY_WIDGET_ST_TOTAL = "widget_st_total"
        private const val KEY_WIDGET_ST_IDLE = "widget_st_idle"
        private const val KEY_WIDGET_ST_APPS = "widget_st_apps"
    }
}
