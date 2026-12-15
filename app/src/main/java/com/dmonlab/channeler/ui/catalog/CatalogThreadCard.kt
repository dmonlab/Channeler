package com.dmonlab.channeler.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.CatalogThread
import com.dmonlab.channeler.data.remote.FourChanUrls
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.ThreadBadgeRow
import java.util.Locale

/** Grid card for one catalog thread: thumbnail, excerpt, stats and status badges. */
@Composable
fun CatalogThreadCard(
    thread: CatalogThread,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCollapsed: Boolean = false,
    isHighlighted: Boolean = false,
    filterRuleNames: List<String> = emptyList(),
    onReveal: (() -> Unit)? = null,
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

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.20f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = if (isHighlighted) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
        } else {
            null
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 3.dp else 1.dp),
    ) {
        Column {
            CatalogThumbnail(thread = thread)
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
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
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.catalog_replies_count, thread.replies),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.catalog_images_count, thread.images),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.thread_post_number, thread.threadId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 150.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.catalog_filter_collapsed_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (filterRuleNames.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.catalog_filter_rule_label,
                        filterRuleNames.joinToString(", "),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.thread_post_number, thread.threadId),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onReveal != null) {
                Spacer(Modifier.height(2.dp))
                TextButton(
                    onClick = onReveal,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text(stringResource(R.string.catalog_filter_show))
                }
            }
        }
    }
}

@Composable
private fun CatalogThumbnail(thread: CatalogThread) {
    val attachment = thread.attachment
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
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
                            .background(MaterialTheme.colorScheme.surfaceVariant),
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
                            .background(MaterialTheme.colorScheme.surfaceVariant),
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
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "/${thread.boardCode}/",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.catalog_no_image),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (thread.isSticky || thread.isClosed || thread.isArchived) {
            Row(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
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
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                containerColor = Color.Black.copy(alpha = 0.65f),
                contentColor = Color.White,
            )
        }
    }
}
