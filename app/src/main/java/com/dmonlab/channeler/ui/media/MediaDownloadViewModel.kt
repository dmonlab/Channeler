package com.dmonlab.channeler.ui.media

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.media.BatchDownloadSession
import com.dmonlab.channeler.data.media.BatchDownloadState
import com.dmonlab.channeler.data.media.BatchMediaDownloader
import com.dmonlab.channeler.data.media.DownloadError
import com.dmonlab.channeler.data.media.DownloadErrorKind
import com.dmonlab.channeler.data.media.DownloadResult
import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.media.MediaDownloadRequest
import com.dmonlab.channeler.data.media.MediaDownloader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SingleDownloadStatus {
    IN_PROGRESS,
    SUCCESS,
    FAILED,
    SKIPPED,
}

data class SingleDownloadUiState(
    val mediaUrl: String,
    val displayName: String,
    val status: SingleDownloadStatus,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long? = null,
    val errorMessage: String? = null,
    val downloadedItem: DownloadedMediaItem? = null,
) {
    val progress: Float?
        get() = totalBytes
            ?.takeIf { it > 0L }
            ?.let { (bytesDownloaded.toFloat() / it.toFloat()).coerceIn(0f, 1f) }
}

enum class SingleDownloadEventKind {
    SUCCESS,
    FAILURE,
    SKIPPED,
}

data class SingleDownloadEvent(
    val id: Long,
    val mediaUrl: String,
    val fileName: String,
    val kind: SingleDownloadEventKind,
    val message: String? = null,
    val savedLocation: String? = null,
)

/**
 * Coordinates single-file saves from the full-screen viewer and batch "download all"
 * runs from the thread screen. One instance is shared by the app shell so the viewer and
 * the thread underneath observe the same download state.
 */
