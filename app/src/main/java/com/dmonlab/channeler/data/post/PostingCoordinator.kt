package com.dmonlab.channeler.data.post

import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.repository.ThreadRepository
import com.dmonlab.channeler.data.watch.WatchRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class PostingPhase {
    POSTING,
    WAITING,
    CONFIRMED,
    FAILED,
}

data class ActivePosting(
    val id: Long,
    val boardCode: String,
    val threadId: Long? = null,
    val postId: Long? = null,
    val phase: PostingPhase = PostingPhase.POSTING,
    val excerpt: String = "",
    val isNewThread: Boolean = false,
    val error: String? = null,
    val canRetry: Boolean = false,
    val countdownRemainingMillis: Long = PostingCoordinator.CONFIRM_COUNTDOWN_MILLIS,
) {
    val targetKey: String? get() = if (threadId != null) "$boardCode:$threadId" else null
}

/**
 * App-scoped owner of in-flight posts. It outlives the composer screen, records accepted
 * posts for the watcher, creates inbox receipts when the user has navigated away, and
 * drives the global "posting / waiting / view your post" control.
 */
class PostingCoordinator(
    private val threadRepository: ThreadRepository,
    private val watchRepository: WatchRepository,
    private val scope: CoroutineScope,
) {
    private val nextId = AtomicLong(1L)
    private val _active = MutableStateFlow<List<ActivePosting>>(emptyList())
    val active: StateFlow<List<ActivePosting>> = _active.asStateFlow()

    @Volatile
    private var visibleThread: Pair<String, Long>? = null
    private val confirmJobs = mutableMapOf<Long, Job>()
    private val retryActions = mutableMapOf<Long, () -> Unit>()

    fun setVisibleThread(boardCode: String?, threadId: Long?) {
        visibleThread = if (!boardCode.isNullOrBlank() && threadId != null && threadId > 0L) {
            normalizeBoard(boardCode) to threadId
        } else {
            null
        }
    }

    /** Clears visibility only if this thread is still the one on screen. */
    fun clearVisibleThread(boardCode: String, threadId: Long) {
        if (visibleThread == normalizeBoard(boardCode) to threadId) {
            visibleThread = null
        }
    }

    fun beginPosting(
        boardCode: String,
        isNewThread: Boolean,
        excerpt: String,
        threadId: Long? = null,
    ): Long {
        val id = nextId.getAndIncrement()
        _active.update { current ->
            current + ActivePosting(
                id = id,
                boardCode = normalizeBoard(boardCode),
                threadId = threadId,
                phase = PostingPhase.POSTING,
                excerpt = excerpt,
                isNewThread = isNewThread,
            )
        }
        return id
    }

    fun failPosting(
        id: Long,
        message: String,
        onRetry: (() -> Unit)? = null,
    ) {
        if (onRetry != null) {
            retryActions[id] = onRetry
        } else {
            retryActions.remove(id)
        }
        _active.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        phase = PostingPhase.FAILED,
                        error = message,
                        canRetry = onRetry != null,
                    )
                } else {
                    it
                }
            }
        }
    }

    /** Re-queues a failed item and invokes the composer's app-scoped retry action. */
    fun retry(id: Long) {
        val current = _active.value.firstOrNull { it.id == id } ?: return
        if (current.phase != PostingPhase.FAILED) return
        val action = retryActions[id] ?: return
        _active.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        phase = PostingPhase.POSTING,
                        error = null,
                        canRetry = false,
                    )
                } else {
                    it
                }
            }
        }
        action()
    }

    fun dismiss(id: Long) {
        confirmJobs.remove(id)?.cancel()
        retryActions.remove(id)
        _active.update { list -> list.filterNot { it.id == id } }
    }

    fun accepted(
        id: Long,
        boardCode: String,
        threadId: Long,
        postId: Long,
        excerpt: String,
    ) {
        val board = normalizeBoard(boardCode)
        retryActions.remove(id)
        val current = _active.value.firstOrNull { it.id == id } ?: return
        val isAwayAtCompletion = !current.isNewThread && visibleThread != (board to threadId)
        _active.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        boardCode = board,
                        threadId = threadId,
                        postId = postId,
                        phase = PostingPhase.WAITING,
                        error = null,
                    )
                } else {
                    it
                }
            }
        }
        scope.launch {
            watchRepository.recordOwnPost(
                boardCode = board,
                threadId = threadId,
                postId = postId,
                isOp = current.isNewThread,
                excerpt = excerpt,
            )
            if (isAwayAtCompletion) {
                watchRepository.recordPostReceipt(board, threadId, postId, excerpt)
                dismiss(id)
            }
        }
        if (!isAwayAtCompletion) {
            startConfirmation(id, board, threadId, postId)
        }
    }

    /** Called by Thread Detail after a refresh so confirmation happens on real thread data. */
    fun confirmFromThread(boardCode: String, thread: ChanThread) {
        val board = normalizeBoard(boardCode)
        val ids = thread.posts.mapTo(HashSet()) { it.postId }
        val matched = _active.value.filter {
            it.phase == PostingPhase.WAITING &&
                it.boardCode == board &&
                it.threadId == thread.threadId &&
                it.postId in ids
        }
        for (posting in matched) {
            markConfirmed(posting.id)
        }
    }

    /** Persists the coordinator-owned View-your-post countdown progress. */
    fun updateCountdown(id: Long, remainingMillis: Long) {
        _active.update { list ->
            list.map {
                if (it.id == id && it.phase == PostingPhase.CONFIRMED) {
                    it.copy(countdownRemainingMillis = remainingMillis.coerceAtLeast(0L))
                } else {
                    it
                }
            }
        }
    }

    /** Manual refresh request from the waiting pill. */
    fun checkNow(id: Long) {
        val posting = _active.value.firstOrNull { it.id == id } ?: return
        val board = posting.boardCode
        val threadId = posting.threadId ?: return
        val postId = posting.postId ?: return
        if (posting.phase != PostingPhase.WAITING) return
        confirmJobs.remove(id)?.cancel()
        scope.launch {
            val fresh = threadRepository.getThreadFresh(board, threadId)
            if (fresh is FetchResult.Success && fresh.data.posts.any { it.postId == postId }) {
                markConfirmed(id)
            }
        }
    }

    private fun startConfirmation(id: Long, board: String, threadId: Long, postId: Long) {
        confirmJobs.remove(id)?.cancel()
        confirmJobs[id] = scope.launch {
            repeat(3) { attempt ->
                val stillWaiting = _active.value.any { it.id == id && it.phase == PostingPhase.WAITING }
                if (!stillWaiting) return@launch
                val fresh = threadRepository.getThreadFresh(board, threadId)
                if (fresh is FetchResult.Success && fresh.data.posts.any { it.postId == postId }) {
                    markConfirmed(id)
                    return@launch
                }
                if (attempt < 2) delay(1_500L)
            }
        }
    }

    private fun markConfirmed(id: Long) {
        confirmJobs.remove(id)?.cancel()
        _active.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        phase = PostingPhase.CONFIRMED,
                        countdownRemainingMillis = CONFIRM_COUNTDOWN_MILLIS,
                    )
                } else {
                    it
                }
            }
        }
    }

    private fun normalizeBoard(raw: String): String = raw.trim().trim('/').lowercase()

    companion object {
        const val CONFIRM_COUNTDOWN_MILLIS = 5_000L
    }
}
