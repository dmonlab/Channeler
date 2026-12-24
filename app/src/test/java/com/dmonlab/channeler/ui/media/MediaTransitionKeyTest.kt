package com.dmonlab.channeler.ui.media

import com.dmonlab.channeler.data.media.ThreadMediaItem
import com.dmonlab.channeler.data.model.AttachmentMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MediaTransitionKeyTest {

    @Test
    fun sourceAndViewerItemProduceTheSameKeyAndCacheKey() {
        val item = ThreadMediaItem(
            boardCode = "G",
            threadId = 42L,
            postId = 100L,
            attachment = AttachmentMetadata(
                tim = 777L,
                ext = ".png",
                width = 100,
                height = 100,
                fileSizeBytes = 10L,
            ),
            indexInThread = 0,
        )
        val fromItem = MediaTransitionKey.from(item)
        val fromThumbnail = MediaTransitionKey.from("g", 42L, 100L, 777L)
        assertEquals(fromThumbnail, fromItem)
        assertEquals(MediaTransitionKey("g", 42L, 100L, 777L), fromItem)
        assertEquals("channeler-media-g-42-100-777", fromItem.cacheKey)
        assertEquals("channeler-media-g-42-100-777-hq", fromItem.highQualityCacheKey)
        assertEquals(fromItem.cacheKey, fromThumbnail.cacheKey)
    }

    @Test
    fun differentMediaGetDistinctKeys() {
        val first = MediaTransitionKey.from("g", 42L, 100L, 777L)
        val otherPost = MediaTransitionKey.from("g", 42L, 101L, 777L)
        val otherAttachment = MediaTransitionKey.from("g", 42L, 100L, 778L)
        val otherThread = MediaTransitionKey.from("g", 43L, 100L, 777L)
        assertNotEquals(first, otherPost)
        assertNotEquals(first, otherAttachment)
        assertNotEquals(first, otherThread)
    }
}
