package com.dmonlab.channeler.data.watch

import com.dmonlab.channeler.data.model.Post

/** What a lite-watched thread reports to the inbox. */
enum class WatchMode {
    /** Every new post by someone else. */
    ALL_POSTS,

    /** Only new posts that quote one of the user's recorded posts. */
    DIRECT_REPLIES,

    /** Every new post except posts submitted from this device. */
    ALL_EXCEPT_OWN,
}

/** Why a thread is being watched. */
enum class WatchSource {
    CREATED,
    REPLIED,
    MANUAL,
}

enum class WatchStatus {
    ACTIVE,
    PAUSED,
    ENDED,
}

/** Distinguishes watched-thread activity from receipts for the user's own posts. */
enum class InboxItemKind {
    WATCH_UPDATE,
    OWN_POST_CONFIRMED,
}

const val MIN_WATCH_INTERVAL_MINUTES = 15
const val DEFAULT_WATCH_INTERVAL_MINUTES = 30

fun sanitizeWatchInterval(minutes: Int): Int =
    minutes.coerceIn(MIN_WATCH_INTERVAL_MINUTES, 24 * 60)

data class WatchedThread(
    val boardCode: String,
    val threadId: Long,
    val subject: String? = null,
    val excerpt: String = "",
    val source: WatchSource = WatchSource.MANUAL,
    val mode: WatchMode = WatchMode.ALL_POSTS,
    val status: WatchStatus = WatchStatus.ACTIVE,
    val notificationsEnabled: Boolean = true,
    val intervalMinutes: Int = DEFAULT_WATCH_INTERVAL_MINUTES,
    val baselinePending: Boolean = true,
    val lastSeenPostId: Long = 0L,
    val lastCheckedAtMillis: Long = 0L,
    val lastError: String? = null,
    val addedAtMillis: Long = 0L,
) {
    val key: String get() = "${boardCode.lowercase()}:$threadId"
    val isActive: Boolean get() = status == WatchStatus.ACTIVE
    val isPaused: Boolean get() = status == WatchStatus.PAUSED
    val isEnded: Boolean get() = status == WatchStatus.ENDED
    val title: String get() = subject?.takeIf { it.isNotBlank() }
        ?: excerpt.takeIf { it.isNotBlank() }
        ?: "Thread ${boardCode.uppercase()}/$threadId"

    fun isDue(nowMillis: Long): Boolean {
        if (!isActive) return false
        if (lastCheckedAtMillis <= 0L) return true
        return nowMillis - lastCheckedAtMillis >= intervalMinutes * 60_000L
    }
}

data class InboxItem(
    val id: Long = 0L,
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
    val kind: InboxItemKind,
    val title: String,
    val excerpt: String = "",
    val createdAtMillis: Long = 0L,
    val isRead: Boolean = false,
) {
    val key: String get() = "${kind.name}:$boardCode:$threadId:$postId"
}

data class WatchSyncSummary(
    val checkedThreads: Int = 0,
    val newItems: Int = 0,
    val failedThreads: Int = 0,
    val endedThreads: Int = 0,
)

/** Extracts quote references from a post's parsed comment spans. */
fun Post.quotedPostIds(): Set<Long> = parsedComment.lines
    .asSequence()
    .flatMap { it.spans.asSequence() }
    .mapNotNull { span -> span.quote?.takeIf { it.boardCode.isNullOrBlank() || it.boardCode.equals(boardCode, ignoreCase = true) }?.postId }
    .toSet()
