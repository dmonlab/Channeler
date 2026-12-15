package com.dmonlab.channeler.ui.thread

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.model.Post
import com.dmonlab.channeler.ui.components.BadgeChip
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalAppTextStyles

/**
 * Compact placeholder row for a reply hidden/collapsed by a filter.
 *
 * Keeping this row in the LazyColumn preserves the 1:1 post index used by quote
 * jumping; the revealed post is swapped in via the ViewModel's `revealedPostIds`.
 */
@Composable
fun FilteredPostPlaceholder(
    post: Post,
    isHidden: Boolean,
    ruleNames: List<String>,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    ExpressiveCard(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = scheme.surfaceContainer,
        borderColor = scheme.secondary.copy(alpha = 0.45f),
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (post.isOp) {
                        BadgeChip(text = stringResource(R.string.badge_op))
                    }
                    val textRes = when {
                        isHidden && post.isOp -> R.string.thread_op_hidden_placeholder
                        isHidden -> R.string.thread_hidden_post_placeholder
                        else -> R.string.thread_collapsed_post_placeholder
                    }
                    Text(
                        text = stringResource(textRes, post.postId),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (ruleNames.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.thread_hidden_post_rule,
                            ruleNames.joinToString(", "),
                        ),
                        style = LocalAppTextStyles.current.metadata,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FilledTonalButton(
                onClick = onReveal,
                shape = ExpressiveShapes.pill,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.thread_hidden_post_show),
                    maxLines = 1,
                )
            }
        }
    }
}

/** Summary banner shown at the top of a thread with hidden or collapsed posts. */
@Composable
fun ThreadFilterBanner(
    hiddenCount: Int,
    collapsedCount: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    ExpressiveCard(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.card,
        containerColor = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        borderColor = scheme.secondary.copy(alpha = 0.35f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = ExpressiveShapes.pill,
                color = scheme.secondary,
                contentColor = scheme.onSecondary,
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(18.dp),
                )
            }
            Text(
                text = stringResource(
                    R.string.thread_filter_banner,
                    hiddenCount,
                    collapsedCount,
                ),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
