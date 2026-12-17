package com.dmonlab.channeler.data.fake

import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.repository.BoardRepository
import com.dmonlab.channeler.data.settings.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.Locale

/**
 * In-memory [BoardRepository] backed by realistic sample boards.
 *
 * Kept for previews/tests and as a reference implementation; the shipping app uses
 * [com.dmonlab.channeler.data.repository.NetworkBoardRepository], which falls
 * back to [SampleBoards] when the network is unavailable.
 */
class FakeBoardRepository(
    private val settingsRepository: AppSettingsRepository? = null,
) : BoardRepository {

    private val baseBoards = SampleBoards.boards
    private val localPinnedCodes = MutableStateFlow(
        baseBoards.filter { it.isPinned }.map { board -> normalize(board.code) }.toSet(),
    )
    private val pinnedCodes: Flow<Set<String>> = settingsRepository?.settings?.let { settings ->
        settings.map { current -> current.pinnedBoardCodes }
    } ?: localPinnedCodes

    override val boards: Flow<List<Board>> = pinnedCodes.map { pinned ->
        baseBoards.map { board -> board.copy(isPinned = normalize(board.code) in pinned) }
    }

    override suspend fun getBoard(boardCode: String): Board? {
        val code = normalize(boardCode)
        return baseBoards.firstOrNull { normalize(it.code) == code }
            ?.copy(isPinned = code in currentPinnedCodes())
    }

    override suspend fun togglePinned(boardCode: String) {
        val code = normalize(boardCode)
        if (code.isEmpty()) return
        val current = currentPinnedCodes()
        val next = if (code in current) current - code else current + code
        val settings = settingsRepository
        if (settings != null) {
            settings.setPinnedBoardCodes(next)
        } else {
            localPinnedCodes.value = next
        }
    }

    private fun currentPinnedCodes(): Set<String> =
        settingsRepository?.settings?.value?.pinnedBoardCodes ?: localPinnedCodes.value

    private fun normalize(boardCode: String): String =
        boardCode.trim().trim('/').lowercase(Locale.US)

    override fun toString(): String = "FakeBoardRepository(boards=${baseBoards.size})"
}
