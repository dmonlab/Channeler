package com.dmonlab.channeler.data.repository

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

/**
 * Seam for 4chan Pass cookie auth and captcha challenges.
 *
 * The posting repository only asks for [credentialsFor] and invokes the challenge
 * hooks when the server replies with captcha/expired-auth errors. A future task can
 * implement Pass login and the WebView captcha flow here without changing repository
 * code.
 */
interface PostAuthProvider {

    /** Returns credentials/challenge fields to attach to the current submission. */
    suspend fun credentialsFor(boardCode: String): PostAuthCredentials = PostAuthCredentials()

    /**
     * Called when the server requires a CAPTCHA. Return retry credentials (for
     * example after a WebView challenge completes), or null to surface the challenge
     * to the caller.
     */
    suspend fun onCaptchaRequired(boardCode: String): PostAuthCredentials? = null

    /** Called when the server reports the pass/session is expired or invalid. */
    suspend fun onAuthExpired(boardCode: String) {
        // No-op until Pass login is implemented.
    }
}

/** Default provider for anonymous posting with no Pass cookie or challenge fields. */
object NoPostAuthProvider : PostAuthProvider
