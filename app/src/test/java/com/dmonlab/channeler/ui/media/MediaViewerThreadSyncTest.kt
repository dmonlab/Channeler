package com.dmonlab.channeler.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaViewerThreadSyncTest {

    @Test
    fun focusNormalizesBoardAndIgnoresOtherThreads() {
        val state = MediaViewerThreadSyncState()
        state.update(boardCode = " /G/ ", threadId = 42L, postId = 100L)

        assertEquals(1, state.revision)
        val focus = state.focus!!
        assertEquals("g", focus.boardCode)
        assertTrue(focus.matches("G", 42L))
        assertTrue(focus.matches("/g/", 42L))
        assertFalse(focus.matches("g", 43L))
        assertFalse(focus.matches("pol", 42L))
    }

    @Test
    fun focusReplacesAndClears() {
        val state = MediaViewerThreadSyncState()
        assertNull(state.focus)

        state.update("g", 42L, 100L)
        val first = state.focus
        state.update("g", 42L, 100L)
        assertEquals(first, state.focus)
        assertEquals(1, state.revision)

        state.update("a", 7L, 9L)
        assertEquals(MediaViewerThreadFocus("a", 7L, 9L), state.focus)
        assertEquals(2, state.revision)

        state.clear()
        assertNull(state.focus)
        assertEquals(0, state.revision)
    }
}
