package io.github.dragon113023.voltdock.feature.settings

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1:1 kinetic recreation of `滑动条.mp4`:
 * - Dark obsidian recessed capsule track with subtle debossed top shadow & crisp metallic rim
 * - 6 evenly spaced milestone dots that illuminate pure white with soft bloom as the orb passes
 * - 3D z-depth-culled meridian filigree orb (calm rotating lower-crescent wireframe at 0% ->
 *   multi-axis intersecting geodesic cages + 360 Fibonacci surface star-particles + incandescent
 *   filigree core at 100%)
 * - Conical 3D braided helical micro-dot comet ribbon streaming behind the orb
 * - Full-bleed unclipped supernova cosmic particle explosion on reaching the right end,
 *   triggering [onLaunchStandbyNow] with crisp hardware haptics.
 *
 * Precomputes all deterministic particle tables once in [remember] for locked 144Hz zero-GC drawing.
 */
@Composable
fun CosmicLaunchSlider(
    isLive: Boolean,
    onLaunchStandbyNow: () -> Unit,
    modifier: Modifier = Modifier,
    shouldDraw: () -> Boolean = { true },
) {
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val latestOnLaunch by rememberUpdatedState(onLaunchStandbyNow)
    val latestShouldDraw by rememberUpdatedState(shouldDraw)

    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val progressAnim = remember { Animatable(0f) }
    val burstAnim = remember { Animatable(0f) }
    var rawProgress by remember { mutableFloatStateOf(0f) }
    var snapBackJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var isBursting by remember { mutableStateOf(false) }
    var lastMilestone by remember { mutableIntStateOf(0) }

    // Continuous high-refresh-rate clock (pauses automatically when off-screen or backgrounded!)
    var animTimeSec by remember { mutableFloatStateOf(0.25f) }
    LaunchedEffect(isLive, isResumed) {
        if (!isLive || !isResumed) {
            if (animTimeSec > 3600f) {
                animTimeSec = 0.25f + (animTimeSec % 3600f)
            }
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L && latestShouldDraw()) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    animTimeSec += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    // Precomputed zero-allocation particle geometry tables & cached draw brushes
    val tables = remember { CosmicSliderTables() }
    val drawCache = remember { CosmicSliderDrawCache() }
    val clipTrackPath = remember { Path() }
    val clipOrbPath = remember { Path() }

    fun triggerSupernovaLaunch() {
        if (isBursting) return
        isBursting = true
        isDragging = false
        val confirmCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(confirmCode)

        scope.launch {
            snapBackJob?.cancel()
            rawProgress = 1f
            progressAnim.snapTo(1f)
            burstAnim.snapTo(0.001f)
            // Launch StandBy right as supernova reaches peak stardust scatter (~330ms)
            val launchJob = launch {
                delay(330L)
                latestOnLaunch()
            }
            burstAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutLinearInEasing),
            )
            launchJob.join()
            // Cleanly reset for when the user returns from StandBy
            delay(180L)
            burstAnim.snapTo(0f)
            progressAnim.snapTo(0f)
            rawProgress = 0f
            lastMilestone = 0
            isBursting = false
        }
    }

    val cdText = stringResource(R.string.hero_launch_button)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Outer container with clip = false so the supernova starlight particles burst cleanly beyond the pill!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .graphicsLayer { clip = false }
                .semantics {
                    contentDescription = cdText
                    role = Role.Button
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (isBursting) return@awaitEachGesture

                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        if (w <= 1f || h <= 1f) return@awaitEachGesture
                        val trackR = h * 0.5f
                        val startX = trackR
                        val endX = max(startX + 1f, w - trackR)
                        val span = endX - startX

                        val currentThumbX = startX + span * rawProgress
                        val grabOffset = if (abs(down.position.x - currentThumbX) <= trackR * 1.35f) {
                            down.position.x - currentThumbX
                        } else {
                            // Allow touching anywhere along the track to engage smoothly
                            0f
                        }

                        snapBackJob?.cancel()
                        isDragging = true
                        down.consume()

                        val pointerId = down.id
                        var triggeredDuringDrag = false

                        var releasedNormally = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    releasedNormally = true
                                    break
                                }
                                change.consume()

                                val targetX = (change.position.x - grabOffset).coerceIn(startX, endX)
                                val newProgress = ((targetX - startX) / span).coerceIn(0f, 1f)
                                rawProgress = newProgress

                                // Crisp milestone haptic tick as orb crosses each of the 6 dots
                                val milestone = floor(newProgress * 5f + 0.05f).toInt().coerceIn(0, 5)
                                if (milestone != lastMilestone) {
                                    lastMilestone = milestone
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }

                                // Instant supernova launch once slid all the way to the far right!
                                if (newProgress >= 0.985f) {
                                    triggeredDuringDrag = true
                                    triggerSupernovaLaunch()
                                    break
                                }
                            }
                        } finally {
                            if (!triggeredDuringDrag && !isBursting) {
                                isDragging = false
                                if (releasedNormally && rawProgress >= 0.90f) {
                                    triggerSupernovaLaunch()
                                } else {
                                    lastMilestone = 0
                                    val startVal = rawProgress
                                    snapBackJob = scope.launch {
                                        progressAnim.snapTo(startVal)
                                        progressAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.76f,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        ) {
                                            rawProgress = value
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            // Soft floating shadow matching the obsidian CTA slot on light #F5F5F5 canvas
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        ambientColor = Color(0x3812121A),
                        spotColor = Color(0x3812121A),
                    ),
            )

            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { clip = false },
            ) {
                if (!shouldDraw()) return@Canvas
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) return@Canvas

                val progress = rawProgress.coerceIn(0f, 1f)
                val burstT = burstAnim.value.coerceIn(0f, 1f)
                val time = animTimeSec

                val trackR = h * 0.5f
                val orbR = h * 0.45f
                val startX = trackR
                val endX = max(startX + 1f, w - trackR)
                val cy = h * 0.5f
                val thumbX = startX + (endX - startX) * progress
                val topShadowH = 13.dp.toPx()
                val haloR = 5.5.dp.toPx()
                val strokePx = 1.dp.toPx()
                drawCache.ensure(h = h, topShadowH = topShadowH, haloR = haloR, orbR = orbR, borderStrokePx = strokePx)

                clipTrackPath.rewind()
                clipTrackPath.addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, w, h),
                        cornerRadius = CornerRadius(trackR, trackR),
                    ),
                )

                // === CLIPPED INSIDE RECESSED OBSIDIAN PILL TRACK ===
                clipPath(clipTrackPath) {
                    // 1. Recessed metallic obsidian groove gradient (cached — 0 allocations/frame!)
                    drawRect(brush = drawCache.trackBgBrush)

                    // Subtle top inner debossed shadow (cached)
                    drawRect(
                        brush = drawCache.topShadowBrush,
                        size = Size(w, topShadowH),
                    )

                    // 2. Six evenly spaced center-axis milestone dots
                    val dotCount = 6
                    val passedDotR = 1.85.dp.toPx()
                    val idleDotR = 1.45.dp.toPx()

                    for (i in 0 until dotCount) {
                        val dx = startX + (endX - startX) * (i / (dotCount - 1f))
                        val passed = if (burstT > 0f) {
                            i < dotCount - 1
                        } else {
                            dx <= thumbX + 1f && progress > 0.01f
                        }

                        if (passed) {
                            translate(left = dx, top = cy) {
                                drawCircle(
                                    brush = drawCache.dotHaloBrush,
                                    radius = haloR,
                                    center = Offset.Zero,
                                )
                            }
                            drawCircle(
                                color = Color.White.copy(alpha = 0.96f),
                                radius = passedDotR,
                                center = Offset(dx, cy),
                            )
                        } else {
                            drawCircle(
                                color = Color(0xFF82828C).copy(alpha = 0.42f),
                                radius = idleDotR,
                                center = Offset(dx, cy),
                            )
                        }
                    }

                    // 3. Conical 3D Braided Helical Micro-Dot Ribbon Trail
                    if (progress > 0.01f && burstT <= 0f) {
                        val trailLen = max(0f, thumbX - startX)
                        // Active strand count ramps smoothly from 3 (at low progress) -> 10 (dense diagonal braid)
                        val activeStrands = (3 + (7f * progress.pow(0.75f)).toInt()).coerceIn(3, CosmicSliderTables.STRANDS)
                        val dotsPerStrand = (26 + (62f * progress).toInt()).coerceAtMost(CosmicSliderTables.MAX_DOTS_PER_STRAND)
                        val turns = 2.8f + 4.4f * progress
                        val flowSpeed = 0.48f + 0.65f * progress
                        val dpScale = density

                        for (k in 0 until activeStrands) {
                            val strandPhase = (k.toFloat() / activeStrands) * TWO_PI
                            val rowBase = k * CosmicSliderTables.MAX_DOTS_PER_STRAND
                            for (j in 0 until dotsPerStrand) {
                                val idx = (rowBase + j) * 3
                                val jPhase = tables.strandNoise[idx]
                                val jY = tables.strandNoise[idx + 1]
                                val jSize = tables.strandNoise[idx + 2]

                                val baseS = j.toFloat() / dotsPerStrand
                                val s = ((baseS + time * flowSpeed * 0.22f + jPhase * 0.014f) % 1f)
                                val px = startX + s * trailLen

                                val envR = orbR * (0.18f + 0.66f * s)
                                val theta = s * turns * TWO_PI + strandPhase - time * 2.4f
                                val py = cy + sin(theta) * envR + jY * envR * 0.055f
                                val z = cos(theta) // +1 front (\ slope), -1 back (/ slope)

                                val edgeFade = min(1f, s / 0.09f) * min(1f, (1f - s) / 0.03f + 0.30f)
                                val depthAlpha = if (z > 0f) {
                                    0.44f + 0.54f * z
                                } else {
                                    0.10f + 0.18f * (z + 1f)
                                }
                                val alpha = (depthAlpha * edgeFade * (0.48f + 0.58f * progress)).coerceIn(0f, 1f)
                                val dotRadius = (if (z > 0f) 0.54f + 0.42f * z else 0.38f + 0.20f * (z + 1f)) *
                                    (0.85f + 0.25f * jSize) * dpScale

                                drawCircle(
                                    color = Color.White.copy(alpha = alpha),
                                    radius = dotRadius,
                                    center = Offset(px, py),
                                )
                            }
                        }
                    }

                    // 4. 3D Meridian Filigree + Energized Particle Orb
                    if (burstT <= 0f) {
                        clipOrbPath.rewind()
                        clipOrbPath.addOval(
                            Rect(thumbX - orbR, cy - orbR, thumbX + orbR, cy + orbR),
                        )

                        clipPath(clipOrbPath) {
                            // Obsidian interior -> misty luminous core at high progress (cached Brushes — 0 allocs!)
                            val coreBright = max(0f, (progress - 0.62f) / 0.38f).pow(1.6f)
                            translate(left = thumbX, top = cy) {
                                drawCircle(
                                    brush = drawCache.orbBaseBrush,
                                    radius = orbR,
                                    center = Offset.Zero,
                                )
                                if (coreBright > 0.005f) {
                                    drawCircle(
                                        brush = drawCache.orbBrightBrush,
                                        radius = orbR,
                                        center = Offset.Zero,
                                        alpha = coreBright.coerceIn(0f, 1f),
                                    )
                                }
                            }

                            val spinBase = time * (0.42f + 2.4f * progress)
                            val dpScale = density

                            // Primary depth-culled meridian cage: front-bottom glowing crescent lace + fanning ribs (t=0.00s)
                            drawDepthMeridianCage(
                                tables = tables,
                                cx = thumbX,
                                cy = cy,
                                radius = orbR * 0.98f,
                                meridianCount = 14,
                                tiltX = 1.05f,
                                tiltZ = 0f,
                                spinY = spinBase,
                                alphaScale = 0.72f + 0.28f * progress,
                                strokeWidth = (0.72f + 0.25f * progress) * dpScale,
                                fadeBackPole = true,
                            )

                            // 2nd & 3rd intersecting chaotic geodesic cages ramp up while sliding (t=0.35s -> t=0.78s)
                            if (progress > 0.06f) {
                                val p2 = ((progress - 0.06f) / 0.55f).coerceIn(0f, 1f)
                                drawDepthMeridianCage(
                                    tables = tables,
                                    cx = thumbX,
                                    cy = cy,
                                    radius = orbR * 0.98f,
                                    meridianCount = 10,
                                    tiltX = -0.82f + progress * 0.4f,
                                    tiltZ = 1.02f,
                                    spinY = -spinBase * 1.25f + 0.8f,
                                    alphaScale = 0.72f * p2,
                                    strokeWidth = (0.70f + 0.25f * p2) * dpScale,
                                    fadeBackPole = false,
                                )
                            }
                            if (progress > 0.30f) {
                                val p3 = ((progress - 0.30f) / 0.55f).coerceIn(0f, 1f)
                                drawDepthMeridianCage(
                                    tables = tables,
                                    cx = thumbX,
                                    cy = cy,
                                    radius = orbR * 0.98f,
                                    meridianCount = 12,
                                    tiltX = 0.46f,
                                    tiltZ = -1.12f,
                                    spinY = spinBase * 1.65f + 1.9f,
                                    alphaScale = 0.80f * p3,
                                    strokeWidth = (0.72f + 0.28f * p3) * dpScale,
                                    fadeBackPole = false,
                                )
                            }

                            // 3D Fibonacci surface star-particles swirling inside the sphere
                            val starCount = (10 + (340f * progress.pow(1.1f)).toInt())
                                .coerceAtMost(CosmicSliderTables.FIB_COUNT)
                            val sSpin = time * (0.7f + 3.2f * progress)
                            val cosS = cos(sSpin)
                            val sinS = sin(sSpin)

                            for (i in 0 until starCount) {
                                val base = i * 4
                                val x0 = tables.fibPoints[base]
                                val y0 = tables.fibPoints[base + 1]
                                val z0 = tables.fibPoints[base + 2]
                                val rScale = tables.fibPoints[base + 3]

                                val rx = x0 * cosS - z0 * sinS
                                val rz = x0 * sinS + z0 * cosS
                                val px = thumbX + rx * orbR * rScale
                                val py = cy + y0 * orbR * rScale

                                val zNorm = (rz + 1f) * 0.5f
                                val pAlpha = ((0.18f + 0.82f * zNorm) * (0.28f + 0.72f * progress)).coerceIn(0f, 1f)
                                val pR = (0.45f + 0.78f * zNorm) * (0.75f + 0.45f * progress) * dpScale

                                drawCircle(
                                    color = Color.White.copy(alpha = pAlpha),
                                    radius = pR,
                                    center = Offset(px, py),
                                )
                            }
                        }

                        // Crisp luminous outer rim of the orb
                        drawCircle(
                            color = Color.White.copy(alpha = 0.42f + 0.54f * progress),
                            radius = orbR,
                            center = Offset(thumbX, cy),
                            style = Stroke(width = (0.9f + 0.55f * progress).dp.toPx()),
                        )

                        // Soft incandescent outer bloom above 65% (cached Brush — 0 allocs!)
                        if (progress > 0.65f) {
                            val glowA = ((progress - 0.65f) / 0.35f) * 0.32f
                            translate(left = thumbX, top = cy) {
                                drawCircle(
                                    brush = drawCache.orbBloomBrush,
                                    radius = orbR * 1.45f,
                                    center = Offset.Zero,
                                    alpha = glowA.coerceIn(0f, 1f),
                                )
                            }
                        }
                    }
                }

                // Crisp outer metallic hairline border of the obsidian pill (cached Stroke)
                drawRoundRect(
                    color = Color(0xFF52525C).copy(alpha = 0.68f),
                    topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                    size = Size(w - strokePx, h - strokePx),
                    cornerRadius = CornerRadius(trackR, trackR),
                    style = drawCache.borderStroke,
                )

                // === UNCLIPPED SUPERNOVA COSMIC PARTICLE EXPLOSION (t=0.86s -> t=1.04s) ===
                if (burstT > 0f) {
                    val easeOut = 1f - (1f - burstT).pow(2.5f)
                    val fade = (1f - burstT.pow(1.9f) * 0.78f).coerceIn(0f, 1f)
                    val dpScale = density

                    // A) Radial orb detonation at right end
                    for (i in 0 until CosmicSliderTables.ORB_BURST_COUNT) {
                        val b = i * 6
                        val cosA = tables.orbBurst[b]
                        val sinA = tables.orbBurst[b + 1]
                        val speed = tables.orbBurst[b + 2] * dpScale
                        val r0 = tables.orbBurst[b + 3] * orbR
                        val pr = tables.orbBurst[b + 4] * dpScale
                        val aScale = tables.orbBurst[b + 5]

                        val dist = r0 + speed * easeOut
                        val px = endX + cosA * dist
                        val py = cy + sinA * dist

                        val insidePill = py in 0f..h && px in 0f..w
                        val alpha = (fade * aScale).coerceIn(0f, 1f)
                        val color = if (insidePill) {
                            Color.White.copy(alpha = alpha)
                        } else {
                            // Subtle dark-starlight embers outside the dark pill so they remain crisp on #F5F5F5
                            Color(0xFF24262E).copy(alpha = alpha * 0.58f)
                        }
                        drawCircle(color = color, radius = pr, center = Offset(px, py))
                    }

                    // B) Dissolving helical trail stardust scattering across & outside the pill
                    for (i in 0 until CosmicSliderTables.TRAIL_BURST_COUNT) {
                        val b = i * 6
                        val s = tables.trailBurst[b]
                        val yFrac = tables.trailBurst[b + 1]
                        val vx = tables.trailBurst[b + 2] * dpScale
                        val vy = tables.trailBurst[b + 3] * dpScale
                        val pr = tables.trailBurst[b + 4] * dpScale
                        val aScale = tables.trailBurst[b + 5]

                        val envR = orbR * (0.18f + 0.66f * s)
                        val baseX = startX + s * (endX - startX)
                        val baseY = cy + yFrac * envR
                        val px = baseX + vx * easeOut
                        val py = baseY + vy * easeOut

                        val insidePill = py in 0f..h && px in 0f..w
                        val alpha = (fade * aScale).coerceIn(0f, 1f)
                        val color = if (insidePill) {
                            Color.White.copy(alpha = alpha)
                        } else {
                            Color(0xFF282A34).copy(alpha = alpha * 0.52f)
                        }
                        drawCircle(color = color, radius = pr, center = Offset(px, py))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        // Clean ultra-subtle caption underneath so the pill itself remains 100% pure 滑动条.mp4
        val caption = when {
            isBursting -> stringResource(R.string.hero_slide_launching)
            isDragging -> stringResource(R.string.hero_slide_release)
            else -> stringResource(R.string.hero_slide_hint)
        }
        Text(
            text = caption,
            color = if (isDragging || isBursting) MlrTokens.InkSecondary else MlrTokens.InkTertiary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.1.sp,
            maxLines = 1,
        )
    }
}

