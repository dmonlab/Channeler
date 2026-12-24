package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.settings.ThreadPostSort
import com.dmonlab.channeler.ui.components.FloatingRefreshLayout
import com.dmonlab.channeler.ui.components.SortOption
import com.dmonlab.channeler.ui.components.expressiveSelectableMenuItemColors
import com.dmonlab.channeler.ui.components.rememberExpressiveMenuColors
import kotlinx.coroutines.delay

/**
 * Bottom-end thread actions trigger: a tonal overflow button that opens one M3 Expressive
 * grouped menu above it. The menu holds labelled thread actions, sort field and sort
 * direction in a single surface, so the pending posting/captcha pill keeps its full width
 * and no nested popups are ever shown.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ThreadOverflowMenu(
    isWatched: Boolean,
    isArchived: Boolean,
    postSort: ThreadPostSort,
    postSortDescending: Boolean,
    isRefreshing: Boolean,
    refreshSucceeded: Boolean,
    onToggleWatch: () -> Unit,
    onToggleArchive: () -> Unit,
    onPostSortSelected: (ThreadPostSort) -> Unit,
    onTogglePostSortDirection: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var refreshRequested by remember { mutableStateOf(false) }
    val menuColors = rememberExpressiveMenuColors()
    val itemColors = MenuDefaults.itemColors(textColor = menuColors.itemText)
    val selectableColors = expressiveSelectableMenuItemColors(menuColors)

    // Let the success tick register, then fold the menu away after a manual refresh.
    LaunchedEffect(isRefreshing, refreshSucceeded) {
        if (expanded && refreshRequested && !isRefreshing && refreshSucceeded) {
            delay(650L)
            if (expanded) expanded = false
        }
    }

    val moreLabel = stringResource(R.string.thread_actions_menu)
    val watchLabel = stringResource(
        if (isWatched) R.string.thread_action_unwatch else R.string.thread_action_watch,
    )
    val archiveLabel = stringResource(
        if (isArchived) R.string.thread_action_unarchive else R.string.thread_action_archive,
    )
    val refreshLabel = stringResource(
        if (isRefreshing) R.string.thread_auto_refresh_refreshing else R.string.thread_refresh,
    )
    val sortOptions = listOf(
        SortOption(ThreadPostSort.POST_ID, stringResource(R.string.thread_sort_post_id)),
        SortOption(ThreadPostSort.TIME, stringResource(R.string.thread_sort_time)),
    )
    val directionOptions = listOf(
        false to stringResource(R.string.thread_sort_ascending),
        true to stringResource(R.string.thread_sort_descending),
    )
    val groupCount = 3

    Box(modifier = modifier) {
        FilledTonalIconButton(
            onClick = {
                expanded = !expanded
                if (expanded) refreshRequested = false
            },
            modifier = Modifier.size(FloatingRefreshLayout.ButtonSize),
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = moreLabel,
            )
        }

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = groupCount),
                containerColor = menuColors.groupContainer,
            ) {
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onToggleWatch()
                    },
                    text = { MenuActionLabel(watchLabel) },
                    leadingIcon = { MenuActionIcon(Icons.Filled.Notifications) },
                    shape = MenuDefaults.itemShape(index = 0, count = 3).shape,
                    colors = itemColors,
                )
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onToggleArchive()
                    },
                    text = { MenuActionLabel(archiveLabel) },
                    leadingIcon = { MenuActionIcon(ThreadHeaderIcons.Archive) },
                    shape = MenuDefaults.itemShape(index = 1, count = 3).shape,
                    colors = itemColors,
                )
                DropdownMenuItem(
                    onClick = {
                        refreshRequested = true
                        onRefresh()
                    },
                    enabled = !isRefreshing,
                    text = { MenuActionLabel(refreshLabel) },
                    leadingIcon = {
                        when {
                            isRefreshing -> LoadingIndicator(
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                color = menuColors.itemIcon,
                            )

                            refreshSucceeded -> Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                tint = menuColors.itemIcon,
                            )

                            else -> MenuActionIcon(Icons.Filled.Refresh)
                        }
                    },
                    shape = MenuDefaults.itemShape(index = 2, count = 3).shape,
                    colors = itemColors,
                )
            }

            Spacer(Modifier.height(MenuDefaults.GroupSpacing))

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 1, count = groupCount),
                containerColor = menuColors.groupContainer,
            ) {
                sortOptions.forEachIndexed { index, option ->
                    SelectableDropdownMenuItem(
                        selected = option.value == postSort,
                        onClick = {
                            onPostSortSelected(option.value)
                            expanded = false
                        },
                        text = {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(index = index, count = sortOptions.size),
                        selectedLeadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                        colors = selectableColors,
                    )
                }
            }

            Spacer(Modifier.height(MenuDefaults.GroupSpacing))

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 2, count = groupCount),
                containerColor = menuColors.groupContainer,
            ) {
                directionOptions.forEachIndexed { index, (descending, label) ->
                    SelectableDropdownMenuItem(
                        selected = postSortDescending == descending,
                        onClick = {
                            if (descending != postSortDescending) {
                                onTogglePostSortDirection()
                            }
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
                            count = directionOptions.size,
                        ),
                        selectedLeadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                        colors = selectableColors,
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuActionLabel(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun MenuActionIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(MenuDefaults.LeadingIconSize),
        tint = rememberExpressiveMenuColors().itemIcon,
    )
}
