package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure layout constants for the full-screen media viewer overlays. Kept outside Compose
 * so the spacing logic can be JVM unit-tested.
 */
object MediaViewerLayout {
    /** Minimum clearance above the viewer controls so snackbars never cover them. */
    const val SnackbarBottomClearanceDp = 140f

    fun snackbarBottomPadding(): Dp = SnackbarBottomClearanceDp.dp

    /** Horizontal/vertical breathing room shared by top and bottom overlay bars. */
    val OverlayEdgePadding: Dp = 8.dp
    val OverlayHorizontalPadding: Dp = 12.dp

    /**
     * Alpha for the black media viewer overlay scrim. Strictly translucent in both blur
     * and fallback modes so the media stays perceptible behind the controls.
     */
    fun overlayScrimAlpha(blurActive: Boolean): Float =
        if (blurActive) 0.56f else 0.74f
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
