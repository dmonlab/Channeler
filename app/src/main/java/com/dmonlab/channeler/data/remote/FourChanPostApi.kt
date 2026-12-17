package com.dmonlab.channeler.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.POST
import retrofit2.http.Path
import kotlin.jvm.JvmSuppressWildcards

/**
 * Write-only 4chan posting API surface targeting `sys.4chan.org`.
 *
 * Kept separate from the read-only [FourChanApi] (`a.4cdn.org`) so posting never shares
 * the conditional-response cache or the JSON metadata client. All text fields are
 * nullable [RequestBody] parts so Retrofit omits them when absent; the optional media
 * attachment is sent as the `upfile` multipart part.
 *
 * Auth/captcha values (for example 4chan Pass cookies or WebView challenge fields) are
 * supplied by a `PostAuthProvider` and passed in as [challengeFields] and [cookie].
 */
interface FourChanPostApi {

    @Multipart
    @POST("{board}/post")
    @JvmSuppressWildcards
    suspend fun post(
        @Path("board") board: String,
        @Part("mode") mode: RequestBody?,
        @Part("resto") resto: RequestBody?,
        @Part("name") name: RequestBody?,
        @Part("email") email: RequestBody?,
        @Part("sub") sub: RequestBody?,
        @Part("com") com: RequestBody?,
        @Part("pwd") pwd: RequestBody?,
        @Part upfile: MultipartBody.Part?,
        @PartMap challengeFields: Map<String, RequestBody>,
        @Header("Cookie") cookie: String?,
        @Header("Referer") referer: String?,
    ): Response<ResponseBody>
}
