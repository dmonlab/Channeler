package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.remote.FourChanPostApi
import com.dmonlab.channeler.data.remote.PostResult
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class NetworkPostRepositoryTest {

    private val authProvider = object : PostAuthProvider {
        override suspend fun credentialsFor(
            boardCode: String,
            captchaToken: com.dmonlab.channeler.data.auth.CaptchaToken?,
        ): PostAuthCredentials = PostAuthCredentials(
            extraFields = mapOf(
                "t-challenge" to "challenge",
                "t-response" to "response",
            ),
        )
    }

    @Test
    fun replyUsesRegistModeRestoRandomPasswordAndThreadReferer() = runTest {
        val api = CapturingPostApi()
        val repository = NetworkPostRepository(api = api, authProvider = authProvider)

        val result = repository.submitReply(
            ReplyRequest(
                boardCode = "G",
                threadId = 123L,
                comment = "hello",
            ),
        )

        assertEquals(PostResult.Success("g", 123L, 456L), result)
        assertEquals("regist", api.mode)
        assertEquals("123", api.resto)
        assertNotNull(api.password)
        assertTrue(api.password!!.isNotBlank())
        assertEquals("https://boards.4chan.org/g/thread/123", api.referer)
        assertNull(api.cookie)
    }

    @Test
    fun newThreadUsesRegistModeWithoutRestoAndBoardReferer() = runTest {
        val api = CapturingPostApi(successHtml = "<html><!-- thread:555,no:555 --></html>")
        val repository = NetworkPostRepository(api = api, authProvider = authProvider)

        val result = repository.submitThread(
            NewThreadRequest(
                boardCode = "g",
                subject = "New thread",
                comment = "opening",
            ),
        )

        assertEquals(PostResult.Success("g", 555L, 555L), result)
        assertEquals("regist", api.mode)
        assertNull(api.resto)
        assertNotNull(api.password)
        assertTrue(api.password!!.isNotBlank())
        assertEquals("https://boards.4chan.org/g/", api.referer)
    }

    private class CapturingPostApi(
        private val successHtml: String = "<html><!-- thread:123,no:456 --></html>",
    ) : FourChanPostApi {
        var mode: String? = null
        var resto: String? = null
        var password: String? = null
        var referer: String? = null
        var cookie: String? = null

        override suspend fun post(
            board: String,
            mode: RequestBody?,
            resto: RequestBody?,
            name: RequestBody?,
            email: RequestBody?,
            sub: RequestBody?,
            com: RequestBody?,
            pwd: RequestBody?,
            upfile: MultipartBody.Part?,
            challengeFields: Map<String, RequestBody>,
            cookie: String?,
            referer: String?,
        ): Response<ResponseBody> {
            this.mode = mode?.utf8()
            this.resto = resto?.utf8()
            this.password = pwd?.utf8()
            this.cookie = cookie
            this.referer = referer
            return Response.success(
                successHtml.toResponseBody("text/html".toMediaType()),
            )
        }

        private fun RequestBody.utf8(): String {
            val buffer = Buffer()
            writeTo(buffer)
            return buffer.readUtf8()
        }
    }
}
