package com.pulsetrack.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `formats durations cleanly`() {
        assertEquals("0m", Formatters.formatDuration(0L))
        assertEquals("45s", Formatters.formatDuration(45_000L))
        assertEquals("12m", Formatters.formatDuration(12 * 60_000L))
        assertEquals("2h 15m", Formatters.formatDuration((2 * 3600 + 15 * 60) * 1000L))
        assertEquals("3h", Formatters.formatDuration(3 * 3600 * 1000L))
    }

    @Test
    fun `formats speed units cleanly`() {
        assertEquals("512 B/s", Formatters.formatSpeed(512L))
        assertEquals("24.0 KB/s", Formatters.formatSpeed(24 * 1024L))
        assertEquals("2.50 MB/s", Formatters.formatSpeed((2.5 * 1024 * 1024).toLong()))
        assertEquals("800 Kbps", Formatters.formatSpeed(100_000L, useBits = true))
        assertEquals("8.00 Mbps", Formatters.formatSpeed(1_000_000L, useBits = true))
    }

    @Test
    fun `formats byte sizes cleanly`() {
        assertEquals("900 B", Formatters.formatBytes(900L))
        assertEquals("15.0 KB", Formatters.formatBytes(15 * 1024L))
        assertEquals("128.0 MB", Formatters.formatBytes(128L * 1024L * 1024L))
        assertEquals("1.50 GB", Formatters.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }
}
