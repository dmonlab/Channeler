package com.dmonlab.channeler.ui.catalog

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.data.remote.FourChanUrls
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.ThreadBadgeRow
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import java.util.Locale

/** Browse card for one catalog thread; structure adapts to the selected [CardLayout]. */
@Composable
fun CatalogThreadCard(
    thread: CatalogThread,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    layout: CardLayout = CardLayout.CLASSIC,
    isCollapsed: Boolean = false,
    isHighlighted: Boolean = false,
    filterRuleNames: List<String> = emptyList(),
    onReveal: (() -> Unit)? = null,
    isViewed: Boolean = false,
    blurPreview: Boolean = false,
    isWatched: Boolean = false,
    isArchived: Boolean = false,
    onToggleWatch: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
) {
    if (isCollapsed) {
        CollapsedCatalogCard(
            thread = thread,
            filterRuleNames = filterRuleNames,
            onReveal = onReveal,
            modifier = modifier,
        )
        return
    }

    val motion = LocalMotionSpecs.current
    val shape = ExpressiveShapes.card
    val containerColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = motion.smooth(),
        label = "catalogCardContainer",
    )
    val scheme = MaterialTheme.colorScheme
    val hasActions = onToggleWatch != null || onToggleArchive != null
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        containerColor = containerColor,
        contentColor = if (isHighlighted) scheme.onPrimaryContainer else scheme.onSurface,
        borderColor = null,
        accentBorder = false,
        contentPadding = PaddingValues(0.dp),
    ) {
        if (layout == CardLayout.LIST) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                CatalogThumbnail(
                    thread = thread,
                    blurPreview = blurPreview,
                    modifier = Modifier
                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                        .width(96.dp)
                        .height(96.dp),
                )
                CatalogCardText(
                    thread = thread,
                    layout = layout,
                    isHighlighted = isHighlighted,
                    filterRuleNames = filterRuleNames,
                    isViewed = isViewed,
                    hasActions = hasActions,
                    isWatched = isWatched,
                    isArchived = isArchived,
                    onToggleWatch = onToggleWatch,
                    onToggleArchive = onToggleArchive,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column {
                val thumbnailModifier = when (layout) {
                    CardLayout.COMPACT -> Modifier
                        .padding(4.dp)
                        .fillMaxWidth()
                        .height(104.dp)

                    CardLayout.GALLERY -> Modifier
                        .padding(6.dp)
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)

                    else -> Modifier
                        .padding(6.dp)
                        .fillMaxWidth()
                        .height(140.dp)
                }
                CatalogThumbnail(
                    thread = thread,
                    blurPreview = blurPreview,
                    modifier = thumbnailModifier,
                )
                CatalogCardText(
                    thread = thread,
                    layout = layout,
                    isHighlighted = isHighlighted,
                    filterRuleNames = filterRuleNames,
                    isViewed = isViewed,
                    hasActions = hasActions,
                    isWatched = isWatched,
                    isArchived = isArchived,
                    onToggleWatch = onToggleWatch,
                    onToggleArchive = onToggleArchive,
                )
            }
        }
    }
}

