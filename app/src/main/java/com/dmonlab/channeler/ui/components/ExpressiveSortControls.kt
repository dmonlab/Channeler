package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

/** One selectable sort field with its already-resolved display label. */
data class SortOption<T>(val value: T, val label: String)

/**
 * Shared Material 3 Expressive sort pill used by both the Board / threads page and the
 * Thread replies page. The field options and order direction live in one grouped menu
 * with expressive selectable items and rounded group containers.
 */
@Composable
fun <T> ExpressiveSortPill(
    selected: T,
    options: List<SortOption<T>>,
    selectedLabel: String,
    descending: Boolean,
    ascendingLabel: String,
    descendingLabel: String,
    onSelect: (T) -> Unit,
    onDirectionSelected: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        FilledTonalButton(
            onClick = { expanded = true },
            shape = ExpressiveShapes.pill,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.List,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            ExpressiveSortMenuContent(
                selected = selected,
                options = options,
                descending = descending,
                ascendingLabel = ascendingLabel,
                descendingLabel = descendingLabel,
                onSelect = onSelect,
                onDirectionSelected = onDirectionSelected,
                onDismiss = { expanded = false },
            )
        }
    }
}

/** Shared expressive dropdown content for selecting both sort field and order direction. */
@Composable
fun <T> ExpressiveSortMenuContent(
    selected: T,
    options: List<SortOption<T>>,
    descending: Boolean,
    ascendingLabel: String,
    descendingLabel: String,
    onSelect: (T) -> Unit,
    onDirectionSelected: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val groupCount = 2
    val directionOptions = listOf(
        ascendingLabel to false,
        descendingLabel to true,
    )
    val menuColors = rememberExpressiveMenuColors()
    val itemColors = expressiveSelectableMenuItemColors(menuColors)
    DropdownMenuGroup(
        shapes = MenuDefaults.groupShape(index = 0, count = groupCount),
        containerColor = menuColors.groupContainer,
    ) {
        options.forEachIndexed { index, option ->
            SelectableDropdownMenuItem(
                selected = option.value == selected,
                onClick = {
                    onSelect(option.value)
                    onDismiss()
                },
                text = {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                shapes = MenuDefaults.itemShape(index = index, count = options.size),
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
    Spacer(Modifier.height(MenuDefaults.GroupSpacing))
    DropdownMenuGroup(
        shapes = MenuDefaults.groupShape(index = 1, count = groupCount),
        containerColor = menuColors.groupContainer,
    ) {
        directionOptions.forEachIndexed { index, (label, directionDescending) ->
            SelectableDropdownMenuItem(
                selected = descending == directionDescending,
                onClick = {
                    onDirectionSelected(directionDescending)
                    onDismiss()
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
                colors = itemColors,
            )
        }
    }
}
