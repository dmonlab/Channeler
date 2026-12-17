package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.auth.CaptchaToken
import com.dmonlab.channeler.data.remote.PostResult
import java.io.File

/** A prepared temporary attachment ready for multipart upload. */
data class PostAttachment(
    val file: File,
    val mimeType: String,
    val fileName: String = file.name,
)

/** A new thread submission (4chan `mode=new`). */
data class NewThreadRequest(
    val boardCode: String,
    val comment: String = "",
    val subject: String? = null,
    val name: String? = null,
    val email: String? = null,
    val password: String? = null,
    val attachment: PostAttachment? = null,
    val captchaToken: CaptchaToken? = null,
)

/** A reply to an existing thread (4chan `mode=reply` with `resto=threadId`). */
data class ReplyRequest(
    val boardCode: String,
    val threadId: Long,
    val comment: String = "",
    val name: String? = null,
    val email: String? = null,
    val subject: String? = null,
    val password: String? = null,
    val attachment: PostAttachment? = null,
    val captchaToken: CaptchaToken? = null,
)

/**
 * Source of new threads and replies.
 *
 * Implementations accept text-only posts as well as an optional prepared media
 * attachment. Authentication and CAPTCHA challenge details are abstracted behind
 * [PostAuthProvider].
 */
interface PostRepository {

    suspend fun submitThread(request: NewThreadRequest): PostResult

    suspend fun submitReply(request: ReplyRequest): PostResult
}
