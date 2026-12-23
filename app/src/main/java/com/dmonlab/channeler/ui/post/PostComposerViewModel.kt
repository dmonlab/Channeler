package com.dmonlab.channeler.ui.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.auth.CaptchaToken
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.media.UploadMediaPreparer
import com.dmonlab.channeler.data.media.UploadPreparationResult
import com.dmonlab.channeler.data.remote.PostResult
import com.dmonlab.channeler.data.repository.NewThreadRequest
import com.dmonlab.channeler.data.repository.PostAttachment
import com.dmonlab.channeler.data.repository.PostRepository
import com.dmonlab.channeler.data.post.PostingCoordinator
import com.dmonlab.channeler.data.repository.ReplyRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.random.Random

/**
 * State holder for the reply / new-thread composer.
 *
 * Draft fields survive captcha dismissal, cooldowns and posting errors; they are cleared
 * only after [PostResult.Success]. Credentials and captcha tokens are never logged or
 * retained in state beyond the in-flight request.
 */
class PostComposerViewModel(
    postRepository: PostRepository,
    private val uploadMediaPreparer: UploadMediaPreparer,
    mode: ComposerMode,
    private val passAuthState: StateFlow<PassAuthState> = MutableStateFlow(PassAuthState.SignedOut),
    initialComment: String = "",
    clock: () -> Long = System::currentTimeMillis,
    captchaUseDelayMillis: () -> Long = {
        1_000L + Random.nextLong(0L, 1_000L)
    },
    submissionScope: CoroutineScope? = null,
    postingCoordinator: PostingCoordinator? = null,
    captchaCoordinator: CaptchaCoordinator? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PostComposerState(
            mode = mode,
            comment = initialComment,
            authState = passAuthState.value,
        ),
    )
    val uiState: StateFlow<PostComposerState> = _uiState.asStateFlow()

    private val _events = Channel<PostSubmitted>(Channel.BUFFERED)
    val events: Flow<PostSubmitted> = _events.receiveAsFlow()

    private val submissionController = ComposerSubmissionController(
        postRepository = postRepository,
        uploadMediaPreparer = uploadMediaPreparer,
        clock = clock,
        captchaUseDelayMillis = captchaUseDelayMillis,
        submissionScope = submissionScope ?: viewModelScope,
        postingCoordinator = postingCoordinator,
        captchaCoordinator = captchaCoordinator,
        callbacks = object : ComposerUiCallbacks {
            override fun currentDraft(): DraftSnapshot? =
                _uiState.value.toDraftSnapshot().takeIf { it.hasContent }

            override fun updateUiState(transform: (PostComposerState) -> PostComposerState) {
                _uiState.update(transform)
            }

            override suspend fun emitSubmitted(event: PostSubmitted) {
                _events.send(event)
            }
        },
    )

    init {
        viewModelScope.launch {
            passAuthState.collect { auth ->
                _uiState.update { it.copy(authState = auth) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        submissionController.detachViewModel()
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value) }
    }

    fun onSubjectChange(value: String) {
        _uiState.update { it.copy(subject = value) }
    }

    fun onCommentChange(value: String) {
        _uiState.update { it.copy(comment = value) }
    }

    /** Appends a `>>postId` quote line to the current draft comment. */
    fun addQuote(postId: Long) {
        val quote = ">>$postId\n"
        _uiState.update { state ->
            val existing = state.comment
            val updated = when {
                existing.isEmpty() -> quote
                existing.endsWith("\n") -> existing + quote
                else -> existing + "\n" + quote
            }
            state.copy(comment = updated)
        }
    }

    fun onAttachmentSelected(attachment: ComposerAttachment) {
        if (!uploadMediaPreparer.isAllowed(attachment.displayName, attachment.mimeType)) {
            _uiState.update {
                it.copy(
                    error = ComposerError.Attachment(
                        "Unsupported file type. Allowed: jpg, jpeg, png, gif, webm, mp4.",
                    ),
                )
            }
            return
        }
        _uiState.update { it.copy(attachment = attachment, error = null) }
    }

    fun removeAttachment() {
        _uiState.update { it.copy(attachment = null) }
    }

    fun onCaptchaDismissed() {
        // Keep every draft field intact; the user can tap Post again to retry later.
        _uiState.update { it.copy(pendingCaptcha = null) }
    }

    fun onCaptchaSolved(token: CaptchaToken) {
        if (!token.isValid()) return
        // The challenge is single-use; drop the request before retrying with the token.
        val draft = _uiState.value.toDraftSnapshot()
        _uiState.update { it.copy(pendingCaptcha = null) }
        submissionController.submitWithCaptcha(draft = draft, token = token)
    }

    fun submit() {
        submissionController.submitFresh(_uiState.value.toDraftSnapshot())
    }

    internal fun isDetachedForTest(): Boolean = submissionController.isDetached()

    companion object {
        fun factory(
            mode: ComposerMode,
            initialComment: String = "",
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                PostComposerViewModel(
                    postRepository = application.container.postRepository,
                    uploadMediaPreparer = application.container.uploadMediaPreparer,
                    mode = mode,
                    passAuthState = application.container.passAuthRepository.authState,
                    initialComment = initialComment,
                    submissionScope = application.container.applicationScope,
                    postingCoordinator = application.container.postingCoordinator,
                    captchaCoordinator = application.container.captchaCoordinator,
                )
            }
        }
    }
}

