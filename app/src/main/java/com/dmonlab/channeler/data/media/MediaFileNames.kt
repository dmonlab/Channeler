package com.dmonlab.channeler.data.media

import com.dmonlab.channeler.data.model.AttachmentMetadata
import java.util.Locale

/**
 * Builds safe, deterministic display names for downloaded media.
 *
 * 4chan supplies the original upload name (`filename`) and the server extension (`ext`).
 * Original names may contain path separators or characters that are invalid on shared
 * storage, so they are sanitized and prefixed with the board code and `tim` to keep
 * files unique across a thread.
 */
object MediaFileNames {

    private const val MaxBaseNameLength = 60
    private const val FallbackBaseName = "file"

    private val InvalidCharacters = Regex("""[\\/:*?"<>|\u0000-\u001F]""")
    private val RepeatedUnderscores = Regex("_+")

    /** Sanitizes an arbitrary upload name into a single safe path segment. */
    fun sanitizeBaseName(raw: String?): String {
        val cleaned = raw.orEmpty()
            .replace(InvalidCharacters, "_")
            .replace(RepeatedUnderscores, "_")
            .trim()
            .trim('_', '.', ' ')
        return cleaned.take(MaxBaseNameLength).trim('_', '.', ' ').ifBlank { FallbackBaseName }
    }

    /**
     * Builds a MediaStore display name such as `g_1745612650141_image.png`.
     *
     * The `board_tim_` prefix guarantees uniqueness and makes a saved file traceable back
     * to the post/attachment it came from.
     */
    fun buildDisplayName(boardCode: String, attachment: AttachmentMetadata): String {
        val board = sanitizeBaseName(boardCode.trim().lowercase(Locale.US))
        val base = sanitizeBaseName(attachment.originalFilename)
        val extension = MediaMimeTypes.normalizeExtension(attachment.ext)
        return "${board}_${attachment.tim}_$base$extension"
    }
}
