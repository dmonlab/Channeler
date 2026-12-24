package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata

/**
 * Guards the opt-in high-quality preview path. Videos/GIFs keep thumbnails, and
 * still images with extreme aspect ratios keep the cheap low-resolution thumbnail
 * instead of decoding a potentially huge original image just for a preview.
 */
object HighQualityPreviewPolicy {

    const val MIN_ASPECT_RATIO = ThumbnailAspectPolicy.MIN_REASONABLE_ASPECT_RATIO
    const val MAX_ASPECT_RATIO = ThumbnailAspectPolicy.MAX_REASONABLE_ASPECT_RATIO

    fun allows(attachment: AttachmentMetadata): Boolean {
        if (attachment.isVideo || attachment.isGif) return false
        return ThumbnailAspectPolicy.isReasonableAspectRatio(
            ThumbnailAspectPolicy.naturalAspectRatio(attachment),
        )
    }
}
