package com.dmonlab.channeler.ui.post

import com.dmonlab.channeler.data.auth.CaptchaRequest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptchaChallengePageTest {

    @Test
    fun buildsOfficialWidgetWrapperForReply() {
        val html = CaptchaChallengePage.build(
            request = CaptchaRequest(boardCode = "G", threadId = 110622721L),
            darkMode = true,
        )

        assertTrue(html.contains(CaptchaChallengePage.SCRIPT_URL))
        assertTrue(html.contains("id=\"t-root\""))
        assertFalse(html.contains("justify-content: center;\n                }\n                #wrapper-status"))
        assertTrue(html.contains("TCaptcha.init(root, \"g\", 110622721, null, false)"))
        assertTrue(html.contains("TCaptcha.onReloadClick"))
    }

    @Test
    fun buildsWrapperForNewThreadWithNullThreadId() {
        val html = CaptchaChallengePage.build(
            request = CaptchaRequest(boardCode = "g", threadId = null),
            darkMode = false,
        )

        assertTrue(html.contains("TCaptcha.init(root, \"g\", null, null, false)"))
        assertFalse(html.contains("thread_id"))
    }
}
