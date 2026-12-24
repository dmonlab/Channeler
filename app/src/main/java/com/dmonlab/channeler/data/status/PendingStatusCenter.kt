package com.dmonlab.channeler.data.status

import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaPhase
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.queue.PostQueueBatch
import com.dmonlab.channeler.data.queue.PostQueueBatchStatus
import com.dmonlab.channeler.data.queue.PostQueueCoordinator
import com.dmonlab.channeler.data.queue.PostQueueItemStatus
import com.dmonlab.channeler.data.queue.PostQueuePauseReason
import com.dmonlab.channeler.data.queue.currentItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PendingStatusType {
    POSTING,
    CAPTCHA,
    QUEUE,
}

data class PendingStatusItem(
    val key: String,
    val type: PendingStatusType,
    val priority: Int,
    val posting: ActivePosting? = null,
    val captcha: CaptchaSession? = null,
    val queueBatch: PostQueueBatch? = null,
    val queuePosting: ActivePosting? = null,
    val queueCaptcha: CaptchaSession? = null,
) {
    val boardCode: String
        get() = (
            queueBatch?.boardCode
                ?: posting?.boardCode
                ?: captcha?.request?.boardCode
                ?: queuePosting?.boardCode
                ?: queueCaptcha?.request?.boardCode
            ).orEmpty()
    val threadId: Long?
        get() = queueBatch?.threadId
            ?: posting?.threadId
            ?: captcha?.request?.threadId
            ?: queuePosting?.threadId
            ?: queueCaptcha?.request?.threadId
    val postId: Long? get() = posting?.postId
}

data class PendingStatusState(
    val items: List<PendingStatusItem> = emptyList(),
) {
    val primary: PendingStatusItem? get() = items.firstOrNull()
    val count: Int get() = items.size
}

/**
 * Single source of truth for every bottom status control. It merges posting and captcha
 * work, picks exactly one primary item to display, and owns the confirmed-post countdown
 * so it pauses when another item is primary or the app is backgrounded.
 */
class PendingStatusCenter(
    private val postingCoordinator: PostingCoordinator,
    private val captchaCoordinator: CaptchaCoordinator,
    private val scope: CoroutineScope,
    postQueueCoordinator: PostQueueCoordinator? = null,
) {
    private val _localSlotCount = MutableStateFlow(0)
    val localSlotCount: StateFlow<Int> = _localSlotCount

    private val countdownEnabled = MutableStateFlow(true)

    val state: StateFlow<PendingStatusState> = combine(
        postingCoordinator.active,
        captchaCoordinator.sessions,
        postQueueCoordinator?.batch ?: flowOf(null),
    ) { postings, captchaSessions, queueBatch ->
        val activeBatch = queueBatch?.takeIf {
            it.status == PostQueueBatchStatus.RUNNING ||
                it.status == PostQueueBatchStatus.PAUSED
        }
        val queuePrefix = activeBatch?.let { "queue:${it.id}:" }
        val consumedPostingKeys = postings
            .filter { queuePrefix != null && it.sourceKey?.startsWith(queuePrefix) == true }
            .mapNotNull { it.sourceKey }
            .toSet()
        val consumedCaptchaKeys = captchaSessions
            .filter { queuePrefix != null && it.request.sourceKey?.startsWith(queuePrefix) == true }
            .mapNotNull { it.request.sourceKey }
            .toSet()
        val activeCaptchaId = captchaSessions.firstOrNull { !it.isQueued }?.id
        val items = buildList {
            activeBatch?.let { batch ->
                val currentItem = batch.currentItem
                val currentKey = currentItem?.let {
                    PostQueueCoordinator.sourceKey(batch.id, it.id)
                }
                val queueCaptcha = captchaSessions.firstOrNull { session ->
                    currentKey != null && session.request.sourceKey == currentKey
                }
                val queuePosting = postings.firstOrNull { posting ->
                    currentKey != null && posting.sourceKey == currentKey
                }
                val queuePriority = when {
                    queueCaptcha != null && queueCaptcha.phase == CaptchaPhase.READY -> 100
                    batch.pauseReason == PostQueuePauseReason.FAILURE -> 90
                    currentItem?.status == PostQueueItemStatus.FAILED -> 90
                    queueCaptcha != null -> 80
                    else -> 75
                }
                add(
                    PendingStatusItem(
                        key = "queue:${batch.id}",
                        type = PendingStatusType.QUEUE,
                        priority = queuePriority,
                        queueBatch = batch,
                        queuePosting = queuePosting,
                        queueCaptcha = queueCaptcha,
                    ),
                )
            }
            postings.forEach { posting ->
                if (posting.sourceKey != null && posting.sourceKey in consumedPostingKeys) {
                    return@forEach
                }
                add(
                    PendingStatusItem(
                        key = "posting:${posting.id}",
                        type = PendingStatusType.POSTING,
                        priority = when (posting.phase) {
                            PostingPhase.CONFIRMED -> 90
                            PostingPhase.POSTING, PostingPhase.WAITING -> 70
                            PostingPhase.FAILED -> 40
                        },
                        posting = posting,
                    ),
                )
            }
            captchaSessions.forEach { session ->
                if (session.request.sourceKey != null &&
                    session.request.sourceKey in consumedCaptchaKeys
                ) {
                    return@forEach
                }
                add(
                    PendingStatusItem(
                        key = "captcha:${session.id}",
                        type = PendingStatusType.CAPTCHA,
                        priority = when {
                            session.isQueued -> 20
                            session.phase == CaptchaPhase.READY -> 100
                            else -> 60
                        },
                        captcha = session,
                    ),
                )
            }
        }.sortedWith(compareByDescending<PendingStatusItem> { it.priority }.thenBy { it.key })
        PendingStatusState(items = items)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = PendingStatusState(),
    )

    init {
        scope.launch {
            combine(state, countdownEnabled) { current, enabled ->
                val posting = current.primary?.posting
                Triple(posting?.id, posting?.phase, enabled)
            }
                .distinctUntilChanged()
                .collectLatest { (postingId, phase, enabled) ->
                    if (postingId == null || phase != PostingPhase.CONFIRMED || !enabled) {
                        return@collectLatest
                    }
                    while (true) {
                        delay(32L)
                        val current = postingCoordinator.active.value
                            .firstOrNull { it.id == postingId } ?: return@collectLatest
                        if (current.phase != PostingPhase.CONFIRMED) return@collectLatest
                        val remaining = current.countdownRemainingMillis - 32L
                        if (remaining <= 0L) {
                            postingCoordinator.dismiss(postingId)
                            return@collectLatest
                        }
                        postingCoordinator.updateCountdown(postingId, remaining)
                    }
                }
        }
    }

    /** Screens with an inline middle status slot claim it while composed. */
    fun acquireLocalSlot() {
        _localSlotCount.update { it + 1 }
    }

    fun releaseLocalSlot() {
        _localSlotCount.update { (it - 1).coerceAtLeast(0) }
    }

    fun setForeground(enabled: Boolean) {
        countdownEnabled.value = enabled
    }
}
