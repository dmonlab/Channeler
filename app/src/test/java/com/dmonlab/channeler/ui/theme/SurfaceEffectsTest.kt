package com.dmonlab.channeler.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceEffectsTest {

    @Test
    fun blurRequiresAnimationSettingSdk31AndRuntimeCompositor() {
        assertFalse(SurfaceEffects.resolveBlurEnabled(true, 30, true))
        assertFalse(SurfaceEffects.resolveBlurEnabled(true, 28, true))
        assertFalse(SurfaceEffects.resolveBlurEnabled(true, 31, false))
        assertFalse(SurfaceEffects.resolveBlurEnabled(true, 36, false))
        assertFalse(SurfaceEffects.resolveBlurEnabled(false, 31, true))
        assertFalse(SurfaceEffects.resolveBlurEnabled(false, 36, true))
        assertTrue(SurfaceEffects.resolveBlurEnabled(true, 31, true))
        assertTrue(SurfaceEffects.resolveBlurEnabled(true, 36, true))

        // Window backdrop blur follows the same SDK + compositor gate.
        assertEquals(
            SurfaceEffects.resolveBlurEnabled(true, 34, true),
            SurfaceEffects.resolveWindowBackdropBlurEnabled(true, 34, true),
        )
        assertFalse(SurfaceEffects.resolveWindowBackdropBlurEnabled(true, 30, true))
        assertFalse(SurfaceEffects.resolveWindowBackdropBlurEnabled(true, 34, false))
    }

    @Test
    fun translucentAlphaIsStrictlyBelowOneForEveryThemeAndBlurMode() {
        val samples = listOf(false, true).flatMap { dark ->
            listOf(false, true).map { blur -> dark to blur }
        }
        for ((dark, blur) in samples) {
            val alpha = SurfaceEffects.resolveScrimAlpha(
                isDark = dark,
                blurEnabled = blur,
                blurScrimAlpha = SurfaceEffects.DEFAULT_SCRIM_ALPHA,
            )
            assertTrue("alpha must be perceptible > 0: $alpha", alpha > 0f)
            assertTrue("alpha must be translucent < 1: $alpha", alpha < 1f)

            val color = SurfaceEffects.translucentSurfaceColor(
                color = Color(0xFF225533),
                isDark = dark,
                blurEnabled = blur,
            )
            assertTrue(color.alpha > 0f && color.alpha < 1f)
            assertEquals(alpha, color.alpha, 0.01f)
        }
    }

    @Test
    fun blurModeIsMoreTranslucentThanFallbackAndLightFallbackIsHigherContrast() {
        val blurredLight = SurfaceEffects.resolveScrimAlpha(false, blurEnabled = true)
        val blurredDark = SurfaceEffects.resolveScrimAlpha(true, blurEnabled = true)
        val fallbackLight = SurfaceEffects.resolveScrimAlpha(false, blurEnabled = false)
        val fallbackDark = SurfaceEffects.resolveScrimAlpha(true, blurEnabled = false)

        assertTrue(blurredLight < fallbackLight)
        assertTrue(blurredDark < fallbackDark)
        assertTrue(fallbackLight > fallbackDark)
        assertNotEquals(blurredLight, fallbackLight)
    }

    @Test
    fun explicitMediaAlphaIsPreservedButClampedBelowOpaque() {
        val explicit = SurfaceEffects.translucentSurfaceColor(
            color = Color.Black.copy(alpha = 0.56f),
            isDark = true,
            blurEnabled = true,
        )
        assertEquals(0.56f, explicit.alpha, 0.001f)

        val clamped = SurfaceEffects.translucentSurfaceColor(
            color = Color.Black,
            isDark = true,
            blurEnabled = true,
            blurScrimAlpha = Float.NaN,
        )
        assertTrue(clamped.alpha > 0f && clamped.alpha < 1f)
    }

    @Test
    fun cardAndDialogSurfacesUseTranslucentAlphas() {
        for (dark in listOf(false, true)) {
            val cardAlpha = SurfaceEffects.cardAlpha(dark)
            val dialogAlpha = SurfaceEffects.dialogAlpha(dark)
            assertTrue(cardAlpha > 0f && cardAlpha < 1f)
            assertTrue(dialogAlpha > 0f && dialogAlpha < 1f)
            assertTrue(dialogAlpha > cardAlpha)
        }
    }

    @Test
    fun backdropBlurGuardsSdkAndRadiusConversion() {
        assertFalse(BackdropBlur.supportsBlurApis(30))
        assertTrue(BackdropBlur.supportsBlurApis(31))
        assertTrue(BackdropBlur.supportsBlurApis(36))
        assertFalse(BackdropBlur.supportsWindowBlur(31, crossWindowBlurEnabled = false))
        assertTrue(BackdropBlur.supportsWindowBlur(31, crossWindowBlurEnabled = true))

        assertEquals(54, BackdropBlur.radiusPixels(18.dp, 3f))
        assertEquals(0, BackdropBlur.radiusPixels(0.dp, 3f))
        assertEquals(0, BackdropBlur.radiusPixels(18.dp, 0f))
        assertEquals(0, BackdropBlur.radiusPixels(Float.NaN.dp, 3f))
        assertEquals(BackdropBlur.MAX_BLUR_RADIUS_PX, BackdropBlur.radiusPixels(500.dp, 3f))
        assertEquals(BackdropBlur.MAX_BLUR_RADIUS_PX, BackdropBlur.clampRadiusPx(10_000))
        assertEquals(0, BackdropBlur.clampRadiusPx(-4))
    }
}
