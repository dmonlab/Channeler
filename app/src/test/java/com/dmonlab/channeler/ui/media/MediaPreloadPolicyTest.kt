package com.dmonlab.channeler.ui.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPreloadPolicyTest {

    @Test
    fun emptyListHasNoPreloadTargets() {
        assertEquals(IntRange.EMPTY, MediaPreloadPolicy.videoPreloadIndices(0, 0))
        assertEquals(IntRange.EMPTY, MediaPreloadPolicy.imagePrefetchIndices(0, 0))
        assertFalse(MediaPreloadPolicy.shouldPreloadVideo(0, 0, 0))
    }

    @Test
    fun videoPreloadsImmediateNeighborsOnly() {
        val range = MediaPreloadPolicy.videoPreloadIndices(itemCount = 5, anchorPage = 2)

        assertEquals(1..3, range)
        assertTrue(MediaPreloadPolicy.shouldPreloadVideo(1, 5, 2))
        assertTrue(MediaPreloadPolicy.shouldPreloadVideo(2, 5, 2))
        assertTrue(MediaPreloadPolicy.shouldPreloadVideo(3, 5, 2))
        assertFalse(MediaPreloadPolicy.shouldPreloadVideo(0, 5, 2))
        assertFalse(MediaPreloadPolicy.shouldPreloadVideo(4, 5, 2))
    }

    @Test
    fun preloadRangesClampAtListEdges() {
        assertEquals(0..1, MediaPreloadPolicy.videoPreloadIndices(itemCount = 3, anchorPage = 0))
        assertEquals(1..2, MediaPreloadPolicy.videoPreloadIndices(itemCount = 3, anchorPage = 2))
        assertEquals(0..0, MediaPreloadPolicy.videoPreloadIndices(itemCount = 1, anchorPage = 0))
    }

    @Test
    fun imagePrefetchReachesTwoPagesAhead() {
        assertEquals(0..4, MediaPreloadPolicy.imagePrefetchIndices(itemCount = 8, anchorPage = 2))
        assertEquals(3..7, MediaPreloadPolicy.imagePrefetchIndices(itemCount = 8, anchorPage = 5))
        assertEquals(0..2, MediaPreloadPolicy.thumbnailPrefetchIndices(itemCount = 4, anchorPage = 0))
    }

    @Test
    fun outOfBoundsAnchorIsCoerced() {
        assertEquals(3..4, MediaPreloadPolicy.videoPreloadIndices(itemCount = 5, anchorPage = 99))
        assertEquals(0..1, MediaPreloadPolicy.videoPreloadIndices(itemCount = 5, anchorPage = -99))
    }
}
