package com.dmonlab.channeler.ui.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaViewerZoomTest {

    @Test
    fun magnetSnapAppliesOnlyToNearFitZoom() {
        assertFalse(shouldMagnetSnap(MediaMinZoom))
        assertTrue(shouldMagnetSnap(1.01f))
        assertTrue(shouldMagnetSnap(MediaMagnetSnapThreshold))
        assertFalse(shouldMagnetSnap(MediaMagnetSnapThreshold + 0.01f))
        assertFalse(shouldMagnetSnap(MediaDoubleTapZoom))
        assertFalse(shouldMagnetSnap(Float.NaN))
    }
}
