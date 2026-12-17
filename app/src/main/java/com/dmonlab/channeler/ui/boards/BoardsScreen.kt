package com.dmonlab.channeler.ui.boards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.dmonlab.channeler.ui.navigation.LocalShellChromeInsets
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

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
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = chrome.top),
    ) {
        BoardsHeader(
            query = uiState.query,
            onQueryChange = onQueryChange,
            showNsfwToggle = uiState.showNsfwToggleOnHome,
            showNsfwBoards = uiState.showNsfwBoards,
            onShowNsfwBoardsChange = onShowNsfwBoardsChange,
            onOpenArchives = onOpenArchives,
            onOpenSettings = onOpenSettings,
        )
        HomeTabChips(
            selectedTab = uiState.homeTab,
            onTabSelected = onHomeTabSelected,
        )
        if (uiState.categoriesEnabled && uiState.categories.isNotEmpty()) {
            CategoryChips(
                categories = uiState.categories,
                selectedCategory = uiState.selectedCategory,
                onCategorySelected = onCategorySelected,
            )
        }
        Spacer(Modifier.height(4.dp))

        when {
            uiState.isLoading || uiState.boards.isEmpty() -> {
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.isPinnedEmpty) {
                    EmptyState(
                        icon = Icons.Outlined.Star,
                        title = stringResource(R.string.boards_pinned_empty_title),
                        message = stringResource(R.string.boards_pinned_empty_message),
                        actionLabel = stringResource(R.string.boards_pinned_browse_boards),
                        onAction = { onHomeTabSelected(BoardHomeTab.BOARDS) },
                    )
                } else {
                    EmptyBoardsState(
                        hasActiveFilters = uiState.hasActiveFilters,
                        onClearFilters = onClearFilters,
                    )
                }
            }

            else -> {
                BoardsList(
                    uiState = uiState,
                    onTogglePin = onTogglePin,
                    onBoardClick = onBoardClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BoardsHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    showNsfwToggle: Boolean,
    showNsfwBoards: Boolean,
    onShowNsfwBoardsChange: (Boolean) -> Unit,
    onOpenArchives: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = stringResource(R.string.boards_search_placeholder),
                modifier = Modifier.weight(1f),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.action_clear_search),
                            )
                        }
                    }
                },
            )
            if (showNsfwToggle) {
                NsfwCircleButton(
                    showNsfwBoards = showNsfwBoards,
                    onShowNsfwBoardsChange = onShowNsfwBoardsChange,
                )
            }
            CircleIconButton(
                icon = Icons.Filled.DateRange,
                contentDescription = stringResource(R.string.nav_archives),
                onClick = onOpenArchives,
            )
            CircleIconButton(
                icon = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.settings_open),
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun NsfwCircleButton(
    showNsfwBoards: Boolean,
    onShowNsfwBoardsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val description = stringResource(R.string.boards_show_nsfw)
    Surface(
        onClick = { onShowNsfwBoardsChange(!showNsfwBoards) },
        modifier = modifier
            .size(44.dp)
            .semantics { contentDescription = description },
        shape = CircleShape,
        color = if (showNsfwBoards) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (showNsfwBoards) {
            scheme.onPrimaryContainer
        } else {
            scheme.onSurfaceVariant
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (showNsfwBoards) scheme.primary else scheme.outlineVariant,
        ),
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "18+",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = scheme.surfaceContainerHigh,
        contentColor = scheme.onSurfaceVariant,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun HomeTabChips(
    selectedTab: BoardHomeTab,
    onTabSelected: (BoardHomeTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BoardHomeTab.entries.forEach { tab ->
            ExpressiveFilterChip(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                label = {
                    Text(
                        stringResource(
                            when (tab) {
                                BoardHomeTab.BOARDS -> R.string.boards_tab_boards
                                BoardHomeTab.PINNED -> R.string.boards_tab_pinned
                            },
                        ),
                    )
                },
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoardsList(
    uiState: BoardsUiState,
    onTogglePin: (String) -> Unit,
    onBoardClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalShellChromeInsets.current
    val motion = LocalMotionSpecs.current
    val headerTitle = uiState.selectedCategory ?: stringResource(
        if (uiState.homeTab == BoardHomeTab.PINNED) {
            R.string.boards_tab_pinned
        } else {
            R.string.boards_tab_boards
        },
    )
    val exitDirection = if (uiState.homeTab == BoardHomeTab.BOARDS) 1 else -1
    val displayedBoards = remember { mutableStateListOf<Board>() }
    val exitingCodes = remember { mutableStateMapOf<String, Boolean>() }
    val contextKey = Triple(uiState.homeTab, uiState.query, uiState.selectedCategory)
    var lastContextKey by remember { mutableStateOf(contextKey) }

    LaunchedEffect(contextKey, uiState.boards) {
        val incoming = uiState.boards
        if (contextKey != lastContextKey || displayedBoards.isEmpty()) {
            lastContextKey = contextKey
            exitingCodes.clear()
            displayedBoards.clear()
            displayedBoards.addAll(incoming)
            return@LaunchedEffect
        }
        val incomingByCode = incoming.associateBy { it.code }
        val incomingCodes = incomingByCode.keys
        exitingCodes.keys
            .filter { it in incomingCodes }
            .forEach { exitingCodes.remove(it) }
        displayedBoards
            .filter { it.code !in incomingCodes }
            .forEach { board ->
                if (exitingCodes[board.code] != true) exitingCodes[board.code] = true
            }
        val oldOrder = displayedBoards.toList()
        val oldCodes = oldOrder.mapTo(HashSet()) { it.code }
        displayedBoards.clear()
        oldOrder.forEach { old ->
            val updated = incomingByCode[old.code]
            when {
                updated != null -> displayedBoards.add(updated)
                exitingCodes[old.code] == true -> displayedBoards.add(old)
            }
        }
        incoming.forEach { board ->
            if (board.code !in oldCodes) displayedBoards.add(board)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = chrome.scrollContentBottomPadding(24.dp),
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "boards_header", contentType = "header") {
            SectionHeader(
                title = headerTitle,
                count = displayedBoards.size,
                modifier = Modifier.animateItemPlacement(animationSpec = motion.emphasized()),
            )
        }
        items(
            items = displayedBoards,
            key = { board -> board.code },
            contentType = { "board" },
        ) { board ->
            AnimatedBoardRow(
                board = board,
                exiting = exitingCodes[board.code] == true,
                exitDirection = exitDirection,
                showCategory = uiState.categoriesEnabled,
                onTogglePin = { onTogglePin(board.code) },
                onClick = { onBoardClick(board.code) },
                onExitFinished = { code ->
                    exitingCodes.remove(code)
                    displayedBoards.removeAll { it.code == code }
                },
                modifier = Modifier.animateItemPlacement(animationSpec = motion.emphasized()),
            )
        }
    }
}

@Composable
private fun AnimatedBoardRow(
    board: Board,
    exiting: Boolean,
    exitDirection: Int,
    showCategory: Boolean,
    onTogglePin: () -> Unit,
    onClick: () -> Unit,
    onExitFinished: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionSpecs.current
    val visibleState = remember(board.code) { MutableTransitionState(false) }
    LaunchedEffect(exiting) {
        visibleState.targetState = !exiting
    }
    LaunchedEffect(visibleState.isIdle, visibleState.currentState) {
        if (visibleState.isIdle && !visibleState.currentState) {
            onExitFinished(board.code)
        }
    }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = slideInHorizontally(animationSpec = motion.emphasized()) { width ->
            -exitDirection * width
        } + fadeIn(animationSpec = motion.fade()),
        exit = slideOutHorizontally(animationSpec = motion.snappy()) { width ->
            exitDirection * width
        } + fadeOut(animationSpec = motion.fade()),
        modifier = modifier,
    ) {
        BoardCard(
            board = board,
            showCategory = showCategory,
            onTogglePin = onTogglePin,
            onClick = onClick,
        )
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
    showCategory: Boolean,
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
        borderColor = MaterialTheme.colorScheme.outlineVariant,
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
                if (showCategory && board.category.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    BadgeChip(
                        text = board.category,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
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
