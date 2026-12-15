package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.remote.FourChanClientFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.io.InputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Streams a 4chan CDN attachment into [MediaStorage].
 *
 * Uses the dedicated unthrottled media OkHttp client built by
 * [FourChanClientFactory.createMediaClient] so downloads never contend with the
 * 1 request/second JSON API limiter. Filtering ([DownloadFilterHook]) runs before any
 * network call, and successful writes are announced to [DownloadedMediaObserver].
 */
class NetworkMediaDownloader(
    private val client: OkHttpClient,
    private val storage: MediaStorage,
    private val filterHook: DownloadFilterHook = AllowAllDownloadFilter,
    private val downloadedMediaObserver: DownloadedMediaObserver = NoOpDownloadedMediaObserver,
    private val clock: () -> Long = System::currentTimeMillis,
) : MediaDownloader {

    override suspend fun download(
        request: MediaDownloadRequest,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): DownloadResult {
        currentCoroutineContext().ensureActive()

        val decision = try {
            filterHook.evaluate(request)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // A misbehaving filter must not break downloads; default to allowing the file.
            DownloadDecision.Allow
        }
        if (decision is DownloadDecision.Skip) {
            return DownloadResult.Skipped(request = request, reason = decision.reason)
        }

        val httpRequest = Request.Builder()
            .url(request.mediaUrl)
            .header("User-Agent", FourChanClientFactory.USER_AGENT)
            .header("Accept", "*/*")
            .get()
            .build()
        val call = client.newCall(httpRequest)

        val job = currentCoroutineContext()[Job]
        val cancellationRegistration = job?.invokeOnCompletion { cause ->
            if (cause != null) call.cancel()
        }

        return try {
            val response = execute(call)
            response.use { httpResponse ->
                if (!httpResponse.isSuccessful) {
                    DownloadResult.Failure(
                        request = request,
                        error = DownloadError(
                            kind = DownloadErrorKind.HTTP,
                            message = "HTTP ${httpResponse.code} ${httpResponse.message}".trim(),
                            httpCode = httpResponse.code,
                        ),
                    )
                } else {
                    val body = httpResponse.body
                        ?: return@use DownloadResult.Failure(
                            request = request,
                            error = DownloadError(
                                kind = DownloadErrorKind.NETWORK,
                                message = "The server returned an empty response.",
                            ),
                        )
                    val totalBytes = body.contentLength()
                        .takeIf { it >= 0L }
                        ?: request.attachment.fileSizeBytes
                    val stored = withContext(Dispatchers.IO) {
                        storage.store(
                            displayName = request.displayName,
                            mimeType = request.mimeType,
                            inputStream = CancellableResponseStream(body.byteStream(), call, job),
                            expectedBytes = totalBytes,
                            onProgress = onProgress,
                        )
                    }
                    val item = DownloadedMediaItem(
                        mediaUrl = request.mediaUrl,
                        boardCode = request.boardCode,
                        threadId = request.threadId,
                        postId = request.postId,
                        tim = request.attachment.tim,
                        extension = request.attachment.ext,
                        displayName = stored.displayName,
                        mimeType = stored.mimeType,
                        sizeBytes = stored.sizeBytes,
                        contentUri = stored.uri,
                        savedToGallery = stored.savedToGallery,
                        downloadedAtMillis = clock(),
                    )
                    notifyObserver(item)
                    DownloadResult.Success(item)
                }
            }
        } catch (cancellation: CancellationException) {
            call.cancel()
            throw cancellation
        } catch (storageError: MediaStorageException) {
            val kind = if (storageError.failure == MediaStorageFailure.READ_FAILED) {
                DownloadErrorKind.NETWORK
            } else {
                DownloadErrorKind.STORAGE
            }
            DownloadResult.Failure(
                request = request,
                error = DownloadError(
                    kind = kind,
                    message = storageError.message ?: "Couldn't save the file.",
                    cause = storageError,
                ),
            )
        } catch (io: IOException) {
            DownloadResult.Failure(
                request = request,
                error = DownloadError(
                    kind = DownloadErrorKind.NETWORK,
                    message = io.message ?: "Network error while downloading.",
                    cause = io,
                ),
            )
        } catch (error: Exception) {
            DownloadResult.Failure(
                request = request,
                error = DownloadError(
                    kind = DownloadErrorKind.UNKNOWN,
                    message = error.message ?: "Download failed.",
                    cause = error,
                ),
            )
        } finally {
            cancellationRegistration?.dispose()
        }
    }

    private suspend fun notifyObserver(item: DownloadedMediaItem) {
        try {
            downloadedMediaObserver.onMediaDownloaded(item)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // Observer failures (for example a future Room write) must not fail the download.
        }
    }

    private suspend fun execute(call: Call): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!continuation.isCancelled) {
                    continuation.resumeWithException(e)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                if (continuation.isCancelled) {
                    response.close()
                } else {
                    continuation.resume(response)
                }
            }
        })
    }
}

/**
 * Lets long response-body reads observe coroutine cancellation: the next read cancels
 * the OkHttp call and throws [CancellationException] so pending MediaStore rows can be
 * cleaned up instead of leaving truncated files behind.
 */
private class CancellableResponseStream(
    private val delegate: InputStream,
    private val call: Call,
    private val job: Job?,
) : InputStream() {

    override fun read(): Int {
        checkActive()
        return delegate.read()
    }

    override fun read(buffer: ByteArray): Int {
        checkActive()
        return delegate.read(buffer)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        checkActive()
        return delegate.read(buffer, offset, length)
    }

    override fun available(): Int = delegate.available()

    override fun close() = delegate.close()

    private fun checkActive() {
        if (job != null && !job.isActive) {
            call.cancel()
            throw CancellationException("Download cancelled")
        }
    }
}
