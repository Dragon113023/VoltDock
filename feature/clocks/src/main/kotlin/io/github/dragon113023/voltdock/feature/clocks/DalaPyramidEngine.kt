package io.github.dragon113023.voltdock.feature.clocks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Dala Design System Tokens (from DESIGN.md)
// ---------------------------------------------------------------------------
internal val DalaVoid = Color(0xFF000000)
internal val DalaBoneWhite = Color(0xFFFFFFFF)
internal val DalaAshGray = Color(0xFF9A9A9A)
internal val DalaSilverMist = Color(0xFFBDBDBD)
internal val DalaElectricIris = Color(0xFF8052FF)
internal val DalaSaffronSpark = Color(0xFFFFB829)
internal val DalaDeepVerdant = Color(0xFF15846E)
internal val DalaDotInactive = Color(0xFF3A3A3D)

internal val DalaSpectrum = listOf(
    Color(0xFF8052FF), // Electric Iris
    Color(0xFFFFB829), // Saffron Spark
    Color(0xFF15846E), // Deep Verdant
    Color(0xFFE048B8), // Chromatic Magenta
    Color(0xFF3B82F6), // Vivid Cobalt
    Color(0xFFA78BFA), // Soft Violet
    Color(0xFF2DD4BF), // Luminous Teal
)

internal val DalaWarmSpectrum = listOf(
    Color(0xFFFFB829),
    Color(0xFFFF7A3D),
    Color(0xFFE048B8),
    Color(0xFF8052FF),
    Color(0xFFFFB829),
)

// Exact Regular Square Pyramid geometry (正四棱锥: 1 apex + 4 square base vertices, centered at centroid)
private val PYR_VX = floatArrayOf(0.00f, 0.68f, -0.68f, -0.68f, 0.68f)
private val PYR_VY = floatArrayOf(-0.92f, 0.36f, 0.36f, 0.36f, 0.36f)
private val PYR_VZ = floatArrayOf(0.00f, 0.68f, 0.68f, -0.68f, -0.68f)

// 8 edges: 4 lateral edges (apex -> base corners) + 4 square base edges
private val PYR_E0 = intArrayOf(0, 0, 0, 0, 1, 2, 3, 4)
private val PYR_E1 = intArrayOf(1, 2, 3, 4, 2, 3, 4, 1)

// 5 faces: 4 triangular lateral faces + 1 square base face
private val PYR_FACES = arrayOf(
    intArrayOf(0, 1, 2),
    intArrayOf(0, 2, 3),
    intArrayOf(0, 3, 4),
    intArrayOf(0, 4, 1),
    intArrayOf(1, 2, 3, 4),
)

/**
 * Reusable zero-allocation scratch buffer for rendering 3D square pyramids inside Compose [Canvas].
 */
internal class PyramidDrawBuffer {
    val px = FloatArray(5)
    val py = FloatArray(5)
    val pz = FloatArray(5)
    val facetPath = Path()

    // Cached unit-radius radial halo brushes keyed by Color.value (zero per-frame shader allocations)
    private val haloColors = LongArray(16)
    private val haloBrushes = arrayOfNulls<Brush>(16)
    private var haloCount = 0

    // Cached unit-radius needle tip glow brushes
    private val tipColors = LongArray(8)
    private val tipBrushes = arrayOfNulls<Brush>(8)
    private var tipCount = 0

    // Cached needle perimeter Stroke
    private var cachedStrokeWidth = -1f
    private var cachedNeedleStroke: Stroke? = null

    fun haloBrushFor(color: Color): Brush {
        val key = color.value.toLong()
        for (i in 0 until haloCount) {
            if (haloColors[i] == key) return haloBrushes[i]!!
        }
        val brush = Brush.radialGradient(
            0.00f to color.copy(alpha = 0.24f),
            0.22f to color.copy(alpha = 0.12f),
            0.52f to color.copy(alpha = 0.04f),
            0.82f to color.copy(alpha = 0.01f),
            1.00f to Color.Transparent,
            center = Offset.Zero,
            radius = 1f,
        )
        if (haloCount < haloColors.size) {
            haloColors[haloCount] = key
            haloBrushes[haloCount] = brush
            haloCount++
        }
        return brush
    }

    fun tipBrushFor(color: Color): Brush {
        val key = color.value.toLong()
        for (i in 0 until tipCount) {
            if (tipColors[i] == key) return tipBrushes[i]!!
        }
        val brush = Brush.radialGradient(
            0.0f to color.copy(alpha = 0.28f),
            0.5f to color.copy(alpha = 0.08f),
            1.0f to Color.Transparent,
            center = Offset.Zero,
            radius = 1f,
        )
        if (tipCount < tipColors.size) {
            tipColors[tipCount] = key
            tipBrushes[tipCount] = brush
            tipCount++
        }
        return brush
    }

