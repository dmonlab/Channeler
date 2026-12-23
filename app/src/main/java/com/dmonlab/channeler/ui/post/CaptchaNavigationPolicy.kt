package com.dmonlab.channeler.ui.post

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/**
 * Main-frame navigation allowlist for the captcha WebView.
 *
 * Cloudflare Turnstile runs inside `challenges.cloudflare.com` and uses `about:blank` /
 * `about:srcdoc` auxiliary frames. Blocking those navigations breaks the challenge right
 * after the checkbox succeeds, leaving a blank page.
 */
object CaptchaNavigationPolicy {

    private val allowedHosts = listOf(
        "4chan.org",
        "challenges.cloudflare.com",
    )

    fun shouldAllow(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val uri = try {
            URI(raw)
        } catch (_: URISyntaxException) {
            return false
        }
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
        if (scheme == "about") {
            val target = uri.schemeSpecificPart?.lowercase(Locale.US) ?: return false
            return target == "blank" || target == "srcdoc"
        }
        if (scheme != "https") return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return allowedHosts.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }

    fun isCleartextHttp(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val uri = try {
            URI(raw)
        } catch (_: URISyntaxException) {
            return false
        }
        return uri.scheme?.equals("http", ignoreCase = true) == true
    }
}
