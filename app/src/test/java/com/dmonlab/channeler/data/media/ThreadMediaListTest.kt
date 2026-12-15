package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.ui.media.MediaViewerRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadMediaListTest {

    private fun attachment(tim: Long, ext: String, filename: String) = AttachmentMetadata(
        tim = tim,
        ext = ext,
        width = 640,
        height = 360,
        fileSizeBytes = 1024L,
        originalFilename = filename,
    )

    private fun post(postId: Long, attachment: AttachmentMetadata? = null, isOp: Boolean = false) =
        Post(
            boardCode = "g",
            postId = postId,
            threadId = 100L,
            isOp = isOp,
            attachment = attachment,
        )

    private fun sampleThread(): ChanThread = ChanThread(
        boardCode = "g",
        threadId = 100L,
        op = post(100L, attachment(10L, ".png", "op-image"), isOp = true),
        replies = listOf(
            post(101L),
            post(102L, attachment(20L, ".webm", "video")),
            post(103L, attachment(30L, ".jpg", "photo")),
        ),
    )

    @Test
    fun extractsMediaItemsInThreadOrderAndSkipsTextOnlyPosts() {
        val items = ThreadMediaList.fromThread(sampleThread())

        assertEquals(3, items.size)
        assertEquals(listOf(0, 1, 2), items.map { it.indexInThread })
        assertEquals(listOf(100L, 102L, 103L), items.map { it.postId })
        assertEquals("https://i.4cdn.org/g/10.png", items[0].mediaUrl)
        assertEquals("https://i.4cdn.org/g/10s.jpg", items[0].thumbnailUrl)
        assertEquals("image/png", items[0].mimeType)
        assertEquals("g_10_op-image.png", items[0].displayName)
        assertFalse(items[0].isVideo)
        assertTrue(items[1].isVideo)
        assertEquals("video/webm", items[1].mimeType)
        assertEquals("g_20_video.webm", items[1].displayName)
        assertEquals(100L, items[1].threadId)
    }

    @Test
    fun findsAttachmentIndexByPostAndTimAndRejectsMismatches() {
        val thread = sampleThread()
        val items = ThreadMediaList.fromThread(thread)

        assertEquals(
            1,
            ThreadMediaList.findIndex(
                items,
                postId = 102L,
                attachment = thread.replies[1].attachment!!,
            ),
        )
        assertEquals(
            -1,
            ThreadMediaList.findIndex(
                items,
                postId = 100L,
                attachment = attachment(20L, ".webm", "video"),
            ),
        )
        assertEquals(
            -1,
            ThreadMediaList.findIndex(
                items,
                postId = 101L,
                attachment = attachment(999L, ".png", "missing"),
            ),
        )
    }

    @Test
    fun viewerRequestCarriesFullMediaListAndStartingIndex() {
        val thread = sampleThread()
        val items = ThreadMediaList.fromThread(thread)

        val request = MediaViewerRequest.fromThread(thread, items, 1)
        assertNotNull(request)
        request!!
        assertEquals("g", request.boardCode)
        assertEquals(100L, request.threadId)
        assertEquals(102L, request.postId)
        assertEquals(20L, request.attachment.tim)
        assertEquals(3, request.mediaItems.size)
        assertEquals(1, request.initialIndex)
        assertEquals(102L, request.currentItem.postId)
        assertEquals(103L, request.itemAt(2).postId)
        assertEquals(103L, request.itemAt(99).postId)
        assertEquals("https://i.4cdn.org/g/20.webm", request.mediaUrl)

        assertNull(MediaViewerRequest.fromThread(thread, items, 5))
        assertNull(MediaViewerRequest.fromThread(thread, emptyList(), 0))
    }

    @Test
    fun viewerRequestFallsBackToSingleAttachmentWhenNoListProvided() {
        val single = attachment(77L, ".jpg", "lonely")
        val request = MediaViewerRequest(
            boardCode = "g",
            postId = 55L,
            attachment = single,
        )

        assertEquals(1, request.mediaItems.size)
        assertEquals(0, request.initialIndex)
        assertEquals(55L, request.postId)
        assertEquals("g", request.mediaItems.single().boardCode)
        assertEquals("https://i.4cdn.org/g/77.jpg", request.mediaUrl)
        assertEquals("https://i.4cdn.org/g/77s.jpg", request.thumbnailUrl)

        val item = ThreadMediaItem("g", 100L, 55L, single, 0)
        val fromItem = MediaViewerRequest.fromItem(item)
        assertEquals(1, fromItem.mediaItems.size)
        assertEquals(55L, fromItem.postId)
    }

    @Test
    fun fromItemFindsIndexInsideProvidedMediaList() {
        val thread = sampleThread()
        val items = ThreadMediaList.fromThread(thread)

        val request = MediaViewerRequest.fromItem(items[2], items)
        assertEquals(2, request.startIndex)
        assertEquals(2, request.initialIndex)
        assertEquals(103L, request.currentItem.postId)
    }
}
