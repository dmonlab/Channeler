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
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .header("Accept", "*/*")
                .build()
            chain.proceed(request)
        }
        .build()
}
