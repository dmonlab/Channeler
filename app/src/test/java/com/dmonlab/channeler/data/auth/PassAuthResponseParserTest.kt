package com.dmonlab.channeler.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassAuthResponseParserTest {

    private val now = 1_700_000_000_000L

    @Test
    fun parsesPassIdCookieWithMaxAge() {
        val result = PassAuthResponseParser.parse(
            statusCode = 200,
            headers = listOf(
                "Set-Cookie" to
                    "pass_id=abc123; Max-Age=3600; Path=/; Domain=.4chan.org; Secure; HttpOnly",
            ),
            body = "<html><body>You are now logged in.</body></html>",
            nowMillis = now,
        )

        assertTrue(result is PassLoginResult.Success)
        result as PassLoginResult.Success
        assertEquals("pass_id=abc123", result.cookieHeader)
        assertEquals(now + 3_600_000L, result.expiresAt)
    }

    @Test
    fun parsesPassIdCookieExpiresAttributeWhenMaxAgeAbsent() {
        val result = PassAuthResponseParser.parse(
            statusCode = 200,
            headers = listOf(
                "set-cookie" to
                    "pass_id=expiry-cookie; Expires=Wed, 15 Nov 2023 22:13:20 GMT; Path=/",
            ),
            body = "Logged in",
            nowMillis = 1_700_000_000_000L,
        )

        assertTrue(result is PassLoginResult.Success)
        result as PassLoginResult.Success
        assertEquals("pass_id=expiry-cookie", result.cookieHeader)
        assertEquals(1_700_086_400_000L, result.expiresAt)
    }

    @Test
    fun ignoresCandidateCookiesAndSelectsPassId() {
        val result = PassAuthResponseParser.parse(
            statusCode = 200,
            headers = listOf(
                "Set-Cookie" to "sessionid=other; Path=/",
                "Set-Cookie" to "pass_id=the-real-cookie; Max-Age=60; Path=/",
            ),
            body = "ok",
            nowMillis = now,
        )

        assertTrue(result is PassLoginResult.Success)
        assertEquals("pass_id=the-real-cookie", (result as PassLoginResult.Success).cookieHeader)
    }

    @Test
    fun invalidTokenOrPinHtmlReturnsInvalidCredentials() {
        val result = PassAuthResponseParser.parse(
            statusCode = 200,
            headers = emptyList(),
            body = """
                <html><body>
                  <div class="error">Invalid token or PIN.</div>
                  <form action="/auth"></form>
                </body></html>
            """.trimIndent(),
            nowMillis = now,
        )

        assertEquals(PassLoginResult.InvalidCredentials, result)
    }

    @Test
    fun missingPassIdCookieReturnsNetworkError() {
        val result = PassAuthResponseParser.parse(
            statusCode = 200,
            headers = listOf("Set-Cookie" to "pass_id=deleted; Max-Age=0; Path=/"),
            body = "<html><body>Unexpected page</body></html>",
            nowMillis = now,
        )

        assertTrue(result is PassLoginResult.NetworkError)
        assertTrue((result as PassLoginResult.NetworkError).message.contains("pass_id"))
    }

    @Test
    fun rateLimitStatusAndRetryAfterReturnRateLimited() {
        val result = PassAuthResponseParser.parse(
            statusCode = 429,
            headers = listOf("Retry-After" to "120"),
            body = "Too Many Requests",
            nowMillis = now,
        )

        assertEquals(PassLoginResult.RateLimited(retryAfterSeconds = 120L), result)
    }

    @Test
    fun rateLimitHtmlReturnsRateLimited() {
        val result = PassAuthResponseParser.parse(
            statusCode = 200,
            headers = emptyList(),
            body = "<html><body>You have made too many login attempts. Try again later.</body></html>",
            nowMillis = now,
        )

        assertTrue(result is PassLoginResult.RateLimited)
        assertNull((result as PassLoginResult.RateLimited).retryAfterSeconds)
    }
}
