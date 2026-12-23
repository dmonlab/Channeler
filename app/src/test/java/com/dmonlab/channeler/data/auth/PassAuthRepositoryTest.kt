package com.dmonlab.channeler.data.auth

import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassAuthRepositoryTest {

    private val now = 1_700_000_000_000L

    @Test
    fun loginPostsIdPinAndActThenPersistsOnlySessionCookie() = runTest {
        var capturedRequest: Request? = null
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                capturedRequest = request
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header(
                        "Set-Cookie",
                        "pass_id=cookie-secret; Max-Age=3600; Path=/; Secure; HttpOnly",
                    )
                    .body(
                        "<html><body>You are now logged in.</body></html>"
                            .toResponseBody("text/html".toMediaType()),
                    )
                    .build()
            }
            .build()
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { now })
        val repository = PassAuthRepository(
            client = client,
            sessionStore = store,
            clock = { now },
        )

        val result = repository.login("TOKEN-1234", "9876")

        assertTrue(result is PassLoginResult.Success)
        result as PassLoginResult.Success
        assertEquals("pass_id=cookie-secret", result.cookieHeader)
        assertEquals(now + 3_600_000L, result.expiresAt)
        assertEquals(PassAuthState.Active(now + 3_600_000L), repository.authState.value)
        assertEquals("pass_id=cookie-secret", store.getSessionCookie())

        val request = requireNotNull(capturedRequest)
        assertEquals("POST", request.method)
        assertEquals("https://sys.4chan.org/auth", request.url.toString())
        val form = Buffer().also { buffer -> request.body?.writeTo(buffer) }.readUtf8()
        assertTrue(form.contains("act=do_login"))
        assertTrue(form.contains("id=TOKEN-1234"))
        assertTrue(form.contains("pin=9876"))

        // Raw token/PIN and cookie are never written to storage in plaintext.
        assertTrue(keyValue.values.isNotEmpty())
        keyValue.values.values.forEach { stored ->
            assertFalse(stored.contains("TOKEN-1234"))
            assertFalse(stored.contains("9876"))
            assertFalse(stored.contains("cookie-secret"))
        }

        repository.logout()
        assertEquals(PassAuthState.SignedOut, repository.authState.value)
        assertFalse(keyValue.values.isNotEmpty())
    }

    @Test
    fun invalidCredentialsResponseDoesNotPersistSession() = runTest {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(
                        "<html><body>Invalid token or PIN.</body></html>"
                            .toResponseBody("text/html".toMediaType()),
                    )
                    .build()
            }
            .build()
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { now })
        val repository = PassAuthRepository(client, store, clock = { now })

        val result = repository.login("bad-token", "0000")

        assertEquals(PassLoginResult.InvalidCredentials, result)
        assertEquals(PassAuthState.SignedOut, repository.authState.value)
        assertTrue(keyValue.values.isEmpty())
    }

    @Test
    fun rejectsCookieFromUnexpectedRedirectHost() = runTest {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val prior = Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(302)
                    .message("Found")
                    .header("Location", "https://evil.example/auth")
                    .build()
                val redirectedRequest = Request.Builder()
                    .url("https://evil.example/auth")
                    .build()
                Response.Builder()
                    .request(redirectedRequest)
                    .priorResponse(prior)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header(
                        "Set-Cookie",
                        "pass_id=attacker-cookie; Max-Age=3600; Path=/; Secure; HttpOnly",
                    )
                    .body("<html><body>OK</body></html>".toResponseBody("text/html".toMediaType()))
                    .build()
            }
            .build()
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { now })
        val repository = PassAuthRepository(client, store, clock = { now })

        val result = repository.login("TOKEN-1234", "9876")

        assertTrue(result is PassLoginResult.NetworkError)
        assertEquals(PassAuthState.SignedOut, repository.authState.value)
        assertTrue(keyValue.values.isEmpty())
    }

    @Test
    fun rejectsCookieFromPlaintextHttpRedirectOrigin() = runTest {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val prior = Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(302)
                    .message("Found")
                    .header("Location", "http://sys.4chan.org/auth")
                    .build()
                val downgradedRequest = Request.Builder()
                    .url("http://sys.4chan.org/auth")
                    .build()
                Response.Builder()
                    .request(downgradedRequest)
                    .priorResponse(prior)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header(
                        "Set-Cookie",
                        "pass_id=downgraded-cookie; Max-Age=3600; Path=/",
                    )
                    .body("<html><body>OK</body></html>".toResponseBody("text/html".toMediaType()))
                    .build()
            }
            .build()
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { now })
        val repository = PassAuthRepository(client, store, clock = { now })

        val result = repository.login("TOKEN-1234", "9876")

        assertTrue(result is PassLoginResult.NetworkError)
        assertEquals(PassAuthState.SignedOut, repository.authState.value)
        assertTrue(keyValue.values.isEmpty())
    }

    @Test
    fun acceptsCookieFromExpectedHttpsAuthOriginBeforeRedirectToDifferentHost() = runTest {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val prior = Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(302)
                    .message("Found")
                    .header(
                        "Set-Cookie",
                        "pass_id=trusted-cookie; Max-Age=3600; Path=/; Secure; HttpOnly",
                    )
                    .header("Location", "https://www.4chan.org/pass")
                    .build()
                val landingRequest = Request.Builder()
                    .url("https://www.4chan.org/pass")
                    .build()
                Response.Builder()
                    .request(landingRequest)
                    .priorResponse(prior)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header(
                        "Set-Cookie",
                        "pass_id=ignored-cookie; Max-Age=3600; Path=/; Secure; HttpOnly",
                    )
                    .body("<html><body>Logged in</body></html>".toResponseBody("text/html".toMediaType()))
                    .build()
            }
            .build()
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { now })
        val repository = PassAuthRepository(client, store, clock = { now })

        val result = repository.login("TOKEN-1234", "9876")

        assertTrue(result is PassLoginResult.Success)
        result as PassLoginResult.Success
        assertEquals("pass_id=trusted-cookie", result.cookieHeader)
        assertEquals("pass_id=trusted-cookie", store.getSessionCookie())
    }

    @Test
    fun rejectsNonHttpsAuthEndpoint() = runTest {
        var executed = false
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                executed = true
                chain.proceed(chain.request())
            }
            .build()
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { now })
        val repository = PassAuthRepository(
            client = client,
            sessionStore = store,
            authUrl = "http://sys.4chan.org/auth".toHttpUrl(),
            clock = { now },
        )

        val result = repository.login("TOKEN-1234", "9876")

        assertTrue(result is PassLoginResult.NetworkError)
        assertFalse(executed)
        assertEquals(PassAuthState.SignedOut, repository.authState.value)
    }
}
