package com.dmonlab.channeler.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.theme.CategorySlot
import com.dmonlab.channeler.ui.theme.ChannelerSpacing
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.LocalSignaturePalette

/** Keeps a legacy String-based controlled field synced with the state-based input APIs. */
@Composable
internal fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { text ->
            if (text != currentValue) currentOnValueChange(text)
        }
    }
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    return state
}

/** Stock Material 3 tonal search bar: 56dp visual minimum, pill shape, leading icon. */
@Composable
fun SearchPillBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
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
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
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

/** Hero/banner card built on the stock Material 3 tonal Card surface. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroCard(
    statusLine: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    eyebrow: String? = null,
    actions: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ChannelerSpacing.heroMinHeight),
        shape = ExpressiveShapes.hero,
        colors = CardDefaults.cardColors(
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(ChannelerSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
        ) {
            if (!eyebrow.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SparkleGlyph(size = 16.dp)
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onPrimaryContainer,
                    )
                }
            }
            Text(
                text = statusLine,
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onPrimaryContainer,
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onPrimaryContainer.copy(alpha = 0.86f),
                )
            }
            if (actions != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
                ) {
                    actions()
                }
            }
        }
    }
}

/** Stock Material 3 linear progress indicator. */
@Composable
fun ChannelerProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val clamped = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    LinearProgressIndicator(
        progress = { clamped },
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        color = scheme.primary,
        trackColor = scheme.surfaceContainerHighest,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/** Summary/metric card: 76dp minimum, wrapping title/value, real progress fraction. */
@Composable
fun SummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    progress: Float? = null,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = ExpressiveShapes.cardLarge
    val container = scheme.surfaceContainerHigh
    val base = modifier
        .fillMaxWidth()
        .heightIn(min = ChannelerSpacing.summaryMinHeight)
        .clip(shape)
        .background(container)
    val interactive = if (onClick != null) {
        base.clickable(role = Role.Button, onClick = onClick)
    } else {
        base
    }
    Column(
        modifier = interactive.padding(ChannelerSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurfaceVariant,
            )
        }
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        if (progress != null) {
            ChannelerProgressBar(progress = progress)
        }
    }
}

