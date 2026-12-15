package com.dmonlab.channeler.ui.filters

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.filter.FilterAction
import com.dmonlab.channeler.data.filter.FilterField
import com.dmonlab.channeler.data.filter.FilterRule
import com.dmonlab.channeler.data.filter.FilterValidationError
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.EmptyState

@Composable
fun FiltersRoute(
    modifier: Modifier = Modifier,
    viewModel: FiltersViewModel = viewModel(factory = FiltersViewModel.factory()),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FiltersScreen(
        uiState = uiState,
        onAddClick = viewModel::startCreate,
        onEditClick = viewModel::startEdit,
        onToggleRule = viewModel::toggleRule,
        onDeleteClick = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissDelete = viewModel::dismissDelete,
        onDismissEditor = viewModel::dismissEditor,
        onNameChange = viewModel::onNameChange,
        onPatternChange = viewModel::onPatternChange,
        onRegexChange = viewModel::onRegexChange,
        onFieldSelected = viewModel::onFieldSelected,
        onActionSelected = viewModel::onActionSelected,
        onAllBoardsChange = viewModel::onAllBoardsChange,
        onBoardCodesChange = viewModel::onBoardCodesChange,
        onSaveEditor = viewModel::saveEditor,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}

@Composable
fun FiltersScreen(
    uiState: FiltersUiState,
    onAddClick: () -> Unit,
    onEditClick: (FilterRule) -> Unit,
    onToggleRule: (FilterRule) -> Unit,
    onDeleteClick: (FilterRule) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onDismissEditor: () -> Unit,
    onNameChange: (String) -> Unit,
    onPatternChange: (String) -> Unit,
    onRegexChange: (Boolean) -> Unit,
    onFieldSelected: (FilterField) -> Unit,
    onActionSelected: (FilterAction) -> Unit,
    onAllBoardsChange: (Boolean) -> Unit,
    onBoardCodesChange: (String) -> Unit,
    onSaveEditor: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = uiState.message?.let { stringResource(it.messageRes) }
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.isEmpty -> EmptyState(
                icon = Icons.Filled.Settings,
                title = stringResource(R.string.filters_empty_title),
                message = stringResource(R.string.filters_empty_message),
                actionLabel = stringResource(R.string.filters_empty_action),
                onAction = onAddClick,
            )

            else -> Column(modifier = Modifier.fillMaxSize()) {
                FiltersHeader(uiState = uiState, onAddClick = onAddClick)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = uiState.rules,
                        key = { rule -> rule.id },
                    ) { rule ->
                        FilterRuleCard(
                            rule = rule,
                            onToggle = { onToggleRule(rule) },
                            onEdit = { onEditClick(rule) },
                            onDelete = { onDeleteClick(rule) },
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )

        uiState.editor?.let { editor ->
            FilterEditorDialog(
                editor = editor,
                isSaving = uiState.isSaving,
                onDismiss = onDismissEditor,
                onNameChange = onNameChange,
                onPatternChange = onPatternChange,
                onRegexChange = onRegexChange,
                onFieldSelected = onFieldSelected,
                onActionSelected = onActionSelected,
                onAllBoardsChange = onAllBoardsChange,
                onBoardCodesChange = onBoardCodesChange,
                onSave = onSaveEditor,
            )
        }

        uiState.pendingDelete?.let { rule ->
            AlertDialog(
                onDismissRequest = onDismissDelete,
                title = { Text(stringResource(R.string.filters_delete_title)) },
                text = { Text(stringResource(R.string.filters_delete_message, rule.name)) },
                confirmButton = {
                    TextButton(onClick = onConfirmDelete) {
                        Text(
                            text = stringResource(R.string.filters_action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDelete) {
                        Text(stringResource(R.string.filters_action_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun FiltersHeader(
    uiState: FiltersUiState,
    onAddClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(
                R.string.filters_summary,
                uiState.enabledRuleCount,
                uiState.rules.size,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        FilledTonalButton(onClick = onAddClick) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.filters_add))
        }
    }
}

@Composable
private fun FilterRuleCard(
    rule: FilterRule,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (rule.isEnabled) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = if (rule.isEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = rule.pattern,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = { onToggle() },
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val actionColors = actionColors(rule.action)
                BadgeChip(
                    text = filterActionLabel(rule.action),
                    containerColor = actionColors.first,
                    contentColor = actionColors.second,
                )
                BadgeChip(
                    text = if (rule.isRegex) {
                        stringResource(R.string.filters_rule_regex)
                    } else {
                        stringResource(R.string.filters_rule_keyword)
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.filters_rule_target_summary,
                    filterFieldLabel(rule.field),
                    boardScopeLabel(rule),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.filters_edit))
                }
                TextButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.filters_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterEditorDialog(
    editor: FilterEditorState,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onPatternChange: (String) -> Unit,
    onRegexChange: (Boolean) -> Unit,
    onFieldSelected: (FilterField) -> Unit,
    onActionSelected: (FilterAction) -> Unit,
    onAllBoardsChange: (Boolean) -> Unit,
    onBoardCodesChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    val fieldOptions = FilterField.entries.map { field -> field to filterFieldLabel(field) }
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                stringResource(
                    if (editor.isEditing) {
                        R.string.filters_editor_edit_title
                    } else {
                        R.string.filters_editor_new_title
                    },
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = editor.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.filters_editor_name_label)) },
                    singleLine = true,
                    isError = editor.nameError != null,
                    supportingText = {
                        ValidationErrorSupportingText(editor.nameError)
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Switch(
                        checked = editor.isRegex,
                        onCheckedChange = onRegexChange,
                    )
                    Text(
                        text = stringResource(R.string.filters_editor_regex_toggle),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = editor.pattern,
                    onValueChange = onPatternChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.filters_editor_pattern_label)) },
                    placeholder = {
                        Text(
                            stringResource(
                                if (editor.isRegex) {
                                    R.string.filters_editor_pattern_regex_placeholder
                                } else {
                                    R.string.filters_editor_pattern_keyword_placeholder
                                },
                            ),
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    isError = editor.patternError != null,
                    supportingText = {
                        ValidationErrorSupportingText(editor.patternError)
                    },
                )

                Text(
                    text = stringResource(R.string.filters_editor_regex_help),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (editor.field == FilterField.FILE_SIZE) {
                    Text(
                        text = stringResource(R.string.filters_editor_file_size_help),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (editor.field == FilterField.DIMENSIONS) {
                    Text(
                        text = stringResource(R.string.filters_editor_dimensions_help),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FilterFieldDropdown(
                    selected = editor.field,
                    selectedLabel = filterFieldLabel(editor.field),
                    options = fieldOptions,
                    onSelected = onFieldSelected,
                )

                Text(
                    text = stringResource(R.string.filters_editor_action_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilterAction.entries.forEach { action ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onActionSelected(action) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        RadioButton(
                            selected = editor.action == action,
                            onClick = { onActionSelected(action) },
                        )
                        Text(
                            text = filterActionLabel(action),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Switch(
                        checked = editor.allBoards,
                        onCheckedChange = onAllBoardsChange,
                    )
                    Text(
                        text = stringResource(R.string.filters_editor_all_boards),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (!editor.allBoards) {
                    OutlinedTextField(
                        value = editor.boardCodesInput,
                        onValueChange = onBoardCodesChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.filters_editor_boards_label)) },
                        placeholder = { Text(stringResource(R.string.filters_editor_boards_placeholder)) },
                        singleLine = true,
                        isError = editor.boardError != null,
                        supportingText = {
                            ValidationErrorSupportingText(editor.boardError)
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = !isSaving,
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.filters_action_save))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
            ) {
                Text(stringResource(R.string.filters_action_cancel))
            }
        },
    )
}

@Composable
private fun FilterFieldDropdown(
    selected: FilterField,
    selectedLabel: String,
    options: List<Pair<FilterField, String>>,
    onSelected: (FilterField) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.filters_editor_field_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = selectedLabel,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { (field, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        leadingIcon = {
                            if (field == selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                )
                            }
                        },
                        onClick = {
                            onSelected(field)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ValidationErrorSupportingText(error: FilterValidationError?) {
    if (error == null) return
    Text(
        text = filterValidationErrorText(error),
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun filterValidationErrorText(error: FilterValidationError): String = when (error) {
    FilterValidationError.NAME_REQUIRED -> stringResource(R.string.filters_error_name_required)
    FilterValidationError.PATTERN_REQUIRED -> stringResource(R.string.filters_error_pattern_required)
    FilterValidationError.INVALID_REGEX -> stringResource(R.string.filters_error_invalid_regex)
    FilterValidationError.BOARDS_REQUIRED -> stringResource(R.string.filters_error_boards_required)
    FilterValidationError.INVALID_BOARD_CODE -> stringResource(R.string.filters_error_invalid_board)
}

@Composable
private fun filterFieldLabel(field: FilterField): String = stringResource(
    when (field) {
        FilterField.COMMENT -> R.string.filters_field_comment
        FilterField.SUBJECT -> R.string.filters_field_subject
        FilterField.AUTHOR -> R.string.filters_field_author
        FilterField.FILENAME -> R.string.filters_field_filename
        FilterField.EXTENSION -> R.string.filters_field_extension
        FilterField.MEDIA_TYPE -> R.string.filters_field_media_type
        FilterField.DIMENSIONS -> R.string.filters_field_dimensions
        FilterField.FILE_SIZE -> R.string.filters_field_file_size
        FilterField.ANY -> R.string.filters_field_any
    },
)

@Composable
internal fun filterActionLabel(action: FilterAction): String = stringResource(
    when (action) {
        FilterAction.HIDE -> R.string.filters_action_hide
        FilterAction.COLLAPSE -> R.string.filters_action_collapse
        FilterAction.HIGHLIGHT -> R.string.filters_action_highlight
    },
)

@Composable
private fun boardScopeLabel(rule: FilterRule): String = if (rule.appliesToAllBoards) {
    stringResource(R.string.filters_rule_all_boards)
} else {
    rule.boardCodes
        .map { code -> code.trim().trim('/').lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()
        .joinToString(", ") { code -> "/$code/" }
}

@Composable
private fun actionColors(action: FilterAction): Pair<Color, Color> = when (action) {
    FilterAction.HIDE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    FilterAction.COLLAPSE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    FilterAction.HIGHLIGHT -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
}
