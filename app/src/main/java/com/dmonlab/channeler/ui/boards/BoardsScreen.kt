package com.dmonlab.channeler.ui.boards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.Board
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.EmptyState
import com.dmonlab.channeler.ui.components.ExpressiveFilterChip
import com.dmonlab.channeler.ui.components.ExpressiveSearchField
import com.dmonlab.channeler.ui.components.ExpressiveSwitch
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

@Composable
fun BoardsRoute(
    onBoardClick: (boardCode: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BoardsViewModel = viewModel(factory = BoardsViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BoardsScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onCategorySelected = viewModel::onCategorySelected,
        onTogglePin = viewModel::onTogglePin,
        onBoardClick = onBoardClick,
        onClearFilters = viewModel::clearFilters,
        onShowNsfwBoardsChange = viewModel::setShowNsfwBoards,
        modifier = modifier,
    )
}

@Composable
fun BoardsScreen(
    uiState: BoardsUiState,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onTogglePin: (String) -> Unit,
    onBoardClick: (String) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
    onShowNsfwBoardsChange: (Boolean) -> Unit = {},
) {
    val motion = LocalMotionSpecs.current
    val chrome = LocalShellChromeInsets.current
    when {
        uiState.isLoading || uiState.boards.isEmpty() -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(top = chrome.top, bottom = chrome.bottom),
            ) {
                BoardSearchBar(
                    query = uiState.query,
                    onQueryChange = onQueryChange,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                AnimatedVisibility(
                    visible = uiState.showNsfwToggleOnHome,
                    enter = fadeIn(motion.fade()) + expandVertically(motion.snappy()),
                    exit = fadeOut(motion.fade()) + shrinkVertically(motion.snappy()),
                ) {
                    NsfwToggleRow(
                        showNsfwBoards = uiState.showNsfwBoards,
                        onShowNsfwBoardsChange = onShowNsfwBoardsChange,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                CategoryChips(
                    categories = uiState.categories,
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = onCategorySelected,
                )
                Spacer(Modifier.height(4.dp))

                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    EmptyBoardsState(
                        hasActiveFilters = uiState.hasActiveFilters,
                        onClearFilters = onClearFilters,
                    )
                }
            }
        }

        else -> {
            BoardsList(
                uiState = uiState,
                onQueryChange = onQueryChange,
                onCategorySelected = onCategorySelected,
                onShowNsfwBoardsChange = onShowNsfwBoardsChange,
                onTogglePin = onTogglePin,
                onBoardClick = onBoardClick,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun BoardSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveSearchField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = stringResource(R.string.boards_search_placeholder),
        modifier = modifier.padding(vertical = 8.dp),
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_clear_search),
                    )
                }
            }
        },
    )
}

@Composable
private fun NsfwToggleRow(
    showNsfwBoards: Boolean,
    onShowNsfwBoardsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionSpecs.current
    val containerColor by animateColorAsState(
        targetValue = if (showNsfwBoards) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = motion.smooth(),
        label = "nsfwToggleContainer",
    )
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = ExpressiveShapes.container,
        containerColor = containerColor,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        accentBorder = showNsfwBoards,
        accentIntensity = 0.55f,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.boards_show_nsfw),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ExpressiveSwitch(
                checked = showNsfwBoards,
                onCheckedChange = onShowNsfwBoardsChange,
            )
        }
    }
}

@Composable
private fun CategoryChips(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "category_all") {
            ExpressiveFilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text(stringResource(R.string.boards_filter_all)) },
            )
        }
        items(categories, key = { it }) { category ->
            ExpressiveFilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(category) },
            )
        }
    }
}

