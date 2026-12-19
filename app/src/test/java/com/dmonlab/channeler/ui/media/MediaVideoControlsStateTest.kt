package com.dmonlab.channeler.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaVideoControlsStateTest {

    @Test
    fun publishUpdatesOverlayStateAndActions() {
        val state = MediaVideoControlsState()
        var toggled = 0
        var retried = 0

        state.publish(
            source = "video.webm",
            isPlaying = true,
            hasError = false,
            positionMs = 1200L,
            durationMs = 5000L,
            isScrubbing = false,
            scrubPositionMs = 0L,
            onTogglePlay = { toggled++ },
            onRetry = { retried++ },
            onScrubStart = {},
            onScrubMove = {},
            onScrubFinish = {},
        )

        assertEquals("video.webm", state.source)
        assertTrue(state.isPlaying)
        assertEquals(1200L, state.positionMs)
        assertEquals(5000L, state.durationMs)

        state.togglePlay()
        assertEquals(1, toggled)
        assertEquals(0, retried)
    }

    @Test
    fun toggleRetriesWhenActiveVideoHasError() {
        val state = MediaVideoControlsState()
        var toggled = 0
        var retried = 0
        state.publish(
            source = "broken.mp4",
            isPlaying = false,
            hasError = true,
            positionMs = 0L,
            durationMs = 0L,
            isScrubbing = false,
            scrubPositionMs = 0L,
            onTogglePlay = { toggled++ },
            onRetry = { retried++ },
            onScrubStart = {},
            onScrubMove = {},
            onScrubFinish = {},
        )

        state.togglePlay()
        assertEquals(0, toggled)
        assertEquals(1, retried)
    }

    @Test
    fun scrubbingClampsUpdatesAndSeeksOnFinish() {
        val state = MediaVideoControlsState()
        val started = mutableListOf<Long>()
        val moves = mutableListOf<Long>()
        var seekTarget = -1L
        state.publish(
            source = "video.mp4",
            isPlaying = true,
            hasError = false,
            positionMs = 1000L,
            durationMs = 4000L,
            isScrubbing = false,
            scrubPositionMs = 0L,
            onTogglePlay = {},
            onRetry = {},
            onScrubStart = { started += it },
            onScrubMove = { moves += it },
            onScrubFinish = { seekTarget = it },
        )

        state.onScrubValueChange(-100L)
        assertTrue(state.isScrubbing)
        assertEquals(0L, state.positionMs)
        assertEquals(listOf(0L), started)

        state.onScrubValueChange(9999L)
        assertEquals(4000L, state.scrubPositionMs)
        assertEquals(listOf(4000L), moves)

        state.onScrubFinished()
        assertFalse(state.isScrubbing)
        assertEquals(4000L, state.positionMs)
        assertEquals(4000L, seekTarget)
    }
}
