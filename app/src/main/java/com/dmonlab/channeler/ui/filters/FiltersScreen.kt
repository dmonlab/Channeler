package com.dmonlab.channeler.ui.filters

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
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
import com.dmonlab.channeler.data.filter.FilterRuleValidator
import com.dmonlab.channeler.data.filter.FilterValidationError
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.ChannelerTonalButton
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.SkeletonCard
import com.dmonlab.channeler.ui.components.TonalTextField
import com.dmonlab.channeler.ui.components.ExpressiveAlertDialog
import com.dmonlab.channeler.ui.components.ExpressiveSnackbar
import com.dmonlab.channeler.ui.components.ExpressiveSwitch
import com.dmonlab.channeler.ui.components.PillSegmentedSelector
import com.dmonlab.channeler.ui.components.expressiveSelectableMenuItemColors
import com.dmonlab.channeler.ui.components.rememberExpressiveMenuColors
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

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
    val chrome = LocalShellChromeInsets.current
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = chrome.top + 8.dp,
                            bottom = chrome.bottom,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonCard(height = 88.dp)
                    SkeletonCard(height = 88.dp)
                    SkeletonCard(height = 88.dp)
                }
            }

            uiState.isEmpty -> EmptyState(
                icon = Icons.Filled.Settings,
                title = stringResource(R.string.filters_empty_title),
                message = stringResource(R.string.filters_empty_message),
                actionLabel = stringResource(R.string.filters_empty_action),
                onAction = onAddClick,
                modifier = Modifier.padding(top = chrome.top, bottom = chrome.bottom),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = chrome.top + 4.dp,
                    bottom = chrome.scrollContentBottomPadding(24.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filters_header") {
                    FiltersHeader(
                        uiState = uiState,
                        onAddClick = onAddClick,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = chrome.scrollContentBottomPadding(8.dp)),
        ) { data ->
            ExpressiveSnackbar(data = data)
        }

        uiState.editor?.let { editor ->
            FilterEditorSheet(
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
            ExpressiveAlertDialog(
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
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(
                R.string.filters_summary,
                uiState.enabledRuleCount,
                uiState.rules.size,
            ),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        FilledTonalButton(
            onClick = onAddClick,
            shape = ExpressiveShapes.pill,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.filters_add), maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterRuleCard(
    rule: FilterRule,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val motion = LocalMotionSpecs.current
    val scheme = MaterialTheme.colorScheme
    val styles = LocalAppTextStyles.current
    val containerColor by animateColorAsState(
        targetValue = if (rule.isEnabled) {
            scheme.surfaceContainerLow
        } else {
            scheme.surfaceContainer
        },
        animationSpec = motion.smooth(),
        label = "filterCardContainer",
    )
    ExpressiveCard(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = containerColor,
        accentBorder = rule.isEnabled,
        accentIntensity = 0.5f,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            scheme.onSurface
                        } else {
                            scheme.onSurfaceVariant
                        },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = rule.pattern,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = scheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ExpressiveSwitch(
                    checked = rule.isEnabled,
                    onCheckedChange = { onToggle() },
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val actionColors = actionColors(rule.action)
                BadgeChip(
                    text = filterActionLabel(rule.action),
                    containerColor = actionColors.first,
                    contentColor = actionColors.second,
                    maxLines = 2,
                )
                BadgeChip(
                    text = if (rule.isRegex) {
                        stringResource(R.string.filters_rule_regex)
                    } else {
                        stringResource(R.string.filters_rule_keyword)
                    },
                )
                BadgeChip(
                    text = filterFieldLabel(rule.field),
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurfaceVariant,
                    maxLines = 2,
                )
                if (rule.appliesToAllBoards) {
                    BadgeChip(
                        text = stringResource(R.string.filters_rule_all_boards),
                        containerColor = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                    )
                } else {
                    rule.boardCodes
                        .map(FilterRuleValidator::normalizeBoardCode)
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .sorted()
                        .forEach { code ->
                            BadgeChip(
                                text = "/$code/",
                                containerColor = scheme.primaryContainer,
                                contentColor = scheme.onPrimaryContainer,
                                textStyle = styles.boardCode,
                            )
                        }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(
                    onClick = onEdit,
                    shape = ExpressiveShapes.pill,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.filters_edit), maxLines = 1)
                }
                TextButton(
                    onClick = onDelete,
                    shape = ExpressiveShapes.pill,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = scheme.error,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.filters_delete),
                        color = scheme.error,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterEditorSheet(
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
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        shape = ExpressiveShapes.sheet,
        contentWindowInsets = { WindowInsets.safeDrawing },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (editor.isEditing) {
                            R.string.filters_editor_edit_title
                        } else {
                            R.string.filters_editor_new_title
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TonalTextField(
                    value = editor.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    shape = ExpressiveShapes.container,
                    label = { Text(stringResource(R.string.filters_editor_name_label)) },
                    singleLine = true,
                    enabled = !isSaving,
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
                    ExpressiveSwitch(
                        checked = editor.isRegex,
                        onCheckedChange = onRegexChange,
                        enabled = !isSaving,
                    )
                    Text(
                        text = stringResource(R.string.filters_editor_regex_toggle),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }

                TonalTextField(
                    value = editor.pattern,
                    onValueChange = onPatternChange,
                    modifier = Modifier.fillMaxWidth(),
                    shape = ExpressiveShapes.container,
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
                    enabled = !isSaving,
                    isError = editor.patternError != null,
                    supportingText = {
                        ValidationErrorSupportingText(editor.patternError)
                    },
                )

                Text(
                    text = stringResource(R.string.filters_editor_regex_help),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )

                if (editor.field == FilterField.FILE_SIZE) {
                    Text(
                        text = stringResource(R.string.filters_editor_file_size_help),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (editor.field == FilterField.DIMENSIONS) {
                    Text(
                        text = stringResource(R.string.filters_editor_dimensions_help),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }

                FilterFieldDropdown(
                    selected = editor.field,
                    selectedLabel = filterFieldLabel(editor.field),
                    options = fieldOptions,
                    onSelected = onFieldSelected,
                    enabled = !isSaving,
                )

                Text(
                    text = stringResource(R.string.filters_editor_action_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                PillSegmentedSelector(
                    options = FilterAction.entries,
                    selected = editor.action,
                    label = { action -> filterActionLabel(action) },
                    onSelect = onActionSelected,
                    enabled = !isSaving,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveSwitch(
                        checked = editor.allBoards,
                        onCheckedChange = onAllBoardsChange,
                        enabled = !isSaving,
                    )
                    Text(
                        text = stringResource(R.string.filters_editor_all_boards),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (!editor.allBoards) {
                    TonalTextField(
                        value = editor.boardCodesInput,
                        onValueChange = onBoardCodesChange,
                        modifier = Modifier.fillMaxWidth(),
                        shape = ExpressiveShapes.container,
                        label = { Text(stringResource(R.string.filters_editor_boards_label)) },
                        placeholder = { Text(stringResource(R.string.filters_editor_boards_placeholder)) },
                        singleLine = true,
                        enabled = !isSaving,
                        isError = editor.boardError != null,
                        supportingText = {
                            ValidationErrorSupportingText(editor.boardError)
                        },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    shape = ExpressiveShapes.pill,
                ) {
                    Text(stringResource(R.string.filters_action_cancel))
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    shape = ExpressiveShapes.pill,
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
            }
        }
    }
}

@Composable
private fun FilterFieldDropdown(
    selected: FilterField,
    selectedLabel: String,
    options: List<Pair<FilterField, String>>,
    onSelected: (FilterField) -> Unit,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val menuColors = rememberExpressiveMenuColors()
    val itemColors = expressiveSelectableMenuItemColors(menuColors)
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.filters_editor_field_label),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Box {
            ChannelerTonalButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
            ) {
                Text(
                    text = selectedLabel,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                )
            }
            DropdownMenuPopup(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(index = 0, count = 1),
                    containerColor = menuColors.groupContainer,
                ) {
                    options.forEachIndexed { index, (field, label) ->
                        SelectableDropdownMenuItem(
                            selected = field == selected,
                            onClick = {
                                onSelected(field)
                                expanded = false
                            },
                            text = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            shapes = MenuDefaults.itemShape(
                                index = index,
                                count = options.size,
                            ),
                            selectedLeadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                )
                            },
                            colors = itemColors,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ValidationErrorSupportingText(error: FilterValidationError?) {
    if (error == null) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = filterValidationErrorText(error),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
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
private fun actionColors(action: FilterAction): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (action) {
        FilterAction.HIDE -> scheme.errorContainer to scheme.onErrorContainer
        FilterAction.COLLAPSE -> scheme.secondaryContainer to scheme.onSecondaryContainer
        FilterAction.HIGHLIGHT -> scheme.tertiaryContainer to scheme.onTertiaryContainer
    }
}
