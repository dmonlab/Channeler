package com.dmonlab.channeler.data.filter

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room row for one filter rule.
 *
 * Enums are stored by name and board codes as a sorted, comma-separated list so the
 * schema stays simple, readable and migration-friendly.
 */
@Entity(tableName = FilterRuleEntity.TABLE_NAME)
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val pattern: String,
    val isRegex: Boolean,
    val field: String,
    val action: String,
    val boardCodes: String,
    val isEnabled: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    companion object {
        const val TABLE_NAME = "filter_rules"
    }
}

internal fun FilterRuleEntity.toDomain(): FilterRule = FilterRule(
    id = id,
    name = name,
    pattern = pattern,
    isRegex = isRegex,
    field = parseFilterField(field),
    action = parseFilterAction(action),
    boardCodes = FilterRuleValidator.parseBoardCodes(boardCodes),
    isEnabled = isEnabled,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
)

internal fun FilterRule.toEntity(createdAtMillis: Long, updatedAtMillis: Long): FilterRuleEntity =
    FilterRuleEntity(
        id = id,
        name = name.trim(),
        pattern = pattern.trim(),
        isRegex = isRegex,
        field = field.name,
        action = action.name,
        boardCodes = boardCodes
            .map(::normalizeBoardCode)
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .joinToString(","),
        isEnabled = isEnabled,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )

private fun parseFilterField(raw: String): FilterField = try {
    FilterField.valueOf(raw)
} catch (_: IllegalArgumentException) {
    FilterField.COMMENT
}

private fun parseFilterAction(raw: String): FilterAction = try {
    FilterAction.valueOf(raw)
} catch (_: IllegalArgumentException) {
    FilterAction.HIDE
}
