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
        assertEquals(0.75f, SignatureShimmerSpec.AMBIENT_SPEED, 0.0001f)
        assertEquals(1.18f, SignatureShimmerSpec.WARP_PHASE_MULTIPLIER, 0.0001f)
        assertEquals(0.13f, SignatureShimmerSpec.WARP_CELLS, 0.0001f)
        assertEquals(7f, SignatureShimmerSpec.CELL_DP_DEFAULT, 0.0001f)
        assertEquals(6f, SignatureShimmerSpec.CELL_DP_COMPACT, 0.0001f)
        assertEquals(1.5f, SignatureShimmerSpec.EDGE_FEATHER_DP, 0.0001f)
        assertEquals(0.55f, SignatureShimmerSpec.EDGE_OUTER_ALPHA, 0.0001f)
        assertEquals(0.12f, SignatureShimmerSpec.STAR_IDLE_MIN, 0.0001f)
        assertEquals(0.54f, SignatureShimmerSpec.STAR_IDLE_MAX, 0.0001f)
        assertEquals(0.58f, SignatureShimmerSpec.STAR_CAP, 0.0001f)
        assertEquals(0.40f, SignatureShimmerSpec.LABEL_ENERGY_DROP, 0.0001f)
        assertEquals(0.38f, SignatureShimmerSpec.LABEL_SIZE_DROP, 0.0001f)
        assertEquals(0.14f, SignatureShimmerSpec.GLOSS_ALPHA, 0.0001f)
        assertEquals(33, SignatureShimmerSpec.MIN_SHADER_SDK)
    }

    @Test
    fun agslSourceDeclaresLockedUniformsAndAmbientContract() {
        val source = SIGNATURE_SHIMMER_AGSL
        val requiredUniforms = listOf(
            "iResolution", "iTime", "iCellSize", "uWarpAmount", "uEdgeBand", "uFeather",
            "uLabelRect", "uLabelPad", "uLabelFeather", "uLabelEnabled",
            "uBaseColor", "uHighlightColor", "uSparkleColor", "uStarColor", "uGlossAlpha",
        )
        requiredUniforms.forEach { uniform ->
            assertTrue("missing uniform $uniform", source.contains("uniform") && source.contains(uniform))
        }
        // Upright astroid metric + ambient flow + two-zone edge + whole-star attenuation.
        assertTrue(source.contains("sqrt(local.x / starRadius) + sqrt(local.y / starRadius)"))
        assertTrue(source.contains("iTime * 0.75 * 2.2"))
        assertTrue(source.contains("iTime * 1.18"))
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
        // The fallback remains animated (shimmer clock driven by withFrameNanos).
        assertTrue(pill.contains("withFrameNanos"))
    }
}
