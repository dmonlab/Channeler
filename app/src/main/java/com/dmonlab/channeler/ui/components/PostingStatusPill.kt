package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.CaptchaPhase
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.queue.PostQueueBatch
import com.dmonlab.channeler.data.queue.PostQueueBatchStatus
import com.dmonlab.channeler.data.queue.PostQueueItemStatus
import com.dmonlab.channeler.data.queue.currentItem
import com.dmonlab.channeler.data.queue.postedCount
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface
import kotlin.math.ceil

/**
 * Shared posting/waiting/countdown control. Uses the same tonal pill surface and accent
 * border as the floating refresh and reply controls.
 */
@Composable
fun PostingStatusPill(
    posting: ActivePosting,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    countdownSeconds: Int = 5,
    fillWidth: Boolean = false,
    badgeCount: Int = 0,
) {
    val totalMillis = countdownSeconds.coerceAtLeast(1) * 1_000L
    val remaining = if (posting.phase == PostingPhase.CONFIRMED) {
        ceil(posting.countdownRemainingMillis.coerceAtLeast(0L) / 1_000.0).toInt()
    } else {
        countdownSeconds
    }
    val countdownProgress = if (posting.phase == PostingPhase.CONFIRMED) {
        (posting.countdownRemainingMillis.coerceAtLeast(0L).toFloat() / totalMillis).coerceIn(0f, 1f)
    } else {
        1f
    }

    val loading = posting.phase == PostingPhase.POSTING || posting.phase == PostingPhase.WAITING
    val label = when (posting.phase) {
        PostingPhase.POSTING -> stringResource(R.string.posting_status_posting)
        PostingPhase.WAITING -> stringResource(R.string.posting_status_waiting)
        PostingPhase.CONFIRMED -> stringResource(R.string.posting_status_view_post, remaining)
        PostingPhase.FAILED -> stringResource(R.string.posting_status_failed)
    }
    val scheme = MaterialTheme.colorScheme
    val failed = posting.phase == PostingPhase.FAILED
    val containerColor = if (failed) scheme.errorContainer else scheme.primaryContainer
    val contentColor = if (failed) scheme.onErrorContainer else scheme.onPrimaryContainer
    val interactive = posting.phase != PostingPhase.POSTING
    val shape = ExpressiveShapes.pill

    Box(
        modifier = modifier
            .heightIn(min = FloatingRefreshLayout.ButtonSize)
            .clip(shape)
            .then(if (interactive) Modifier.clickable(onClick = onTap) else Modifier),
    ) {
        FrostedSurface(
            modifier = if (fillWidth) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxHeight()
                    .wrapContentWidth()
            },
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            borderColor = null,
            accentBorder = false,
        ) {
            Row(
                modifier = (if (fillWidth) Modifier.fillMaxSize() else Modifier.fillMaxHeight())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                when {
                    loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = contentColor,
                        )
                    }

                    posting.phase == PostingPhase.CONFIRMED -> {
                        CircularProgressIndicator(
                            progress = { countdownProgress },
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = contentColor,
                        )
                    }

                    posting.phase == PostingPhase.FAILED -> {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (loading || posting.phase == PostingPhase.CONFIRMED || posting.phase == PostingPhase.FAILED) {
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (badgeCount > 1) "$label  +${badgeCount - 1}" else label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Compact progress control for the active image batch; always opens the activity sheet. */
@Composable
fun QueueStatusPill(
    batch: PostQueueBatch,
    captcha: CaptchaSession?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    badgeCount: Int = 0,
) {
    val current = batch.currentItem
    val currentPosition = current?.position?.coerceAtLeast(1) ?: (batch.postedCount + 1)
    val paused = batch.status == PostQueueBatchStatus.PAUSED
    val cooldown = current?.takeIf { it.status == PostQueueItemStatus.WAITING_COOLDOWN }
        ?.cooldownSecondsRemaining ?: 0
    val label = when {
        paused && batch.pauseReason != null ->
            stringResource(R.string.queue_status_paused, currentPosition, batch.total)

        captcha?.phase == CaptchaPhase.READY ->
            stringResource(R.string.queue_status_captcha, currentPosition, batch.total)

        cooldown > 0 ->
            stringResource(R.string.queue_status_cooldown, cooldown, currentPosition, batch.total)

        else -> stringResource(R.string.queue_status_posting, currentPosition, batch.total)
    }
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (paused) scheme.errorContainer else scheme.primaryContainer
    val contentColor = if (paused) scheme.onErrorContainer else scheme.onPrimaryContainer
    val shape = ExpressiveShapes.pill
    Box(
        modifier = modifier
            .heightIn(min = FloatingRefreshLayout.ButtonSize)
            .clip(shape)
            .clickable(onClick = onTap),
    ) {
        FrostedSurface(
            modifier = if (fillWidth) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxHeight()
                    .wrapContentWidth()
            },
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            borderColor = null,
            accentBorder = false,
        ) {
            Row(
                modifier = (if (fillWidth) Modifier.fillMaxSize() else Modifier.fillMaxHeight())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                if (paused) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = contentColor,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (badgeCount > 1) "$label  +${badgeCount - 1}" else label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