    fun needleStrokeFor(width: Float): Stroke {
        val existing = cachedNeedleStroke
        if (existing != null && cachedStrokeWidth == width) return existing
        return Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round).also {
            cachedStrokeWidth = width
            cachedNeedleStroke = it
        }
    }
}

/**
 * Deterministic LCG pseudo-random generator for reproducible starfield layouts.
 */
internal class DalaRng(seed: Long) {
    private var state: Long = seed and 0xFFFFFFFFL
    fun nextFloat(): Float {
        state = (state * 1664525L + 1013904223L) and 0xFFFFFFFFL
        return state.toFloat() / 4294967296f
    }
}

/**
 * Tracks whether the host [LocalLifecycleOwner] is currently at least [Lifecycle.State.RESUMED].
 * Gates background animations so paused/stopped screens drain zero CPU/GPU.
 */
@Composable
internal fun rememberIsLifecycleResumed(): State<Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val isResumed = remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed.value = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return isResumed
}

/**
 * Shared monotonic elapsed seconds driven by [withFrameNanos] ONLY when [animate] is true AND
 * the lifecycle is [Lifecycle.State.RESUMED]. Resumes seamlessly from its last timestamp without
 * snapping. Read `.value` strictly inside `Canvas` or `graphicsLayer` for zero recompositions.
 */