private data class DraftSnapshot(
    val mode: ComposerMode,
    val name: String,
    val subject: String,
    val comment: String,
    val attachment: ComposerAttachment?,
) {
    val isNewThread: Boolean get() = mode.isNewThread
    val hasContent: Boolean get() = comment.isNotBlank() || attachment != null
    val excerpt: String get() = comment.ifBlank { subject }
}

private fun PostComposerState.toDraftSnapshot(): DraftSnapshot = DraftSnapshot(
    mode = mode,
    name = name,
    subject = subject,
    comment = comment,
    attachment = attachment,
)

private interface ComposerUiCallbacks {
    fun currentDraft(): DraftSnapshot?
    fun updateUiState(transform: (PostComposerState) -> PostComposerState)
    suspend fun emitSubmitted(event: PostSubmitted)
}

/**
 * Owns app-scoped submission, retry, captcha follow-up and cooldown state independently of
 * [PostComposerViewModel] so callbacks registered with app-scoped coordinators never retain a
 * cleared ViewModel, and cooldown/retry flows remain functional after leaving the composer.
 */
private class ComposerSubmissionController(
    private val postRepository: PostRepository,
    private val uploadMediaPreparer: UploadMediaPreparer,
    private val clock: () -> Long,
    private val captchaUseDelayMillis: () -> Long,
    private val submissionScope: CoroutineScope,
    private val postingCoordinator: PostingCoordinator?,
    private val captchaCoordinator: CaptchaCoordinator?,
    callbacks: ComposerUiCallbacks,
) {
    private val uiCallbacks = AtomicReference<ComposerUiCallbacks?>(callbacks)
    private val submitting = AtomicBoolean(false)
    private val cooldownRemainingSeconds = AtomicLong(0L)
    private val captchaRequestedAtMillis = AtomicReference<Long?>(null)
    private val cooldownLock = Any()
    private var cooldownJob: Job? = null

    fun detachViewModel() {
        uiCallbacks.set(null)
    }

    fun isDetached(): Boolean = uiCallbacks.get() == null

    fun submitFresh(draft: DraftSnapshot) {
        submissionScope.launch {
            submitInternal(draft = draft, captchaToken = null, existingPostingId = null)
        }
    }

    fun submitWithCaptcha(draft: DraftSnapshot, token: CaptchaToken) {
        submissionScope.launch {
            submitInternal(draft = draft, captchaToken = token, existingPostingId = null)
        }
    }

    private fun launchRetry(postingId: Long, draft: DraftSnapshot) {
        val remaining = cooldownRemainingSeconds.get()
        if (remaining > 0L) {
            markFailed(
                postingId = postingId,
                message = "Wait ${remaining}s before retrying.",
                draft = draft,
                retryable = true,
            )
            return
        }
        submissionScope.launch {
            submitInternal(draft = draft, captchaToken = null, existingPostingId = postingId)
        }
    }

    private fun markFailed(
        postingId: Long?,
        message: String,
        draft: DraftSnapshot,
        retryable: Boolean = true,
    ) {
        val id = postingId ?: return
        postingCoordinator?.failPosting(
            id = id,
            message = message,
            onRetry = if (retryable) ({ launchRetry(id, draft) }) else null,
        )
    }

    private suspend fun submitInternal(
        draft: DraftSnapshot,
        captchaToken: CaptchaToken?,
        existingPostingId: Long?,
    ) {
        val remainingCooldown = cooldownRemainingSeconds.get()
        if (remainingCooldown > 0L) {
            if (existingPostingId != null) {
                markFailed(
                    postingId = existingPostingId,
                    message = "Wait ${remainingCooldown}s before retrying.",
                    draft = draft,
                    retryable = true,
                )
            }
            return
        }
        if (!submitting.compareAndSet(false, true)) {
            if (existingPostingId != null) {
                markFailed(
                    postingId = existingPostingId,
                    message = "Another post is currently submitting.",
                    draft = draft,
                    retryable = true,
                )
            }
            return
        }

        val effectiveDraft = if (existingPostingId != null || captchaToken != null) {
            uiCallbacks.get()?.currentDraft() ?: draft
        } else {
            draft
        }
        if (!effectiveDraft.hasContent) {
            submitting.set(false)
            if (existingPostingId != null) {
                postingCoordinator?.dismiss(existingPostingId)
            }
            uiCallbacks.get()?.updateUiState {
                it.copy(error = ComposerError.Validation("Add a comment or attachment before posting."))
            }
            return
        }

        val postingId = existingPostingId ?: postingCoordinator?.beginPosting(
            boardCode = effectiveDraft.mode.boardCode,
            isNewThread = effectiveDraft.isNewThread,
            excerpt = effectiveDraft.excerpt,
            threadId = (effectiveDraft.mode as? ComposerMode.Reply)?.threadId,
        )

        uiCallbacks.get()?.updateUiState {
            it.copy(isSubmitting = true, error = null, pendingCaptcha = null)
        }

        var preparedAttachment: PostAttachment? = null
        var result: PostResult? = null
        try {
            if (captchaToken != null) {
                awaitCaptchaUseDelay()
            }
            val attachment = if (effectiveDraft.attachment != null) {
                when (
                    val prepared = uploadMediaPreparer.prepareFromUri(
                        uri = effectiveDraft.attachment.uri,
                        displayName = effectiveDraft.attachment.displayName,
                        mimeType = effectiveDraft.attachment.mimeType,
                    )
                ) {
                    is UploadPreparationResult.Invalid -> {
                        submitting.set(false)
                        markFailed(postingId, prepared.reason, effectiveDraft, retryable = false)
                        uiCallbacks.get()?.updateUiState {
                            it.copy(
                                isSubmitting = false,
                                error = ComposerError.Attachment(prepared.reason),
                            )
                        }
                        return
                    }

                    is UploadPreparationResult.Ready -> prepared.attachment.also {
                        preparedAttachment = it
                    }
                }
            } else {
                null
            }

            result = when (val mode = effectiveDraft.mode) {
                is ComposerMode.Reply -> postRepository.submitReply(
                    ReplyRequest(
                        boardCode = mode.boardCode,
                        threadId = mode.threadId,
                        comment = effectiveDraft.comment,
                        name = effectiveDraft.name.trim().takeIf { it.isNotEmpty() },
                        attachment = attachment,
                        captchaToken = captchaToken,
                    ),
                )

                is ComposerMode.NewThread -> postRepository.submitThread(
                    NewThreadRequest(
                        boardCode = mode.boardCode,
                        comment = effectiveDraft.comment,
                        subject = effectiveDraft.subject.trim().takeIf { it.isNotEmpty() },
                        name = effectiveDraft.name.trim().takeIf { it.isNotEmpty() },
                        attachment = attachment,
                        captchaToken = captchaToken,
                    ),
                )
            }
        } catch (cancellation: CancellationException) {
            submitting.set(false)
            postingId?.let { postingCoordinator?.dismiss(it) }
            uiCallbacks.get()?.updateUiState { it.copy(isSubmitting = false) }
            throw cancellation
        } catch (error: Exception) {
            submitting.set(false)
            val message = error.message ?: "Posting failed."
            markFailed(postingId, message, effectiveDraft)
            uiCallbacks.get()?.updateUiState {
                it.copy(
                    isSubmitting = false,
                    error = ComposerError.NetworkError(message),
                )
            }
            return
        } finally {
            preparedAttachment?.let { attachment ->
                try {
                    uploadMediaPreparer.cleanup(attachment)
                } catch (_: Exception) {
                    // Best-effort staging cleanup; never hide the posting result.
                }
            }
        }

        submitting.set(false)
        result?.let { handleResult(effectiveDraft, it, postingId) }
    }

    private suspend fun handleResult(
        draft: DraftSnapshot,
        result: PostResult,
        postingId: Long?,
    ) {
        val mode = draft.mode
        when (result) {
            is PostResult.Success -> {
                cancelCooldown()
                uiCallbacks.get()?.updateUiState { state ->
                    state.copy(
                        isSubmitting = false,
                        name = "",
                        subject = "",
                        comment = "",
                        attachment = null,
                        error = null,
                        pendingCaptcha = null,
                        cooldownSeconds = 0L,
                    )
                }
                // The board code comes from the server response/request echo; fall back to
                // the composer mode when the response omitted it.
                val boardCode = result.boardCode.ifBlank { mode.boardCode }
                postingId?.let {
                    postingCoordinator?.accepted(
                        id = it,
                        boardCode = boardCode,
                        threadId = result.threadId,
                        postId = result.postId,
                        excerpt = draft.excerpt,
                    )
                }
                uiCallbacks.get()?.emitSubmitted(
                    PostSubmitted(
                        boardCode = boardCode,
                        threadId = result.threadId,
                        postId = result.postId,
                    ),
                )
            }

            PostResult.CaptchaRequired -> {
                postingId?.let { postingCoordinator?.dismiss(it) }
                captchaRequestedAtMillis.set(clock())
                val request = CaptchaRequest(
                    boardCode = mode.boardCode,
                    threadId = (mode as? ComposerMode.Reply)?.threadId,
                )
                if (captchaCoordinator != null) {
                    captchaCoordinator.start(
                        request = request,
                        onSolved = { token ->
                            if (token.isValid()) {
                                uiCallbacks.get()?.updateUiState { it.copy(pendingCaptcha = null) }
                                submitWithCaptcha(draft = draft, token = token)
                            }
                        },
                    )
                    uiCallbacks.get()?.updateUiState { state ->
                        state.copy(isSubmitting = false, pendingCaptcha = null)
                    }
                } else {
                    uiCallbacks.get()?.updateUiState { state ->
                        state.copy(isSubmitting = false, pendingCaptcha = request)
                    }
                }
            }

            PostResult.AuthExpired -> {
                markFailed(postingId, "Posting failed.", draft)
                uiCallbacks.get()?.updateUiState {
                    it.copy(isSubmitting = false, error = ComposerError.AuthExpired)
                }
            }

            PostResult.Banned -> {
                markFailed(postingId, "Posting failed.", draft)
                uiCallbacks.get()?.updateUiState {
                    it.copy(isSubmitting = false, error = ComposerError.Banned)
                }
            }

            is PostResult.Cooldown -> {
                val seconds = result.secondsRemaining.coerceAtLeast(0L)
                startCooldownCountdown(seconds)
                markFailed(postingId, "Posting rate-limited.", draft)
                uiCallbacks.get()?.updateUiState {
                    it.copy(isSubmitting = false, cooldownSeconds = seconds)
                }
            }

            is PostResult.Rejected -> {
                markFailed(postingId, result.reason, draft)
                uiCallbacks.get()?.updateUiState {
                    it.copy(
                        isSubmitting = false,
                        error = ComposerError.Rejected(result.reason),
                    )
                }
            }

            is PostResult.NetworkError -> {
                markFailed(postingId, result.message, draft)
                uiCallbacks.get()?.updateUiState {
                    it.copy(
                        isSubmitting = false,
                        error = ComposerError.NetworkError(result.message),
                    )
                }
            }
        }
    }

    /**
     * 4chan's spam filter frequently rejects posts submitted immediately after a
     * freshly acquired captcha. Chance waits ~1-2s after captcha acquisition before
     * submitting; manual solving usually exceeds that, so this normally adds no wait.
     */
    private suspend fun awaitCaptchaUseDelay() {
        val requestedAt = captchaRequestedAtMillis.getAndSet(null) ?: return
        val elapsed = (clock() - requestedAt).coerceAtLeast(0L)
        val remaining = captchaUseDelayMillis() - elapsed
        if (remaining > 0L) {
            delay(remaining)
        }
    }

    private fun cancelCooldown() {
        val jobToCancel = synchronized(cooldownLock) {
            cooldownRemainingSeconds.set(0L)
            val job = cooldownJob
            cooldownJob = null
            job
        }
        jobToCancel?.cancel()
    }

    private fun startCooldownCountdown(seconds: Long) {
        val jobToCancel = synchronized(cooldownLock) {
            val previous = cooldownJob
            cooldownRemainingSeconds.set(seconds)
            if (seconds <= 0L) {
                cooldownJob = null
                previous
            } else {
                var launched: Job? = null
                launched = submissionScope.launch {
                    var remaining = seconds
                    while (remaining > 0L) {
                        delay(1_000L)
                        remaining -= 1L
                        cooldownRemainingSeconds.set(remaining)
                        uiCallbacks.get()?.updateUiState { it.copy(cooldownSeconds = remaining) }
                    }
                    synchronized(cooldownLock) {
                        if (cooldownJob === launched) {
                            cooldownJob = null
                        }
                    }
                }
                cooldownJob = launched
                previous
            }
        }
        jobToCancel?.cancel()
    }
}
