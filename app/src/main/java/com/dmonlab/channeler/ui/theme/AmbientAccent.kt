package com.dmonlab.channeler.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure helpers behind the subtle Gemini-intelligence-inspired ambient edge highlight.
 *
 * The highlight is intentionally understated: a soft multi-stop `primary` / `tertiary` /
 * `secondary` gradient hairline on capable devices with effects enabled, collapsing to a
 * single low-alpha tonal stroke on pre-Android 12 devices or when animation effects are
 * disabled (see [LocalSurfaceEffects]).
 */
object AmbientAccent {

    /** Alpha stops for the multi-stop gradient hairline, ordered around the edge. */
    private val GradientAlphaStops = listOf(0.62f, 0.40f, 0.26f, 0.46f)

    /** Alpha used for the single-stop fallback stroke when effects are unavailable. */
    const val FallbackAlpha: Float = 0.45f

    /**
     * Resolves the border colour stops for the given base [colors].
     *
     * @param colors base accent hues (opaque or translucent); cycled across the gradient
     * @param effects current surface effect policy; blur/effects off yields one solid stop
     * @param intensity 0..1 overall strength multiplier (NaN falls back to 1)
     */
    fun resolve(
        colors: List<Color>,
        effects: SurfaceEffects,
        intensity: Float = 1f,
    ): List<Color> {
        if (colors.isEmpty()) return emptyList()
        val strength = if (intensity.isNaN()) 1f else intensity.coerceIn(0f, 1f)
        if (!effects.blurEnabled || colors.size == 1) {
            val alpha = (FallbackAlpha * strength).coerceIn(0f, 1f)
            return listOf(colors.first().copy(alpha = alpha))
        }
        return GradientAlphaStops.mapIndexed { index, stop ->
            val base = colors[index % colors.size]
            base.copy(alpha = (stop * strength).coerceIn(0f, 1f))
        }
    }

    /** Default accent stop hues derived from the active Material 3 colour scheme. */
    @Composable
    internal fun defaultColors(): List<Color> {
        val scheme = MaterialTheme.colorScheme
        return listOf(scheme.primary, scheme.tertiary, scheme.secondary, scheme.primary)
    }
}

/**
 * Draws a lightweight luminous gradient border / edge-sheen around an element.
 *
 * Use this for active or focused elements (active search pill, OP post card, highlighted
 * filter match, active archive sync card, primary media action pills). When [active] is
 * false the modifier falls back to the normal subtle tonal outline so inactive surfaces
 * stay quiet.
 *
 * The gradient is gated on [LocalSurfaceEffects]: when blur/effects are disabled (or on
 * pre-Android 12) a single low-alpha accent hairline is used instead, and turning
 * animation effects off never changes layout.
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
    val brush = if (stops.size == 1) {
        SolidColor(stops.first())
    } else {
        Brush.linearGradient(stops)
    }
    return border(BorderStroke(width, brush), shape)
}
