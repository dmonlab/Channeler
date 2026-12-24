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
    /** Non-null for posts owned by the image queue so the activity sheet can group them. */
    val sourceKey: String? = null,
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
    private val stateLock = Any()
    private val nextId = AtomicLong(1L)
    private val _active = MutableStateFlow<List<ActivePosting>>(emptyList())
    val active: StateFlow<List<ActivePosting>> = _active.asStateFlow()

    private var visibleThread: Pair<String, Long>? = null
    private val confirmJobs = mutableMapOf<Long, Job>()
    private val retryActions = mutableMapOf<Long, () -> Unit>()

    fun setVisibleThread(boardCode: String?, threadId: Long?) {
        synchronized(stateLock) {
            visibleThread = if (!boardCode.isNullOrBlank() && threadId != null && threadId > 0L) {
                normalizeBoard(boardCode) to threadId
            } else {
                null
            }
        }
    }

    /** Clears visibility only if this thread is still the one on screen. */
    fun clearVisibleThread(boardCode: String, threadId: Long) {
        synchronized(stateLock) {
            if (visibleThread == normalizeBoard(boardCode) to threadId) {
                visibleThread = null
            }
        }
    }

    fun beginPosting(
        boardCode: String,
        isNewThread: Boolean,
        excerpt: String,
        threadId: Long? = null,
        sourceKey: String? = null,
    ): Long = synchronized(stateLock) {
        val id = nextId.getAndIncrement()
        _active.update { current ->
            current + ActivePosting(
                id = id,
                boardCode = normalizeBoard(boardCode),
                threadId = threadId,
                phase = PostingPhase.POSTING,
                excerpt = excerpt,
                isNewThread = isNewThread,
                sourceKey = sourceKey,
            )
        }
        id
    }

    fun failPosting(
        id: Long,
        message: String,
        onRetry: (() -> Unit)? = null,
    ) {
        val jobToCancel = synchronized(stateLock) {
            if (_active.value.none { it.id == id }) {
                retryActions.remove(id)
                return
            }
            if (onRetry != null) {
                retryActions[id] = onRetry
            } else {
                retryActions.remove(id)
            }
            val job = confirmJobs.remove(id)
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
            job
        }
        jobToCancel?.cancel()
    }

    /** Re-queues a failed item and invokes the composer's app-scoped retry action. */
    fun retry(id: Long) {
        val action = synchronized(stateLock) {
            val current = _active.value.firstOrNull { it.id == id } ?: return
            if (current.phase != PostingPhase.FAILED) return
            val retryAction = retryActions.remove(id) ?: return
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
            retryAction
        }
        action()
    }

    fun dismiss(id: Long) {
        val jobToCancel = synchronized(stateLock) {
            retryActions.remove(id)
            _active.update { list -> list.filterNot { it.id == id } }
            confirmJobs.remove(id)
        }
        jobToCancel?.cancel()
    }

    private data class AcceptedPlan(
        val board: String,
        val threadId: Long,
        val resolvedPostId: Long?,
        val isNewThread: Boolean,
        val isAwayAtCompletion: Boolean,
        val excerpt: String,
    )

    fun accepted(
        id: Long,
        boardCode: String,
        threadId: Long,
        postId: Long,
        excerpt: String,
    ) {
        val board = normalizeBoard(boardCode)
        val plan: AcceptedPlan = synchronized(stateLock) {
            retryActions.remove(id)
            val current = _active.value.firstOrNull { it.id == id } ?: return
            if (threadId <= 0L) {
                _active.update { list ->
                    list.map {
                        if (it.id == id) {
                            it.copy(
                                phase = PostingPhase.FAILED,
                                error = "Post was accepted but no thread ID was returned.",
                                canRetry = false,
                            )
                        } else {
                            it
                        }
                    }
                }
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
            AcceptedPlan(
                board = board,
                threadId = threadId,
                resolvedPostId = resolvedPostId,
                isNewThread = current.isNewThread,
                isAwayAtCompletion = isAwayAtCompletion,
                excerpt = excerpt,
            )
        }
        if (plan.resolvedPostId != null) {
            scope.launch {
                watchRepository.recordOwnPost(
                    boardCode = plan.board,
                    threadId = plan.threadId,
                    postId = plan.resolvedPostId,
                    isOp = plan.isNewThread,
                    excerpt = plan.excerpt,
                )
                if (plan.isAwayAtCompletion) {
                    watchRepository.recordPostReceipt(
                        plan.board,
                        plan.threadId,
                        plan.resolvedPostId,
                        plan.excerpt,
                    )
                    dismiss(id)
                }
            }
            if (!plan.isAwayAtCompletion) {
                startConfirmation(id, plan.board, plan.threadId, plan.resolvedPostId)
            }
        } else {
            // Some delayed responses omit the reply number. Wait until the thread
            // exposes it, then record the own-post entry, receipt and confirmation.
            startConfirmation(id, plan.board, plan.threadId, postId = null)
        }
    }

    /** Called by Thread Detail after a refresh so confirmation happens on real thread data. */
    fun confirmFromThread(boardCode: String, thread: ChanThread) {
        val board = normalizeBoard(boardCode)
        val matched = synchronized(stateLock) {
            _active.value.filter {
                it.phase == PostingPhase.WAITING &&
                    it.boardCode == board &&
                    it.threadId == thread.threadId
            }
        }
        for (posting in matched) {
            val resolvedPostId = resolvePostId(thread, posting) ?: continue
            markConfirmed(posting.id, resolvedPostId)
        }
    }

    /** Persists the coordinator-owned View-your-post countdown progress. */
    fun updateCountdown(id: Long, remainingMillis: Long) {
        synchronized(stateLock) {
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
    }

    /** Manual refresh request from the waiting pill; also restarts background checks. */
    fun checkNow(id: Long) {
        val target = synchronized(stateLock) {
            val posting = _active.value.firstOrNull { it.id == id } ?: return
            val threadId = posting.threadId ?: return
            if (posting.phase != PostingPhase.WAITING) return
            Triple(posting.boardCode, threadId, posting.postId)
        }
        startConfirmation(id, target.first, target.second, target.third)
    }

    private fun startConfirmation(
        id: Long,
        board: String,
        threadId: Long,
        postId: Long?,
    ) {
        val previousJob = synchronized(stateLock) {
            val isStillWaiting = _active.value.any {
                it.id == id && it.phase == PostingPhase.WAITING
            }
            if (!isStillWaiting) return
            val existing = confirmJobs.remove(id)
            var launched: Job? = null
            launched = scope.launch {
                try {
                    var attempt = 0
                    while (true) {
                        val posting = synchronized(stateLock) {
                            _active.value.firstOrNull {
                                it.id == id && it.phase == PostingPhase.WAITING
                            }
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
                } finally {
                    synchronized(stateLock) {
                        if (confirmJobs[id] === launched) {
                            confirmJobs.remove(id)
                        }
                    }
                }
            }
            confirmJobs[id] = launched
            existing
        }
        previousJob?.cancel()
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

    private data class ConfirmedPlan(
        val board: String,
        val threadId: Long,
        val finalPostId: Long,
        val isNewThread: Boolean,
        val excerpt: String,
        val shouldRecordOwnPost: Boolean,
        val needsReceipt: Boolean,
        val jobToCancel: Job?,
    )

    private fun markConfirmed(id: Long, resolvedPostId: Long? = null) {
        val plan = synchronized(stateLock) {
            val posting = _active.value.firstOrNull { it.id == id } ?: return
            if (posting.phase != PostingPhase.WAITING) return
            val finalPostId = resolvedPostId?.takeIf { it > 0L }
                ?: posting.postId?.takeIf { it > 0L }
                ?: return
            val threadId = posting.threadId ?: return
            val shouldRecordOwnPost = !posting.ownPostRecorded
            val needsReceipt = posting.receiptWhenConfirmed
            val job = confirmJobs.remove(id)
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
            ConfirmedPlan(
                board = posting.boardCode,
                threadId = threadId,
                finalPostId = finalPostId,
                isNewThread = posting.isNewThread,
                excerpt = posting.excerpt,
                shouldRecordOwnPost = shouldRecordOwnPost,
                needsReceipt = needsReceipt,
                jobToCancel = job,
            )
        }
        plan.jobToCancel?.cancel()
        if (plan.shouldRecordOwnPost || plan.needsReceipt) {
            scope.launch {
                if (plan.shouldRecordOwnPost) {
                    watchRepository.recordOwnPost(
                        boardCode = plan.board,
                        threadId = plan.threadId,
                        postId = plan.finalPostId,
                        isOp = plan.isNewThread,
                        excerpt = plan.excerpt,
                    )
                }
                if (plan.needsReceipt) {
                    watchRepository.recordPostReceipt(
                        boardCode = plan.board,
                        threadId = plan.threadId,
                        postId = plan.finalPostId,
                        excerpt = plan.excerpt,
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
