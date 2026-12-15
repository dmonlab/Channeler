package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.remote.FourChanUrls
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InputStream

class MediaDownloaderTest {

    private class FakeStorage(
        private val failure: MediaStorageException? = null,
    ) : MediaStorage {
        var storeCalled = false
        var storedDisplayName: String? = null
        var storedMimeType: String? = null
        var storedBytes: ByteArray? = null
        var progressUpdates = mutableListOf<Pair<Long, Long?>>()

        override suspend fun store(
            displayName: String,
            mimeType: String,
            inputStream: InputStream,
            expectedBytes: Long?,
            onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
        ): StoredMediaFile {
            storeCalled = true
            failure?.let { throw it }
            val bytes = inputStream.readBytes()
            storedDisplayName = displayName
            storedMimeType = mimeType
            storedBytes = bytes
            progressUpdates += bytes.size.toLong() to expectedBytes
            onProgress(bytes.size.toLong(), expectedBytes)
            return StoredMediaFile(
                uri = "content://media/fake/1",
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = bytes.size.toLong(),
                savedToGallery = true,
            )
        }
    }

    private class RecordingObserver : DownloadedMediaObserver {
        val items = mutableListOf<DownloadedMediaItem>()
        override suspend fun onMediaDownloaded(item: DownloadedMediaItem) {
            items += item
        }
    }

    private fun sampleAttachment() = AttachmentMetadata(
        tim = 123L,
        ext = ".png",
        width = 640,
        height = 360,
        fileSizeBytes = 9L,
        originalFilename = "image",
    )

    private fun sampleRequest(attachment: AttachmentMetadata = sampleAttachment()): MediaDownloadRequest =
        MediaDownloadRequest(
            boardCode = "g",
            threadId = 77L,
            postId = 55L,
            attachment = attachment,
            mediaUrl = FourChanUrls.mediaUrl("g", attachment),
            thumbnailUrl = FourChanUrls.thumbnailUrl("g", attachment),
            displayName = MediaFileNames.buildDisplayName("g", attachment),
            mimeType = MediaMimeTypes.mimeTypeForExtension(attachment.ext),
        )

