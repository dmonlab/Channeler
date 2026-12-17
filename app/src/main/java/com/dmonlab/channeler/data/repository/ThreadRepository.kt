package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.model.ChanThread
import com.dmonlab.channeler.data.model.FetchResult

/** Read-only source of `/{board}/thread/{threadId}.json` threads. */
interface ThreadRepository {

    /**
     * Loads a full thread including OP and chronological replies.
     *
     * `304 Not Modified` reuses the cached thread. HTTP 404 or an empty posts payload
     * is reported as a `NOT_FOUND` failure so the UI can explain that the thread was
     * deleted, pruned, or archived.
     */
    suspend fun getThread(boardCode: String, threadId: Long): FetchResult<ChanThread>

    /** Fetches without reusing a conditional cache entry; used after posting. */
    suspend fun getThreadFresh(boardCode: String, threadId: Long): FetchResult<ChanThread> =
        getThread(boardCode, threadId)
}
