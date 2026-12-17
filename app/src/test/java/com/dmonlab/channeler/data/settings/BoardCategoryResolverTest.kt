package com.dmonlab.channeler.data.settings

import com.dmonlab.channeler.data.model.Board
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class BoardCategoryResolverTest {

    private fun board(code: String, category: String) = Board(
        code = code,
        name = "Board $code",
        category = category,
        isNsfw = false,
        description = "desc",
    )

    private val boards = listOf(
        board("g", "Technology"),
        board("vg", "Video Games"),
        board("v", "Video Games"),
        board("a", "Anime & Manga"),
    )

    @Test
    fun defaultCategoriesGroupMappedBoardCategories() {
        val defaults = BoardCategoryResolver.defaultCategories(boards)
        assertEquals(listOf("Technology", "Video Games", "Anime & Manga"), defaults.map { it.name })
        assertEquals(setOf("vg", "v"), defaults[1].boardCodes)
    }

    @Test
    fun customCategoriesReplaceDefaultsAndLeaveUnassignedBoardsBlank() {
        val custom = listOf(
            BoardCategory("Favorites", setOf(" /G/ ", "a")),
            BoardCategory("Games", setOf("vg", "v")),
        )
        val applied = BoardCategoryResolver.applyCategories(boards, custom)
        assertEquals("Favorites", applied.first { it.code == "g" }.category)
        assertEquals("Favorites", applied.first { it.code == "a" }.category)
        assertEquals("Games", applied.first { it.code == "v" }.category)
        assertSame(boards, BoardCategoryResolver.applyCategories(boards, null))
    }

    @Test
    fun sanitizeDeduplicatesCategoriesAndKeepsFirstBoardAssignment() {
        val sanitized = BoardCategoryResolver.sanitizeCategories(
            listOf(
                BoardCategory("  Games  ", setOf("VG", "v")),
                BoardCategory("games", setOf("g")),
                BoardCategory("  ", setOf("a")),
                BoardCategory("Empty", emptySet()),
            ),
        )
        assertEquals(listOf("Games", "Empty"), sanitized.map { it.name })
        assertEquals(setOf("vg", "v", "g"), sanitized.first().boardCodes)
    }

    @Test
    fun codecRoundTripsNamesWithSpecialCharactersAndEmptySelection() {
        val custom = listOf(
            BoardCategory("Anime: Manga / 日本", setOf("a", "m")),
            BoardCategory("Empty", emptySet()),
        )
        val encoded = BoardCategoryCodec.encode(custom)
        assertEquals(custom, BoardCategoryCodec.decode(encoded))
        assertEquals(emptyList<BoardCategory>(), BoardCategoryCodec.decode(""))
    }
}
