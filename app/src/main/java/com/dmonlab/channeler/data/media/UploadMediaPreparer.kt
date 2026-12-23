package com.dmonlab.channeler.data.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.dmonlab.channeler.data.repository.PostAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Result of validating/copying a user-selected upload into the app cache. */
sealed interface UploadPreparationResult {
    data class Ready(val attachment: PostAttachment) : UploadPreparationResult
    data class Invalid(val reason: String) : UploadPreparationResult
}

/**
 * Validates and stages media for a 4chan multipart upload.
 *
 * The selected `content://` URI is copied into a temporary cache file so Retrofit can
 * stream it from a real [File] during the request. Callers submit the resulting
 * [PostAttachment] to `PostRepository`; [cleanup] removes the temp file afterwards.
 */
interface UploadMediaPreparer {

    fun isAllowed(fileName: String, mimeType: String? = null): Boolean

    suspend fun prepareFromUri(
        uri: Uri,
        displayName: String? = null,
        mimeType: String? = null,
    ): UploadPreparationResult

    fun cleanup(attachment: PostAttachment)

    fun cleanupOrphanedUploads(maxAgeMillis: Long = DEFAULT_ORPHAN_MAX_AGE_MILLIS) = Unit

    companion object {
        const val DEFAULT_ORPHAN_MAX_AGE_MILLIS: Long = 60L * 60L * 1_000L
    }
}

/** Pure validation helpers built on top of [MediaMimeTypes]. */
object UploadMediaValidation {

    /** Extensions 4chan accepts that this client knows how to label. */
    val allowedExtensions: Set<String> = setOf(
        ".jpg",
        ".jpeg",
        ".png",
        ".gif",
        ".webm",
        ".mp4",
    )

    fun extensionOf(fileName: String?): String {
        val name = fileName?.trim().orEmpty()
        if (name.isEmpty()) return ""
        val dot = name.lastIndexOf('.')
        if (dot < 0 || dot == name.length - 1) return ""
        return MediaMimeTypes.normalizeExtension(name.substring(dot))
    }

    fun extensionForMimeType(mimeType: String?): String? {
        val normalized = normalizeMimeType(mimeType) ?: return null
        return when (normalized) {
            MediaMimeTypes.MIME_JPEG -> ".jpg"
            MediaMimeTypes.MIME_PNG -> ".png"
            MediaMimeTypes.MIME_GIF -> ".gif"
            MediaMimeTypes.MIME_WEBM -> ".webm"
            MediaMimeTypes.MIME_MP4 -> ".mp4"
            else -> null
        }
    }

    fun isAllowedExtension(extension: String): Boolean {
        val normalized = MediaMimeTypes.normalizeExtension(extension)
        if (normalized.isEmpty()) return false
        return normalized in allowedExtensions ||
            (
                normalized == ".jpeg" &&
                    MediaMimeTypes.mimeTypeForExtension(normalized) == MediaMimeTypes.MIME_JPEG
                )
    }

    fun isAllowedMimeType(mimeType: String?): Boolean {
        val normalized = normalizeMimeType(mimeType) ?: return false
        return when (MediaMimeTypes.kindForMimeType(normalized)) {
            MediaKind.IMAGE, MediaKind.VIDEO -> true
            MediaKind.OTHER -> false
        }
    }

    /**
     * Resolves the upload extension from a display name and/or MIME type.
     *
     * A present but unsupported filename extension is rejected even if a MIME type is
     * supplied; a missing extension is filled in from the MIME type when possible.
     */
    fun resolveExtension(fileName: String?, mimeType: String?): String? {
        val fromName = extensionOf(fileName)
        if (fromName.isNotEmpty()) {
            return fromName.takeIf { isAllowedExtension(it) }
        }
        return extensionForMimeType(mimeType)
    }

    fun normalizeMimeType(mimeType: String?): String? =
        mimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.US)
            ?.takeIf { it.isNotEmpty() && it != MediaMimeTypes.MIME_OCTET_STREAM }
}

/**
 * Android implementation backed by `ContentResolver` and the app cache directory.
 *
 * Credentials are never touched here; this class only stages media bytes and validates
 * extensions against [MediaMimeTypes].
 */
