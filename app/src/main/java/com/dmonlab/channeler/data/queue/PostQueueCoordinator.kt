package com.dmonlab.channeler.data.queue

import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.auth.CaptchaToken
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.remote.PostResult
import com.dmonlab.channeler.data.repository.NewThreadRequest
import com.dmonlab.channeler.data.repository.PostAttachment
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.repository.ReplyRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * App-scoped owner of the single foreground image-post batch.
 *
 * It orders image submissions and starts only one at a time; posting lifecycle and
 * captcha FIFO ordering stay with [PostingCoordinator] and [CaptchaCoordinator].
 */
class PostQueueCoordinator(
    private val postRepository: PostRepository,
    private val postingCoordinator: PostingCoordinator,
    private val captchaCoordinator: CaptchaCoordinator,
    private val mediaStore: PostQueueMediaStore,
    private val store: PostQueueStore,
    private val scope: CoroutineScope,
    private val captchaUseDelayMillis: Long = DEFAULT_CAPTCHA_USE_DELAY_MILLIS,
) {
    private val lock = Any()
    private val workerRunning = AtomicBoolean(false)
    @Volatile
    private var foreground = true

    private val _batch = MutableStateFlow(restoreBatch())
    val batch: StateFlow<PostQueueBatch?> = _batch.asStateFlow()

    fun startBatch(
        boardCode: String,
        threadId: Long?,
        isNewThread: Boolean,
        items: List<PostQueueItem>,
        numberComments: Boolean,
    ): Long? {
        if (items.isEmpty()) return null
        val created = synchronized(lock) {
            if (_batch.value != null) return null
            val batch = PostQueueBatch(
                id = nextBatchId.getAndIncrement(),
                boardCode = boardCode.trim().trim('/').lowercase(),
                threadId = threadId,
                isNewThread = isNewThread,
                numberComments = numberComments,
                total = items.size,
                status = PostQueueBatchStatus.RUNNING,
                items = items.mapIndexed { index, item ->
                    item.copy(
                        position = index + 1,
                        status = PostQueueItemStatus.PENDING,
                        error = null,
                        captchaSessionId = null,
                        postingId = null,
                        cooldownSecondsRemaining = 0,
                    )
                },
            )
            _batch.value = batch
            store.save(batch)
            batch.id
        }
        launchWorker()
        return created
    }

    /** Public so composables can resolve the private image copy for a thumbnail. */
    fun fileFor(item: PostQueueItem): File? = mediaStore.fileFor(item.storedFileName)

    fun setForeground(enabled: Boolean) {
        val changed = synchronized(lock) {
            val previous = foreground
            foreground = enabled
            previous != enabled
        }
        if (!changed || !enabled) return
        val current = _batch.value ?: return
        if (current.status == PostQueueBatchStatus.PAUSED &&
            current.pauseReason == PostQueuePauseReason.BACKGROUND
        ) {
            mutate(current.id) {
                it.copy(status = PostQueueBatchStatus.RUNNING, pauseReason = null)
            }
            launchWorker()
        }
    }

    /** Resumes a batch paused by process death or the app leaving the foreground. */
    fun resume() {
        val current = _batch.value ?: return
        if (current.status != PostQueueBatchStatus.PAUSED) return
        if (current.currentItem?.status == PostQueueItemStatus.FAILED) return
        mutate(current.id) { it.copy(status = PostQueueBatchStatus.RUNNING, pauseReason = null) }
        launchWorker()
    }

    /** Retries the failed image using its existing private copy. */
    fun retryCurrent() {
        val current = _batch.value ?: return
        val item = current.currentItem ?: return
        if (current.status != PostQueueBatchStatus.PAUSED ||
            item.status != PostQueueItemStatus.FAILED
        ) {
            return
        }
        item.postingId?.let(postingCoordinator::dismiss)
        mutate(current.id) { batch ->
            batch.copy(
                status = PostQueueBatchStatus.RUNNING,
                pauseReason = null,
                items = batch.items.map {
                    if (it.id == item.id) {
                        it.copy(
                            status = PostQueueItemStatus.PENDING,
                            error = null,
                            postingId = null,
                            captchaSessionId = null,
                            cooldownSecondsRemaining = 0,
                        )
                    } else {
                        it
                    }
                },
            )
        }
        launchWorker()
    }

    /** Skips a failed image and continues with the next one in the batch. */
    fun skipCurrent() {
        val current = _batch.value ?: return
        val item = current.currentItem ?: return
        if (current.status != PostQueueBatchStatus.PAUSED ||
            item.status != PostQueueItemStatus.FAILED
        ) {
            return
        }
        item.postingId?.let(postingCoordinator::dismiss)
        mediaStore.delete(item.storedFileName)
        val updated = mutate(current.id) { batch ->
            val nextItems = batch.items.map {
                if (it.id == item.id) {
                    it.copy(
                        status = PostQueueItemStatus.SKIPPED,
                        error = null,
                        postingId = null,
                        captchaSessionId = null,
                    )
                } else {
                    it
                }
            }
            if (nextItems.none { it.status.isActive() }) {
                null
            } else {
                batch.copy(
                    status = PostQueueBatchStatus.RUNNING,
                    pauseReason = null,
                    items = nextItems,
                )
            }
        }
        if (updated == null) {
            clearBatch()
        } else {
            launchWorker()
        }
    }

    fun cancelCurrentCaptcha() {
        val current = _batch.value ?: return
        val sessionId = current.currentItem?.captchaSessionId ?: return
        captchaCoordinator.cancel(sessionId)
    }

    /** Cancels the remaining batch; refused while a request may already be in flight. */
    fun cancelBatch(): Boolean {
        val current = _batch.value ?: return true
        if (!current.canCancel) return false
        val sessionIds = current.items.mapNotNull { it.captchaSessionId }
        clearBatch()
        current.items.mapNotNull { it.postingId }.forEach(postingCoordinator::dismiss)
        sessionIds.forEach(captchaCoordinator::cancel)
        current.items.forEach { mediaStore.delete(it.storedFileName) }
        return true
    }

    private fun restoreBatch(): PostQueueBatch? {
        val loaded = runCatching { store.load() }.getOrNull() ?: return null
        val hadSubmitting = loaded.status == PostQueueBatchStatus.RUNNING &&
            loaded.items.any { it.status == PostQueueItemStatus.SUBMITTING }
        val hadTransientState = loaded.status == PostQueueBatchStatus.RUNNING ||
            loaded.items.any { it.status in setOf(
                PostQueueItemStatus.WAITING_CAPTCHA,
                PostQueueItemStatus.WAITING_COOLDOWN,
            ) }
        var missingFile = false
        val restoredItems = loaded.items.map { item ->
            if (item.status.isActive()) {
                val file = mediaStore.fileFor(item.storedFileName)
                if (file == null || !file.exists()) {
                    missingFile = true
                    return@map item.copy(
                        status = PostQueueItemStatus.FAILED,
                        error = "The queued image is no longer available.",
                        captchaSessionId = null,
                        postingId = null,
                    )
                }
            }
            when (item.status) {
                PostQueueItemStatus.SUBMITTING -> item.copy(
                    status = PostQueueItemStatus.FAILED,
                    error = "Posting was interrupted. Check the thread before retrying.",
                    captchaSessionId = null,
                    postingId = null,
                )

                PostQueueItemStatus.WAITING_CAPTCHA,
                PostQueueItemStatus.WAITING_COOLDOWN,
                -> item.copy(
                    status = PostQueueItemStatus.PENDING,
                    captchaSessionId = null,
                    postingId = null,
                    cooldownSecondsRemaining = 0,
                )

                else -> item.copy(captchaSessionId = null, postingId = null)
            }
        }
        val restored = when {
            missingFile -> loaded.copy(
                items = restoredItems,
                status = PostQueueBatchStatus.PAUSED,
                pauseReason = PostQueuePauseReason.FAILURE,
            )

            hadSubmitting -> loaded.copy(
                items = restoredItems,
                status = PostQueueBatchStatus.PAUSED,
                pauseReason = PostQueuePauseReason.FAILURE,
            )

            hadTransientState -> loaded.copy(
                items = restoredItems,
                status = PostQueueBatchStatus.PAUSED,
                pauseReason = PostQueuePauseReason.INTERRUPTED,
            )

            else -> loaded.copy(items = restoredItems)
        }
        runCatching { store.save(restored) }
        return restored
    }

    private fun launchWorker() {
        if (!workerRunning.compareAndSet(false, true)) return
        scope.launch {
            try {
                processBatch()
            } finally {
                workerRunning.set(false)
                if (_batch.value?.status == PostQueueBatchStatus.RUNNING) {
                    launchWorker()
                }
            }
        }
    }

    private suspend fun processBatch() {
        while (true) {
            val current = _batch.value ?: return
            if (current.status != PostQueueBatchStatus.RUNNING) return
            if (!foreground) {
                pauseForBackground(current.id)
                return
            }
            val item = current.currentItem
            if (item == null) {
                clearBatch()
                return
            }
            if (item.status == PostQueueItemStatus.FAILED) {
                pauseForFailure(current.id)
                return
            }
            val outcome = submitCurrent(current, item)
            if (outcome !is StepOutcome.Continue) return
        }
    }

    private suspend fun submitCurrent(
        batch: PostQueueBatch,
        initialItem: PostQueueItem,
    ): StepOutcome {
        var token: CaptchaToken? = null
        var captchaRounds = 0
        while (true) {
            val latest = _batch.value ?: return StepOutcome.Stop
            if (latest.id != batch.id || latest.status != PostQueueBatchStatus.RUNNING) {
                return StepOutcome.Stop
            }
            if (!foreground) {
                pauseForBackground(batch.id)
                return StepOutcome.Stop
            }
            val item = latest.items.firstOrNull { it.id == initialItem.id } ?: return StepOutcome.Stop
            if (item.status == PostQueueItemStatus.FAILED) {
                pauseForFailure(batch.id)
                return StepOutcome.Stop
            }
            if (item.status == PostQueueItemStatus.WAITING_COOLDOWN) {
                val completed = waitOutCooldown(batch.id, item.id, item.cooldownSecondsRemaining)
                if (!completed) return StepOutcome.Stop
                token = null
                continue
            }
            val file = mediaStore.fileFor(item.storedFileName)
            if (file == null || !file.exists()) {
                failItem(batch.id, item.id, null, "The queued image is no longer available.")
                return StepOutcome.Stop
            }
            if (!setItemSubmitting(batch.id, item.id)) return StepOutcome.Stop
            val effectiveComment = numberedComment(
                comment = item.comment,
                position = item.position,
                total = latest.total,
                enabled = latest.numberComments,
            )
            val excerpt = effectiveComment.ifBlank { item.subject }
            val sourceKey = sourceKey(batch.id, item.id)
            val postingId = postingCoordinator.beginPosting(
                boardCode = latest.boardCode,
                isNewThread = latest.isNewThread,
                excerpt = excerpt,
                threadId = latest.threadId,
                sourceKey = sourceKey,
            )
            setPostingId(batch.id, item.id, postingId)
            val attachment = PostAttachment(
                file = file,
                mimeType = item.mimeType ?: "application/octet-stream",
                fileName = item.uploadFileName,
            )
            val result = try {
                if (latest.isNewThread) {
                    postRepository.submitThread(
                        NewThreadRequest(
                            boardCode = latest.boardCode,
                            comment = effectiveComment,
                            subject = item.subject.trim().takeIf { it.isNotEmpty() },
                            name = item.name.trim().takeIf { it.isNotEmpty() },
                            attachment = attachment,
                            captchaToken = token,
                        ),
                    )
                } else {
                    postRepository.submitReply(
                        ReplyRequest(
                            boardCode = latest.boardCode,
                            threadId = latest.threadId ?: return StepOutcome.Stop,
                            comment = effectiveComment,
                            name = item.name.trim().takeIf { it.isNotEmpty() },
                            attachment = attachment,
                            captchaToken = token,
                        ),
                    )
                }
            } catch (cancellation: CancellationException) {
                postingCoordinator.dismiss(postingId)
                throw cancellation
            } catch (error: Exception) {
                PostResult.NetworkError(error.message ?: "Posting failed.")
            }

            when (result) {
                is PostResult.Success -> {
                    val boardCode = result.boardCode.ifBlank { latest.boardCode }
                    postingCoordinator.accepted(
                        id = postingId,
                        boardCode = boardCode,
                        threadId = result.threadId,
                        postId = result.postId,
                        excerpt = excerpt,
                    )
                    // Batch items are represented by the single grouped activity row;
                    // accepted() still records the own post through the watch repository.
                    postingCoordinator.dismiss(postingId)
                    mutate(batch.id) { current ->
                        current.copy(
                            items = current.items.map {
                                if (it.id == item.id) {
                                    it.copy(
                                        status = PostQueueItemStatus.POSTED,
                                        postingId = null,
                                        captchaSessionId = null,
                                        error = null,
                                        cooldownSecondsRemaining = 0,
                                    )
                                } else {
                                    it
                                }
                            },
                        )
                    }
                    mediaStore.delete(item.storedFileName)
                    return StepOutcome.Continue
                }

                PostResult.CaptchaRequired -> {
                    postingCoordinator.dismiss(postingId)
                    if (captchaRounds >= MAX_CAPTCHA_ROUNDS) {
                        failItem(batch.id, item.id, null, "Captcha was not accepted.")
                        return StepOutcome.Stop
                    }
                    captchaRounds++
                    val solved = awaitCaptcha(batch.id, item)
                    if (_batch.value?.id != batch.id) return StepOutcome.Stop
                    if (solved == null) {
                        failItem(
                            batchId = batch.id,
                            itemId = item.id,
                            postingId = null,
                            message = "Captcha cancelled.",
                            pauseReason = PostQueuePauseReason.CAPTCHA_CANCELLED,
                        )
                        return StepOutcome.Stop
                    }
                    token = solved
                    if (captchaUseDelayMillis > 0L) delay(captchaUseDelayMillis)
                }

                is PostResult.Cooldown -> {
                    postingCoordinator.failPosting(postingId, "Posting rate-limited.", null)
                    postingCoordinator.dismiss(postingId)
                    val seconds = result.secondsRemaining.coerceAtLeast(0L).toInt()
                    val stillActive = mutate(batch.id) { current ->
                        current.copy(
                            items = current.items.map {
                                if (it.id == item.id) {
                                    it.copy(
                                        status = PostQueueItemStatus.WAITING_COOLDOWN,
                                        postingId = null,
                                        captchaSessionId = null,
                                        cooldownSecondsRemaining = seconds,
                                    )
                                } else {
                                    it
                                }
                            },
                        )
                    } != null
                    if (!stillActive) return StepOutcome.Stop
                    if (!waitOutCooldown(batch.id, item.id, seconds)) return StepOutcome.Stop
                    token = null
                }

                PostResult.AuthExpired -> {
                    failItem(
                        batchId = batch.id,
                        itemId = item.id,
                        postingId = postingId,
                        message = "4chan Pass expired. Sign in again before retrying.",
                    )
                    return StepOutcome.Stop
                }

                PostResult.Banned -> {
                    failItem(
                        batchId = batch.id,
                        itemId = item.id,
                        postingId = postingId,
                        message = "You are banned from posting on this board.",
                    )
                    return StepOutcome.Stop
                }

                is PostResult.Rejected -> {
                    failItem(
                        batchId = batch.id,
                        itemId = item.id,
                        postingId = postingId,
                        message = result.reason.ifBlank { "Post was rejected." },
                    )
                    return StepOutcome.Stop
                }

                is PostResult.NetworkError -> {
                    failItem(
                        batchId = batch.id,
                        itemId = item.id,
                        postingId = postingId,
                        message = result.message.ifBlank { "Posting failed." },
                    )
                    return StepOutcome.Stop
                }
            }
        }
    }

    private suspend fun awaitCaptcha(batchId: Long, item: PostQueueItem): CaptchaToken? {
        val batch = _batch.value ?: return null
        if (batch.id != batchId) return null
        val deferred = CompletableDeferred<CaptchaToken?>()
        val request = CaptchaRequest(
            boardCode = batch.boardCode,
            threadId = if (batch.isNewThread) null else batch.threadId,
            sourceKey = sourceKey(batchId, item.id),
        )
        val sessionId = captchaCoordinator.start(
            request = request,
            onSolved = { token ->
                deferred.complete(token.takeIf { it.isValid() })
            },
            onCancel = { deferred.complete(null) },
        )
        mutate(batchId) { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == item.id) {
                        it.copy(
                            status = PostQueueItemStatus.WAITING_CAPTCHA,
                            captchaSessionId = sessionId,
                            postingId = null,
                        )
                    } else {
                        it
                    }
                },
            )
        }
        return try {
            deferred.await()
        } finally {
            mutate(batchId) { current ->
                current.copy(
                    items = current.items.map {
                        if (it.id == item.id && it.captchaSessionId == sessionId) {
                            it.copy(captchaSessionId = null)
                        } else {
                            it
                        }
                    },
                )
            }
        }
    }

    private suspend fun waitOutCooldown(batchId: Long, itemId: Long, seconds: Int): Boolean {
        var remaining = seconds.coerceAtLeast(0)
        while (remaining > 0) {
            val current = _batch.value ?: return false
            if (current.id != batchId) return false
            val item = current.items.firstOrNull { it.id == itemId } ?: return false
            if (item.status != PostQueueItemStatus.WAITING_COOLDOWN) return false
            delay(1_000L)
            remaining--
            val updated = mutate(batchId) { batch ->
                batch.copy(
                    items = batch.items.map {
                        if (it.id == itemId) {
                            it.copy(cooldownSecondsRemaining = remaining)
                        } else {
                            it
                        }
                    },
                )
            } ?: return false
            if (updated.id != batchId) return false
        }
        return true
    }

    private fun setItemSubmitting(batchId: Long, itemId: Long): Boolean {
        return mutate(batchId) { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == itemId) {
                        it.copy(
                            status = PostQueueItemStatus.SUBMITTING,
                            postingId = null,
                            captchaSessionId = null,
                            error = null,
                            cooldownSecondsRemaining = 0,
                        )
                    } else {
                        it
                    }
                },
            )
        } != null
    }

    private fun setPostingId(batchId: Long, itemId: Long, postingId: Long) {
        mutate(batchId) { current ->
            current.copy(
                items = current.items.map {
                    if (it.id == itemId && it.postingId == null) {
                        it.copy(postingId = postingId)
                    } else {
                        it
                    }
                },
            )
        }
    }

    private fun failItem(
        batchId: Long,
        itemId: Long,
        postingId: Long?,
        message: String,
        pauseReason: PostQueuePauseReason = PostQueuePauseReason.FAILURE,
    ) {
        if (postingId != null) {
            postingCoordinator.failPosting(postingId, message, onRetry = null)
        }
        mutate(batchId) { current ->
            current.copy(
                status = PostQueueBatchStatus.PAUSED,
                pauseReason = pauseReason,
                items = current.items.map {
                    if (it.id == itemId) {
                        it.copy(
                            status = PostQueueItemStatus.FAILED,
                            error = message,
                            captchaSessionId = null,
                            postingId = postingId,
                            cooldownSecondsRemaining = 0,
                        )
                    } else {
                        it
                    }
                },
            )
        }
    }

    private fun pauseForFailure(batchId: Long) {
        mutate(batchId) {
            if (it.status == PostQueueBatchStatus.RUNNING) {
                it.copy(status = PostQueueBatchStatus.PAUSED, pauseReason = PostQueuePauseReason.FAILURE)
            } else {
                it
            }
        }
    }

    private fun pauseForBackground(batchId: Long) {
        mutate(batchId) {
            if (it.status == PostQueueBatchStatus.RUNNING) {
                it.copy(status = PostQueueBatchStatus.PAUSED, pauseReason = PostQueuePauseReason.BACKGROUND)
            } else {
                it
            }
        }
    }

    private fun clearBatch() {
        synchronized(lock) {
            _batch.value = null
            store.save(null)
        }
    }

    private fun mutate(
        batchId: Long,
        transform: (PostQueueBatch) -> PostQueueBatch?,
    ): PostQueueBatch? {
        synchronized(lock) {
            val current = _batch.value
            if (current == null || current.id != batchId) return null
            val updated = transform(current) ?: return null
            if (updated == current) return current
            _batch.value = updated
            store.save(updated)
            return updated
        }
    }

    private sealed interface StepOutcome {
        data object Continue : StepOutcome
        data object Stop : StepOutcome
    }

    private fun PostQueueItemStatus.isActive(): Boolean =
        this != PostQueueItemStatus.POSTED && this != PostQueueItemStatus.SKIPPED

    companion object {
        const val MAX_CAPTCHA_ROUNDS = 3
        const val DEFAULT_CAPTCHA_USE_DELAY_MILLIS = 1_200L
        private val nextBatchId = AtomicLong(System.currentTimeMillis())
        private val nextItemId = AtomicLong(System.currentTimeMillis())

        fun newDraftItemId(): Long = nextItemId.getAndIncrement()

        fun sourceKey(batchId: Long, itemId: Long): String = "queue:$batchId:$itemId"
    }
}
