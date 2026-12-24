package com.pulsetrack.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsetrack.app.data.preferences.CapsuleVerticalZone
import com.pulsetrack.app.data.preferences.SpeedUnitMode
import com.pulsetrack.app.data.preferences.TopBarAlignment
import com.pulsetrack.app.ui.components.PulseSwitch
import com.pulsetrack.app.ui.components.SoftCard
import com.pulsetrack.app.ui.theme.LocalPulsePalette
import com.pulsetrack.app.ui.theme.ThemeMode
import com.pulsetrack.app.widget.LiveSpeedWidgetProvider
import com.pulsetrack.app.widget.NetworkDataWidgetProvider
import com.pulsetrack.app.widget.ScreenTimeWidgetProvider
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TopBarWidgetsScreen(
    themeMode: ThemeMode,
    liveNotificationEnabled: Boolean,
    stickyNotification: Boolean,
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    capsuleVerticalZone: CapsuleVerticalZone,
    topBarAlignment: TopBarAlignment,
    topBarXOffsetDp: Int,
    topBarYOffsetDp: Int,
    topBarCameraGapDp: Int,
    topBarFixedWidth: Boolean,
    topBarPillBg: Boolean,
    topBarTextSizeSp: Int,
    speedUnitMode: SpeedUnitMode,
    onToggleLiveNotification: (Boolean) -> Unit,
    onToggleStickyNotification: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onChangeVerticalZone: (CapsuleVerticalZone) -> Unit,
    onChangeAlignment: (TopBarAlignment) -> Unit,
    onChangeXOffset: (Int) -> Unit,
    onChangeYOffset: (Int) -> Unit,
    onChangeCameraGap: (Int) -> Unit,
    onToggleFixedWidth: (Boolean) -> Unit,
    onTogglePillBg: (Boolean) -> Unit,
    onChangeTextSize: (Int) -> Unit,
    onChangeSpeedUnitMode: (SpeedUnitMode) -> Unit,
    onResetPosition: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onWidgetPinnedFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Header with Settings button inside Top Bar & Widgets section
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }
                Column {
                    Text(
                        text = "Top Bar & Widgets",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Capsule placement, notification & widgets",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            IconButton(onClick = { showSettings = true }) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Top Bar & Widget Settings",
                    tint = palette.textPrimary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasOverlayPermission) {
                item {
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = palette.warningSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.warningText.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = palette.warningText
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show Speed Capsule on Screen",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.warningText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Allow \"Display over other apps\" so ↓ Download & ↑ Upload capsules can float at Top, Middle, or Bottom.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.warningText.copy(alpha = 0.9f)
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = onRequestOverlayPermission,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.warningText,
                                        contentColor = palette.surfaceElevated
                                    )
                                ) {
                                    Text("Allow Overlay Permission")
                                }
                            }
                        }
                    }
                }
            }

            if (!hasNotificationPermission) {
                item {
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = palette.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notification Permission",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Optional for live speed notification in shade.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            FilledTonalButton(onClick = onRequestNotificationPermission) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            // Master Toggle + Sticky Notification Toggle
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = palette.networkAccent
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Floating Speed Capsule",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Show live ↓/↑ speed capsule on screen",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            PulseSwitch(
                                checked = liveNotificationEnabled,
                                onCheckedChange = onToggleLiveNotification
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsPaused,
                                    contentDescription = null,
                                    tint = palette.screenAccent
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Sticky Shade Notification",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (stickyNotification) {
                                            "Pinned with live ↓/↑ speed in notification panel"
                                        } else {
                                            "Off — keeps notification panel clean"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            PulseSwitch(
                                checked = stickyNotification,
                                onCheckedChange = onToggleStickyNotification
                            )
                        }
                    }
                }
            }

            // Position (Top / Middle / Bottom + Left / Center / Right + Spacing Sliders)
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Speed Capsule Position & Spacing",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Place the ↓/↑ capsule at Top, Middle, or Bottom and adjust horizontal, vertical & center camera spacing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = "Vertical Screen Zone",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CapsuleVerticalZone.entries.forEach { zone ->
                                FilterChip(
                                    selected = capsuleVerticalZone == zone,
                                    onClick = { onChangeVerticalZone(zone) },
                                    label = { Text(zone.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Horizontal Alignment",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TopBarAlignment.entries.forEach { align ->
                                FilterChip(
                                    selected = topBarAlignment == align,
                                    onClick = { onChangeAlignment(align) },
                                    label = { Text(align.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Space Between ↓ & ↑ (Camera Gap): ${topBarCameraGapDp} dp",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Slider(
                            value = topBarCameraGapDp.toFloat(),
                            onValueChange = { onChangeCameraGap(it.roundToInt()) },
                            valueRange = 0f..180f
                        )

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (topBarAlignment == TopBarAlignment.CENTER) {
                                "Horizontal Shift (Left / Right): ${topBarXOffsetDp} dp"
                            } else {
                                "Horizontal Edge Spacing: ${topBarXOffsetDp} dp"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Slider(
                            value = topBarXOffsetDp.toFloat(),
                            onValueChange = { onChangeXOffset(it.roundToInt()) },
                            valueRange = if (topBarAlignment == TopBarAlignment.CENTER) -180f..180f else 0f..220f
                        )

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (capsuleVerticalZone) {
                                CapsuleVerticalZone.TOP -> "Vertical Spacing from Top: ${topBarYOffsetDp} dp"
                                CapsuleVerticalZone.MIDDLE -> "Vertical Offset from Center: ${topBarYOffsetDp} dp"
                                CapsuleVerticalZone.BOTTOM -> "Vertical Spacing from Bottom: ${topBarYOffsetDp} dp"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Slider(
                            value = topBarYOffsetDp.toFloat(),
                            onValueChange = { onChangeYOffset(it.roundToInt()) },
                            valueRange = -150f..250f
                        )
                    }
                }
            }

            // 3 Full-Width Home Screen Widgets
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Full-Width Home Screen Widgets",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Compact 1-row widgets. Live Speed widget includes a Top Bar ON/OFF shortcut button.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))

                        WidgetPinItem(
                            title = "Live Speed & Top Bar Widget",
                            subtitle = "↓/↑ speed + network total + Top Bar toggle + Refresh",
                            icon = Icons.Rounded.Wifi,
                            accent = palette.networkAccent,
                            onPin = {
                                pinWidget(context, LiveSpeedWidgetProvider::class.java, "Live Speed", onWidgetPinnedFeedback)
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        WidgetPinItem(
                            title = "Connected Network Data Widget",
                            subtitle = "Connected network Rx/Tx/Total + Today split + Refresh",
                            icon = Icons.Rounded.DataUsage,
                            accent = palette.uploadAccent,
                            onPin = {
                                pinWidget(context, NetworkDataWidgetProvider::class.java, "Network Data", onWidgetPinnedFeedback)
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        WidgetPinItem(
                            title = "Screen Time & Idle Widget",
                            subtitle = "Today's usage, idle stretch, top apps + Refresh",
                            icon = Icons.Rounded.PhoneAndroid,
                            accent = palette.screenAccent,
                            onPin = {
                                pinWidget(context, ScreenTimeWidgetProvider::class.java, "Screen Time", onWidgetPinnedFeedback)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = settingsSheetState,
            containerColor = palette.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Top Bar & Widget Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sticky Shade Notification",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Pin live ↓/↑ speed in notification panel",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        PulseSwitch(
                            checked = stickyNotification,
                            onCheckedChange = onToggleStickyNotification
                        )
                    }
                }

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fixed Width Pills (No Resizing)",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Keeps ↓ & ↑ pills steady when speed changes",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        PulseSwitch(
                            checked = topBarFixedWidth,
                            onCheckedChange = onToggleFixedWidth
                        )
                    }
                }

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dark Pill Background",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Turn off for transparent text with drop shadow",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        PulseSwitch(
                            checked = topBarPillBg,
                            onCheckedChange = onTogglePillBg
                        )
                    }
                }

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Speed Unit Format",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SpeedUnitMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = speedUnitMode == mode,
                                    onClick = { onChangeSpeedUnitMode(mode) },
                                    label = { Text(mode.shortLabel) }
                                )
                            }
                        }
                    }
                }

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Top Bar Text Size: ${topBarTextSizeSp} sp",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Slider(
                            value = topBarTextSizeSp.toFloat(),
                            onValueChange = { onChangeTextSize(it.roundToInt()) },
                            valueRange = 8f..14f,
                            steps = 5
                        )
                    }
                }

                FilledTonalButton(
                    onClick = {
                        showSettings = false
                        onOpenThemePicker()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Widget & App Theme: ${themeMode.displayName}")
                }

                FilledTonalButton(
                    onClick = onResetPosition,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Capsule Position to Default")
                }

                FilledTonalButton(
                    onClick = {
                        showSettings = false
                        onRequestOverlayPermission()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Manage Display Over Other Apps Permission")
                }
            }
        }
    }
}

@Composable
private fun WidgetPinItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onPin: () -> Unit
) {
    val palette = LocalPulsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        FilledTonalButton(
            onClick = onPin,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text("Add")
        }
    }
}

private fun pinWidget(
    context: android.content.Context,
    providerClass: Class<*>,
    label: String,
    onFeedback: (String) -> Unit
) {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
        val component = ComponentName(context, providerClass)
        val requested = appWidgetManager.requestPinAppWidget(component, null, null)
        if (!requested) {
            onFeedback("Long-press home screen -> Widgets -> PulseTrack to add $label Widget.")
        }
    } else {
        onFeedback("Long-press home screen -> Widgets -> PulseTrack to add $label Widget.")
    }
}
