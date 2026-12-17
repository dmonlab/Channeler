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
    val ownPostRecorded: Boolean = false,
    val receiptWhenConfirmed: Boolean = false,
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
    private val confirmationDelaysMillis: List<Long> = DEFAULT_CONFIRMATION_DELAYS_MILLIS,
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
        if (threadId <= 0L) {
            failPosting(id, "Post was accepted but no thread ID was returned.")
            return
        }
        val isAwayAtCompletion = !current.isNewThread && visibleThread != (board to threadId)
        val resolvedPostId = when {
            postId > 0L -> postId
            current.isNewThread -> threadId
            else -> null
        }
        val receiptWhenConfirmed = isAwayAtCompletion && resolvedPostId == null
        _active.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        boardCode = board,
                        threadId = threadId,
                        postId = resolvedPostId,
                        phase = PostingPhase.WAITING,
                        error = null,
                        ownPostRecorded = resolvedPostId != null,
                        receiptWhenConfirmed = receiptWhenConfirmed,
                    )
                } else {
                    it
                }
            }
        }
        if (resolvedPostId != null) {
            scope.launch {
                watchRepository.recordOwnPost(
                    boardCode = board,
                    threadId = threadId,
                    postId = resolvedPostId,
                    isOp = current.isNewThread,
                    excerpt = excerpt,
                )
                if (isAwayAtCompletion) {
                    watchRepository.recordPostReceipt(board, threadId, resolvedPostId, excerpt)
                    dismiss(id)
                }
            }
            if (!isAwayAtCompletion) {
                startConfirmation(id, board, threadId, resolvedPostId)
            }
        } else {
            // Some delayed responses omit the reply number. Wait until the thread
            // exposes it, then record the own-post entry, receipt and confirmation.
            startConfirmation(id, board, threadId, postId = null)
        }
    }

    /** Called by Thread Detail after a refresh so confirmation happens on real thread data. */
    fun confirmFromThread(boardCode: String, thread: ChanThread) {
        val board = normalizeBoard(boardCode)
        val matched = _active.value.filter {
            it.phase == PostingPhase.WAITING &&
                it.boardCode == board &&
                it.threadId == thread.threadId
        }
        for (posting in matched) {
            val resolvedPostId = resolvePostId(thread, posting) ?: continue
            markConfirmed(posting.id, resolvedPostId)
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

    /** Manual refresh request from the waiting pill; also restarts background checks. */
    fun checkNow(id: Long) {
        val posting = _active.value.firstOrNull { it.id == id } ?: return
        val board = posting.boardCode
        val threadId = posting.threadId ?: return
        if (posting.phase != PostingPhase.WAITING) return
        startConfirmation(id, board, threadId, posting.postId)
    }

    private fun startConfirmation(
        id: Long,
        board: String,
        threadId: Long,
        postId: Long?,
    ) {
        confirmJobs.remove(id)?.cancel()
        confirmJobs[id] = scope.launch {
            var attempt = 0
            while (true) {
                val posting = _active.value.firstOrNull {
                    it.id == id && it.phase == PostingPhase.WAITING
                } ?: return@launch
                val fresh = threadRepository.getThreadFresh(board, threadId)
                if (fresh is FetchResult.Success) {
                    val resolvedPostId = resolvePostId(
                        thread = fresh.data,
                        posting = posting.copy(postId = postId ?: posting.postId),
                    )
                    if (resolvedPostId != null) {
                        markConfirmed(id, resolvedPostId)
                        return@launch
                    }
                }
                if (attempt >= confirmationDelaysMillis.size) return@launch
                delay(confirmationDelaysMillis[attempt])
                attempt++
            }
        }
    }

    private fun resolvePostId(thread: ChanThread, posting: ActivePosting): Long? {
        val expectedId = posting.postId?.takeIf { it > 0L }
        if (expectedId != null) {
            return expectedId.takeIf { id -> thread.posts.any { it.postId == id } }
        }
        if (posting.isNewThread) {
            val opId = thread.threadId.takeIf { it > 0L }
                ?: thread.op.postId.takeIf { it > 0L }
            return opId?.takeIf { id -> thread.posts.any { it.postId == id } }
        }
        val excerpt = posting.excerpt.trim()
        val candidates = thread.posts.filter { it.postId > 0L && !it.isOp }
        if (excerpt.isNotEmpty()) {
            return candidates.lastOrNull { post ->
                post.rawComment.contains(excerpt, ignoreCase = true) ||
                    post.parsedComment.plainText.contains(excerpt, ignoreCase = true)
            }?.postId
        }
        return candidates.maxOfOrNull { it.postId }
    }

    private fun markConfirmed(id: Long, resolvedPostId: Long? = null) {
        val posting = _active.value.firstOrNull { it.id == id } ?: return
        val finalPostId = resolvedPostId?.takeIf { it > 0L }
            ?: posting.postId?.takeIf { it > 0L }
            ?: return
        val board = posting.boardCode
        val threadId = posting.threadId ?: return
        val shouldRecordOwnPost = !posting.ownPostRecorded
        val needsReceipt = posting.receiptWhenConfirmed
        confirmJobs.remove(id)?.cancel()
        _active.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        postId = finalPostId,
                        phase = PostingPhase.CONFIRMED,
                        countdownRemainingMillis = CONFIRM_COUNTDOWN_MILLIS,
                        error = null,
                        ownPostRecorded = it.ownPostRecorded || shouldRecordOwnPost,
                    )
                } else {
                    it
                }
            }
        }
        if (shouldRecordOwnPost || needsReceipt) {
            scope.launch {
                if (shouldRecordOwnPost) {
                    watchRepository.recordOwnPost(
                        boardCode = board,
                        threadId = threadId,
                        postId = finalPostId,
                        isOp = posting.isNewThread,
                        excerpt = posting.excerpt,
                    )
                }
                if (needsReceipt) {
                    watchRepository.recordPostReceipt(
                        boardCode = board,
                        threadId = threadId,
                        postId = finalPostId,
                        excerpt = posting.excerpt,
                    )
                    dismiss(id)
                }
            }
        }
    }

    private fun normalizeBoard(raw: String): String = raw.trim().trim('/').lowercase()

    companion object {
        const val CONFIRM_COUNTDOWN_MILLIS = 5_000L

        /**
         * 4chan can take several seconds before a freshly accepted post/thread shows up
         * on the read endpoints. Poll quickly at first, then back off, covering roughly
         * a minute before resting until the user checks again or refreshes the thread.
         */
        val DEFAULT_CONFIRMATION_DELAYS_MILLIS: List<Long> = listOf(
            1_000L,
            1_500L,
            2_000L,
            3_000L,
            4_000L,
            5_000L,
            7_000L,
            10_000L,
            15_000L,
            20_000L,
        )
    }
}
