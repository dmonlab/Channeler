package com.dmonlab.channeler.ui.media

/**
 * Decides which pages of the media viewer should be warmed before the user swipes to
 * them.
 *
 * Video pages keep a prepared `ExoPlayer` for the immediate neighbors on both sides, so
 * moving to the next/previous video never creates a player, opens a network stream or
 * buffers mid-swipe. Image and thumbnail prefetches reach a little further ahead because
 * decoded bitmaps are much cheaper to hold than an additional player, and because the
 * pager only composes one page beyond the viewport.
 *
 * The window is anchored to the last settled page instead of the live `currentPage`, so
 * crossing the midpoint of a drag never kicks off a fresh player/prefetch job while the
 * user's finger is still moving.
 */
internal object MediaPreloadPolicy {

    /** Neighboring pages on each side that keep a prepared video player. */
    const val VideoPreloadRadius = 1

    /** Neighboring full-size images decoded into Coil's memory cache ahead of swipes. */
    const val ImagePrefetchRadius = 2

    /** Neighboring thumbnails warmed so placeholders appear immediately. */
    const val ThumbnailPrefetchRadius = 2

    /** Inclusive page range around [anchorPage], clamped to valid page indices. */
    fun indices(
        itemCount: Int,
        anchorPage: Int,
        radius: Int,
    ): IntRange {
        if (itemCount <= 0) return IntRange.EMPTY
        val safeRadius = radius.coerceAtLeast(0)
        val anchor = anchorPage.coerceIn(0, itemCount - 1)
        val start = (anchor - safeRadius).coerceAtLeast(0)
        val end = (anchor + safeRadius).coerceAtMost(itemCount - 1)
        return start..end
    }

    fun videoPreloadIndices(itemCount: Int, anchorPage: Int): IntRange =
        indices(itemCount, anchorPage, VideoPreloadRadius)

    fun imagePrefetchIndices(itemCount: Int, anchorPage: Int): IntRange =
        indices(itemCount, anchorPage, ImagePrefetchRadius)

    fun thumbnailPrefetchIndices(itemCount: Int, anchorPage: Int): IntRange =
        indices(itemCount, anchorPage, ThumbnailPrefetchRadius)

    /** Whether [page] should keep its prepared player alive for a future swipe. */
    fun shouldPreloadVideo(page: Int, itemCount: Int, anchorPage: Int): Boolean =
        page in videoPreloadIndices(itemCount, anchorPage)
}
