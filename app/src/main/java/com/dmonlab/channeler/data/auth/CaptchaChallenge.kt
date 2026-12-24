package com.dmonlab.channeler.data.auth

/**
 * A solved 4chan captcha challenge.
 *
 * These values are submitted as the `t-challenge` and `t-response` multipart form fields.
 * [toString] redacts both values so accidental logging cannot leak them.
 */
data class CaptchaToken(
    val challenge: String,
    val response: String,
    /** Session cookies collected by the captcha WebView (for example Cloudflare clearance). */
    val cookieHeader: String? = null,
) {
    fun isValid(): Boolean = challenge.isNotBlank() && response.isNotBlank()

    override fun toString(): String =
        "CaptchaToken(challenge=<redacted>, response=<redacted>, cookieHeader=<redacted>)"

    companion object {
        const val FIELD_CHALLENGE = "t-challenge"
        const val FIELD_RESPONSE = "t-response"
    }
}

/**
 * Identifies the captcha challenge to solve. A null [threadId] means the token will be
 * used for a new thread; otherwise it targets a reply to that thread.
 */
data class CaptchaRequest(
    val boardCode: String,
    val threadId: Long? = null,
    /** Identifies an app-owned image batch whose captcha is grouped in the activity sheet. */
    val sourceKey: String? = null,
)

/**
 * Contract for obtaining a captcha token from the user.
 *
 * Implementations may show the in-app [com.dmonlab.channeler.ui.post.CaptchaDialog] or
 * any other challenge UI. Returning null means the user cancelled.
 */
fun interface CaptchaSolver {
    suspend fun solve(request: CaptchaRequest): CaptchaToken?
}