    private fun clientResponding(responder: (Request) -> Response): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                responder(request).newBuilder().request(request).build()
            }
            .build()

    private fun okResponse(request: Request, body: ByteArray, contentType: String = "image/png"): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .header("Content-Type", contentType)
            .body(body.toResponseBody(contentType.toMediaType()))
            .build()

    @Test
    fun streamsMediaIntoStorageAndNotifiesObserver() = runBlocking {
        val payload = "hello-png".toByteArray()
        val storage = FakeStorage()
        val observer = RecordingObserver()
        val downloader = NetworkMediaDownloader(
            client = clientResponding { request -> okResponse(request, payload) },
            storage = storage,
            downloadedMediaObserver = observer,
            clock = { 1_234_567L },
        )
        val progressEvents = mutableListOf<Pair<Long, Long?>>()

        val result = downloader.download(sampleRequest()) { downloadedBytes, totalBytes ->
            progressEvents += downloadedBytes to totalBytes
        }

        assertTrue(result is DownloadResult.Success)
        result as DownloadResult.Success
        assertEquals("g_123_image.png", result.item.displayName)
        assertEquals("image/png", result.item.mimeType)
        assertEquals(payload.size.toLong(), result.item.sizeBytes)
        assertEquals("content://media/fake/1", result.item.contentUri)
        assertTrue(result.item.savedToGallery)
        assertEquals(1_234_567L, result.item.downloadedAtMillis)
        assertEquals("g", result.item.boardCode)
        assertEquals(77L, result.item.threadId)
        assertEquals(55L, result.item.postId)
        assertEquals(123L, result.item.tim)
        assertTrue(storage.storeCalled)
        assertArrayEquals(payload, storage.storedBytes)
        assertEquals("g_123_image.png", storage.storedDisplayName)
        assertEquals("image/png", storage.storedMimeType)
        assertEquals(1, observer.items.size)
        assertEquals("g_123_image.png", observer.items.single().displayName)
        assertTrue(progressEvents.isNotEmpty())
        assertEquals(payload.size.toLong(), progressEvents.last().first)
    }

    @Test
    fun filterHookSkipsBeforeAnyNetworkRequest() = runBlocking {
        var networkCalled = false
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                networkCalled = true
                chain.proceed(chain.request())
            }
            .build()
        val storage = FakeStorage()
        val filter = object : DownloadFilterHook {
            override suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision =
                DownloadDecision.Skip(reason = "matches spoiler rule")
        }
        val downloader = NetworkMediaDownloader(
            client = client,
            storage = storage,
            filterHook = filter,
        )

        val result = downloader.download(sampleRequest())

        assertTrue(result is DownloadResult.Skipped)
        result as DownloadResult.Skipped
        assertEquals("matches spoiler rule", result.reason)
        assertFalse(networkCalled)
        assertFalse(storage.storeCalled)
    }

    @Test
    fun failingFilterHookDefaultsToAllowingTheDownload() = runBlocking {
        val payload = "ok".toByteArray()
        val filter = object : DownloadFilterHook {
            override suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision {
                throw IllegalStateException("filter exploded")
            }
        }
        val downloader = NetworkMediaDownloader(
            client = clientResponding { request -> okResponse(request, payload) },
            storage = FakeStorage(),
            filterHook = filter,
        )

        val result = downloader.download(sampleRequest())

        assertTrue(result is DownloadResult.Success)
    }

    @Test
    fun mapsHttpErrorToFailureWithoutWritingStorage() = runBlocking {
        val storage = FakeStorage()
        val downloader = NetworkMediaDownloader(
            client = clientResponding { request ->
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .header("Content-Type", "text/plain")
                    .body("".toResponseBody("text/plain".toMediaType()))
                    .build()
            },
            storage = storage,
        )

        val result = downloader.download(sampleRequest())

        assertTrue(result is DownloadResult.Failure)
        result as DownloadResult.Failure
        assertEquals(DownloadErrorKind.HTTP, result.error.kind)
        assertEquals(404, result.error.httpCode)
        assertFalse(storage.storeCalled)
    }

    @Test
    fun mapsOutOfSpaceStorageErrorToStorageFailure() = runBlocking {
        val storage = FakeStorage(
            failure = MediaStorageException(
                MediaStorageFailure.OUT_OF_SPACE,
                "Not enough storage space to save the file.",
            ),
        )
        val downloader = NetworkMediaDownloader(
            client = clientResponding { request -> okResponse(request, "data".toByteArray()) },
            storage = storage,
        )

        val result = downloader.download(sampleRequest())

        assertTrue(result is DownloadResult.Failure)
        result as DownloadResult.Failure
        assertEquals(DownloadErrorKind.STORAGE, result.error.kind)
        assertEquals("Not enough storage space to save the file.", result.error.message)
    }

    @Test
    fun mapsStorageReadFailureToNetworkFailure() = runBlocking {
        val storage = FakeStorage(
            failure = MediaStorageException(
                MediaStorageFailure.READ_FAILED,
                "connection reset",
            ),
        )
        val downloader = NetworkMediaDownloader(
            client = clientResponding { request -> okResponse(request, "data".toByteArray()) },
            storage = storage,
        )

        val result = downloader.download(sampleRequest())

        assertTrue(result is DownloadResult.Failure)
        result as DownloadResult.Failure
        assertEquals(DownloadErrorKind.NETWORK, result.error.kind)
    }

    @Test
    fun observerFailureDoesNotFailTheDownload() = runBlocking {
        val observer = object : DownloadedMediaObserver {
            override suspend fun onMediaDownloaded(item: DownloadedMediaItem) {
                throw IllegalStateException("room is down")
            }
        }
        val downloader = NetworkMediaDownloader(
            client = clientResponding { request -> okResponse(request, "data".toByteArray()) },
            storage = FakeStorage(),
            downloadedMediaObserver = observer,
        )

        val result = downloader.download(sampleRequest())

        assertTrue(result is DownloadResult.Success)
    }
}
