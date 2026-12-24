package com.dmonlab.channeler.ui.post

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.PassAuthState
import com.dmonlab.channeler.data.queue.PostQueueItem
import com.dmonlab.channeler.data.queue.numberedComment
import com.dmonlab.channeler.ui.components.ChannelerTonalButton
import com.dmonlab.channeler.ui.components.SignaturePill
import com.dmonlab.channeler.ui.components.SignaturePillGlyph
import com.dmonlab.channeler.ui.components.SignaturePillStyle
import com.dmonlab.channeler.ui.components.TonalTextField
import com.dmonlab.channeler.ui.components.formatFileSize
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import kotlinx.coroutines.launch

/**
 * Material 3 modal sheet hosting the reply / new-thread composer.
 *
 * The sheet keeps all draft fields in [PostComposerViewModel]; dismissing it (or the
 * captcha dialog) leaves the draft intact. A captcha challenge returned by posting is
 * rendered on top as [CaptchaDialog].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerSheet(
    viewModel: PostComposerViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onMinimized: () -> Unit = {},
    onSubmitted: (PostSubmitted) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val motion = LocalMotionSpecs.current
    val currentOnSubmitted = rememberUpdatedState(onSubmitted)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var showIdentity by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.pendingCaptcha, state.error) {
        if ((state.pendingCaptcha != null || state.error != null) && !sheetState.isVisible) {
            sheetState.show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!state.isSubmitting) onDismiss()
        },
        modifier = modifier,
        sheetState = sheetState,
        shape = ExpressiveShapes.sheet,
        contentWindowInsets = { WindowInsets.safeDrawing },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ComposerHeader(
                state = state,
                onDismiss = onDismiss,
            )

            AuthModeChip(authState = state.authState)

            if (state.isNewThread) {
                TonalTextField(
                    value = state.subject,
                    onValueChange = viewModel::onSubjectChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isSubmitting,
                    singleLine = true,
                    label = { Text(stringResource(R.string.composer_subject_label)) },
                )
            }

            TextButton(
                onClick = { showIdentity = !showIdentity },
                enabled = !state.isSubmitting,
            ) {
                Text(
                    stringResource(
                        if (showIdentity) {
                            R.string.composer_identity_toggle_hide
                        } else {
                            R.string.composer_identity_toggle_show
                        },
                    ),
                )
            }
            AnimatedVisibility(
                visible = showIdentity,
                enter = fadeIn(motion.fade()),
                exit = fadeOut(motion.fade()),
            ) {
                TonalTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isSubmitting,
                    singleLine = true,
                    label = { Text(stringResource(R.string.composer_name_label)) },
                )
            }

            TonalTextField(
                value = state.comment,
                onValueChange = viewModel::onCommentChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSubmitting,
                minLines = 5,
                maxLines = 12,
                label = { Text(stringResource(R.string.composer_comment_label)) },
                placeholder = {
                    val selected = state.selectedQueueItem
                    val queueCount = state.queuedDraftItems.size
                    val numberedPlaceholder = selected?.takeIf {
                        state.numberComments && queueCount >= 2
                    }?.let { item ->
                        numberedComment(
                            comment = item.comment,
                            position = state.selectedQueuePosition,
                            total = queueCount,
                            enabled = true,
                        )
                    }
                    Text(
                        if (!numberedPlaceholder.isNullOrBlank()) {
                            numberedPlaceholder
                        } else {
                            stringResource(
                                if (state.isNewThread) {
                                    R.string.composer_comment_placeholder_thread
                                } else {
                                    R.string.composer_comment_placeholder_reply
                                },
                            )
                        },
                    )
                },
            )
            if (state.numberComments && state.queuedDraftItems.size >= 2) {
                Text(
                    text = stringResource(
                        R.string.composer_number_preview,
                        state.selectedQueuePosition,
                        state.queuedDraftItems.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AttachmentSection(
                state = state,
                itemFile = viewModel::fileForQueueItem,
                onPick = viewModel::onAttachmentsSelected,
                onSelect = viewModel::selectQueueItem,
                onRemove = viewModel::removeQueueItem,
                onRemoveLegacy = viewModel::removeAttachment,
                onMove = viewModel::moveQueueItem,
                onNumberToggle = viewModel::setNumberComments,
            )

            ComposerFeedback(state = state)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !state.isSubmitting,
                    shape = ExpressiveShapes.pill,
                ) {
                    Text(stringResource(R.string.composer_cancel))
                }
                Spacer(Modifier.weight(1f))
                val queueCount = state.queuedDraftItems.size
                val submitLabel = when {
                    state.isSubmitting -> stringResource(R.string.composer_submitting)
                    state.isImportingAttachments -> stringResource(R.string.composer_importing_images)
                    state.cooldownSeconds > 0L -> stringResource(
                        R.string.composer_retry_in,
                        state.cooldownSeconds,
                    )

                    queueCount > 1 -> stringResource(
                        if (state.isNewThread) {
                            R.string.composer_submit_queue_thread
                        } else {
                            R.string.composer_submit_queue_reply
                        },
                        1,
                        queueCount,
                    )

                    state.isNewThread -> stringResource(R.string.composer_submit_thread)
                    else -> stringResource(R.string.composer_submit_reply)
                }
                SignaturePill(
                    text = submitLabel,
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        val hadContent = state.hasContent
                        viewModel.submit()
                        if (hadContent) {
                            val latest = viewModel.uiState.value
                            if (latest.error == null) {
                                scope.launch {
                                    sheetState.hide()
                                    val after = viewModel.uiState.value
                                    if (after.pendingCaptcha == null && after.error == null) {
                                        onMinimized()
                                    }
                                }
                            }
                        }
                    },
                    enabled = state.canSubmit,
                    style = SignaturePillStyle.SOLID,
                    glyph = if (state.isNewThread) {
                        SignaturePillGlyph.MAGIC_PENCIL
                    } else {
                        SignaturePillGlyph.SPARKLE
                    },
                    loading = state.isSubmitting || state.isImportingAttachments,
                )
            }
        }
    }

    state.pendingCaptcha?.let { request ->
        CaptchaDialog(
            request = request,
            onSolved = viewModel::onCaptchaSolved,
            onDismiss = viewModel::onCaptchaDismissed,
        )
    }
}

@Composable
private fun ComposerHeader(
    state: PostComposerState,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val mode = state.mode
            val title = when (mode) {
                is ComposerMode.Reply -> stringResource(
                    R.string.composer_reply_title,
                    mode.boardCode,
                    mode.threadId,
                )

                is ComposerMode.NewThread -> stringResource(
                    R.string.composer_new_thread_title,
                    mode.boardCode,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onDismiss,
            enabled = !state.isSubmitting,
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.action_close),
            )
        }
    }
}

@Composable
private fun AuthModeChip(authState: PassAuthState) {
    val scheme = MaterialTheme.colorScheme
    val (labelRes, containerColor, contentColor) = when (authState) {
        is PassAuthState.Active -> Triple(
            R.string.composer_auth_pass,
            scheme.primaryContainer,
            scheme.onPrimaryContainer,
        )

        is PassAuthState.Expired -> Triple(
            R.string.composer_auth_expired,
            scheme.tertiaryContainer,
            scheme.onTertiaryContainer,
        )

        PassAuthState.SignedOut -> Triple(
            R.string.composer_auth_captcha,
            scheme.secondaryContainer,
            scheme.onSecondaryContainer,
        )
    }
    Surface(
        shape = ExpressiveShapes.pill,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AttachmentSection(
    state: PostComposerState,
    itemFile: (PostQueueItem) -> java.io.File?,
    onPick: (List<Uri>) -> Unit,
    onSelect: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onRemoveLegacy: () -> Unit,
    onMove: (Long, Int) -> Unit,
    onNumberToggle: (Boolean) -> Unit,
) {
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES),
    ) { uris ->
        if (uris.isNotEmpty()) onPick(uris)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChannelerTonalButton(
            onClick = {
                picker.launch(
                    PickVisualMediaRequest(
                        mediaType = ActivityResultContracts.PickVisualMedia.ImageAndVideo,
                    ),
                )
            },
            enabled = !state.isSubmitting &&
                !state.isImportingAttachments &&
                state.queuedDraftItems.size < MAX_IMAGES,
        ) {
            if (state.isImportingAttachments) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                stringResource(
                    if (state.queuedDraftItems.isEmpty()) {
                        R.string.composer_attach
                    } else {
                        R.string.composer_add_images
                    },
                ),
            )
        }

        if (state.queuedDraftItems.isNotEmpty()) {
            val selected = state.selectedQueueItem
            val selectedIndex = state.queuedDraftItems.indexOfFirst { it.id == selected?.id }
            Text(
                text = stringResource(
                    R.string.composer_queue_summary,
                    state.queuedDraftItems.size,
                    selectedIndex + 1,
                ),
                style = MaterialTheme.typography.titleSmall,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    items = state.queuedDraftItems,
                    key = { _, item -> item.id },
                ) { index, item ->
                    val isSelected = item.id == selected?.id
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(ExpressiveShapes.cardSmall)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = ExpressiveShapes.cardSmall,
                            )
                            .clickable(enabled = !state.isSubmitting) { onSelect(item.id) },
                    ) {
                        AsyncImage(
                            model = itemFile(item),
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp),
                            shape = ExpressiveShapes.pill,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.composer_queue_position,
                                    index + 1,
                                    state.queuedDraftItems.size,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        IconButton(
                            onClick = { onRemove(item.id) },
                            enabled = !state.isSubmitting && !state.isImportingAttachments,
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(
                                    R.string.composer_remove_queued_image,
                                    index + 1,
                                ),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selected?.displayName.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { selected?.let { onMove(it.id, -1) } },
                    enabled = selectedIndex > 0 && !state.isSubmitting,
                ) {
                    Text(stringResource(R.string.composer_move_earlier))
                }
                TextButton(
                    onClick = { selected?.let { onMove(it.id, 1) } },
                    enabled = selectedIndex >= 0 &&
                        selectedIndex < state.queuedDraftItems.lastIndex &&
                        !state.isSubmitting,
                ) {
                    Text(stringResource(R.string.composer_move_later))
                }
            }
            if (state.queuedDraftItems.size >= 2) {
                FilterChip(
                    selected = state.numberComments,
                    onClick = { onNumberToggle(!state.numberComments) },
                    enabled = !state.isSubmitting && !state.isImportingAttachments,
                    label = { Text(stringResource(R.string.composer_number_comments)) },
                )
            }
        }

        val attachment = state.attachment
        if (attachment != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.cardSmall,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = null,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = attachment.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOfNotNull(
                            formatFileSize(attachment.sizeBytes),
                            attachment.mimeType,
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    TextButton(
                        onClick = onRemoveLegacy,
                        enabled = !state.isSubmitting,
                    ) {
                        Text(stringResource(R.string.composer_remove_attachment))
                    }
                }
            }
        }
    }
}

private const val MAX_IMAGES = 20

@Composable
private fun ComposerFeedback(state: PostComposerState) {
    val error = state.error
    if (error != null) {
        val message = when (error) {
            is ComposerError.Validation -> error.message
            is ComposerError.Attachment -> error.message
            ComposerError.Banned -> stringResource(R.string.composer_error_banned)
            is ComposerError.Rejected -> stringResource(R.string.composer_error_rejected, error.reason)
            ComposerError.AuthExpired -> stringResource(R.string.composer_error_auth_expired)
            is ComposerError.NetworkError -> stringResource(R.string.composer_error_network, error.message)
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.card,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
    if (state.cooldownSeconds > 0L) {
        Text(
            text = stringResource(R.string.composer_cooldown, state.cooldownSeconds),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private fun readAttachment(
    context: Context,
    uri: Uri,
): ComposerAttachment {
    val resolver = context.contentResolver
    var displayName: String? = null
    var sizeBytes: Long? = null
    try {
        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                    displayName = cursor.getString(nameIndex)
                }
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex)
                }
            }
        }
    } catch (_: Exception) {
        // Fall back to the URI-derived name/MIME below when metadata isn't queryable.
    }
    val mimeType = runCatching { resolver.getType(uri) }.getOrNull()
    return ComposerAttachment(
        uri = uri,
        displayName = displayName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "attachment",
        sizeBytes = sizeBytes,
        mimeType = mimeType,
    )
}
