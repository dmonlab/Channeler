package com.dmonlab.channeler.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignatureShimmerShaderTest {

    @Test
    fun shaderPolicyRequiresApi33AndRespectsForceFallback() {
        assertFalse(SignatureShimmerRendererPolicy.shouldUseShader(32, forceFallback = false))
        assertTrue(SignatureShimmerRendererPolicy.shouldUseShader(33, forceFallback = false))
        assertTrue(SignatureShimmerRendererPolicy.shouldUseShader(34, forceFallback = false))
        assertFalse(SignatureShimmerRendererPolicy.shouldUseShader(33, forceFallback = true))
        assertFalse(SignatureShimmerRendererPolicy.shouldUseShader(36, forceFallback = true))
    }

    @Test
    fun shimmerSpecMatchesLockedContractConstants() {
        assertEquals(2, SignatureShimmerSpec.BUBBLE_COUNT)
        assertEquals(0.25f, SignatureShimmerSpec.BUBBLE_STRETCH, 0.0001f)
        assertEquals(0.48f, SignatureShimmerSpec.BUBBLE_MAX_OFFSET_CELLS, 0.0001f)
        assertEquals(0.02f, SignatureShimmerSpec.BUBBLE_ENERGY_LOW, 0.0001f)
        assertEquals(0.85f, SignatureShimmerSpec.BUBBLE_ENERGY_HIGH, 0.0001f)
        assertEquals(7f, SignatureShimmerSpec.CELL_DP_DEFAULT, 0.0001f)
        assertEquals(6f, SignatureShimmerSpec.CELL_DP_COMPACT, 0.0001f)
        assertEquals(1.5f, SignatureShimmerSpec.EDGE_FEATHER_DP, 0.0001f)
        assertEquals(0.55f, SignatureShimmerSpec.EDGE_OUTER_ALPHA, 0.0001f)
        assertEquals(0.04f, SignatureShimmerSpec.STAR_IDLE_MIN, 0.0001f)
        assertEquals(0.54f, SignatureShimmerSpec.STAR_IDLE_MAX, 0.0001f)
        assertEquals(0.58f, SignatureShimmerSpec.STAR_CAP, 0.0001f)
        assertEquals(0.40f, SignatureShimmerSpec.STAR_VISIBILITY_FADE, 0.0001f)
        assertEquals(0.40f, SignatureShimmerSpec.LABEL_ENERGY_DROP, 0.0001f)
        assertEquals(0.38f, SignatureShimmerSpec.LABEL_SIZE_DROP, 0.0001f)
        assertEquals(0.14f, SignatureShimmerSpec.GLOSS_ALPHA, 0.0001f)
        assertEquals(33, SignatureShimmerSpec.MIN_SHADER_SDK)
    }

    @Test
    fun agslSourceDeclaresLockedUniformsAndAmbientContract() {
        val source = SIGNATURE_SHIMMER_AGSL
        val requiredUniforms = listOf(
            "iResolution", "iTime", "iCellSize", "uMaxOffset", "uEdgeBand", "uFeather",
            "uLabelRect", "uLabelPad", "uLabelFeather", "uLabelEnabled",
            "uBaseColor", "uHighlightColor", "uSparkleColor", "uStarColor", "uGlossAlpha",
        )
        requiredUniforms.forEach { uniform ->
            assertTrue("missing uniform $uniform", source.contains("uniform") && source.contains(uniform))
        }
        // Upright astroid metric + bell-curve bubbles + two-zone edge + whole-star attenuation.
        assertTrue(source.contains("sqrt(local.x / starRadius) + sqrt(local.y / starRadius)"))
        assertTrue(source.contains("float cell = max(iCellSize, 1.0);"))
        assertFalse(source.contains("uCellSize"))
        assertTrue(source.contains("float starCoverageAt("))
        assertTrue(source.contains("float2 bubbleOffset = d0 * (0.25 * b0) + d1 * (0.25 * b1);"))
        assertTrue(source.contains("starCoverageAt(p, base - stepI - stepJ"))
        assertTrue(source.contains("starCoverageAt(p, base + stepI + stepJ"))
        assertTrue(source.contains("smoothstep(0.02, 0.85, bubbleField)"))
        assertTrue(source.contains("smoothstep(0.0, 0.40, starEnergy)"))
        assertTrue(source.contains("cell * (0.04 + 0.50 * starEnergy)"))
        assertTrue(source.contains("0.55 * (edgeDist"))
        assertTrue(source.contains("1.0 - 0.40 * labelFactor"))
        assertTrue(source.contains("1.0 - 0.38 * labelFactor"))
        assertTrue(source.contains("uGlossAlpha > 0.0"))
        assertTrue(source.contains("half4 main(float2 p)"))
        // No touch-driven distortion or custom scrim artifacts.
        listOf("uTouch", "TouchOrigin", "dimple", "push", "ripple", "scrim", "aura").forEach { forbidden ->
            assertFalse("unexpected $forbidden in AGSL", source.contains(forbidden))
        }
    }

    @Test
    fun signaturePillWiresShaderWithAnimatedFallbackAndForceToggle() {
        val roots = listOf(
            File("src/main/java/com/dmonlab/channeler/ui/components"),
            File("app/src/main/java/com/dmonlab/channeler/ui/components"),
        )
        val root = roots.firstOrNull { it.isDirectory } ?: error("components source root not found")
        val pill = File(root, "SignaturePill.kt").readText()
        assertTrue(pill.contains("drawWithAgslIfAvailable"))
        assertTrue(pill.contains("if (!shaderDrew)"))
        assertTrue(pill.contains("drawPillFillAndShimmer"))
        assertTrue(pill.contains("LocalForceFallbackRenderer.current"))
        assertTrue(pill.contains("Build.VERSION_CODES.TIRAMISU"))
        assertTrue(pill.contains("fillLayers = 14"))
        // Fallback mirrors the shader's bell-curve bubbles and full star fade.
        assertTrue(pill.contains("BUBBLE_COUNT"))
        assertTrue(pill.contains("BUBBLE_STRETCH"))
        assertTrue(pill.contains("BUBBLE_ENERGY_LOW"))
        assertTrue(pill.contains("STAR_VISIBILITY_FADE"))
        assertTrue(pill.contains("kotlin.math.exp(-r2)"))
        assertTrue(pill.contains("smoothstep("))
        // The fallback remains animated (shimmer clock driven by withFrameNanos).
        assertTrue(pill.contains("withFrameNanos"))
    }
}
