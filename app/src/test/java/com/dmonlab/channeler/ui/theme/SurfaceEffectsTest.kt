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
    fun windowBlurSettingGatesRuntimeBlurResolution() {
        // The user setting is the final opt-in; without it blur never activates.
        assertFalse(
            SurfaceEffects.resolveBlurEnabled(
                animationsEnabled = true,
                sdkInt = 36,
                crossWindowBlurEnabled = true,
                windowBlurEnabled = false,
            ),
        )
        assertTrue(
            SurfaceEffects.resolveBlurEnabled(
                animationsEnabled = true,
                sdkInt = 36,
                crossWindowBlurEnabled = true,
                windowBlurEnabled = true,
            ),
        )
        // No setting can overcome a missing compositor, animations off or pre-12 SDK.
        assertFalse(
            SurfaceEffects.resolveBlurEnabled(
                animationsEnabled = true,
                sdkInt = 36,
                crossWindowBlurEnabled = false,
                windowBlurEnabled = true,
            ),
        )
        assertFalse(
            SurfaceEffects.resolveBlurEnabled(
                animationsEnabled = false,
                sdkInt = 36,
                crossWindowBlurEnabled = true,
                windowBlurEnabled = true,
            ),
        )
        assertFalse(
            SurfaceEffects.resolveBlurEnabled(
                animationsEnabled = true,
                sdkInt = 30,
                crossWindowBlurEnabled = true,
                windowBlurEnabled = true,
            ),
        )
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
    fun defaultSurfaceEffectsDoNotForceBackdropBlur() {
        assertFalse(SurfaceEffects.Default.hasRealBackdropBlur)
        assertFalse(SurfaceEffects().windowBackdropBlurEnabled)
        assertFalse(SurfaceEffects().blurEnabled)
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
    fun dialogSurfaceIsMoreTranslucentWhenBlurIsActive() {
        for (dark in listOf(false, true)) {
            val fallback = SurfaceEffects.dialogAlpha(dark, blurActive = false)
            val blurred = SurfaceEffects.dialogAlpha(dark, blurActive = true)
            assertTrue(blurred > 0f && blurred < 1f)
            assertTrue(fallback > 0f && fallback < 1f)
            assertTrue("blurred dialog must be more see-through: $blurred", blurred < fallback)
        }
    }

    @Test
    fun borderAlphaIsStrengthenedInFallbackAndStaysTranslucent() {
        val base = SurfaceEffects.BORDER_BLUR_ALPHA
        val blurred = SurfaceEffects.resolveBorderAlpha(base, blurActive = true)
        val fallback = SurfaceEffects.resolveBorderAlpha(base, blurActive = false)
        assertEquals(base, blurred, 0.001f)
        assertTrue("fallback border must be stronger: $fallback", fallback > blurred)
        assertTrue(fallback > 0f && fallback < 1f)

        // An explicit light hairline (e.g. media viewer white border) is still
        // strengthened in fallback but remains subtle rather than jumping to opaque.
        val lightBlur = SurfaceEffects.resolveBorderAlpha(0.18f, blurActive = true)
        val lightFallback = SurfaceEffects.resolveBorderAlpha(0.18f, blurActive = false)
        assertEquals(0.18f, lightBlur, 0.001f)
        assertTrue(lightFallback > lightBlur)
        assertTrue(lightFallback < base)

        // Non-finite bases fall back to the blur border alpha and stay within range.
        assertTrue(SurfaceEffects.resolveBorderAlpha(Float.NaN, blurActive = false) > 0f)
        assertTrue(
            SurfaceEffects.resolveBorderAlpha(Float.POSITIVE_INFINITY, blurActive = true) <= 1f,
        )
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
