package com.dmonlab.channeler.ui.catalog

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.dmonlab.channeler.data.remote.FourChanUrls
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.ThreadBadgeRow
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import java.util.Locale

/** Grid card for one catalog thread: thumbnail, excerpt, stats and status badges. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogThreadCard(
    thread: CatalogThread,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCollapsed: Boolean = false,
    isHighlighted: Boolean = false,
    filterRuleNames: List<String> = emptyList(),
    onReveal: (() -> Unit)? = null,
    isViewed: Boolean = false,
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
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = motion.smooth(),
        label = "catalogCardContainer",
    )
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        containerColor = containerColor,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        accentBorder = isHighlighted,
        accentIntensity = 1f,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column {
            CatalogThumbnail(
                thread = thread,
                modifier = Modifier.padding(6.dp),
            )
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                val subject = thread.subject
                val excerpt = thread.commentExcerpt
                if (subject != null) {
                    Text(
                        text = subject,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (excerpt.isNotBlank()) {
                    if (subject != null) Spacer(Modifier.height(4.dp))
                    Text(
                        text = excerpt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (subject != null) 3 else 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isHighlighted && filterRuleNames.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    BadgeChip(
                        text = stringResource(
                            R.string.catalog_filter_highlighted,
                            filterRuleNames.joinToString(", "),
                        ),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatPill(
                        text = stringResource(R.string.catalog_replies_count, thread.replies),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    StatPill(
                        text = stringResource(R.string.catalog_images_count, thread.images),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    BadgeChip(
                        text = stringResource(R.string.thread_post_number, thread.threadId),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        textStyle = LocalAppTextStyles.current.postNumber,
                    )
                    if (isViewed) {
                        BadgeChip(
                            text = stringResource(R.string.catalog_viewed),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = ExpressiveShapes.pill,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = LocalAppTextStyles.current.numeric,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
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
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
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
) {
    val attachment = thread.attachment
    val shape = ExpressiveShapes.mediaThumb
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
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
                modifier = Modifier.fillMaxSize(),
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
                containerColor = Color.Black.copy(alpha = 0.65f),
                contentColor = Color.White,
            )
        }
    }
}
