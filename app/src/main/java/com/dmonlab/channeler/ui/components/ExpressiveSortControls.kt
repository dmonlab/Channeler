package com.dmonlab.channeler.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

/** One selectable sort field with its already-resolved display label. */
data class SortOption<T>(val value: T, val label: String)

/**
 * Shared Material 3 Expressive sort pill used by both the Board / threads page and the
 * Thread replies page. The field options and order direction live in one menu.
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
    val motion = LocalMotionSpecs.current
    val scheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (expanded) scheme.primaryContainer else scheme.secondaryContainer,
        animationSpec = motion.smooth(),
        label = "sortPillContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (expanded) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
        animationSpec = motion.smooth(),
        label = "sortPillContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) scheme.primary else scheme.outlineVariant,
        animationSpec = motion.smooth(),
        label = "sortPillBorder",
    )

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = ExpressiveShapes.pill,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
        DropdownMenu(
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

/** Shared dropdown content for selecting both the sort field and order direction. */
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
    val scheme = MaterialTheme.colorScheme
    options.forEach { option ->
        DropdownMenuItem(
            text = { Text(option.label) },
            leadingIcon = {
                if (option.value == selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = scheme.primary,
                    )
                }
            },
            onClick = {
                onSelect(option.value)
                onDismiss()
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        )
    }
    HorizontalDivider()
    DropdownMenuItem(
        text = { Text(ascendingLabel) },
        leadingIcon = {
            if (!descending) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = scheme.primary,
                )
            }
        },
        onClick = {
            onDirectionSelected(false)
            onDismiss()
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    )
    DropdownMenuItem(
        text = { Text(descendingLabel) },
        leadingIcon = {
            if (descending) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = scheme.primary,
                )
            }
        },
        onClick = {
            onDirectionSelected(true)
            onDismiss()
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    )
}
