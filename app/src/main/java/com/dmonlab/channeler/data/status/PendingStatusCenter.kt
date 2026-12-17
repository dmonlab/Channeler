package com.dmonlab.channeler.data.status

import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaPhase
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.post.PostingPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PendingStatusType {
    POSTING,
    CAPTCHA,
}

data class PendingStatusItem(
    val key: String,
    val type: PendingStatusType,
    val priority: Int,
    val posting: ActivePosting? = null,
    val captcha: CaptchaSession? = null,
) {
    val boardCode: String get() = posting?.boardCode ?: captcha?.request?.boardCode.orEmpty()
    val threadId: Long? get() = posting?.threadId ?: captcha?.request?.threadId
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
) {
    private val _localSlotCount = MutableStateFlow(0)
    val localSlotCount: StateFlow<Int> = _localSlotCount

    private val countdownEnabled = MutableStateFlow(true)

    val state: StateFlow<PendingStatusState> = combine(
        postingCoordinator.active,
        captchaCoordinator.sessions,
    ) { postings, captchaSessions ->
        val activeCaptchaId = captchaSessions.firstOrNull { !it.isQueued }?.id
        val items = buildList {
            postings.forEach { posting ->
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
