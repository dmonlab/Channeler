package com.dmonlab.channeler.data.media

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

enum class BatchDownloadStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    CANCELLED,
}

data class BatchDownloadFailure(
    val request: MediaDownloadRequest,
    val error: DownloadError,
)

data class BatchDownloadSkip(
    val request: MediaDownloadRequest,
    val reason: String? = null,
)

/** Snapshot of a batch ("download all media in thread") run. */
data class BatchDownloadState(
    val threadId: Long? = null,
    val status: BatchDownloadStatus = BatchDownloadStatus.IDLE,
    val total: Int = 0,
    val completed: Int = 0,
    val failed: Int = 0,
    val skipped: Int = 0,
    val currentRequest: MediaDownloadRequest? = null,
    val currentBytesDownloaded: Long = 0L,
    val currentTotalBytes: Long? = null,
    val failures: List<BatchDownloadFailure> = emptyList(),
    val skippedItems: List<BatchDownloadSkip> = emptyList(),
    val downloadedItems: List<DownloadedMediaItem> = emptyList(),
) {
    val processed: Int get() = completed + failed + skipped
    val pending: Int get() = (total - processed).coerceAtLeast(0)
    val fraction: Float
        get() = if (total <= 0) 0f else (processed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val isRunning: Boolean get() = status == BatchDownloadStatus.RUNNING
    val isFinished: Boolean get() = status == BatchDownloadStatus.COMPLETED || status == BatchDownloadStatus.CANCELLED
}

/**
 * Runs a queue of [MediaDownloadRequest]s sequentially through [MediaDownloader],
 * exposing live progress, cancellation and retry-of-failures.
 *
 * The session is deliberately independent of Android so its state transitions are
 * covered by JVM unit tests.
 */
class BatchDownloadSession internal constructor(
    private val downloader: MediaDownloader,
    private val requests: List<MediaDownloadRequest>,
) {
    private val _state = MutableStateFlow(
        BatchDownloadState(
            threadId = requests.firstOrNull()?.threadId,
            total = requests.size,
        ),
    )
    val state: StateFlow<BatchDownloadState> = _state.asStateFlow()

    private val running = AtomicBoolean(false)

    @Volatile
    private var cancelled = false

    private var activeJob: Job? = null

    /** Launches [run] on [scope], returning the job so callers can await or cancel it. */
    fun start(scope: CoroutineScope): Job = scope.launch {
        try {
            run()
        } catch (_: CancellationException) {
            // run() records the CANCELLED state before propagating cancellation.
        }
    }

    /** Downloads all requests from the start, replacing any previous run state. */
    suspend fun run(): BatchDownloadState {
        if (!running.compareAndSet(false, true)) return _state.value
        activeJob = currentCoroutineContext()[Job]
        cancelled = false
        _state.value = BatchDownloadState(
            threadId = requests.firstOrNull()?.threadId,
            status = if (requests.isEmpty()) BatchDownloadStatus.COMPLETED else BatchDownloadStatus.RUNNING,
            total = requests.size,
        )
        return try {
            process(requests)
        } finally {
            activeJob = null
            running.set(false)
        }
    }

    /** Retries only the requests that failed during the previous run. */
    suspend fun retryFailed(): BatchDownloadState {
        if (!running.compareAndSet(false, true)) return _state.value
        activeJob = currentCoroutineContext()[Job]
        val failedRequests = _state.value.failures.map { it.request }
        if (failedRequests.isEmpty()) {
            activeJob = null
            running.set(false)
            return _state.value
        }
        cancelled = false
        _state.update {
            it.copy(
                status = BatchDownloadStatus.RUNNING,
                failed = 0,
                failures = emptyList(),
                currentRequest = null,
                currentBytesDownloaded = 0L,
                currentTotalBytes = null,
            )
        }
        return try {
            process(failedRequests)
        } finally {
            activeJob = null
            running.set(false)
        }
    }

    /** Requests cancellation of the active download and stops processing remaining items. */
    fun cancel() {
        cancelled = true
        activeJob?.cancel()
    }

    private suspend fun process(queue: List<MediaDownloadRequest>): BatchDownloadState {
        for (request in queue) {
            if (cancelled || !currentCoroutineContext().isActive) {
                return markCancelled()
            }
            _state.update {
                it.copy(
                    currentRequest = request,
                    currentBytesDownloaded = 0L,
                    currentTotalBytes = request.attachment.fileSizeBytes,
                )
            }
            val result = try {
                downloader.download(request) { downloadedBytes, totalBytes ->
                    _state.update { state ->
                        if (state.currentRequest?.mediaUrl == request.mediaUrl) {
                            state.copy(
                                currentBytesDownloaded = downloadedBytes,
                                currentTotalBytes = totalBytes ?: state.currentTotalBytes,
                            )
                        } else {
                            state
                        }
                    }
                }
            } catch (cancellation: CancellationException) {
                markCancelled()
                throw cancellation
            }

            _state.update { state ->
                when (result) {
                    is DownloadResult.Success -> state.copy(
                        completed = state.completed + 1,
                        downloadedItems = state.downloadedItems + result.item,
                        currentRequest = null,
                        currentBytesDownloaded = 0L,
                        currentTotalBytes = null,
                    )

                    is DownloadResult.Skipped -> state.copy(
                        skipped = state.skipped + 1,
                        skippedItems = state.skippedItems + BatchDownloadSkip(
                            request = result.request,
                            reason = result.reason,
                        ),
                        currentRequest = null,
                        currentBytesDownloaded = 0L,
                        currentTotalBytes = null,
                    )

                    is DownloadResult.Failure -> state.copy(
                        failed = state.failed + 1,
                        failures = state.failures + BatchDownloadFailure(result.request, result.error),
                        currentRequest = null,
                        currentBytesDownloaded = 0L,
                        currentTotalBytes = null,
                    )
                }
            }
            if (cancelled) {
                return markCancelled()
            }
        }
        _state.update {
            it.copy(
                status = BatchDownloadStatus.COMPLETED,
                currentRequest = null,
                currentBytesDownloaded = 0L,
                currentTotalBytes = null,
            )
        }
        return _state.value
    }

    private fun markCancelled(): BatchDownloadState {
        _state.update {
            it.copy(
                status = BatchDownloadStatus.CANCELLED,
                currentRequest = null,
                currentBytesDownloaded = 0L,
                currentTotalBytes = null,
            )
        }
        return _state.value
    }
}

class BatchMediaDownloader(
    private val downloader: MediaDownloader,
) {
    fun createSession(requests: List<MediaDownloadRequest>): BatchDownloadSession =
        BatchDownloadSession(downloader = downloader, requests = requests)
}
