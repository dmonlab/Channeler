package com.dmonlab.channeler.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class SignaturePillStyle { HERO, SOLID, TONAL }

/** Leading glyph shown inside an action pill. */
enum class SignaturePillGlyph { SPARKLE, MAGIC_PENCIL }

/**
 * Primary/secondary action pill backed by stock Material 3 Expressive Button and
 * FilledTonalButton components with their shape-morphing expressive behaviors.
 * The legacy parameter surface is preserved for existing callers.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SignaturePill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    style: SignaturePillStyle = SignaturePillStyle.SOLID,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    glyph: SignaturePillGlyph = SignaturePillGlyph.SPARKLE,
    icon: ImageVector? = null,
    loading: Boolean = false,
    loadingProgress: Float? = null,
    visualHeight: Dp? = null,
) {
    val glyphSize = if (compact) 16.dp else 18.dp
    val showLeading = loading || icon != null ||
        (style != SignaturePillStyle.TONAL && enabled)
    val buttonModifier = if (visualHeight != null) {
        modifier
            .heightIn(min = visualHeight)
            .semantics { contentDescription = text }
    } else {
        modifier.semantics { contentDescription = text }
    }
    val effectiveEnabled = enabled && !loading
    // A loading button stays tappable-looking (active colors) but blocks duplicate taps.
    val loadingActive = loading && enabled
    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        ) {
            if (showLeading) {
                when {
                    loading -> if (loadingProgress != null) {
                        CircularProgressIndicator(
                            progress = { loadingProgress },
                            modifier = Modifier.size(glyphSize),
                            strokeWidth = 2.dp,
                            color = LocalContentColor.current,
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(glyphSize),
                            strokeWidth = 2.dp,
                            color = LocalContentColor.current,
                        )
                    }

                    icon != null -> Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(glyphSize),
                    )

                    glyph == SignaturePillGlyph.MAGIC_PENCIL -> Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(glyphSize),
                    )

                    else -> MonochromeSparkleGlyph(
                        tint = LocalContentColor.current,
                        size = glyphSize,
                    )
                }
            }
            Text(
                text = text,
                style = if (compact) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.labelLarge
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
            )
        }
    }
    if (style == SignaturePillStyle.TONAL) {
        val baseColors = ButtonDefaults.filledTonalButtonColors()
        FilledTonalButton(
            onClick = onClick,
            shapes = ButtonDefaults.shapes(),
            modifier = buttonModifier,
            enabled = effectiveEnabled,
            colors = if (loadingActive) {
                ButtonDefaults.filledTonalButtonColors(
                    disabledContainerColor = baseColors.containerColor,
                    disabledContentColor = baseColors.contentColor,
                )
            } else {
                baseColors
            },
            interactionSource = interactionSource,
            content = { content() },
        )
    } else {
        val baseColors = ButtonDefaults.buttonColors()
        Button(
            onClick = onClick,
            shapes = ButtonDefaults.shapes(),
            modifier = buttonModifier,
            enabled = effectiveEnabled,
            colors = if (loadingActive) {
                ButtonDefaults.buttonColors(
                    disabledContainerColor = baseColors.containerColor,
                    disabledContentColor = baseColors.contentColor,
                )
            } else {
                baseColors
            },
            interactionSource = interactionSource,
            content = { content() },
        )
    }
}