@Composable
internal fun rememberClockAnimSeconds(
    animate: Boolean,
    initialSeconds: Float = 0f,
): State<Float> {
    val isResumed by rememberIsLifecycleResumed()
    val effectiveAnimate = animate && isResumed
    val timeState = remember { mutableFloatStateOf(initialSeconds) }
    LaunchedEffect(effectiveAnimate) {
        if (!effectiveAnimate) return@LaunchedEffect
        val resumeBase = timeState.floatValue
        var startNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                timeState.floatValue = resumeBase + (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }
    return timeState
}

/**
 * Monotonic elapsed seconds driven by [withFrameNanos] ONLY when [animate] is true and RESUMED.
 * Read `.value` strictly inside `Canvas { ... }` to keep 60/120fps animations zero-recomposition.
 */
@Composable
internal fun rememberDalaAnimTime(animate: Boolean): State<Float> =
    rememberClockAnimSeconds(animate = animate, initialSeconds = 12.4f)

/**
 * Draws a true 3D tumbling Regular Square Pyramid (正四棱锥) with natural additive optical halo,
 * translucent crystalline facets, depth-shaded wireframe edges, and an apex specular highlight.
 */
internal fun DrawScope.drawGlowingSquarePyramid(
    buf: PyramidDrawBuffer,
    cx: Float,
    cy: Float,
    radius: Float,
    rx: Float,
    ry: Float,
    rz: Float,
    color: Color,
    alpha: Float,
    strokeWidth: Float,
    haloScale: Float = 3.4f,
) {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.015f || radius < 1f) return

    // 1. Natural luminous halo via cached unit-radius radial gradient with additive blending on #000000
    val haloR = radius * haloScale
    if (haloR > 0.5f) {
        val haloBrush = buf.haloBrushFor(color)
        withTransform({
            translate(left = cx, top = cy)
            scale(scaleX = haloR, scaleY = haloR, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = haloBrush,
                radius = 1f,
                center = Offset.Zero,
                alpha = a,
                blendMode = BlendMode.Plus,
            )
        }
    }

    // 2. Rotate & perspective-project 5 vertices (apex + 4 square base corners)
    val sx = sin(rx)
    val cxr = cos(rx)
    val sy = sin(ry)
    val cyr = cos(ry)
    val sz = sin(rz)
    val czr = cos(rz)
    val fov = 3.6f

    for (i in 0 until 5) {
        val vx = PYR_VX[i]
        val vy = PYR_VY[i]
        val vz = PYR_VZ[i]
        val y1 = vy * cxr - vz * sx
        val z1 = vy * sx + vz * cxr
        val x2 = vx * cyr + z1 * sy
        val z2 = -vx * sy + z1 * cyr
        val x3 = x2 * czr - y1 * sz
        val y3 = x2 * sz + y1 * czr
        val persp = fov / (fov - z2 * 0.65f)
        buf.px[i] = cx + x3 * radius * persp
        buf.py[i] = cy + y3 * radius * persp
        buf.pz[i] = z2
    }

    // 3. Translucent crystalline facets (4 triangular sides + 1 square base)
    val path = buf.facetPath
    for (fi in 0 until 5) {
        val face = PYR_FACES[fi]
        var avgZ = 0f
        for (k in face.indices) avgZ += buf.pz[face[k]]
        avgZ /= face.size
        if (avgZ > -0.22f) {
            val i0 = face[0]
            val i1 = face[1]
            val i2 = face[2]
            val area = (buf.px[i1] - buf.px[i0]) * (buf.py[i2] - buf.py[i0]) -
                (buf.py[i1] - buf.py[i0]) * (buf.px[i2] - buf.px[i0])
            val baseTone = if (fi == 4) 0.05f else 0.075f
            val shade = (baseTone + (avgZ + 0.32f) * 0.13f + if (area > 0f) 0.045f else 0f)
                .coerceIn(0.035f, 0.24f)
            path.rewind()
            path.moveTo(buf.px[face[0]], buf.py[face[0]])
            for (k in 1 until face.size) {
                path.lineTo(buf.px[face[k]], buf.py[face[k]])
            }
            path.close()
            drawPath(path = path, color = color.copy(alpha = shade * a))
        }
    }

    // 4. Depth-shaded 8 wireframe edges (4 lateral + 4 square base edges)
    for (ei in 0 until 8) {
        val i0 = PYR_E0[ei]
        val i1 = PYR_E1[ei]
        val midZ = (buf.pz[i0] + buf.pz[i1]) * 0.5f
        val depthK = (0.36f + (midZ + 1f) * 0.39f).coerceIn(0.32f, 1f)
        drawLine(
            color = color.copy(alpha = a * depthK),
            start = Offset(buf.px[i0], buf.py[i0]),
            end = Offset(buf.px[i1], buf.py[i1]),
            strokeWidth = strokeWidth * (0.70f + (midZ + 1f) * 0.24f),
            cap = StrokeCap.Round,
        )
    }

    // 5. Crisp white-hot specular highlight on the apex (or nearest front vertex)
    if (radius >= 3.2f && a > 0.35f) {
        var hi = 0
        if (buf.pz[0] < -0.1f) {
            for (i in 1 until 5) {
                if (buf.pz[i] > buf.pz[hi]) hi = i
            }
        }
        drawCircle(
            color = Color.White.copy(alpha = a * 0.46f),
            radius = max(0.9f, strokeWidth * 0.72f),
            center = Offset(buf.px[hi], buf.py[hi]),
            blendMode = BlendMode.Plus,
        )
    }
}

/**
 * Draws an elongated crystalline faceted clock hand needle with soft tip bloom.
 */
internal fun DrawScope.drawDalaFacetedNeedle(
    buf: PyramidDrawBuffer,
    path: Path,
    cx: Float,
    cy: Float,
    angleRad: Float,
    length: Float,
    halfWidth: Float,
    color: Color,
    strokeWidth: Float,
) {
    val cosA = cos(angleRad)
    val sinA = sin(angleRad)
    // Perpendicular unit vector
    val perpX = -sinA
    val perpY = cosA

    val tipX = cx + cosA * length
    val tipY = cy + sinA * length
    val tailX = cx - cosA * (length * 0.05f)
    val tailY = cy - sinA * (length * 0.05f)
    val leftX = cx - cosA * (length * 0.14f) + perpX * halfWidth
    val leftY = cy - sinA * (length * 0.14f) + perpY * halfWidth
    val rightX = cx - cosA * (length * 0.14f) - perpX * halfWidth
    val rightY = cy - sinA * (length * 0.14f) - perpY * halfWidth

    // Tip glow (cached unit-radius radial gradient, zero per-frame allocations)
    val tipR = halfWidth * 3.2f
    if (tipR > 0.5f) {
        val tipBrush = buf.tipBrushFor(color)
        withTransform({
            translate(left = tipX, top = tipY)
            scale(scaleX = tipR, scaleY = tipR, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = tipBrush,
                radius = 1f,
                center = Offset.Zero,
                blendMode = BlendMode.Plus,
            )
        }
    }

    // Left sunlit facet
    path.rewind()
    path.moveTo(tipX, tipY)
    path.lineTo(leftX, leftY)
    path.lineTo(tailX, tailY)
    path.close()
    drawPath(path = path, color = color.copy(alpha = 0.22f))

    // Right shaded facet
    path.rewind()
    path.moveTo(tipX, tipY)
    path.lineTo(rightX, rightY)
    path.lineTo(tailX, tailY)
    path.close()
    drawPath(path = path, color = color.copy(alpha = 0.10f))

    // Wireframe perimeter + central ridge
    path.rewind()
    path.moveTo(tipX, tipY)
    path.lineTo(rightX, rightY)
    path.lineTo(tailX, tailY)
    path.lineTo(leftX, leftY)
    path.close()
    drawPath(
        path = path,
        color = color.copy(alpha = 0.92f),
        style = buf.needleStrokeFor(strokeWidth),
    )
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = Offset(tipX, tipY),
        end = Offset(tailX, tailY),
        strokeWidth = strokeWidth * 0.85f,
    )
}

/**
 * Estimates minutes remaining to 100% charge from live telemetry.
 */
internal fun dalaEstimateEtaMinutes(battery: BatteryStatus): Int {
    if (!battery.isCharging || battery.levelPercent >= 100) return 0
    val remainingFrac = (100 - battery.levelPercent).coerceIn(1, 100) / 100f
    val watts = battery.estimatedWatts.coerceAtLeast(5f)
    // Approximate 18Wh (4500mAh @ 4V) cell capacity
    return (remainingFrac * 18f / watts * 60f).roundToInt().coerceIn(1, 360)
}

// ---------------------------------------------------------------------------
// Shared Dala Minimal UI Primitives (strictly obeying DESIGN.md)
// ---------------------------------------------------------------------------

/**
 * Angular faceted prism logo mark (#8052ff -> #15846e gradient) + DALA wordmark.
 */
@Composable
internal fun DalaBrandLogo(
    iconSize: Dp,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(iconSize * 0.4f),
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val apex = Offset(w * 0.50f, h * 0.08f)
                    val left = Offset(w * 0.08f, h * 0.84f)
                    val right = Offset(w * 0.92f, h * 0.84f)
                    val mid = Offset(w * 0.50f, h * 0.64f)

                    val rightFacet = Path().apply {
                        moveTo(apex.x, apex.y); lineTo(right.x, right.y); lineTo(mid.x, mid.y); close()
                    }
                    val leftFacet = Path().apply {
                        moveTo(apex.x, apex.y); lineTo(left.x, left.y); lineTo(mid.x, mid.y); close()
                    }
                    val baseFacet = Path().apply {
                        moveTo(left.x, left.y); lineTo(right.x, right.y); lineTo(mid.x, mid.y); close()
                    }
                    val rightBrush = Brush.linearGradient(
                        colors = listOf(DalaElectricIris, DalaDeepVerdant),
                        start = apex,
                        end = right,
                    )
                    val leftColor = DalaElectricIris.copy(alpha = 0.58f)
                    val baseColor = DalaDeepVerdant.copy(alpha = 0.72f)
                    val edgeColor = DalaBoneWhite.copy(alpha = 0.35f)
                    val sw = (w * 0.035f).coerceAtLeast(0.8f)

                    onDrawBehind {
                        drawPath(path = rightFacet, brush = rightBrush)
                        drawPath(path = leftFacet, color = leftColor)
                        drawPath(path = baseFacet, color = baseColor)
                        drawLine(edgeColor, apex, right, sw)
                        drawLine(edgeColor, apex, left, sw)
                        drawLine(edgeColor, left, right, sw)
                        drawLine(edgeColor, apex, mid, sw)
                        drawLine(edgeColor, mid, right, sw)
                        drawLine(edgeColor, mid, left, sw)
                    }
                },
        )
        Text(
            text = "DALA",
            color = DalaBoneWhite,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            letterSpacing = fontSize * 0.08f,
            maxLines = 1,
        )
    }
}

