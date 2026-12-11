package com.pulsetrack.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0m"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            minutes > 0L -> "${minutes}m"
            else -> "${seconds}s"
        }
    }

    fun formatDurationCompact(ms: Long): String {
        if (ms <= 0L) return "0m"
        val totalMinutes = ms / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            totalMinutes > 0L -> "${minutes}m"
            else -> "<1m"
        }
    }

    fun formatSpeed(bytesPerSec: Long, useBits: Boolean = false): String {
        val safe = bytesPerSec.coerceAtLeast(0L)
        if (useBits) {
            val bits = safe * 8L
            return when {
                bits < 1000L -> "$bits bps"
                bits < 1_000_000L -> String.format(Locale.US, "%.0f Kbps", bits / 1000.0)
                else -> String.format(Locale.US, "%.2f Mbps", bits / 1_000_000.0)
            }
        }
        return when {
            safe < 1024L -> "$safe B/s"
            safe < 1024L * 1024L -> {
                val kb = safe / 1024.0
                if (kb >= 100) "${kb.roundToInt()} KB/s" else String.format(Locale.US, "%.1f KB/s", kb)
            }
            safe < 1024L * 1024L * 1024L -> {
                val mb = safe / (1024.0 * 1024.0)
                String.format(Locale.US, "%.2f MB/s", mb)
            }
            else -> {
                val gb = safe / (1024.0 * 1024.0 * 1024.0)
                String.format(Locale.US, "%.2f GB/s", gb)
            }
        }
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun formatTime(timestampMs: Long): String {
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    fun formatTimeRange(startMs: Long, endMs: Long): String {
        return "${formatTime(startMs)} – ${formatTime(endMs)}"
    }

    fun formatDayLabel(dayOffset: Int): String {
        return when (dayOffset) {
            0 -> "Today"
            -1 -> "Yesterday"
            else -> {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
                SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
            }
        }
    }

    fun dayBounds(dayOffset: Int, nowMs: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        val start = cal.timeInMillis
        val endOfDay = start + 24L * 60L * 60L * 1000L
        val end = if (dayOffset == 0) minOf(nowMs, endOfDay) else endOfDay
        return start to end
    }
}
