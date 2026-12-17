package com.dmonlab.channeler.data.auth

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class CaptchaPhase {
    /** Waiting for an earlier captcha challenge to finish before this one can load. */
    QUEUED,

    /** The widget page is loading for the first time. */
    LOADING,

    /** The widget reported a generation cooldown; it is counting down. */
    WAITING,

    /** The wait elapsed and the widget is being reloaded to generate a challenge. */
    PREPARING,

    /** A challenge is available (or will be as soon as the user opens it). */
    READY,
}

data class CaptchaSession(
    val id: Long,
    val request: CaptchaRequest,
    val phase: CaptchaPhase = CaptchaPhase.LOADING,
    val waitTotalSeconds: Int = 0,
    val waitRemainingSeconds: Int = 0,
    val minimized: Boolean = false,
    val reloadNonce: Int = 0,
) {
    val isWaiting: Boolean get() = phase == CaptchaPhase.WAITING
    val isReady: Boolean get() = phase == CaptchaPhase.READY
    val isQueued: Boolean get() = phase == CaptchaPhase.QUEUED
}

/**
 * App-scoped queue of captcha challenges. Only one challenge/WebView is active at a
 * time; additional captcha requests keep their own retry callbacks and wait in a queue
 * instead of overwriting the active session.
 */
class CaptchaCoordinator(
    private val scope: CoroutineScope,
) {
    private val nextId = AtomicLong(1L)
    private val _sessions = MutableStateFlow<List<CaptchaSession>>(emptyList())
    val sessions: StateFlow<List<CaptchaSession>> = _sessions.asStateFlow()

    private val _session = MutableStateFlow<CaptchaSession?>(null)

    /** The active (non-queued) session hosted by the WebView. */
    val session: StateFlow<CaptchaSession?> = _session.asStateFlow()

    private val onSolvedCallbacks = mutableMapOf<Long, (CaptchaToken) -> Unit>()
    private val onCancelCallbacks = mutableMapOf<Long, () -> Unit>()
    private var countdownJob: Job? = null

    fun start(
        request: CaptchaRequest,
        onSolved: (CaptchaToken) -> Unit,
        onCancel: () -> Unit = {},
    ): Long {
        val id = nextId.getAndIncrement()
        onSolvedCallbacks[id] = onSolved
        onCancelCallbacks[id] = onCancel
        val hasActive = _sessions.value.any { !it.isQueued }
        val newSession = CaptchaSession(
            id = id,
            request = request,
            phase = if (hasActive) CaptchaPhase.QUEUED else CaptchaPhase.LOADING,
        )
        _sessions.value = _sessions.value + newSession
        publishActive()
        return id
    }

    fun minimize(sessionId: Long? = null) {
        updateActive(sessionId) { it.copy(minimized = true) }
    }

    fun expand(sessionId: Long? = null) {
        updateActive(sessionId) { it.copy(minimized = false) }
    }

    fun cancel(sessionId: Long? = null) {
        val targetId = sessionId ?: _session.value?.id ?: return
        val callback = onCancelCallbacks[targetId]
        removeSession(targetId)
        callback?.invoke()
    }

    fun submitToken(token: CaptchaToken, sessionId: Long? = null) {
        if (!token.isValid()) return
        val targetId = sessionId ?: _session.value?.id ?: return
        val callback = onSolvedCallbacks[targetId]
        removeSession(targetId)
        callback?.invoke(token)
    }

    /** Called by the WebView host when the widget page reports a cooldown. */
    fun reportWait(seconds: Int) {
        if (seconds <= 0) return
        val current = _session.value ?: return
        if (current.phase == CaptchaPhase.WAITING) return
        val normalized = seconds.coerceIn(1, MAX_WAIT_SECONDS)
        updateActive(current.id) {
            it.copy(
                phase = CaptchaPhase.WAITING,
                waitTotalSeconds = normalized,
                waitRemainingSeconds = normalized,
            )
        }
        startCountdown(current.id)
    }

    /**
     * Called when the widget page has a challenge available and waiting to be solved.
     * Seeing an actual challenge cancels any cooldown: the widget timer is then only a
     * refresh cooldown, not a generation blocker.
     */
    fun reportPageReady() {
        val current = _session.value ?: return
        if (current.phase == CaptchaPhase.READY) return
        countdownJob?.cancel()
        countdownJob = null
        updateActive(current.id) {
            it.copy(
                phase = CaptchaPhase.READY,
                waitTotalSeconds = 0,
                waitRemainingSeconds = 0,
            )
        }
    }

    private fun updateActive(
        sessionId: Long?,
        transform: (CaptchaSession) -> CaptchaSession,
    ) {
        val activeId = sessionId ?: _session.value?.id ?: return
        _sessions.value = _sessions.value.map { session ->
            if (session.id == activeId && !session.isQueued) transform(session) else session
        }
        publishActive()
    }

    private fun startCountdown(sessionId: Long) {
        countdownJob?.cancel()
        countdownJob = scope.launch {
            while (true) {
                delay(1_000L)
                val current = _session.value ?: return@launch
                if (current.id != sessionId || current.phase != CaptchaPhase.WAITING) {
                    return@launch
                }
                val next = (current.waitRemainingSeconds - 1).coerceAtLeast(0)
                if (next > 0) {
                    updateActive(sessionId) { it.copy(waitRemainingSeconds = next) }
                } else {
                    updateActive(sessionId) {
                        it.copy(
                            phase = CaptchaPhase.PREPARING,
                            waitRemainingSeconds = 0,
                            reloadNonce = it.reloadNonce + 1,
                        )
                    }
                    return@launch
                }
            }
        }
    }

    private fun removeSession(sessionId: Long) {
        countdownJob?.cancel()
        countdownJob = null
        onSolvedCallbacks.remove(sessionId)
        onCancelCallbacks.remove(sessionId)
        var remaining = _sessions.value.filterNot { it.id == sessionId }
        if (remaining.none { !it.isQueued }) {
            val nextQueued = remaining.indexOfFirst { it.isQueued }
            if (nextQueued >= 0) {
                remaining = remaining.mapIndexed { index, session ->
                    if (index == nextQueued) {
                        session.copy(
                            phase = CaptchaPhase.LOADING,
                            minimized = true,
                            waitTotalSeconds = 0,
                            waitRemainingSeconds = 0,
                        )
                    } else {
                        session
                    }
                }
            }
        }
        _sessions.value = remaining
        publishActive()
    }

    private fun publishActive() {
        _session.value = _sessions.value.firstOrNull { !it.isQueued }
    }

    companion object {
        const val MAX_WAIT_SECONDS = 24 * 60 * 60
    }
}
