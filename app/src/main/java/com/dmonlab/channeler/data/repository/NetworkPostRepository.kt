package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.media.MediaMimeTypes
import com.dmonlab.channeler.data.remote.FourChanPostApi
import com.dmonlab.channeler.data.remote.PostResponseParser
import com.dmonlab.channeler.data.remote.PostResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Locale

/**
 * Retrofit-backed [PostRepository] targeting `sys.4chan.org`.
 *
 * Uses [FourChanPostApi] (a dedicated OkHttp client separate from the cached GET
 * API and the media download client). Temporary attachments are removed after the
 * request finishes, and auth/captcha details are delegated to [PostAuthProvider].
 */
class NetworkPostRepository(
    private val api: FourChanPostApi,
    private val authProvider: PostAuthProvider = NoPostAuthProvider,
    private val cleanupAttachment: (PostAttachment) -> Unit = { attachment ->
        attachment.file.delete()
    },
) : PostRepository {

    override suspend fun submitThread(request: NewThreadRequest): PostResult =
        withContext(Dispatchers.IO) {
            submit(
                boardCode = request.boardCode,
                mode = "new",
                threadId = null,
                name = request.name,
                email = request.email,
                subject = request.subject,
                comment = request.comment,
                password = request.password,
                attachment = request.attachment,
            )
        }

    override suspend fun submitReply(request: ReplyRequest): PostResult =
        withContext(Dispatchers.IO) {
            submit(
                boardCode = request.boardCode,
                mode = "reply",
                threadId = request.threadId,
                name = request.name,
                email = request.email,
                subject = request.subject,
                comment = request.comment,
                password = request.password,
                attachment = request.attachment,
            )
        }

    private suspend fun submit(
        boardCode: String,
        mode: String,
        threadId: Long?,
        name: String?,
        email: String?,
        subject: String?,
        comment: String,
        password: String?,
        attachment: PostAttachment?,
    ): PostResult {
        val code = boardCode.trim().lowercase(Locale.US)
        if (code.isEmpty()) {
            cleanupSafely(attachment)
            return PostResult.Rejected("Board code is required.")
        }

        return try {
            var credentials = try {
                authProvider.credentialsFor(code)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                return PostResult.NetworkError(error.message ?: "Couldn't prepare posting credentials.")
            }

            var retryUsed = false
            while (true) {
                val result = executeRequest(
                    code = code,
                    mode = mode,
                    threadId = threadId,
                    name = name,
                    email = email,
                    subject = subject,
                    comment = comment,
                    password = password,
                    attachment = attachment,
                    credentials = credentials,
                )

                if (result is PostResult.CaptchaRequired && !retryUsed) {
                    retryUsed = true
                    val retryCredentials = try {
                        authProvider.onCaptchaRequired(code)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        null
                    }
                    if (retryCredentials != null) {
                        credentials = retryCredentials
                        continue
                    }
                }

                if (result is PostResult.AuthExpired) {
                    try {
                        authProvider.onAuthExpired(code)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        // Auth hook failures must not hide the server result.
                    }
                }

                return result
            }
            @Suppress("UNREACHABLE_CODE")
            PostResult.NetworkError("Posting failed.")
        } finally {
            cleanupSafely(attachment)
        }
    }

    private suspend fun executeRequest(
        code: String,
        mode: String,
        threadId: Long?,
        name: String?,
        email: String?,
        subject: String?,
        comment: String,
        password: String?,
        attachment: PostAttachment?,
        credentials: PostAuthCredentials,
    ): PostResult {
        val challengeFields: Map<String, RequestBody> = credentials.extraFields
            .filterValues { it.isNotBlank() }
            .mapValues { (_, value) -> value.toRequestBody(TEXT_PLAIN_MEDIA_TYPE) }

        val filePart = attachment?.let { prepared ->
            val mediaType = prepared.mimeType.toMediaTypeOrNull()
                ?: MediaMimeTypes.MIME_OCTET_STREAM.toMediaType()
            MultipartBody.Part.createFormData(
                "upfile",
                prepared.fileName,
                prepared.file.asRequestBody(mediaType),
            )
        }

        val response = try {
            api.post(
                board = code,
                mode = mode.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                resto = threadId?.toString()?.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                name = name?.takeIf { it.isNotBlank() }?.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                email = email?.takeIf { it.isNotBlank() }?.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                sub = subject?.takeIf { it.isNotBlank() }?.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                com = comment.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                pwd = password?.takeIf { it.isNotBlank() }?.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                upfile = filePart,
                challengeFields = challengeFields,
                cookie = credentials.cookieHeader?.takeIf { it.isNotBlank() },
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (io: IOException) {
            return PostResult.NetworkError(io.message ?: "Network error while posting.")
        } catch (error: Exception) {
            return PostResult.NetworkError(error.message ?: "Posting failed.")
        }

        val html = response.body()?.use { it.string() }
            ?: response.errorBody()?.use { it.string() }

        if (html.isNullOrBlank()) {
            if (!response.isSuccessful) {
                val status = "HTTP ${response.code()} ${response.message()}".trim()
                return PostResult.NetworkError(status)
            }
            return PostResult.NetworkError("Empty response from server.")
        }

        return PostResponseParser.parse(html, code)
    }

    private fun cleanupSafely(attachment: PostAttachment?) {
        if (attachment == null) return
        try {
            cleanupAttachment(attachment)
        } catch (_: Exception) {
            // Best-effort temp file cleanup; never mask the posting result.
        }
    }

    private companion object {
        val TEXT_PLAIN_MEDIA_TYPE = "text/plain; charset=utf-8".toMediaType()
    }
}
