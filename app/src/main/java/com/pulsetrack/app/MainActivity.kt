package com.pulsetrack.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pulsetrack.app.ui.MainViewModel
import com.pulsetrack.app.ui.components.ThemePickerSheet
import com.pulsetrack.app.ui.screens.HomeHubScreen
import com.pulsetrack.app.ui.screens.NetworkDataScreen
import com.pulsetrack.app.ui.screens.ScreenTimeScreen
import com.pulsetrack.app.ui.screens.TopBarWidgetsScreen
import com.pulsetrack.app.ui.theme.LocalPulsePalette
import com.pulsetrack.app.ui.theme.PulseTrackTheme
import com.pulsetrack.app.util.PermissionHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTarget = intent?.getStringExtra(EXTRA_START_DESTINATION)

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val hasUsagePermission by viewModel.hasUsagePermission.collectAsStateWithLifecycle()
            val hasWifiNamePermission by viewModel.hasWifiNamePermission.collectAsStateWithLifecycle()
            val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
            val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
            val selectedDayOffset by viewModel.selectedDayOffset.collectAsStateWithLifecycle()
            val screenTime by viewModel.screenTime.collectAsStateWithLifecycle()
            val isLoadingScreenTime by viewModel.isLoadingScreenTime.collectAsStateWithLifecycle()
            val liveSpeed by viewModel.liveSpeed.collectAsStateWithLifecycle()
            val speedHistory by viewModel.speedHistory.collectAsStateWithLifecycle()
            val dataUsage by viewModel.dataUsage.collectAsStateWithLifecycle()
            val liveNotificationEnabled by viewModel.liveNotificationEnabled.collectAsStateWithLifecycle()
            val stickyNotification by viewModel.stickyNotification.collectAsStateWithLifecycle()

            val capsuleVerticalZone by viewModel.capsuleVerticalZone.collectAsStateWithLifecycle()
            val topBarAlignment by viewModel.topBarAlignment.collectAsStateWithLifecycle()
            val topBarXOffsetDp by viewModel.topBarXOffsetDp.collectAsStateWithLifecycle()
            val topBarYOffsetDp by viewModel.topBarYOffsetDp.collectAsStateWithLifecycle()
            val topBarCameraGapDp by viewModel.topBarCameraGapDp.collectAsStateWithLifecycle()
            val topBarFixedWidth by viewModel.topBarFixedWidth.collectAsStateWithLifecycle()
            val topBarPillBg by viewModel.topBarPillBg.collectAsStateWithLifecycle()
            val topBarTextSizeSp by viewModel.topBarTextSizeSp.collectAsStateWithLifecycle()
            val excludeLaunchers by viewModel.excludeLaunchers.collectAsStateWithLifecycle()
            val idleMinMinutes by viewModel.idleMinMinutes.collectAsStateWithLifecycle()
            val speedUnitMode by viewModel.speedUnitMode.collectAsStateWithLifecycle()

            var showThemePicker by remember { mutableStateOf(false) }
            val navController = rememberNavController()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            val wifiPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.refreshPermissions()
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                viewModel.refreshPermissions()
                viewModel.setLiveNotification(true)
            }

            fun enableTopBarSpeedFlow(enabled: Boolean) {
                if (enabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !PermissionHelper.hasNotificationPermission(this@MainActivity)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.setLiveNotification(enabled)
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshAll()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(initialTarget) {
                when (initialTarget) {
                    ROUTE_SCREEN_TIME -> navController.navigate(ROUTE_SCREEN_TIME)
                    ROUTE_NETWORK_DATA -> navController.navigate(ROUTE_NETWORK_DATA)
                    ROUTE_TOP_BAR_WIDGETS -> navController.navigate(ROUTE_TOP_BAR_WIDGETS)
                }
            }

            PulseTrackTheme(themeMode = themeMode) {
                val palette = LocalPulsePalette.current
                Scaffold(
                    containerColor = palette.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME
                        ) {
                            composable(ROUTE_HOME) {
                                HomeHubScreen(
                                    themeMode = themeMode,
                                    hasUsagePermission = hasUsagePermission,
                                    hasOverlayPermission = hasOverlayPermission,
                                    liveNotificationEnabled = liveNotificationEnabled,
                                    speedUnitMode = speedUnitMode,
                                    screenTime = screenTime,
                                    liveSpeed = liveSpeed,
                                    dataUsage = dataUsage,
                                    onGrantUsagePermission = {
                                        PermissionHelper.openUsageAccessSettings(this@MainActivity)
                                    },
                                    onToggleLiveNotification = ::enableTopBarSpeedFlow,
                                    onOpenThemePicker = { showThemePicker = true },
                                    onOpenScreenTime = { navController.navigate(ROUTE_SCREEN_TIME) },
                                    onOpenNetworkData = { navController.navigate(ROUTE_NETWORK_DATA) },
                                    onOpenTopBarWidgets = { navController.navigate(ROUTE_TOP_BAR_WIDGETS) }
                                )
                            }

                            composable(ROUTE_SCREEN_TIME) {
                                ScreenTimeScreen(
                                    summary = screenTime,
                                    selectedDayOffset = selectedDayOffset,
                                    isLoading = isLoadingScreenTime,
                                    hasUsagePermission = hasUsagePermission,
                                    excludeLaunchers = excludeLaunchers,
                                    idleMinMinutes = idleMinMinutes,
                                    onToggleExcludeLaunchers = viewModel::setExcludeLaunchers,
                                    onChangeIdleMinMinutes = viewModel::setIdleMinMinutes,
                                    onSelectDay = viewModel::selectDay,
                                    onRefresh = { viewModel.loadScreenTime() },
                                    onGrantPermission = {
                                        PermissionHelper.openUsageAccessSettings(this@MainActivity)
                                    },
                                    onForceStopApp = { pkg ->
                                        PermissionHelper.openAppDetailsForForceStop(this@MainActivity, pkg)
                                    },
                                    onBack = { navController.popBackStack() },
                                    appIconProvider = viewModel::getAppIcon
                                )
                            }

                            composable(ROUTE_NETWORK_DATA) {
                                NetworkDataScreen(
                                    liveSpeed = liveSpeed,
                                    speedHistory = speedHistory,
                                    dataUsage = dataUsage,
                                    hasUsagePermission = hasUsagePermission,
                                    hasWifiNamePermission = hasWifiNamePermission,
                                    speedUnitMode = speedUnitMode,
                                    onChangeSpeedUnitMode = viewModel::setSpeedUnitMode,
                                    onRequestWifiNamePermission = {
                                        val perms = buildList {
                                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                add(Manifest.permission.NEARBY_WIFI_DEVICES)
                                            }
                                        }.toTypedArray()
                                        wifiPermissionLauncher.launch(perms)
                                    },
                                    onGrantUsagePermission = {
                                        PermissionHelper.openUsageAccessSettings(this@MainActivity)
                                    },
                                    onClearNetworkHistory = viewModel::clearNetworkHistory,
                                    onForceStopApp = { pkg ->
                                        PermissionHelper.openAppDetailsForForceStop(this@MainActivity, pkg)
                                    },
                                    onBack = { navController.popBackStack() },
                                    appIconProvider = viewModel::getAppIcon
                                )
                            }

                            composable(ROUTE_TOP_BAR_WIDGETS) {
                                TopBarWidgetsScreen(
                                    themeMode = themeMode,
                                    liveNotificationEnabled = liveNotificationEnabled,
                                    stickyNotification = stickyNotification,
                                    hasOverlayPermission = hasOverlayPermission,
                                    hasNotificationPermission = hasNotificationPermission,
                                    capsuleVerticalZone = capsuleVerticalZone,
                                    topBarAlignment = topBarAlignment,
                                    topBarXOffsetDp = topBarXOffsetDp,
                                    topBarYOffsetDp = topBarYOffsetDp,
                                    topBarCameraGapDp = topBarCameraGapDp,
                                    topBarFixedWidth = topBarFixedWidth,
                                    topBarPillBg = topBarPillBg,
                                    topBarTextSizeSp = topBarTextSizeSp,
                                    speedUnitMode = speedUnitMode,
                                    onToggleLiveNotification = ::enableTopBarSpeedFlow,
                                    onToggleStickyNotification = viewModel::setStickyNotification,
                                    onRequestOverlayPermission = {
                                        PermissionHelper.openOverlaySettings(this@MainActivity)
                                    },
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onChangeVerticalZone = viewModel::setCapsuleVerticalZone,
                                    onChangeAlignment = viewModel::setTopBarAlignment,
                                    onChangeXOffset = viewModel::setTopBarXOffsetDp,
                                    onChangeYOffset = viewModel::setTopBarYOffsetDp,
                                    onChangeCameraGap = viewModel::setTopBarCameraGapDp,
                                    onToggleFixedWidth = viewModel::setTopBarFixedWidth,
                                    onTogglePillBg = viewModel::setTopBarPillBg,
                                    onChangeTextSize = viewModel::setTopBarTextSizeSp,
                                    onChangeSpeedUnitMode = viewModel::setSpeedUnitMode,
                                    onResetPosition = viewModel::resetTopBarPosition,
                                    onOpenThemePicker = { showThemePicker = true },
                                    onWidgetPinnedFeedback = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    if (showThemePicker) {
                        ThemePickerSheet(
                            currentMode = themeMode,
                            onSelectMode = {
                                viewModel.setThemeMode(it)
                                showThemePicker = false
                            },
                            onDismiss = { showThemePicker = false }
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val ROUTE_HOME = "home"
        const val ROUTE_SCREEN_TIME = "screen_time"
        const val ROUTE_NETWORK_DATA = "network_data"
        const val ROUTE_TOP_BAR_WIDGETS = "top_bar_widgets"
        const val EXTRA_START_DESTINATION = "start_destination"
    }
}
