package com.dmonlab.channeler.data.remote

import com.dmonlab.channeler.data.remote.dto.BoardsResponseDto
import com.dmonlab.channeler.data.remote.dto.CatalogPageDto
import com.dmonlab.channeler.data.remote.dto.ThreadResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path

/**
 * Read-only 4chan JSON API surface.
 *
 * There are intentionally no POST/form endpoints here; Milestone 4 will add posting
 * behind a separate, explicitly scoped interface.
 */
interface FourChanApi {

    @GET("boards.json")
    suspend fun getBoards(
        @Header("If-Modified-Since") ifModifiedSince: String?,
    ): Response<BoardsResponseDto>

    @GET("{board}/catalog.json")
    suspend fun getCatalog(
        @Path("board") board: String,
        @Header("If-Modified-Since") ifModifiedSince: String?,
    ): Response<List<CatalogPageDto>>

    @GET("{board}/thread/{threadId}.json")
    suspend fun getThread(
        @Path("board") board: String,
        @Path("threadId") threadId: Long,
        @Header("If-Modified-Since") ifModifiedSince: String?,
    ): Response<ThreadResponseDto>
}
