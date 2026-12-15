package com.dmonlab.channeler.data.media

import java.io.InputStream

enum class MediaStorageFailure {
    /** Reading the network response body failed. */
    READ_FAILED,
    WRITE_FAILED,
    OUT_OF_SPACE,
    UNAVAILABLE,
    UNKNOWN,
}

class MediaStorageException(
    val failure: MediaStorageFailure,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Result of writing a downloaded stream to device storage. */
data class StoredMediaFile(
    val uri: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val savedToGallery: Boolean,
)

/**
 * Destination for downloaded media. Keeping this as an interface lets [NetworkMediaDownloader]
 * run in JVM unit tests against a fake and lets future milestones swap in different
 * storage policies without touching the network layer.
 */
interface MediaStorage {
    suspend fun store(
        displayName: String,
        mimeType: String,
        inputStream: InputStream,
        expectedBytes: Long?,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): StoredMediaFile
}
