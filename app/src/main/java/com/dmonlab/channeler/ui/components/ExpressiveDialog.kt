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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalSurfaceEffects
import com.dmonlab.channeler.ui.theme.SurfaceEffects
import com.dmonlab.channeler.ui.theme.WindowBackdropBlurEffect
import com.dmonlab.channeler.ui.theme.rememberDialogWindow

/**
 * Expressive modal dialog with a genuinely translucent tonal surface (`alpha < 1f`) and
 * a crisp hairline outline.
 *
 * On Android 12+ with cross-window blur enabled it also applies real window backdrop
 * blur behind the dialog window, so underlying app content is frosted rather than just
 * dimmed. Below Android 12 (or when blur is disabled) the surface falls back to a
 * slightly more opaque tonal wash so text and controls keep strong contrast.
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
    val effects = LocalSurfaceEffects.current
    val isDark = scheme.surface.luminance() < 0.5f
    val shape = ExpressiveShapes.dialog
    val blurActive = effects.hasRealBackdropBlur
    val container = scheme.surfaceContainerHigh.copy(
        alpha = SurfaceEffects.dialogAlpha(isDark, blurActive),
    )
    val outline = scheme.outlineVariant.copy(alpha = 0.62f)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        // The dialog is its own translucent window, so this genuinely blurs the app
        // content behind it on supported devices.
        WindowBackdropBlurEffect(
            window = rememberDialogWindow(),
            enabled = effects.windowBackdropBlurEnabled,
        )
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = container,
            contentColor = scheme.onSurface,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, outline),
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
