package com.dmonlab.channeler.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure helpers behind the crisp tonal accent hairline used for active/focused elements.
 *
 * The accent is intentionally flat and high-contrast: a single tonal stroke (no gradient,
 * shine or glow), with its alpha scaled by the requested intensity. Effects-enabled mode
 * uses a slightly stronger alpha than the fallback, but both remain undecorated.
 */
object AmbientAccent {

    /** Alpha used for the active tonal accent stroke when effects are enabled. */
    const val ActiveAlpha: Float = 0.55f

    /** Alpha used for the single-stop fallback stroke when effects are unavailable. */
    const val FallbackAlpha: Float = 0.45f

    /**
     * Resolves the border colour for the given base [colors].
     *
     * Always returns at most one crisp accent stop. Additional colors are accepted for
     * source compatibility but are intentionally not blended into a gradient.
     *
     * @param colors base accent hues (opaque or translucent); the first is used
     * @param effects current surface effect policy selecting active vs fallback alpha
     * @param intensity 0..1 overall strength multiplier (NaN falls back to 1)
     */
    fun resolve(
        colors: List<Color>,
        effects: SurfaceEffects,
        intensity: Float = 1f,
    ): List<Color> {
        if (colors.isEmpty()) return emptyList()
        val strength = if (intensity.isNaN()) 1f else intensity.coerceIn(0f, 1f)
        val baseAlpha = if (effects.blurEnabled) ActiveAlpha else FallbackAlpha
        return listOf(colors.first().copy(alpha = (baseAlpha * strength).coerceIn(0f, 1f)))
    }

    /** Default accent hue derived from the active Material 3 colour scheme. */
    @Composable
    internal fun defaultColors(): List<Color> = listOf(MaterialTheme.colorScheme.primary)
}

/**
 * Draws a crisp solid tonal accent hairline around an element.
 *
 * Use this for active or focused elements (active search pill, OP post card, highlighted
 * filter match, active archive sync card, primary media action pills). When [active] is
 * false the modifier falls back to the normal subtle tonal outline so inactive surfaces
 * stay quiet. Never draws a multi-stop gradient, glow or blurred halo.
 */
@Composable
fun Modifier.ambientAccentBorder(
    shape: Shape = ExpressiveShapes.card,
    active: Boolean = true,
    width: Dp = 1.25.dp,
    intensity: Float = 1f,
    inactiveColor: Color? = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    accentColors: List<Color>? = null,
): Modifier {
    if (!active) {
        return if (inactiveColor != null) {
            border(1.dp, inactiveColor, shape)
        } else {
            this
        }
    }
    val effects = LocalSurfaceEffects.current
    val colors = accentColors ?: AmbientAccent.defaultColors()
    val stops = AmbientAccent.resolve(colors, effects, intensity)
    if (stops.isEmpty()) return this
    return border(BorderStroke(width, SolidColor(stops.first())), shape)
}
