package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure layout constants for the full-screen media viewer overlays. Kept outside Compose
 * so the spacing logic can be JVM unit-tested.
 */
object MediaViewerLayout {
    /** Minimum clearance above the viewer controls so snackbars never cover them. */
    const val SnackbarBottomClearanceDp = 168f

    fun snackbarBottomPadding(): Dp = SnackbarBottomClearanceDp.dp

    /** Horizontal/vertical breathing room shared by top and bottom overlay bars. */
    val OverlayEdgePadding: Dp = 8.dp
    val OverlayHorizontalPadding: Dp = 12.dp

    /** Opaque dark backdrop behind edge-to-edge media pages. */
    val ViewerBackdropColor: Color = Color.Black

    /** Opaque dark surface used by the viewer's top bar and video controls. */
    val OverlayContainerColor: Color = Color(0xFF121212)

    /** Opaque outline used by viewer chrome for crisp separation. */
    val OverlayBorderColor: Color = Color(0xFF4A4A4A)

    /** Opaque elevated surface for primary media action pills. */
    val OverlayPillColor: Color = Color(0xFF2B2B2B)
    val OverlayPillDisabledColor: Color = Color(0xFF1A1A1A)

    /** Solid control colours for the media viewer slider. */
    val SliderInactiveTrackColor: Color = Color(0xFF5A5A5A)
    val SliderDisabledThumbColor: Color = Color(0xFF9A9A9A)
    val SliderDisabledActiveTrackColor: Color = Color(0xFF5A5A5A)
    val SliderDisabledInactiveTrackColor: Color = Color(0xFF3A3A3A)

    const val ViewerBackdropAlpha: Float = 1f
    const val OverlayContainerAlpha: Float = 1f
}

/**
 * Safe-area insets for the full-screen media viewer overlays.
 *
 * The viewer hides the system bars for immersive playback, which collapses the regular
 * `statusBars` / `navigationBars` insets to zero. Overlay controls must still stay clear
 * of the camera cutout (including left/right cutouts in landscape), rounded screen
 * corners and the gesture/3-button navigation area, so these insets union `safeDrawing`
 * and the explicit `displayCutout` with the ignoring-visibility bar insets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun mediaViewerSafeInsets(): WindowInsets =
    WindowInsets.safeDrawing
        .union(WindowInsets.displayCutout)
        .union(WindowInsets.statusBarsIgnoringVisibility)
        .union(WindowInsets.navigationBarsIgnoringVisibility)
