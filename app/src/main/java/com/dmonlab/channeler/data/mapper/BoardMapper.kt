package com.dmonlab.channeler.data.mapper

import com.dmonlab.channeler.data.comment.HtmlEntities
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.remote.dto.BoardDto
import java.util.Locale

/**
 * Maps `/boards.json` DTOs to the UI-friendly [Board] model.
 *
 * The API does not expose board categories, so [BoardCategories] provides a stable
 * presentation grouping (the same categories the Milestone 1 board picker used).
 */
class BoardMapper {

    fun toDomain(dto: BoardDto): Board? {
        val code = dto.board.trim().lowercase(Locale.US)
        if (code.isEmpty()) return null
        val isNsfw = dto.wsBoard == 0
        val title = HtmlEntities.decode(dto.title).trim().ifEmpty { "/$code/" }
        val description = HtmlEntities.decode(dto.metaDescription).trim().ifEmpty { "4chan board /$code/." }
        return Board(
            code = code,
            name = title,
            category = BoardCategories.categoryFor(code, isNsfw),
            isNsfw = isNsfw,
            description = description,
            isPinned = false,
            isArchived = dto.isArchived == 1,
        )
    }
}

/** Lightweight category grouping for the board picker's filter chips. */
object BoardCategories {

    private val knownCategories: Map<String, String> = mapOf(
        // Technology
        "g" to "Technology",
        "gd" to "Technology",
        "vr" to "Video Games",
        // Video games
        "v" to "Video Games",
        "vg" to "Video Games",
        "vp" to "Video Games",
        "vrpg" to "Video Games",
        "vst" to "Video Games",
        "vmg" to "Video Games",
        // Anime & Manga
        "a" to "Anime & Manga",
        "c" to "Anime & Manga",
        "m" to "Anime & Manga",
        "w" to "Anime & Manga",
        "cgl" to "Interests",
        // Games
        "tg" to "Games",
        "qst" to "Games",
        // Interests
        "ck" to "Interests",
        "fit" to "Interests",
        "diy" to "Interests",
        "out" to "Interests",
        "tv" to "Interests",
        "toy" to "Interests",
        "k" to "Interests",
        "an" to "Interests",
        "sp" to "Interests",
        "wsr" to "Interests",
        // Science
        "sci" to "Science",
        // Creative
        "lit" to "Creative",
        "mu" to "Creative",
        "fa" to "Creative",
        "p" to "Creative",
        "po" to "Creative",
        "co" to "Creative",
        "ic" to "Creative",
        "3" to "Creative",
        // Miscellaneous
        "b" to "Miscellaneous",
        "pol" to "Miscellaneous",
        "biz" to "Miscellaneous",
        "news" to "Miscellaneous",
        "int" to "Miscellaneous",
        "bant" to "Miscellaneous",
        "soc" to "Miscellaneous",
        "r9k" to "Miscellaneous",
        "vip" to "Miscellaneous",
        "qa" to "Miscellaneous",
        "x" to "Miscellaneous",
        "o" to "Miscellaneous",
        "s4s" to "Miscellaneous",
        // Adult
        "s" to "Adult",
        "gif" to "Adult",
        "hm" to "Adult",
        "e" to "Adult",
        "d" to "Adult",
        "h" to "Adult",
        "y" to "Adult",
    )

    fun categoryFor(code: String, isNsfw: Boolean): String {
        return knownCategories[code] ?: if (isNsfw) "Adult" else "Miscellaneous"
    }
}
