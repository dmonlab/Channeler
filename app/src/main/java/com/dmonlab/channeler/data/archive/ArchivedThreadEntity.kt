package com.dmonlab.channeler.data.archive

import androidx.room.Entity

/**
 * Room row for a watched/archived thread.
 *
 * Composite primary key `(boardCode, threadId)` matches the 4chan thread identity.
 * `status` is stored by enum name so future statuses stay migration-friendly. The
 * per-thread `wifiOnly` / `syncIntervalMinutes` columns allow optional per-thread sync
 * preferences alongside the global WorkManager settings.
 */
@Entity(
    tableName = ArchivedThreadEntity.TABLE_NAME,
    primaryKeys = ["boardCode", "threadId"],
)
data class ArchivedThreadEntity(
    val boardCode: String,
    val threadId: Long,
    val subject: String? = null,
    val excerpt: String = "",
    val status: String = ArchivedThreadStatus.ACTIVE.name,
    val lastCheckedAtMillis: Long = 0L,
    val lastSyncedAtMillis: Long = 0L,
    val lastModifiedSeconds: Long? = null,
    val lastModifiedHeader: String? = null,
    val postCount: Int = 0,
    val mediaCount: Int = 0,
    val savedMediaCount: Int = 0,
    val newPostCount: Int = 0,
    val isSticky: Boolean = false,
    val isClosed: Boolean = false,
    val isThreadArchived: Boolean = false,
    val wifiOnly: Boolean = false,
    val syncIntervalMinutes: Int = ArchiveThreadKey.DEFAULT_SYNC_INTERVAL_MINUTES,
    val addedAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    companion object {
        const val TABLE_NAME = "archived_threads"
    }
}

internal fun ArchivedThreadEntity.toDomain(): ArchivedThread = ArchivedThread(
    boardCode = boardCode,
    threadId = threadId,
    subject = subject,
    excerpt = excerpt,
    status = parseArchivedThreadStatus(status),
    lastCheckedAtMillis = lastCheckedAtMillis,
    lastSyncedAtMillis = lastSyncedAtMillis,
    lastModifiedSeconds = lastModifiedSeconds,
    lastModifiedHeader = lastModifiedHeader,
    postCount = postCount,
    mediaCount = mediaCount,
    savedMediaCount = savedMediaCount,
    newPostCount = newPostCount,
    isSticky = isSticky,
    isClosed = isClosed,
    isThreadArchived = isThreadArchived,
    wifiOnly = wifiOnly,
    syncIntervalMinutes = syncIntervalMinutes,
    addedAtMillis = addedAtMillis,
    updatedAtMillis = updatedAtMillis,
)

private fun parseArchivedThreadStatus(raw: String): ArchivedThreadStatus = try {
    ArchivedThreadStatus.valueOf(raw)
} catch (_: IllegalArgumentException) {
    ArchivedThreadStatus.ACTIVE
}
