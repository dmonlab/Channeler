package com.dmonlab.channeler.ui.media

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable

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
