package com.dmonlab.channeler.data.remote

import com.dmonlab.channeler.data.comment.HtmlEntities
import java.util.Locale

/** Outcome of submitting a thread or reply to `sys.4chan.org/{board}/post`. */
sealed interface PostResult {

    /** Server accepted the post; IDs come from the response marker or meta refresh. */
    data class Success(
        val boardCode: String,
        val threadId: Long,
        val postId: Long,
    ) : PostResult

    /** A CAPTCHA (or WebView challenge) must be solved before retrying. */
    data object CaptchaRequired : PostResult

    /** The supplied 4chan Pass cookie is missing, invalid, or expired. */
    data object AuthExpired : PostResult

    /** Server-side flood/cooldown limit; retry after [secondsRemaining] seconds. */
    data class Cooldown(val secondsRemaining: Long) : PostResult

    /** The poster or IP is banned from the board. */
    data object Banned : PostResult

    /** Posting was rejected with a human-readable reason (for example duplicate file). */
    data class Rejected(val reason: String) : PostResult

    /** Transport failure, empty response, or malformed/unrecognized HTML. */
    data class NetworkError(val message: String) : PostResult
}

/**
 * Lightweight, dependency-free parser for 4chan's HTML response from
 * `sys.4chan.org/{board}/post`.
 *
 * Mirrors the style of `CommentParser`: plain Kotlin regex scanning without Jsoup or
 * Android dependencies. It recognizes:
 * - success markers `<!-- thread:X,no:Y -->` and `<meta http-equiv="refresh" ...>`
 * - generic rejections inside `<span id="errmsg">...</span>`
 * - captcha, expired 4chan Pass, ban, and flood/cooldown messages
 */
object PostResponseParser {

    private const val DEFAULT_COOLDOWN_SECONDS = 30L

    private val threadMarkerRegex = Regex(
        """<!--\s*thread\s*:\s*(\d+)\s*(?:,\s*no\s*:\s*(\d+))?\s*-->""",
        RegexOption.IGNORE_CASE,
    )

