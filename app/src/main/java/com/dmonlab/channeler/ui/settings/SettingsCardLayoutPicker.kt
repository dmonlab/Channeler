package com.dmonlab.channeler.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.ui.components.AdaptiveLayout
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles

/**
 * Visual picker for the browse card layout. Options render miniature theme-aware card
 * previews using scheme roles only; selected items use a tonal container and check.
 */
@Composable
internal fun CardLayoutPicker(
    selected: CardLayout,
    onSelect: (CardLayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    val columns = AdaptiveLayout.cardLayoutPickerColumns(fontScale)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        Text(
            text = stringResource(R.string.settings_card_layout),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        Text(
            text = stringResource(R.string.settings_card_layout_preview_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
        CardLayoutSpecimen(
            layout = selected,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardLayout.entries.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { layout ->
                        CardLayoutOption(
                            layout = layout,
                            selected = layout == selected,
                            onSelect = { onSelect(layout) },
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

@Composable
private fun CardLayoutOption(
    layout: CardLayout,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val container = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh
    val content = if (selected) scheme.onSecondaryContainer else scheme.onSurface
    val secondary = if (selected) {
        scheme.onSecondaryContainer.copy(alpha = 0.78f)
    } else {
        scheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .clip(ExpressiveShapes.cardSmall)
            .background(container)
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton,
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
        ) {
            CardLayoutPreview(layout = layout)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(layoutTitleRes(layout)),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = content,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = stringResource(layoutHelpRes(layout)),
            style = MaterialTheme.typography.bodySmall,
            color = secondary,
        )
    }
}

@Composable
private fun CardLayoutSpecimen(
    layout: CardLayout,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val compact = layout == CardLayout.COMPACT
    val list = layout == CardLayout.LIST
    Column(
        modifier = modifier
            .clip(ExpressiveShapes.cardSmall)
            .background(scheme.surfaceContainerLow)
            .padding(if (compact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        if (list) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SpecimenArtwork(
                    modifier = Modifier.size(56.dp),
                )
                SpecimenText(
                    layout = layout,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            SpecimenArtwork(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(
                        when (layout) {
                            CardLayout.COMPACT -> 56.dp
                            CardLayout.GALLERY -> 96.dp
                            else -> 72.dp
                        },
                    ),
            )
            SpecimenText(layout = layout)
        }
    }
}

@Composable
private fun SpecimenArtwork(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(ExpressiveShapes.iconTile)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "/g/",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SpecimenText(
    layout: CardLayout,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val compact = layout == CardLayout.COMPACT
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_card_layout_preview_subject),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.settings_card_layout_preview_excerpt),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = when (layout) {
                CardLayout.COMPACT, CardLayout.GALLERY -> 1
                CardLayout.CLASSIC, CardLayout.LIST -> 2
            },
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_card_layout_preview_meta),
                style = LocalAppTextStyles.current.metadata,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun CardLayoutPreview(layout: CardLayout) {
    val scheme = MaterialTheme.colorScheme
    val cardColor = scheme.surfaceContainerLow
    val blockColor = scheme.surfaceContainerHighest
    val lineColor = scheme.outlineVariant
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(ExpressiveShapes.iconTile)
            .background(cardColor)
            .padding(6.dp),
    ) {
        when (layout) {
            CardLayout.CLASSIC -> Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(2) {
                    MiniVerticalCard(
                        modifier = Modifier.weight(1f),
                        blockColor = blockColor,
                        lineColor = lineColor,
                        compact = false,
                    )
                }
            }

            CardLayout.COMPACT -> Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(3) {
                    MiniVerticalCard(
                        modifier = Modifier.weight(1f),
                        blockColor = blockColor,
                        lineColor = lineColor,
                        compact = true,
                    )
                }
            }

            CardLayout.GALLERY -> Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(ExpressiveShapes.cardSmall)
                        .background(blockColor),
                )
                MiniLine(
                    lineColor = lineColor,
                    fraction = 0.7f,
                )
            }

            CardLayout.LIST -> Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .size(28.dp)
                                .clip(ExpressiveShapes.iconTile)
                                .background(blockColor),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            MiniLine(lineColor = lineColor, fraction = 0.9f)
                            MiniLine(lineColor = lineColor, fraction = 0.55f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniVerticalCard(
    blockColor: androidx.compose.ui.graphics.Color,
    lineColor: androidx.compose.ui.graphics.Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(ExpressiveShapes.iconTile)
                .background(blockColor),
        )
        MiniLine(lineColor = lineColor, fraction = 0.9f)
        MiniLine(lineColor = lineColor, fraction = if (compact) 0.45f else 0.65f)
        if (!compact) {
            MiniLine(lineColor = lineColor, fraction = 0.4f)
        }
    }
}

@Composable
private fun MiniLine(
    lineColor: androidx.compose.ui.graphics.Color,
    fraction: Float,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(fraction)
            .height(3.dp)
            .clip(ExpressiveShapes.pill)
            .background(lineColor),
    )
}

private fun layoutTitleRes(layout: CardLayout): Int = when (layout) {
    CardLayout.CLASSIC -> R.string.settings_card_layout_classic
    CardLayout.COMPACT -> R.string.settings_card_layout_compact
    CardLayout.GALLERY -> R.string.settings_card_layout_gallery
    CardLayout.LIST -> R.string.settings_card_layout_list
}

private fun layoutHelpRes(layout: CardLayout): Int = when (layout) {
    CardLayout.CLASSIC -> R.string.settings_card_layout_classic_help
    CardLayout.COMPACT -> R.string.settings_card_layout_compact_help
    CardLayout.GALLERY -> R.string.settings_card_layout_gallery_help
    CardLayout.LIST -> R.string.settings_card_layout_list_help
}
