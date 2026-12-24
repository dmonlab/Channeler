package com.dmonlab.channeler.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.settings.AppSettings
import com.dmonlab.channeler.data.settings.CardLayout
import com.dmonlab.channeler.data.settings.ReplyLayout
import com.dmonlab.channeler.ui.components.ExpressiveFilterChip
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

/**
 * Per-board layout overrides. Each selector offers an explicit Default option that
 * follows the app-wide setting; Reset clears both overrides for this board.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BoardLayoutSheet(
    boardCode: String,
    settings: AppSettings,
    onCardLayoutSelected: (CardLayout?) -> Unit,
    onReplyLayoutSelected: (ReplyLayout?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val override = settings.boardLayoutOverrideFor(boardCode)
    val hasOverride = !override.isEmpty

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = ExpressiveShapes.sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.board_layout_title, boardCode),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.board_layout_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.board_layout_close),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.board_layout_thread_cards),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        R.string.board_layout_default_hint,
                        cardLayoutLabel(settings.cardLayout),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveFilterChip(
                        selected = override.cardLayout == null,
                        onClick = { onCardLayoutSelected(null) },
                        label = { Text(stringResource(R.string.board_layout_use_default)) },
                    )
                    CardLayout.entries.forEach { layout ->
                        ExpressiveFilterChip(
                            selected = override.cardLayout == layout,
                            onClick = { onCardLayoutSelected(layout) },
                            label = { Text(cardLayoutLabel(layout)) },
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.board_layout_replies),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        R.string.board_layout_default_hint,
                        replyLayoutLabel(settings.replyLayout),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpressiveFilterChip(
                        selected = override.replyLayout == null,
                        onClick = { onReplyLayoutSelected(null) },
                        label = { Text(stringResource(R.string.board_layout_use_default)) },
                    )
                    ReplyLayout.entries.forEach { layout ->
                        ExpressiveFilterChip(
                            selected = override.replyLayout == layout,
                            onClick = { onReplyLayoutSelected(layout) },
                            label = { Text(replyLayoutLabel(layout)) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onReset,
                    enabled = hasOverride,
                ) {
                    Text(stringResource(R.string.board_layout_reset_default))
                }
            }
        }
    }
}

@Composable
private fun cardLayoutLabel(layout: CardLayout): String = stringResource(
    when (layout) {
        CardLayout.CLASSIC -> R.string.settings_card_layout_classic
        CardLayout.COMPACT -> R.string.settings_card_layout_compact
        CardLayout.GALLERY -> R.string.settings_card_layout_gallery
        CardLayout.LIST -> R.string.settings_card_layout_list
    },
)

@Composable
private fun replyLayoutLabel(layout: ReplyLayout): String = stringResource(
    when (layout) {
        ReplyLayout.CARDS -> R.string.reply_layout_cards
        ReplyLayout.COMPACT -> R.string.reply_layout_compact
        ReplyLayout.FLAT -> R.string.reply_layout_flat
        ReplyLayout.MINIMAL -> R.string.reply_layout_minimal
    },
)
