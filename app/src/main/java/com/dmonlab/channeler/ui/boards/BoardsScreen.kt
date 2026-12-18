package com.dmonlab.channeler.ui.boards

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.ui.components.CategoryGrid
import com.dmonlab.channeler.ui.components.CategoryGridItem
import com.dmonlab.channeler.ui.components.ChannelerFilterChip
import com.dmonlab.channeler.ui.components.ChannelerListRow
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.HeroCard
import com.dmonlab.channeler.ui.components.SearchPillBar
import com.dmonlab.channeler.ui.components.SignaturePill
import com.dmonlab.channeler.ui.components.SignaturePillStyle
import com.dmonlab.channeler.ui.components.SkeletonCard
import com.dmonlab.channeler.ui.components.SummaryCard
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.CategorySlot
import com.dmonlab.channeler.ui.theme.ChannelerSpacing

@Composable
fun BoardsRoute(
    onBoardClick: (boardCode: String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenArchives: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: BoardsViewModel = viewModel(factory = BoardsViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BoardsScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onHomeTabSelected = viewModel::onHomeTabSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onTogglePin = viewModel::onTogglePin,
        onBoardClick = onBoardClick,
        onClearFilters = viewModel::clearFilters,
        onShowNsfwBoardsChange = viewModel::setShowNsfwBoards,
        onOpenArchives = onOpenArchives,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

@Composable
fun BoardsScreen(
    uiState: BoardsUiState,
    onQueryChange: (String) -> Unit,
    onHomeTabSelected: (BoardHomeTab) -> Unit = {},
    onCategorySelected: (String?) -> Unit,
    onTogglePin: (String) -> Unit,
    onBoardClick: (String) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
    onShowNsfwBoardsChange: (Boolean) -> Unit = {},
    onOpenArchives: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val chrome = LocalShellChromeInsets.current
    val categorySlotByLabel = uiState.categories.mapIndexed { index, category ->
        category to categorySlots[index % categorySlots.size]
    }.toMap()
    val categoryItems = uiState.categories.mapIndexed { index, category ->
        CategoryGridItem(
            slot = categorySlots[index % categorySlots.size],
            label = category,
            icon = categoryIcons[index % categoryIcons.size],
        )
    }
    val gridItems = if (categoryItems.size <= 5) {
        listOf(
            CategoryGridItem(
                slot = CategorySlot.MINT,
                label = stringResource(R.string.boards_filter_all),
                icon = Icons.Filled.Home,
            ),
        ) + categoryItems
    } else {
        categoryItems.take(6)
    }
    val scrollContentPadding = PaddingValues(
        start = ChannelerSpacing.screenPadding,
        end = ChannelerSpacing.screenPadding,
        top = chrome.top + ChannelerSpacing.xs,
        bottom = chrome.scrollContentBottomPadding(ChannelerSpacing.xl),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = scrollContentPadding,
        verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
    ) {
        item(key = "overview_search", contentType = "search") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
            ) {
                SearchPillBar(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    placeholder = stringResource(R.string.boards_search_placeholder),
                    modifier = Modifier.weight(1f),
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(ChannelerSpacing.minTouchTarget),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                )
                if (uiState.showNsfwToggleOnHome) {
                    NsfwToggleButton(
                        showNsfwBoards = uiState.showNsfwBoards,
                        onShowNsfwBoardsChange = onShowNsfwBoardsChange,
                    )
                }
            }
        }

        if (!uiState.isPinnedEmpty) {
        item(key = "overview_hero", contentType = "hero") {
            val pinnedCount = uiState.boards.count { it.isPinned }
            val statusLine = when {
                uiState.query.isNotBlank() -> stringResource(
                    R.string.boards_hero_search,
                    uiState.boards.size,
                    uiState.query.trim(),
                )

                uiState.selectedCategory != null -> stringResource(
                    R.string.boards_hero_category,
                    uiState.boards.size,
                    uiState.selectedCategory,
                )

                uiState.homeTab == BoardHomeTab.PINNED ->
                    stringResource(R.string.boards_hero_pinned, uiState.boards.size)

                else -> stringResource(R.string.boards_hero_boards, uiState.boards.size)
            }
            HeroCard(
                statusLine = statusLine,
                supportingText = stringResource(R.string.boards_hero_supporting),
                actions = {
                    if (uiState.pinnedAvailable) {
                        SignaturePill(
                            text = stringResource(
                                if (uiState.homeTab == BoardHomeTab.PINNED) {
                                    R.string.boards_tab_boards
                                } else {
                                    R.string.boards_tab_pinned
                                },
                            ),
                            onClick = {
                                onHomeTabSelected(
                                    if (uiState.homeTab == BoardHomeTab.PINNED) {
                                        BoardHomeTab.BOARDS
                                    } else {
                                        BoardHomeTab.PINNED
                                    },
                                )
                            },
                            style = SignaturePillStyle.TONAL,
                            compact = true,
                        )
                    }
                    SignaturePill(
                        text = stringResource(R.string.nav_archives),
                        onClick = onOpenArchives,
                        style = SignaturePillStyle.TONAL,
                        compact = true,
                    )
                },
            )
        }
        }

        if (!uiState.isPinnedEmpty) {
        item(key = "overview_summary", contentType = "summary") {
            SummaryCard(
                title = stringResource(R.string.boards_summary_title),
                value = if (uiState.hiddenBoardCount > 0) {
                    stringResource(R.string.boards_summary_hidden_value, uiState.hiddenBoardCount)
                } else {
                    stringResource(R.string.boards_summary_all_visible)
                },
                supportingText = if (uiState.hiddenBoardCount > 0) {
                    stringResource(R.string.boards_summary_hidden)
                } else {
                    stringResource(R.string.boards_summary_visible)
                },
            )
        }
        }

        if (uiState.categoriesEnabled && gridItems.isNotEmpty() && uiState.homeTab == BoardHomeTab.BOARDS) {
            item(key = "overview_categories", contentType = "categories") {
                Column(verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs)) {
                    Text(
                        text = stringResource(R.string.boards_categories_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val allLabel = stringResource(R.string.boards_filter_all)
                    CategoryGrid(
                        items = gridItems,
                        selectedLabel = uiState.selectedCategory ?: allLabel,
                        onSelect = { item ->
                            if (item.label == allLabel) {
                                onCategorySelected(null)
                            } else {
                                onCategorySelected(
                                    item.label.takeIf { it != uiState.selectedCategory },
                                )
                            }
                        },
                    )
                }
            }
        }

        item(key = "overview_tabs", contentType = "chips") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoardHomeTab.entries.forEach { tab ->
                    ChannelerFilterChip(
                        selected = uiState.homeTab == tab,
                        onClick = { onHomeTabSelected(tab) },
                        label = stringResource(
                            when (tab) {
                                BoardHomeTab.BOARDS -> R.string.boards_tab_boards
                                BoardHomeTab.PINNED -> R.string.boards_tab_pinned
                            },
                        ),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = uiState.boards.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        when {
            uiState.isLoading -> {
                items(3, key = { "skeleton_$it" }) {
                    SkeletonCard(height = 80.dp)
                }
            }

            uiState.isPinnedEmpty -> {
                item(key = "pinned_empty", contentType = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillParentMaxHeight(0.55f),
                    ) {
                        EmptyState(
                            icon = Icons.Outlined.Star,
                            title = stringResource(R.string.boards_pinned_empty_title),
                            message = stringResource(R.string.boards_pinned_empty_message),
                            actionLabel = stringResource(R.string.boards_pinned_browse_boards),
                            onAction = { onHomeTabSelected(BoardHomeTab.BOARDS) },
                        )
                    }
                }
            }

            uiState.boards.isEmpty() -> {
                item(key = "boards_empty", contentType = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillParentMaxHeight(0.55f),
                    ) {
                        EmptyState(
                            icon = Icons.Filled.Search,
                            title = stringResource(R.string.boards_empty_title),
                            message = stringResource(R.string.boards_empty_message),
                            actionLabel = if (uiState.hasActiveFilters) {
                                stringResource(R.string.boards_clear_filters)
                            } else {
                                null
                            },
                            onAction = if (uiState.hasActiveFilters) onClearFilters else null,
                        )
                    }
                }
            }

            else -> {
                if (uiState.categoriesEnabled && uiState.categories.isNotEmpty()) {
                    item(key = "category_chips", contentType = "chips") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
                        ) {
                            item(key = "category_all") {
                                ChannelerFilterChip(
                                    selected = uiState.selectedCategory == null,
                                    onClick = { onCategorySelected(null) },
                                    label = stringResource(R.string.boards_filter_all),
                                )
                            }
                            items(uiState.categories, key = { it }) { category ->
                                ChannelerFilterChip(
                                    selected = uiState.selectedCategory == category,
                                    onClick = { onCategorySelected(category) },
                                    label = category,
                                )
                            }
                        }
                    }
                }
                items(
                    items = uiState.boards,
                    key = { board -> board.code },
                    contentType = { "board" },
                ) { board ->
                    BoardRow(
                        board = board,
                        slot = categorySlotByLabel[board.category] ?: CategorySlot.MOONSTONE,
                        onTogglePin = { onTogglePin(board.code) },
                        onClick = { onBoardClick(board.code) },
                    )
                }
            }
        }
    }
}

