package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.settings.ThumbnailAspectMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailAspectPolicyTest {

    private fun attachment(
        width: Int? = 1000,
        height: Int? = 750,
        thumbnailWidth: Int? = null,
        thumbnailHeight: Int? = null,
        ext: String = ".jpg",
    ) = AttachmentMetadata(
        tim = 1L,
        ext = ext,
        width = width,
        height = height,
        thumbnailWidth = thumbnailWidth,
        thumbnailHeight = thumbnailHeight,
    )

    @Test
    fun naturalAspectUsesOriginalThenThumbnailDimensions() {
        assertEquals(4f / 3f, ThumbnailAspectPolicy.naturalAspectRatio(attachment())!!, 0.0001f)
        assertEquals(
            0.5f,
            ThumbnailAspectPolicy.naturalAspectRatio(
                attachment(width = null, height = null, thumbnailWidth = 320, thumbnailHeight = 640),
            )!!,
            0.0001f,
        )
        assertEquals(null, ThumbnailAspectPolicy.naturalAspectRatio(attachment(width = null, height = null)))
    }

    @Test
    fun croppedModeClampsToCompactCardRange() {
        assertEquals(
            0.65f,
            ThumbnailAspectPolicy.sourceAspectRatio(
                attachment(width = 400, height = 1600),
                ThumbnailAspectMode.CROPPED,
            ),
            0.0001f,
        )
        assertEquals(
            1.8f,
            ThumbnailAspectPolicy.sourceAspectRatio(
                attachment(width = 2000, height = 400),
                ThumbnailAspectMode.CROPPED,
            ),
            0.0001f,
        )
        assertEquals(
            1f,
            ThumbnailAspectPolicy.sourceAspectRatio(
                attachment(width = 400, height = 400),
                ThumbnailAspectMode.CROPPED,
            ),
            0.0001f,
        )
    }

    @Test
    fun fullAspectModeUsesNaturalRatioOnlyWithinReasonableBounds() {
        val tall = attachment(width = 1080, height = 2400) // 0.45
        assertEquals(
            0.45f,
            ThumbnailAspectPolicy.sourceAspectRatio(tall, ThumbnailAspectMode.FULL_ASPECT),
            0.0001f,
        )
        assertTrue(ThumbnailAspectPolicy.usesFullAspect(tall, ThumbnailAspectMode.FULL_ASPECT))

        val extremeTall = attachment(width = 400, height = 1600) // 0.25
        assertFalse(ThumbnailAspectPolicy.usesFullAspect(extremeTall, ThumbnailAspectMode.FULL_ASPECT))
        assertEquals(
            0.65f,
            ThumbnailAspectPolicy.sourceAspectRatio(extremeTall, ThumbnailAspectMode.FULL_ASPECT),
            0.0001f,
        )

        val extremeWide = attachment(width = 2500, height = 1000) // 2.5 boundary
        assertTrue(ThumbnailAspectPolicy.usesFullAspect(extremeWide, ThumbnailAspectMode.FULL_ASPECT))
        val tooWide = attachment(width = 2501, height = 1000)
        assertFalse(ThumbnailAspectPolicy.usesFullAspect(tooWide, ThumbnailAspectMode.FULL_ASPECT))
    }

    @Test
    fun fullAspectThumbnailNarrowsVeryTallImagesAtTheCroppedMaxHeight() {
        val square = ThumbnailAspectPolicy.thumbnailBoxSize(
            140f,
            attachment(width = 1000, height = 1000),
            ThumbnailAspectMode.FULL_ASPECT,
        )
        assertEquals(140f, square.first, 0.01f)
        assertEquals(140f, square.second, 0.01f)

        val tall = ThumbnailAspectPolicy.thumbnailBoxSize(
            140f,
            attachment(width = 400, height = 1000), // 0.4
            ThumbnailAspectMode.FULL_ASPECT,
        )
        val maxHeight = 140f / ThumbnailAspectPolicy.MIN_CROPPED_ASPECT_RATIO
        assertEquals(maxHeight, tall.second, 0.01f)
        assertEquals(maxHeight * 0.4f, tall.first, 0.01f)

        val cropped = ThumbnailAspectPolicy.thumbnailBoxSize(
            140f,
            attachment(width = 400, height = 1000),
            ThumbnailAspectMode.CROPPED,
        )
        assertEquals(140f, cropped.first, 0.01f)
        assertEquals(140f / 0.65f, cropped.second, 0.01f)
    }

    @Test
    fun fitAspectSizeFitsInsideContainerWithoutChangingRatio() {
        val tall = ThumbnailAspectPolicy.fitAspectSize(1000f, 2000f, 0.5f)
        assertEquals(1000f, tall.first, 0.01f)
        assertEquals(2000f, tall.second, 0.01f)

        val wide = ThumbnailAspectPolicy.fitAspectSize(1000f, 2000f, 2f)
        assertEquals(1000f, wide.first, 0.01f)
        assertEquals(500f, wide.second, 0.01f)

        val portrait = ThumbnailAspectPolicy.fitAspectSize(1000f, 2000f, 0.4f)
        assertEquals(800f, portrait.first, 0.01f)
        assertEquals(2000f, portrait.second, 0.01f)
    }

    @Test
    fun morphIsUsedForAllValidAspectRatios() {
        assertTrue(ThumbnailAspectPolicy.shouldMorphSharedBounds(1f, 1f))
        assertTrue(ThumbnailAspectPolicy.shouldMorphSharedBounds(0.65f, 0.5625f))
        assertTrue(ThumbnailAspectPolicy.shouldMorphSharedBounds(0.65f, 0.45f))
        assertTrue(ThumbnailAspectPolicy.shouldMorphSharedBounds(1.8f, 2.5f))
        assertTrue(ThumbnailAspectPolicy.shouldMorphSharedBounds(1.8f, 4f))
        assertTrue(ThumbnailAspectPolicy.shouldMorphSharedBounds(0.65f, 0.25f))
        assertFalse(ThumbnailAspectPolicy.shouldMorphSharedBounds(1f, 0f))
        assertFalse(ThumbnailAspectPolicy.shouldMorphSharedBounds(Float.NaN, 1f))
        assertFalse(ThumbnailAspectPolicy.shouldMorphSharedBounds(1f, Float.POSITIVE_INFINITY))
    }
}
