package com.dmonlab.channeler.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaViewerLayoutTest {

    @Test
    fun viewerBackdropAndOverlayChromeAreOpaque() {
        assertEquals(1f, MediaViewerLayout.ViewerBackdropAlpha, 0f)
        assertEquals(1f, MediaViewerLayout.OverlayContainerAlpha, 0f)
        assertEquals(1f, MediaViewerLayout.ViewerBackdropColor.alpha, 0f)
        assertEquals(1f, MediaViewerLayout.OverlayContainerColor.alpha, 0f)
        assertEquals(1f, MediaViewerLayout.OverlayBorderColor.alpha, 0f)
        assertEquals(1f, MediaViewerLayout.OverlayPillColor.alpha, 0f)
        assertEquals(1f, MediaViewerLayout.OverlayPillDisabledColor.alpha, 0f)
        assertNotEquals(
            MediaViewerLayout.OverlayContainerColor,
            MediaViewerLayout.OverlayBorderColor,
        )
        assertNotEquals(
            MediaViewerLayout.OverlayPillColor,
            MediaViewerLayout.OverlayPillDisabledColor,
        )
    }

    @Test
    fun sliderColorsAreOpaqueAndDistinct() {
        listOf(
            MediaViewerLayout.OverlayContainerColor,
            MediaViewerLayout.SliderInactiveTrackColor,
            MediaViewerLayout.SliderDisabledThumbColor,
            MediaViewerLayout.SliderDisabledActiveTrackColor,
            MediaViewerLayout.SliderDisabledInactiveTrackColor,
        ).forEach { color ->
            assertEquals(1f, color.alpha, 0.0001f)
        }
        assertNotEquals(
            MediaViewerLayout.SliderInactiveTrackColor,
            MediaViewerLayout.SliderDisabledInactiveTrackColor,
        )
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
