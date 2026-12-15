package com.dmonlab.channeler.data.archive

import com.dmonlab.channeler.data.media.MediaKind
import com.dmonlab.channeler.data.media.MediaMimeTypes
import com.dmonlab.channeler.data.model.AttachmentMetadata
import java.util.Locale

/** Lifecycle of a locally watched/archived thread. */
enum class ArchivedThreadStatus {
    /** Watched and checked periodically for new replies. */
    ACTIVE,

    /** The source thread returned 404; saved posts/media are retained read-only. */
    ARCHIVED_404,

    /** Watched but skipped by periodic sync until resumed. */
    PAUSED,
}

/** Summary row for one watched/archived thread. */
data class ArchivedThread(
    val boardCode: String,
    val threadId: Long,
    val subject: String? = null,
    val excerpt: String = "",
    val status: ArchivedThreadStatus = ArchivedThreadStatus.ACTIVE,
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
    val threadKey: String get() = ArchiveThreadKey.of(boardCode, threadId)
    val isActive: Boolean get() = status == ArchivedThreadStatus.ACTIVE
    val isPaused: Boolean get() = status == ArchivedThreadStatus.PAUSED
    val isArchived404: Boolean get() = status == ArchivedThreadStatus.ARCHIVED_404

    /** Most recent successful or attempted sync timestamp. */
    val lastActivityMillis: Long get() = maxOf(lastSyncedAtMillis, lastCheckedAtMillis)
}

/** A media file saved on device and linked to a thread/post. */
data class ArchivedMedia(
    val id: Long = 0L,
    val boardCode: String,
    val threadId: Long? = null,
    val postId: Long,
    val tim: Long,
    val extension: String,
    val displayName: String,
    val mimeType: String,
    val kind: MediaKind,
    val sizeBytes: Long,
    val contentUri: String,
    val mediaUrl: String,
    val savedToGallery: Boolean,
    val downloadedAtMillis: Long,
) {
    val fileName: String get() = displayName
}

/** Normalization helpers shared by Room keys, queries and tests. */
object ArchiveThreadKey {

    const val MIN_SYNC_INTERVAL_MINUTES = 15
    const val DEFAULT_SYNC_INTERVAL_MINUTES = 30

    fun normalizeBoardCode(raw: String): String =
        raw.trim().trim('/').trim().lowercase(Locale.US)

    fun of(boardCode: String, threadId: Long): String =
        "${normalizeBoardCode(boardCode)}:$threadId"

    fun mediaKey(
        boardCode: String,
        postId: Long,
        tim: Long,
        extension: String,
    ): String = buildString {
        append(normalizeBoardCode(boardCode))
        append(':')
        append(postId)
        append(':')
        append(tim)
        append(':')
        append(MediaMimeTypes.normalizeExtension(extension))
    }
}

/** Finds the locally saved media record for a post attachment, if one exists. */
fun List<ArchivedMedia>.findSavedMedia(
    postId: Long,
    attachment: AttachmentMetadata?,
): ArchivedMedia? {
    if (attachment == null) return null
    val normalizedExt = MediaMimeTypes.normalizeExtension(attachment.ext)
    return firstOrNull { media ->
        media.postId == postId &&
            media.tim == attachment.tim &&
            MediaMimeTypes.normalizeExtension(media.extension) == normalizedExt
    }
}
