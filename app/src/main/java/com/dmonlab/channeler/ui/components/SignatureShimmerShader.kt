package com.dmonlab.channeler.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color

/** Locked shimmer contract constants shared by the shader and fallback renderers. */
object SignatureShimmerSpec {
    const val AMBIENT_SPEED = 0.75f
    const val WARP_PHASE_MULTIPLIER = 1.18f
    const val WARP_CELLS = 0.13f
    const val EDGE_FEATHER_DP = 1.5f
    const val EDGE_OUTER_ALPHA = 0.55f
    const val EDGE_BAND_CELLS = 1f
    const val STAR_IDLE_MIN = 0.12f
    const val STAR_IDLE_MAX = 0.54f
    const val STAR_CAP = 0.58f
    const val STAR_WAIST = 0.12f
    const val LABEL_PAD_DP = 4f
    const val LABEL_FEATHER_DP = 8f
    const val LABEL_ENERGY_DROP = 0.40f
    const val LABEL_SIZE_DROP = 0.38f
    const val LABEL_ALPHA_DROP = 0.25f
    const val GLOSS_ALPHA = 0.14f
    const val GLOSS_HEIGHT_FRACTION = 0.55f
    const val CELL_DP_DEFAULT = 7f
    const val CELL_DP_COMPACT = 6f
    const val MIN_SHADER_SDK = 33
}

/** Pure policy controlling when the AGSL path is eligible. */
object SignatureShimmerRendererPolicy {
    fun shouldUseShader(sdkInt: Int, forceFallback: Boolean): Boolean =
        sdkInt >= SignatureShimmerSpec.MIN_SHADER_SDK && !forceFallback
}

/** Gallery/debug override that forces the Canvas fallback renderer. */
val LocalForceFallbackRenderer = staticCompositionLocalOf { false }

/**
 * AGSL RuntimeShader implementation of the locked signature-pill fill. Uniform contract:
 * iResolution, iTime, iCellSize, uWarpAmount, uEdgeBand, uFeather, label-rect uniforms,
 * palette colours and static-only gloss. There are deliberately no touch/press/wave
 * uniforms; taps only drive the standard 0.95 press scale and haptic.
 */
internal const val SIGNATURE_SHIMMER_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iCellSize;
uniform float uWarpAmount;
uniform float uEdgeBand;
uniform float uFeather;
uniform float4 uLabelRect;
uniform float uLabelPad;
uniform float uLabelFeather;
uniform float uLabelEnabled;
uniform float3 uBaseColor;
uniform float3 uHighlightColor;
uniform float3 uSparkleColor;
uniform float3 uStarColor;
uniform float uGlossAlpha;