    private val metaTagRegex = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val contentAttrRegex = Regex(
        """content\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
        RegexOption.IGNORE_CASE,
    )
    private val urlInContentRegex = Regex(
        """url\s*=\s*['"]?([^'">\s]+)""",
        RegexOption.IGNORE_CASE,
    )
    private val threadPathRegex = Regex(
        """(?:^|[/=])([a-zA-Z0-9]+)/thread/(\d+)(?:[^#\s]*#(?:p|q)?(\d+))?""",
        RegexOption.IGNORE_CASE,
    )

    private val errmsgRegex = Regex(
        """<(span|div)\b[^>]*\bid\s*=\s*["']?errmsg["']?[^>]*>(.*?)</\1>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val scriptStyleRegex = Regex(
        """<(script|style)\b[^>]*>.*?</\1>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val commentRegex = Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)
    private val tagRegex = Regex("""<[^>]+>""")

    private val secondsRegex = Regex("""(\d+)\s*(?:seconds?|secs?)\b""")
    private val minutesRegex = Regex("""(\d+)\s*(?:minutes?|mins?)\b""")
    private val hoursRegex = Regex("""(\d+)\s*(?:hours?|hrs?)\b""")
    private val daysRegex = Regex("""(\d+)\s*days?\b""")

    private val authExpiredPhrases = listOf(
        "pass has expired",
        "pass is expired",
        "pass expired",
        "pass has been revoked",
        "pass is invalid",
        "pass is not valid",
        "invalid pass",
        "expired pass",
        "auth expired",
        "authentication expired",
        "session expired",
        "login expired",
    )

    private val bannedPhrases = listOf(
        "you are banned",
        "you're banned",
        "you have been banned",
        "you are currently banned",
        "banned from posting",
        "banned from this board",
        "ip is banned",
        "ip address is banned",
        "your ban",
        "banned for",
    )

    private val captchaPhrases = listOf(
        "must solve a captcha",
        "solve a captcha",
        "solve the captcha",
        "complete the captcha",
        "captcha required",
        "captcha verification",
        "verify you are human",
        "human verification",
        "recaptcha",
    )

    private val cooldownPhrases = listOf(
        "flood",
        "cooldown",
        "too fast",
        "too quickly",
        "must wait",
        "wait before posting",
        "before posting",
        "before posting again",
        "cannot post",
        "can't post",
        "cannot reply",
        "can't reply",
        "cannot create",
        "can't create",
        "posting limit",
        "rate limit",
        "try again in",
        "post again in",
        "post another",
    )

    /**
     * Parses a posting response body.
     *
     * [boardCode] is optional context from the request; when omitted, the board is
     * recovered from a meta-refresh URL when available.
     */
    fun parse(html: String?, boardCode: String? = null): PostResult {
        val raw = html?.trim().orEmpty()
        if (raw.isEmpty()) {
            return PostResult.NetworkError("Empty response from server.")
        }

        val fallbackBoard = boardCode?.trim()?.lowercase(Locale.US).orEmpty()
        val metaSuccess = parseMetaRefresh(raw, fallbackBoard)

        parseThreadMarker(raw, fallbackBoard, metaSuccess)?.let { return it }
        metaSuccess?.let { return it }

        val errmsg = extractErrmsg(raw)
        val visibleText = htmlToText(raw)
        val classificationText = errmsg ?: visibleText

        classifyFailure(
            text = classificationText,
            raw = raw,
            errmsg = errmsg,
        )?.let { return it }

        return PostResult.NetworkError(
            "4chan returned an unexpected response. A VPN, proxy, or network block may be interfering—turn it off or switch networks and try again.",
        )
    }

    private fun parseThreadMarker(
        raw: String,
        fallbackBoard: String,
        metaSuccess: PostResult.Success?,
    ): PostResult.Success? {
        val match = threadMarkerRegex.find(raw) ?: return null
        val threadId = match.groupValues[1].toLongOrNull()?.takeIf { it > 0L } ?: return null
        val rawPostId = match.groupValues[2].trim()
        val postId = if (rawPostId.isEmpty()) {
            threadId
        } else {
            rawPostId.toLongOrNull()?.takeIf { it > 0L } ?: 0L
        }
        val board = fallbackBoard.ifEmpty { metaSuccess?.boardCode.orEmpty() }
        return PostResult.Success(
            boardCode = board,
            threadId = threadId,
            postId = postId,
        )
    }

    private fun parseMetaRefresh(raw: String, fallbackBoard: String): PostResult.Success? {
        metaTagRegex.findAll(raw).forEach { match ->
            val tag = match.value
            if (!tag.contains("refresh", ignoreCase = true)) return@forEach

            val content = contentAttrRegex.find(tag)?.let { attr ->
                attr.groupValues.drop(1).firstOrNull { it.isNotEmpty() }.orEmpty()
            } ?: return@forEach
            if (content.isBlank()) return@forEach

            val url = urlInContentRegex.find(content)?.groupValues?.get(1)
                ?: content.substringAfter(';', "").trim().trim('\'', '"')
            if (url.isBlank()) return@forEach

            val threadMatch = threadPathRegex.find(url) ?: return@forEach
            val urlBoard = threadMatch.groupValues[1].lowercase(Locale.US)
            val threadId = threadMatch.groupValues[2].toLongOrNull()
                ?.takeIf { it > 0L } ?: return@forEach
            val rawPostId = threadMatch.groupValues[3]
            val postId = if (rawPostId.isBlank()) {
                threadId
            } else {
                rawPostId.toLongOrNull()?.takeIf { it > 0L } ?: 0L
            }
            val board = urlBoard.ifEmpty { fallbackBoard }
            return PostResult.Success(
                boardCode = board,
                threadId = threadId,
                postId = postId,
            )
        }
        return null
    }

    private fun extractErrmsg(raw: String): String? {
        val match = errmsgRegex.find(raw) ?: return null
        val inner = match.groupValues[2]
        val cleaned = normalizeText(stripMarkup(inner))
        return cleaned.takeIf { it.isNotEmpty() }
    }

    private fun classifyFailure(
        text: String,
        raw: String,
        errmsg: String?,
    ): PostResult? {
        val normalized = normalizeText(text)
        val lower = normalized.lowercase(Locale.US)

        if (isAuthExpired(lower)) {
            return PostResult.AuthExpired
        }
        if (isBanned(lower)) {
            return PostResult.Banned
        }
        if (isCaptcha(lower) || (errmsg == null && hasCaptchaMarkup(raw))) {
            return PostResult.CaptchaRequired
        }
        if (isCooldown(lower)) {
            return PostResult.Cooldown(
                secondsRemaining = extractCooldownSeconds(lower) ?: DEFAULT_COOLDOWN_SECONDS,
            )
        }
        if (errmsg != null && errmsg.isNotBlank()) {
            return PostResult.Rejected(errmsg)
        }
        return null
    }

    private fun isAuthExpired(lower: String): Boolean =
        authExpiredPhrases.any { phrase -> phrase in lower }

    private fun isBanned(lower: String): Boolean =
        bannedPhrases.any { phrase -> phrase in lower }

    private fun isCaptcha(lower: String): Boolean =
        captchaPhrases.any { phrase -> phrase in lower }

    private fun hasCaptchaMarkup(raw: String): Boolean {
        val lower = raw.lowercase(Locale.US)
        return "g-recaptcha" in lower ||
            "recaptcha_challenge_field" in lower ||
            "recaptcha_response_field" in lower ||
            "name=\"captcha" in lower ||
            "name='captcha" in lower ||
            "id=\"captcha" in lower ||
            "class=\"captcha" in lower
    }

    private fun isCooldown(lower: String): Boolean =
        cooldownPhrases.any { phrase -> phrase in lower }

    private fun extractCooldownSeconds(lower: String): Long? {
        var total = 0L
        var matched = false

        secondsRegex.find(lower)?.groupValues?.get(1)?.toLongOrNull()?.let {
            total += it
            matched = true
        }
        minutesRegex.find(lower)?.groupValues?.get(1)?.toLongOrNull()?.let {
            total += it * 60L
            matched = true
        }
        hoursRegex.find(lower)?.groupValues?.get(1)?.toLongOrNull()?.let {
            total += it * 3_600L
            matched = true
        }
        daysRegex.find(lower)?.groupValues?.get(1)?.toLongOrNull()?.let {
            total += it * 86_400L
            matched = true
        }

        return if (matched) total.coerceAtLeast(1L) else null
    }

    private fun htmlToText(raw: String): String {
        val withoutScripts = scriptStyleRegex.replace(raw, " ")
        val withoutComments = commentRegex.replace(withoutScripts, " ")
        return normalizeText(stripMarkup(withoutComments))
    }

    private fun stripMarkup(html: String): String =
        tagRegex.replace(html, " ")

    private fun normalizeText(input: String): String =
        HtmlEntities.decode(input)
            .replace('\u00A0', ' ')
            .replace(whitespaceRegex, " ")
            .trim()

    private val whitespaceRegex = Regex("""\s+""")
}
