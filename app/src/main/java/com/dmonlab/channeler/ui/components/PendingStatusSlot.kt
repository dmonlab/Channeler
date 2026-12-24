package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dmonlab.channeler.ChannelerApplication
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.CaptchaPhase
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.queue.PostQueueBatch
import com.dmonlab.channeler.data.queue.PostQueueBatchStatus
import com.dmonlab.channeler.data.queue.PostQueueItemStatus
import com.dmonlab.channeler.data.queue.PostQueuePauseReason
import com.dmonlab.channeler.data.queue.canCancel
import com.dmonlab.channeler.data.queue.currentItem
import com.dmonlab.channeler.data.queue.postedCount
import com.dmonlab.channeler.data.status.PendingStatusItem
import com.dmonlab.channeler.data.status.PendingStatusState
import com.dmonlab.channeler.data.status.PendingStatusType
import com.dmonlab.channeler.ui.post.formatWaitTime
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import kotlin.math.ceil

/** The one pill that occupies a screen's middle status slot. */
@Composable
fun PendingStatusSlot(
    state: PendingStatusState,
    onPostingAction: (ActivePosting) -> Unit,
    onCaptchaAction: (CaptchaSession) -> Unit,
    onOpenPending: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
) {
    val primary = state.primary ?: return
    val multiple = state.count > 1
    when (primary.type) {
        PendingStatusType.POSTING -> primary.posting?.let { posting ->
            PostingStatusPill(
                posting = posting,
                onTap = {
                    if (multiple || posting.phase == PostingPhase.FAILED) {
                        onOpenPending()
                    } else {
                        onPostingAction(posting)
                    }
                },
                modifier = modifier,
                fillWidth = fillWidth,
                badgeCount = state.count,
            )
        }

        PendingStatusType.CAPTCHA -> primary.captcha?.let { captcha ->
            CaptchaStatusPill(
                session = captcha,
                onClick = {
                    if (multiple) onOpenPending() else onCaptchaAction(captcha)
                },
                modifier = modifier,
                fillWidth = fillWidth,
                badgeCount = state.count,
            )
        }

        PendingStatusType.QUEUE -> primary.queueBatch?.let { batch ->
            QueueStatusPill(
                batch = batch,
                captcha = primary.queueCaptcha,
                onTap = onOpenPending,
                modifier = modifier,
                fillWidth = fillWidth,
                badgeCount = state.count,
            )
        }
    }
}

