package com.pulsetrack.app.ui

import android.app.Application
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pulsetrack.app.PulseTrackApp
import com.pulsetrack.app.data.model.DailyScreenTimeSummary
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.data.preferences.CapsuleVerticalZone
import com.pulsetrack.app.data.preferences.SpeedUnitMode
import com.pulsetrack.app.data.preferences.TopBarAlignment
import com.pulsetrack.app.service.NetworkMonitorService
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
    val stickyNotification: StateFlow<Boolean> = preferences.stickyNotification
    val capsuleVerticalZone: StateFlow<CapsuleVerticalZone> = preferences.capsuleVerticalZone
    val topBarAlignment: StateFlow<TopBarAlignment> = preferences.topBarAlignment
    val topBarXOffsetDp: StateFlow<Int> = preferences.topBarXOffsetDp
    val topBarYOffsetDp: StateFlow<Int> = preferences.topBarYOffsetDp
    val topBarCameraGapDp: StateFlow<Int> = preferences.topBarCameraGapDp
    val topBarFixedWidth: StateFlow<Boolean> = preferences.topBarFixedWidth
    val topBarPillBg: StateFlow<Boolean> = preferences.topBarPillBg
    val topBarTextSizeSp: StateFlow<Int> = preferences.topBarTextSizeSp
    val excludeLaunchers: StateFlow<Boolean> = preferences.excludeLaunchers
    val idleMinMinutes: StateFlow<Int> = preferences.idleMinMinutes
    val speedUnitMode: StateFlow<SpeedUnitMode> = preferences.speedUnitMode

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

    private val _hasOverlayPermission = MutableStateFlow(PermissionHelper.hasOverlayPermission(app))
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(PermissionHelper.hasNotificationPermission(app))
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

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
        _hasOverlayPermission.value = PermissionHelper.hasOverlayPermission(app)
        _hasNotificationPermission.value = PermissionHelper.hasNotificationPermission(app)
        networkEngine.refreshNetworkMetadata()
        syncOverlayServiceIfActive()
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
            val summary = usageEngine.loadDailySummary(
                dayOffset = dayOffset,
                excludeLaunchers = preferences.excludeLaunchers.value,
                minIdleMinutes = preferences.idleMinMinutes.value
            )
            _screenTime.value = summary

            if (dayOffset == 0 && summary.hasUsagePermission) {
                val topAppsText = summary.apps.take(3).joinToString(" • ") {
                    "${it.appName} ${Formatters.formatDurationCompact(it.totalDurationMs)}"
                }.ifBlank { "No app usage yet" }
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
        WidgetRefresher.refreshNetworkWidgets(app)
    }

    fun setStickyNotification(sticky: Boolean) {
        preferences.setStickyNotification(sticky)
        syncOverlayServiceIfActive()
    }

    fun setCapsuleVerticalZone(zone: CapsuleVerticalZone) {
        preferences.setCapsuleVerticalZone(zone)
        preferences.setTopBarYOffsetDp(if (zone == CapsuleVerticalZone.BOTTOM) 16 else 0)
        syncOverlayServiceIfActive()
    }

    fun setTopBarAlignment(alignment: TopBarAlignment) {
        preferences.setTopBarAlignment(alignment)
        if (alignment == TopBarAlignment.CENTER) {
            preferences.setTopBarXOffsetDp(0)
        } else if (preferences.topBarXOffsetDp.value < 0) {
            preferences.setTopBarXOffsetDp(12)
        }
        syncOverlayServiceIfActive()
    }

    fun setTopBarXOffsetDp(dp: Int) {
        preferences.setTopBarXOffsetDp(dp)
        syncOverlayServiceIfActive()
    }

    fun setTopBarYOffsetDp(dp: Int) {
        preferences.setTopBarYOffsetDp(dp)
        syncOverlayServiceIfActive()
    }

    fun setTopBarCameraGapDp(dp: Int) {
        preferences.setTopBarCameraGapDp(dp)
        syncOverlayServiceIfActive()
    }

    fun setTopBarFixedWidth(fixed: Boolean) {
        preferences.setTopBarFixedWidth(fixed)
        syncOverlayServiceIfActive()
    }

    fun setTopBarPillBg(enabled: Boolean) {
        preferences.setTopBarPillBg(enabled)
        syncOverlayServiceIfActive()
    }

    fun setTopBarTextSizeSp(sp: Int) {
        preferences.setTopBarTextSizeSp(sp)
        syncOverlayServiceIfActive()
    }

    fun resetTopBarPosition() {
        preferences.setCapsuleVerticalZone(CapsuleVerticalZone.TOP)
        preferences.setTopBarAlignment(TopBarAlignment.CENTER)
        preferences.setTopBarXOffsetDp(0)
        preferences.setTopBarYOffsetDp(0)
        preferences.setTopBarCameraGapDp(52)
        preferences.setTopBarFixedWidth(true)
        preferences.setTopBarPillBg(true)
        preferences.setTopBarTextSizeSp(10)
        syncOverlayServiceIfActive()
    }

    fun setExcludeLaunchers(exclude: Boolean) {
        preferences.setExcludeLaunchers(exclude)
        loadScreenTime(_selectedDayOffset.value)
    }

    fun setIdleMinMinutes(minutes: Int) {
        preferences.setIdleMinMinutes(minutes)
        loadScreenTime(_selectedDayOffset.value)
    }

    fun setSpeedUnitMode(mode: SpeedUnitMode) {
        preferences.setSpeedUnitMode(mode)
        WidgetRefresher.refreshNetworkWidgets(app)
        syncOverlayServiceIfActive()
    }

    fun clearNetworkHistory() {
        preferences.clearNetworkHistory()
        viewModelScope.launch {
            refreshDataUsage()
            WidgetRefresher.refreshNetworkWidgets(app)
        }
    }

    private fun syncOverlayServiceIfActive() {
        if (preferences.liveNotificationEnabled.value || WidgetScheduleManager.hasActiveNetworkWidgets(app)) {
            runCatching {
                ContextCompat.startForegroundService(
                    app,
                    Intent(app, NetworkMonitorService::class.java).apply {
                        action = NetworkMonitorService.ACTION_SYNC_OVERLAY
                    }
                )
            }
        }
    }

    fun getAppIcon(packageName: String): ImageBitmap? = usageEngine.resolveAppIconBitmap(packageName)

    override fun onCleared() {
        super.onCleared()
        WidgetScheduleManager.syncMonitoringState(app)
    }
}
