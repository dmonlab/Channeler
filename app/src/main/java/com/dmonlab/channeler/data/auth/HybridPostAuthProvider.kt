package com.dmonlab.channeler.data.auth

import com.dmonlab.channeler.data.repository.PostAuthCredentials
import com.dmonlab.channeler.data.repository.PostAuthProvider
import com.dmonlab.channeler.data.repository.PostAuthResolution

/**
 * Dual-mode [PostAuthProvider] supporting both 4chan Pass and anonymous captcha posting.
 *
 * When Pass is preferred and [PassSessionStore] holds an active session, the stored
 * `pass_id` cookie is attached and any supplied captcha token is ignored. If the user is
 * signed out, has an expired session, or prefers posting without Pass, a valid
 * [CaptchaToken] is converted into the `t-challenge` / `t-response` form fields. With
 * neither available, [resolveCredentials] reports [PostAuthResolution.CaptchaRequired].
 */
class HybridPostAuthProvider(
    private val sessionStore: PassSessionStore,
    private val preferPass: () -> Boolean = { true },
    private val captchaSolver: CaptchaSolver? = null,
) : PostAuthProvider {

    override suspend fun credentialsFor(
        boardCode: String,
        captchaToken: CaptchaToken?,
    ): PostAuthCredentials {
        activePassCookie()?.let { cookie ->
            if (preferPass()) {
                return PostAuthCredentials(cookieHeader = cookie)
            }
        }

        val token = captchaToken?.takeIf { it.isValid() } ?: return PostAuthCredentials()
        return token.toCredentials()
    }

    override suspend fun resolveCredentials(
        boardCode: String,
        captchaToken: CaptchaToken?,
    ): PostAuthResolution {
        activePassCookie()?.let { cookie ->
            if (preferPass()) {
                return PostAuthResolution.Ready(PostAuthCredentials(cookieHeader = cookie))
            }
        }

        val token = captchaToken?.takeIf { it.isValid() }
            ?: return PostAuthResolution.CaptchaRequired
        return PostAuthResolution.Ready(token.toCredentials())
    }

    override suspend fun onCaptchaRequired(
        boardCode: String,
        threadId: Long?,
    ): PostAuthCredentials? {
        val solver = captchaSolver ?: return null
        val token = solver.solve(CaptchaRequest(boardCode, threadId))
            ?.takeIf { it.isValid() }
            ?: return null
        return PostAuthCredentials(extraFields = token.toFormFields())
    }

    override suspend fun onAuthExpired(boardCode: String) {
        sessionStore.clearSession()
    }

    private fun activePassCookie(): String? {
        if (sessionStore.authState.value !is PassAuthState.Active) return null
        return sessionStore.getSessionCookie()?.takeIf { it.isNotBlank() }
    }

    private fun CaptchaToken.toCredentials(): PostAuthCredentials = PostAuthCredentials(
        cookieHeader = cookieHeader?.takeIf { it.isNotBlank() },
        extraFields = toFormFields(),
    )
}

internal fun CaptchaToken.toFormFields(): Map<String, String> = mapOf(
    CaptchaToken.FIELD_CHALLENGE to challenge,
    CaptchaToken.FIELD_RESPONSE to response,
)
