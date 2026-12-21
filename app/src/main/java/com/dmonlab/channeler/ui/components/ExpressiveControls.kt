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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.ui.theme.ChannelerSpacing
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

/** Tonal segmented selector: selected segment uses primaryContainer/onPrimaryContainer. */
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
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.pill)
            .background(scheme.surfaceContainerHigh)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) scheme.primaryContainer else Color.Transparent,
                animationSpec = motion.standard(),
                label = "pillSegmentContainer",
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                animationSpec = motion.standard(),
                label = "pillSegmentContent",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ChannelerSpacing.minTouchTarget)
                    .clip(ExpressiveShapes.pill)
                    .background(containerColor)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (enabled) contentColor else contentColor.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Circular tonal icon control with a 48dp touch target and subtle active state. */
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
        animationSpec = motion.standard(),
        label = "circleChipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = motion.standard(),
        label = "circleChipContent",
    )
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(ChannelerSpacing.minTouchTarget)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                this.selected = active
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(containerColor)
                .indication(interactionSource, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Tonal switch with clear disabled states. */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = scheme.onPrimary,
            checkedTrackColor = scheme.primary,
            checkedBorderColor = scheme.primary,
            checkedIconColor = scheme.primary,
            uncheckedThumbColor = scheme.outline,
            uncheckedTrackColor = scheme.surfaceContainerHighest,
            uncheckedBorderColor = scheme.outline,
            uncheckedIconColor = scheme.onSurfaceVariant,
            disabledCheckedThumbColor = scheme.onSurface.copy(alpha = 0.55f),
            disabledCheckedTrackColor = scheme.onSurface.copy(alpha = 0.12f),
            disabledCheckedBorderColor = scheme.onSurface.copy(alpha = 0.12f),
            disabledCheckedIconColor = scheme.surface.copy(alpha = 0.7f),
            disabledUncheckedThumbColor = scheme.onSurface.copy(alpha = 0.38f),
            disabledUncheckedTrackColor = scheme.surfaceVariant.copy(alpha = 0.6f),
            disabledUncheckedBorderColor = scheme.onSurface.copy(alpha = 0.12f),
            disabledUncheckedIconColor = scheme.onSurfaceVariant.copy(alpha = 0.5f),
        ),
    )
}

/** Filter chip: 32dp visual pill inside a 48dp touch target, tonal selected state + check. */
@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val container = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh
    val content = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = ChannelerSpacing.minTouchTarget)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = ChannelerSpacing.chipVisualHeight)
                .clip(ExpressiveShapes.pill)
                .background(if (enabled) container else scheme.surfaceVariant)
                .indication(interactionSource, LocalIndication.current)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (enabled) content else scheme.onSurface.copy(alpha = 0.38f),
                    modifier = Modifier.size(16.dp),
                )
            }
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides
                    if (enabled) content else scheme.onSurface.copy(alpha = 0.38f),
            ) {
                label()
            }
        }
    }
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

/** Tonal pill search field used by Boards, Catalog and other list surfaces. */
@Composable
fun ExpressiveSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector = Icons.Filled.Search,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val scheme = MaterialTheme.colorScheme
    val shape = ExpressiveShapes.pill
    val containerColor = if (focused) scheme.surfaceContainerHighest else scheme.surfaceContainerHigh
    val textState = rememberSyncedTextFieldState(value, onValueChange)
    BasicTextField(
        state = textState,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ChannelerSpacing.searchBarHeight)
            .clip(shape)
            .background(containerColor)
            .padding(horizontal = ChannelerSpacing.screenPadding, vertical = 6.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        lineLimits = TextFieldLineLimits.SingleLine,
        decorator = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChannelerSpacing.sm),
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (focused) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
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

/** Floating tonal snackbar with standard non-bouncy styling and action. */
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
            borderColor = null,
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
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
                if (data.visuals.withDismissAction) {
                    IconButton(
                        onClick = { data.dismiss() },
                        modifier = Modifier.size(40.dp),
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

enum class RefreshButtonState {
    IDLE,
    REFRESHING,
    SUCCEEDED,
}

/** Tonal floating refresh control with 48dp+ target and no border/shadow. */
@Composable
fun FloatingRefreshButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    state: RefreshButtonState = RefreshButtonState.IDLE,
) {
    val shape = ExpressiveShapes.pill
    val scheme = MaterialTheme.colorScheme
    val container = when (state) {
        RefreshButtonState.SUCCEEDED -> scheme.tertiaryContainer
        else -> scheme.primaryContainer
    }
    val content = when (state) {
        RefreshButtonState.SUCCEEDED -> scheme.onTertiaryContainer
        else -> scheme.onPrimaryContainer
    }
    Box(
        modifier = modifier
            .size(FloatingRefreshLayout.ButtonSize)
            .clip(shape)
            .background(container)
            .clickable(
                enabled = state != RefreshButtonState.REFRESHING,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            RefreshButtonState.REFRESHING -> CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = content,
            )

            RefreshButtonState.SUCCEEDED -> Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.refresh_complete),
                tint = content,
                modifier = Modifier.size(24.dp),
            )

            RefreshButtonState.IDLE -> Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Primary floating action now wraps the shared SignaturePill (Solid style). */
@Composable
fun FloatingPillButton(
    onClick: () -> Unit,
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") contentDescription: String? = null,
) {
    SignaturePill(
        text = text,
        onClick = onClick,
        modifier = modifier,
        style = SignaturePillStyle.SOLID,
        compact = false,
        visualHeight = FloatingRefreshLayout.ButtonSize,
    )
}
