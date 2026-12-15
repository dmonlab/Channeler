package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchMediaDownloaderTest {

    private fun request(index: Int, ext: String = ".png"): MediaDownloadRequest {
        val attachment = AttachmentMetadata(
            tim = 1000L + index,
            ext = ext,
            fileSizeBytes = 100L,
            originalFilename = "file$index",
        )
        return ThreadMediaItem(
            boardCode = "g",
            threadId = 50L,
            postId = 200L + index,
            attachment = attachment,
            indexInThread = index,
        ).toDownloadRequest()
    }

    private fun successItem(request: MediaDownloadRequest) = DownloadedMediaItem(
        mediaUrl = request.mediaUrl,
        boardCode = request.boardCode,
        threadId = request.threadId,
        postId = request.postId,
        tim = request.attachment.tim,
        extension = request.attachment.ext,
        displayName = request.displayName,
        mimeType = request.mimeType,
        sizeBytes = 42L,
        contentUri = "content://media/fake/${request.postId}",
        savedToGallery = true,
        downloadedAtMillis = 1L,
    )

    @Test
    fun initializesSessionWithTotalCountAndThreadId() {
        val requests = listOf(request(0), request(1))
        val session = BatchMediaDownloader(
            downloader = object : MediaDownloader {
                override suspend fun download(
                    request: MediaDownloadRequest,
                    onProgress: (Long, Long?) -> Unit,
                ): DownloadResult = error("not used")
            },
        ).createSession(requests)

        val state = session.state.value
        assertEquals(BatchDownloadStatus.IDLE, state.status)
        assertEquals(2, state.total)
        assertEquals(50L, state.threadId)
        assertEquals(0, state.processed)
        assertFalse(state.isRunning)
    }

    @Test
    fun batchRecordsProgressAndCompletedItems() = runBlocking {
        val requests = listOf(request(0), request(1, ".webm"), request(2))
        val downloader = object : MediaDownloader {
            override suspend fun download(
                request: MediaDownloadRequest,
                onProgress: (Long, Long?) -> Unit,
            ): DownloadResult {
                onProgress(50L, 100L)
                onProgress(100L, 100L)
                return DownloadResult.Success(successItem(request))
            }
        }
        val session = BatchMediaDownloader(downloader).createSession(requests)

        val finalState = session.run()

        assertEquals(BatchDownloadStatus.COMPLETED, finalState.status)
        assertEquals(3, finalState.total)
        assertEquals(3, finalState.completed)
        assertEquals(0, finalState.failed)
        assertEquals(0, finalState.skipped)
        assertEquals(3, finalState.processed)
        assertEquals(0, finalState.pending)
        assertEquals(1f, finalState.fraction, 0.0001f)
        assertEquals(3, finalState.downloadedItems.size)
        assertEquals(listOf(200L, 201L, 202L), finalState.downloadedItems.map { it.postId })
        assertTrue(finalState.isFinished)
    }

    @Test
    fun failuresAndFilteredItemsAreCountedAndRetryOnlyRetriesFailures() = runBlocking {
        val requests = listOf(request(0), request(1), request(2))
        val failingUrl = requests[1].mediaUrl
        var attemptsOnFailingItem = 0
        val downloader = object : MediaDownloader {
            override suspend fun download(
                request: MediaDownloadRequest,
                onProgress: (Long, Long?) -> Unit,
            ): DownloadResult = when {
                request.mediaUrl == failingUrl && attemptsOnFailingItem == 0 -> {
                    attemptsOnFailingItem++
                    DownloadResult.Failure(
                        request = request,
                        error = DownloadError(DownloadErrorKind.NETWORK, "offline"),
                    )
                }

                request.mediaUrl == failingUrl -> {
                    attemptsOnFailingItem++
                    DownloadResult.Success(successItem(request))
                }

                request.postId == 200L -> DownloadResult.Skipped(request, reason = "spoiler")

                else -> DownloadResult.Success(successItem(request))
            }
        }
        val session = BatchMediaDownloader(downloader).createSession(requests)

        val first = session.run()
        assertEquals(BatchDownloadStatus.COMPLETED, first.status)
        assertEquals(1, first.completed)
        assertEquals(1, first.failed)
        assertEquals(1, first.skipped)
        assertEquals(3, first.processed)
        assertEquals(1f, first.fraction, 0.0001f)
        assertEquals(1, first.failures.size)
        assertEquals(failingUrl, first.failures.single().request.mediaUrl)
        assertEquals(DownloadErrorKind.NETWORK, first.failures.single().error.kind)

        val retried = session.retryFailed()

        assertEquals(BatchDownloadStatus.COMPLETED, retried.status)
        assertEquals(2, retried.completed)
        assertEquals(0, retried.failed)
        assertEquals(1, retried.skipped)
        assertEquals(3, retried.processed)
        assertTrue(retried.failures.isEmpty())
        assertEquals(2, attemptsOnFailingItem)
        assertEquals(2, retried.downloadedItems.size)
    }

    @Test
    fun retryFailedIsNoOpWhenNothingFailed() = runBlocking {
        val requests = listOf(request(0))
        var downloads = 0
        val downloader = object : MediaDownloader {
            override suspend fun download(
                request: MediaDownloadRequest,
                onProgress: (Long, Long?) -> Unit,
            ): DownloadResult {
                downloads++
                return DownloadResult.Success(successItem(request))
            }
        }
        val session = BatchMediaDownloader(downloader).createSession(requests)

        session.run()
        val state = session.retryFailed()

        assertEquals(1, downloads)
        assertEquals(BatchDownloadStatus.COMPLETED, state.status)
        assertEquals(1, state.completed)
        assertEquals(0, state.failed)
    }

    @Test
    fun emptyBatchCompletesImmediately() = runBlocking {
        val downloader = object : MediaDownloader {
            override suspend fun download(
                request: MediaDownloadRequest,
                onProgress: (Long, Long?) -> Unit,
            ): DownloadResult = error("not used")
        }
        val session = BatchMediaDownloader(downloader).createSession(emptyList())

        val state = session.run()

        assertEquals(BatchDownloadStatus.COMPLETED, state.status)
        assertEquals(0, state.total)
        assertEquals(0f, state.fraction, 0.0001f)
    }

    @Test
    fun cancelStopsRemainingItems() = runBlocking {
        val requests = listOf(request(0), request(1), request(2))
        val secondStarted = CompletableDeferred<Unit>()
        val downloader = object : MediaDownloader {
            override suspend fun download(
                request: MediaDownloadRequest,
                onProgress: (Long, Long?) -> Unit,
            ): DownloadResult {
                if (request.postId == 200L) {
                    onProgress(10L, 100L)
                    return DownloadResult.Success(successItem(request))
                }
                secondStarted.complete(Unit)
                awaitCancellation()
            }
        }
        val session = BatchMediaDownloader(downloader).createSession(requests)
        val job = launch {
            try {
                session.run()
            } catch (_: CancellationException) {
                // Expected: cancel() cancels the running session job.
            }
        }

        secondStarted.await()
        session.cancel()
        job.join()

        val state = session.state.value
        assertEquals(BatchDownloadStatus.CANCELLED, state.status)
        assertEquals(1, state.completed)
        assertEquals(0, state.failed)
        assertEquals(0, state.skipped)
        assertEquals(2, state.pending)
        assertFalse(state.isRunning)
        assertTrue(state.isFinished)
    }
}
