package com.dmonlab.channeler.ui.archives

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.archive.ArchivedMedia
import com.dmonlab.channeler.data.archive.ArchivedThread
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.data.reading.ReadingHistoryRepository
import com.dmonlab.channeler.data.repository.ArchiveRepository
import com.dmonlab.channeler.data.repository.BoardRepository
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import com.dmonlab.channeler.data.settings.BoardVisibility
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class ArchivedThreadData(
    val thread: ArchivedThread?,
    val posts: List<Post>,
    val media: List<ArchivedMedia>,
    val rules: List<FilterRule>,
)

/**
 * Observes saved Room snapshots plus live filter rules, applying filters only at
 * presentation time so rule edits never destroy archived posts.
 */
class ArchivedThreadViewModel(
    private val archiveRepository: ArchiveRepository,
    private val filterRuleRepository: FilterRuleRepository,
    private val readingHistoryRepository: ReadingHistoryRepository,
    private val boardCode: String,
    private val threadId: Long,
    private val boardRepository: BoardRepository? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ArchivedThreadUiState(
            boardCode = boardCode,
            threadId = threadId,
            initialReadIndex = readingHistoryRepository.readPosition(boardCode, threadId),
        ),
    )
    val uiState: StateFlow<ArchivedThreadUiState> = _uiState.asStateFlow()

    init {
        observeArchive()
        observeBoardNsfw()
    }

    private fun observeBoardNsfw() {
        val repository = boardRepository ?: return
        viewModelScope.launch {
            try {
                repository.boards.collect { boards ->
                    val isNsfw = BoardVisibility.isNsfwBoard(boards, boardCode)
                    _uiState.update { it.copy(isNsfwBoard = isNsfw) }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Unknown NSFW state leaves previews unblurred.
            }
        }
    }

    /** Persists the current scroll position for reopening this archived thread later. */
    fun saveReadPosition(index: Int) {
        readingHistoryRepository.saveReadPosition(boardCode, threadId, index)
    }

    fun revealPost(postId: Long) {
        _uiState.update { state ->
            if (postId in state.revealedPostIds) {
                state
            } else {
                state.copy(revealedPostIds = state.revealedPostIds + postId).derive()
            }
        }
    }

    private fun observeArchive() {
        viewModelScope.launch {
            try {
                combine(
                    archiveRepository.observeThread(boardCode, threadId),
                    archiveRepository.observePosts(boardCode, threadId),
                    archiveRepository.observeMedia(boardCode, threadId),
                    filterRuleRepository.rules,
                ) { thread, posts, media, rules ->
                    ArchivedThreadData(thread, posts, media, rules)
                }.collect { data ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            thread = data.thread,
                            posts = data.posts,
                            media = data.media,
                            filterRules = data.rules,
                        ).derive()
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, thread = null) }
            }
        }
    }

    companion object {
        fun factory(boardCode: String, threadId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                ArchivedThreadViewModel(
                    archiveRepository = application.container.archiveRepository,
                    filterRuleRepository = application.container.filterRuleRepository,
                    readingHistoryRepository = application.container.readingHistoryRepository,
                    boardCode = boardCode,
                    threadId = threadId,
                    boardRepository = application.container.boardRepository,
                )
            }
        }
    }
}
