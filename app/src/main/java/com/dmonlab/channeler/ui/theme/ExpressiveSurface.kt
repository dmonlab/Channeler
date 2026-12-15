package com.dmonlab.channeler.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * User/device-resolved surface effect policy.
 *
 * Blur is only available on Android 12+ (`SDK_INT >= 31`) and is additionally gated on the
 * user's animation/effects preference. When either condition is false, [FrostedSurface]
 * falls back to a high-contrast solid tonal surface (no transparency, no blur).
 */
@Immutable
data class SurfaceEffects(
    val blurEnabled: Boolean = defaultBlurEnabled(),
    val blurRadius: Dp = 18.dp,
    val scrimAlpha: Float = 0.82f,
) {
    companion object {
        val Default = SurfaceEffects()

        /** Pure helper (unit-testable) deciding whether frosted blur should be used. */
        fun resolveBlurEnabled(animationsEnabled: Boolean, sdkInt: Int): Boolean =
            animationsEnabled && sdkInt >= Build.VERSION_CODES.S

        /** Resolves blur support for the current device. */
        private fun defaultBlurEnabled(): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
}

/** Surface effect policy for the current app settings, available to any composable. */
val LocalSurfaceEffects = staticCompositionLocalOf { SurfaceEffects.Default }

/**
 * Reusable frosted/translucent bar or overlay container.
 *
 * On Android 12+ with effects enabled it draws a soft blurred tonal wash beneath a
 * translucent scrim (using [Modifier.blur]); on API 28–30 or when animations/effects are
 * disabled it renders a solid, high-contrast tonal surface instead so contrast and
 * legibility never regress.
 *
 * @param containerColor translucent tonal base used when blur is active
 * @param solidContainerColor solid tonal fallback used when blur is unavailable/disabled
 */
@Composable
fun FrostedSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.container,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    solidContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
    blurRadius: Dp = LocalSurfaceEffects.current.blurRadius,
    showGlow: Boolean = true,
    accentBorder: Boolean = false,
    accentWidth: Dp = 1.dp,
    accentIntensity: Float = 1f,
    accentColors: List<Color>? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val effects = LocalSurfaceEffects.current
    val blurActive = effects.blurEnabled
    val baseColor = if (blurActive) containerColor else solidContainerColor
    val glowPrimary = MaterialTheme.colorScheme.primaryContainer
    val glowSecondary = MaterialTheme.colorScheme.tertiaryContainer

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseColor)
            .then(
                if (borderColor != null) {
                    Modifier.border(1.dp, borderColor, shape)
                } else {
                    Modifier
                },
            ),
    ) {
        if (blurActive) {
            if (showGlow) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .blur(blurRadius),
                ) {
                    drawCircle(
                        color = glowPrimary.copy(alpha = 0.55f),
                        radius = size.maxDimension * 0.55f,
                        center = Offset(size.width * 0.15f, size.height * 0.25f),
                    )
                    drawCircle(
                        color = glowSecondary.copy(alpha = 0.35f),
                        radius = size.maxDimension * 0.45f,
                        center = Offset(size.width * 0.85f, size.height * 0.9f),
                    )
                }
            }
            // Translucent tonal scrim keeps foreground contrast high over the blurred wash.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(baseColor.copy(alpha = effects.scrimAlpha)),
            )
        }
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
        if (accentBorder) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .ambientAccentBorder(
                        shape = shape,
                        active = true,
                        width = accentWidth,
                        intensity = accentIntensity,
                        inactiveColor = null,
                        accentColors = accentColors,
                    ),
            )
        }
    }
}

/**
 * Expressive tonal card/container built on the surface-container hierarchy.
 * Defaults to `surfaceContainerLow` over the `surface` screen background.
 */
@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.card,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    accentBorder: Boolean = false,
    accentIntensity: Float = 1f,
    accentColors: List<Color>? = null,
    shadowElevation: Dp = 0.dp,
    tonalElevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = if (accentBorder) {
            null
        } else {
            borderColor?.let { BorderStroke(1.dp, it) }
        },
    ) {
        Box {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
            if (accentBorder) {
                // Drawn above the tonal fill so the subtle luminous hairline stays crisp.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .ambientAccentBorder(
                            shape = shape,
                            active = true,
                            intensity = accentIntensity,
                            inactiveColor = null,
                            accentColors = accentColors,
                        ),
                )
            }
        }
    }
}

/**
 * Modifier equivalent of an expressive tonal surface: clips to [shape], paints [color] and
 * optionally draws a subtle tonal outline. Useful for inline chips, docks and overlays.
 */
@Composable
fun Modifier.expressiveSurface(
    shape: Shape = ExpressiveShapes.container,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
): Modifier = this
    .clip(shape)
    .background(color)
    .then(
        if (borderColor != null) {
            Modifier.border(1.dp, borderColor, shape)
        } else {
            Modifier
        },
    )

/** Convenience alias for a fully rounded pill surface shape. */
val PillShape: Shape = RoundedCornerShape(percent = 50)
