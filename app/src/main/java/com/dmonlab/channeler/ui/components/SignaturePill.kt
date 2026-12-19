package com.dmonlab.channeler.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import com.dmonlab.channeler.ui.theme.LocalSignaturePalette
import com.dmonlab.channeler.ui.theme.LocalSystemReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class SignaturePillStyle { HERO, SOLID, TONAL }

/** Monochrome leading glyph shown inside an intelligence pill. */
enum class SignaturePillGlyph { SPARKLE, MAGIC_PENCIL }

/**
 * Signature action pill: circular four-lobe sparkle badge + medium-weight sentence-case
 * label. Solid/Hero styles carry the ambient upright-star lattice; Tonal and disabled stay
 * plain. Press scales to 0.95 on pressSpring with one confirm haptic.
 */
@Composable
fun SignaturePill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    style: SignaturePillStyle = SignaturePillStyle.SOLID,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    glyph: SignaturePillGlyph = SignaturePillGlyph.SPARKLE,
    icon: ImageVector? = null,
    loading: Boolean = false,
    loadingProgress: Float? = null,
    visualHeight: Dp? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalSignaturePalette.current
    val motion = LocalMotionSpecs.current
    val reducedMotion = LocalSystemReducedMotion.current
    val view = LocalView.current
    val density = LocalDensity.current

    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = motion.press(),
        label = "signaturePillPressScale",
    )

    val forceFallbackRenderer = LocalForceFallbackRenderer.current
    val shaderEligible = SignatureShimmerRendererPolicy.shouldUseShader(
        sdkInt = Build.VERSION.SDK_INT,
        forceFallback = forceFallbackRenderer,
    )
    val shape = RoundedCornerShape(percent = 50)
    val isShimmerStyle = style != SignaturePillStyle.TONAL && enabled
    val animateShimmer = isShimmerStyle && !reducedMotion && motion.enabled
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animateShimmer, motion.speed) {
        if (!animateShimmer) {
            phase.floatValue = 0f
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                phase.floatValue = ((now - start) / 1_000_000_000f) * motion.speed.coerceIn(0.5f, 2f)
            }
        }
    }

    val fillStops = when {
        !enabled -> listOf(scheme.surfaceVariant, scheme.surfaceVariant, scheme.surfaceVariant)
        style == SignaturePillStyle.TONAL -> listOf(
            scheme.primaryContainer,
            scheme.primaryContainer,
            scheme.primaryContainer,
        )
        style == SignaturePillStyle.HERO -> palette.heroPillStops
        else -> palette.solidPillStops
    }
    val labelColor = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        style == SignaturePillStyle.TONAL -> scheme.onPrimaryContainer
        else -> palette.pillLabel
    }
    val labelStyle = if (compact) {
        MaterialTheme.typography.labelMedium
    } else {
        MaterialTheme.typography.labelLarge
    }
    val glyphSize = if (compact) 16.dp else 18.dp
    val showLeading = loading || icon != null || (style != SignaturePillStyle.TONAL && enabled)
    val visualMinHeight = visualHeight ?: if (compact) 36.dp else 44.dp
    val touchMinHeight = if (visualMinHeight > 48.dp) visualMinHeight else 48.dp
    val cellDp = if (compact) {
        SignatureShimmerSpec.CELL_DP_COMPACT
    } else {
        SignatureShimmerSpec.CELL_DP_DEFAULT
    }
    val cellPx = with(density) { cellDp.dp.toPx() }
    val edgeBandPx = cellPx * SignatureShimmerSpec.EDGE_BAND_CELLS
    val featherPx = with(density) { SignatureShimmerSpec.EDGE_FEATHER_DP.dp.toPx() }
    val labelPadPx = with(density) { SignatureShimmerSpec.LABEL_PAD_DP.dp.toPx() }
    val labelFeatherPx = with(density) { SignatureShimmerSpec.LABEL_FEATHER_DP.dp.toPx() }

    var pillBounds by remember { mutableStateOf<Rect?>(null) }
    var labelBounds by remember { mutableStateOf<Rect?>(null) }

    Box(
        modifier = modifier
            .widthIn(min = 48.dp)
            .heightIn(min = touchMinHeight)
            .clip(shape)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = text
                if (!enabled) stateDescription = "Disabled"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    view.performConfirmHaptic()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .heightIn(min = visualMinHeight)
                .widthIn(min = 48.dp)
                .clip(shape)
                .indication(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isShimmerStyle) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .onGloballyPositioned { pillBounds = it.boundsInRoot() },
                ) {
                    val bounds = pillBounds
                    val labelRect = bounds?.let { root ->
                        labelBounds?.let { label ->
                            Rect(
                                left = label.left - root.left,
                                top = label.top - root.top,
                                right = label.right - root.left,
                                bottom = label.bottom - root.top,
                            )
                        }
                    }
                    val phaseSeconds = if (animateShimmer) phase.floatValue else 0f
                    val shaderDrew = shaderEligible && drawWithAgslIfAvailable(
                        canvas = drawContext.canvas.nativeCanvas,
                        width = size.width,
                        height = size.height,
                        cellPx = cellPx,
                        edgeBandPx = edgeBandPx,
                        featherPx = featherPx,
                        labelRect = labelRect,
                        labelPadPx = labelPadPx,
                        labelFeatherPx = labelFeatherPx,
                        phaseSeconds = phaseSeconds,
                        stops = fillStops,
                        starColor = palette.pillStar,
                        topGlossAlpha = palette.topGloss?.alpha ?: 0f,
                    )
                    if (!shaderDrew) {
                        drawPillFillAndShimmer(
                            stops = fillStops,
                            phaseSeconds = phaseSeconds,
                            cellPx = cellPx,
                            edgeBandPx = edgeBandPx,
                            featherPx = featherPx,
                            labelRect = labelRect,
                            labelPadPx = labelPadPx,
                            labelFeatherPx = labelFeatherPx,
                            animated = animateShimmer,
                            topGloss = palette.topGloss,
                            starColor = palette.pillStar,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            brush = Brush.horizontalGradient(fillStops),
                            shape = shape,
                        ),
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = visualMinHeight)
                    .padding(
                        start = if (showLeading) {
                            if (compact) 10.dp else 12.dp
                        } else {
                            if (compact) 14.dp else 18.dp
                        },
                        end = if (showLeading) {
                            if (compact) 14.dp else 16.dp
                        } else {
                            if (compact) 14.dp else 18.dp
                        },
                        top = 4.dp,
                        bottom = 4.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            ) {
                if (showLeading) {
                when {
                    loading -> {
                        if (loadingProgress != null) {
                            CircularProgressIndicator(
                                progress = { loadingProgress },
                                modifier = Modifier.size(glyphSize),
                                strokeWidth = 2.dp,
                                color = labelColor,
                            )
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(glyphSize),
                                strokeWidth = 2.dp,
                                color = labelColor,
                            )
                        }
                    }

                    icon != null -> Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = labelColor,
                        modifier = Modifier.size(glyphSize),
                    )

                    else -> when (glyph) {
                        SignaturePillGlyph.SPARKLE -> MonochromeSparkleGlyph(
                            tint = labelColor,
                            size = glyphSize,
                        )
                        SignaturePillGlyph.MAGIC_PENCIL -> Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = labelColor,
                            modifier = Modifier.size(glyphSize),
                        )
                    }
                }
                }
                Text(
                    text = text,
                    style = labelStyle,
                    fontWeight = FontWeight.Medium,
                    color = labelColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        labelBounds = coordinates.boundsInRoot()
                    },
                )
            }
        }
    }
}

