package com.dmonlab.channeler.ui.archives

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchiveSyncPreferences
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.repository.ArchiveRepository
import com.dmonlab.channeler.data.repository.ArchiveSyncResult
import com.dmonlab.channeler.data.repository.ArchiveSyncSummary
import com.dmonlab.channeler.data.work.ArchiveSyncScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Owns archive list observation, on-demand sync, pause/resume, delete and sync settings. */
class ArchivesViewModel(
    private val archiveRepository: ArchiveRepository,
    private val syncPreferences: ArchiveSyncPreferences,
    private val onPreferencesChanged: () -> Unit = {},
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ArchivesUiState(
            wifiOnly = syncPreferences.wifiOnly.value,
            syncIntervalMinutes = syncPreferences.syncIntervalMinutes.value,
        ),
    )
    val uiState: StateFlow<ArchivesUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observePreferences()
        observeThreads()
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        observeThreads()
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    fun syncNow(thread: ArchivedThread) {
        val state = _uiState.value
        if (state.isSyncingAny) return
        _uiState.update { it.copy(syncingThreadKey = thread.threadKey) }
        viewModelScope.launch {
            val message = try {
                messageFor(
                    result = archiveRepository.syncThread(thread.boardCode, thread.threadId),
                    boardCode = thread.boardCode,
                    threadId = thread.threadId,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                ArchivesMessage(
                    R.string.archives_message_sync_failed,
                    listOf(error.message.orEmpty()),
                )
            }
            _uiState.update { it.copy(syncingThreadKey = null, message = message) }
        }
    }

    fun syncAllNow() {
        val state = _uiState.value
        if (state.isSyncingAny) return
        _uiState.update {
            it.copy(
                isSyncingAll = true,
                syncProgressCompleted = 0,
                syncProgressTotal = state.activeCount,
            )
        }
        viewModelScope.launch {
            val message = try {
                val summary = archiveRepository.syncAllActiveThreads { completed, total ->
                    _uiState.update {
                        it.copy(
                            syncProgressCompleted = completed,
                            syncProgressTotal = total,
                        )
                    }
                }
                summaryMessage(summary)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                ArchivesMessage(
                    R.string.archives_message_sync_failed,
                    listOf(error.message.orEmpty()),
                )
            }
            _uiState.update {
                it.copy(
                    isSyncingAll = false,
                    syncProgressCompleted = 0,
                    syncProgressTotal = 0,
                    message = message,
                )
            }
        }
    }

    fun togglePaused(thread: ArchivedThread) {
        if (thread.status == ArchivedThreadStatus.ARCHIVED_404) return
        val pause = thread.status == ArchivedThreadStatus.ACTIVE
        viewModelScope.launch {
            val message = try {
                archiveRepository.setPaused(thread.boardCode, thread.threadId, pause)
                ArchivesMessage(
                    if (pause) R.string.archives_message_paused else R.string.archives_message_resumed,
                    listOf(thread.boardCode, thread.threadId),
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                ArchivesMessage(
                    R.string.archives_message_sync_failed,
                    listOf(error.message.orEmpty()),
                )
            }
            _uiState.update { it.copy(message = message) }
        }
    }

    fun requestDelete(thread: ArchivedThread) {
        _uiState.update { it.copy(pendingDelete = thread) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val thread = _uiState.value.pendingDelete ?: return
        viewModelScope.launch {
            val message = try {
                archiveRepository.unwatchThread(thread.boardCode, thread.threadId)
                ArchivesMessage(
                    R.string.archives_message_unwatched,
                    listOf(thread.boardCode, thread.threadId),
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                ArchivesMessage(
                    R.string.archives_message_sync_failed,
                    listOf(error.message.orEmpty()),
                )
            }
            _uiState.update { it.copy(pendingDelete = null, message = message) }
        }
    }

    fun setWifiOnly(enabled: Boolean) {
        syncPreferences.setWifiOnly(enabled)
        onPreferencesChanged()
    }

    fun setSyncInterval(minutes: Int) {
        syncPreferences.setSyncIntervalMinutes(minutes)
        onPreferencesChanged()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            try {
                combine(
                    syncPreferences.wifiOnly,
                    syncPreferences.syncIntervalMinutes,
                ) { wifiOnly, interval ->
                    wifiOnly to interval
                }.collect { (wifiOnly, interval) ->
                    _uiState.update {
                        it.copy(
                            wifiOnly = wifiOnly,
                            syncIntervalMinutes = interval,
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Preference observation failures keep the default settings.
            }
        }
    }

    private fun observeThreads() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            try {
                archiveRepository.threads.collect { threads ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            threads = threads,
                            error = null,
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = error.message,
                    )
                }
            }
        }
    }

    private fun messageFor(
        result: ArchiveSyncResult,
        boardCode: String,
        threadId: Long,
    ): ArchivesMessage = when (result) {
        is ArchiveSyncResult.Success -> if (result.addedPosts > 0) {
            ArchivesMessage(
                R.string.archives_message_synced_new,
                listOf(boardCode, threadId, result.addedPosts),
            )
        } else {
            ArchivesMessage(
                R.string.archives_message_synced_up_to_date,
                listOf(boardCode, threadId),
            )
        }

        is ArchiveSyncResult.NotFound -> ArchivesMessage(
            R.string.archives_message_archived_404,
            listOf(boardCode, threadId),
        )

        is ArchiveSyncResult.NotWatched -> ArchivesMessage(
            R.string.archives_message_not_watched,
            listOf(boardCode, threadId),
        )

        is ArchiveSyncResult.Failure -> ArchivesMessage(
            R.string.archives_message_sync_failed,
            listOf(result.error.message),
        )
    }

    private fun summaryMessage(summary: ArchiveSyncSummary): ArchivesMessage = if (!summary.hasWork) {
        ArchivesMessage(R.string.archives_message_nothing_to_sync)
    } else {
        ArchivesMessage(
            R.string.archives_message_sync_all_result,
            listOf(
                summary.checkedThreads,
                summary.addedPosts,
                summary.archived404Threads,
                summary.failedThreads,
            ),
        )
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                val container = application.container
                ArchivesViewModel(
                    archiveRepository = container.archiveRepository,
                    syncPreferences = container.archiveSyncPreferences,
                    onPreferencesChanged = {
                        ArchiveSyncScheduler.schedulePeriodic(
                            application,
                            container.archiveSyncPreferences,
                        )
                    },
                )
            }
        }
    }
}
