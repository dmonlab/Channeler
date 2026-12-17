package com.dmonlab.channeler.ui.thread

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.comment.QuoteReference
import com.dmonlab.channeler.data.model.AttachmentMetadata
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.CommentText
import com.dmonlab.channeler.ui.components.ViewedIndicator
import com.dmonlab.channeler.ui.components.formatTimestamp
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs

/** One post card in the thread view (OP and replies share this layout). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreadPostCard(
    post: Post,
    isHighlighted: Boolean,
    onQuoteClick: (QuoteReference) -> Unit,
    onMediaClick: (AttachmentMetadata) -> Unit,
    modifier: Modifier = Modifier,
    isFilterHighlighted: Boolean = false,
    filterRuleNames: List<String> = emptyList(),
    isRevealed: Boolean = false,
    localMediaUri: String? = null,
    isViewed: Boolean = false,
    isMediaViewed: Boolean = false,
    onReply: (() -> Unit)? = null,
    blurMediaPreview: Boolean = false,
    isWatchedThread: Boolean = false,
    isArchivedThread: Boolean = false,
    onToggleWatchThread: (() -> Unit)? = null,
    onToggleArchiveThread: (() -> Unit)? = null,
    onWatchReplies: (() -> Unit)? = null,
) {
    val motion = LocalMotionSpecs.current
    val scheme = MaterialTheme.colorScheme
    val emphasized = isHighlighted || isFilterHighlighted
    val accentActive = post.isOp || emphasized

    val containerTarget = when {
        isHighlighted -> lerp(scheme.surfaceContainer, scheme.primaryContainer, 0.55f)
        post.isOp && isFilterHighlighted ->
            lerp(scheme.surfaceContainer, scheme.tertiaryContainer, 0.45f)

        post.isOp -> scheme.surfaceContainer
        isFilterHighlighted -> scheme.tertiaryContainer
        else -> scheme.surfaceContainerLow
    }
    val containerColor by animateColorAsState(
        targetValue = containerTarget,
        animationSpec = motion.smooth(),
        label = "postCardContainer",
    )
    val elevation by animateDpAsState(
        targetValue = when {
            isHighlighted -> 4.dp
            post.isOp || isFilterHighlighted -> 2.dp
            else -> 0.dp
        },
        animationSpec = motion.snappy(),
        label = "postCardElevation",
    )
    val pulseScale by animateFloatAsState(
        targetValue = if (isHighlighted) 1.008f else 1f,
        animationSpec = motion.emphasized(),
        label = "postCardQuotePulse",
    )
    val accentIntensity = when {
        isHighlighted -> 1f
        isFilterHighlighted -> 0.85f
        post.isOp -> 0.6f
        else -> 0f
    }
    val shape = ExpressiveShapes.card

    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            },
        shape = shape,
        containerColor = containerColor,
        borderColor = scheme.outlineVariant,
        accentBorder = accentActive,
        accentIntensity = accentIntensity,
        shadowElevation = elevation,
        tonalElevation = if (post.isOp) 1.dp else 0.dp,
        contentPadding = PaddingValues(12.dp),
    ) {
        PostHeader(post = post, isViewed = isViewed)

        if (isRevealed || (isFilterHighlighted && filterRuleNames.isNotEmpty())) {
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isRevealed) {
                    BadgeChip(
                        text = stringResource(R.string.thread_filter_revealed),
                        containerColor = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                    )
                }
                if (isFilterHighlighted && filterRuleNames.isNotEmpty()) {
                    BadgeChip(
                        text = stringResource(
                            R.string.thread_filter_highlighted,
                            filterRuleNames.joinToString(", "),
                        ),
                        containerColor = scheme.tertiaryContainer,
                        contentColor = scheme.onTertiaryContainer,
                        maxLines = 2,
                    )
                }
            }
        }

        val showSubjectRow = post.subject != null || post.isOp
        if (showSubjectRow) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (post.isOp) {
                    BadgeChip(text = stringResource(R.string.badge_op))
                }
                val subject = post.subject
                if (subject != null) {
                    Text(
                        text = subject,
                        style = if (post.isOp) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (post.isSpoiler || post.isSticky || post.isClosed || post.isArchived) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (post.isSpoiler) {
                    BadgeChip(
                        text = stringResource(R.string.badge_spoiler),
                        containerColor = scheme.errorContainer,
                        contentColor = scheme.onErrorContainer,
                    )
                }
                if (post.isSticky) {
                    BadgeChip(text = stringResource(R.string.badge_sticky))
                }
                if (post.isClosed) {
                    BadgeChip(
                        text = stringResource(R.string.badge_closed),
                        containerColor = scheme.errorContainer,
                        contentColor = scheme.onErrorContainer,
                    )
                }
                if (post.isArchived) {
                    BadgeChip(
                        text = stringResource(R.string.badge_archived),
                        containerColor = scheme.tertiaryContainer,
                        contentColor = scheme.onTertiaryContainer,
                    )
                }
            }
        }

        val attachment = post.attachment
        if (attachment != null) {
            Spacer(Modifier.height(8.dp))
            AttachmentPreview(
                boardCode = post.boardCode,
                attachment = attachment,
                isOp = post.isOp,
                onClick = { onMediaClick(attachment) },
                localUri = localMediaUri,
                isViewed = isMediaViewed,
                blurPreview = blurMediaPreview,
            )
        }

        if (!post.parsedComment.isEmpty) {
            Spacer(Modifier.height(8.dp))
            CommentText(
                comment = post.parsedComment,
                onQuoteClick = onQuoteClick,
            )
        }

        if (post.isOp && (post.replies != null || post.images != null)) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.thread_op_summary,
                    post.replies ?: 0,
                    post.images ?: 0,
                ),
                style = LocalAppTextStyles.current.numeric,
                color = scheme.onSurfaceVariant,
            )
        }

        val hasOverflowActions = onToggleWatchThread != null ||
            onToggleArchiveThread != null ||
            onWatchReplies != null
        if (onReply != null || hasOverflowActions) {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                if (onReply != null) {
                    TextButton(
                        onClick = onReply,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Create,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.thread_reply))
                    }
                }
                if (hasOverflowActions) {
                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.thread_post_menu),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            if (onToggleWatchThread != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (isWatchedThread) {
                                                    R.string.thread_action_unwatch
                                                } else {
                                                    R.string.thread_action_watch
                                                },
                                            ),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleWatchThread()
                                    },
                                )
                            }
                            if (onToggleArchiveThread != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (isArchivedThread) {
                                                    R.string.thread_action_unarchive
                                                } else {
                                                    R.string.thread_action_archive
                                                },
                                            ),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleArchiveThread()
                                    },
                                )
                            }
                            if (onWatchReplies != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(R.string.thread_action_watch_replies))
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onWatchReplies()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostHeader(
    post: Post,
    isViewed: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val styles = LocalAppTextStyles.current
    val author = post.authorName ?: stringResource(R.string.thread_anonymous)
    val viewedDescription = stringResource(R.string.thread_post_viewed)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = author,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        val capcode = post.capcode
        if (!capcode.isNullOrBlank()) {
            BadgeChip(
                text = stringResource(R.string.badge_capcode, capcode),
                containerColor = scheme.errorContainer,
                contentColor = scheme.onErrorContainer,
            )
        }
        ViewedIndicator(
            contentDescription = viewedDescription.takeIf { isViewed },
            modifier = Modifier.alpha(if (isViewed) 1f else 0f),
        )
    }
    val tripcode = post.tripcode
    val country = post.countryCode
    if (!tripcode.isNullOrBlank() || !country.isNullOrBlank()) {
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!tripcode.isNullOrBlank()) {
                Text(
                    text = if (tripcode.startsWith("!")) tripcode else "!$tripcode",
                    style = styles.metadataStrong,
                    color = scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (!country.isNullOrBlank()) {
                Text(
                    text = "[$country]",
                    style = styles.metadata,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
    Spacer(Modifier.height(5.dp))
    val postNumber = stringResource(R.string.thread_post_number, post.postId)
    val dateText = post.dateText ?: formatTimestamp(post.timestampSeconds)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dateText.isNotBlank()) {
            Text(
                text = dateText,
                style = styles.metadata,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        BadgeChip(
            text = postNumber,
            containerColor = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurfaceVariant,
            textStyle = styles.postNumber,
        )
    }
}
