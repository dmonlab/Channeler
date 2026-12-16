package com.dmonlab.channeler.ui.theme

import android.content.Context
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogWindowProvider
import java.util.function.Consumer

/**
 * Testable helpers around Android 12+ window backdrop blur and blur compositor state.
 *
 * Cross-window blur is an optional system capability: even on API 31+ a device (or the
 * user's power-saving settings) can report the blur compositor as disabled. Callers must
 * treat all of these values as hints and always fall back to the translucent tonal
 * surface when [supportsWindowBlur] is false.
 */
object BackdropBlur {

    /** Pure SDK gate for Android 12+ window/render blur APIs. */
    fun supportsBlurApis(sdkInt: Int): Boolean = sdkInt >= Build.VERSION_CODES.S

    /** Pure runtime gate combining SDK level and the compositor availability flag. */
    fun supportsWindowBlur(sdkInt: Int, crossWindowBlurEnabled: Boolean): Boolean =
        supportsBlurApis(sdkInt) && crossWindowBlurEnabled

    /** Converts a dp blur radius into a safe, positive pixel radius. */
    fun radiusPixels(radius: Dp, density: Float): Int {
        if (radius.value != radius.value || radius.value <= 0f) return 0
        val scaled = radius.value * density
        if (scaled != scaled || scaled <= 0f) return 0
        return scaled.toInt().coerceAtMost(MAX_BLUR_RADIUS_PX)
    }

    /** Clamps a user/device blur radius in pixels to the supported range. */
    fun clampRadiusPx(radiusPx: Int): Int = radiusPx.coerceIn(0, MAX_BLUR_RADIUS_PX)

    const val MAX_BLUR_RADIUS_PX = 96

    /** Queries the runtime cross-window blur capability. Always false below API 31. */
    fun isCrossWindowBlurEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val windowManager = context.getSystemService(WindowManager::class.java) ?: return false
        return runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
    }
}

/**
 * Observes the platform's runtime cross-window blur capability so the theme can fall back
 * to a high-contrast translucent surface if the compositor is disabled while the app is
 * running (for example when battery saver turns blur off).
 */
@Composable
fun rememberCrossWindowBlurEnabled(): Boolean {
    val context = LocalContext.current
    val initial = remember(context) { BackdropBlur.isCrossWindowBlurEnabled(context) }
    var enabled by remember { mutableStateOf(initial) }
    DisposableEffect(context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            enabled = false
            return@DisposableEffect onDispose { }
        }
        val windowManager = context.getSystemService(WindowManager::class.java)
        val listener = Consumer<Boolean> { value -> enabled = value }
        runCatching {
            windowManager?.addCrossWindowBlurEnabledListener(context.mainExecutor, listener)
        }
        onDispose {
            runCatching {
                windowManager?.removeCrossWindowBlurEnabledListener(listener)
            }
        }
    }
    return enabled
}

/**
 * Returns the platform window hosting the current composition when it is a separate
 * Compose [androidx.compose.ui.window.Dialog] window, or null when composed in the
 * opaque activity. Used to apply window backdrop blur to dialogs, which — unlike the
 * activity — genuinely have content behind them to blur.
 */
@Composable
fun rememberDialogWindow(): Window? {
    val view = LocalView.current
    return remember(view) { (view as? DialogWindowProvider)?.window }
}

/**
 * Applies real window backdrop blur (Android 12+ `WindowManager.LayoutParams`
 * blur-behind radius / `FLAG_BLUR_BEHIND`) to [window] while [enabled] is true, and
 * restores the previous window state on dispose or when blur is disabled.
 *
 * This only has an effect on translucent windows with content behind them (for example
 * Compose dialogs). The opaque activity window has nothing behind it, so it is
 * intentionally not applied there. When the platform or compositor cannot blur, this is
 * a no-op and the app's translucent tonal fallback in [FrostedSurface] remains in effect.
 */
@Composable
fun WindowBackdropBlurEffect(
    window: Window?,
    enabled: Boolean,
    radius: Dp = LocalSurfaceEffects.current.blurRadius,
) {
    if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val density = LocalDensity.current

    DisposableEffect(window, density, enabled, radius) {
        val previousFlags = window.attributes.flags
        val previousBlurRadius = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.attributes.blurBehindRadius
        } else {
            0
        }

        applyWindowBlur(
            window = window,
            enabled = enabled,
            radiusPx = BackdropBlur.radiusPixels(radius, density.density),
        )

        onDispose {
            restoreWindowBlur(window, previousFlags, previousBlurRadius)
        }
    }
}

private fun applyWindowBlur(window: Window, enabled: Boolean, radiusPx: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val clamped = BackdropBlur.clampRadiusPx(radiusPx)
    val lp = window.attributes
    if (enabled && clamped > 0) {
        lp.setBlurBehindRadius(clamped)
        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
    } else {
        lp.setBlurBehindRadius(0)
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
    }
    window.attributes = lp
    runCatching {
        window.setBackgroundBlurRadius(if (enabled) clamped else 0)
    }
}

private fun restoreWindowBlur(
    window: Window,
    previousFlags: Int,
    previousBlurRadius: Int,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        val lp = window.attributes
        lp.flags = previousFlags
        lp.setBlurBehindRadius(previousBlurRadius)
        window.attributes = lp
        window.setBackgroundBlurRadius(previousBlurRadius)
    }
}

/**
 * Real content-layer blur using Compose's `Modifier.blur` (backed by Android 12+
 * `RenderEffect`). Below API 31 or when surface effects are disabled it is a no-op so the
 * caller's tonal fallback is never obscured or left half-blurred.
 */
@Composable
fun Modifier.platformBlur(
    radius: Dp = LocalSurfaceEffects.current.blurRadius,
    enabled: Boolean = LocalSurfaceEffects.current.blurEnabled,
): Modifier {
    if (!enabled || !BackdropBlur.supportsBlurApis(Build.VERSION.SDK_INT)) return this
    return this.blur(radius)
}