private val categorySlots = listOf(
    CategorySlot.MINT,
    CategorySlot.CORAL,
    CategorySlot.IRIS,
    CategorySlot.PLUM,
    CategorySlot.GOLD,
    CategorySlot.MOONSTONE,
)

private val categoryIcons: List<ImageVector> = listOf(
    Icons.Filled.Home,
    Icons.Filled.Search,
    Icons.Filled.DateRange,
    Icons.Filled.PlayArrow,
    Icons.Filled.Star,
    Icons.Filled.Settings,
)

@Composable
private fun NsfwToggleButton(
    showNsfwBoards: Boolean,
    onShowNsfwBoardsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val description = stringResource(R.string.boards_show_nsfw)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(ChannelerSpacing.minTouchTarget)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) { onShowNsfwBoardsChange(!showNsfwBoards) }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (showNsfwBoards) scheme.primaryContainer else scheme.surfaceContainerHigh,
                )
                .indication(interactionSource, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "18+",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = if (showNsfwBoards) {
                    scheme.onPrimaryContainer
                } else {
                    scheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BoardRow(
    board: Board,
    slot: CategorySlot,
    onTogglePin: () -> Unit,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val nsfwLabel = if (board.isNsfw) stringResource(R.string.label_nsfw) else null
    val cleanedDescription = cleanBoardDescription(board.description, board.code, board.name)
    val subtitle = listOfNotNull(
        board.category.takeIf { it.isNotBlank() },
        nsfwLabel,
        cleanedDescription.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    ChannelerListRow(
        title = board.name,
        subtitle = subtitle,
        icon = Icons.Filled.Home,
        monogram = "/${board.code}/",
        slot = slot,
        onClick = onClick,
        trailing = {
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.size(ChannelerSpacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = if (board.isPinned) Icons.Filled.Star else Icons.Outlined.Star,
                    contentDescription = stringResource(
                        if (board.isPinned) R.string.action_unpin_board else R.string.action_pin_board,
                        board.code,
                    ),
                    tint = if (board.isPinned) scheme.primary else scheme.onSurfaceVariant,
                )
            }
        },
    )
}


/** Removes the repeated "/code/ - Name" quote prefix from 4chan board meta descriptions. */
private fun cleanBoardDescription(description: String, code: String, name: String): String {
    val trimmed = description.trim()
    val prefix = "\"/$code/ - $name\""
    if (!trimmed.startsWith(prefix)) return trimmed
    val remainder = trimmed.removePrefix(prefix).trim().removePrefix("is").trim()
    if (remainder.isEmpty()) return trimmed
    return remainder.replaceFirstChar { ch -> ch.uppercaseChar() }
}