class MediaDownloadViewModel(
    private val downloader: MediaDownloader,
    private val batchDownloader: BatchMediaDownloader,
) : ViewModel() {

    private val _singleStates = MutableStateFlow<Map<String, SingleDownloadUiState>>(emptyMap())
    val singleStates: StateFlow<Map<String, SingleDownloadUiState>> = _singleStates.asStateFlow()

    private val _singleEvent = MutableStateFlow<SingleDownloadEvent?>(null)
    val singleEvent: StateFlow<SingleDownloadEvent?> = _singleEvent.asStateFlow()

    private val _batchState = MutableStateFlow(BatchDownloadState())
    val batchState: StateFlow<BatchDownloadState> = _batchState.asStateFlow()

    private val singleJobs = mutableMapOf<String, Job>()
    private var nextEventId = 0L
    private var batchSession: BatchDownloadSession? = null
    private var batchCollectJob: Job? = null
    private var batchRunJob: Job? = null
    private var batchGeneration = 0L

    fun downloadSingle(request: MediaDownloadRequest) {
        val key = request.mediaUrl
        if (_singleStates.value[key]?.status == SingleDownloadStatus.IN_PROGRESS) return
        if (singleJobs[key]?.isActive == true) return

        _singleStates.update { states ->
            states + (
                key to SingleDownloadUiState(
                    mediaUrl = key,
                    displayName = request.displayName,
                    status = SingleDownloadStatus.IN_PROGRESS,
                    totalBytes = request.attachment.fileSizeBytes,
                )
                )
        }

        singleJobs[key] = viewModelScope.launch {
            val result = try {
                downloader.download(request) { downloadedBytes, totalBytes ->
                    _singleStates.update { states ->
                        val current = states[key] ?: return@update states
                        states + (
                            key to current.copy(
                                bytesDownloaded = downloadedBytes,
                                totalBytes = totalBytes ?: current.totalBytes,
                            )
                            )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                DownloadResult.Failure(
                    request = request,
                    error = DownloadError(
                        kind = DownloadErrorKind.UNKNOWN,
                        message = error.message ?: "Download failed.",
                        cause = error,
                    ),
                )
            }

            val finalState = when (result) {
                is DownloadResult.Success -> SingleDownloadUiState(
                    mediaUrl = key,
                    displayName = result.item.displayName,
                    status = SingleDownloadStatus.SUCCESS,
                    bytesDownloaded = result.item.sizeBytes,
                    totalBytes = result.item.sizeBytes,
                    downloadedItem = result.item,
                )

                is DownloadResult.Skipped -> SingleDownloadUiState(
                    mediaUrl = key,
                    displayName = request.displayName,
                    status = SingleDownloadStatus.SKIPPED,
                    errorMessage = result.reason,
                )

                is DownloadResult.Failure -> SingleDownloadUiState(
                    mediaUrl = key,
                    displayName = request.displayName,
                    status = SingleDownloadStatus.FAILED,
                    errorMessage = result.error.message,
                )
            }
            _singleStates.update { states -> states + (key to finalState) }
            when (result) {
                is DownloadResult.Success -> emitSingleEvent(
                    request = request,
                    kind = SingleDownloadEventKind.SUCCESS,
                    savedLocation = result.item.contentUri,
                )

                is DownloadResult.Skipped -> emitSingleEvent(
                    request = request,
                    kind = SingleDownloadEventKind.SKIPPED,
                    message = result.reason,
                )

                is DownloadResult.Failure -> emitSingleEvent(
                    request = request,
                    kind = SingleDownloadEventKind.FAILURE,
                    message = result.error.message,
                )
            }
            singleJobs.remove(key)
        }
    }

    fun consumeSingleEvent(id: Long) {
        if (_singleEvent.value?.id == id) {
            _singleEvent.value = null
        }
    }

    fun downloadAll(requests: List<MediaDownloadRequest>) {
        if (requests.isEmpty()) return
        val generation = ++batchGeneration
        batchSession?.cancel()
        batchRunJob?.cancel()
        batchCollectJob?.cancel()

        val session = batchDownloader.createSession(requests)
        batchSession = session
        _batchState.value = session.state.value
        batchCollectJob = viewModelScope.launch {
            session.state.collect { state ->
                if (generation == batchGeneration) {
                    _batchState.value = state
                }
            }
        }
        batchRunJob = viewModelScope.launch {
            val finalState = try {
                session.run()
            } catch (cancellation: CancellationException) {
                session.state.value
            }
            if (generation == batchGeneration) {
                _batchState.value = finalState
                batchCollectJob?.cancel()
            }
        }
    }

    fun retryFailedBatch() {
        val session = batchSession ?: return
        val current = session.state.value
        if (current.isRunning || current.failures.isEmpty()) return
        val generation = ++batchGeneration
        batchRunJob?.cancel()
        batchCollectJob?.cancel()
        batchCollectJob = viewModelScope.launch {
            session.state.collect { state ->
                if (generation == batchGeneration) {
                    _batchState.value = state
                }
            }
        }
        batchRunJob = viewModelScope.launch {
            val finalState = try {
                session.retryFailed()
            } catch (cancellation: CancellationException) {
                session.state.value
            }
            if (generation == batchGeneration) {
                _batchState.value = finalState
                batchCollectJob?.cancel()
            }
        }
    }

    fun cancelBatch() {
        batchSession?.cancel()
    }

    private fun emitSingleEvent(
        request: MediaDownloadRequest,
        kind: SingleDownloadEventKind,
        message: String? = null,
        savedLocation: String? = null,
    ) {
        nextEventId += 1L
        _singleEvent.value = SingleDownloadEvent(
            id = nextEventId,
            mediaUrl = request.mediaUrl,
            fileName = request.displayName,
            kind = kind,
            message = message,
            savedLocation = savedLocation,
        )
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                MediaDownloadViewModel(
                    downloader = application.container.mediaDownloader,
                    batchDownloader = application.container.batchMediaDownloader,
                )
            }
        }
    }
}
