package com.pulsetrack.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.DailyScreenTimeSummary
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.ui.components.SoftCard
import com.pulsetrack.app.ui.components.UsageAccessBanner
import com.pulsetrack.app.ui.theme.LocalPulsePalette
import com.pulsetrack.app.ui.theme.ThemeMode
import com.pulsetrack.app.util.Formatters
import com.pulsetrack.app.widget.LiveSpeedWidgetProvider
import com.pulsetrack.app.widget.NetworkDataWidgetProvider
import com.pulsetrack.app.widget.ScreenTimeWidgetProvider

@Composable
fun HomeHubScreen(
    themeMode: ThemeMode,
    hasUsagePermission: Boolean,
    liveNotificationEnabled: Boolean,
    screenTime: DailyScreenTimeSummary?,
    liveSpeed: LiveNetworkSpeed,
    dataUsage: DataUsageSummary,
    onGrantUsagePermission: () -> Unit,
    onToggleLiveNotification: (Boolean) -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenNetworkData: () -> Unit,
    onWidgetPinnedFeedback: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "PulseTrack",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Choose a tracker to inspect full details",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                FilledTonalButton(
                    onClick = onOpenThemePicker,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Theme Mode",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(themeMode.displayName)
                }
            }
        }

        if (!hasUsagePermission) {
            item {
                UsageAccessBanner(onGrantClick = onGrantUsagePermission)
            }
        }

        // Module 1: Screen Time & Daily Timeline
        item {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenScreenTime
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.screenAccentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneAndroid,
                                    contentDescription = null,
                                    tint = palette.screenAccent
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Screen Time & Timeline",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Per-app usage, active hours & idle breaks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        IconButton(onClick = onOpenScreenTime) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Screen Time",
                                tint = palette.screenAccent
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "Today Active",
                            value = screenTime?.let { Formatters.formatDuration(it.totalScreenTimeMs) } ?: "--",
                            accent = palette.screenAccent,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Longest Idle",
                            value = screenTime?.longestIdleBlock?.let {
                                Formatters.formatDurationCompact(it.durationMs)
                            } ?: "--",
                            accent = palette.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Apps Used",
                            value = screenTime?.apps?.size?.toString() ?: "--",
                            accent = palette.screenAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    screenTime?.longestIdleBlock?.let { idle ->
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "Last rest: ${Formatters.formatTimeRange(idle.startMs, idle.endMs)} (${Formatters.formatDurationCompact(idle.durationMs)} unused)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Module 2: Live Network Speed & Data Usage
        item {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenNetworkData
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.networkAccentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = palette.networkAccent
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Network Speed & Data",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${liveSpeed.networkType.label} • ${liveSpeed.networkName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.networkAccent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        IconButton(onClick = onOpenNetworkData) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Network & Data",
                                tint = palette.networkAccent
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SoftCard(
                            modifier = Modifier.weight(1f),
                            containerColor = palette.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Download",
                                    tint = palette.downloadAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "Download",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = Formatters.formatSpeed(liveSpeed.downloadBytesPerSec),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        SoftCard(
                            modifier = Modifier.weight(1f),
                            containerColor = palette.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Upload",
                                    tint = palette.uploadAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "Upload",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = Formatters.formatSpeed(liveSpeed.uploadBytesPerSec),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (liveSpeed.networkType == ActiveNetworkType.NONE) {
                                "Not connected to any network"
                            } else {
                                "Used on ${dataUsage.connectedNetworkName}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = Formatters.formatBytes(dataUsage.connectedNetworkTotalBytes),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.networkAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Top Notification Bar Speed Meter Quick Toggle
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.networkAccentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = palette.networkAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Top Bar Live Speed",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Show ↓/↑ speed in status bar & notification",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Switch(
                        checked = liveNotificationEnabled,
                        onCheckedChange = onToggleLiveNotification
                    )
                }
            }
        }

        // Home Screen Widgets Section
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = palette.textSecondary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Home Screen Widgets",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Add separate widgets for Screen Time, Real-Time Speed, and Connected Network Usage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))

                    WidgetPinRow(
                        title = "Screen Time Widget",
                        subtitle = "Today's usage, idle gap & top apps",
                        icon = Icons.Rounded.PhoneAndroid,
                        accent = palette.screenAccent,
                        onPin = {
                            pinWidget(context, ScreenTimeWidgetProvider::class.java, "Screen Time", onWidgetPinnedFeedback)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    WidgetPinRow(
                        title = "Live Speed & Network Widget",
                        subtitle = "Real-time ↓/↑ speed + active network total",
                        icon = Icons.Rounded.Wifi,
                        accent = palette.networkAccent,
                        onPin = {
                            pinWidget(context, LiveSpeedWidgetProvider::class.java, "Live Speed", onWidgetPinnedFeedback)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    WidgetPinRow(
                        title = "Connected Network Data Widget",
                        subtitle = "Upload, download & total used on current network",
                        icon = Icons.Rounded.DataUsage,
                        accent = palette.uploadAccent,
                        onPin = {
                            pinWidget(context, NetworkDataWidgetProvider::class.java, "Network Data", onWidgetPinnedFeedback)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textMuted
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WidgetPinRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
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
            onFeedback("Long-press your home screen -> Widgets -> PulseTrack to add $label Widget.")
        }
    } else {
        onFeedback("Long-press your home screen -> Widgets -> PulseTrack to add $label Widget.")
    }
}
