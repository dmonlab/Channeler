package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.auth.CaptchaToken

/**
 * Auth/captcha material attached to a 4chan posting request.
 *
 * [cookieHeader] is sent verbatim as the HTTP `Cookie` header (for example a 4chan
 * Pass session cookie), and [extraFields] are added as multipart form fields (for
 * example WebView CAPTCHA challenge tokens). Secrets are only supplied at runtime by
 * an implementation; none are hardcoded here.
 */
data class PostAuthCredentials(
    val cookieHeader: String? = null,
    val extraFields: Map<String, String> = emptyMap(),
)

/** Result of resolving auth material for a posting attempt. */
sealed interface PostAuthResolution {
    data class Ready(val credentials: PostAuthCredentials) : PostAuthResolution
    data object CaptchaRequired : PostAuthResolution
}

/**
 * Seam for 4chan Pass cookie auth and captcha challenges.
 *
 * The posting repository asks for credentials/challenge material before sending a
 * request and invokes the challenge hooks when the server replies with captcha or
 * expired-auth errors.
 */
interface PostAuthProvider {

    /** Returns credentials/challenge fields to attach to the current submission. */
    suspend fun credentialsFor(
        boardCode: String,
        captchaToken: CaptchaToken? = null,
    ): PostAuthCredentials = PostAuthCredentials()

    /**
     * Resolves whether the submission can proceed or needs a captcha token first.
     *
     * The default implementation treats credentials as usable when they contain a
     * non-blank Pass cookie or a complete `t-challenge` / `t-response` pair.
     */
    suspend fun resolveCredentials(
        boardCode: String,
        captchaToken: CaptchaToken? = null,
    ): PostAuthResolution {
        val credentials = credentialsFor(boardCode, captchaToken)
        val hasCookie = !credentials.cookieHeader.isNullOrBlank()
        val hasCaptcha = !credentials.extraFields[CaptchaToken.FIELD_CHALLENGE].isNullOrBlank() &&
            !credentials.extraFields[CaptchaToken.FIELD_RESPONSE].isNullOrBlank()
        return if (hasCookie || hasCaptcha) {
            PostAuthResolution.Ready(credentials)
        } else {
            PostAuthResolution.CaptchaRequired
        }
    }

    /**
     * Called when the server requires a CAPTCHA. Return retry credentials (for
     * example after a WebView challenge completes), or null to surface the challenge
     * to the caller.
     */
    suspend fun onCaptchaRequired(
        boardCode: String,
        threadId: Long? = null,
    ): PostAuthCredentials? = null

    /** Called when the server reports the pass/session is expired or invalid. */
    suspend fun onAuthExpired(boardCode: String) {
        // No-op unless a provider owns stored auth state.
    }
}

/** Default provider for anonymous posting with no Pass cookie or challenge fields. */
object NoPostAuthProvider : PostAuthProvider
