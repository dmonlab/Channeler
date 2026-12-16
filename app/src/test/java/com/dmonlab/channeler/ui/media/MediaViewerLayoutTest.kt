package com.dmonlab.channeler.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaViewerLayoutTest {

    @Test
    fun overlayScrimIsTranslucentInBlurAndFallbackModes() {
        val blurred = MediaViewerLayout.overlayScrimAlpha(blurActive = true)
        val fallback = MediaViewerLayout.overlayScrimAlpha(blurActive = false)
        assertTrue(blurred > 0f && blurred < 1f)
        assertTrue(fallback > 0f && fallback < 1f)
        assertTrue(blurred < fallback)
    }

    @Test
    fun viewerBackdropIsTranslucentInBlurAndFallbackModes() {
        val blurred = MediaViewerLayout.viewerBackdropAlpha(blurActive = true)
        val fallback = MediaViewerLayout.viewerBackdropAlpha(blurActive = false)
        assertTrue(blurred > 0f && blurred < 1f)
        assertTrue(fallback > 0f && fallback < 1f)
        assertTrue(blurred < fallback)
        // Fallback stays substantial enough to keep media legible over the shell.
        assertTrue(fallback > 0.8f)
    }

    @Test
    fun snackbarPaddingClearsBottomControlsAndCutouts() {
        assertEquals(
            MediaViewerLayout.SnackbarBottomClearanceDp,
            MediaViewerLayout.snackbarBottomPadding().value,
            0.0001f,
        )
        assertTrue(MediaViewerLayout.snackbarBottomPadding().value > 100f)
    }
}
