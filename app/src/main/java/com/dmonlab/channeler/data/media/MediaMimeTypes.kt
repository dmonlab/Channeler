package com.dmonlab.channeler.data.media

import java.util.Locale

/** Broad media category used by the viewer and by storage destination selection. */
enum class MediaKind {
    IMAGE,
    VIDEO,
    OTHER,
}

/** MediaStore collection a downloaded file belongs in. */
enum class MediaCollection {
    PICTURES,
    MOVIES,
    DOWNLOADS,
}

/**
 * Maps 4chan attachment extensions to MIME types and storage collections.
 *
 * 4chan's API reports extensions separately (`ext`: `.jpg`, `.png`, `.webm`, ...), while
 * both Coil/ExoPlayer and MediaStore want MIME types and a destination collection.
 */
object MediaMimeTypes {

    const val MIME_JPEG = "image/jpeg"
    const val MIME_PNG = "image/png"
    const val MIME_GIF = "image/gif"
    const val MIME_WEBM = "video/webm"
    const val MIME_MP4 = "video/mp4"
    const val MIME_OCTET_STREAM = "application/octet-stream"

    /** Lower-cased extension with a single leading dot (`png` -> `.png`). */
    fun normalizeExtension(extension: String): String {
        val trimmed = extension.trim().lowercase(Locale.US)
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith(".")) trimmed else ".$trimmed"
    }

    fun mimeTypeForExtension(extension: String): String = when (normalizeExtension(extension)) {
        ".jpg", ".jpeg" -> MIME_JPEG
        ".png" -> MIME_PNG
        ".gif" -> MIME_GIF
        ".webm" -> MIME_WEBM
        ".mp4" -> MIME_MP4
        else -> MIME_OCTET_STREAM
    }

    fun kindForExtension(extension: String): MediaKind = kindForMimeType(mimeTypeForExtension(extension))

    fun kindForMimeType(mimeType: String): MediaKind = when (mimeType.substringBefore('/').lowercase(Locale.US)) {
        "image" -> MediaKind.IMAGE
        "video" -> MediaKind.VIDEO
        else -> MediaKind.OTHER
    }

    fun isImageExtension(extension: String): Boolean = kindForExtension(extension) == MediaKind.IMAGE

    fun isVideoExtension(extension: String): Boolean = kindForExtension(extension) == MediaKind.VIDEO

    fun collectionForMimeType(mimeType: String): MediaCollection =
        when (kindForMimeType(mimeType)) {
            MediaKind.IMAGE -> MediaCollection.PICTURES
            MediaKind.VIDEO -> MediaCollection.MOVIES
            MediaKind.OTHER -> MediaCollection.DOWNLOADS
        }

    fun collectionForExtension(extension: String): MediaCollection =
        collectionForMimeType(mimeTypeForExtension(extension))
}
