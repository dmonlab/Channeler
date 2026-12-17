package com.dmonlab.channeler.data.auth

import com.dmonlab.channeler.data.repository.PostAuthCredentials
import com.dmonlab.channeler.data.repository.PostAuthResolution
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridPostAuthProviderTest {

    private val startTime = 1_700_000_000_000L
    private var currentTime = startTime

    @Test
    fun activePassUsesCookieAndSkipsCaptchaToken() = runTest {
        val store = createStore()
        val provider = HybridPostAuthProvider(store)
        store.saveSession(
            cookieHeader = "pass_id=session-secret",
            expiresAt = startTime + 60_000L,
            loggedInAt = startTime,
        )

        val token = CaptchaToken(challenge = "challenge-secret", response = "response-secret")
        val expected = PostAuthCredentials(cookieHeader = "pass_id=session-secret")

        assertEquals(expected, provider.credentialsFor("g", token))
        assertEquals(
            PostAuthResolution.Ready(expected),
            provider.resolveCredentials("g", token),
        )
    }

    @Test
    fun signedOutWithCaptchaTokenAttachesChallengeAndResponseFields() = runTest {
        val store = createStore()
        val provider = HybridPostAuthProvider(store)
        val token = CaptchaToken(challenge = "challenge-secret", response = "response-secret")

        val expected = PostAuthCredentials(
            extraFields = mapOf(
                "t-challenge" to "challenge-secret",
                "t-response" to "response-secret",
            ),
        )

        assertEquals(PassAuthState.SignedOut, store.authState.value)
        assertEquals(expected, provider.credentialsFor("g", token))
        assertEquals(
            PostAuthResolution.Ready(expected),
            provider.resolveCredentials("g", token),
        )
    }

    @Test
    fun captchaTokenSessionCookieIsAttachedToPostingCredentials() = runTest {
        val store = createStore()
        val provider = HybridPostAuthProvider(store)
        val token = CaptchaToken(
            challenge = "challenge-secret",
            response = "response-secret",
            cookieHeader = "cf_clearance=clearance-secret",
        )

        val expected = PostAuthCredentials(
            cookieHeader = "cf_clearance=clearance-secret",
            extraFields = mapOf(
                "t-challenge" to "challenge-secret",
                "t-response" to "response-secret",
            ),
        )

        assertEquals(expected, provider.credentialsFor("g", token))
        assertEquals(
            PostAuthResolution.Ready(expected),
            provider.resolveCredentials("g", token),
        )
    }

    @Test
    fun expiredPassFallsBackToCaptchaToken() = runTest {
        val store = createStore()
        store.saveSession(
            cookieHeader = "pass_id=session-secret",
            expiresAt = startTime + 1_000L,
            loggedInAt = startTime,
        )
        currentTime += 5_000L
        assertNull(store.getSessionCookie())

        val provider = HybridPostAuthProvider(store)
        val token = CaptchaToken(challenge = "expired-challenge", response = "expired-response")

        val credentials = provider.credentialsFor("g", token)
        assertNull(credentials.cookieHeader)
        assertEquals(
            mapOf(
                "t-challenge" to "expired-challenge",
                "t-response" to "expired-response",
            ),
            credentials.extraFields,
        )
    }

    @Test
    fun preferringAnonymousPostingUsesCaptchaEvenWithActivePass() = runTest {
        val store = createStore()
        store.saveSession(
            cookieHeader = "pass_id=session-secret",
            expiresAt = startTime + 60_000L,
            loggedInAt = startTime,
        )
        val provider = HybridPostAuthProvider(store, preferPass = { false })
        val token = CaptchaToken(challenge = "challenge-secret", response = "response-secret")

        val credentials = provider.credentialsFor("g", token)
        assertNull(credentials.cookieHeader)
        assertEquals(
            mapOf(
                "t-challenge" to "challenge-secret",
                "t-response" to "response-secret",
            ),
            credentials.extraFields,
        )
    }

    @Test
    fun neitherPassNorCaptchaTokenRequiresCaptcha() = runTest {
        val store = createStore()
        val provider = HybridPostAuthProvider(store)

        assertEquals(PostAuthCredentials(), provider.credentialsFor("g"))
        assertEquals(
            PostAuthResolution.CaptchaRequired,
            provider.resolveCredentials("g", null),
        )
        assertEquals(
            PostAuthResolution.CaptchaRequired,
            provider.resolveCredentials(
                "g",
                CaptchaToken(challenge = " ", response = "response-secret"),
            ),
        )
    }

    @Test
    fun captchaSolverHookSuppliesRetryCredentialsAndCancelReturnsNull() = runTest {
        val store = createStore()
        val request = CaptchaRequest(boardCode = "g", threadId = 123L)
        val provider = HybridPostAuthProvider(
            sessionStore = store,
            captchaSolver = CaptchaSolver { received ->
                assertEquals(request, received)
                CaptchaToken(challenge = "solved-challenge", response = "solved-response")
            },
        )

        assertEquals(
            PostAuthCredentials(
                extraFields = mapOf(
                    "t-challenge" to "solved-challenge",
                    "t-response" to "solved-response",
                ),
            ),
            provider.onCaptchaRequired("g", 123L),
        )

        val cancellingProvider = HybridPostAuthProvider(
            sessionStore = store,
            captchaSolver = CaptchaSolver { null },
        )
        assertNull(cancellingProvider.onCaptchaRequired("g", 123L))
    }

    @Test
    fun captchaTokenToStringRedactsSecrets() {
        val token = CaptchaToken(
            challenge = "challenge-secret",
            response = "response-secret",
            cookieHeader = "cf_clearance=clearance-secret",
        )
        val rendered = token.toString()
        assertFalse(rendered.contains("challenge-secret"))
        assertFalse(rendered.contains("response-secret"))
        assertFalse(rendered.contains("clearance-secret"))
        assertTrue(rendered.contains("redacted"))
    }

    private fun createStore(): KeystorePassSessionStore {
        currentTime = startTime
        return KeystorePassSessionStore(
            store = InMemorySettingsKeyValueStore(),
            cipher = FakePassSessionCipher(),
            clock = { currentTime },
        )
    }
}