@Composable
private fun CatalogCardText(
    thread: CatalogThread,
    layout: CardLayout,
    isHighlighted: Boolean,
    filterRuleNames: List<String>,
    isViewed: Boolean,
    hasActions: Boolean,
    isWatched: Boolean,
    isArchived: Boolean,
    onToggleWatch: (() -> Unit)?,
    onToggleArchive: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val subject = thread.subject
    val excerpt = thread.commentExcerpt
    val compact = layout == CardLayout.COMPACT
    val contentPadding = when (layout) {
        CardLayout.CLASSIC -> PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        CardLayout.COMPACT -> PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        CardLayout.GALLERY -> PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        CardLayout.LIST -> PaddingValues(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)
    }
    Column(modifier = modifier.padding(contentPadding)) {
        if (subject != null) {
            Text(
                text = subject,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (excerpt.isNotBlank()) {
            if (subject != null) Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
            Text(
                text = excerpt,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = when (layout) {
                    CardLayout.COMPACT -> 2
                    CardLayout.GALLERY -> 1
                    CardLayout.LIST -> 2
                    CardLayout.CLASSIC -> if (subject != null) 3 else 4
                },
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isHighlighted && filterRuleNames.isNotEmpty()) {
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            BadgeChip(
                text = stringResource(
                    R.string.catalog_filter_highlighted,
                    filterRuleNames.joinToString(", "),
                ),
                containerColor = scheme.tertiaryContainer,
                contentColor = scheme.onTertiaryContainer,
                maxLines = 2,
            )
        }
        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = listOfNotNull(
                    stringResource(R.string.catalog_replies_count, thread.replies),
                    stringResource(R.string.catalog_images_count, thread.images),
                    stringResource(R.string.thread_post_number, thread.threadId),
                    stringResource(R.string.catalog_viewed).takeIf { isViewed },
                ).joinToString(" · "),
                style = LocalAppTextStyles.current.metadata,
                color = scheme.onSurfaceVariant,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (hasActions) {
                CatalogThreadOverflowMenu(
                    isWatched = isWatched,
                    isArchived = isArchived,
                    onToggleWatch = onToggleWatch,
                    onToggleArchive = onToggleArchive,
                )
            }
        }
    }
}

/** Subtle overflow menu in the card footer; avoids covering the thread artwork. */
@Composable
private fun CatalogThreadOverflowMenu(
    isWatched: Boolean,
    isArchived: Boolean,
    onToggleWatch: (() -> Unit)?,
    onToggleArchive: (() -> Unit)?,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Box {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.catalog_thread_menu),
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (onToggleWatch != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isWatched) {
                                    R.string.thread_action_unwatch
                                } else {
                                    R.string.thread_action_watch
                                },
                            ),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleWatch()
                    },
                )
            }
            if (onToggleArchive != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isArchived) {
                                    R.string.thread_action_unarchive
                                } else {
                                    R.string.thread_action_archive
                                },
                            ),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleArchive()
                    },
                )
            }
        }
    }
}

/** Compact placeholder shown when a filter collapses a catalog thread. */
@Composable
private fun CollapsedCatalogCard(
    thread: CatalogThread,
    filterRuleNames: List<String>,
    onReveal: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    ExpressiveCard(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        borderColor = MaterialTheme.colorScheme.secondary,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = ExpressiveShapes.pill,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.catalog_filter_collapsed_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (filterRuleNames.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.catalog_filter_rule_label,
                        filterRuleNames.joinToString(", "),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(6.dp))
            BadgeChip(
                text = stringResource(R.string.thread_post_number, thread.threadId),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                textStyle = LocalAppTextStyles.current.postNumber,
            )
            if (onReveal != null) {
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = onReveal,
                    shape = ExpressiveShapes.pill,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.catalog_filter_show),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogThumbnail(
    thread: CatalogThread,
    modifier: Modifier = Modifier,
    blurPreview: Boolean = false,
) {
    val attachment = thread.attachment
    val shape = ExpressiveShapes.mediaThumb
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (attachment != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(FourChanUrls.thumbnailUrl(thread.boardCode, attachment))
                    .crossfade(true)
                    .build(),
                contentDescription = attachment.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blurPreview) Modifier.blur(20.dp) else Modifier),
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                },
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "/${thread.boardCode}/",
                        style = LocalAppTextStyles.current.boardCode,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.catalog_no_image),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        if (thread.isSticky || thread.isClosed || thread.isArchived) {
            Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                ThreadBadgeRow(
                    isSticky = thread.isSticky,
                    isClosed = thread.isClosed,
                    isArchived = thread.isArchived,
                )
            }
        }

        val overlayBadge = when {
            attachment?.isSpoiler == true -> stringResource(R.string.badge_spoiler)
            attachment?.isVideo == true -> attachment.ext.removePrefix(".").uppercase(Locale.US)
            else -> null
        }
        if (overlayBadge != null) {
            BadgeChip(
                text = overlayBadge,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                containerColor = Color.Black,
                contentColor = Color.White,
            )
        }
    }
}
