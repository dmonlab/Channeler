package com.dmonlab.channeler.ui.post

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptchaNavigationPolicyTest {

    @Test
    fun allows4chanAndCloudflareChallengeHosts() {
        assertTrue(CaptchaNavigationPolicy.shouldAllow("https://sys.4chan.org/captcha?board=g"))
        assertTrue(CaptchaNavigationPolicy.shouldAllow("https://4chan.org/"))
        assertTrue(CaptchaNavigationPolicy.shouldAllow("https://challenges.cloudflare.com/turnstile/v0/api.js"))
        assertTrue(CaptchaNavigationPolicy.shouldAllow("https://EU.challenges.cloudflare.com/cdn-cgi/challenge-platform"))
    }

    @Test
    fun blocksPlaintextHttpEvenForAllowedHosts() {
        assertFalse(CaptchaNavigationPolicy.shouldAllow("http://sys.4chan.org/captcha?board=g"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("http://4chan.org/"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("http://challenges.cloudflare.com/turnstile/v0/api.js"))
    }

    @Test
    fun detectsCleartextHttpSubresources() {
        assertTrue(CaptchaNavigationPolicy.isCleartextHttp("http://s.4cdn.org/js/tcaptcha.min.js"))
        assertTrue(CaptchaNavigationPolicy.isCleartextHttp("HTTP://sys.4chan.org/captcha"))
        assertFalse(CaptchaNavigationPolicy.isCleartextHttp("https://s.4cdn.org/js/tcaptcha.min.js"))
        assertFalse(CaptchaNavigationPolicy.isCleartextHttp("about:blank"))
        assertFalse(CaptchaNavigationPolicy.isCleartextHttp(null))
        assertFalse(CaptchaNavigationPolicy.isCleartextHttp(""))
    }

    @Test
    fun allowsTurnstileAuxiliaryFrames() {
        assertTrue(CaptchaNavigationPolicy.shouldAllow("about:blank"))
        assertTrue(CaptchaNavigationPolicy.shouldAllow("about:srcdoc"))
    }

    @Test
    fun blocksExternalHostsAndUnsafeSchemes() {
        assertFalse(CaptchaNavigationPolicy.shouldAllow(null))
        assertFalse(CaptchaNavigationPolicy.shouldAllow(""))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("https://example.com/"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("https://4chan.org.evil.example/"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("https://evilchallenges.cloudflare.com/"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("javascript:alert(1)"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("file:///etc/hosts"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("intent://example.com"))
        assertFalse(CaptchaNavigationPolicy.shouldAllow("about:config"))
    }
}
