package com.dmonlab.channeler.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun formatsPlaybackDurations() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:00", formatDuration(-5_000L))
        assertEquals("0:05", formatDuration(5_000L))
        assertEquals("1:05", formatDuration(65_000L))
        assertEquals("1:02:03", formatDuration(3_723_000L))
        assertEquals("0:01", formatDuration(1_999L))
    }
}
