package com.dmonlab.channeler.ui.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.data.filter.FilterAction
import com.dmonlab.channeler.data.filter.FilterField
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.filter.FilterRuleValidator
import com.dmonlab.channeler.data.repository.FilterRuleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Owns filter rule CRUD, validation and enable/disable toggles. */
class FiltersViewModel(
    private val filterRuleRepository: FilterRuleRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiltersUiState())
    val uiState: StateFlow<FiltersUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                filterRuleRepository.rules.collect { rules ->
                    _uiState.update { it.copy(rules = rules, isLoading = false) }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, message = FiltersMessage.ERROR) }
            }
        }
    }

    fun startCreate() {
        _uiState.update { it.copy(editor = FilterEditorState()) }
    }

    fun startEdit(rule: FilterRule) {
        _uiState.update {
            it.copy(
                editor = FilterEditorState(
                    ruleId = rule.id,
                    name = rule.name,
                    pattern = rule.pattern,
                    isRegex = rule.isRegex,
                    field = rule.field,
                    action = rule.action,
                    allBoards = rule.boardCodes.isEmpty(),
                    boardCodesInput = FilterRuleValidator.boardCodesToInput(rule.boardCodes),
                    createdAtMillis = rule.createdAtMillis,
                    updatedAtMillis = rule.updatedAtMillis,
                ),
            )
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(editor = null, isSaving = false) }
    }

    fun onNameChange(value: String) {
        updateEditor { it.copy(name = value, nameError = null) }
    }

    fun onPatternChange(value: String) {
        updateEditor { it.copy(pattern = value, patternError = null) }
    }

    fun onRegexChange(value: Boolean) {
        updateEditor { it.copy(isRegex = value, patternError = null) }
    }

    fun onFieldSelected(field: FilterField) {
        updateEditor { it.copy(field = field) }
    }

    fun onActionSelected(action: FilterAction) {
        updateEditor { it.copy(action = action) }
    }

    fun onAllBoardsChange(value: Boolean) {
        updateEditor { it.copy(allBoards = value, boardError = null) }
    }

    fun onBoardCodesChange(value: String) {
        updateEditor { it.copy(boardCodesInput = value, boardError = null) }
    }

    fun saveEditor() {
        val current = _uiState.value
        val editor = current.editor ?: return
        if (current.isSaving) return

        val validation = FilterRuleValidator.validate(
            name = editor.name,
            pattern = editor.pattern,
            isRegex = editor.isRegex,
            allBoards = editor.allBoards,
            boardCodesInput = editor.boardCodesInput,
        )
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    editor = editor.copy(
                        nameError = validation.nameError,
                        patternError = validation.patternError,
                        boardError = validation.boardError,
                    ),
                )
            }
            return
        }

        val boardCodes = if (editor.allBoards) {
            emptySet()
        } else {
            FilterRuleValidator.parseBoardCodes(editor.boardCodesInput)
        }
        val existing = editor.ruleId?.let { id -> current.rules.firstOrNull { it.id == id } }
        val rule = FilterRule(
            id = editor.ruleId ?: 0L,
            name = editor.name.trim(),
            pattern = editor.pattern.trim(),
            isRegex = editor.isRegex,
            field = editor.field,
            action = editor.action,
            boardCodes = boardCodes,
            isEnabled = existing?.isEnabled ?: true,
            createdAtMillis = editor.createdAtMillis,
            updatedAtMillis = editor.updatedAtMillis,
        )
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                filterRuleRepository.saveRule(rule)
                _uiState.update {
                    it.copy(editor = null, isSaving = false, message = FiltersMessage.SAVED)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, message = FiltersMessage.ERROR) }
            }
        }
    }

    fun toggleRule(rule: FilterRule) {
        viewModelScope.launch {
            try {
                filterRuleRepository.setRuleEnabled(rule.id, !rule.isEnabled)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update { it.copy(message = FiltersMessage.ERROR) }
            }
        }
    }

    fun requestDelete(rule: FilterRule) {
        _uiState.update { it.copy(pendingDelete = rule) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val rule = _uiState.value.pendingDelete ?: return
        viewModelScope.launch {
            try {
                filterRuleRepository.deleteRule(rule.id)
                _uiState.update {
                    it.copy(pendingDelete = null, message = FiltersMessage.DELETED)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(pendingDelete = null, message = FiltersMessage.ERROR)
                }
            }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun updateEditor(transform: (FilterEditorState) -> FilterEditorState) {
        _uiState.update { state ->
            val editor = state.editor ?: return@update state
            state.copy(editor = transform(editor))
        }
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ChannelerApplication
                FiltersViewModel(application.container.filterRuleRepository)
            }
        }
    }
}
