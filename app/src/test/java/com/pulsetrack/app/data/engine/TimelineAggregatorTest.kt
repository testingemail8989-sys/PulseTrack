package com.pulsetrack.app.data.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineAggregatorTest {

    @Test
    fun `computes idle gap until 9am and active sessions accurately`() {
        val dayStart = 1_700_000_000_000L
        val hourMs = 3_600_000L
        val minMs = 60_000L
        val dayEnd = dayStart + 24 * hourMs

        val events = listOf(
            // Phone unused from 00:00 until 09:00 AM
            RawUsageEvent("com.whatsapp", TimelineAggregator.EVENT_FOREGROUND, dayStart + 9 * hourMs),
            RawUsageEvent("com.whatsapp", TimelineAggregator.EVENT_BACKGROUND, dayStart + 9 * hourMs + 30 * minMs),
            RawUsageEvent("com.youtube", TimelineAggregator.EVENT_FOREGROUND, dayStart + 9 * hourMs + 31 * minMs),
            RawUsageEvent("com.youtube", TimelineAggregator.EVENT_SCREEN_OFF, dayStart + 10 * hourMs + 30 * minMs),
            // Evening usage 20:00 - 23:00
            RawUsageEvent("com.youtube", TimelineAggregator.EVENT_FOREGROUND, dayStart + 20 * hourMs),
            RawUsageEvent("com.youtube", TimelineAggregator.EVENT_BACKGROUND, dayStart + 23 * hourMs)
        )

        val result = TimelineAggregator.aggregate(
            events = events,
            dayStartMs = dayStart,
            dayEndMs = dayEnd,
            appNameResolver = { pkg -> pkg.substringAfterLast('.') }
        )

        // Active: 30m WhatsApp + 59m YouTube + 3h YouTube = 4h 29m
        val expectedActive = (30 + 59 + 180) * minMs
        assertEquals(expectedActive, result.totalActiveMs)
        assertEquals(24 * hourMs - expectedActive, result.totalIdleMs)

        // Longest idle inside the day: 10:30 AM to 8:00 PM = 9h 30m (first block 00:00 - 09:00 = 9h)
        assertNotNull(result.longestIdleBlock)
        assertFalse(result.longestIdleBlock!!.isActive)
        assertEquals(9 * hourMs + 30 * minMs, result.longestIdleBlock!!.durationMs)

        // First timeline block should be 00:00 to 09:00 idle (9h)
        assertTrue(result.timelineBlocks.isNotEmpty())
        assertFalse(result.timelineBlocks.first().isActive)
        assertEquals(9 * hourMs, result.timelineBlocks.first().durationMs)

        // Apps sorted descending by total time
        assertEquals(2, result.apps.size)
        assertEquals("com.youtube", result.apps[0].packageName)
        assertEquals("com.whatsapp", result.apps[1].packageName)
        assertEquals(2, result.apps[0].sessionCount)
    }

    @Test
    fun `screen off closes open foreground session cleanly`() {
        val dayStart = 1_700_000_000_000L
        val minMs = 60_000L
        val dayEnd = dayStart + 12 * 3_600_000L

        val events = listOf(
            RawUsageEvent("com.chrome", TimelineAggregator.EVENT_FOREGROUND, dayStart + 10 * minMs),
            RawUsageEvent("android", TimelineAggregator.EVENT_SCREEN_OFF, dayStart + 25 * minMs)
        )

        val result = TimelineAggregator.aggregate(
            events = events,
            dayStartMs = dayStart,
            dayEndMs = dayEnd,
            appNameResolver = { "Chrome" }
        )

        assertEquals(15 * minMs, result.totalActiveMs)
        assertEquals(1, result.apps.size)
        assertEquals(15 * minMs, result.apps.first().totalDurationMs)
    }

    @Test
    fun `ignores blank package foreground events so Unknown app never appears`() {
        val dayStart = 1_700_000_000_000L
        val minMs = 60_000L
        val dayEnd = dayStart + 12 * 3_600_000L

        val events = listOf(
            RawUsageEvent("", TimelineAggregator.EVENT_FOREGROUND, dayStart + 5 * minMs),
            RawUsageEvent("com.whatsapp", TimelineAggregator.EVENT_FOREGROUND, dayStart + 10 * minMs),
            RawUsageEvent("com.whatsapp", TimelineAggregator.EVENT_BACKGROUND, dayStart + 25 * minMs),
            RawUsageEvent(" ", TimelineAggregator.EVENT_FOREGROUND, dayStart + 30 * minMs)
        )

        val result = TimelineAggregator.aggregate(
            events = events,
            dayStartMs = dayStart,
            dayEndMs = dayEnd,
            appNameResolver = { pkg -> if (pkg.isBlank()) "Unknown" else "WhatsApp" }
        )

        assertEquals(1, result.apps.size)
        assertEquals("com.whatsapp", result.apps.first().packageName)
        assertEquals(15 * minMs, result.totalActiveMs)
    }
}