/**
 * Grouped posting-activity sheet. It replaces the old basic dialog because queues need
 * richer rows, images, live timers and row-level actions rather than a two-action alert.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingStatusSheet(
    state: PendingStatusState,
    onDismiss: () -> Unit,
    onPostingAction: (ActivePosting) -> Unit,
    onDismissPosting: (ActivePosting) -> Unit,
    onCaptchaAction: (CaptchaSession) -> Unit,
    onCancelCaptcha: (CaptchaSession) -> Unit,
) {
    val context = LocalContext.current
    val queueCoordinator = remember(context) {
        (context.applicationContext as? ChannelerApplication)?.container?.postQueueCoordinator
    }
    var cancelQueueId by remember { mutableStateOf<Long?>(null) }
    val queueToCancel = state.items
        .firstOrNull { it.queueBatch?.id == cancelQueueId }
        ?.queueBatch

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ExpressiveShapes.sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            PendingActivityContent(
                state = state,
                queueCoordinator = queueCoordinator,
                onDismiss = onDismiss,
                onPostingAction = onPostingAction,
                onDismissPosting = onDismissPosting,
                onCaptchaAction = onCaptchaAction,
                onCancelCaptcha = onCancelCaptcha,
                onRequestCancelQueue = { cancelQueueId = it },
            )
        }
    }

    if (queueToCancel != null) {
        ExpressiveAlertDialog(
            onDismissRequest = { cancelQueueId = null },
            title = { Text(stringResource(R.string.pending_queue_cancel_title)) },
            text = { Text(stringResource(R.string.pending_queue_cancel_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        queueCoordinator?.cancelBatch()
                        cancelQueueId = null
                    },
                ) {
                    Text(stringResource(R.string.pending_queue_cancel_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelQueueId = null }) {
                    Text(stringResource(R.string.pending_queue_cancel_keep))
                }
            },
        )
    }
}

/** Stateless sheet body shared by the modal host and debug previews. */
@Composable
internal fun PendingActivityContent(
    state: PendingStatusState,
    queueCoordinator: com.dmonlab.channeler.data.queue.PostQueueCoordinator?,
    onDismiss: () -> Unit,
    onPostingAction: (ActivePosting) -> Unit,
    onDismissPosting: (ActivePosting) -> Unit,
    onCaptchaAction: (CaptchaSession) -> Unit,
    onCancelCaptcha: (CaptchaSession) -> Unit,
    onRequestCancelQueue: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.pending_activity_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        if (state.count > 1) {
            Text(
                text = stringResource(R.string.pending_activity_summary, state.count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.items.forEach { item ->
            PendingRow(
                item = item,
                queueCoordinator = queueCoordinator,
                onPostingAction = {
                    onDismiss()
                    onPostingAction(it)
                },
                onDismissPosting = onDismissPosting,
                onCaptchaAction = {
                    onDismiss()
                    onCaptchaAction(it)
                },
                onCancelCaptcha = onCancelCaptcha,
                onRequestCancelQueue = onRequestCancelQueue,
            )
        }
    }
}

@Composable
private fun PendingRow(
    item: PendingStatusItem,
    queueCoordinator: com.dmonlab.channeler.data.queue.PostQueueCoordinator?,
    onPostingAction: (ActivePosting) -> Unit,
    onDismissPosting: (ActivePosting) -> Unit,
    onCaptchaAction: (CaptchaSession) -> Unit,
    onCancelCaptcha: (CaptchaSession) -> Unit,
    onRequestCancelQueue: (Long) -> Unit,
) {
    when (item.type) {
        PendingStatusType.POSTING -> item.posting?.let { posting ->
            val stateLabel = postingStateLabel(posting)
            val actionLabel = when (posting.phase) {
                PostingPhase.WAITING -> stringResource(R.string.watcher_check_now)
                PostingPhase.CONFIRMED -> stringResource(R.string.inbox_open_thread)
                PostingPhase.FAILED -> if (posting.canRetry) {
                    stringResource(R.string.pending_action_retry)
                } else {
                    null
                }

                PostingPhase.POSTING -> null
            }
            PendingRowFrame(
                leading = { StatusLeading(posting.phase == PostingPhase.FAILED, posting.phase == PostingPhase.CONFIRMED) },
                title = postingTarget(posting.boardCode, posting.threadId),
                status = stateLabel,
                actionLabel = actionLabel,
                onAction = { onPostingAction(posting) },
                menuActions = listOf(
                    ExpressiveMenuAction(
                        label = stringResource(R.string.pending_action_discard),
                        onClick = { onDismissPosting(posting) },
                        destructive = true,
                    ),
                ),
            )
        }

        PendingStatusType.CAPTCHA -> item.captcha?.let { captcha ->
            val status = captchaStateLabel(captcha)
            PendingRowFrame(
                leading = {
                    StatusLeading(
                        failed = false,
                        complete = captcha.phase == CaptchaPhase.READY,
                        queued = captcha.isQueued,
                    )
                },
                title = captchaTarget(captcha),
                status = status,
                actionLabel = if (!captcha.isQueued) {
                    stringResource(R.string.pending_action_open)
                } else {
                    null
                },
                onAction = { onCaptchaAction(captcha) },
                menuActions = listOf(
                    ExpressiveMenuAction(
                        label = stringResource(R.string.captcha_cancel),
                        onClick = { onCancelCaptcha(captcha) },
                        destructive = true,
                    ),
                ),
            )
        }

        PendingStatusType.QUEUE -> item.queueBatch?.let { batch ->
            QueuePendingRow(
                batch = batch,
                captcha = item.queueCaptcha,
                queueCoordinator = queueCoordinator,
                onOpenCaptcha = onCaptchaAction,
                onRequestCancel = onRequestCancelQueue,
            )
        }
    }
}

@Composable
private fun QueuePendingRow(
    batch: PostQueueBatch,
    captcha: CaptchaSession?,
    queueCoordinator: com.dmonlab.channeler.data.queue.PostQueueCoordinator?,
    onOpenCaptcha: (CaptchaSession) -> Unit,
    onRequestCancel: (Long) -> Unit,
) {
    val item = batch.currentItem
    val position = item?.position?.coerceAtLeast(1) ?: (batch.postedCount + 1)
    val thumbnail = remember(item?.id, queueCoordinator) {
        item?.let { queueCoordinator?.fileFor(it) }
    }
    val status = when {
        captcha != null -> captchaStateLabel(captcha)
        item?.status == PostQueueItemStatus.FAILED -> item.error
            ?: stringResource(R.string.posting_status_failed)

        item?.status == PostQueueItemStatus.WAITING_COOLDOWN ->
            stringResource(R.string.pending_queue_cooldown, item.cooldownSecondsRemaining)

        batch.status == PostQueueBatchStatus.PAUSED &&
            batch.pauseReason == PostQueuePauseReason.INTERRUPTED ->
            stringResource(R.string.pending_queue_paused)

        batch.status == PostQueueBatchStatus.PAUSED &&
            batch.pauseReason == PostQueuePauseReason.BACKGROUND ->
            stringResource(R.string.pending_queue_background)

        item?.status == PostQueueItemStatus.SUBMITTING ->
            stringResource(R.string.pending_queue_posting)

        else -> stringResource(R.string.pending_queue_waiting)
    }
    val actionLabel = when {
        captcha != null && !captcha.isQueued -> stringResource(R.string.pending_action_open)
        item?.status == PostQueueItemStatus.FAILED -> stringResource(R.string.pending_action_retry)
        batch.status == PostQueueBatchStatus.PAUSED &&
            batch.pauseReason == PostQueuePauseReason.INTERRUPTED ->
            stringResource(R.string.pending_queue_resume)

        else -> null
    }
    val menuActions = buildList {
        if (captcha != null) {
            add(
                ExpressiveMenuAction(
                    label = stringResource(R.string.pending_queue_cancel_captcha),
                    onClick = { queueCoordinator?.cancelCurrentCaptcha() },
                    destructive = true,
                ),
            )
        }
        if (item?.status == PostQueueItemStatus.FAILED) {
            add(
                ExpressiveMenuAction(
                    label = stringResource(R.string.pending_queue_skip),
                    onClick = { queueCoordinator?.skipCurrent() },
                ),
            )
        }
        if (batch.canCancel) {
            add(
                ExpressiveMenuAction(
                    label = stringResource(R.string.pending_queue_cancel_remaining),
                    onClick = { onRequestCancel(batch.id) },
                    destructive = true,
                ),
            )
        }
    }
    PendingRowFrame(
        leading = {
            val image = thumbnail
            val ready = captcha?.phase == CaptchaPhase.READY
            if (image != null) {
                AsyncImage(
                    model = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(ExpressiveShapes.cardSmall),
                )
            } else {
                StatusLeading(
                    failed = item?.status == PostQueueItemStatus.FAILED,
                    complete = ready,
                    queued = captcha?.isQueued == true ||
                        (captcha == null && item?.status == PostQueueItemStatus.PENDING),
                )
            }
        },
        title = stringResource(R.string.pending_queue_title, position, batch.total),
        supporting = if (batch.isNewThread) {
            stringResource(R.string.pending_queue_target_board, batch.boardCode)
        } else {
            stringResource(
                R.string.pending_queue_target_thread,
                batch.boardCode,
                batch.threadId ?: 0L,
            )
        },
        status = status,
        actionLabel = actionLabel,
        onAction = {
            when {
                captcha != null -> onOpenCaptcha(captcha)
                item?.status == PostQueueItemStatus.FAILED -> queueCoordinator?.retryCurrent()
                else -> queueCoordinator?.resume()
            }
        },
        menuActions = menuActions,
    )
}

@Composable
private fun StatusLeading(
    failed: Boolean,
    complete: Boolean,
    queued: Boolean = false,
) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = ExpressiveShapes.pill,
        color = if (failed) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        contentColor = if (failed) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                failed -> Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )

                complete -> Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )

                queued -> Text(
                    text = "…",
                    style = MaterialTheme.typography.titleMedium,
                )

                else -> CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun PendingRowFrame(
    leading: @Composable () -> Unit,
    title: String,
    status: String,
    actionLabel: String?,
    onAction: () -> Unit,
    menuActions: List<ExpressiveMenuAction>,
    supporting: String? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.cardSmall,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (actionLabel != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel)
                    }
                }
            }
            if (menuActions.isNotEmpty()) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.pending_action_more),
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

