package com.dmonlab.channeler.ui.post

import android.net.Uri
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.queue.PostQueueItem

/** Whether the composer creates a reply inside a thread or a brand-new thread. */
sealed interface ComposerMode {
    val boardCode: String

    data class Reply(
        override val boardCode: String,
        val threadId: Long,
    ) : ComposerMode

    data class NewThread(
        override val boardCode: String,
    ) : ComposerMode

    val isNewThread: Boolean get() = this is NewThread
}

/** User-selected media attachment shown in the composer before upload. */
data class ComposerAttachment(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long? = null,
    val mimeType: String? = null,
)

/** Inline composer failure, rendered without touching the user's draft fields. */
sealed interface ComposerError {
    data class Validation(val message: String) : ComposerError
    data class Attachment(val message: String) : ComposerError
    data object Banned : ComposerError
    data class Rejected(val reason: String) : ComposerError
    data object AuthExpired : ComposerError
    data class NetworkError(val message: String) : ComposerError
}

/** One-shot event emitted after the server accepts a post. */
data class PostSubmitted(
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
)

/** Immutable UI state for [PostComposerViewModel]. */
data class PostComposerState(
    val mode: ComposerMode,
    val name: String = "",
    val subject: String = "",
    val comment: String = "",
    val attachment: ComposerAttachment? = null,
    val queuedDraftItems: List<PostQueueItem> = emptyList(),
    val selectedQueueItemId: Long? = null,
    val numberComments: Boolean = false,
    val isImportingAttachments: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: ComposerError? = null,
    val pendingCaptcha: CaptchaRequest? = null,
    val cooldownSeconds: Long = 0L,
    val authState: PassAuthState = PassAuthState.SignedOut,
) {
    val isNewThread: Boolean get() = mode.isNewThread
    val isPassActive: Boolean get() = authState is PassAuthState.Active
    val selectedQueueItem: PostQueueItem?
        get() = queuedDraftItems.firstOrNull { it.id == selectedQueueItemId }
            ?: queuedDraftItems.firstOrNull()
    val selectedQueuePosition: Int
        get() = queuedDraftItems.indexOfFirst { it.id == selectedQueueItem?.id }
            .takeIf { it >= 0 }?.plus(1) ?: 1
    val canSubmit: Boolean
        get() = !isSubmitting && !isImportingAttachments && cooldownSeconds <= 0L
    val hasContent: Boolean
        get() = comment.isNotBlank() || attachment != null || queuedDraftItems.isNotEmpty()
}
