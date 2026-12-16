package com.dmonlab.channeler.ui.theme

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure helpers for solid Material 3 tonal surfaces.
 *
 * Channeler uses opaque tonal containers with crisp outlines only: no translucency,
 * glass washes, blur or glow overlays.
 */
object MaterialSurfaces {
    const val ContainerAlpha: Float = 1f

    /** Forces a colour to fully opaque so every container/border has a solid value. */
    fun opaque(color: Color): Color = color.copy(alpha = ContainerAlpha)
}

/**
 * Solid Material 3 tonal bar or overlay container.
 *
 * Renders an opaque tonal fill clipped to [shape] with a crisp 1 dp outline and an optional
 * solid accent border. The legacy name is retained for source compatibility with callers.
 */
@Composable
fun FrostedSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.container,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant,
    accentBorder: Boolean = false,
    accentWidth: Dp = 1.dp,
    accentIntensity: Float = 1f,
    accentColors: List<Color>? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val resolvedContainer = MaterialSurfaces.opaque(containerColor)
    val resolvedBorder = borderColor?.let { MaterialSurfaces.opaque(it) }
    Box(
        modifier = modifier.clip(shape),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(resolvedContainer),
        )
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
        if (resolvedBorder != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(1.dp, resolvedBorder, shape),
            )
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
 * Expressive solid tonal card/container built on the surface-container hierarchy.
 * Defaults to opaque `surfaceContainerLow` over the `surface` screen background with a
 * crisp tonal outline.
 */
@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.card,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant,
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
        color = MaterialSurfaces.opaque(containerColor),
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = shadowElevation,
        border = if (accentBorder) {
            null
        } else {
            borderColor?.let { BorderStroke(1.dp, MaterialSurfaces.opaque(it)) }
        },
    ) {
        Box {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
            if (accentBorder) {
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
 * Modifier equivalent of an expressive solid tonal surface: clips to [shape], paints
 * opaque [color] and optionally draws a crisp tonal outline.
 */
@Composable
fun Modifier.expressiveSurface(
    shape: Shape = ExpressiveShapes.container,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color? = MaterialTheme.colorScheme.outlineVariant,
): Modifier = this
    .clip(shape)
    .background(MaterialSurfaces.opaque(color))
    .then(
        if (borderColor != null) {
            Modifier.border(1.dp, MaterialSurfaces.opaque(borderColor), shape)
        } else {
            Modifier
        },
    )

/** Convenience alias for a fully rounded pill surface shape. */
val PillShape: Shape = RoundedCornerShape(percent = 50)
