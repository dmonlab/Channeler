package com.dmonlab.channeler.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.ambientAccentBorder

/**
 * Material 3 Expressive pill segmented selector.
 *
 * The selected segment is highlighted by a filled pill that animates with the app's
 * smooth spring motion (and snaps instantly when animation effects are disabled).
 */
@Composable
fun <T> PillSegmentedSelector(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val motion = LocalMotionSpecs.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.pill)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val scheme = MaterialTheme.colorScheme
        options.forEach { option ->
            val isSelected = option == selected
            val selectionProgress by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = motion.smooth(),
                label = "pillSegmentSelection",
            )
            val containerColor = lerp(Color.Transparent, scheme.primary, selectionProgress)
            val contentColor = lerp(scheme.onSurfaceVariant, scheme.onPrimary, selectionProgress)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(ExpressiveShapes.pill)
                    .background(containerColor)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Compact circular tonal icon chip used by thread action rows. */
@Composable
fun ExpressiveCircleIconChip(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val motion = LocalMotionSpecs.current
    val scheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (active) scheme.primaryContainer else scheme.surfaceContainerHigh,
        animationSpec = motion.smooth(),
        label = "circleChipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = motion.smooth(),
        label = "circleChipContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) scheme.primary else scheme.outlineVariant,
        animationSpec = motion.smooth(),
        label = "circleChipBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (active) 1.04f else 1f,
        animationSpec = motion.quick(),
        label = "circleChipScale",
    )
    Box(
        modifier = modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Expressive switch with tonal primary track and clear disabled states. */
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
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedBorderColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            uncheckedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledCheckedThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            disabledCheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledCheckedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledCheckedIconColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            disabledUncheckedThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            disabledUncheckedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledUncheckedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        ),
    )
}

/** Expressive full-pill filter chip with tonal selection. */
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
        modifier = modifier,
        enabled = enabled,
        shape = ExpressiveShapes.pill,
    )
}

/**
 * Grouped Material 3 Expressive tonal card: an icon pill + section title above a rounded
 * surface-container card that holds the section's controls. Pass [onExpandedChange] to make
 * the section header toggle the card content.
 */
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        val headerModifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .padding(bottom = if (expanded) 8.dp else 0.dp)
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
            Surface(
                shape = ExpressiveShapes.pill,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(18.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = motion.emphasized()) +
                fadeIn(animationSpec = motion.fade()),
            exit = shrinkVertically(animationSpec = motion.snappy()) +
                fadeOut(animationSpec = motion.fade()),
        ) {
            ExpressiveCard(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.card,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(vertical = 6.dp),
                content = { content() },
            )
        }
    }
}

/**
 * Expressive rounded search field with a crisp accent border that highlights while
 * focused or when it holds a query. Used by the Boards and Catalog headers.
 */
@Composable
fun ExpressiveSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector = Icons.Filled.Search,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val motion = LocalMotionSpecs.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val active = focused || value.isNotEmpty()
    val shape = ExpressiveShapes.input
    val containerColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = motion.smooth(),
        label = "searchFieldContainer",
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .ambientAccentBorder(
                shape = shape,
                active = active,
                intensity = 1f,
                inactiveColor = null,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                trailingIcon?.invoke()
            }
        },
    )
}

/**
 * Expressive floating snackbar used for notices and the thread quote-jump
 * "Scroll to it" action: rounded floating bar with a solid `surfaceContainerHigh`
 * surface in both light and dark themes, text/content roles from the active palette and a
 * crisp primary accent outline.
 */
@Composable
fun ExpressiveSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
) {
    val shape = ExpressiveShapes.floatingBar
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth(),
    ) {
        FrostedSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            containerColor = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            borderColor = scheme.primary,
            accentBorder = true,
            accentWidth = 1.dp,
            accentIntensity = 1f,
            accentColors = listOf(scheme.primary),
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                val actionLabel = data.visuals.actionLabel
                if (actionLabel != null) {
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = actionLabel,
                            color = scheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (data.visuals.withDismissAction) {
                    IconButton(
                        onClick = { data.dismiss() },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}


/**
 * Solid tonal floating refresh control used by Catalog and Thread screens.
 *
 * It uses an opaque Material 3 tonal container with a crisp accent border and reserves a
 * 52 dp touch target that matches [FloatingRefreshLayout.ButtonSize].
 */
enum class RefreshButtonState {
    IDLE,
    REFRESHING,
    SUCCEEDED,
}

@Composable
fun FloatingRefreshButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    state: RefreshButtonState = RefreshButtonState.IDLE,
) {
    val shape = ExpressiveShapes.pill
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(FloatingRefreshLayout.ButtonSize)
            .clip(shape)
            .clickable(enabled = state != RefreshButtonState.REFRESHING, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        FrostedSurface(
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            containerColor = if (state == RefreshButtonState.SUCCEEDED) {
                scheme.tertiaryContainer
            } else {
                scheme.primaryContainer
            },
            contentColor = if (state == RefreshButtonState.SUCCEEDED) {
                scheme.onTertiaryContainer
            } else {
                scheme.onPrimaryContainer
            },
            borderColor = scheme.outline,
            accentBorder = true,
            accentIntensity = 0.7f,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                when (state) {
                    RefreshButtonState.REFRESHING -> CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = scheme.onPrimaryContainer,
                    )

                    RefreshButtonState.SUCCEEDED -> Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.refresh_complete),
                        tint = scheme.onTertiaryContainer,
                        modifier = Modifier.size(24.dp),
                    )

                    RefreshButtonState.IDLE -> Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = contentDescription,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/**
 * Oblong pill companion for [FloatingRefreshButton] using the same tonal container,
 * outline and accent treatment. Used for primary thread actions such as Reply.
 */
@Composable
fun FloatingPillButton(
    onClick: () -> Unit,
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val shape = ExpressiveShapes.pill
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(FloatingRefreshLayout.ButtonSize)
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        FrostedSurface(
            modifier = Modifier
                .fillMaxHeight()
                .wrapContentWidth(),
            shape = shape,
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            borderColor = scheme.outline,
            accentBorder = true,
            accentIntensity = 0.7f,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onPrimaryContainer,
                    maxLines = 1,
                )
            }
        }
    }
}
