package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.CaptchaPhase
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.post.ActivePosting
import com.dmonlab.channeler.data.post.PostingPhase
import com.dmonlab.channeler.data.status.PendingStatusItem
import com.dmonlab.channeler.data.status.PendingStatusState
import com.dmonlab.channeler.data.status.PendingStatusType
import com.dmonlab.channeler.ui.post.formatWaitTime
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
    }
}

/** Compact list of all pending operations, opened from the multi-status pill. */
@Composable
fun PendingStatusSheet(
    state: PendingStatusState,
    onDismiss: () -> Unit,
    onPostingAction: (ActivePosting) -> Unit,
    onDismissPosting: (ActivePosting) -> Unit,
    onCaptchaAction: (CaptchaSession) -> Unit,
    onCancelCaptcha: (CaptchaSession) -> Unit,
) {
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.pending_activity_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                state.items.forEach { item ->
                    PendingRow(
                        item = item,
                        onPostingAction = {
                            onDismiss()
                            onPostingAction(it)
                        },
                        onDismissPosting = {
                            onDismissPosting(it)
                        },
                        onCaptchaAction = {
                            onDismiss()
                            onCaptchaAction(it)
                        },
                        onCancelCaptcha = {
                            onCancelCaptcha(it)
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.pending_action_close))
            }
        },
    )
}

@Composable
private fun PendingRow(
    item: PendingStatusItem,
    onPostingAction: (ActivePosting) -> Unit,
    onDismissPosting: (ActivePosting) -> Unit,
    onCaptchaAction: (CaptchaSession) -> Unit,
    onCancelCaptcha: (CaptchaSession) -> Unit,
) {
    when (item.type) {
        PendingStatusType.POSTING -> item.posting?.let { posting ->
            val target = if (posting.threadId != null) {
                stringResource(R.string.pending_posting_target, posting.boardCode, posting.threadId)
            } else {
                stringResource(R.string.pending_posting_target_unknown, posting.boardCode)
            }
            val stateLabel = when (posting.phase) {
                PostingPhase.POSTING -> stringResource(R.string.posting_status_posting)
                PostingPhase.WAITING -> stringResource(R.string.posting_status_waiting)
                PostingPhase.CONFIRMED -> stringResource(
                    R.string.posting_status_view_post,
                    ceil(posting.countdownRemainingMillis / 1_000.0).toInt(),
                )

                PostingPhase.FAILED -> posting.error?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.posting_status_failed)
            }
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
                title = target,
                status = stateLabel,
                actionLabel = actionLabel,
                onAction = { onPostingAction(posting) },
                secondaryLabel = stringResource(R.string.pending_action_discard),
                onSecondary = { onDismissPosting(posting) },
            )
        }

        PendingStatusType.CAPTCHA -> item.captcha?.let { captcha ->
            val target = if (captcha.request.threadId != null) {
                stringResource(
                    R.string.pending_captcha_target_thread,
                    captcha.request.boardCode,
                    captcha.request.threadId,
                )
            } else {
                stringResource(R.string.pending_captcha_target, captcha.request.boardCode)
            }
            val status = when (captcha.phase) {
                CaptchaPhase.QUEUED -> stringResource(R.string.pending_captcha_queued)
                CaptchaPhase.WAITING -> stringResource(
                    R.string.captcha_waiting_prompt,
                    formatWaitTime(captcha.waitRemainingSeconds),
                )

                CaptchaPhase.READY -> stringResource(R.string.captcha_ready_prompt)
                CaptchaPhase.LOADING, CaptchaPhase.PREPARING ->
                    stringResource(R.string.captcha_generating)
            }
            PendingRowFrame(
                title = target,
                status = status,
                actionLabel = if (!captcha.isQueued) stringResource(R.string.pending_action_open) else null,
                onAction = { onCaptchaAction(captcha) },
                secondaryLabel = stringResource(R.string.captcha_cancel),
                onSecondary = { onCancelCaptcha(captcha) },
            )
        }
    }
}

@Composable
private fun PendingRowFrame(
    title: String,
    status: String,
    actionLabel: String?,
    onAction: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
            status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (actionLabel != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
            TextButton(onClick = onSecondary) { Text(secondaryLabel) }
            Spacer(Modifier.weight(1f))
        }
    }
}
