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
import kotlin.random.Random

/**
 * State holder for the reply / new-thread composer.
 *
 * Draft fields survive captcha dismissal, cooldowns and posting errors; they are cleared
 * only after [PostResult.Success]. Credentials and captcha tokens are never logged or
 * retained in state beyond the in-flight request.
 */
class PostComposerViewModel(
    private val postRepository: PostRepository,
    private val uploadMediaPreparer: UploadMediaPreparer,
    mode: ComposerMode,
    private val passAuthState: StateFlow<PassAuthState> = MutableStateFlow(PassAuthState.SignedOut),
    initialComment: String = "",
    private val clock: () -> Long = System::currentTimeMillis,
    private val captchaUseDelayMillis: () -> Long = {
        1_000L + Random.nextLong(0L, 1_000L)
    },
    private val submissionScope: CoroutineScope? = null,
    private val postingCoordinator: PostingCoordinator? = null,
    private val captchaCoordinator: CaptchaCoordinator? = null,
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

    private var cooldownJob: Job? = null
    private var captchaRequestedAtMillis: Long? = null

    init {
        viewModelScope.launch {
            passAuthState.collect { auth ->
                _uiState.update { it.copy(authState = auth) }
            }
        }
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
        _uiState.update { it.copy(pendingCaptcha = null) }
        (submissionScope ?: viewModelScope).launch { submitInternal(token) }
    }

    fun submit() {
        (submissionScope ?: viewModelScope).launch { submitInternal(captchaToken = null) }
    }

    private fun launchRetry(postingId: Long) {
        (submissionScope ?: viewModelScope).launch {
            submitInternal(captchaToken = null, existingPostingId = postingId)
        }
    }

    private fun markFailed(
        postingId: Long?,
        message: String,
        retryable: Boolean = true,
    ) {
        val id = postingId ?: return
        postingCoordinator?.failPosting(
            id = id,
            message = message,
            onRetry = if (retryable) ({ launchRetry(id) }) else null,
        )
    }

    private suspend fun submitInternal(
        captchaToken: CaptchaToken?,
        existingPostingId: Long? = null,
    ) {
        val current = _uiState.value
        if (current.isSubmitting || current.cooldownSeconds > 0L) return
        if (!current.hasContent) {
            _uiState.update {
                it.copy(error = ComposerError.Validation("Add a comment or attachment before posting."))
            }
            return
        }

        val draftForPosting = current
        val postingId = existingPostingId ?: postingCoordinator?.beginPosting(
            boardCode = draftForPosting.mode.boardCode,
            isNewThread = draftForPosting.isNewThread,
            excerpt = draftForPosting.comment.ifBlank { draftForPosting.subject },
            threadId = (draftForPosting.mode as? ComposerMode.Reply)?.threadId,
        )

        _uiState.update {
            it.copy(isSubmitting = true, error = null, pendingCaptcha = null)
        }

        var preparedAttachment: PostAttachment? = null
        try {
            if (captchaToken != null) {
                awaitCaptchaUseDelay()
            }
            val draft = _uiState.value
            val attachment = if (draft.attachment != null) {
                when (
                    val prepared = uploadMediaPreparer.prepareFromUri(
                        uri = draft.attachment.uri,
                        displayName = draft.attachment.displayName,
                        mimeType = draft.attachment.mimeType,
                    )
                ) {
                    is UploadPreparationResult.Invalid -> {
                        markFailed(postingId, prepared.reason, retryable = false)
                        _uiState.update {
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

            val result = when (val mode = draft.mode) {
                is ComposerMode.Reply -> postRepository.submitReply(
                    ReplyRequest(
                        boardCode = mode.boardCode,
                        threadId = mode.threadId,
                        comment = draft.comment,
                        name = draft.name.trim().takeIf { it.isNotEmpty() },
                        attachment = attachment,
                        captchaToken = captchaToken,
                    ),
                )

                is ComposerMode.NewThread -> postRepository.submitThread(
                    NewThreadRequest(
                        boardCode = mode.boardCode,
                        comment = draft.comment,
                        subject = draft.subject.trim().takeIf { it.isNotEmpty() },
                        name = draft.name.trim().takeIf { it.isNotEmpty() },
                        attachment = attachment,
                        captchaToken = captchaToken,
                    ),
                )
            }
            handleResult(draft.mode, result, postingId, draft.comment.ifBlank { draft.subject })
        } catch (cancellation: CancellationException) {
            postingId?.let { postingCoordinator?.dismiss(it) }
            _uiState.update { it.copy(isSubmitting = false) }
            throw cancellation
        } catch (error: Exception) {
            markFailed(postingId, error.message ?: "Posting failed.")
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    error = ComposerError.NetworkError(
                        error.message ?: "Posting failed.",
                    ),
                )
            }
        } finally {
            preparedAttachment?.let { attachment ->
                try {
                    uploadMediaPreparer.cleanup(attachment)
                } catch (_: Exception) {
                    // Best-effort staging cleanup; never hide the posting result.
                }
            }
        }
    }

    private suspend fun handleResult(
        mode: ComposerMode,
        result: PostResult,
        postingId: Long?,
        excerpt: String,
    ) {
        when (result) {
            is PostResult.Success -> {
                cooldownJob?.cancel()
                _uiState.update { state ->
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
                        excerpt = excerpt,
                    )
                }
                _events.send(
                    PostSubmitted(
                        boardCode = boardCode,
                        threadId = result.threadId,
                        postId = result.postId,
                    ),
                )
            }

            PostResult.CaptchaRequired -> {
                postingId?.let { postingCoordinator?.dismiss(it) }
                captchaRequestedAtMillis = clock()
                val request = CaptchaRequest(
                    boardCode = mode.boardCode,
                    threadId = (mode as? ComposerMode.Reply)?.threadId,
                )
                if (captchaCoordinator != null) {
                    captchaCoordinator.start(
                        request = request,
                        onSolved = { token -> onCaptchaSolved(token) },
                    )
                    _uiState.update { state ->
                        state.copy(isSubmitting = false, pendingCaptcha = null)
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(isSubmitting = false, pendingCaptcha = request)
                    }
                }
            }

            PostResult.AuthExpired -> {
                markFailed(postingId, "Posting failed.")
                _uiState.update {
                    it.copy(isSubmitting = false, error = ComposerError.AuthExpired)
                }
            }

            PostResult.Banned -> {
                markFailed(postingId, "Posting failed.")
                _uiState.update {
                    it.copy(isSubmitting = false, error = ComposerError.Banned)
                }
            }

            is PostResult.Cooldown -> {
                val seconds = result.secondsRemaining.coerceAtLeast(0L)
                markFailed(postingId, "Posting rate-limited.")
                _uiState.update {
                    it.copy(isSubmitting = false, cooldownSeconds = seconds)
                }
                startCooldownCountdown(seconds)
            }

            is PostResult.Rejected -> {
                markFailed(postingId, result.reason)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        error = ComposerError.Rejected(result.reason),
                    )
                }
            }

            is PostResult.NetworkError -> {
                markFailed(postingId, result.message)
                _uiState.update {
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
        val requestedAt = captchaRequestedAtMillis ?: return
        captchaRequestedAtMillis = null
        val elapsed = (clock() - requestedAt).coerceAtLeast(0L)
        val remaining = captchaUseDelayMillis() - elapsed
        if (remaining > 0L) {
            delay(remaining)
        }
    }

    private fun startCooldownCountdown(seconds: Long) {
        cooldownJob?.cancel()
        if (seconds <= 0L) return
        cooldownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0L) {
                delay(1_000L)
                remaining -= 1L
                _uiState.update { it.copy(cooldownSeconds = remaining) }
            }
        }
    }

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
