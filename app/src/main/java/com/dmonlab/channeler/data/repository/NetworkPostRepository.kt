package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.auth.CaptchaToken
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
import java.security.SecureRandom
import java.util.Base64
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
                // 4chan's current web form uses mode=regist for both new threads and
                // replies; resto (threadId) distinguishes a reply from a new thread.
                mode = "regist",
                threadId = null,
                name = request.name,
                email = request.email,
                subject = request.subject,
                comment = request.comment,
                password = request.password,
                attachment = request.attachment,
                captchaToken = request.captchaToken,
            )
        }

    override suspend fun submitReply(request: ReplyRequest): PostResult =
        withContext(Dispatchers.IO) {
            submit(
                boardCode = request.boardCode,
                mode = "regist",
                threadId = request.threadId,
                name = request.name,
                email = request.email,
                subject = request.subject,
                comment = request.comment,
                password = request.password,
                attachment = request.attachment,
                captchaToken = request.captchaToken,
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
        captchaToken: CaptchaToken?,
    ): PostResult {
        val code = boardCode.trim().lowercase(Locale.US)
        if (code.isEmpty()) {
            cleanupSafely(attachment)
            return PostResult.Rejected("Board code is required.")
        }

        return try {
            var retryUsed = false
            val credentials = try {
                when (val resolution = authProvider.resolveCredentials(code, captchaToken)) {
                    is PostAuthResolution.Ready -> resolution.credentials
                    PostAuthResolution.CaptchaRequired -> {
                        val solved = requestCaptchaCredentials(code, threadId)
                            ?: return PostResult.CaptchaRequired
                        retryUsed = true
                        solved
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                return PostResult.NetworkError(error.message ?: "Couldn't prepare posting credentials.")
            }

            var currentCredentials = credentials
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
                    credentials = currentCredentials,
                )

                if (result is PostResult.CaptchaRequired && !retryUsed) {
                    retryUsed = true
                    val retryCredentials = requestCaptchaCredentials(code, threadId)
                    if (retryCredentials != null) {
                        currentCredentials = retryCredentials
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

    private suspend fun requestCaptchaCredentials(
        boardCode: String,
        threadId: Long?,
    ): PostAuthCredentials? = try {
        authProvider.onCaptchaRequired(boardCode, threadId)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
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

        val effectivePassword = password?.takeIf { it.isNotBlank() } ?: generatePassword()

        val filePart = attachment?.let { prepared ->
            val mediaType = prepared.mimeType.toMediaTypeOrNull()
                ?: MediaMimeTypes.MIME_OCTET_STREAM.toMediaType()
            MultipartBody.Part.createFormData(
                "upfile",
                prepared.fileName,
                prepared.file.asRequestBody(mediaType),
            )
        }

        val referer = if (threadId != null) {
            "https://boards.4chan.org/$code/thread/$threadId"
        } else {
            "https://boards.4chan.org/$code/"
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
                pwd = effectivePassword.toRequestBody(TEXT_PLAIN_MEDIA_TYPE),
                upfile = filePart,
                challengeFields = challengeFields,
                cookie = credentials.cookieHeader?.takeIf { it.isNotBlank() },
                referer = referer,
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
                return PostResult.NetworkError(httpFailureMessage(response.code(), response.message()))
            }
            return PostResult.NetworkError("Empty response from server.")
        }

        return PostResponseParser.parse(html, code)
    }

    private fun httpFailureMessage(code: Int, message: String): String = when (code) {
        403, 503 -> "4chan blocked the request (HTTP $code). If you're using a VPN or proxy, try disabling it or switching networks."
        else -> "4chan rejected the request (HTTP $code ${message.trim()}). Try again in a moment."
    }

    private fun cleanupSafely(attachment: PostAttachment?) {
        if (attachment == null) return
        try {
            cleanupAttachment(attachment)
        } catch (_: Exception) {
            // Best-effort temp file cleanup; never mask the posting result.
        }
    }

    private fun generatePassword(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private companion object {
        val TEXT_PLAIN_MEDIA_TYPE = "text/plain; charset=utf-8".toMediaType()
        val secureRandom = SecureRandom()
    }
}
