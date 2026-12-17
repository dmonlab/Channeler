package com.dmonlab.channeler.ui.thread

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.archive.ArchivedThreadStatus
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.reading.ReadingHistoryRepository
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.repository.ArchiveRepository
import com.dmonlab.channeler.data.repository.ArchiveSyncResult
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import com.dmonlab.channeler.data.settings.ThreadPostSort
import com.dmonlab.channeler.ui.archives.ArchivesMessage
import com.dmonlab.channeler.ui.components.UiNotice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ThreadViewModel(
    private val threadRepository: ThreadRepository,
    private val filterRuleRepository: FilterRuleRepository,
    private val archiveRepository: ArchiveRepository,
    private val readingHistoryRepository: ReadingHistoryRepository,
    private val settingsRepository: AppSettingsRepository,
    private val postingCoordinator: PostingCoordinator,
    private val boardCode: String,
    private val threadId: Long,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ThreadUiState(
            boardCode = boardCode,
            threadId = threadId,
            initialReadIndex = readingHistoryRepository.readPosition(boardCode, threadId),
            postSort = settingsRepository.settings.value.threadPostSort,
            postSortDescending = settingsRepository.settings.value.threadPostSortDescending,
        ),
    )
    val uiState: StateFlow<ThreadUiState> = _uiState.asStateFlow()

    init {
        readingHistoryRepository.markThreadViewed(boardCode, threadId)
        observeReadingHistory()
        observeFilterRules()
        observeArchiveStatus()
        observePosting()
        loadThread(isRefresh = false)
    }

    /** Persists the current scroll position for reopening this thread later. */
    fun saveReadPosition(index: Int) {
        readingHistoryRepository.saveReadPosition(boardCode, threadId, index)
    }

    /** Records posts that have scrolled into view as read. */
    fun markPostsViewed(postIds: Collection<Long>) {
        if (postIds.isEmpty()) return
        readingHistoryRepository.markPostsViewed(boardCode, threadId, postIds)
    }

    fun onPostSortSelected(sort: ThreadPostSort) {
        val state = _uiState.value
        settingsRepository.setThreadPostSort(sort, state.postSortDescending)
        _uiState.update { it.copy(postSort = sort).derive() }
    }

    fun togglePostSortDirection() {
        val state = _uiState.value
        val descending = !state.postSortDescending
        settingsRepository.setThreadPostSort(state.postSort, descending)
        _uiState.update { it.copy(postSortDescending = descending).derive() }
    }

    fun refresh() {
        // Reveals are temporary: a refresh re-applies the active filters.
        _uiState.update { it.copy(revealedPostIds = emptySet()).derive() }
        loadThread(isRefresh = true)
    }

    fun retry() {
        loadThread(isRefresh = false)
    }

    fun onNoticeShown() {
        _uiState.update { it.copy(notice = null) }
    }

    fun onArchiveMessageShown() {
        _uiState.update { it.copy(archiveMessage = null) }
    }

    /** Watches/unwatches this thread in the Room archive from Thread Detail. */
    fun toggleWatch() {
        val current = _uiState.value
        if (current.isArchiveSyncing) return
        val wasWatched = current.isWatched
        _uiState.update { it.copy(isArchiveSyncing = true) }
        viewModelScope.launch {
            val message = try {
                if (wasWatched) {
                    archiveRepository.unwatchThread(boardCode, threadId)
                    ArchivesMessage(
                        R.string.thread_archive_removed,
                        listOf(boardCode, threadId),
                    )
                } else {
                    when (val result = archiveRepository.watchThread(
                        boardCode = boardCode,
                        threadId = threadId,
                        snapshot = _uiState.value.thread,
                    )) {
                        is ArchiveSyncResult.Success -> ArchivesMessage(
                            R.string.thread_archive_added,
                            listOf(boardCode, threadId, result.addedPosts),
                        )

                        is ArchiveSyncResult.NotFound -> ArchivesMessage(
                            R.string.thread_archive_not_found,
                            listOf(boardCode, threadId),
                        )

                        is ArchiveSyncResult.NotWatched -> ArchivesMessage(
                            R.string.thread_archive_not_watched_error,
                        )

                        is ArchiveSyncResult.Failure -> ArchivesMessage(
                            R.string.thread_archive_failed,
                            listOf(result.error.message),
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                ArchivesMessage(
                    R.string.thread_archive_failed,
                    listOf(error.message.orEmpty()),
                )
            }
            _uiState.update {
                it.copy(isArchiveSyncing = false, archiveMessage = message)
            }
        }
    }

    /** On-demand rate-limited sync of the watched thread from Thread Detail. */
    fun syncArchive() {
        if (_uiState.value.isArchiveSyncing) return
        _uiState.update { it.copy(isArchiveSyncing = true) }
        viewModelScope.launch {
            val message = try {
                when (val result = archiveRepository.syncThread(boardCode, threadId)) {
                    is ArchiveSyncResult.Success -> if (result.addedPosts > 0) {
                        ArchivesMessage(
                            R.string.thread_archive_sync_new,
                            listOf(result.addedPosts),
                        )
                    } else {
                        ArchivesMessage(R.string.thread_archive_sync_up_to_date)
                    }

                    is ArchiveSyncResult.NotFound -> ArchivesMessage(
                        R.string.thread_archive_marked_404,
                    )

                    is ArchiveSyncResult.NotWatched -> ArchivesMessage(
                        R.string.thread_archive_not_watched_error,
                    )

                    is ArchiveSyncResult.Failure -> ArchivesMessage(
                        R.string.thread_archive_sync_failed,
                        listOf(result.error.message),
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                ArchivesMessage(
                    R.string.thread_archive_sync_failed,
                    listOf(error.message.orEmpty()),
                )
            }
            _uiState.update {
                it.copy(isArchiveSyncing = false, archiveMessage = message)
            }
        }
    }

    private fun observePosting() {
        viewModelScope.launch {
            try {
                postingCoordinator.active.collect { active ->
                    val waitingHere = active.any {
                        it.boardCode.equals(boardCode, ignoreCase = true) &&
                            it.threadId == threadId &&
                            it.phase == PostingPhase.WAITING
                    }
                    if (waitingHere && !_uiState.value.isRefreshing && !_uiState.value.isLoading) {
                        loadThread(isRefresh = true, forceFresh = true, reportSuccess = false)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Posting observation is best-effort; manual refresh still confirms posts.
            }
        }
    }

    private fun observeArchiveStatus() {
        viewModelScope.launch {
            try {
                archiveRepository.observeThread(boardCode, threadId).collect { archived ->
                    _uiState.update {
                        it.copy(
                            isWatched = archived != null,
                            archiveStatus = archived?.status,
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Archive observation failures leave the watch bar in its unwatched state.
            }
        }
    }

    private fun observeReadingHistory() {
        viewModelScope.launch {
            try {
                readingHistoryRepository.viewedPosts.collect { viewedPosts ->
                    _uiState.update { state ->
                        state.copy(
                            viewedPostIds = ReadingHistoryRepository.postIdsForThread(
                                boardCode = boardCode,
                                threadId = threadId,
                                viewedPosts = viewedPosts,
                            ),
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Reading-history observation failures just leave read indicators unset.
            }
        }
        viewModelScope.launch {
            try {
                readingHistoryRepository.viewedMedia.collect { viewedMedia ->
                    _uiState.update { state ->
                        state.copy(
                            viewedMediaTims = ReadingHistoryRepository.mediaTimsForBoard(
                                boardCode = boardCode,
                                viewedMedia = viewedMedia,
                            ),
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Reading-history observation failures just leave viewed-media markers unset.
            }
        }
    }

    /** Temporarily reveals a filtered post (used by hidden-post quote jumping). */
    fun revealPost(postId: Long) {
        _uiState.update { state ->
            if (postId in state.revealedPostIds) {
                state
            } else {
                state.copy(revealedPostIds = state.revealedPostIds + postId).derive()
            }
        }
    }

    private fun observeFilterRules() {
        viewModelScope.launch {
            try {
                filterRuleRepository.rules.collect { rules ->
                    _uiState.update { it.copy(filterRules = rules).derive() }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Filter loading failures leave the thread unfiltered rather than broken.
            }
        }
    }

    private fun loadThread(
        isRefresh: Boolean,
        forceFresh: Boolean = false,
        reportSuccess: Boolean = true,
    ) {
        val current = _uiState.value
        if (current.isRefreshing) return
        if (isRefresh && current.isLoading) return

        if (isRefresh) {
            _uiState.update { it.copy(isRefreshing = true, notice = null) }
        } else {
            _uiState.update { it.copy(isLoading = true, error = null, notice = null) }
        }

        viewModelScope.launch {
            val result = if (forceFresh) {
                threadRepository.getThreadFresh(boardCode, threadId)
            } else {
                threadRepository.getThread(boardCode, threadId)
            }
            when (result) {
                is FetchResult.Success -> {
                    postingCoordinator.confirmFromThread(boardCode, result.data)
                    val refreshSucceeded = isRefresh && reportSuccess && (result.notModified || !result.servedFromCache)
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            thread = result.data,
                            error = null,
                            servedFromCache = result.servedFromCache,
                            notice = if (result.servedFromCache && !result.notModified) {
                                UiNotice.ShowingCached
                            } else {
                                null
                            },
                            loadCompletedVersion = state.loadCompletedVersion + 1,
                            refreshSuccessVersion = if (refreshSucceeded) {
                                state.refreshSuccessVersion + 1
                            } else {
                                state.refreshSuccessVersion
                            },
                        ).derive()
                    }
                }

                is FetchResult.Failure -> {
                    _uiState.update { state ->
                        val cached = result.cachedData
                        when {
                            result.error.kind == DataErrorKind.NOT_FOUND -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                thread = null,
                                error = result.error,
                                servedFromCache = false,
                                notice = null,
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()

                            cached != null -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                thread = cached,
                                error = null,
                                servedFromCache = true,
                                notice = UiNotice.RefreshFailed(result.error.message),
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()

                            state.thread != null -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = null,
                                servedFromCache = true,
                                notice = UiNotice.RefreshFailed(result.error.message),
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()

                            else -> state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                thread = null,
                                error = result.error,
                                notice = null,
                                loadCompletedVersion = state.loadCompletedVersion + 1,
                            ).derive()
                        }
                    }
                }
            }
        }
    }

    companion object {
        fun factory(boardCode: String, threadId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                ThreadViewModel(
                    threadRepository = application.container.threadRepository,
                    filterRuleRepository = application.container.filterRuleRepository,
                    archiveRepository = application.container.archiveRepository,
                    readingHistoryRepository = application.container.readingHistoryRepository,
                    settingsRepository = application.container.settingsRepository,
                    postingCoordinator = application.container.postingCoordinator,
                    boardCode = boardCode,
                    threadId = threadId,
                )
            }
        }
    }
}