@Suppress("NewApi")
private fun drawWithAgslIfAvailable(
    canvas: android.graphics.Canvas,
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
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    return AgslShimmerRenderer.draw(
        canvas = canvas,
        width = width,
        height = height,
        cellPx = cellPx,
        edgeBandPx = edgeBandPx,
        featherPx = featherPx,
        labelRect = labelRect,
        labelPadPx = labelPadPx,
        labelFeatherPx = labelFeatherPx,
        phaseSeconds = phaseSeconds,
        stops = stops,
        starColor = starColor,
        topGlossAlpha = topGlossAlpha,
    )
}

private fun android.view.View.performConfirmHaptic() {
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.CLOCK_TICK
    }
    performHapticFeedback(constant)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPillFillAndShimmer(
    stops: List<Color>,
    phaseSeconds: Float,
    cellPx: Float,
    edgeBandPx: Float,
    featherPx: Float,
    labelRect: Rect?,
    labelPadPx: Float,
    labelFeatherPx: Float,
    animated: Boolean,
    topGloss: Color?,
    starColor: Color,
) {
    val w = size.width
    val h = size.height
    val r = h / 2f
    val rectPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                rect = Rect(0f, 0f, w, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
            ),
        )
    }
    clipPath(rectPath) {
        // Two-zone edge alpha fill: accumulate concentric rounded layers with the same
        // opacity curve as the AGSL renderer (0 -> 0.55 over 1.5dp -> 1.0 by 7/6dp).
        val fillLayers = 14
        var cumulativeAlpha = 0f
        for (layer in 0 until fillLayers) {
            val inset = edgeBandPx * layer / (fillLayers - 1).toFloat()
            val targetAlpha = shimmerEdgeAlpha(inset, featherPx, edgeBandPx)
            if (cumulativeAlpha >= 0.9999f) break
            val stepAlpha = ((targetAlpha - cumulativeAlpha) / (1f - cumulativeAlpha))
                .coerceIn(0f, 1f)
            if (stepAlpha <= 0.0001f) continue
            val layerStops = stops.map { it.copy(alpha = it.alpha * stepAlpha) }
            val layerWidth = (w - inset * 2f).coerceAtLeast(1f)
            val layerHeight = (h - inset * 2f).coerceAtLeast(1f)
            val layerRadius = (r - inset).coerceAtLeast(0f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = layerStops,
                    startX = 0f,
                    endX = w.coerceAtLeast(1f),
                ),
                topLeft = Offset(inset, inset),
                size = Size(layerWidth, layerHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                    layerRadius,
                    layerRadius,
                ),
            )
            cumulativeAlpha += stepAlpha * (1f - cumulativeAlpha)
        }

        // 45-degree rotated lattice of upright concave four-point stars.
        val cell = cellPx.coerceAtLeast(1f)
        val cos45 = 0.70710677f
        val centerX = w / 2f
        val centerY = h / 2f
        val halfDiag = (w + h) / cell + 2f
        val range = (halfDiag / 2f).toInt().coerceAtMost(90)
        val displayPhase = if (animated) phaseSeconds else 0f
        val maxOffset = SignatureShimmerSpec.BUBBLE_MAX_OFFSET_CELLS * cell

        for (i in -range..range) {
            for (j in -range..range) {
                // Rotated cell basis; the star itself is drawn screen-upright.
                val gx = i * cell
                val gy = j * cell
                val baseX = centerX + (gx * cos45 - gy * cos45)
                val baseY = centerY + (gx * cos45 + gy * cos45)

                // Traveling bell-curve distortion bubbles stretch the local star fabric.
                var bubbleField = 0f
                var bubbleOffsetX = 0f
                var bubbleOffsetY = 0f
                for (k in 0 until SignatureShimmerSpec.BUBBLE_COUNT) {
                    val fk = k.toFloat()
                    val phase = 0.65f + fk * 2.39996f
                    val speedX = 0.46f - 0.09f * fk
                    val speedY = 0.37f + 0.05f * fk
                    val ampX = 0.36f - 0.06f * fk
                    val bubbleX = w * (0.5f + ampX * sin(displayPhase * speedX + phase))
                    val bubbleY = h * (0.5f + 0.30f * sin(displayPhase * speedY * 1.31f + phase * 1.7f))
                    val bubbleRadius = cell * (4.2f - 1.3f * fk)
                    val weight = 1f - 0.28f * fk
                    val dx = baseX - bubbleX
                    val dy = baseY - bubbleY
                    val r2 = (dx * dx + dy * dy) / (bubbleRadius * bubbleRadius)
                    val bell = kotlin.math.exp(-r2)
                    bubbleField += bell * weight
                    bubbleOffsetX += dx * (SignatureShimmerSpec.BUBBLE_STRETCH * weight * bell)
                    bubbleOffsetY += dy * (SignatureShimmerSpec.BUBBLE_STRETCH * weight * bell)
                }
                val offsetLen = kotlin.math.hypot(bubbleOffsetX, bubbleOffsetY)
                val offsetScale = if (offsetLen > maxOffset) maxOffset / offsetLen else 1f
                val x = baseX + bubbleOffsetX * offsetScale
                val y = baseY + bubbleOffsetY * offsetScale
                if (x < -cell || x > w + cell || y < -cell || y > h + cell) continue

                // Stars mostly disappear outside the bell-curve distortion bubbles.
                val energy = smoothstep(
                    SignatureShimmerSpec.BUBBLE_ENERGY_LOW,
                    SignatureShimmerSpec.BUBBLE_ENERGY_HIGH,
                    bubbleField,
                )

                // Two-zone rounded-pill edge: 0 at boundary -> 0.55 across 1.5dp -> 1 by band.
                val edgeDist = distanceInsidePill(x, y, w, h, r)
                if (edgeDist <= 0f) continue
                val edgeOpacity = shimmerEdgeAlpha(edgeDist, featherPx, edgeBandPx)

                // Whole-star label mask: energy -40%, max size -38% inside measured label rect.
                val labelFactor = labelMaskFactor(x, y, labelRect, labelPadPx, labelFeatherPx)
                val starEnergy = energy * (1f - SignatureShimmerSpec.LABEL_ENERGY_DROP * labelFactor)
                val maxSizeFactor = 1f - SignatureShimmerSpec.LABEL_SIZE_DROP * labelFactor
                val idleRange = SignatureShimmerSpec.STAR_IDLE_MAX - SignatureShimmerSpec.STAR_IDLE_MIN
                val tipRadius = (
                    cell * (SignatureShimmerSpec.STAR_IDLE_MIN + idleRange * starEnergy) * maxSizeFactor
                    ).coerceAtMost(cell * SignatureShimmerSpec.STAR_CAP * maxSizeFactor)
                val radiusFactor = (0.5f + 0.5f * edgeOpacity) * maxSizeFactor
                val radius = (tipRadius * radiusFactor).coerceAtLeast(cell * 0.04f)
                val visibility = smoothstep(0f, SignatureShimmerSpec.STAR_VISIBILITY_FADE, starEnergy)
                val alpha = (
                    edgeOpacity * visibility *
                        (SignatureShimmerSpec.STAR_ALPHA_MIN +
                            SignatureShimmerSpec.STAR_ALPHA_RANGE * starEnergy) *
                        (1f - SignatureShimmerSpec.LABEL_ALPHA_DROP * labelFactor)
                    ).coerceIn(0f, 1f)

                drawPath(
                    path = fourPointStarPath(x, y, radius),
                    color = starColor.copy(alpha = alpha),
                )
            }
        }

        // Static-only top gloss (absent in dynamic mode).
        if (topGloss != null) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topGloss, Color.Transparent),
                    startY = 0f,
                    endY = h * SignatureShimmerSpec.GLOSS_HEIGHT_FRACTION,
                ),
                topLeft = Offset.Zero,
                size = Size(w, h * SignatureShimmerSpec.GLOSS_HEIGHT_FRACTION),
            )
        }
    }
}

