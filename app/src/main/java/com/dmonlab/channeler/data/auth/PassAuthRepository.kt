package com.dmonlab.channeler.data.auth

import com.dmonlab.channeler.data.comment.HtmlEntities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Collections
import java.util.Locale

/** Explicit outcome of a 4chan Pass login attempt. */
sealed interface PassLoginResult {

    /**
     * Login succeeded and 4chan returned a `pass_id` session cookie. [toString] keeps
     * the cookie value out of logs.
     */
    data class Success(
        val cookieHeader: String,
        val expiresAt: Long,
    ) : PassLoginResult {
        override fun toString(): String =
            "Success(expiresAt=$expiresAt, cookieHeader=<redacted>)"
    }

    /** The supplied Pass token or PIN was rejected. */
    data object InvalidCredentials : PassLoginResult

    /** 4chan rate-limited or temporarily blocked login attempts. */
    data class RateLimited(val retryAfterSeconds: Long? = null) : PassLoginResult

    /** Transport failure or an unrecognized/incomplete response. */
    data class NetworkError(val message: String) : PassLoginResult
}

/**
 * Pure parser for the `POST https://sys.4chan.org/auth` response.
 *
 * Kept independent of OkHttp/Android so `Set-Cookie` extraction, invalid-credential
 * pages, missing cookies, and rate-limit responses can be unit tested on the JVM.
 */
object PassAuthResponseParser {

    const val PASS_ID_COOKIE_NAME = "pass_id"
    const val DEFAULT_SESSION_TTL_MILLIS: Long = 30L * 24 * 60 * 60 * 1000L

