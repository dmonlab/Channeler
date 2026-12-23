package com.dmonlab.channeler.data.media

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Writes downloaded media into shared storage.
 *
 * Destination resolution is driven by [DownloadFolderProvider] so Settings changes take
 * effect immediately:
 * - Custom SAF folder (tree URI): files are written directly into the user-picked
 *   directory through `DocumentsContract` (works on every supported Android version).
 * - Otherwise on Android 10+ (API 29) files are published through MediaStore into
 *   `Pictures/<subfolder>`, `Movies/<subfolder>` or `Downloads/<subfolder>` (default
 *   subfolder `4Chan`) with `IS_PENDING` set while the bytes stream in. That avoids
 *   legacy `WRITE_EXTERNAL_STORAGE` permissions entirely and keeps partially written
 *   files hidden from gallery apps.
 * - On API 28 and older MediaStore inserts into shared collections still require a
 *   runtime permission, so the file is written to the app-specific external directory
 *   instead, which needs none.
 */
class AndroidMediaStoreStorage(
    private val context: Context,
    private val folderProvider: DownloadFolderProvider = DownloadFolderProvider.Default,
) : MediaStorage {

    private val resolver: ContentResolver get() = context.contentResolver

    override suspend fun store(
        displayName: String,
        mimeType: String,
        inputStream: InputStream,
        expectedBytes: Long?,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): StoredMediaFile = withContext(Dispatchers.IO) {
        val folder = folderProvider.current()
        if (folder.hasCustomTree) {
            storeToTreeUri(folder, displayName, mimeType, inputStream, expectedBytes, onProgress)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            storeToMediaStore(folder, displayName, mimeType, inputStream, expectedBytes, onProgress)
        } else {
            storeToAppExternalStorage(
                folder,
                displayName,
                mimeType,
                inputStream,
                expectedBytes,
                onProgress,
            )
        }
    }

    /**
     * Writes into a user-selected SAF tree directory. The picked folder is used as-is
     * (no extra subfolder is appended) so the user controls the exact location.
     */
    private fun storeToTreeUri(
        folder: DownloadFolderConfig,
        displayName: String,
        mimeType: String,
        inputStream: InputStream,
        expectedBytes: Long?,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): StoredMediaFile {
        val treeUri = try {
            Uri.parse(folder.treeUri)
        } catch (error: Exception) {
            throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "The selected download folder is invalid. Choose it again in Settings.",
                error,
            )
        }
        val treeDocumentId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (error: Exception) {
            throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "The selected download folder is invalid. Choose it again in Settings.",
                error,
            )
        }
        val directoryUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocumentId)
        val uniqueName = uniqueDocumentName(directoryUri, treeDocumentId, displayName.ifBlank { "file" })
        val documentUri = try {
            DocumentsContract.createDocument(resolver, directoryUri, mimeType, uniqueName)
        } catch (security: SecurityException) {
            throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "Can't write to the selected download folder. Pick it again in Settings.",
                security,
            )
        } catch (error: Exception) {
            throw MediaStorageException(
                MediaStorageFailure.WRITE_FAILED,
                error.message ?: "Couldn't create the file in the selected folder.",
                error,
            )
        } ?: throw MediaStorageException(
            MediaStorageFailure.UNAVAILABLE,
            "Couldn't create the file in the selected folder.",
        )

        try {
            val output = try {
                resolver.openOutputStream(documentUri)
            } catch (security: SecurityException) {
                throw MediaStorageException(
                    MediaStorageFailure.UNAVAILABLE,
                    "Can't write to the selected download folder.",
                    security,
                )
            } catch (io: IOException) {
                throw writeFailure(io)
            } ?: throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "Couldn't open the destination file.",
            )
            val totalBytes = writeAndCloseMediaStream(inputStream, output, expectedBytes, onProgress)
            return StoredMediaFile(
                uri = documentUri.toString(),
                displayName = uniqueName,
                mimeType = mimeType,
                sizeBytes = totalBytes,
                savedToGallery = false,
            )
        } catch (failure: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, documentUri) }
            throw failure
        }
    }

    private fun uniqueDocumentName(
        directoryUri: Uri,
        treeDocumentId: String,
        fileName: String,
    ): String {
        val existing: Set<String> = try {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                directoryUri,
                treeDocumentId,
            )
            val names = mutableSetOf<String>()
            resolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    cursor.getString(0)?.let { name -> names.add(name) }
                }
            }
            names
        } catch (security: SecurityException) {
            throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "Can't read the selected download folder. Pick it again in Settings.",
                security,
            )
        } catch (_: Exception) {
            emptySet()
        }
        if (fileName !in existing) return fileName
        val dot = fileName.lastIndexOf('.')
        val baseName = if (dot > 0) fileName.substring(0, dot) else fileName
        val extension = if (dot > 0) fileName.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "${baseName}_$index$extension"
            if (candidate !in existing) return candidate
            index++
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun storeToMediaStore(
        folder: DownloadFolderConfig,
        displayName: String,
        mimeType: String,
        inputStream: InputStream,
        expectedBytes: Long?,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): StoredMediaFile {
        val collection = MediaMimeTypes.collectionForMimeType(mimeType)
        val collectionUri = when (collection) {
            MediaCollection.PICTURES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            MediaCollection.MOVIES -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            MediaCollection.DOWNLOADS -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
        }
        val subfolder = folder.effectiveSubfolder
        val relativePath = when (collection) {
            MediaCollection.PICTURES -> "${Environment.DIRECTORY_PICTURES}/$subfolder"
            MediaCollection.MOVIES -> "${Environment.DIRECTORY_MOVIES}/$subfolder"
            MediaCollection.DOWNLOADS -> "${Environment.DIRECTORY_DOWNLOADS}/$subfolder"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = try {
            resolver.insert(collectionUri, values)
        } catch (security: SecurityException) {
            throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "Storage is currently unavailable. Check your device storage settings.",
                security,
            )
        } catch (error: Exception) {
            throw MediaStorageException(
                MediaStorageFailure.WRITE_FAILED,
                error.message ?: "Couldn't create a gallery entry for the file.",
                error,
            )
        } ?: throw MediaStorageException(
            MediaStorageFailure.UNAVAILABLE,
            "Couldn't create a gallery entry for the file.",
        )

        try {
            val output = try {
                resolver.openOutputStream(uri)
            } catch (security: SecurityException) {
                throw MediaStorageException(
                    MediaStorageFailure.UNAVAILABLE,
                    "Storage is currently unavailable.",
                    security,
                )
            } catch (io: IOException) {
                throw writeFailure(io)
            } ?: throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "Couldn't open the destination file.",
            )

            val totalBytes = writeAndCloseMediaStream(inputStream, output, expectedBytes, onProgress)

            val finalized = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            try {
                resolver.update(uri, finalized, null, null)
            } catch (security: SecurityException) {
                throw MediaStorageException(
                    MediaStorageFailure.UNAVAILABLE,
                    "Saved the file but couldn't publish it to the gallery.",
                    security,
                )
            } catch (error: Exception) {
                throw MediaStorageException(
                    MediaStorageFailure.WRITE_FAILED,
                    error.message ?: "Couldn't publish the saved file.",
                    error,
                )
            }

            return StoredMediaFile(
                uri = uri.toString(),
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = totalBytes,
                savedToGallery = true,
            )
        } catch (failure: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw failure
        }
    }

    private fun storeToAppExternalStorage(
        folder: DownloadFolderConfig,
        displayName: String,
        mimeType: String,
        inputStream: InputStream,
        expectedBytes: Long?,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): StoredMediaFile {
        val directoryType = when (MediaMimeTypes.collectionForMimeType(mimeType)) {
            MediaCollection.PICTURES -> Environment.DIRECTORY_PICTURES
            MediaCollection.MOVIES -> Environment.DIRECTORY_MOVIES
            MediaCollection.DOWNLOADS -> Environment.DIRECTORY_DOWNLOADS
        }
        val baseDir = context.getExternalFilesDir(directoryType)
            ?: throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "External storage is not available.",
            )
        val targetDir = File(baseDir, folder.effectiveSubfolder)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw MediaStorageException(
                MediaStorageFailure.UNAVAILABLE,
                "Couldn't create the download folder.",
            )
        }
        val targetFile = uniqueFile(targetDir, displayName.ifBlank { "file" })
        val tempFile = File(targetDir, "${targetFile.name}.part")
        try {
            val totalBytes = FileOutputStream(tempFile).use { output ->
                val copied = copyStream(inputStream, output, expectedBytes, onProgress)
                try {
                    output.flush()
                } catch (io: IOException) {
                    throw writeFailure(io)
                }
                copied
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                throw MediaStorageException(
                    MediaStorageFailure.WRITE_FAILED,
                    "Couldn't finalize the saved file.",
                )
            }
            return StoredMediaFile(
                uri = Uri.fromFile(targetFile).toString(),
                displayName = targetFile.name,
                mimeType = mimeType,
                sizeBytes = totalBytes,
                savedToGallery = false,
            )
        } catch (failure: Exception) {
            runCatching { tempFile.delete() }
            throw failure
        }
    }

    private fun copyStream(
        inputStream: InputStream,
        output: java.io.OutputStream,
        expectedBytes: Long?,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): Long = copyMediaStream(inputStream, output, expectedBytes, onProgress)

    private fun writeFailure(io: IOException): MediaStorageException =
        mediaWriteFailure(io)

    private fun uniqueFile(directory: File, fileName: String): File {
        var candidate = File(directory, fileName)
        if (!candidate.exists()) return candidate
        val dot = fileName.lastIndexOf('.')
        val baseName = if (dot > 0) fileName.substring(0, dot) else fileName
        val extension = if (dot > 0) fileName.substring(dot) else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, "${baseName}_$index$extension")
            index++
        }
        return candidate
    }
}

