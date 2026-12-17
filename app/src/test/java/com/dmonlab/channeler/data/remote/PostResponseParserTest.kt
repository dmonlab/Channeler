package com.dmonlab.channeler.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PostResponseParserTest {

    @Test
    fun replySuccessFromThreadMarker() {
        val html = """
            <!DOCTYPE html>
            <html>
            <head><title>4chan - Redirecting</title></head>
            <body>
            <!-- thread:12345678,no:12345679 -->
            <p>Post successful. Redirecting...</p>
            </body>
            </html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.Success("g", 12345678L, 12345679L), result)
    }

    @Test
    fun replySuccessFromMetaRefreshWithPostAnchor() {
        val html = """
            <html><head>
            <meta http-equiv="Refresh" content="1; url=https://boards.4chan.org/g/thread/12345678#p12345679">
            </head><body>Redirecting&hellip;</body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.Success("g", 12345678L, 12345679L), result)
    }

    @Test
    fun newThreadSuccessFromMetaRefreshWithoutAnchor() {
        val html = """
            <html><head>
            <meta http-equiv="refresh" content="0;URL=/biz/thread/7654321">
            </head><body></body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html)

        assertEquals(PostResult.Success("biz", 7654321L, 7654321L), result)
    }

    @Test
    fun newThreadSuccessMarkerWithoutBoardFallsBackToMetaRefreshBoard() {
        val html = """
            <html><head>
            <meta http-equiv="Refresh" content="1; url=https://boards.4chan.org/v/thread/5550001">
            </head><body>
            <!-- thread:5550001,no:5550001 -->
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html)

        assertEquals(PostResult.Success("v", 5550001L, 5550001L), result)
    }

    @Test
    fun zeroPostIdInMarkerIsReportedAsUnknownNotAValidId() {
        val html = "<html><body><!-- thread:12345678,no:0 --></body></html>"
        val result = PostResponseParser.parse(html, "g")
        assertEquals(PostResult.Success("g", 12345678L, 0L), result)
    }

    @Test
    fun zeroThreadIdIsNotTreatedAsSuccess() {
        val html = "<html><body><!-- thread:0,no:0 --></body></html>"
        val result = PostResponseParser.parse(html, "g")
        assertTrue(result is PostResult.NetworkError)
    }

    @Test
    fun floodCooldownInSeconds() {
        val html = """
            <html><body>
            <span id="errmsg">Error: You must wait 45 seconds before posting again.</span>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.Cooldown(45L), result)
    }

    @Test
    fun floodCooldownInMinutes() {
        val html = """
            <html><body>
            <span id="errmsg">You cannot post another thread for 2 minutes.</span>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.Cooldown(120L), result)
    }

    @Test
    fun missingCaptchaInErrorMessage() {
        val html = """
            <html><body>
            <span id="errmsg">Error: You must solve a CAPTCHA to post.</span>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.CaptchaRequired, result)
    }

    @Test
    fun badCaptchaPageWithoutErrorMessage() {
        val html = """
            <html><body>
            <form method="post" action="/g/post">
              <div class="g-recaptcha" data-sitekey="example-site-key"></div>
              <input type="hidden" name="recaptcha_challenge_field" value="example">
            </form>
            <p>Please verify you are human.</p>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.CaptchaRequired, result)
    }

    @Test
    fun expiredFourChanPassReturnsAuthExpired() {
        val html = """
            <html><body>
            <span id="errmsg">Your 4chan Pass has expired. Please log in again.</span>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.AuthExpired, result)
    }

    @Test
    fun duplicateFileIsRejectedWithReason() {
        val html = """
            <html><body>
            <span id="errmsg">Error: This file has already been posted.</span>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertTrue(result is PostResult.Rejected)
        assertEquals(
            "Error: This file has already been posted.",
            (result as PostResult.Rejected).reason,
        )
    }

    @Test
    fun fileTooLargeIsRejectedWithReason() {
        val html = """
            <html><body>
            <span id="errmsg">Error: The file is too big. Maximum file size is 5 MB.</span>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertTrue(result is PostResult.Rejected)
        assertEquals(
            "Error: The file is too big. Maximum file size is 5 MB.",
            (result as PostResult.Rejected).reason,
        )
    }

    @Test
    fun bannedResponseReturnsBanned() {
        val html = """
            <html><body>
            <h1>You are banned from posting on this board.</h1>
            <p>Reason: repeated spam</p>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertEquals(PostResult.Banned, result)
    }

    @Test
    fun rejectedErrorDecodesEntitiesAndStripsNestedTags() {
        val html = """
            <html><body>
            <span id="errmsg">Error: Your post contains a <b>banned</b> word: &quot;spam&quot; &amp; more.</span>
            </body></html>
        """.trimIndent()

        val result = PostResponseParser.parse(html, "g")

        assertTrue(result is PostResult.Rejected)
        assertEquals(
            "Error: Your post contains a banned word: \"spam\" & more.",
            (result as PostResult.Rejected).reason,
        )
    }

    @Test
    fun malformedOrUnexpectedHtmlReturnsNetworkError() {
        val unexpected = PostResponseParser.parse("<html><body>Gateway timeout</body></html>", "g")
        val blank = PostResponseParser.parse("   ", "g")
        val unclosed = PostResponseParser.parse("<html><span id=\"errmsg\">broken", "g")

        assertTrue(unexpected is PostResult.NetworkError)
        assertTrue(blank is PostResult.NetworkError)
        assertTrue(unclosed is PostResult.NetworkError)
    }
}
