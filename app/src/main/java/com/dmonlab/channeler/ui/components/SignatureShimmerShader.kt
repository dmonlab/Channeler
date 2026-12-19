package com.dmonlab.channeler.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color

/** Locked shimmer contract constants shared by the shader and fallback renderers. */
object SignatureShimmerSpec {
    const val BUBBLE_COUNT = 2
    const val BUBBLE_STRETCH = 0.25f
    const val BUBBLE_MAX_OFFSET_CELLS = 0.48f
    const val BUBBLE_ENERGY_LOW = 0.02f
    const val BUBBLE_ENERGY_HIGH = 0.85f
    const val EDGE_FEATHER_DP = 1.5f
    const val EDGE_OUTER_ALPHA = 0.55f
    const val EDGE_BAND_CELLS = 1f
    const val STAR_IDLE_MIN = 0.04f
    const val STAR_IDLE_MAX = 0.54f
    const val STAR_CAP = 0.58f
    const val STAR_WAIST = 0.12f
    const val STAR_VISIBILITY_FADE = 0.40f
    const val STAR_ALPHA_MIN = 0.30f
    const val STAR_ALPHA_RANGE = 0.60f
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

    /** True when AGSL is supported on this device and the runtime shader compiled. */
    @Suppress("NewApi")
    fun isShaderWorking(sdkInt: Int): Boolean =
        sdkInt >= SignatureShimmerSpec.MIN_SHADER_SDK && AgslShimmerRenderer.isAvailable()

    /** Compiler or runtime error for the AGSL shader, if any. Debug/gallery diagnostics. */
    @Suppress("NewApi")
    fun shaderFailureReason(sdkInt: Int): String? =
        if (sdkInt >= SignatureShimmerSpec.MIN_SHADER_SDK) {
            AgslShimmerRenderer.failureReason()
        } else {
            null
        }
}

/** Gallery/debug override that forces the Canvas fallback renderer. */
val LocalForceFallbackRenderer = staticCompositionLocalOf { false }

/**
 * AGSL RuntimeShader implementation of the locked signature-pill fill. Uniform contract:
 * iResolution, iTime, iCellSize, uMaxOffset, uEdgeBand, uFeather, label-rect uniforms,
 * palette colours and static-only gloss. There are deliberately no touch/press uniforms;
 * taps only drive the standard 0.95 press scale and haptic.
 */
internal const val SIGNATURE_SHIMMER_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iCellSize;
uniform float uMaxOffset;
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

