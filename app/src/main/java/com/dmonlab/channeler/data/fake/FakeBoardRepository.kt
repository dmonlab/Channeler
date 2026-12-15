package com.dmonlab.channeler.data.fake

import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.repository.BoardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory [BoardRepository] backed by realistic sample boards.
 *
 * Kept for previews/tests and as a reference implementation; the shipping app uses
 * [com.dmonlab.channeler.data.repository.NetworkBoardRepository], which falls
 * back to [SampleBoards] when the network is unavailable.
 */
class FakeBoardRepository : BoardRepository {

    private val _boards = MutableStateFlow(SampleBoards.boards)

    override val boards: Flow<List<Board>> = _boards.asStateFlow()

    override suspend fun getBoard(boardCode: String): Board? =
        _boards.value.firstOrNull { it.code == boardCode }

    override suspend fun togglePinned(boardCode: String) {
        _boards.update { boards ->
            boards.map { board ->
                if (board.code == boardCode) {
                    board.copy(isPinned = !board.isPinned)
                } else {
                    board
                }
            }
        }
    }

    override fun toString(): String = "FakeBoardRepository(boards=${_boards.value.size})"
}