@Composable
private fun postingTarget(boardCode: String, threadId: Long?): String =
    if (threadId != null) {
        stringResource(R.string.pending_posting_target, boardCode, threadId)
    } else {
        stringResource(R.string.pending_posting_target_unknown, boardCode)
    }

@Composable
private fun captchaTarget(captcha: CaptchaSession): String {
    val request = captcha.request
    return if (request.threadId != null) {
        stringResource(
            R.string.pending_captcha_target_thread,
            request.boardCode,
            request.threadId,
        )
    } else {
        stringResource(R.string.pending_captcha_target, request.boardCode)
    }
}

@Composable
private fun postingStateLabel(posting: ActivePosting): String = when (posting.phase) {
    PostingPhase.POSTING -> stringResource(R.string.posting_status_posting)
    PostingPhase.WAITING -> stringResource(R.string.posting_status_waiting)
    PostingPhase.CONFIRMED -> stringResource(
        R.string.posting_status_view_post,
        ceil(posting.countdownRemainingMillis / 1_000.0).toInt(),
    )

    PostingPhase.FAILED -> posting.error?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.posting_status_failed)
}

@Composable
private fun captchaStateLabel(captcha: CaptchaSession): String = when (captcha.phase) {
    CaptchaPhase.QUEUED -> stringResource(R.string.pending_captcha_queued)
    CaptchaPhase.WAITING -> stringResource(
        R.string.captcha_waiting_prompt,
        formatWaitTime(captcha.waitRemainingSeconds),
    )

    CaptchaPhase.READY -> stringResource(R.string.captcha_ready_prompt)
    CaptchaPhase.LOADING, CaptchaPhase.PREPARING ->
        stringResource(R.string.captcha_generating)
}
