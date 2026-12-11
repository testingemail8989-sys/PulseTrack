package com.pulsetrack.app.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.pulsetrack.app.data.model.AppSessionDetail
import com.pulsetrack.app.data.model.AppUsageItem
import com.pulsetrack.app.data.model.DailyScreenTimeSummary
import com.pulsetrack.app.data.model.TimelineBlock
import com.pulsetrack.app.ui.components.AppIconImage
import com.pulsetrack.app.ui.components.HourlyBarChart
import com.pulsetrack.app.ui.components.PulseSwitch
import com.pulsetrack.app.ui.components.SoftCard
import com.pulsetrack.app.ui.components.UsageAccessBanner
import com.pulsetrack.app.ui.theme.LocalPulsePalette
import com.pulsetrack.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTimeScreen(
    summary: DailyScreenTimeSummary?,
    selectedDayOffset: Int,
    isLoading: Boolean,
    hasUsagePermission: Boolean,
    excludeLaunchers: Boolean,
    idleMinMinutes: Int,
    onToggleExcludeLaunchers: (Boolean) -> Unit,
    onChangeIdleMinMinutes: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onRefresh: () -> Unit,
    onGrantPermission: () -> Unit,
    onForceStopApp: (String) -> Unit,
    onBack: () -> Unit,
    appIconProvider: (String) -> ImageBitmap?
) {
    val palette = LocalPulsePalette.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = By App, 1 = Daily Timeline
    var inspectedApp by remember { mutableStateOf<AppUsageItem?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Header with Settings button inside Screen Time section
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
                        text = "Screen Time",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = Formatters.formatDayLabel(selectedDayOffset),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            Row {
                IconButton(onClick = { showSettings = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Screen Time Settings",
                        tint = palette.textPrimary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = palette.screenAccent
                    )
                }
            }
        }

        // Day Selector (Today, Yesterday, past 7 days)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items((0 downTo -6).toList()) { offset ->
                val selected = offset == selectedDayOffset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectDay(offset) },
                    label = { Text(Formatters.formatDayLabel(offset)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.screenAccentSoft,
                        selectedLabelColor = palette.screenAccent
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (!hasUsagePermission) {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                UsageAccessBanner(onGrantClick = onGrantPermission)
            }
            return
        }

        if (isLoading && summary == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.screenAccent)
            }
            return
        }

        val data = summary ?: return

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // KPI Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SoftCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Active Time", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatDuration(data.totalScreenTimeMs),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.screenAccent
                            )
                        }
                    }
                    SoftCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Idle / Off", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatDuration(data.totalIdleMs),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary
                            )
                        }
                    }
                    SoftCard(modifier = Modifier.weight(0.75f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Unlocks", style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = data.unlockCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Overnight / Longest Idle Highlight
            data.longestIdleBlock?.let { idle ->
                item {
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = palette.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.screenAccentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = palette.screenAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Longest Unused / Idle Stretch",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${Formatters.formatTimeRange(idle.startMs, idle.endMs)} • ${Formatters.formatDuration(idle.durationMs)} not used",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 24-Hour Bar Chart
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "24-Hour Active vs Idle Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Highlighted bars show active screen time; muted slots show idle hours",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(Modifier.height(14.dp))
                        HourlyBarChart(buckets = data.hourlyBuckets)
                    }
                }
            }

            // Inner Tabs: By App | Daily Timeline
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = palette.surfaceElevated,
                    contentColor = palette.screenAccent,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Per-App (${data.apps.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Active & Idle Timeline") }
                    )
                }
            }

            if (selectedTab == 0) {
                if (data.apps.isEmpty()) {
                    item {
                        EmptyStateCard("No app usage recorded for this day yet.")
                    }
                } else {
                    items(data.apps, key = { it.packageName }) { app ->
                        AppUsageRow(
                            item = app,
                            icon = appIconProvider(app.packageName),
                            onClick = { inspectedApp = app }
                        )
                    }
                }
            } else {
                if (data.timelineBlocks.isEmpty()) {
                    item {
                        EmptyStateCard("No timeline events recorded for this day.")
                    }
                } else {
                    items(
                        items = data.timelineBlocks,
                        key = { block -> "${block.startMs}_${block.endMs}_${block.isActive}" }
                    ) { block ->
                        TimelineBlockRow(block = block)
                    }
                }
            }
        }
    }

    inspectedApp?.let { app ->
        val sessions = summary?.appSessions?.get(app.packageName).orEmpty()
        val appSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedApp = null },
            sheetState = appSheetState,
            containerColor = palette.surface
        ) {
            AppSessionsSheet(
                app = app,
                icon = appIconProvider(app.packageName),
                sessions = sessions,
                onForceStop = { onForceStopApp(app.packageName) }
            )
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Screen Time Settings",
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
                                text = "Exclude Home Launcher & System UI",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Keeps screen time focused on real apps",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        PulseSwitch(
                            checked = excludeLaunchers,
                            onCheckedChange = onToggleExcludeLaunchers
                        )
                    }
                }

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Minimum Idle Block Duration",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Only show unused stretches at least this long in Timeline",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 5, 10, 15).forEach { mins ->
                                FilterChip(
                                    selected = idleMinMinutes == mins,
                                    onClick = { onChangeIdleMinMinutes(mins) },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }
                }

                FilledTonalButton(
                    onClick = {
                        showSettings = false
                        onGrantPermission()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Manage Android Usage Access Permission")
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    item: AppUsageItem,
    icon: ImageBitmap?,
    onClick: () -> Unit
) {
    val palette = LocalPulsePalette.current
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(bitmap = icon, contentDescription = item.appName, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = Formatters.formatDuration(item.totalDurationMs),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.screenAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { item.percentage },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = palette.screenAccent,
                    trackColor = palette.surfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${item.sessionCount} session(s) • Last used ${Formatters.formatTime(item.lastUsedMs)} • Tap for exact times",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
private fun TimelineBlockRow(block: TimelineBlock) {
    val palette = LocalPulsePalette.current
    val bg = if (block.isActive) palette.surfaceElevated else palette.surfaceVariant
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = bg
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (block.isActive) palette.screenAccent else palette.idleBlock)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = Formatters.formatTimeRange(block.startMs, block.endMs),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = Formatters.formatDuration(block.durationMs),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (block.isActive) palette.screenAccent else palette.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (block.isActive) {
                        val list = block.appNames.take(3).joinToString(", ")
                        val extra = if (block.appNames.size > 3) " +${block.appNames.size - 3} more" else ""
                        "Active • $list$extra"
                    } else {
                        "Idle / Phone Not Used"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun AppSessionsSheet(
    app: AppUsageItem,
    icon: ImageBitmap?,
    sessions: List<AppSessionDetail>,
    onForceStop: () -> Unit
) {
    val palette = LocalPulsePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                AppIconImage(bitmap = icon, contentDescription = app.appName, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(app.appName, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        text = "${Formatters.formatDuration(app.totalDurationMs)} across ${sessions.size} session(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            FilledTonalButton(
                onClick = onForceStop,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = "Force Stop",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Stop")
            }
        }
        Spacer(Modifier.height(14.dp))
        sessions.take(25).forEach { session ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Formatters.formatTimeRange(session.startMs, session.endMs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = Formatters.formatDuration(session.durationMs),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.screenAccent
                )
            }
        }
    }
}

@Composable
private fun EmptyStateCard(message: String) {
    val palette = LocalPulsePalette.current
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
        }
    }
}