private const val CopyBufferSize = 64 * 1024

internal fun writeAndCloseMediaStream(
    inputStream: InputStream,
    output: java.io.OutputStream,
    expectedBytes: Long?,
    onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
): Long {
    var primaryFailure: Throwable? = null
    return try {
        val copied = copyMediaStream(inputStream, output, expectedBytes, onProgress)
        try {
            output.flush()
        } catch (io: IOException) {
            throw mediaWriteFailure(io)
        }
        copied
    } catch (t: Throwable) {
        primaryFailure = t
        throw t
    } finally {
        try {
            output.close()
        } catch (io: IOException) {
            if (primaryFailure == null) {
                throw mediaWriteFailure(io)
            } else {
                primaryFailure.addSuppressed(io)
            }
        }
    }
}

internal fun copyMediaStream(
    inputStream: InputStream,
    output: java.io.OutputStream,
    expectedBytes: Long?,
    onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
): Long {
    val buffer = ByteArray(CopyBufferSize)
    var totalBytes = 0L
    while (true) {
        val read = try {
            inputStream.read(buffer)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (io: IOException) {
            throw MediaStorageException(
                MediaStorageFailure.READ_FAILED,
                io.message ?: "The download was interrupted.",
                io,
            )
        }
        if (read < 0) break
        try {
            output.write(buffer, 0, read)
        } catch (io: IOException) {
            throw mediaWriteFailure(io)
        }
        totalBytes += read
        onProgress(totalBytes, expectedBytes)
    }
    return totalBytes
}

internal fun mediaWriteFailure(io: IOException): MediaStorageException {
    val detail = io.message.orEmpty()
    val outOfSpace = detail.contains("ENOSPC", ignoreCase = true) ||
        detail.contains("No space left", ignoreCase = true) ||
        detail.contains("Disk full", ignoreCase = true)
    return if (outOfSpace) {
        MediaStorageException(
            MediaStorageFailure.OUT_OF_SPACE,
            "Not enough storage space to save the file.",
            io,
        )
    } else {
        MediaStorageException(
            MediaStorageFailure.WRITE_FAILED,
            detail.ifBlank { "Couldn't write the file to storage." },
            io,
        )
    }
}
