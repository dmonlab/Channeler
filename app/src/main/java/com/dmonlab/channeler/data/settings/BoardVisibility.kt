package com.dmonlab.channeler.data.settings

import com.dmonlab.channeler.data.model.Board
import java.util.Locale

/**
 * Pure board visibility rules shared by the Boards / Home screen and Settings previews.
 *
 * A board is visible when it is not explicitly hidden and either it is not NSFW or the
 * home NSFW toggle is currently on. Hidden-board codes are normalized so settings saved
 * with different casing/slashes always match.
 */
object BoardVisibility {

    fun normalizeCode(boardCode: String): String =
        boardCode.trim().trim('/').lowercase(Locale.US)

    fun isVisible(
        board: Board,
        hiddenBoardCodes: Set<String>,
        showNsfwBoards: Boolean,
    ): Boolean {
        if (!showNsfwBoards && board.isNsfw) return false
        val code = normalizeCode(board.code)
        return hiddenBoardCodes.none { hidden -> normalizeCode(hidden) == code }
    }

    fun apply(
        boards: List<Board>,
        hiddenBoardCodes: Set<String>,
        showNsfwBoards: Boolean,
    ): List<Board> {
        val normalizedHidden = hiddenBoardCodes.map { hidden -> normalizeCode(hidden) }.toSet()
        return boards.filter { board ->
            (showNsfwBoards || !board.isNsfw) && normalizeCode(board.code) !in normalizedHidden
        }
    }
}
