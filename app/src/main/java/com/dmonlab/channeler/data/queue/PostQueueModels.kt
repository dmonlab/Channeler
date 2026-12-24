package com.dmonlab.channeler.data.queue

/** One image in an image post batch. The image is copied into app storage before queueing. */
data class PostQueueItem(
    val id: Long,
    val storedFileName: String,
    val uploadFileName: String,
    val displayName: String,
    val mimeType: String? = null,
    val sizeBytes: Long? = null,
    val name: String = "",
    val subject: String = "",
    val comment: String = "",
    val position: Int = 0,
    val status: PostQueueItemStatus = PostQueueItemStatus.PENDING,
    val error: String? = null,
    val captchaSessionId: Long? = null,
    val postingId: Long? = null,
    val cooldownSecondsRemaining: Int = 0,
)

enum class PostQueueItemStatus {
    PENDING,
    SUBMITTING,
    WAITING_CAPTCHA,
    WAITING_COOLDOWN,
    POSTED,
    FAILED,
    SKIPPED,
}

enum class PostQueueBatchStatus {
    RUNNING,
    PAUSED,
}

enum class PostQueuePauseReason {
    INTERRUPTED,
    BACKGROUND,
    CAPTCHA_CANCELLED,
    FAILURE,
}

/** A single active image batch. One batch targets one thread or board at a time. */
data class PostQueueBatch(
    val id: Long,
    val boardCode: String,
    val threadId: Long? = null,
    val isNewThread: Boolean = false,
    val numberComments: Boolean = false,
    val total: Int,
    val status: PostQueueBatchStatus,
    val pauseReason: PostQueuePauseReason? = null,
    val items: List<PostQueueItem>,
)

val PostQueueBatch.currentItem: PostQueueItem?
    get() = items.firstOrNull {
        it.status != PostQueueItemStatus.POSTED && it.status != PostQueueItemStatus.SKIPPED
    }

val PostQueueBatch.postedCount: Int
    get() = items.count { it.status == PostQueueItemStatus.POSTED }

val PostQueueBatch.remainingCount: Int
    get() = items.count {
        it.status != PostQueueItemStatus.POSTED && it.status != PostQueueItemStatus.SKIPPED
    }

/** Cancelling is unsafe while a network request may already have reached the server. */
val PostQueueBatch.canCancel: Boolean
    get() = currentItem?.status != PostQueueItemStatus.SUBMITTING

/**
 * Comment actually submitted for a queued image. Numbering is a stable final line derived
 * from the batch snapshot, so retries and skipped items do not renumber later posts.
 */
fun numberedComment(
    comment: String,
    position: Int,
    total: Int,
    enabled: Boolean,
): String {
    if (!enabled) return comment
    val label = "$position/$total"
    val body = comment.trimEnd()
    return if (body.isBlank()) label else "$body\n$label"
}
