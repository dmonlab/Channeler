package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.mapper.ThreadMapper
import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.FetchResult
import com.dmonlab.channeler.data.remote.ConditionalResponseCache
import com.dmonlab.channeler.data.remote.FourChanApi
import com.dmonlab.channeler.data.remote.conditionalFetch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Retrofit-backed, conditional-cached implementation of [ThreadRepository]. */
class NetworkThreadRepository(
    private val api: FourChanApi,
    private val cache: ConditionalResponseCache,
    private val mapper: ThreadMapper = ThreadMapper(),
) : ThreadRepository {

    override suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread> =
        withContext(Dispatchers.IO) {
            val code = boardCode.trim().lowercase(Locale.US)
            conditionalFetch(
                key = "thread:$code:$threadId",
                cache = cache,
                notFoundMessage = "Thread No.$threadId wasn't found. It may have been deleted, pruned, or archived.",
                request = { ifModifiedSince -> api.getThread(code, threadId, ifModifiedSince) },
                map = { dto -> mapper.toDomain(code, threadId, dto) },
            )
        }

    override suspend fun getThreadFresh(boardCode: String, threadId: Long): FetchResult<ChanThread> {
        val code = boardCode.trim().lowercase(Locale.US)
        cache.remove("thread:$code:$threadId")
        return getThread(code, threadId)
    }
}