float sdRoundRect(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - halfSize + float2(radius, radius);
    return length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

float labelFactorAt(float2 p) {
    if (uLabelEnabled < 0.5) {
        return 0.0;
    }
    float left = uLabelRect.x - uLabelPad;
    float top = uLabelRect.y - uLabelPad;
    float right = uLabelRect.z + uLabelPad;
    float bottom = uLabelRect.w + uLabelPad;
    float dx = max(max(left - p.x, 0.0), p.x - right);
    float dy = max(max(top - p.y, 0.0), p.y - bottom);
    float d = length(float2(dx, dy));
    return clamp(1.0 - d / max(uLabelFeather, 0.001), 0.0, 1.0);
}

float3 pickColor(float fraction) {
    float pos = clamp(fraction, 0.0, 1.0) * 2.0;
    if (pos < 1.0) {
        return mix(uBaseColor, uHighlightColor, pos);
    }
    return mix(uHighlightColor, uSparkleColor, clamp(pos - 1.0, 0.0, 1.0));
}

half4 main(float2 p) {
    float2 res = max(iResolution, float2(1.0, 1.0));
    float w = res.x;
    float h = res.y;
    float radius = h * 0.5;
    float2 center = float2(w * 0.5, h * 0.5);

    // Two-zone rounded-pill edge distance (positive inside).
    float edgeDist = -sdRoundRect(p - center, float2(w * 0.5, h * 0.5), radius);
    if (edgeDist <= 0.0) {
        return half4(0.0, 0.0, 0.0, 0.0);
    }
    float edgeOpacity = 1.0;
    if (edgeDist < uFeather) {
        edgeOpacity = 0.55 * (edgeDist / max(uFeather, 0.001));
    } else if (edgeDist < uEdgeBand) {
        edgeOpacity = 0.55 + 0.45 * ((edgeDist - uFeather) / max(uEdgeBand - uFeather, 0.001));
    }
    edgeOpacity = clamp(edgeOpacity, 0.0, 1.0);

    // Horizontal three-stop fill gradient with the same two-zone alpha curve.
    float3 fillColor = pickColor(p.x / max(w, 1.0));
    float fillAlpha = edgeOpacity;
    float3 premul = fillColor * fillAlpha;
    float alpha = fillAlpha;

    // 45-degree rotated lattice; stars are evaluated upright in screen coordinates.
    float cell = max(uCellSize, 1.0);
    float c45 = 0.70710677;
    float2 delta = p - center;
    float latticeX = (delta.x + delta.y) * c45;
    float latticeY = (delta.y - delta.x) * c45;
    float i = floor(latticeX / cell + 0.5);
    float j = floor(latticeY / cell + 0.5);
    float gx = i * cell;
    float gy = j * cell;
    float2 base = center + float2((gx - gy) * c45, (gx + gy) * c45);

    // Flow warp (0.13-cell domain warp, phase x1.18), evaluated at the cell center.
    float flowPhase = iTime * 1.18;
    float wx = sin(base.y * 0.045 + flowPhase * 0.71) + cos(base.x * 0.031 - flowPhase * 0.53);
    float wy = cos(base.x * 0.041 + flowPhase * 0.63) + sin(base.y * 0.027 - flowPhase * 0.47);
    float2 starCenter = base + float2(wx, wy) * uWarpAmount * 0.5;

    // All per-star fields are sampled once at the cell center and applied whole.
    float bias = 0.16 * (1.0 - starCenter.x / max(w, 1.0)) + 0.12 * (starCenter.y / max(h, 1.0));
    float wave = sin(starCenter.x * 0.035 + starCenter.y * 0.021 + iTime * 0.75 * 2.2)
        * cos(starCenter.y * 0.028 - starCenter.x * 0.017 - iTime * 0.75 * 1.35);
    float energy = clamp(0.58 + 0.34 * wave + bias, 0.0, 1.0);
    float labelFactor = labelFactorAt(starCenter);
    float starEnergy = energy * (1.0 - 0.40 * labelFactor);
    float maxSizeFactor = 1.0 - 0.38 * labelFactor;
    float tipRadius = min(
        cell * (0.12 + 0.42 * starEnergy) * maxSizeFactor,
        cell * 0.58 * maxSizeFactor
    );
    float radiusFactor = (0.5 + 0.5 * edgeOpacity) * maxSizeFactor;
    float starRadius = max(tipRadius * radiusFactor, cell * 0.04);
    float starAlpha = clamp(
        edgeOpacity * (0.28 + 0.62 * energy) * (1.0 - 0.25 * labelFactor),
        0.0,
        1.0
    );

    // Astroid metric (sqrt) mirrors the fallback's concave quadratic four-point star.
    float2 local = abs(p - starCenter);
    float astroid = sqrt(local.x / starRadius) + sqrt(local.y / starRadius);
    float aa = clamp(1.0 / max(starRadius, 1.0), 0.0, 0.5);
    float starMask = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, astroid);
    float starCoverage = starMask * starAlpha;
    float3 starColor = uStarColor;

    premul = starColor * starCoverage + premul * (1.0 - starCoverage);
    alpha = starCoverage + alpha * (1.0 - starCoverage);

    // Static-only top gloss; uGlossAlpha is 0 in dynamic mode.
    if (uGlossAlpha > 0.0 && p.y < h * 0.55) {
        float gloss = uGlossAlpha * (1.0 - p.y / (h * 0.55));
        premul = float3(gloss, gloss, gloss) + premul * (1.0 - gloss);
        alpha = gloss + alpha * (1.0 - gloss);
    }

    return half4(
        clamp(premul.x, 0.0, 1.0),
        clamp(premul.y, 0.0, 1.0),
        clamp(premul.z, 0.0, 1.0),
        clamp(alpha, 0.0, 1.0)
    );
}
"""

/**
 * Shared AGSL renderer for API 33+. The shader and paint are reused across pills; draw
 * calls are serialized on the UI/render thread. If compilation fails the caller draws the
 * fully animated Canvas fallback instead.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
object AgslShimmerRenderer {
    private val shader: RuntimeShader? by lazy {
        runCatching { RuntimeShader(SIGNATURE_SHIMMER_AGSL) }.getOrNull()
    }
    private val paint: Paint by lazy {
        Paint().apply { isAntiAlias = true }
    }

    /**
     * Draws the ambient pill fill with [shader] into [canvas].
     * @return true when the shader path drew; false when shader compilation failed and the
     * caller must draw the Canvas fallback.
     */
    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        cellPx: Float,
        edgeBandPx: Float,
        featherPx: Float,
        labelRect: Rect?,
        labelPadPx: Float,
        labelFeatherPx: Float,
        phaseSeconds: Float,
        stops: List<Color>,
        starColor: Color,
        topGlossAlpha: Float,
    ): Boolean {
        val runtime = shader ?: return false
        if (width <= 0f || height <= 0f) return true
        val base = stops.getOrElse(0) { Color.Transparent }
        val highlight = stops.getOrElse(1) { base }
        val sparkle = stops.getOrElse(2) { highlight }

        runtime.setFloatUniform("iResolution", width, height)
        runtime.setFloatUniform("iTime", phaseSeconds)
        runtime.setFloatUniform("iCellSize", cellPx)
        runtime.setFloatUniform("uWarpAmount", cellPx * SignatureShimmerSpec.WARP_CELLS)
        runtime.setFloatUniform("uEdgeBand", edgeBandPx)
        runtime.setFloatUniform("uFeather", featherPx)
        if (labelRect != null) {
            runtime.setFloatUniform(
                "uLabelRect",
                labelRect.left,
                labelRect.top,
                labelRect.right,
                labelRect.bottom,
            )
            runtime.setFloatUniform("uLabelEnabled", 1f)
        } else {
            runtime.setFloatUniform("uLabelRect", 0f, 0f, 0f, 0f)
            runtime.setFloatUniform("uLabelEnabled", 0f)
        }
        runtime.setFloatUniform("uLabelPad", labelPadPx)
        runtime.setFloatUniform("uLabelFeather", labelFeatherPx)
        runtime.setFloatUniform("uBaseColor", base.red, base.green, base.blue)
        runtime.setFloatUniform("uHighlightColor", highlight.red, highlight.green, highlight.blue)
        runtime.setFloatUniform("uSparkleColor", sparkle.red, sparkle.green, sparkle.blue)
        runtime.setFloatUniform("uStarColor", starColor.red, starColor.green, starColor.blue)
        runtime.setFloatUniform("uGlossAlpha", topGlossAlpha)

        paint.shader = runtime
        canvas.drawRect(0f, 0f, width, height, paint)
        return true
    }
}
