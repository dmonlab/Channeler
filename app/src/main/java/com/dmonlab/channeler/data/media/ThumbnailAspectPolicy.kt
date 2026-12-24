package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.settings.ThumbnailAspectMode

/**
 * Pure aspect-ratio rules shared by attachment thumbnails, the media viewer and the
 * shared-element transition between them.
 */
object ThumbnailAspectPolicy {

    const val MIN_REASONABLE_ASPECT_RATIO = 0.4f
    const val MAX_REASONABLE_ASPECT_RATIO = 2.5f
    const val MIN_CROPPED_ASPECT_RATIO = 0.65f
    const val MAX_CROPPED_ASPECT_RATIO = 1.8f

    fun naturalAspectRatio(attachment: AttachmentMetadata): Float? {
        val width = attachment.width ?: attachment.thumbnailWidth
        val height = attachment.height ?: attachment.thumbnailHeight
        if (width == null || height == null || width <= 0 || height <= 0) return null
        val ratio = width.toFloat() / height.toFloat()
        return ratio.takeIf { it.isFinite() && it > 0f }
    }

    fun isReasonableAspectRatio(aspectRatio: Float?): Boolean =
        aspectRatio != null &&
            aspectRatio.isFinite() &&
            aspectRatio in MIN_REASONABLE_ASPECT_RATIO..MAX_REASONABLE_ASPECT_RATIO

    fun usesFullAspect(
        attachment: AttachmentMetadata,
        mode: ThumbnailAspectMode,
    ): Boolean = mode == ThumbnailAspectMode.FULL_ASPECT &&
        isReasonableAspectRatio(naturalAspectRatio(attachment))

    fun croppedAspectRatio(attachment: AttachmentMetadata): Float =
        (naturalAspectRatio(attachment) ?: 1f).coerceIn(
            MIN_CROPPED_ASPECT_RATIO,
            MAX_CROPPED_ASPECT_RATIO,
        )

    /** Aspect ratio used by the source thumbnail card. */
    fun sourceAspectRatio(
        attachment: AttachmentMetadata,
        mode: ThumbnailAspectMode,
    ): Float {
        val natural = naturalAspectRatio(attachment)
        return if (mode == ThumbnailAspectMode.FULL_ASPECT &&
            isReasonableAspectRatio(natural)
        ) {
            natural!!
        } else {
            (natural ?: 1f).coerceIn(
                MIN_CROPPED_ASPECT_RATIO,
                MAX_CROPPED_ASPECT_RATIO,
            )
        }
    }

    /** Aspect ratio of the fitted media rectangle inside the full-screen viewer. */
    fun targetAspectRatio(
        attachment: AttachmentMetadata,
        fallback: Float = 1f,
    ): Float = naturalAspectRatio(attachment) ?: fallback

    /**
     * Returns (width, height) for the in-thread thumbnail card. Full-aspect cards keep
     * the normal width unless that would exceed the cropped card's maximum height, in
     * which case the width narrows to preserve the true aspect ratio without making
     * very tall posts huge.
     */
    fun thumbnailBoxSize(
        maxWidth: Float,
        attachment: AttachmentMetadata,
        mode: ThumbnailAspectMode,
    ): Pair<Float, Float> {
        if (usesFullAspect(attachment, mode)) {
            val aspectRatio = naturalAspectRatio(attachment) ?: 1f
            val maxHeight = maxWidth / MIN_CROPPED_ASPECT_RATIO
            val height = maxWidth / aspectRatio
            return if (height <= maxHeight) {
                maxWidth to height
            } else {
                (maxHeight * aspectRatio) to maxHeight
            }
        }
        val aspectRatio = croppedAspectRatio(attachment)
        return maxWidth to (maxWidth / aspectRatio)
    }

    /** Fits a media aspect ratio inside the viewer's available rectangle. */
    fun fitAspectSize(
        containerWidth: Float,
        containerHeight: Float,
        aspectRatio: Float,
    ): Pair<Float, Float> {
        if (containerWidth <= 0f || containerHeight <= 0f) return 0f to 0f
        val safeAspect = aspectRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
        val containerAspect = containerWidth / containerHeight
        return if (safeAspect >= containerAspect) {
            containerWidth to (containerWidth / safeAspect)
        } else {
            (containerHeight * safeAspect) to containerHeight
        }
    }

    /**
     * Whether the thumbnail and viewer media can use a shared-bounds unroll. Any finite
     * positive pair of aspect ratios works: the cropped thumbnail overflow is revealed as
     * the animated bounds grow to the fitted media rectangle instead of stretching the
     * image. Only degenerate dimensions fall back to the plain overlay fade.
     */
    fun shouldMorphSharedBounds(
        sourceAspectRatio: Float,
        targetAspectRatio: Float,
    ): Boolean = sourceAspectRatio.isFinite() &&
        targetAspectRatio.isFinite() &&
        sourceAspectRatio > 0f &&
        targetAspectRatio > 0f
}
