package com.dmonlab.channeler.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.CaptchaPhase
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.ui.post.formatWaitTime
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.FrostedSurface

/** Compact shell indicator shown while the captcha dialog is minimized. */
@Composable
fun CaptchaStatusPill(
    session: CaptchaSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    badgeCount: Int = 0,
) {
    val shape = ExpressiveShapes.pill
    val scheme = MaterialTheme.colorScheme
    val ready = session.phase == CaptchaPhase.READY
    val container = if (ready) scheme.tertiaryContainer else scheme.primaryContainer
    val content = if (ready) scheme.onTertiaryContainer else scheme.onPrimaryContainer
    val progress by animateFloatAsState(
        targetValue = if (session.waitTotalSeconds > 0) {
            session.waitRemainingSeconds.toFloat() / session.waitTotalSeconds
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 1_000, easing = LinearEasing),
        label = "captcha-pill-progress",
    )
    val label = when {
        session.isWaiting -> stringResource(
            R.string.captcha_waiting_prompt,
            formatWaitTime(session.waitRemainingSeconds),
        )
        ready -> stringResource(R.string.captcha_ready_prompt)
        else -> stringResource(R.string.captcha_generating)
    }
    Box(
        modifier = modifier
            .heightIn(min = FloatingRefreshLayout.ButtonSize)
            .clip(shape)
            .clickable(onClick = onClick),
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
            containerColor = container,
            contentColor = content,
            borderColor = null,
            accentBorder = false,
            accentIntensity = 0.7f,
        ) {
            Row(
                modifier = (if (fillWidth) Modifier.fillMaxSize() else Modifier.fillMaxHeight())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    ready -> Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier.size(18.dp),
                    )

                    session.isWaiting -> CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = content,
                    )

                    else -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = content,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (badgeCount > 1) "$label  +${badgeCount - 1}" else label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = content,
                    maxLines = 1,
                )
            }
        }
    }
}
