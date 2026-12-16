package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.border
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.SurfaceEffects

/**
 * Expressive modal dialog with a genuinely translucent tonal surface (`alpha < 1f`) and
 * a crisp hairline outline. Underlying app content remains subtly perceptible through
 * the dimmed dialog window while text and controls keep strong contrast.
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
    val isDark = scheme.surface.luminance() < 0.5f
    val shape = ExpressiveShapes.dialog
    val container = scheme.surfaceContainerHigh.copy(
        alpha = SurfaceEffects.dialogAlpha(isDark),
    )
    val outline = scheme.outlineVariant.copy(alpha = 0.62f)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier.border(1.dp, outline, shape),
        shape = shape,
        containerColor = container,
        tonalElevation = 0.dp,
        properties = properties,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}
