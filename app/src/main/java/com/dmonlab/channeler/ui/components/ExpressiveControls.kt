package com.dmonlab.channeler.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SelectableMenuItemColors
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.theme.ChannelerSpacing
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.contrastRatio
import com.dmonlab.channeler.ui.theme.relativeLuminance

/**
 * Stock Material 3 Expressive single-choice segmented button row.
 *
 * Segmented buttons cannot reflow inside a single row, so when labels would overflow
 * their equal-width segments (narrow windows, large font/UI scale) this falls back to
 * a full-width vertical radio list using stock Material 3 [RadioButton] rows.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> PillSegmentedSelector(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    // SegmentedButton horizontal content padding (12.dp start + 12.dp end) plus the
    // space reserved for the selected check icon (18.dp) and its 8.dp gap.
    val horizontalPadding = 24.dp
    val selectedIconAllowance = 26.dp
    val totalHorizontalAllowance = horizontalPadding + selectedIconAllowance

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val labels = options.map { label(it) }
        val itemWidth = maxWidth / options.size.coerceAtLeast(1)
        val labelWidthPx = with(density) {
            (itemWidth - totalHorizontalAllowance).coerceAtLeast(0.dp).roundToPx()
        }
        // Any option can become selected, and a fixed single-row segmented button cannot
        // reflow its label, so require every label to fit on one line with the icon space.
        val maxLabelHeightPx = with(density) { 36.dp.roundToPx() }
        val needsVerticalLayout = options.size > 1 && (
            labelWidthPx <= 0 || labels.any { text ->
                val layout = textMeasurer.measure(
                    text = AnnotatedString(text),
                    style = labelStyle,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = labelWidthPx),
                    layoutDirection = layoutDirection,
                    density = density,
                )
                layout.lineCount > 1 ||
                    layout.size.height > maxLabelHeightPx ||
                    layout.hasVisualOverflow ||
                    layout.didOverflowWidth ||
                    (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
            }
            )

        if (needsVerticalLayout) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                options.forEachIndexed { index, option ->
                    val isSelected = option == selected
                    val scheme = MaterialTheme.colorScheme
                    val container = if (isSelected) {
                        scheme.secondaryContainer
                    } else {
                        scheme.surfaceContainerHigh
                    }
                    val content = if (isSelected) {
                        scheme.onSecondaryContainer
                    } else {
                        scheme.onSurface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ChannelerSpacing.minTouchTarget)
                            .clip(ExpressiveShapes.card)
                            .background(container)
                            .selectable(
                                selected = isSelected,
                                enabled = enabled,
                                role = Role.RadioButton,
                                onClick = { onSelect(option) },
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            enabled = enabled,
                        )
                        Text(
                            text = labels[index],
                            style = labelStyle,
                            color = content,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        } else {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                options.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = options.size,
                        ),
                        enabled = enabled,
                        modifier = Modifier.fillMaxHeight(),
                        label = {
                            Text(
                                text = labels[index],
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
    }
}

/**
 * Contrast-checked scheme roles for Material 3 Expressive grouped menus.
 *
 * The group container uses [ColorScheme.surfaceContainerHigh] so the menu surface stays
 * distinguishable from both the page and regular cards in light, dark and dynamic
 * schemes. The selected item container is picked from scheme role pairs with >= 4.5:1
 * content contrast and a luminance that matches the active dark/light surface, avoiding
 * glaring light selected pills in dark menus under dynamic colour.
 */
@Immutable
data class ExpressiveMenuColors(
    val groupContainer: Color,
    val itemText: Color,
    val itemIcon: Color,
    val selectedContainer: Color,
    val selectedContent: Color,
)

@Composable
fun rememberExpressiveMenuColors(): ExpressiveMenuColors {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) { resolveExpressiveMenuColors(scheme) }
}

fun resolveExpressiveMenuColors(scheme: ColorScheme): ExpressiveMenuColors {
    val groupContainer = scheme.surfaceContainerHigh
    val darkSurface = scheme.surface.relativeLuminance() < 0.5f
    val candidates = listOf(
        scheme.secondaryContainer to scheme.onSecondaryContainer,
        scheme.primaryContainer to scheme.onPrimaryContainer,
        scheme.tertiaryContainer to scheme.onTertiaryContainer,
        scheme.surfaceContainerHighest to scheme.onSurface,
    )
    val selected = candidates.firstOrNull { (container, content) ->
        val luminance = container.relativeLuminance()
        val fitsSurface = if (darkSurface) luminance <= 0.35f else luminance >= 0.55f
        fitsSurface && contrastRatio(container, content) >= 4.5f
    } ?: candidates.maxByOrNull { (container, content) ->
        val luminance = container.relativeLuminance()
        val surfaceFit = if (darkSurface) 1f - luminance else luminance
        contrastRatio(container, content).coerceAtMost(4.5f) + surfaceFit
    }!!
    return ExpressiveMenuColors(
        groupContainer = groupContainer,
        itemText = scheme.onSurface,
        itemIcon = scheme.onSurfaceVariant,
        selectedContainer = selected.first,
        selectedContent = selected.second,
    )
}

@Composable
fun expressiveSelectableMenuItemColors(
    menuColors: ExpressiveMenuColors,
): SelectableMenuItemColors = MenuDefaults.selectableItemColors(
    textColor = menuColors.itemText,
    containerColor = menuColors.groupContainer,
    leadingIconColor = menuColors.itemIcon,
    trailingContentColor = menuColors.itemIcon,
    disabledContainerColor = menuColors.groupContainer,
    selectedContainerColor = menuColors.selectedContainer,
    selectedTextColor = menuColors.selectedContent,
    selectedLeadingIconColor = menuColors.selectedContent,
    selectedTrailingContentColor = menuColors.selectedContent,
)

