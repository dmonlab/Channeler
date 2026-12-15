package com.dmonlab.channeler.data.model

/**
 * Attachment metadata for a 4chan image or WebM.
 *
 * The raw 4chan API exposes `tim`, `ext`, `w`, `h`, `tn_w`, `tn_h`, `fsize` and
 * `filename`. The CDN file name is built from `tim` + `ext`; see
 * [com.dmonlab.channeler.data.remote.FourChanUrls].
 */
data class AttachmentMetadata(
    val tim: Long,
    val ext: String,
    val width: Int? = null,
    val height: Int? = null,
    val thumbnailWidth: Int? = null,
    val thumbnailHeight: Int? = null,
    val fileSizeBytes: Long? = null,
    val originalFilename: String? = null,
    val isSpoiler: Boolean = false,
) {
    /** Original upload filename plus the server extension (for example `image.png`). */
    val fileName: String get() = "${originalFilename ?: "file"}$ext"

    val isVideo: Boolean get() = ext.equals(".webm", ignoreCase = true) || ext.equals(".mp4", ignoreCase = true)

    val isGif: Boolean get() = ext.equals(".gif", ignoreCase = true)
}