/**
 * Singular Electric Iris (#8052ff) filled pill CTA — flat color, zero shadow, zero gradient.
 */
@Composable
internal fun DalaVioletPill(
    label: String,
    fontSize: TextUnit,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(DalaElectricIris)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = DalaBoneWhite,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            letterSpacing = fontSize * 0.025f,
            maxLines = 1,
        )
    }
}

/**
 * Bare ghost text action link — no background, no border. Active: Bone White; Inactive: Ash Gray.
 */
@Composable
internal fun DalaGhostButton(
    label: String,
    active: Boolean,
    fontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = label,
        color = if (active) DalaBoneWhite else DalaAshGray,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = fontSize,
        letterSpacing = fontSize * 0.025f,
        maxLines = 1,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 2.dp),
    )
}

/**
 * Bare carousel navigation dots (~8px equivalent), Electric Iris active dot.
 */
@Composable
internal fun DalaCarouselDots(
    count: Int,
    activeIndex: Int,
    dotSize: Dp,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(dotSize),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until count) {
            val isOn = i == activeIndex
            Box(
                modifier = Modifier
                    .size(if (isOn) dotSize * 1.15f else dotSize)
                    .clip(CircleShape)
                    .background(if (isOn) DalaElectricIris else DalaDotInactive)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelect(i) },
            )
        }
    }
}

internal fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

internal const val TWO_PI_F = (PI * 2.0).toFloat()
internal const val HALF_PI_F = (PI * 0.5).toFloat()