private const val TWO_PI = (PI * 2.0).toFloat()

private class CosmicSliderDrawCache {
    private var lastH: Float = -1f
    private var lastTopShadowH: Float = -1f
    private var lastHaloR: Float = -1f
    private var lastOrbR: Float = -1f
    private var lastBorderStrokePx: Float = -1f

    lateinit var trackBgBrush: Brush
    lateinit var topShadowBrush: Brush
    lateinit var dotHaloBrush: Brush
    lateinit var orbBaseBrush: Brush
    lateinit var orbBrightBrush: Brush
    lateinit var orbBloomBrush: Brush
    var borderStroke: Stroke = Stroke(width = 1f)

    fun ensure(h: Float, topShadowH: Float, haloR: Float, orbR: Float, borderStrokePx: Float) {
        if (lastH != h) {
            lastH = h
            trackBgBrush = Brush.verticalGradient(
                0.0f to Color(0xFF141417),
                0.30f to Color(0xFF1C1C20),
                0.75f to Color(0xFF212126),
                1.0f to Color(0xFF26262C),
                startY = 0f,
                endY = h,
            )
        }
        if (lastTopShadowH != topShadowH) {
            lastTopShadowH = topShadowH
            topShadowBrush = Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.46f),
                1.0f to Color.Transparent,
                startY = 0f,
                endY = topShadowH,
            )
        }
        if (lastHaloR != haloR) {
            lastHaloR = haloR
            dotHaloBrush = Brush.radialGradient(
                0.0f to Color.White.copy(alpha = 0.46f),
                1.0f to Color.Transparent,
                center = Offset.Zero,
                radius = haloR.coerceAtLeast(1f),
            )
        }
        if (lastOrbR != orbR) {
            lastOrbR = orbR
            val safeOrbR = orbR.coerceAtLeast(1f)
            orbBaseBrush = Brush.radialGradient(
                0.0f to Color(20, 20, 25),
                1.0f to Color(28, 28, 33),
                center = Offset.Zero,
                radius = safeOrbR,
            )
            orbBrightBrush = Brush.radialGradient(
                0.0f to Color(195, 195, 195),
                1.0f to Color(173, 173, 173),
                center = Offset.Zero,
                radius = safeOrbR,
            )
            orbBloomBrush = Brush.radialGradient(
                0.55f to Color.White,
                1.0f to Color.Transparent,
                center = Offset.Zero,
                radius = safeOrbR * 1.45f,
            )
        }
        if (lastBorderStrokePx != borderStrokePx) {
            lastBorderStrokePx = borderStrokePx
            borderStroke = Stroke(width = borderStrokePx)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDepthMeridianCage(
    tables: CosmicSliderTables,
    cx: Float,
    cy: Float,
    radius: Float,
    meridianCount: Int,
    tiltX: Float,
    tiltZ: Float,
    spinY: Float,
    alphaScale: Float,
    strokeWidth: Float,
    fadeBackPole: Boolean,
) {
    val cosTX = cos(tiltX)
    val sinTX = sin(tiltX)
    val cosTZ = cos(tiltZ)
    val sinTZ = sin(tiltZ)
    val segs = CosmicSliderTables.MERIDIAN_SEGS
    val sinLats = tables.meridianSinLat
    val cosLats = tables.meridianCosLat

    for (m in 0 until meridianCount) {
        val phi = (m.toFloat() / meridianCount) * PI.toFloat() + spinY
        val cosP = cos(phi)
        val sinP = sin(phi)

        var prevX = 0f
        var prevY = 0f
        var prevZ = 0f

        for (st in 0..segs) {
            val sinLat = sinLats[st]
            val x0 = sinLat * cosP
            val y0 = cosLats[st]
            val z0 = sinLat * sinP

            // Rotate X (tilts south pole forward-bottom!)
            val y1 = y0 * cosTX - z0 * sinTX
            val z1 = y0 * sinTX + z0 * cosTX
            // Rotate Z
            val x2 = x0 * cosTZ - y1 * sinTZ
            val y2 = x0 * sinTZ + y1 * cosTZ

            val px = cx + x2 * radius
            val py = cy + y2 * radius

            if (st > 0) {
                val zMid = (z1 + prevZ) * 0.5f
                val zFactor = if (fadeBackPole) {
                    ((zMid + 0.18f) / 0.85f).coerceIn(0f, 1f)
                } else {
                    0.28f + 0.72f * ((zMid + 1f) * 0.5f).coerceIn(0f, 1f)
                }
                val segAlpha = (alphaScale * zFactor).coerceIn(0f, 1f)
                if (segAlpha > 0.03f) {
                    drawLine(
                        color = Color.White.copy(alpha = segAlpha),
                        start = Offset(prevX, prevY),
                        end = Offset(px, py),
                        strokeWidth = strokeWidth,
                    )
                }
            }

            prevX = px
            prevY = py
            prevZ = z1
        }
    }
}

private class CosmicSliderTables {
    val strandNoise = FloatArray(STRANDS * MAX_DOTS_PER_STRAND * 3)
    val fibPoints = FloatArray(FIB_COUNT * 4)
    val orbBurst = FloatArray(ORB_BURST_COUNT * 6)
    val trailBurst = FloatArray(TRAIL_BURST_COUNT * 6)
    val meridianSinLat = FloatArray(MERIDIAN_SEGS + 1)
    val meridianCosLat = FloatArray(MERIDIAN_SEGS + 1)

    init {
        for (st in 0..MERIDIAN_SEGS) {
            val lat = (st.toFloat() / MERIDIAN_SEGS) * TWO_PI
            meridianSinLat[st] = sin(lat)
            meridianCosLat[st] = cos(lat)
        }
        for (k in 0 until STRANDS) {
            for (j in 0 until MAX_DOTS_PER_STRAND) {
                val seed = k * 197f + j * 13.7f
                val idx = (k * MAX_DOTS_PER_STRAND + j) * 3
                strandNoise[idx] = hash(seed + 2.2f)
                strandNoise[idx + 1] = (hash(seed + 3.3f) - 0.5f) * 2f
                strandNoise[idx + 2] = hash(seed + 4.4f)
            }
        }

        val goldenAngle = (PI * (3.0 - sqrt(5.0))).toFloat()
        for (i in 0 until FIB_COUNT) {
            val y0 = 1f - (i.toFloat() / max(1, FIB_COUNT - 1)) * 2f
            val rad = sqrt(max(0f, 1f - y0 * y0))
            val ang = goldenAngle * i + hash(i * 3.1f) * 0.5f
            val base = i * 4
            fibPoints[base] = cos(ang) * rad
            fibPoints[base + 1] = y0
            fibPoints[base + 2] = sin(ang) * rad
            fibPoints[base + 3] = 0.58f + 0.40f * hash(i * 7.7f)
        }

        for (i in 0 until ORB_BURST_COUNT) {
            val b = i * 6
            val ang = hash(i * 11.3f + 1f) * TWO_PI
            orbBurst[b] = cos(ang)
            orbBurst[b + 1] = sin(ang)
            orbBurst[b + 2] = 14f + hash(i * 17.7f + 2f).pow(1.3f) * 96f
            orbBurst[b + 3] = sqrt(hash(i * 5.9f + 3f)) * 0.90f
            orbBurst[b + 4] = 0.50f + hash(i * 23.1f + 4f) * 0.88f
            orbBurst[b + 5] = 0.42f + 0.58f * hash(i * 3.7f)
        }

        for (i in 0 until TRAIL_BURST_COUNT) {
            val b = i * 6
            trailBurst[b] = hash(i * 7.1f + 10f)
            trailBurst[b + 1] = (hash(i * 13.7f + 11f) - 0.5f) * 2f
            trailBurst[b + 2] = (hash(i * 19.3f + 12f) - 0.35f) * 28f
            trailBurst[b + 3] = (hash(i * 29.1f + 13f) - 0.5f) * 84f
            trailBurst[b + 4] = 0.46f + hash(i * 31.3f + 14f) * 0.74f
            trailBurst[b + 5] = 0.36f + 0.64f * hash(i * 9.3f)
        }
    }

    private fun hash(n: Float): Float {
        val x = sin(n * 127.1 + 311.7) * 43758.5453123
        return (x - floor(x)).toFloat()
    }

    companion object {
        const val STRANDS = 10
        const val MAX_DOTS_PER_STRAND = 90
        const val FIB_COUNT = 360
        const val ORB_BURST_COUNT = 280
        const val TRAIL_BURST_COUNT = 220
        const val MERIDIAN_SEGS = 26
    }
}
