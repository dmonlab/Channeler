package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.remote.ConditionalResponseCache
import com.dmonlab.channeler.data.remote.FourChanApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException

class NetworkCatalogRepositoryTest {

    private val catalogJson = """
        [{"page":1,"threads":[
          {"no":123,"sub":"Subject","com":"&gt;green<br>text","replies":4,"images":2,
           "time":1699999000,"last_modified":1700000000,"filename":"pic","ext":".png",
           "tim":1700000000123,"w":100,"h":100,"tn_w":50,"tn_h":50,"fsize":4096}
        ]}]
    """.trimIndent()

    @Test
    fun cachesConditionalResponseAndHandles304() = runBlocking {
        val seenConditions = mutableListOf<String?>()
        val api = createApi(seenConditions) { index, _ ->
            if (index == 0) {
                okResponse(catalogJson, lastModified = "Wed, 01 Jan 2025 00:00:00 GMT")
            } else {
                notModifiedResponse()
            }
        }
        val repository = NetworkCatalogRepository(api, ConditionalResponseCache())

        val first = repository.getCatalog("g")
        assertTrue(first is FetchResult.Success)
        first as FetchResult.Success
        assertFalse(first.notModified)
        assertFalse(first.servedFromCache)
        assertEquals(123L, first.data.single().threadId)
        assertEquals("Subject", first.data.single().subject)
        assertNull(seenConditions[0])

        val second = repository.getCatalog("g")
        assertTrue(second is FetchResult.Success)
        second as FetchResult.Success
        assertTrue(second.notModified)
        assertTrue(second.servedFromCache)
        assertEquals(123L, second.data.single().threadId)
        assertEquals("Wed, 01 Jan 2025 00:00:00 GMT", seenConditions[1])
    }

    @Test
    fun maps404ToNotFoundWithoutCachedData() = runBlocking {
        val api = createApi(mutableListOf()) { _, _ -> notFoundResponse() }
        val repository = NetworkCatalogRepository(api, ConditionalResponseCache())

        val result = repository.getCatalog("nope")

        assertTrue(result is FetchResult.Failure)
        result as FetchResult.Failure
        assertEquals(DataErrorKind.NOT_FOUND, result.error.kind)
        assertEquals(404, result.error.httpCode)
        assertNull(result.cachedData)
    }

    @Test
    fun networkFailureFallsBackToCachedCatalog() = runBlocking {
        val api = createApi(mutableListOf()) { index, _ ->
            if (index == 0) okResponse(catalogJson) else throw IOException("offline")
        }
        val repository = NetworkCatalogRepository(api, ConditionalResponseCache())

        val first = repository.getCatalog("g")
        assertTrue(first is FetchResult.Success)

        val second = repository.getCatalog("g")
        assertTrue(second is FetchResult.Failure)
        second as FetchResult.Failure
        assertEquals(DataErrorKind.NETWORK, second.error.kind)
        assertEquals(123L, second.cachedData?.single()?.threadId)
    }

    @Test
    fun emptyThreadPayloadIsTreatedAsNotFound() = runBlocking {
        val api = createApi(mutableListOf()) { _, _ -> okResponse("""{"posts":[]}""") }
        val repository = NetworkThreadRepository(api, ConditionalResponseCache())

        val result = repository.getThread("g", 999L)

        assertTrue(result is FetchResult.Failure)
        result as FetchResult.Failure
        assertEquals(DataErrorKind.NOT_FOUND, result.error.kind)
        assertNull(result.cachedData)
    }

    @Test
    fun threadRepositoryLoadsPostsAndAttachment() = runBlocking {
        val api = createApi(mutableListOf()) { _, _ ->
            okResponse(
                """
                {"posts":[
                  {"no":100,"time":1000,"name":"Anonymous","sub":"OP subject","com":"OP comment",
                   "filename":"pic","ext":".webm","tim":999,"w":640,"h":360,"tn_w":250,"tn_h":140,"fsize":12345},
                  {"no":101,"resto":100,"time":1005,"name":"Anonymous","com":"<a href=\"#p100\" class=\"quotelink\">&gt;&gt;100</a> reply"}
                ]}
                """.trimIndent(),
            )
        }
        val repository = NetworkThreadRepository(api, ConditionalResponseCache())

        val result = repository.getThread("g", 100L)

        assertTrue(result is FetchResult.Success)
        result as FetchResult.Success
        val thread = result.data
        assertEquals(100L, thread.op.postId)
        assertTrue(thread.op.isOp)
        assertEquals(1, thread.replies.size)
        assertEquals(101L, thread.replies.single().postId)
        assertEquals(
            100L,
            thread.replies.single().parsedComment.lines.single().spans.first().quote?.postId,
        )
        assertTrue(thread.op.attachment?.isVideo == true)
    }

    private fun createApi(
        seenConditions: MutableList<String?>,
        responder: (Int, Request) -> okhttp3.Response,
    ): FourChanApi {
        var callCount = 0
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                seenConditions.add(request.header("If-Modified-Since"))
                responder(callCount++, request)
                    .newBuilder()
                    .request(request)
                    .build()
            }
            .build()
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        return Retrofit.Builder()
            .baseUrl("https://a.4cdn.org/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FourChanApi::class.java)
    }

    private fun okResponse(body: String, lastModified: String? = null): okhttp3.Response {
        val headers = Headers.Builder().add("Content-Type", "application/json")
        if (lastModified != null) {
            headers.add("Last-Modified", lastModified)
        }
        return okhttp3.Response.Builder()
            .request(Request.Builder().url("https://a.4cdn.org/g/catalog.json").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .headers(headers.build())
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun notModifiedResponse(): okhttp3.Response =
        okhttp3.Response.Builder()
            .request(Request.Builder().url("https://a.4cdn.org/g/catalog.json").build())
            .protocol(Protocol.HTTP_1_1)
            .code(304)
            .message("Not Modified")
            .headers(Headers.Builder().add("Content-Type", "application/json").build())
            .body("".toResponseBody("application/json".toMediaType()))
            .build()

    private fun notFoundResponse(): okhttp3.Response =
        okhttp3.Response.Builder()
            .request(Request.Builder().url("https://a.4cdn.org/g/catalog.json").build())
            .protocol(Protocol.HTTP_1_1)
            .code(404)
            .message("Not Found")
            .headers(Headers.Builder().add("Content-Type", "application/json").build())
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()
}