/** Category card with palette-driven squircle tile and one static sparkle accent. */
@Composable
fun CategoryCard(
    slot: CategorySlot,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    horizontal: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = LocalSignaturePalette.current
    val colors = palette.category(slot)
    val shape = ExpressiveShapes.card
    val base = modifier
        .clip(shape)
        .background(colors.container)
        .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
        .semantics {
            role = Role.Button
            contentDescription = label
            this.selected = selected
        }
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    if (horizontal) {
        Row(
            modifier = base
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(ChannelerSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
        ) {
            CategoryIconTile(colors = colors, icon = icon, size = 40.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onContainer,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.onContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
            SparkleGlyph(size = 16.dp)
        }
    } else {
        Column(
            modifier = base
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .padding(ChannelerSpacing.sm),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CategoryIconTile(colors = colors, icon = icon, size = 40.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.onContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    SparkleGlyph(size = 16.dp)
                }
            }
            Spacer(Modifier.height(ChannelerSpacing.xs))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CategoryIconTile(
    colors: com.dmonlab.channeler.ui.theme.CategoryColors,
    icon: ImageVector,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(ExpressiveShapes.iconTile)
            .background(colors.onContainer.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onContainer,
            modifier = Modifier.size(22.dp),
        )
    }
}

data class CategoryGridItem(
    val slot: CategorySlot,
    val label: String,
    val icon: ImageVector,
)

/** Adaptive category grid: 3 columns -> 2 -> horizontal tiles at high font scale. */
@Composable
fun CategoryGrid(
    items: List<CategoryGridItem>,
    onSelect: (CategoryGridItem) -> Unit,
    modifier: Modifier = Modifier,
    selectedLabel: String? = null,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val layout = categoryGridLayout(
            fontScale = density.fontScale,
            widthDp = maxWidth.value,
        )
        Column(verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.categoryGap)) {
            items.chunked(layout.columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.categoryGap),
                ) {
                    rowItems.forEach { item ->
                        CategoryCard(
                            slot = item.slot,
                            label = item.label,
                            icon = item.icon,
                            selected = item.label == selectedLabel,
                            horizontal = layout.horizontalTiles,
                            onClick = { onSelect(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(layout.columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Shared icon tile resolving colors from the active category palette. */
@Composable
fun ChannelerIconTile(
    slot: CategorySlot?,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    selected: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalSignaturePalette.current
    val container = if (slot != null) {
        palette.category(slot).container
    } else if (selected) {
        scheme.primaryContainer
    } else {
        scheme.surfaceContainerHigh
    }
    val content = if (slot != null) {
        palette.category(slot).onContainer
    } else if (selected) {
        scheme.onPrimaryContainer
    } else {
        scheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(ExpressiveShapes.iconTile)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(if (size >= 44.dp) 24.dp else 20.dp),
        )
    }
}

/** Category-colored monogram tile for boards and compact text identifiers. */
@Composable
fun ChannelerMonogramTile(
    monogram: String,
    slot: CategorySlot?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 44.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalSignaturePalette.current
    val container = if (slot != null) {
        palette.category(slot).container
    } else if (selected) {
        scheme.primaryContainer
    } else {
        scheme.surfaceContainerHigh
    }
    val content = if (slot != null) {
        palette.category(slot).onContainer
    } else if (selected) {
        scheme.onPrimaryContainer
    } else {
        scheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(ExpressiveShapes.iconTile)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = monogram,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = content,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

/** List row: 64dp minimum, icon tile, title/metadata, check for selected, trailing slot. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChannelerListRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    slot: CategorySlot? = null,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    monogram: String? = null,
    titleBadge: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    val shape = ExpressiveShapes.card
    val container = if (selected) scheme.primaryContainer else scheme.surfaceContainerLow
    val content = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    val secondary = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.78f) else scheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ChannelerSpacing.listRowMinHeight)
            .clip(shape)
            .background(container)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(
                start = ChannelerSpacing.sm,
                end = ChannelerSpacing.xs,
                top = ChannelerSpacing.sm,
                bottom = ChannelerSpacing.sm,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
    ) {
        if (monogram != null) {
            ChannelerMonogramTile(
                monogram = monogram,
                slot = slot,
                selected = selected,
            )
        } else {
            ChannelerIconTile(slot = slot, icon = icon, selected = selected)
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                titleBadge?.invoke()
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.action_selected),
                tint = content,
                modifier = Modifier.size(20.dp),
            )
        }
        trailing()
    }
}

/** Stock Material 3 Expressive filter chip with corner-morphing shapes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChannelerFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, maxLines = 1, softWrap = false) },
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

/** Category tag chip using the stock Material 3 Expressive filter chip. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoryTagChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    @Suppress("UNUSED_PARAMETER") slot: CategorySlot,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, maxLines = 1, softWrap = false) },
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

/** Collection/shortcut chip using the stock Material 3 assist chip. */
@Composable
fun CollectionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    AssistChip(
        onClick = onClick,
        modifier = modifier,
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                if (count != null) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }
        },
    )
}

data class BottomBarDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/** Stock Material 3 Expressive short navigation bar with up to four destinations. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChannelerBottomBar(
    destinations: List<BottomBarDestination>,
    activeRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    applyNavigationInsets: Boolean = true,
) {
    ShortNavigationBar(
        modifier = modifier.fillMaxWidth(),
        windowInsets = if (applyNavigationInsets) {
            ShortNavigationBarDefaults.windowInsets
        } else {
            WindowInsets(0, 0, 0, 0)
        },
    ) {
        // Items live in an explicit weighted Row: direct ShortNavigationBarItem children are
        // not measured by the stock bar layout on Compose 1.13 / material3 1.5 and only the
        // first destination renders.
        Row(modifier = Modifier.fillMaxWidth()) {
            destinations.forEach { destination ->
                ShortNavigationBarItem(
                    selected = destination.route == activeRoute,
                    onClick = { onSelect(destination.route) },
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                        )
                    },
                )
            }
        }
    }
}

data class InfoRow(val label: String, val value: String)

/** Key/value info panel used in detail sheets and the component gallery. */
@Composable
fun InfoPanel(
    rows: List<InfoRow>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.cardLarge)
            .background(scheme.surfaceContainerLow)
            .padding(ChannelerSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
    ) {
        rows.forEach { row ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    text = row.value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                )
            }
        }
    }
}

/** Operation row for sheets/lists: 64dp minimum, honest disabled reason. */
@Composable
fun OperationRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val content = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        destructive -> scheme.error
        else -> scheme.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ChannelerSpacing.listRowMinHeight)
            .clip(ExpressiveShapes.cardSmall)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = ChannelerSpacing.sm, vertical = ChannelerSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(ExpressiveShapes.iconTile)
                .background(
                    if (destructive) scheme.errorContainer else scheme.surfaceContainerHigh,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (!enabled) content else if (destructive) scheme.onErrorContainer else scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = content,
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) scheme.onSurfaceVariant else content,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = if (enabled) scheme.onSurfaceVariant else content,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Static tonal skeleton placeholder card (no blocking spinner). */
@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(ExpressiveShapes.card)
            .background(scheme.surfaceContainerHigh)
            .semantics { contentDescription = "Loading" },
    )
}

/** Inline error card with short reason and Try again action. */
@Composable
fun InlineErrorCard(
    title: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.card)
            .background(scheme.errorContainer)
            .padding(ChannelerSpacing.md),
        verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.xs),
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = scheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onErrorContainer,
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onErrorContainer,
        )
        SignaturePill(
            text = stringResource(R.string.action_try_again),
            onClick = onRetry,
            style = SignaturePillStyle.TONAL,
            compact = true,
        )
    }
}

