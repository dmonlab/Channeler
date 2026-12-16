package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dmonlab.channeler.ui.theme.ExpressiveShapes

/**
 * Expressive modal dialog with a solid Material 3 tonal surface and a crisp outline.
 */
@Composable
fun ExpressiveAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    val scheme = MaterialTheme.colorScheme
    val shape = ExpressiveShapes.dialog

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = scheme.surfaceContainerHigh.copy(alpha = 1f),
            contentColor = scheme.onSurface,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 1f)),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                title?.let { slot ->
                    Box(modifier = Modifier.padding(bottom = 16.dp)) { slot() }
                }
                text?.let { slot ->
                    Box(modifier = Modifier.padding(bottom = 24.dp)) { slot() }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}