class AndroidUploadMediaPreparer(
    context: Context,
) : UploadMediaPreparer {

    private val appContext = context.applicationContext
    private val activeFiles: MutableSet<File> =
        Collections.newSetFromMap(ConcurrentHashMap<File, Boolean>())

    override fun isAllowed(fileName: String, mimeType: String?): Boolean {
        val extension = UploadMediaValidation.resolveExtension(fileName, mimeType)
            ?: return false
        if (!UploadMediaValidation.isAllowedExtension(extension)) return false
        val normalizedMime = UploadMediaValidation.normalizeMimeType(mimeType)
        if (normalizedMime != null && !UploadMediaValidation.isAllowedMimeType(normalizedMime)) {
            return false
        }
        return true
    }

    override suspend fun prepareFromUri(
        uri: Uri,
        displayName: String?,
        mimeType: String?,
    ): UploadPreparationResult = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: queryDisplayName(uri)
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() }
            ?: resolver.getType(uri)

        val extension = UploadMediaValidation.resolveExtension(resolvedName, resolvedMime)
            ?: return@withContext UploadPreparationResult.Invalid(
                "Unsupported file type. Allowed: ${UploadMediaValidation.allowedExtensions.joinToString(", ")}",
            )
        if (!UploadMediaValidation.isAllowedExtension(extension)) {
            return@withContext UploadPreparationResult.Invalid(
                "Unsupported file type: $extension",
            )
        }
        val normalizedMime = UploadMediaValidation.normalizeMimeType(resolvedMime)
        if (normalizedMime != null && !UploadMediaValidation.isAllowedMimeType(normalizedMime)) {
            return@withContext UploadPreparationResult.Invalid(
                "Unsupported MIME type: $normalizedMime",
            )
        }

        val uploadDir = File(appContext.cacheDir, UPLOAD_DIR_NAME).apply { mkdirs() }
        pruneOrphanedUploadFiles(
            uploadDir = uploadDir,
            activeFiles = activeFiles,
            nowMillis = System.currentTimeMillis(),
            maxAgeMillis = UploadMediaPreparer.DEFAULT_ORPHAN_MAX_AGE_MILLIS,
        )
        val tempFile = File(uploadDir, "$UPLOAD_FILE_PREFIX${System.nanoTime()}$extension")
        activeFiles.add(tempFile)
        try {
            val input = resolver.openInputStream(uri)
                ?: run {
                    activeFiles.remove(tempFile)
                    return@withContext UploadPreparationResult.Invalid(
                        "Couldn't open the selected file.",
                    )
                }
            input.use { source ->
                tempFile.outputStream().use { destination ->
                    source.copyTo(destination)
                }
            }
        } catch (io: IOException) {
            activeFiles.remove(tempFile)
            tempFile.delete()
            return@withContext UploadPreparationResult.Invalid(
                io.message ?: "Couldn't read the selected file.",
            )
        } catch (security: SecurityException) {
            activeFiles.remove(tempFile)
            tempFile.delete()
            return@withContext UploadPreparationResult.Invalid(
                security.message ?: "Couldn't access the selected file.",
            )
        } catch (t: Throwable) {
            activeFiles.remove(tempFile)
            tempFile.delete()
            throw t
        }

        val finalName = buildUploadFileName(resolvedName, extension)
        val type = MediaMimeTypes.mimeTypeForExtension(extension)
        UploadPreparationResult.Ready(
            PostAttachment(
                file = tempFile,
                mimeType = type,
                fileName = finalName,
            ),
        )
    }

    override fun cleanup(attachment: PostAttachment) {
        activeFiles.remove(attachment.file)
        attachment.file.delete()
    }

    override fun cleanupOrphanedUploads(maxAgeMillis: Long) {
        val uploadDir = File(appContext.cacheDir, UPLOAD_DIR_NAME)
        pruneOrphanedUploadFiles(
            uploadDir = uploadDir,
            activeFiles = activeFiles,
            nowMillis = System.currentTimeMillis(),
            maxAgeMillis = maxAgeMillis,
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildUploadFileName(displayName: String?, extension: String): String {
        val name = displayName?.trim().orEmpty()
        if (name.isEmpty()) return "upload$extension"
        return if (name.lowercase(Locale.US).endsWith(extension)) {
            name
        } else {
            "$name$extension"
        }
    }

    private companion object {
        const val UPLOAD_DIR_NAME = "post_uploads"
        const val UPLOAD_FILE_PREFIX = "upload_"
    }
}

internal fun pruneOrphanedUploadFiles(
    uploadDir: File,
    activeFiles: Set<File>,
    nowMillis: Long,
    maxAgeMillis: Long,
): Int {
    if (!uploadDir.isDirectory) return 0
    val files = uploadDir.listFiles() ?: return 0
    val threshold = maxAgeMillis.coerceAtLeast(0L)
    var deleted = 0
    for (file in files) {
        if (!file.isFile) continue
        if (!file.name.startsWith("upload_")) continue
        if (file in activeFiles) continue
        val ageMillis = (nowMillis - file.lastModified()).coerceAtLeast(0L)
        if (ageMillis >= threshold && file.delete()) {
            deleted++
        }
    }
    return deleted
}
