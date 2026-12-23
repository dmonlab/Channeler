package com.dmonlab.channeler.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/** Builds the read-only Retrofit/OkHttp stack used for all 4chan API metadata calls. */
object FourChanClientFactory {

    const val USER_AGENT = "PocketDev4Chan/1.0 (Android; read-only 4chan client)"

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    fun createApi(
        rateLimiter: ApiRateLimiter = ApiRateLimiter(),
    ): FourChanApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
            .followSslRedirects(false)
            .addInterceptor(RateLimitInterceptor(rateLimiter))
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(FourChanUrls.API_BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FourChanApi::class.java)
    }

    /**
     * Dedicated OkHttp client for downloading full-size media from i.4cdn.org.
     *
     * Media downloads use the same descriptive [USER_AGENT] but are intentionally *not*
     * wired through [RateLimitInterceptor]: the 1 request/second limit protects the JSON
     * API (`a.4cdn.org`), not the static CDN. Keeping the clients separate also prevents
     * large media transfers from starving metadata refreshes.
     */
    fun createMediaClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(false)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .header("Accept", "*/*")
                .build()
            chain.proceed(request)
        }
        .build()

    /**
     * Dedicated OkHttp client for posting to sys.4chan.org.
     *
     * Uses the WebView's browser user agent by default so Cloudflare clearance cookies
     * collected by the captcha WebView remain valid for the posting request, plus the
     * browser form headers 4chan expects. It is intentionally separate from both the
     * rate-limited JSON client and the media download client, and has no HTTP cache.
     */
    fun createPostClient(userAgent: String = USER_AGENT): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(false)
        .cache(null)
        .addInterceptor { chain ->
            val original = chain.request()
            val board = original.url.pathSegments.firstOrNull().orEmpty()
            val builder = original.newBuilder()
                .header("User-Agent", userAgent)
                .header(
                    "Accept",
                    "text/html,application/xhtml+xml,application/xml;q=0.9," +
                        "image/avif,image/webp,*/*;q=0.8",
                )
                .header("Accept-Language", "en-US,en;q=0.5")
                .header("Origin", "https://boards.4chan.org")
                .header("Sec-Fetch-Dest", "document")
                .header("Sec-Fetch-Mode", "navigate")
                .header("Sec-Fetch-Site", "same-site")
                .header("Sec-Fetch-User", "?1")
            if (original.header("Referer").isNullOrBlank() && board.isNotBlank()) {
                builder.header("Referer", "https://boards.4chan.org/$board/")
            }
            chain.proceed(builder.build())
        }
        .build()

    /** Builds the write-only posting Retrofit service against sys.4chan.org. */
    fun createPostApi(
        client: OkHttpClient = createPostClient(),
    ): FourChanPostApi = Retrofit.Builder()
        .baseUrl(FourChanUrls.POST_BASE_URL)
        .client(client)
        .build()
        .create(FourChanPostApi::class.java)
}
