package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.dmonlab.channeler.ui.components.ThreadBadgeRow
import com.dmonlab.channeler.ui.components.formatTimestamp

/** One post card in the thread view (OP and replies share this layout). */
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
) {
    val borderColor = when {
        isHighlighted -> MaterialTheme.colorScheme.primary
        isFilterHighlighted -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    val emphasized = isHighlighted || isFilterHighlighted
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = when {
                post.isOp -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
                isFilterHighlighted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.18f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = if (emphasized) 2.dp else 1.dp,
            color = borderColor,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (emphasized) 3.dp else 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            PostHeader(post = post)

            if (isRevealed || (isFilterHighlighted && filterRuleNames.isNotEmpty())) {
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isRevealed) {
                        BadgeChip(
                            text = stringResource(R.string.thread_filter_revealed),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (isFilterHighlighted && filterRuleNames.isNotEmpty()) {
                        BadgeChip(
                            text = stringResource(
                                R.string.thread_filter_highlighted,
                                filterRuleNames.joinToString(", "),
                            ),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (post.isSpoiler) {
                        BadgeChip(
                            text = stringResource(R.string.badge_spoiler),
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    ThreadBadgeRow(
                        isSticky = post.isSticky,
                        isClosed = post.isClosed,
                        isArchived = post.isArchived,
                    )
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
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PostHeader(post: Post) {
    val author = post.authorName ?: stringResource(R.string.thread_anonymous)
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
            modifier = Modifier.weight(1f, fill = false),
        )
        val capcode = post.capcode
        if (!capcode.isNullOrBlank()) {
            BadgeChip(
                text = stringResource(R.string.badge_capcode, capcode),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        val tripcode = post.tripcode
        if (!tripcode.isNullOrBlank()) {
            Text(
                text = if (tripcode.startsWith("!")) tripcode else "!$tripcode",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        val country = post.countryCode
        if (!country.isNullOrBlank()) {
            Text(
                text = "[$country]",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
    Spacer(Modifier.height(2.dp))
    val postNumber = stringResource(R.string.thread_post_number, post.postId)
    val dateText = post.dateText ?: formatTimestamp(post.timestampSeconds)
    Text(
        text = if (dateText.isBlank()) postNumber else "$dateText · $postNumber",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
