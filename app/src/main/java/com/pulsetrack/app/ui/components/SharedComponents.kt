package com.pulsetrack.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulsetrack.app.data.model.HourlyUsageBucket
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import com.pulsetrack.app.ui.theme.LocalPulsePalette
import com.pulsetrack.app.ui.theme.ThemeMode
import com.pulsetrack.app.ui.theme.paletteFor

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalPulsePalette.current
    val shape = RoundedCornerShape(22.dp)
    val bg = containerColor ?: palette.surfaceElevated
    Surface(
        modifier = modifier
            .clip(shape)
            .border(1.dp, palette.divider, shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = shape,
        color = bg,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun AppIconImage(
    bitmap: ImageBitmap?,
    contentDescription: String,
    size: Dp = 40.dp
) {
    val palette = LocalPulsePalette.current
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = contentDescription.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun UsageAccessBanner(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    SoftCard(
        modifier = modifier.fillMaxWidth(),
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
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = palette.warningText
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Usage Access Needed",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.warningText,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Allow Usage Access so PulseTrack can measure per-app screen time, idle periods, and data usage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.warningText.copy(alpha = 0.9f)
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onGrantClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.warningText,
                        contentColor = palette.surfaceElevated
                    )
                ) {
                    Text("Grant Permission")
                }
            }
        }
    }
}

@Composable
fun HourlyBarChart(
    buckets: List<HourlyUsageBucket>,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val safeBuckets = if (buckets.size == 24) buckets else (0..23).map { HourlyUsageBucket(it, 0L, 0L) }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val count = safeBuckets.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.58f).coerceAtLeast(4f)
            val maxHourMs = 3_600_000f

            safeBuckets.forEachIndexed { idx, bucket ->
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                // Idle background track
                drawRoundRect(
                    color = palette.idleBlock.copy(alpha = 0.55f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val ratio = (bucket.activeMs.toFloat() / maxHourMs).coerceIn(0f, 1f)
                if (ratio > 0.01f) {
                    val activeHeight = (size.height * ratio).coerceAtLeast(6f)
                    drawRoundRect(
                        color = palette.screenAccent,
                        topLeft = Offset(left, size.height - activeHeight),
                        size = Size(barWidth, activeHeight),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("12 AM", "6 AM", "12 PM", "6 PM", "11 PM").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted
                )
            }
        }
    }
}

@Composable
fun LiveSpeedSparkline(
    samples: List<Pair<Long, Long>>,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val padded = if (samples.size >= 2) samples else listOf(0L to 0L, 0L to 0L)
    val maxVal = (padded.maxOfOrNull { maxOf(it.first, it.second) } ?: 1024L).coerceAtLeast(4096L)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val stepX = size.width / (padded.size - 1).coerceAtLeast(1)

        // Subtle horizontal baseline
        drawLine(
            color = palette.divider,
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 1.dp.toPx()
        )

        val dlPath = Path()
        val ulPath = Path()

        padded.forEachIndexed { index, (dl, ul) ->
            val x = index * stepX
            val dlY = size.height - ((dl.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * (size.height - 10f)) - 5f
            val ulY = size.height - ((ul.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * (size.height - 10f)) - 5f

            if (index == 0) {
                dlPath.moveTo(x, dlY)
                ulPath.moveTo(x, ulY)
            } else {
                dlPath.lineTo(x, dlY)
                ulPath.lineTo(x, ulY)
            }
        }

        drawPath(
            path = ulPath,
            color = palette.uploadAccent.copy(alpha = 0.85f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = dlPath,
            color = palette.downloadAccent,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun PulseSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.surfaceElevated,
            checkedTrackColor = palette.networkAccent,
            checkedBorderColor = palette.networkAccent,
            uncheckedThumbColor = palette.textSecondary,
            uncheckedTrackColor = palette.idleBlock,
            uncheckedBorderColor = palette.textMuted
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    currentMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = palette.screenAccent
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Calm Theme Modes",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Soft, low-glare palettes designed for comfortable viewing",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            ThemeMode.entries.forEach { mode ->
                val preview = paletteFor(mode)
                val selected = mode == currentMode
                SoftCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    containerColor = if (selected) palette.surfaceVariant else palette.surfaceElevated,
                    onClick = { onSelectMode(mode) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(preview.background)
                                    .border(1.dp, preview.divider, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(preview.screenAccent)
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(preview.networkAccent)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = palette.screenAccent
                            )
                        }
                    }
                }
            }
        }
    }
}