/**
 * Stock Material 3 Expressive dropdown selector: a tonal button showing the current
 * value that opens a grouped selectable menu. Unlike a horizontal chip row it never
 * clips options on narrow windows or large font scales.
 */
@Composable
fun <T> ExpressiveDropdownSelector(
    selected: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val labels = options.map { label(it) }
    val menuColors = rememberExpressiveMenuColors()
    Box(modifier = modifier.fillMaxWidth()) {
        FilledTonalButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        ) {
            Text(
                text = labels[options.indexOf(selected).takeIf { it >= 0 } ?: 0],
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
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
                options.forEachIndexed { index, option ->
                    SelectableDropdownMenuItem(
                        selected = option == selected,
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                        text = {
                            Text(
                                text = labels[index],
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
                        colors = expressiveSelectableMenuItemColors(menuColors),
                    )
                }
            }
        }
    }
}

/** One action row in a grouped Material 3 Expressive overflow menu. */
data class ExpressiveMenuAction(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
)

/**
 * Stock grouped expressive menu content for non-selectable overflow actions. Keeps the
 * group and item shapes/colors resolve from the active Material 3 Expressive scheme.
 */
@Composable
fun ExpressiveActionMenuContent(
    actions: List<ExpressiveMenuAction>,
    onDismiss: () -> Unit,
) {
    if (actions.isEmpty()) return
    val menuColors = rememberExpressiveMenuColors()
    DropdownMenuGroup(
        shapes = MenuDefaults.groupShape(index = 0, count = 1),
        containerColor = menuColors.groupContainer,
    ) {
        actions.forEachIndexed { index, action ->
            val colors = if (action.destructive) {
                MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.error)
            } else {
                MenuDefaults.itemColors(textColor = menuColors.itemText)
            }
            DropdownMenuItem(
                onClick = {
                    onDismiss()
                    action.onClick()
                },
                text = {
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                shape = MenuDefaults.itemShape(index = index, count = actions.size).shape,
                enabled = action.enabled,
                colors = colors,
            )
        }
    }
}

/** Display label for minute-based interval options: `30 min`, `1 hour`, `2 hours`. */
@Composable
fun formatIntervalLabel(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) {
        val hours = minutes / 60
        if (hours == 1) {
            stringResource(R.string.time_interval_hour)
        } else {
            stringResource(R.string.time_interval_hours, hours)
        }
    } else {
        stringResource(R.string.time_interval_minutes, minutes)
    }

/** Stock Material 3 Expressive filled icon toggle button. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCircleIconChip(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    FilledIconToggleButton(
        checked = active,
        onCheckedChange = { onClick() },
        shapes = IconButtonDefaults.toggleableShapes(),
        modifier = modifier,
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Stock Material 3 switch with default Material color roles. */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

/** Stock Material 3 Expressive filter chip with corner-morphing shapes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        shapes = FilterChipDefaults.shapes(),
        modifier = modifier,
        enabled = enabled,
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
    )
}

/** Grouped tonal section card with header icon and collapsible content. */
@Composable
fun ExpressiveSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = LocalMotionSpecs.current
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ChannelerSpacing.screenPadding, vertical = 6.dp),
    ) {
        val headerModifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ChannelerSpacing.minTouchTarget)
            .padding(horizontal = 4.dp)
            .then(
                if (onExpandedChange != null) {
                    Modifier.clickable { onExpandedChange(!expanded) }
                } else {
                    Modifier
                },
            )
        Row(
            modifier = headerModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(ExpressiveShapes.iconTile)
                    .background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(ChannelerSpacing.sm))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (onExpandedChange != null) {
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = motion.expressiveReveal()) +
                fadeIn(animationSpec = motion.fade()),
            exit = shrinkVertically(animationSpec = motion.snappy()) +
                fadeOut(animationSpec = motion.fade()),
        ) {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.card,
                containerColor = scheme.surfaceContainerLow,
                contentPadding = PaddingValues(vertical = 6.dp),
                content = { content() },
            )
        }
    }
}

/** Stock Material 3 tonal search field used by Boards, Catalog and list surfaces. */
@Composable
fun ExpressiveSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector = Icons.Filled.Search,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val textState = rememberSyncedTextFieldState(value, onValueChange)
    TextField(
        state = textState,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        },
        trailingIcon = trailingIcon,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = ExpressiveShapes.pill,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = scheme.surfaceContainerHighest,
            unfocusedContainerColor = scheme.surfaceContainerHigh,
            disabledContainerColor = scheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

/** Stock Material 3 snackbar. */
@Composable
fun ExpressiveSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
) {
    Snackbar(
        snackbarData = data,
        modifier = modifier,
    )
}

enum class RefreshButtonState {
    IDLE,
    REFRESHING,
    SUCCEEDED,
}

/** Stock Material 3 Expressive tonal icon button with Material loading indicator. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingRefreshButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    state: RefreshButtonState = RefreshButtonState.IDLE,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.size(FloatingRefreshLayout.ButtonSize),
        enabled = state != RefreshButtonState.REFRESHING,
        shapes = IconButtonDefaults.shapes(),
    ) {
        when (state) {
            RefreshButtonState.REFRESHING -> LoadingIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )

            RefreshButtonState.SUCCEEDED -> Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.refresh_complete),
                modifier = Modifier.size(24.dp),
            )

            RefreshButtonState.IDLE -> Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Primary action using the stock Material 3 Extended Floating Action Button. */
@Composable
fun FloatingPillButton(
    onClick: () -> Unit,
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") contentDescription: String? = null,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        },
        text = { Text(text = text, maxLines = 1) },
    )
}