private fun distanceInsidePill(x: Float, y: Float, w: Float, h: Float, r: Float): Float {
    // Signed distance to a rounded rectangle, positive inside.
    val px = x - w / 2f
    val py = y - h / 2f
    val qx = kotlin.math.abs(px) - (w / 2f - r)
    val qy = kotlin.math.abs(py) - (h / 2f - r)
    val outside = kotlin.math.hypot(kotlin.math.max(qx, 0f), kotlin.math.max(qy, 0f))
    val inside = min(kotlin.math.max(qx, qy), 0f)
    val sdf = outside + inside - r
    return -sdf
}

private fun labelMaskFactor(
    x: Float,
    y: Float,
    labelRect: Rect?,
    padPx: Float,
    featherPx: Float,
): Float {
    if (labelRect == null) return 0f
    val left = labelRect.left - padPx
    val top = labelRect.top - padPx
    val right = labelRect.right + padPx
    val bottom = labelRect.bottom + padPx
    val dx = maxOf(left - x, 0f, x - right)
    val dy = maxOf(top - y, 0f, y - bottom)
    val dist = kotlin.math.hypot(dx, dy)
    return (1f - dist / featherPx).coerceIn(0f, 1f)
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun shimmerEdgeAlpha(
    edgeDist: Float,
    featherPx: Float,
    edgeBandPx: Float,
): Float = when {
    edgeDist <= 0f -> 0f
    edgeDist < featherPx ->
        SignatureShimmerSpec.EDGE_OUTER_ALPHA *
            (edgeDist / featherPx.coerceAtLeast(0.001f))
    edgeDist < edgeBandPx -> SignatureShimmerSpec.EDGE_OUTER_ALPHA +
        (1f - SignatureShimmerSpec.EDGE_OUTER_ALPHA) *
        ((edgeDist - featherPx) / (edgeBandPx - featherPx).coerceAtLeast(0.001f))
    else -> 1f
}.coerceIn(0f, 1f)

/**
 * Quadratic concave four-point star with control at the center; its diagonal waist lands
 * at 0.25 radius, matching the AGSL astroid metric (sqrt(|x|/r) + sqrt(|y|/r) = 1).
 */
private fun fourPointStarPath(cx: Float, cy: Float, radius: Float): Path =
    Path().apply {
        moveTo(cx, cy - radius)
        quadraticBezierTo(cx, cy, cx + radius, cy)
        quadraticBezierTo(cx, cy, cx, cy + radius)
        quadraticBezierTo(cx, cy, cx - radius, cy)
        quadraticBezierTo(cx, cy, cx, cy - radius)
        close()
    }
