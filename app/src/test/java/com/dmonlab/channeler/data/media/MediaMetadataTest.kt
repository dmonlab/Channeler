package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.remote.FourChanUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaMetadataTest {

    @Test
    fun mimeTypesCoverImagesAndVideos() {
        assertEquals("image/jpeg", MediaMimeTypes.mimeTypeForExtension(".jpg"))
        assertEquals("image/jpeg", MediaMimeTypes.mimeTypeForExtension(".JPG"))
        assertEquals("image/jpeg", MediaMimeTypes.mimeTypeForExtension("jpeg"))
        assertEquals("image/png", MediaMimeTypes.mimeTypeForExtension(".png"))
        assertEquals("image/gif", MediaMimeTypes.mimeTypeForExtension(".gif"))
        assertEquals("video/webm", MediaMimeTypes.mimeTypeForExtension(".webm"))
        assertEquals("video/mp4", MediaMimeTypes.mimeTypeForExtension(".mp4"))
        assertEquals(MediaMimeTypes.MIME_OCTET_STREAM, MediaMimeTypes.mimeTypeForExtension(".swf"))
        assertEquals(MediaMimeTypes.MIME_OCTET_STREAM, MediaMimeTypes.mimeTypeForExtension(""))
    }

    @Test
    fun extensionsAndMimeTypesMapToKindAndCollection() {
        assertEquals(MediaKind.IMAGE, MediaMimeTypes.kindForExtension(".png"))
        assertEquals(MediaKind.VIDEO, MediaMimeTypes.kindForExtension(".webm"))
        assertEquals(MediaKind.OTHER, MediaMimeTypes.kindForExtension(".txt"))

        assertEquals(MediaCollection.PICTURES, MediaMimeTypes.collectionForExtension(".jpg"))
        assertEquals(MediaCollection.PICTURES, MediaMimeTypes.collectionForExtension(".jpeg"))
        assertEquals(MediaCollection.PICTURES, MediaMimeTypes.collectionForExtension(".png"))
        assertEquals(MediaCollection.PICTURES, MediaMimeTypes.collectionForExtension(".gif"))
        assertEquals(MediaCollection.MOVIES, MediaMimeTypes.collectionForExtension(".webm"))
        assertEquals(MediaCollection.MOVIES, MediaMimeTypes.collectionForExtension(".mp4"))
        assertEquals(
            MediaCollection.DOWNLOADS,
            MediaMimeTypes.collectionForMimeType("application/octet-stream"),
        )
        assertTrue(MediaMimeTypes.isImageExtension(".PNG"))
        assertTrue(MediaMimeTypes.isVideoExtension(".WEBM"))
        assertFalse(MediaMimeTypes.isVideoExtension(".png"))
    }

    @Test
    fun displayNameSanitizesUnsafeCharactersAndPrefixesBoardAndTim() {
        val attachment = AttachmentMetadata(
            tim = 1745612650141L,
            ext = ".png",
            originalFilename = "my/weird:name*?",
        )
        assertEquals(
            "g_1745612650141_my_weird_name.png",
            MediaFileNames.buildDisplayName("g", attachment),
        )
    }

    @Test
    fun displayNameFallsBackWhenOriginalNameIsMissingAndNormalizesExtension() {
        val noName = AttachmentMetadata(tim = 42L, ext = "WEBM", originalFilename = null)
        assertEquals("g_42_file.webm", MediaFileNames.buildDisplayName(" G ", noName))

        val weirdName = AttachmentMetadata(
            tim = 7L,
            ext = ".jpg",
            originalFilename = "../../etc/passwd",
        )
        val displayName = MediaFileNames.buildDisplayName("g", weirdName)
        assertEquals("g_7_etc_passwd.jpg", displayName)
        assertFalse(displayName.contains("/"))
    }

    @Test
    fun displayNameTruncatesVeryLongBaseNames() {
        val longName = "a".repeat(200)
        val attachment = AttachmentMetadata(tim = 9L, ext = ".png", originalFilename = longName)
        val displayName = MediaFileNames.buildDisplayName("g", attachment)
        val expected = "g_9_${"a".repeat(60)}.png"
        assertEquals(expected, displayName)
    }

    @Test
    fun downloadRequestCarriesUrlMimeNameAndCollection() {
        val attachment = AttachmentMetadata(
            tim = 1700000000123L,
            ext = ".webm",
            width = 640,
            height = 360,
            fileSizeBytes = 4096L,
            originalFilename = "clip",
        )
        val item = ThreadMediaItem(
            boardCode = "g",
            threadId = 100L,
            postId = 101L,
            attachment = attachment,
            indexInThread = 2,
        )

        assertEquals("https://i.4cdn.org/g/1700000000123.webm", item.mediaUrl)
        assertEquals("https://i.4cdn.org/g/1700000000123s.jpg", item.thumbnailUrl)
        assertEquals("video/webm", item.mimeType)
        assertEquals("g_1700000000123_clip.webm", item.displayName)
        assertTrue(item.isVideo)
        assertFalse(item.isImage)
        assertEquals(
            FourChanUrls.mediaUrl("g", attachment),
            item.mediaUrl,
        )

        val request = item.toDownloadRequest()
        assertEquals("g", request.boardCode)
        assertEquals(100L, request.threadId)
        assertEquals(101L, request.postId)
        assertEquals(item.mediaUrl, request.mediaUrl)
        assertEquals("video/webm", request.mimeType)
        assertEquals("g_1700000000123_clip.webm", request.displayName)
        assertEquals(MediaCollection.MOVIES, request.collection)
        assertEquals("clip.webm", request.fileName)
    }
}
