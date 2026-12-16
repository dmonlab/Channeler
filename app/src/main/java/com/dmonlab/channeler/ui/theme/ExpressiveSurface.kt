package com.dmonlab.channeler.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild

/**
 * User/device-resolved surface effect policy.
 *
 * The app is designed around crisp translucent tonal surfaces and resolves this policy
 * with blur disabled, so no forced window or graphics blur is applied. The blur gates
 * remain as pure, unit-testable helpers for optional future use; every surface renders
 * as a genuine translucent tonal colour (`0 < alpha < 1`) rather than an opaque fake,
 * tuned per light/dark theme so foreground text/icons keep high contrast and a subtle
 * hairline border stays crisp.
 */
@Immutable
data class SurfaceEffects(
    val blurEnabled: Boolean = false,
    val blurRadius: Dp = 18.dp,
    val scrimAlpha: Float = DEFAULT_SCRIM_ALPHA,
    val windowBackdropBlurEnabled: Boolean = blurEnabled,
) {
    /** True only when both render blur and the platform window backdrop blur are usable. */
    val hasRealBackdropBlur: Boolean
        get() = blurEnabled && windowBackdropBlurEnabled

    companion object {
        val Default = SurfaceEffects()

        /** Default alpha used when real backdrop/window blur is active. */
        const val DEFAULT_SCRIM_ALPHA = 0.62f

        /** High-contrast translucent fallback alphas (strictly below 1f). */
        const val LIGHT_FALLBACK_ALPHA = 0.92f
        const val DARK_FALLBACK_ALPHA = 0.88f

        /** Translucent alpha for tonal cards over the screen background. */
        const val LIGHT_CARD_ALPHA = 0.94f
        const val DARK_CARD_ALPHA = 0.90f

        /** Translucent alpha for modal dialogs. */
        const val LIGHT_DIALOG_ALPHA = 0.96f
        const val DARK_DIALOG_ALPHA = 0.94f

        /** Hairline border alpha used when real blur is active. */
        const val BORDER_BLUR_ALPHA = 0.42f

        /** Extra border alpha added in the no-blur fallback to keep the hairline crisp. */
        const val BORDER_FALLBACK_BOOST = 0.16f

        /** Pure helper (unit-testable) deciding whether real blur may be used. */
        fun resolveBlurEnabled(animationsEnabled: Boolean, sdkInt: Int): Boolean =
            animationsEnabled && sdkInt >= Build.VERSION_CODES.S

        /**
         * Pure runtime gate: requires the Android 12+ blur APIs *and* a compositor that
         * currently reports cross-window blur as enabled.
         */
        fun resolveBlurEnabled(
            animationsEnabled: Boolean,
            sdkInt: Int,
            crossWindowBlurEnabled: Boolean,
        ): Boolean = resolveBlurEnabled(animationsEnabled, sdkInt) && crossWindowBlurEnabled

        /**
         * Full runtime gate including the user's opt-in [windowBlurEnabled] setting.
         * Pure so it can be exercised on the JVM without a device or compositor.
         */
        fun resolveBlurEnabled(
            animationsEnabled: Boolean,
            sdkInt: Int,
            crossWindowBlurEnabled: Boolean,
            windowBlurEnabled: Boolean,
        ): Boolean = resolveBlurEnabled(animationsEnabled, sdkInt, crossWindowBlurEnabled) &&
            windowBlurEnabled

        /** Pure helper for window-level backdrop blur availability. */
        fun resolveWindowBackdropBlurEnabled(
            animationsEnabled: Boolean,
            sdkInt: Int,
            crossWindowBlurEnabled: Boolean,
        ): Boolean = resolveBlurEnabled(animationsEnabled, sdkInt, crossWindowBlurEnabled)

        /**
         * Resolves the translucent container alpha for the current theme and blur state.
         *
         * Every branch returns a value in `0.52..0.88`, so underlying content is always
         * perceptible while text/icons retain strong contrast. Light themes use a slightly
         * more opaque wash than dark themes to keep dark foreground text legible over
         * arbitrarily coloured media/content beneath the surface.
         */
        fun resolveScrimAlpha(
            isDark: Boolean,
            blurEnabled: Boolean,
            blurScrimAlpha: Float = DEFAULT_SCRIM_ALPHA,
        ): Float {
            if (!blurEnabled) {
                return if (isDark) DARK_FALLBACK_ALPHA else LIGHT_FALLBACK_ALPHA
            }
            val safeConfigured = if (blurScrimAlpha.isNaN() || blurScrimAlpha.isInfinite()) {
                DEFAULT_SCRIM_ALPHA
            } else {
                blurScrimAlpha
            }
            val themed = if (isDark) safeConfigured - 0.03f else safeConfigured + 0.03f
            return themed.coerceIn(0.52f, 0.84f)
        }

        /** Resolves a genuinely translucent surface colour (alpha strictly below 1f). */
        fun translucentSurfaceColor(
            color: Color,
            isDark: Boolean,
            blurEnabled: Boolean,
            blurScrimAlpha: Float = DEFAULT_SCRIM_ALPHA,
        ): Color {
            // Respect an explicit palette/media alpha (for example a 0.30 black media
            // scrim) while still clamping it below fully opaque.
            val alpha = if (color.alpha < 0.999f) {
                color.alpha
            } else {
                resolveScrimAlpha(isDark, blurEnabled, blurScrimAlpha)
            }
            return color.copy(alpha = alpha.coerceIn(0.08f, 0.96f))
        }

        fun cardAlpha(isDark: Boolean): Float =
            if (isDark) DARK_CARD_ALPHA else LIGHT_CARD_ALPHA

        fun dialogAlpha(isDark: Boolean, blurActive: Boolean = false): Float {
            val base = if (isDark) DARK_DIALOG_ALPHA else LIGHT_DIALOG_ALPHA
            // Frosted glass needs less tonal wash: real window blur does the heavy lifting.
            return if (blurActive) base - 0.10f else base
        }

        /**
         * Resolves a hairline border alpha for the current blur state. With real blur
         * active the frosted surface already separates foreground from content, so the
         * border stays light; in the no-blur fallback the tonal wash is more opaque, so
         * the hairline is strengthened to stay crisp.
         */
        fun resolveBorderAlpha(baseAlpha: Float, blurActive: Boolean): Float {
            val safe = if (baseAlpha.isNaN() || baseAlpha.isInfinite()) {
                BORDER_BLUR_ALPHA
            } else {
                baseAlpha
            }
            return if (blurActive) {
                safe.coerceIn(0f, 1f)
            } else {
                (safe + BORDER_FALLBACK_BOOST).coerceIn(0f, 1f)
            }
        }
    }
}

