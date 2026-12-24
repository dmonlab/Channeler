package com.dmonlab.channeler.ui.thread

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.HorizontalDivider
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
import com.dmonlab.channeler.data.settings.ReplyLayout
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.components.CommentText
import com.dmonlab.channeler.ui.components.ExpressiveActionMenuContent
import com.dmonlab.channeler.ui.components.ExpressiveMenuAction
import com.dmonlab.channeler.ui.components.ReadPostIndicator
import com.dmonlab.channeler.ui.components.formatDateTime
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppSettings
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
    // OP stays the featured standard card; reply layouts apply only to replies.
    val layout = if (post.isOp) ReplyLayout.CARDS else LocalAppSettings.current.replyLayoutFor(post.boardCode)
    val compact = layout == ReplyLayout.COMPACT
    val flat = layout == ReplyLayout.FLAT || layout == ReplyLayout.MINIMAL
    val minimal = layout == ReplyLayout.MINIMAL
    val contentPadding = when (layout) {
        ReplyLayout.CARDS -> PaddingValues(12.dp)
        ReplyLayout.COMPACT -> PaddingValues(8.dp)
        ReplyLayout.FLAT -> PaddingValues(horizontal = 4.dp, vertical = 10.dp)
        ReplyLayout.MINIMAL -> PaddingValues(horizontal = 2.dp, vertical = 6.dp)
    }
    val sectionSpacing = when (layout) {
        ReplyLayout.CARDS -> 8.dp
        ReplyLayout.COMPACT -> 5.dp
        ReplyLayout.FLAT -> 8.dp
        ReplyLayout.MINIMAL -> 4.dp
    }
    val badgeSpacing = if (compact || minimal) 4.dp else 6.dp
    val attachmentWidthDp = when {
        post.isOp -> 240f
        compact -> 112f
        minimal -> 92f
        else -> 140f
    }
    val cardContentColor = when {
        isHighlighted -> scheme.onPrimaryContainer
        isFilterHighlighted -> scheme.onTertiaryContainer
        else -> scheme.onSurface
    }
    val emphasized = isHighlighted || isFilterHighlighted
    val accentActive = post.isOp || emphasized

    val containerTarget = when {
        isHighlighted -> scheme.primaryContainer
        isFilterHighlighted -> scheme.tertiaryContainer
        post.isOp -> scheme.surfaceContainer
        else -> scheme.surfaceContainerLow
    }
    val containerColor by animateColorAsState(
        targetValue = containerTarget,
        animationSpec = motion.smooth(),
        label = "postCardContainer",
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

    val content: @Composable () -> Unit = {
        PostHeader(
            post = post,
            isViewed = isViewed,
            compact = compact || minimal,
        )

        if (isRevealed || (isFilterHighlighted && filterRuleNames.isNotEmpty())) {
            Spacer(Modifier.height(badgeSpacing))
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
            Spacer(Modifier.height(sectionSpacing))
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
            Spacer(Modifier.height(badgeSpacing))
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
            Spacer(Modifier.height(sectionSpacing))
            AttachmentPreview(
                boardCode = post.boardCode,
                threadId = post.threadId,
                postId = post.postId,
                attachment = attachment,
                isOp = post.isOp,
                onClick = { onMediaClick(attachment) },
                maxPreviewWidthDp = attachmentWidthDp,
                localUri = localMediaUri,
                isViewed = isMediaViewed,
                blurPreview = blurMediaPreview,
            )
        }

        if (!post.parsedComment.isEmpty) {
            Spacer(Modifier.height(sectionSpacing))
            CommentText(
                comment = post.parsedComment,
                onQuoteClick = onQuoteClick,
            )
        }

        if (post.isOp && (post.replies != null || post.images != null)) {
            Spacer(Modifier.height(sectionSpacing))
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
            Spacer(Modifier.height(if (minimal) 0.dp else 2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                if (onReply != null) {
                    TextButton(
                        onClick = onReply,
                        contentPadding = if (compact || minimal) {
                            PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        } else {
                            PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        },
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
                    val menuActions = listOfNotNull(
                        onToggleWatchThread?.let { toggleWatchThread ->
                            ExpressiveMenuAction(
                                label = stringResource(
                                    if (isWatchedThread) {
                                        R.string.thread_action_unwatch
                                    } else {
                                        R.string.thread_action_watch
                                    },
                                ),
                                onClick = toggleWatchThread,
                            )
                        },
                        onToggleArchiveThread?.let { toggleArchiveThread ->
                            ExpressiveMenuAction(
                                label = stringResource(
                                    if (isArchivedThread) {
                                        R.string.thread_action_unarchive
                                    } else {
                                        R.string.thread_action_archive
                                    },
                                ),
                                onClick = toggleArchiveThread,
                            )
                        },
                        onWatchReplies?.let { watchReplies ->
                            ExpressiveMenuAction(
                                label = stringResource(R.string.thread_action_watch_replies),
                                onClick = watchReplies,
                            )
                        },
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.thread_post_menu),
                            )
                        }
                        DropdownMenuPopup(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            ExpressiveActionMenuContent(
                                actions = menuActions,
                                onDismiss = { menuExpanded = false },
                            )
                        }
                    }
                }
            }
        }
    }

    if (flat) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                },
        ) {
            HorizontalDivider(
                color = scheme.outlineVariant.copy(alpha = 0.55f),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (emphasized) Modifier.background(containerColor) else Modifier)
                    .padding(contentPadding),
            ) {
                content()
            }
        }
    } else {
        ExpressiveCard(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                },
            shape = shape,
            containerColor = containerColor,
            contentColor = cardContentColor,
            borderColor = null,
            accentBorder = false,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            contentPadding = contentPadding,
        ) {
            content()
        }
    }
}

@Composable
private fun PostHeader(
    post: Post,
    isViewed: Boolean,
    compact: Boolean = false,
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
            style = if (compact) {
                MaterialTheme.typography.bodyMedium
            } else {
                MaterialTheme.typography.titleSmall
            },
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
        ReadPostIndicator(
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
    Spacer(Modifier.height(if (compact) 2.dp else 5.dp))
    val postNumber = stringResource(R.string.thread_post_number, post.postId)
    val formattedTime = if (post.timestampSeconds > 0L) {
        formatDateTime(post.timestampSeconds * 1000L)
    } else {
        post.dateText.orEmpty()
    }
    val dateText = formattedTime.ifBlank { post.dateText.orEmpty() }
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
