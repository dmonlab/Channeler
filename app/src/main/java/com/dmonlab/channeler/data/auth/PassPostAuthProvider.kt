package com.dmonlab.channeler.data.auth

import com.dmonlab.channeler.data.repository.PostAuthCredentials
import com.dmonlab.channeler.data.repository.PostAuthProvider

/**
 * [PostAuthProvider] backed by the encrypted 4chan Pass session store.
 *
 * Attaches the active `pass_id` cookie header to posting requests and clears the stored
 * session when 4chan reports that Pass authentication has expired. CAPTCHA challenges
 * remain intentionally unimplemented in this step.
 */
class PassPostAuthProvider(
    private val sessionStore: PassSessionStore,
) : PostAuthProvider {

    override suspend fun credentialsFor(
        boardCode: String,
        captchaToken: CaptchaToken?,
    ): PostAuthCredentials {
        val cookieHeader = sessionStore.getSessionCookie()?.takeIf { it.isNotBlank() }
            ?: return PostAuthCredentials()
        return PostAuthCredentials(cookieHeader = cookieHeader)
    }

    override suspend fun onAuthExpired(boardCode: String) {
        sessionStore.clearSession()
    }
}