/** Surface effect policy for the current app settings, available to any composable. */
val LocalSurfaceEffects = staticCompositionLocalOf { SurfaceEffects.Default }

/**
 * Shared [HazeState] for the app shell's backdrop-blur source. Floating surfaces that
 * overlay scrolling content (refresh button, chrome bars) read this to frost what sits
 * behind them. Null outside the app shell.
 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Reusable translucent tonal bar or overlay container.
 *
 * The app renders crisp, high-contrast translucent tonal surfaces (`alpha < 1f`) with a
 * hairline border — never an opaque box, never a decorative glow wash and never a forced
 * blur pass. If a caller explicitly opts into real blur via [LocalSurfaceEffects], the
 * lower-alpha tonal layer is still painted as a clean translucent surface.
 *
 * @param containerColor translucent tonal base used when blur is active
 * @param solidContainerColor translucent tonal fallback used when blur is unavailable
 * @param containerAlpha optional explicit alpha override; must still stay below 1f
 */
@Composable
fun FrostedSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.container,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    solidContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = SurfaceEffects.BORDER_BLUR_ALPHA,
    ),
    accentBorder: Boolean = false,
    accentWidth: Dp = 1.dp,
    accentIntensity: Float = 1f,
    accentColors: List<Color>? = null,
    containerAlpha: Float? = null,
    hazeState: HazeState? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val effects = LocalSurfaceEffects.current
    val blurActive = effects.blurEnabled
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val baseColor = if (blurActive) containerColor else solidContainerColor
    val resolvedColor = if (containerAlpha != null) {
        val safeAlpha = if (containerAlpha.isNaN() || containerAlpha.isInfinite()) {
            SurfaceEffects.resolveScrimAlpha(isDark, blurActive, effects.scrimAlpha)
        } else {
            containerAlpha
        }
        baseColor.copy(alpha = safeAlpha.coerceIn(0.08f, 0.96f))
    } else {
        SurfaceEffects.translucentSurfaceColor(
            color = baseColor,
            isDark = isDark,
            blurEnabled = blurActive,
            blurScrimAlpha = effects.scrimAlpha,
        )
    }
    val baseBorder = borderColor ?: scheme.outlineVariant.copy(alpha = SurfaceEffects.BORDER_BLUR_ALPHA)
    val resolvedBorder = baseBorder.copy(
        alpha = SurfaceEffects.resolveBorderAlpha(baseBorder.alpha, blurActive),
    )

    Box(
        modifier = modifier.clip(shape),
    ) {
        if (hazeState != null && effects.blurEnabled) {
            // Real frosted-glass backdrop: blur the content scrolling behind this surface
            // (Android 12+). The tint stays translucent so the blurred content shows
            // through, while the hairline border below keeps the edge crisp.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .hazeChild(
                        state = hazeState,
                        shape = shape,
                        style = HazeStyle(
                            tint = resolvedColor,
                            blurRadius = effects.blurRadius,
                            noiseFactor = 0f,
                        ),
                    ),
            )
        } else {
            // Genuine translucent tonal scrim. Because it is drawn with alpha < 1f, the
            // underlying scrolling content/media remains perceptible through the surface.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(resolvedColor),
            )
        }
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (borderColor != null) {
                        Modifier.border(1.dp, resolvedBorder, shape)
                    } else {
                        Modifier
                    },
                ),
        )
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
 * Defaults to `surfaceContainerLow` over the `surface` screen background and carries a
 * subtle translucency (alpha strictly below 1f) plus a hairline tonal border.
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
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val resolvedContainerColor = if (containerColor.alpha >= 0.999f) {
        containerColor.copy(alpha = SurfaceEffects.cardAlpha(isDark))
    } else {
        containerColor
    }
    Surface(
        modifier = modifier,
        shape = shape,
        color = resolvedContainerColor,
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