@Composable
private fun BoardsList(
    uiState: BoardsUiState,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onShowNsfwBoardsChange: (Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onBoardClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pinnedBoards = uiState.pinnedBoards
    val unpinnedBoards = uiState.unpinnedBoards
    val chrome = LocalShellChromeInsets.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = chrome.top + 4.dp,
            bottom = chrome.bottom + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "boards_search") {
            BoardSearchBar(
                query = uiState.query,
                onQueryChange = onQueryChange,
            )
        }
        if (uiState.showNsfwToggleOnHome) {
            item(key = "boards_nsfw_toggle") {
                NsfwToggleRow(
                    showNsfwBoards = uiState.showNsfwBoards,
                    onShowNsfwBoardsChange = onShowNsfwBoardsChange,
                )
            }
        }
        item(key = "boards_categories") {
            CategoryChips(
                categories = uiState.categories,
                selectedCategory = uiState.selectedCategory,
                onCategorySelected = onCategorySelected,
                contentPadding = PaddingValues(vertical = 4.dp),
            )
        }
        if (pinnedBoards.isNotEmpty()) {
            item(key = "header_pinned") {
                SectionHeader(
                    title = stringResource(R.string.boards_section_pinned),
                    count = pinnedBoards.size,
                )
            }
            items(
                items = pinnedBoards,
                key = { board -> "pinned_${board.code}" },
            ) { board ->
                BoardCard(
                    board = board,
                    onTogglePin = { onTogglePin(board.code) },
                    onClick = { onBoardClick(board.code) },
                )
            }
        }

        if (unpinnedBoards.isNotEmpty()) {
            item(key = "header_all") {
                SectionHeader(
                    title = uiState.selectedCategory
                        ?: stringResource(R.string.boards_section_all),
                    count = unpinnedBoards.size,
                )
            }
            items(
                items = unpinnedBoards,
                key = { board -> "board_${board.code}" },
            ) { board ->
                BoardCard(
                    board = board,
                    onTogglePin = { onTogglePin(board.code) },
                    onClick = { onBoardClick(board.code) },
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(ExpressiveShapes.pill)
                .background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        BadgeChip(
            text = count.toString(),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            textStyle = LocalAppTextStyles.current.numeric,
        )
    }
}

@Composable
private fun BoardCard(
    board: Board,
    onTogglePin: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionSpecs.current
    val shape = ExpressiveShapes.card
    val containerColor by animateColorAsState(
        targetValue = if (board.isPinned) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = motion.smooth(),
        label = "boardCardContainer",
    )
    val starTint by animateColorAsState(
        targetValue = if (board.isPinned) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motion.quick(),
        label = "boardStarTint",
    )
    val starScale by animateFloatAsState(
        targetValue = if (board.isPinned) 1.12f else 1f,
        animationSpec = motion.snappy(),
        label = "boardStarScale",
    )
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        containerColor = containerColor,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        accentBorder = board.isPinned,
        accentIntensity = 0.7f,
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoardCodeBadge(code = board.code)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = board.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (board.isNsfw) {
                        NsfwBadge()
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = board.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                BadgeChip(
                    text = board.category,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.graphicsLayer {
                    scaleX = starScale
                    scaleY = starScale
                },
            ) {
                Icon(
                    imageVector = if (board.isPinned) Icons.Filled.Star else Icons.Outlined.Star,
                    contentDescription = stringResource(
                        if (board.isPinned) R.string.action_unpin_board else R.string.action_pin_board,
                        board.code,
                    ),
                    tint = starTint,
                )
            }
        }
    }
}

@Composable
private fun BoardCodeBadge(code: String) {
    Surface(
        shape = ExpressiveShapes.pill,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "/$code/",
                style = LocalAppTextStyles.current.boardCode,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NsfwBadge() {
    Surface(
        shape = ExpressiveShapes.pill,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Text(
            text = stringResource(R.string.label_nsfw),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun EmptyBoardsState(
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
) {
    if (hasActiveFilters) {
        EmptyState(
            icon = Icons.Filled.Search,
            title = stringResource(R.string.boards_empty_title),
            message = stringResource(R.string.boards_empty_message),
            actionLabel = stringResource(R.string.boards_clear_filters),
            onAction = onClearFilters,
        )
    } else {
        EmptyState(
            icon = Icons.Filled.Search,
            title = stringResource(R.string.boards_empty_title),
            message = stringResource(R.string.boards_empty_message),
        )
    }
}
