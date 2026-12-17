package com.dmonlab.channeler.data.settings

import com.dmonlab.channeler.data.model.Board
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardVisibilityTest {

    private fun board(code: String, nsfw: Boolean = false) = Board(
        code = code,
        name = "Board $code",
        category = if (nsfw) "Adult" else "General",
        isNsfw = nsfw,
        description = "desc",
    )

    private val boards = listOf(
        board("g"),
        board("b", nsfw = true),
        board("pol", nsfw = true),
        board("a"),
    )

    @Test
    fun showNsfwToggleHidesAndShowsNsfwBoards() {
        val shown = BoardVisibility.apply(boards, emptySet(), showNsfwBoards = true)
        assertEquals(listOf("g", "b", "pol", "a"), shown.map { it.code })

        val hidden = BoardVisibility.apply(boards, emptySet(), showNsfwBoards = false)
        assertEquals(listOf("g", "a"), hidden.map { it.code })
    }

    @Test
    fun hiddenBoardCodesAreNormalizedAndExcluded() {
        val visible = BoardVisibility.apply(
            boards = boards,
            hiddenBoardCodes = setOf("g", "A"),
            showNsfwBoards = true,
        )
        assertEquals(listOf("b", "pol"), visible.map { it.code })

        assertFalse(BoardVisibility.isVisible(board("g"), setOf(" /G/ "), true))
        assertTrue(BoardVisibility.isVisible(board("g"), setOf("pol"), true))
        assertEquals("pol", BoardVisibility.normalizeCode(" /POL/ "))
    }

    @Test
    fun isNsfwBoardResolvesNormalizedCode() {
        assertTrue(BoardVisibility.isNsfwBoard(boards, " /B/ "))
        assertFalse(BoardVisibility.isNsfwBoard(boards, "g"))
        assertFalse(BoardVisibility.isNsfwBoard(boards, "unknown"))
    }

    @Test
    fun nsfwHiddenEvenWhenNotExplicitlyHidden() {
        assertFalse(
            BoardVisibility.isVisible(
                board = board("b", nsfw = true),
                hiddenBoardCodes = emptySet(),
                showNsfwBoards = false,
            ),
        )
        assertFalse(
            BoardVisibility.isVisible(
                board = board("g"),
                hiddenBoardCodes = setOf("g"),
                showNsfwBoards = true,
            ),
        )
    }
}
