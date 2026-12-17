package com.dmonlab.channeler.data.settings

import com.dmonlab.channeler.data.model.Board
import java.util.Base64

/**
 * A user-editable category tag shown on the Boards screen.
 *
 * [boardCodes] are normalized lowercase codes without slashes. Custom category
 * definitions replace the defaults as a whole so removing a default category or
 * leaving boards uncategorized persists until the user resets to defaults.
 */
data class BoardCategory(
    val name: String,
    val boardCodes: Set<String> = emptySet(),
)

/** Builds, sanitizes and applies default/custom board category definitions. */
object BoardCategoryResolver {

    /** Grouped 4chan-style defaults derived from the boards' mapped categories. */
    fun defaultCategories(boards: List<Board>): List<BoardCategory> {
        val grouped = LinkedHashMap<String, LinkedHashSet<String>>()
        boards.forEach { board ->
            val name = board.category.trim().ifBlank { AppSettings.DEFAULT_BOARD_CATEGORY }
            val code = BoardVisibility.normalizeCode(board.code)
            if (code.isNotEmpty()) {
                grouped.getOrPut(name) { linkedSetOf() }.add(code)
            }
        }
        return grouped.map { (name, codes) -> BoardCategory(name = name, boardCodes = codes) }
    }

    fun effectiveCategories(
        boards: List<Board>,
        customCategories: List<BoardCategory>?,
    ): List<BoardCategory> = if (customCategories == null) {
        defaultCategories(boards)
    } else {
        sanitizeCategories(customCategories)
    }

    /**
     * Trims/truncates names, merges duplicate names, drops blank names, caps the number
     * of categories and ensures each board belongs to at most one category.
     */
    fun sanitizeCategories(categories: List<BoardCategory>): List<BoardCategory> {
        val names = LinkedHashMap<String, LinkedHashSet<String>>()
        val assignedBoards = HashSet<String>()
        categories.forEach { category ->
            val name = category.name.trim().take(AppSettings.MAX_BOARD_CATEGORY_NAME_LENGTH)
            if (name.isEmpty()) return@forEach
            val canonicalName = names.keys.firstOrNull { it.equals(name, ignoreCase = true) }
            if (canonicalName == null && names.size >= AppSettings.MAX_BOARD_CATEGORIES) {
                return@forEach
            }
            val targetName = canonicalName ?: name
            val targetCodes = names.getOrPut(targetName) { linkedSetOf() }
            AppSettings.sanitizeBoardCodes(category.boardCodes).forEach { code ->
                if (assignedBoards.add(code)) {
                    targetCodes.add(code)
                }
            }
        }
        return names.map { (name, codes) -> BoardCategory(name = name, boardCodes = codes) }
    }

    /**
     * Returns copies of [boards] whose [Board.category] reflects the custom category
     * assignments. When no customizations exist the original boards are returned.
     */
    fun applyCategories(
        boards: List<Board>,
        customCategories: List<BoardCategory>?,
    ): List<Board> {
        if (customCategories == null) return boards
        val assignments = HashMap<String, String>()
        sanitizeCategories(customCategories).forEach { category ->
            category.boardCodes.forEach { code -> assignments[code] = category.name }
        }
        return boards.map { board ->
            val code = BoardVisibility.normalizeCode(board.code)
            board.copy(category = assignments[code].orEmpty())
        }
    }
}

/** Encodes a custom category list into a compact SharedPreferences-safe string. */
internal object BoardCategoryCodec {
    private const val FIELD_SEPARATOR = '\n'
    private const val NAME_SEPARATOR = ':'

    fun encode(categories: List<BoardCategory>): String =
        categories.joinToString(FIELD_SEPARATOR.toString()) { category ->
            val encodedName = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(category.name.toByteArray(Charsets.UTF_8))
            val codes = category.boardCodes.joinToString(",")
            "$encodedName$NAME_SEPARATOR$codes"
        }

    fun decode(raw: String): List<BoardCategory>? {
        if (raw.isEmpty()) return emptyList()
        return try {
            raw.split(FIELD_SEPARATOR).mapNotNull { line ->
                val separator = line.indexOf(NAME_SEPARATOR)
                if (separator <= 0) return@mapNotNull null
                val name = String(
                    Base64.getUrlDecoder().decode(line.substring(0, separator)),
                    Charsets.UTF_8,
                )
                val codes = line.substring(separator + 1)
                    .split(',')
                    .filter { it.isNotBlank() }
                    .toSet()
                if (name.isBlank()) null else BoardCategory(name = name, boardCodes = codes)
            }
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
