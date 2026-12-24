package com.pugilistic.timer.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun formatRemaining_roundsPartialSecondsUp() {
        assertEquals("3:00", formatRemaining(180_000L))
        assertEquals("3:00", formatRemaining(179_001L))
        assertEquals("2:59", formatRemaining(179_000L))
        assertEquals("1:00", formatRemaining(60_000L))
        assertEquals("1:00", formatRemaining(59_001L))
        assertEquals("0:59", formatRemaining(59_000L))
        assertEquals("0:01", formatRemaining(1L))
        assertEquals("0:00", formatRemaining(0L))
    }

    @Test
    fun formatRemaining_handlesNegativeValuesAsZero() {
        assertEquals("0:00", formatRemaining(-1L))
        assertEquals("0:00", formatRemaining(-250_000L))
    }

    @Test
    fun formatDuration_usesExactSeconds() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:10", formatDuration(10))
        assertEquals("1:00", formatDuration(60))
        assertEquals("3:00", formatDuration(180))
        assertEquals("5:00", formatDuration(300))
        assertEquals("10:00", formatDuration(600))
        assertEquals("30:00", formatDuration(1_800))
        assertEquals("0:00", formatDuration(-5))
    }

    @Test
    fun formatDuration_addsHoursOnlyWhenNeeded() {
        assertEquals("59:59", formatDuration(3_599))
        assertEquals("1:00:00", formatDuration(3_600))
        assertEquals("1:02:03", formatDuration(3_723))
        assertEquals("1:00:00", formatRemaining(3_600_000L))
        assertEquals("1:00:00", formatRemaining(3_599_001L))
        assertEquals("59:59", formatRemaining(3_599_000L))
    }
}
