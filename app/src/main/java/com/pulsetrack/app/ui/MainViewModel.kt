package com.pulsetrack.app.ui

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulsetrack.app.PulseTrackApp
import com.pulsetrack.app.data.model.DailyScreenTimeSummary
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.ui.theme.ThemeMode
import com.pulsetrack.app.util.Formatters
import com.pulsetrack.app.util.PermissionHelper
import com.pulsetrack.app.widget.WidgetRefresher
import com.pulsetrack.app.widget.WidgetScheduleManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PulseTrackApp
    private val preferences = app.preferences
    private val usageEngine = app.usageTimeEngine
    private val networkEngine = app.networkMonitorEngine
    private val dataEngine = app.dataUsageEngine

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
    val liveNotificationEnabled: StateFlow<Boolean> = preferences.liveNotificationEnabled
    val liveSpeed: StateFlow<LiveNetworkSpeed> = networkEngine.liveSpeed

    private val _selectedDayOffset = MutableStateFlow(0)
    val selectedDayOffset: StateFlow<Int> = _selectedDayOffset.asStateFlow()

    private val _screenTime = MutableStateFlow<DailyScreenTimeSummary?>(null)
    val screenTime: StateFlow<DailyScreenTimeSummary?> = _screenTime.asStateFlow()

    private val _isLoadingScreenTime = MutableStateFlow(false)
    val isLoadingScreenTime: StateFlow<Boolean> = _isLoadingScreenTime.asStateFlow()

    private val _dataUsage = MutableStateFlow(DataUsageSummary())
    val dataUsage: StateFlow<DataUsageSummary> = _dataUsage.asStateFlow()

    private val _speedHistory = MutableStateFlow<List<Pair<Long, Long>>>(emptyList())
    val speedHistory: StateFlow<List<Pair<Long, Long>>> = _speedHistory.asStateFlow()

    private val _hasUsagePermission = MutableStateFlow(PermissionHelper.hasUsageStatsPermission(app))
    val hasUsagePermission: StateFlow<Boolean> = _hasUsagePermission.asStateFlow()

    private val _hasWifiNamePermission = MutableStateFlow(PermissionHelper.hasWifiNamePermission(app))
    val hasWifiNamePermission: StateFlow<Boolean> = _hasWifiNamePermission.asStateFlow()

    init {
        networkEngine.startMonitoring()

        viewModelScope.launch {
            liveSpeed.collect { sample ->
                if (sample.sampledAtMs > 0L) {
                    val updated = (_speedHistory.value + (sample.downloadBytesPerSec to sample.uploadBytesPerSec))
                        .takeLast(32)
                    _speedHistory.value = updated
                }
            }
        }

        viewModelScope.launch {
            while (isActive) {
                refreshDataUsage()
                delay(4_000L)
            }
        }

        refreshAll()
    }

    fun refreshPermissions() {
        _hasUsagePermission.value = PermissionHelper.hasUsageStatsPermission(app)
        _hasWifiNamePermission.value = PermissionHelper.hasWifiNamePermission(app)
        networkEngine.refreshNetworkMetadata()
    }

    fun refreshAll() {
        refreshPermissions()
        loadScreenTime(_selectedDayOffset.value)
        viewModelScope.launch {
            refreshDataUsage()
            WidgetRefresher.refreshAll(app)
        }
    }

    fun selectDay(dayOffset: Int) {
        _selectedDayOffset.value = dayOffset
        loadScreenTime(dayOffset)
    }

    fun loadScreenTime(dayOffset: Int = _selectedDayOffset.value) {
        viewModelScope.launch {
            _isLoadingScreenTime.value = true
            val summary = usageEngine.loadDailySummary(dayOffset)
            _screenTime.value = summary

            if (dayOffset == 0 && summary.hasUsagePermission) {
                val topAppsText = summary.apps.take(3).joinToString("\n") {
                    "${it.appName}: ${Formatters.formatDurationCompact(it.totalDurationMs)}"
                }.ifBlank { "No app usage recorded yet" }
                val idleText = summary.longestIdleBlock?.let {
                    "Idle ${Formatters.formatDurationCompact(it.durationMs)} (${Formatters.formatTimeRange(it.startMs, it.endMs)})"
                } ?: "Idle ${Formatters.formatDurationCompact(summary.totalIdleMs)}"

                preferences.saveWidgetScreenTimeSnapshot(
                    totalText = Formatters.formatDuration(summary.totalScreenTimeMs),
                    idleText = idleText,
                    topAppsSummary = topAppsText
                )
                WidgetRefresher.refreshScreenTimeWidgets(app)
            }
            _isLoadingScreenTime.value = false
        }
    }

    suspend fun refreshDataUsage() {
        val current = networkEngine.liveSpeed.value
        val sessionBytes = networkEngine.connectedSessionBytes.value
        val summary = dataEngine.loadSummary(
            connectedNetworkName = current.networkName,
            connectedNetworkKey = current.networkKey,
            connectedNetworkType = current.networkType,
            connectedSessionBytes = sessionBytes
        )
        _dataUsage.value = summary
    }

    fun setThemeMode(mode: ThemeMode) {
        preferences.setThemeMode(mode)
        WidgetRefresher.refreshAll(app)
    }

    fun setLiveNotification(enabled: Boolean) {
        preferences.setLiveNotificationEnabled(enabled)
        WidgetScheduleManager.syncMonitoringState(app)
    }

    fun clearNetworkHistory() {
        preferences.clearNetworkHistory()
        viewModelScope.launch {
            refreshDataUsage()
            WidgetRefresher.refreshNetworkWidgets(app)
        }
    }

    fun getAppIcon(packageName: String): ImageBitmap? = usageEngine.resolveAppIconBitmap(packageName)

    override fun onCleared() {
        super.onCleared()
        // Keep engine running only if widgets or live notification need background service
        WidgetScheduleManager.syncMonitoringState(app)
    }
}
