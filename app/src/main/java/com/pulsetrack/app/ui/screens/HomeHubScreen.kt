package com.pulsetrack.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.DailyScreenTimeSummary
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.data.preferences.SpeedUnitMode
import com.pulsetrack.app.ui.components.PulseSwitch
import com.pulsetrack.app.ui.components.SoftCard
import com.pulsetrack.app.ui.components.UsageAccessBanner
import com.pulsetrack.app.ui.theme.LocalPulsePalette
import com.pulsetrack.app.ui.theme.ThemeMode
import com.pulsetrack.app.util.Formatters

@Composable
fun HomeHubScreen(
    themeMode: ThemeMode,
    hasUsagePermission: Boolean,
    hasOverlayPermission: Boolean,
    liveNotificationEnabled: Boolean,
    speedUnitMode: SpeedUnitMode,
    screenTime: DailyScreenTimeSummary?,
    liveSpeed: LiveNetworkSpeed,
    dataUsage: DataUsageSummary,
    onGrantUsagePermission: () -> Unit,
    onToggleLiveNotification: (Boolean) -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenNetworkData: () -> Unit,
    onOpenTopBarWidgets: () -> Unit
) {
    val palette = LocalPulsePalette.current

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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "PulseTrack",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Tap any module to inspect & configure",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onOpenThemePicker,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Theme Mode",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = themeMode.displayName,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (!hasUsagePermission) {
            item {
                UsageAccessBanner(onGrantClick = onGrantUsagePermission)
            }
        }

        // Section 1: Screen Time & Daily Timeline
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

                    Spacer(Modifier.height(14.dp))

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
                        Spacer(Modifier.height(10.dp))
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

        // Section 2: Live Network Speed & Data Usage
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

                    Spacer(Modifier.height(14.dp))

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
                                        text = Formatters.formatSpeed(liveSpeed.downloadBytesPerSec, speedUnitMode),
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
                                        text = Formatters.formatSpeed(liveSpeed.uploadBytesPerSec, speedUnitMode),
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

        // Section 3: Top Bar Live Speed & Home Screen Widgets
        item {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenTopBarWidgets
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.warningSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Widgets,
                                    contentDescription = null,
                                    tint = palette.uploadAccent
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Top Bar & Widgets",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (hasOverlayPermission) {
                                        "Status bar speed pill + 3 full-width widgets"
                                    } else {
                                        "Tap to enable status bar speed & add widgets"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        IconButton(onClick = onOpenTopBarWidgets) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open Top Bar & Widgets",
                                tint = palette.uploadAccent
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceVariant)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Top Bar Live Speed",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (liveNotificationEnabled) {
                                    if (hasOverlayPermission) "Active next to battery/signals" else "Active in status bar left"
                                } else {
                                    "Off — tap switch or use widget shortcut"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        PulseSwitch(
                            checked = liveNotificationEnabled,
                            onCheckedChange = onToggleLiveNotification
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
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
