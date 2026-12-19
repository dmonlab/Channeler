package com.dmonlab.channeler.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.BoardCategory
import com.dmonlab.channeler.data.settings.BoardVisibility
import com.dmonlab.channeler.ui.components.CategoryTagChip
import com.dmonlab.channeler.ui.components.ExpressiveSwitch
import com.dmonlab.channeler.ui.components.TonalTextField
import com.dmonlab.channeler.ui.theme.CategorySlot
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

/**
 * Focused board-tag settings page: enable switch, category creation and wrapping tag
 * chips, then a searchable full-page board assignment list. No nested scrolling boxes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoardTagsSettingsPage(
    boards: List<Board>,
    categories: List<BoardCategory>,
    categoriesEnabled: Boolean,
    assignedBoardCount: Int,
    onCategoriesEnabledChange: (Boolean) -> Unit,
    onAddCategory: (String) -> Unit,
    onRemoveCategory: (String) -> Unit,
    onToggleBoardInCategory: (String, String) -> Unit,
    onResetCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var newTagName by rememberSaveable { mutableStateOf("") }
    var selectedTagName by rememberSaveable { mutableStateOf<String?>(null) }
    var boardQuery by rememberSaveable { mutableStateOf("") }
    val selectedCategory = categories.firstOrNull { it.name == selectedTagName }
        ?: categories.firstOrNull()
    val tagSlots = CategorySlot.entries

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TagSettingsCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCategoriesEnabledChange(!categoriesEnabled) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_show_board_categories),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_show_board_categories_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                ExpressiveSwitch(
                    checked = categoriesEnabled,
                    onCheckedChange = onCategoriesEnabledChange,
                )
            }
        }

        TagSettingsCard {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_board_tags_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TonalTextField(
                        value = newTagName,
                        onValueChange = { value ->
                            newTagName = value.take(AppSettings.MAX_BOARD_CATEGORY_NAME_LENGTH)
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = {
                            Text(stringResource(R.string.settings_board_categories_add_label))
                        },
                    )
                    FilledTonalButton(
                        onClick = {
                            val name = newTagName.trim()
                            if (name.isNotEmpty()) {
                                onAddCategory(name)
                                selectedTagName = name
                                newTagName = ""
                            }
                        },
                        enabled = newTagName.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.settings_board_categories_add_action))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            R.string.settings_board_tags_count,
                            categories.size,
                            assignedBoardCount,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onResetCategories) {
                        Text(stringResource(R.string.settings_board_tags_reset))
                    }
                }
                if (categories.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_board_tags_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        categories.forEachIndexed { index, category ->
                            CategoryTagChip(
                                selected = selectedCategory?.name == category.name,
                                onClick = { selectedTagName = category.name },
                                label = category.name,
                                slot = tagSlots[index % tagSlots.size],
                            )
                        }
                    }
                    if (selectedCategory != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.settings_board_tags_remove_hint,
                                    selectedCategory.name,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    onRemoveCategory(selectedCategory.name)
                                    selectedTagName = null
                                },
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_board_tags_remove),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedCategory != null) {
            TagSettingsCard {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.settings_board_tags_boards_in,
                                selectedCategory.name,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_board_tags_boards_help),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TonalTextField(
                            value = boardQuery,
                            onValueChange = { boardQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = {
                                Text(stringResource(R.string.settings_board_tags_search))
                            },
                        )
                    }
                    val normalizedQuery = boardQuery.trim()
                    val filteredBoards = boards.filter { board ->
                        normalizedQuery.isEmpty() ||
                            board.code.contains(normalizedQuery, ignoreCase = true) ||
                            board.name.contains(normalizedQuery, ignoreCase = true)
                    }
                    if (filteredBoards.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_board_tags_no_matches),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    } else {
                        filteredBoards.forEach { board ->
                            val code = BoardVisibility.normalizeCode(board.code)
                            val inTag = code in selectedCategory.boardCodes
                            val currentTag = categories.firstOrNull {
                                code in it.boardCodes
                            }?.name
                            val subtitle = when {
                                inTag -> stringResource(R.string.settings_board_tags_in_this)
                                currentTag != null -> stringResource(
                                    R.string.settings_board_tags_current,
                                    currentTag,
                                )
                                else -> stringResource(R.string.settings_board_tags_unassigned)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Switch) {
                                        onToggleBoardInCategory(
                                            selectedCategory.name,
                                            board.code,
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "/${board.code}/ ${board.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                ExpressiveSwitch(
                                    checked = inTag,
                                    onCheckedChange = {
                                        onToggleBoardInCategory(
                                            selectedCategory.name,
                                            board.code,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagSettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.cardLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 4.dp),
        content = content,
    )
}