    private val scriptStyleRegex = Regex(
        """<(script|style)\b[^>]*>.*?</\1>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val commentRegex = Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)
    private val tagRegex = Regex("""<[^>]+>""")
    private val whitespaceRegex = Regex("""\s+""")

    private val invalidCredentialPhrases = listOf(
        "invalid token",
        "invalid pin",
        "invalid id",
        "invalid pass",
        "invalid credentials",
        "incorrect token",
        "incorrect pin",
        "incorrect",
        "wrong token",
        "wrong pin",
        "token or pin",
        "token and pin",
        "do not match",
        "does not match",
        "authentication failed",
        "login failed",
        "could not log you in",
        "unable to log you in",
    )

    private val rateLimitPhrases = listOf(
        "too many requests",
        "too many attempts",
        "too many login",
        "too many failed",
        "rate limit",
        "rate-limit",
        "ratelimit",
        "slow down",
        "try again later",
        "try again in",
        "flood",
    )

    fun parse(
        statusCode: Int,
        headers: List<Pair<String, String>>,
        body: String?,
        nowMillis: Long = System.currentTimeMillis(),
    ): PassLoginResult {
        val html = body.orEmpty()
        if (statusCode == 429 || isRateLimited(html)) {
            return PassLoginResult.RateLimited(
                retryAfterSeconds = parseRetryAfterSeconds(headers, nowMillis),
            )
        }
        if (isInvalidCredentials(html)) {
            return PassLoginResult.InvalidCredentials
        }
        if (statusCode !in 200..299 && statusCode !in 300..399) {
            return PassLoginResult.NetworkError(
                "4chan Pass login failed with HTTP $statusCode.",
            )
        }

        val cookie = extractPassIdCookie(headers, nowMillis)
            ?: return PassLoginResult.NetworkError(
                "Login response did not include a pass_id session cookie.",
            )
        return PassLoginResult.Success(
            cookieHeader = cookie.header,
            expiresAt = cookie.expiresAt,
        )
    }

    private data class ParsedCookie(
        val header: String,
        val expiresAt: Long,
    )

    private fun extractPassIdCookie(
        headers: List<Pair<String, String>>,
        nowMillis: Long,
    ): ParsedCookie? {
        for ((name, value) in headers) {
            if (!name.equals("Set-Cookie", ignoreCase = true)) continue
            parseSetCookie(value)?.let { cookie ->
                if (cookie.name.equals(PASS_ID_COOKIE_NAME, ignoreCase = true)) {
                    cookie.toParsedCookie(nowMillis)?.let { return it }
                }
            }
        }
        return null
    }

    private data class RawCookie(
        val name: String,
        val value: String,
        val maxAgeSeconds: Long?,
        val expiresAtMillis: Long?,
    ) {
        fun toParsedCookie(nowMillis: Long): ParsedCookie? {
            val cleanedValue = value.trim().trim('"')
            if (cleanedValue.isEmpty()) return null
            if (cleanedValue.equals("deleted", ignoreCase = true) || cleanedValue == "0") {
                return null
            }
            if (maxAgeSeconds != null && maxAgeSeconds <= 0L) return null

            val resolvedExpiry = when {
                maxAgeSeconds != null -> nowMillis + maxAgeSeconds * 1000L
                expiresAtMillis != null -> expiresAtMillis
                else -> nowMillis + DEFAULT_SESSION_TTL_MILLIS
            }
            if (resolvedExpiry <= nowMillis) return null
            return ParsedCookie(
                header = "$PASS_ID_COOKIE_NAME=$cleanedValue",
                expiresAt = resolvedExpiry,
            )
        }
    }

    private fun parseSetCookie(raw: String): RawCookie? {
        val parts = raw.split(';')
        val pair = parts.firstOrNull()?.trim().orEmpty()
        val separator = pair.indexOf('=')
        if (separator <= 0) return null

        val name = pair.substring(0, separator).trim()
        val value = pair.substring(separator + 1).trim()
        var maxAge: Long? = null
        var expiresAt: Long? = null

        parts.drop(1).forEach { part ->
            val attribute = part.trim()
            val eq = attribute.indexOf('=')
            if (eq <= 0) return@forEach
            val key = attribute.substring(0, eq).trim().lowercase(Locale.US)
            val attrValue = attribute.substring(eq + 1).trim()
            when (key) {
                "max-age" -> attrValue.toLongOrNull()?.let { maxAge = it }
                "expires" -> parseHttpDateMillis(attrValue)?.let { expiresAt = it }
            }
        }
        return RawCookie(
            name = name,
            value = value,
            maxAgeSeconds = maxAge,
            expiresAtMillis = expiresAt,
        )
    }

    private fun parseHttpDateMillis(value: String): Long? = runCatching {
        ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
            .toInstant()
            .toEpochMilli()
    }.getOrNull()

    private fun parseRetryAfterSeconds(
        headers: List<Pair<String, String>>,
        nowMillis: Long,
    ): Long? {
        val raw = headers.firstOrNull { (name, _) ->
            name.equals("Retry-After", ignoreCase = true)
        }?.second?.trim().orEmpty()
        if (raw.isEmpty()) return null
        raw.toLongOrNull()?.let { return it.coerceAtLeast(0L) }
        val retryAt = parseHttpDateMillis(raw) ?: return null
        return ((retryAt - nowMillis + 999L) / 1000L).coerceAtLeast(0L)
    }

    private fun isInvalidCredentials(html: String): Boolean {
        val text = htmlToText(html)
        return invalidCredentialPhrases.any { it in text }
    }

    private fun isRateLimited(html: String): Boolean {
        val text = htmlToText(html)
        return rateLimitPhrases.any { it in text }
    }

    private fun htmlToText(raw: String): String {
        val withoutScripts = scriptStyleRegex.replace(raw, " ")
        val withoutComments = commentRegex.replace(withoutScripts, " ")
        val withoutTags = tagRegex.replace(withoutComments, " ")
        return HtmlEntities.decode(withoutTags)
            .replace('\u00A0', ' ')
            .replace(whitespaceRegex, " ")
            .trim()
            .lowercase(Locale.US)
    }
}

/**
 * 4chan Pass login/logout client targeting `https://sys.4chan.org/auth`.
 *
 * Uses the dedicated posting OkHttp client (no cache) and persists only the returned
 * `pass_id` session cookie through [PassSessionStore]. Raw token/PIN values are sent
 * only in the request form body and are never stored or logged.
 */
class PassAuthRepository(
    private val client: OkHttpClient,
    private val sessionStore: PassSessionStore,
    private val authUrl: HttpUrl = DEFAULT_AUTH_URL,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    val authState: StateFlow<PassAuthState> = sessionStore.authState

    suspend fun login(token: String, pin: String): PassLoginResult =
        withContext(Dispatchers.IO) {
            val trimmedToken = token.trim()
            val trimmedPin = pin.trim()
            if (trimmedToken.isEmpty() || trimmedPin.isEmpty()) {
                return@withContext PassLoginResult.InvalidCredentials
            }

            if (!authUrl.isHttps) {
                return@withContext PassLoginResult.NetworkError("4chan Pass login requires HTTPS.")
            }

            val capturedRedirectCookies = Collections.synchronizedList(mutableListOf<String>())
            // Capture Set-Cookie headers from intermediate redirects on the expected HTTPS
            // auth origin only, and disallow cross-scheme (HTTPS -> HTTP) redirects.
            val authClient = client.newBuilder()
                .followSslRedirects(false)
                .addNetworkInterceptor { chain ->
                    val response = chain.proceed(chain.request())
                    if (isExpectedAuthOrigin(response.request.url)) {
                        response.headers("Set-Cookie").forEach(capturedRedirectCookies::add)
                    }
                    response
                }
                .build()

            val formBody = FormBody.Builder()
                .add("act", "do_login")
                .add("id", trimmedToken)
                .add("pin", trimmedPin)
                .build()
            val request = Request.Builder()
                .url(authUrl)
                .header("Referer", "https://www.4chan.org/pass")
                .post(formBody)
                .build()

            try {
                authClient.newCall(request).execute().use { response ->
                    val headers = buildList {
                        val trustedCookies = LinkedHashSet<String>()
                        val hops = ArrayDeque<okhttp3.Response>()
                        var cursor = response.priorResponse
                        while (cursor != null) {
                            hops.addFirst(cursor)
                            cursor = cursor.priorResponse
                        }
                        hops.forEach { hop ->
                            if (isExpectedAuthOrigin(hop.request.url)) {
                                trustedCookies.addAll(hop.headers("Set-Cookie"))
                            }
                        }
                        synchronized(capturedRedirectCookies) {
                            trustedCookies.addAll(capturedRedirectCookies)
                        }
                        val finalIsTrustedOrigin = isExpectedAuthOrigin(response.request.url)
                        if (finalIsTrustedOrigin) {
                            trustedCookies.addAll(response.headers("Set-Cookie"))
                        }
                        trustedCookies.forEach { add("Set-Cookie" to it) }
                        response.headers.forEach { (name, value) ->
                            if (!name.equals("Set-Cookie", ignoreCase = true)) {
                                add(name to value)
                            }
                        }
                    }
                    val body = response.body?.string()
                    val now = clock()
                    val result = PassAuthResponseParser.parse(
                        statusCode = response.code,
                        headers = headers,
                        body = body,
                        nowMillis = now,
                    )
                    if (result is PassLoginResult.Success) {
                        sessionStore.saveSession(
                            cookieHeader = result.cookieHeader,
                            expiresAt = result.expiresAt,
                            loggedInAt = now,
                            maskedStatus = DEFAULT_PASS_MASKED_STATUS,
                        )
                    }
                    result
                }
            } catch (_: IOException) {
                PassLoginResult.NetworkError("Could not reach 4chan Pass login.")
            }
        }

    internal fun isExpectedAuthOrigin(url: HttpUrl): Boolean =
        url.isHttps &&
            url.host.equals(authUrl.host, ignoreCase = true) &&
            url.port == authUrl.port

    suspend fun logout() {
        withContext(Dispatchers.IO) {
            sessionStore.clearSession()
        }
    }

    companion object {
        val DEFAULT_AUTH_URL: HttpUrl = "https://sys.4chan.org/auth".toHttpUrl()
    }
}
