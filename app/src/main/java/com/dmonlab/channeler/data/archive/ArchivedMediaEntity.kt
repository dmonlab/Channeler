package com.dmonlab.channeler.data.archive

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dmonlab.channeler.data.media.DownloadedMediaItem
import com.dmonlab.channeler.data.media.MediaMimeTypes

/**
 * Room row for a successfully downloaded media file.
 *
 * `mediaKey` is a unique deterministic key derived from board/post/tim/extension so
 * re-downloading the same attachment updates its URI instead of duplicating the row.
 * `boardCode`/`threadId` link the saved file back to an archived thread when watched.
 */
@Entity(
    tableName = ArchivedMediaEntity.TABLE_NAME,
    indices = [
        Index(value = ["boardCode", "threadId", "postId"]),
        Index(value = ["mediaKey"], unique = true),
    ],
)
data class ArchivedMediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mediaKey: String,
    val boardCode: String,
    val threadId: Long? = null,
    val postId: Long,
    val tim: Long,
    val extension: String,
    val displayName: String,
    val mimeType: String,
    val kind: String,
    val sizeBytes: Long,
    val contentUri: String,
    val mediaUrl: String,
    val savedToGallery: Boolean,
    val downloadedAtMillis: Long,
) {
    companion object {
        const val TABLE_NAME = "archived_media"
    }
}

internal fun ArchivedMediaEntity.toDomain(): ArchivedMedia = ArchivedMedia(
    id = id,
    boardCode = boardCode,
    threadId = threadId,
    postId = postId,
    tim = tim,
    extension = extension,
    displayName = displayName,
    mimeType = mimeType,
    kind = MediaMimeTypes.kindForMimeType(mimeType),
    sizeBytes = sizeBytes,
    contentUri = contentUri,
    mediaUrl = mediaUrl,
    savedToGallery = savedToGallery,
    downloadedAtMillis = downloadedAtMillis,
)

internal fun DownloadedMediaItem.toArchivedMediaEntity(): ArchivedMediaEntity {
    val board = ArchiveThreadKey.normalizeBoardCode(boardCode)
    val normalizedExtension = MediaMimeTypes.normalizeExtension(extension)
    return ArchivedMediaEntity(
        mediaKey = ArchiveThreadKey.mediaKey(board, postId, tim, normalizedExtension),
        boardCode = board,
        threadId = threadId,
        postId = postId,
        tim = tim,
        extension = normalizedExtension,
        displayName = displayName,
        mimeType = mimeType,
        kind = MediaMimeTypes.kindForMimeType(mimeType).name,
        sizeBytes = sizeBytes,
        contentUri = contentUri,
        mediaUrl = mediaUrl,
        savedToGallery = savedToGallery,
        downloadedAtMillis = downloadedAtMillis,
    )
}
