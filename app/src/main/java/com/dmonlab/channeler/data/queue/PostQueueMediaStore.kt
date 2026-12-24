package com.dmonlab.channeler.data.queue

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.dmonlab.channeler.data.media.MediaMimeTypes
import com.dmonlab.channeler.data.media.UploadMediaValidation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.UUID

data class ImportedQueueMedia(
    val storedFileName: String,
    val uploadFileName: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long?,
)

sealed interface QueueMediaImportResult {
    data class Ready(val media: ImportedQueueMedia) : QueueMediaImportResult
    data class Invalid(val displayName: String, val reason: String) : QueueMediaImportResult
}

/** Durable private copies of queued images; picker URI grants are intentionally short-lived. */
interface PostQueueMediaStore {
    suspend fun import(uri: Uri): QueueMediaImportResult
    fun fileFor(storedFileName: String): File?
    fun delete(storedFileName: String)
}

class AndroidPostQueueMediaStore(
    context: Context,
) : PostQueueMediaStore {
    private val appContext = context.applicationContext
    private val mediaDir = File(appContext.filesDir, MEDIA_DIR_NAME)

    override suspend fun import(uri: Uri): QueueMediaImportResult = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        var displayName: String? = null
        var declaredSize: Long? = null
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        displayName = cursor.getString(nameIndex)
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        declaredSize = cursor.getLong(sizeIndex)
                    }
                }
            }
        } catch (_: Exception) {
            // The URI-derived fallbacks below are enough to validate and copy the stream.
        }
        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "image"
        val mimeType = runCatching { resolver.getType(uri) }.getOrNull()
        val extension = UploadMediaValidation.resolveExtension(resolvedName, mimeType)
            ?: return@withContext QueueMediaImportResult.Invalid(
                resolvedName,
                "Unsupported file type. Allowed: ${UploadMediaValidation.allowedExtensions.joinToString(", ")}.",
            )
        val normalizedMime = UploadMediaValidation.normalizeMimeType(mimeType)
        if (normalizedMime != null && !UploadMediaValidation.isAllowedMimeType(normalizedMime)) {
            return@withContext QueueMediaImportResult.Invalid(
                resolvedName,
                "Unsupported MIME type: $normalizedMime",
            )
        }
        if (!mediaDir.exists() && !mediaDir.mkdirs()) {
            return@withContext QueueMediaImportResult.Invalid(
                resolvedName,
                "Couldn't prepare the queue storage.",
            )
        }
        val storedFileName = "${UUID.randomUUID()}$extension"
        val destination = File(mediaDir, storedFileName)
        try {
            val input = resolver.openInputStream(uri)
                ?: return@withContext QueueMediaImportResult.Invalid(
                    resolvedName,
                    "Couldn't open the selected file.",
                )
            input.use { source ->
                destination.outputStream().use { sink -> source.copyTo(sink) }
            }
        } catch (io: IOException) {
            destination.delete()
            return@withContext QueueMediaImportResult.Invalid(
                resolvedName,
                io.message ?: "Couldn't read the selected file.",
            )
        } catch (security: SecurityException) {
            destination.delete()
            return@withContext QueueMediaImportResult.Invalid(
                resolvedName,
                security.message ?: "Couldn't access the selected file.",
            )
        }
        QueueMediaImportResult.Ready(
            ImportedQueueMedia(
                storedFileName = storedFileName,
                uploadFileName = buildUploadFileName(resolvedName, extension),
                displayName = resolvedName,
                mimeType = MediaMimeTypes.mimeTypeForExtension(extension),
                sizeBytes = destination.length().takeIf { it > 0L } ?: declaredSize,
            ),
        )
    }

    override fun fileFor(storedFileName: String): File? {
        if (storedFileName.isBlank() || storedFileName.contains('/')) return null
        return File(mediaDir, storedFileName)
    }

    override fun delete(storedFileName: String) {
        fileFor(storedFileName)?.delete()
    }

    private fun buildUploadFileName(displayName: String, extension: String): String {
        val base = displayName.substringBeforeLast('.').trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "image" }
        return if (base.lowercase(Locale.US).endsWith(extension.lowercase(Locale.US))) {
            base
        } else {
            "$base$extension"
        }
    }

    private companion object {
        const val MEDIA_DIR_NAME = "post_queue_media"
    }
}
