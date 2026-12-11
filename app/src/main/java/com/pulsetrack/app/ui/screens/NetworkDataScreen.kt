package com.pulsetrack.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsetrack.app.data.model.ActiveNetworkType
import com.pulsetrack.app.data.model.AppDataUsageItem
import com.pulsetrack.app.data.model.DataUsageSummary
import com.pulsetrack.app.data.model.LiveNetworkSpeed
import com.pulsetrack.app.data.model.NetworkHistoryItem
import com.pulsetrack.app.data.preferences.SpeedUnitMode
import com.pulsetrack.app.ui.components.AppIconImage
import com.pulsetrack.app.ui.components.LiveSpeedSparkline
import com.pulsetrack.app.ui.components.SoftCard
import com.pulsetrack.app.ui.components.UsageAccessBanner
import com.pulsetrack.app.ui.theme.LocalPulsePalette
import com.pulsetrack.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NetworkDataScreen(
    liveSpeed: LiveNetworkSpeed,
    speedHistory: List<Pair<Long, Long>>,
    dataUsage: DataUsageSummary,
    hasUsagePermission: Boolean,
    hasWifiNamePermission: Boolean,
    speedUnitMode: SpeedUnitMode,
    onChangeSpeedUnitMode: (SpeedUnitMode) -> Unit,
    onRequestWifiNamePermission: () -> Unit,
    onGrantUsagePermission: () -> Unit,
    onClearNetworkHistory: () -> Unit,
    onForceStopApp: (String) -> Unit,
    onBack: () -> Unit,
    appIconProvider: (String) -> ImageBitmap?
) {
    val palette = LocalPulsePalette.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Per-Network, 1 = Per-App
    var showSettings by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Header with Settings button inside Network & Data section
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
                        text = "Network Speed & Data",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${liveSpeed.networkType.label} • ${liveSpeed.networkName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.networkAccent
                    )
                }
            }
            IconButton(onClick = { showSettings = true }) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Network & Data Settings",
                    tint = palette.textPrimary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasUsagePermission) {
                item {
                    UsageAccessBanner(onGrantClick = onGrantUsagePermission)
                }
            }

            if (liveSpeed.networkType == ActiveNetworkType.WIFI && !hasWifiNamePermission) {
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
                                    text = "Show Exact Wi-Fi Name (SSID)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Android requires Location / Nearby Wi-Fi permission to track each Wi-Fi network separately by name.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            FilledTonalButton(onClick = onRequestWifiNamePermission) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            // Live Speedometer Card + Sparkline
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (liveSpeed.networkType == ActiveNetworkType.MOBILE) {
                                        Icons.Rounded.CellTower
                                    } else {
                                        Icons.Rounded.Wifi
                                    },
                                    contentDescription = null,
                                    tint = palette.networkAccent
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Real-Time Speed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                            }
                            liveSpeed.linkSpeedMbps?.let { link ->
                                Text(
                                    text = "Link $link Mbps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textMuted
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SoftCard(
                                modifier = Modifier.weight(1f),
                                containerColor = palette.networkAccentSoft
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = palette.downloadAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Download",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = Formatters.formatSpeed(liveSpeed.downloadBytesPerSec, speedUnitMode),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = palette.downloadAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            SoftCard(
                                modifier = Modifier.weight(1f),
                                containerColor = palette.surfaceVariant
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = palette.uploadAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Upload",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = Formatters.formatSpeed(liveSpeed.uploadBytesPerSec, speedUnitMode),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = palette.uploadAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        LiveSpeedSparkline(samples = speedHistory)
                    }
                }
            }

            // Connected Network Specific Usage Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Connected Network Total",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dataUsage.connectedNetworkName,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary
                            )
                            Text(
                                text = Formatters.formatBytes(dataUsage.connectedNetworkTotalBytes),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.networkAccent
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "↓ Received: ${Formatters.formatBytes(dataUsage.connectedNetworkRxBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "↑ Sent: ${Formatters.formatBytes(dataUsage.connectedNetworkTxBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Current session: ${Formatters.formatBytes(dataUsage.connectedSessionBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            // Today & 30-Day Wi-Fi vs Mobile Data Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SoftCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Wi-Fi Usage", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Today: ${Formatters.formatBytes(dataUsage.todayWifiTotalBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.networkAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "30 days: ${Formatters.formatBytes(dataUsage.monthWifiBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    SoftCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Mobile Data", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Today: ${Formatters.formatBytes(dataUsage.todayMobileTotalBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.uploadAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "30 days: ${Formatters.formatBytes(dataUsage.monthMobileBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Tabs: Saved Networks | Per-App Data
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = palette.surfaceElevated,
                    contentColor = palette.networkAccent,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("By Network (${dataUsage.perNetworkTotals.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Per-App Today (${dataUsage.perAppData.size})") }
                    )
                }
            }

            if (selectedTab == 0) {
                if (dataUsage.perNetworkTotals.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Network totals will accumulate automatically as you browse.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                } else {
                    items(dataUsage.perNetworkTotals, key = { it.networkKey }) { net ->
                        NetworkHistoryRow(net)
                    }
                }
            } else {
                if (dataUsage.perAppData.isEmpty()) {
                    item {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No app data usage recorded today yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                } else {
                    items(dataUsage.perAppData, key = { it.uid }) { app ->
                        AppDataRow(
                            item = app,
                            icon = appIconProvider(app.packageName),
                            onForceStop = { onForceStopApp(app.packageName) }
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
                    text = "Network & Data Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Speed Unit Format",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Applies to app, widgets & top status bar",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))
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

                FilledTonalButton(
                    onClick = {
                        showSettings = false
                        onRequestWifiNamePermission()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Allow Wi-Fi Network Name (SSID) Access")
                }

                FilledTonalButton(
                    onClick = {
                        showSettings = false
                        onGrantUsagePermission()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Manage Usage Access Permission")
                }

                FilledTonalButton(
                    onClick = {
                        onClearNetworkHistory()
                        showSettings = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = palette.warningSoft,
                        contentColor = palette.warningText
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Saved Per-Network Totals")
                }
            }
        }
    }
}

@Composable
private fun NetworkHistoryRow(item: NetworkHistoryItem) {
    val palette = LocalPulsePalette.current
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.networkAccentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.networkType == ActiveNetworkType.MOBILE) {
                        Icons.Rounded.CellTower
                    } else {
                        Icons.Rounded.Wifi
                    },
                    contentDescription = null,
                    tint = palette.networkAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "↓ ${Formatters.formatBytes(item.rxBytes)}  •  ↑ ${Formatters.formatBytes(item.txBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Text(
                text = Formatters.formatBytes(item.totalBytes),
                style = MaterialTheme.typography.titleMedium,
                color = palette.networkAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AppDataRow(
    item: AppDataUsageItem,
    icon: ImageBitmap?,
    onForceStop: () -> Unit
) {
    val palette = LocalPulsePalette.current
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(bitmap = icon, contentDescription = item.appName, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "${Formatters.formatBytes(item.totalBytes)} • Wi-Fi ${Formatters.formatBytes(item.wifiBytes)} / Mob ${Formatters.formatBytes(item.mobileBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onForceStop,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = palette.warningSoft,
                    contentColor = palette.warningText
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Force Stop ${item.appName}",
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Stop", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
