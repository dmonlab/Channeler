package com.dmonlab.channeler.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertFalse
import org.junit.Test
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

class FourChanPostApiTest {

    @Test
    fun partMapSignaturePassesRetrofitValidation() = runBlocking {
        val api = Retrofit.Builder()
            .baseUrl("http://127.0.0.1:1/")
            .client(
                OkHttpClient.Builder()
                    .connectTimeout(150, TimeUnit.MILLISECONDS)
                    .readTimeout(150, TimeUnit.MILLISECONDS)
                    .build(),
            )
            .build()
            .create(FourChanPostApi::class.java)

        val failure = runCatching {
            api.post(
                board = "g",
                mode = "reply".toRequestBody(),
                resto = "1".toRequestBody(),
                name = null,
                email = null,
                sub = null,
                com = "hi".toRequestBody(),
                pwd = null,
                upfile = null,
                challengeFields = mapOf(
                    "t-challenge" to "challenge".toRequestBody(),
                    "t-response" to "response".toRequestBody(),
                ),
                cookie = null,
                referer = "https://boards.4chan.org/g/thread/1",
            )
        }.exceptionOrNull()

        // Reaching the network layer is enough: Retrofit must not reject Map<String, RequestBody>
        // with "Parameter type must not include a type variable or wildcard".
        assertFalse(failure is IllegalArgumentException)
    }
}
