package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HighQualityPreviewPolicyTest {

    private fun attachment(
        width: Int? = 1000,
        height: Int? = 1000,
        ext: String = ".png",
    ) = AttachmentMetadata(
        tim = 1L,
        ext = ext,
        width = width,
        height = height,
    )

    @Test
    fun allowsOrdinaryStillImagesWithinAspectRatioBounds() {
        assertTrue(HighQualityPreviewPolicy.allows(attachment(width = 1000, height = 2500)))
        assertTrue(HighQualityPreviewPolicy.allows(attachment(width = 2500, height = 1000)))
        assertTrue(HighQualityPreviewPolicy.allows(attachment(width = 1080, height = 1920)))
    }

    @Test
    fun rejectsExtremeAspectRatios() {
        assertFalse(HighQualityPreviewPolicy.allows(attachment(width = 999, height = 2500)))
        assertFalse(HighQualityPreviewPolicy.allows(attachment(width = 2501, height = 1000)))
        assertFalse(HighQualityPreviewPolicy.allows(attachment(width = 12000, height = 800)))
    }

    @Test
    fun rejectsVideosGifsAndUnknownDimensions() {
        assertFalse(HighQualityPreviewPolicy.allows(attachment(ext = ".webm")))
        assertFalse(HighQualityPreviewPolicy.allows(attachment(ext = ".mp4")))
        assertFalse(HighQualityPreviewPolicy.allows(attachment(ext = ".gif")))
        assertFalse(HighQualityPreviewPolicy.allows(attachment(width = null, height = null)))
    }

    @Test
    fun fallsBackToThumbnailDimensionsWhenOriginalIsMissing() {
        val metadata = AttachmentMetadata(
            tim = 1L,
            ext = ".jpg",
            thumbnailWidth = 640,
            thumbnailHeight = 480,
        )
        assertTrue(HighQualityPreviewPolicy.allows(metadata))
    }
}
