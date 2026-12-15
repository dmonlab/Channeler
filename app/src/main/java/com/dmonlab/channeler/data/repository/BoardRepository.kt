package com.dmonlab.channeler.data.repository

import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.model.FetchResult
import kotlinx.coroutines.flow.Flow

/**
 * Domain-facing source of 4chan boards.
 *
 * The shipping implementation is
 * [com.dmonlab.channeler.data.repository.NetworkBoardRepository], which loads
 * `/boards.json` with conditional caching and transparently falls back to curated
 * sample boards when offline. Pin state stays local and survives search/filtering.
 */
interface BoardRepository {

    /** All known boards, ordered by the repository's preferred presentation order. */
    val boards: Flow<List<Board>>

    /** Looks up a single board by its code (for example `g` for `/g/`). */
    suspend fun getBoard(boardCode: String): Board?

    /** Persists or reverts the pinned state of a board. */
    suspend fun togglePinned(boardCode: String)

    /**
     * Refreshes the board list from the network. Implementations backed by static
     * data can rely on the default no-op success result.
     */
    suspend fun refresh(): FetchResult<Unit> = FetchResult.Success(Unit)
}