// Whole, rigid star for one lattice cell. Displacement moves the center, never the shape.
float starCoverageAt(
    float2 p,
    float2 base,
    float cell,
    float edgeOpacity,
    float4 bubble0,
    float4 bubble1
) {
    float2 d0 = base - bubble0.xy;
    float b0 = exp(-dot(d0, d0) * bubble0.z) * bubble0.w;
    float2 d1 = base - bubble1.xy;
    float b1 = exp(-dot(d1, d1) * bubble1.z) * bubble1.w;
    float bubbleField = b0 + b1;
    float energy = smoothstep(0.02, 0.85, bubbleField);
    if (energy <= 0.0001) {
        return 0.0;
    }
    float2 bubbleOffset = d0 * (0.25 * b0) + d1 * (0.25 * b1);
    float offsetLen = length(bubbleOffset);
    if (offsetLen > uMaxOffset) {
        bubbleOffset *= uMaxOffset / offsetLen;
    }
    float2 starCenter = base + bubbleOffset;
    float labelFactor = labelFactorAt(starCenter);
    float starEnergy = energy * (1.0 - 0.40 * labelFactor);
    float maxSizeFactor = 1.0 - 0.38 * labelFactor;
    float tipRadius = min(
        cell * (0.04 + 0.50 * starEnergy) * maxSizeFactor,
        cell * 0.58 * maxSizeFactor
    );
    float radiusFactor = (0.5 + 0.5 * edgeOpacity) * maxSizeFactor;
    float starRadius = max(tipRadius * radiusFactor, cell * 0.04);
    float visibility = smoothstep(0.0, 0.40, starEnergy);
    float starAlpha = clamp(
        edgeOpacity * visibility * (0.30 + 0.60 * starEnergy) * (1.0 - 0.25 * labelFactor),
        0.0,
        1.0
    );
    float2 local = abs(p - starCenter);
    float astroid = sqrt(local.x / starRadius) + sqrt(local.y / starRadius);
    float aa = clamp(1.0 / max(starRadius, 1.0), 0.0, 0.5);
    float starMask = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, astroid);
    return starMask * starAlpha;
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
    float cell = max(iCellSize, 1.0);
    float c45 = 0.70710677;
    float2 delta = p - center;
    float latticeX = (delta.x + delta.y) * c45;
    float latticeY = (delta.y - delta.x) * c45;
    float i = floor(latticeX / cell + 0.5);
    float j = floor(latticeY / cell + 0.5);
    float gx = i * cell;
    float gy = j * cell;
    float2 base = center + float2((gx - gy) * c45, (gx + gy) * c45);

    // Traveling bell-curve distortion bubbles: centers computed once per pixel.
    float b0Phase = 0.65;
    float b0Radius = cell * 4.2;
    float4 bubble0 = float4(
        w * (0.5 + 0.36 * sin(iTime * 0.46 + b0Phase)),
        h * (0.5 + 0.30 * sin(iTime * 0.37 * 1.31 + b0Phase * 1.7)),
        1.0 / (b0Radius * b0Radius),
        1.0
    );
    float b1Phase = 3.04996;
    float b1Radius = cell * 2.9;
    float4 bubble1 = float4(
        w * (0.5 + 0.30 * sin(iTime * 0.37 + b1Phase)),
        h * (0.5 + 0.30 * sin(iTime * 0.42 * 1.31 + b1Phase * 1.7)),
        1.0 / (b1Radius * b1Radius),
        0.72
    );

    // Sample the 3x3 lattice neighborhood so displaced stars stay whole and rigid;
    // only the pill boundary clips them.
    float2 stepI = float2(c45, c45) * cell;
    float2 stepJ = float2(-c45, c45) * cell;
    float starCoverage = 0.0;
    starCoverage = max(starCoverage, starCoverageAt(p, base - stepI - stepJ, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base - stepJ, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base + stepI - stepJ, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base - stepI, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base + stepI, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base - stepI + stepJ, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base + stepJ, cell, edgeOpacity, bubble0, bubble1));
    starCoverage = max(starCoverage, starCoverageAt(p, base + stepI + stepJ, cell, edgeOpacity, bubble0, bubble1));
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
    private const val TAG = "AgslShimmerRenderer"
    private var failed = false
    private var failureReason: String? = null
    private val shader: RuntimeShader? by lazy {
        runCatching { RuntimeShader(SIGNATURE_SHIMMER_AGSL) }.getOrElse { error ->
            failureReason = error.message ?: error.javaClass.simpleName
            Log.w(TAG, "AGSL shader compilation failed; using Canvas fallback", error)
            null
        }
    }
    private val paint: Paint by lazy {
        Paint().apply { isAntiAlias = true }
    }

    /** True once the shader has compiled and no draw-time shader failure has occurred. */
    fun isAvailable(): Boolean = !failed && shader != null

    /** Compiler or draw-time failure message, if any. */
    fun failureReason(): String? = failureReason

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
        if (failed) return false
        if (width <= 0f || height <= 0f) return true
        val base = stops.getOrElse(0) { Color.Transparent }
        val highlight = stops.getOrElse(1) { base }
        val sparkle = stops.getOrElse(2) { highlight }

        return runCatching {
            runtime.setFloatUniform("iResolution", width, height)
            runtime.setFloatUniform("iTime", phaseSeconds)
            runtime.setFloatUniform("iCellSize", cellPx)
            runtime.setFloatUniform("uMaxOffset", cellPx * SignatureShimmerSpec.BUBBLE_MAX_OFFSET_CELLS)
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
            true
        }.getOrElse { error ->
            failed = true
            failureReason = error.message ?: error.javaClass.simpleName
            Log.w(TAG, "AGSL shader draw failed; using Canvas fallback", error)
            false
        }
    }
}