/** Inline read-only chip with explicit label rather than a silent no-op. */
@Composable
fun ReadOnlyChip(
    text: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(ExpressiveShapes.pill)
            .background(scheme.surfaceContainerHigh)
            .padding(horizontal = ChannelerSpacing.sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
    }
}


/** Data for a folder/content tile in the adaptive content grid. */
data class ContentTileItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val slot: CategorySlot? = null,
    val pinned: Boolean = false,
    val tagged: Boolean = false,
    val selected: Boolean = false,
    val enabled: Boolean = true,
)

/** Content/folder tile card: 132dp minimum, 24dp radius, selectable state + check. */
@Composable
fun ContentTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    slot: CategorySlot? = null,
    selected: Boolean = false,
    pinned: Boolean = false,
    tagged: Boolean = false,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = ExpressiveShapes.card
    val container = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh
    val content = if (selected) scheme.onPrimaryContainer else scheme.onSurface
    val secondary = if (selected) {
        scheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        scheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ChannelerSpacing.tileMinHeight)
            .clip(shape)
            .background(container)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .semantics {
                role = Role.Button
                this.selected = selected
                contentDescription = title
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(ChannelerSpacing.sm),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChannelerIconTile(
                slot = slot,
                icon = icon,
                selected = selected,
                size = 40.dp,
            )
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    selected -> Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(ExpressiveShapes.badgeCircle)
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    pinned -> Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    else -> Icon(
                        imageVector = Icons.Outlined.Star,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = ChannelerSpacing.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (tagged) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(ExpressiveShapes.badgeCircle)
                                .background(scheme.tertiary),
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Adaptive content/folder tile grid: 2 normal columns -> 1 at high font scale. */
@Composable
fun ContentTileGrid(
    items: List<ContentTileItem>,
    onSelect: (ContentTileItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = AdaptiveLayout.contentColumns(
            fontScale = density.fontScale,
            widthDp = maxWidth.value,
        )
        Column(verticalArrangement = Arrangement.spacedBy(ChannelerSpacing.contentGap)) {
            items.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.contentGap),
                ) {
                    rowItems.forEach { item ->
                        ContentTileCard(
                            title = item.title,
                            subtitle = item.subtitle,
                            icon = item.icon,
                            slot = item.slot,
                            selected = item.selected,
                            pinned = item.pinned,
                            tagged = item.tagged,
                            enabled = item.enabled,
                            onClick = { onSelect(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}


/** Filled tonal text field: borderless container with the active theme roles. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TonalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    secure: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    shape: androidx.compose.ui.graphics.Shape = if (singleLine) {
        ExpressiveShapes.pill
    } else {
        ExpressiveShapes.cardSmall
    },
) {
    val scheme = MaterialTheme.colorScheme
    val state = rememberSyncedTextFieldState(value, onValueChange)
    val colors = TextFieldDefaults.colors(
        focusedContainerColor = scheme.surfaceContainerHigh,
        unfocusedContainerColor = scheme.surfaceContainerHigh,
        disabledContainerColor = scheme.surfaceContainer,
        errorContainerColor = scheme.errorContainer,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        cursorColor = scheme.primary,
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        disabledTextColor = scheme.onSurface.copy(alpha = 0.38f),
        focusedLabelColor = scheme.onSurfaceVariant,
        unfocusedLabelColor = scheme.onSurfaceVariant,
        disabledLabelColor = scheme.onSurface.copy(alpha = 0.38f),
        errorLabelColor = scheme.error,
        focusedPlaceholderColor = scheme.onSurfaceVariant,
        unfocusedPlaceholderColor = scheme.onSurfaceVariant,
        errorPlaceholderColor = scheme.onSurfaceVariant,
        focusedSupportingTextColor = scheme.onSurfaceVariant,
        unfocusedSupportingTextColor = scheme.onSurfaceVariant,
        errorSupportingTextColor = scheme.error,
    )
    if (secure) {
        SecureTextField(
            state = state,
            modifier = modifier,
            enabled = enabled,
            label = label?.let { content -> { content() } },
            placeholder = placeholder,
            supportingText = supportingText,
            isError = isError,
            keyboardOptions = keyboardOptions,
            shape = shape,
            colors = colors,
        )
    } else {
        TextField(
            state = state,
            modifier = modifier,
            enabled = enabled,
            label = label?.let { content -> { content() } },
            placeholder = placeholder,
            supportingText = supportingText,
            isError = isError,
            keyboardOptions = keyboardOptions,
            lineLimits = if (singleLine) {
                TextFieldLineLimits.SingleLine
            } else {
                TextFieldLineLimits.MultiLine(minHeightInLines = minLines, maxHeightInLines = maxLines)
            },
            shape = shape,
            colors = colors,
        )
    }
}

/** Stock Material 3 filled tonal button used for secondary sheet/dialog actions. */
@Composable
fun ChannelerTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}
