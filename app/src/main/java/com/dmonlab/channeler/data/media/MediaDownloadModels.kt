package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata

/**
 * Everything the downloader needs to fetch and store one attachment.
 *
 * Built from a [ThreadMediaItem] via [toDownloadRequest] so the viewer, thread screen and
 * future Milestone 4 auto-downloader all produce identical metadata.
 */
data class MediaDownloadRequest(
    val boardCode: String,
    val threadId: Long?,
    val postId: Long,
    val attachment: AttachmentMetadata,
    val mediaUrl: String,
    val thumbnailUrl: String,
    val displayName: String,
    val mimeType: String,
) {
    val fileName: String get() = attachment.fileName
    val extension: String get() = MediaMimeTypes.normalizeExtension(attachment.ext)
    val collection: MediaCollection get() = MediaMimeTypes.collectionForMimeType(mimeType)
}

fun ThreadMediaItem.toDownloadRequest(): MediaDownloadRequest = MediaDownloadRequest(
    boardCode = boardCode,
    threadId = threadId,
    postId = postId,
    attachment = attachment,
    mediaUrl = mediaUrl,
    thumbnailUrl = thumbnailUrl,
    displayName = displayName,
    mimeType = mimeType,
)

/**
 * Metadata for a file that was successfully stored.
 *
 * Milestone 5 (Room archival) can persist this record verbatim: it carries the source
 * URL, post identity, MediaStore content URI and timestamp.
 */
data class DownloadedMediaItem(
    val mediaUrl: String,
    val boardCode: String,
    val threadId: Long?,
    val postId: Long,
    val tim: Long,
    val extension: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val contentUri: String,
    val savedToGallery: Boolean,
    val downloadedAtMillis: Long,
) {
    val fileName: String get() = displayName
}

enum class DownloadErrorKind {
    NETWORK,
    HTTP,
    STORAGE,
    UNKNOWN,
}

/** User-presentable download failure plus machine-readable classification. */
data class DownloadError(
    val kind: DownloadErrorKind,
    val message: String,
    val httpCode: Int? = null,
    val cause: Throwable? = null,
)

sealed interface DownloadResult {
    data class Success(val item: DownloadedMediaItem) : DownloadResult
    data class Skipped(val request: MediaDownloadRequest, val reason: String? = null) : DownloadResult
    data class Failure(val request: MediaDownloadRequest, val error: DownloadError) : DownloadResult
}

/** Decision returned by a [DownloadFilterHook] before any bytes are fetched. */
sealed interface DownloadDecision {
    object Allow : DownloadDecision
    data class Skip(val reason: String? = null, val ruleId: String? = null) : DownloadDecision
}

/**
 * Milestone 4 extension seam: evaluate content/spoiler filters before auto-downloading.
 *
 * The downloader calls this for every single download (batch downloads go through the
 * same path), so Milestone 4 only needs to supply an implementation in [AppContainer].
 */
interface DownloadFilterHook {
    suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision
}

object AllowAllDownloadFilter : DownloadFilterHook {
    override suspend fun evaluate(request: MediaDownloadRequest): DownloadDecision = DownloadDecision.Allow
}

/**
 * Milestone 5 extension seam: observe successfully stored media so downloads can be
 * mirrored into a Room archive without changing the viewer or downloader UI.
 */
interface DownloadedMediaObserver {
    suspend fun onMediaDownloaded(item: DownloadedMediaItem)
}

object NoOpDownloadedMediaObserver : DownloadedMediaObserver {
    override suspend fun onMediaDownloaded(item: DownloadedMediaItem) = Unit
}
