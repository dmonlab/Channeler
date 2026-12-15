package com.dmonlab.channeler.ui.filters

import androidx.annotation.StringRes
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.filter.FilterAction
import com.dmonlab.channeler.data.filter.FilterField
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.filter.FilterValidationError

enum class FiltersMessage(@StringRes val messageRes: Int) {
    SAVED(R.string.filters_message_saved),
    DELETED(R.string.filters_message_deleted),
    ERROR(R.string.filters_message_error),
}

/** Mutable form state for creating or editing one filter rule. */
data class FilterEditorState(
    val ruleId: Long? = null,
    val name: String = "",
    val pattern: String = "",
    val isRegex: Boolean = false,
    val field: FilterField = FilterField.COMMENT,
    val action: FilterAction = FilterAction.HIDE,
    val allBoards: Boolean = true,
    val boardCodesInput: String = "",
    val nameError: FilterValidationError? = null,
    val patternError: FilterValidationError? = null,
    val boardError: FilterValidationError? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val isEditing: Boolean get() = ruleId != null
}

/** Immutable UI state for the filter management screen. */
data class FiltersUiState(
    val rules: List<FilterRule> = emptyList(),
    val isLoading: Boolean = true,
    val editor: FilterEditorState? = null,
    val pendingDelete: FilterRule? = null,
    val isSaving: Boolean = false,
    val message: FiltersMessage? = null,
) {
    val enabledRuleCount: Int get() = rules.count { it.isEnabled }
    val isEmpty: Boolean get() = !isLoading && rules.isEmpty()
}
