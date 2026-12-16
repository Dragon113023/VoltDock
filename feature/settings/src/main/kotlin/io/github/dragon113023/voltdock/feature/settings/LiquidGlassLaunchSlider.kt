package io.github.dragon113023.voltdock.feature.settings

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Parameterized 「琉璃流体 · 气泡重力」 AGSL shader tailored for the full-width
 * stadium launch slider (`height = 60dp, radius = 30dp`, `0dp` inset):
 * - Ocean Cyan 4-stop glossy liquid ramp (`#08B0EB -> #1DC2F3 -> #82DEF9 -> #D5F5FE`)
 * - 4-layer optical 3D liquid glass glossiness (top sheen + curved inner glass rim + lead glow + depth)
 * - Domain-warped 4-octave FBM organic seafoam + 2 multi-scale hash-jittered spray bubble layers
 * - Live gravity-tilt buoyancy response + drag-velocity slosh waves along the advancing crest
 */
private const val LIQUID_SLIDER_AGSL = """
uniform float2 iResolution;
uniform float  iTime;
uniform float  iFill;
uniform float  iCornerRadius;
uniform float2 iGravity;
uniform float  iSlosh;

float hash21(float2 p) {
    p = fract(p * float2(234.34, 435.345));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

float2 hash22(float2 p) {
    float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

float vnoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.52;
    float2x2 rot = float2x2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        v += a * vnoise(p);
        p = rot * p * 2.04 + float2(17.1, 31.7);
        a *= 0.5;
    }
    return v;
}

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float sprayLayer(float2 uv, float scale, float t, float speed, float densityCut, float maxR) {
    float2 g = uv * scale + float2(0.0, t * speed);
    float2 id = floor(g);
    float2 f = fract(g) - 0.5;
    float acc = 0.0;
    float maxBound = maxR * 1.05;
    float maxBoundSq = maxBound * maxBound;
    for (int dy = -1; dy <= 1; dy++) {
        for (int dx = -1; dx <= 1; dx++) {
            float2 nb = float2(float(dx), float(dy));
            float2 cid = id + nb;
            float keep = hash21(cid + 19.3);
            if (keep > densityCut) {
                float2 rnd = hash22(cid);
                float2 drift = float2(
                    cos(t * (0.9 + rnd.y * 1.3) + rnd.x * 6.283) * 0.16,
                    sin(t * (1.1 + rnd.x * 1.2) + rnd.y * 6.283) * 0.12
                );
                float2 pos = nb + (rnd - 0.5) * 0.76 + drift;
                float2 dVec = f - pos;
                float distSq = dot(dVec, dVec);
                if (distSq < maxBoundSq) {
                    float dist = sqrt(distSq);
                    float sizeRand = fract(rnd.x * 13.37);
                    float r = maxR * (0.26 + 0.74 * sizeRand * sizeRand);
                    float pulse = 0.55 + 0.45 * sin(t * (1.3 + rnd.y * 1.9) + rnd.x * 9.0);
                    r *= (0.74 + 0.30 * pulse);
                    float dotMask = smoothstep(r, r * 0.78, dist);
                    acc = max(acc, dotMask * (0.85 + 0.15 * pulse));
                }
            }
        }
    }
    return acc;
}

half4 main(float2 fragCoord) {
    float w = max(iResolution.x, 1.0);
    float h = max(iResolution.y, 1.0);
    float2 halfSize = float2(w * 0.5, h * 0.5);
    float2 p = fragCoord - halfSize;
    float cardR = min(iCornerRadius, min(w, h) * 0.5);
    float dCard = sdRoundBox(p, halfSize, cardR);

    // Horizontal left->right flow axis biased gently by real-time device gravity
    float gLen = max(length(iGravity), 0.0001);
    float2 gDown = iGravity / gLen;
    float2 up = -gDown;
    float2 tangent = float2(-up.y, up.x);

    float alongTan = dot(p, tangent);
    float tanSpan = abs(tangent.x) * halfSize.x + abs(tangent.y) * halfSize.y;

    float fillClamped = clamp(iFill, 0.0, 1.0);
    float fillW = clamp(mix(h, w, fillClamped), h, w);
    float dHead = sdRoundBox(fragCoord - float2(fillW * 0.5, h * 0.5), float2(fillW * 0.5, h * 0.5), cardR);

    // Dynamic slosh ripple along the advancing liquid head
    float waveAmp = h * (0.024 + 0.062 * clamp(iSlosh, 0.0, 1.0)) * smoothstep(1.0, 0.92, fillClamped);
    float nt = (alongTan / max(tanSpan, 1.0)) * 0.5 + 0.5;
    float meniscus = (
        sin(nt * 6.2831 + iTime * 2.20) * 0.60 +
        sin(nt * 12.566 - iTime * 1.50 + 0.9) * 0.40
    ) * waveAmp;

    float dFluid = max(dCard, dHead + meniscus * 0.45);
    float fluidMask = smoothstep(1.2, -0.6, dFluid);

    if (fluidMask <= 0.001) {
        return half4(1.0, 1.0, 1.0, 1.0);
    }

    float u = clamp(fragCoord.x / max(fillW, 1.0), 0.0, 1.0);
    float v = clamp(fragCoord.y / h, 0.0, 1.0);

    // 1. Official Ocean Cyan 4-stop glossy liquid ramp (from liquid-glass-gravity.tokens.json)
    float3 cDeep  = float3(0.031, 0.690, 0.922);
    float3 cMid   = float3(0.114, 0.761, 0.953);
    float3 cLight = float3(0.510, 0.871, 0.976);
    float3 cMist  = float3(0.835, 0.960, 0.996);

    float3 col = mix(cDeep, cMid, smoothstep(0.0, 0.50, u));
    col = mix(col, cLight, smoothstep(0.48, 0.82, u));
    col = mix(col, cMist, smoothstep(0.78, 1.00, u));

    // 2. 4-layer optical 3D liquid glass glossiness
    float topSheen    = exp(-pow((v - 0.14) / 0.15, 2.0)) * 0.18 * (1.0 - 0.28 * u);
    float leadGlow    = smoothstep(0.72, 0.99, u) * exp(-pow((v - 0.5) / 0.45, 2.0)) * 0.12;
    float glassRim    = smoothstep(6.5, 0.0, abs(dFluid + 2.4)) * (0.24 - 0.06 * smoothstep(0.75, 1.0, u));
    float bottomDepth = smoothstep(0.72, 1.0, v) * 0.08 * (1.0 - 0.45 * u);
    col = col * (1.0 - bottomDepth) + float3(1.0) * (topSheen + leadGlow + glassRim);

    // 3. Domain-warped 4-octave FBM organic seafoam flowing left -> right with gravity sway
    float2 gravUv = float2(alongTan / h, dot(p, gDown) / h);
    float2 flowUv = gravUv * float2(3.6, 3.8);
    float2 q = float2(
        fbm(flowUv + float2(0.0, iTime * 0.56)),
        fbm(flowUv + float2(5.2, 1.3) + float2(iTime * 0.18, iTime * 0.44))
    );
    float2 warpUv = flowUv + 1.08 * (q - 0.5) + float2(0.0, iTime * 0.94);
    float fluid = fbm(warpUv);

    float tailWisp  = smoothstep(0.14, 0.015, u) * 0.05;
    float leadSurge = smoothstep(0.42, 0.88, u) * smoothstep(0.995, 0.90, u) * 0.085;
    float bigFoam   = smoothstep(0.716, 0.729, fluid + tailWisp + leadSurge);

    // 4. Two multi-scale hash-jittered crisp white spray bubble layers
    float2 bubbleUv = gravUv + 0.12 * (q - 0.5);
    float medBubbles = sprayLayer(bubbleUv, 4.6, iTime, 0.96, 0.62, 0.20);
    float fineSpray  = sprayLayer(bubbleUv + float2(3.7, 1.9), 10.5, iTime, 1.34, 0.52, 0.16);
    float sparkle = 0.52 + 0.48 * smoothstep(0.20, 0.86, u);
    float edgeFade = smoothstep(-0.8, -3.4, dFluid);

    float totalWhiteFoam = clamp(
        max(bigFoam, max(medBubbles, fineSpray) * sparkle) * edgeFade,
        0.0,
        1.0
    );

    col = mix(col, float3(1.0), totalWhiteFoam);
    float3 finalCol = mix(float3(1.0), col, fluidMask);
    return half4(finalCol, 1.0);
}
"""

private class SliderGravityHolder {
    @Volatile
    var targetTiltBiasRad: Float = 0f

    var lpX: Float = 0f
    var lpY: Float = 9.81f
    var hasAccel: Boolean = false
}

/**
 * Draw/layout-phase-only physics state so 144Hz fluid + shimmer + thumb motion
 * trigger ZERO Compose recompositions.
 */
private class LiquidSliderPhysicsState {
    var progress: Float = 0f
    var lastMilestone: Int = 0
    var pillWidthPx: Int = 0
    var shaderTime: Float = 2.2f
    var gravityX: Float = -1f
    var gravityY: Float = 0f
    var sloshEnergy: Float = 0f
    var dragVelocityPulse: Float = 0f
}

private class LegacyLiquidBrushCache {
    var lastFillW: Float = Float.NaN
    var lastH: Float = Float.NaN
    var fillBrush: Brush? = null
    var sheenBrush: Brush? = null

    fun ensure(fillW: Float, h: Float) {
        if (fillBrush == null || abs(fillW - lastFillW) > 0.5f) {
            lastFillW = fillW
            fillBrush = Brush.horizontalGradient(
                0.0f to Color(0xFF08B0EB),
                0.50f to Color(0xFF1DC2F3),
                0.82f to Color(0xFF82DEF9),
                1.0f to Color(0xFFD5F5FE),
                startX = 0f,
                endX = fillW.coerceAtLeast(1f),
            )
        }
        if (sheenBrush == null || abs(h - lastH) > 0.5f) {
            lastH = h
            sheenBrush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.26f),
                0.42f to Color.Transparent,
                startY = 0f,
                endY = (h * 0.44f).coerceAtLeast(1f),
            )
        }
    }
}

/**
 * 「琉璃流体 · 气泡重力」 specification-compliant launch slider:
 * - Pure white borderless floating stadium pill (`h = 60dp, r = 30dp`, `0dp` fluid inset)
 * - Glossy Ocean Cyan AGSL liquid glass fill surging left -> right behind a concentric `48dp`
 *   ceramic white thumb knob, with live gravity buoyancy sway & 144Hz spring-damper slosh physics
 * - Sliding to the right end fires crisp hardware haptics and triggers [onLaunchTriggered]
 *   (which plays the bottom-right radial full-screen reveal into OLED StandBy).
 */
@Composable
fun LiquidGlassLaunchSlider(
    isLive: Boolean,
    isRevealing: Boolean,
    onLaunchTriggered: () -> Unit,
    modifier: Modifier = Modifier,
    shouldDraw: () -> Boolean = { true },
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val density = LocalDensity.current
    val latestOnLaunch by rememberUpdatedState(onLaunchTriggered)
    val latestIsRevealing by rememberUpdatedState(isRevealing)
    val latestShouldDraw by rememberUpdatedState(shouldDraw)

    val displayRotation = remember(context, configuration) { sliderDisplayRotation(context) }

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

    val gravityHolder = remember { SliderGravityHolder() }

    // Register TYPE_GRAVITY (fallback TYPE_ACCELEROMETER) only when Home tab is active & visible
    DisposableEffect(isLive, isResumed, context, displayRotation) {
        if (!isLive || !isResumed) {
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}
        val gravitySensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val sensor = gravitySensor ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose {}
        val isRawAccel = gravitySensor == null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX: Float
                val rawY: Float
                if (isRawAccel) {
                    if (!gravityHolder.hasAccel) {
                        gravityHolder.lpX = event.values[0]
                        gravityHolder.lpY = event.values[1]
                        gravityHolder.hasAccel = true
                    } else {
                        val a = 0.18f
                        gravityHolder.lpX += a * (event.values[0] - gravityHolder.lpX)
                        gravityHolder.lpY += a * (event.values[1] - gravityHolder.lpY)
                    }
                    rawX = gravityHolder.lpX
                    rawY = gravityHolder.lpY
                } else {
                    rawX = event.values[0]
                    rawY = event.values[1]
                }

                val downX: Float
                val downY: Float
                when (displayRotation) {
                    Surface.ROTATION_90 -> {
                        downX = rawY
                        downY = rawX
                    }
                    Surface.ROTATION_180 -> {
                        downX = rawX
                        downY = -rawY
                    }
                    Surface.ROTATION_270 -> {
                        downX = -rawY
                        downY = -rawX
                    }
                    else -> {
                        downX = -rawX
                        downY = rawY
                    }
                }

                val inPlaneMag = hypot(downX.toDouble(), downY.toDouble()).toFloat()
                val planeWeight = ((inPlaneMag - 0.85f) / 2.2f).coerceIn(0f, 1f)
                val rawAngle = if (inPlaneMag > 0.15f) atan2(downX, downY) else 0f
                // Subtle ±26 deg buoyancy tilt around horizontal left->right axis
                gravityHolder.targetTiltBiasRad = (rawAngle * planeWeight).coerceIn(-0.46f, 0.46f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sm.unregisterListener(listener)
            gravityHolder.hasAccel = false
        }
    }

    // Real-time 144Hz draw/layout-phase physics (0 recompositions per frame!)
    val physics = remember { LiquidSliderPhysicsState() }
    var frameTick by remember { mutableLongStateOf(0L) }
    var isDragging by remember { mutableStateOf(false) }

    // Reset slider cleanly once the reveal animation finishes and user returns to Home
    LaunchedEffect(isRevealing) {
        if (!isRevealing && !isDragging) {
            physics.progress = 0f
            physics.lastMilestone = 0
            frameTick++
        }
    }

    // 144Hz second-order spring-damper physics loop (stiffness=28, damping=6.8 per spec)
    LaunchedEffect(isLive, isResumed) {
        if (!isLive || !isResumed) {
            isDragging = false
            if (physics.shaderTime > 3600f) {
                physics.shaderTime = 2.2f + (physics.shaderTime % 3600f)
            }
            return@LaunchedEffect
        }
        var lastNanos = 0L
        var tiltRad = atan2(physics.gravityY, -physics.gravityX)
        var tiltVel = 0f
        var snapVel = 0f
        var slosh = physics.sloshEnergy

        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L && latestShouldDraw()) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    val revealing = latestIsRevealing
                    val rate = if (isDragging || revealing) 1.15f else 0.72f
                    physics.shaderTime += dt * rate

                    // 1. Gravity buoyancy sway spring
                    val tiltDiff = gravityHolder.targetTiltBiasRad - tiltRad
                    val tiltAccel = tiltDiff * 28f - tiltVel * 6.8f
                    tiltVel += tiltAccel * dt
                    tiltRad += tiltVel * dt
                    physics.gravityX = -cos(tiltRad)
                    physics.gravityY = sin(tiltRad)

                    // 2. Underdamped spring snap-back if user released slider before launching
                    if (!isDragging && !revealing && physics.progress > 0.0005f) {
                        val backAccel = (0f - physics.progress) * 28f - snapVel * 7.2f
                        snapVel += backAccel * dt
                        physics.progress = (physics.progress + snapVel * dt).coerceIn(0f, 1f)
                        if (physics.progress <= 0.001f && abs(snapVel) < 0.01f) {
                            physics.progress = 0f
                            snapVel = 0f
                        }
                    } else {
                        snapVel = 0f
                    }

                    // 3. Dynamic slosh wave energy excited by tilt velocity, drag velocity, or snap-back
                    val targetSlosh = (
                        abs(tiltVel) * 0.45f +
                            physics.dragVelocityPulse +
                            abs(snapVel) * 0.55f
                        ).coerceIn(0f, 1f)
                    slosh += (targetSlosh - slosh) * min(1f, dt * 7.5f)
                    physics.dragVelocityPulse *= (1f - min(1f, dt * 8.5f))
                    physics.sloshEnergy = slosh
                    frameTick = frameNanos
                }
                lastNanos = frameNanos
            }
        }
    }

    val pillHeight = 60.dp
    val knobSize = 48.dp
    val knobMargin = 6.dp
    val knobSizePx = with(density) { knobSize.toPx() }
    val knobMarginPx = with(density) { knobMargin.toPx() }
    val idleBreathAmpPx = with(density) { 1.5.dp.toPx() }

    val cdText = stringResource(R.string.hero_launch_button)
    val hintText = stringResource(R.string.hero_slide_hint)

    val knobBgBrush = remember {
        Brush.verticalGradient(
            0.0f to Color(0xFFFFFFFF),
            1.0f to Color(0xFFF3FAFE),
        )
    }

    // Cached Paint + LinearGradient + Matrix for zero-recomposition, zero-GC shimmering hint label
    val hintTextSizePx = with(density) { 14.sp.toPx() }
    val hintPaint = remember(hintTextSizePx) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = hintTextSizePx
            typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(Typeface.DEFAULT, 500, false)
            } else {
                Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            textAlign = android.graphics.Paint.Align.CENTER
            letterSpacing = -0.007f
        }
    }
    val hintBaselineOffsetPx = remember(hintPaint) {
        val fm = hintPaint.fontMetrics
        (fm.ascent + fm.descent) * 0.5f
    }
    val hintShimmerShader = remember {
        LinearGradient(
            -140f,
            0f,
            140f,
            0f,
            intArrayOf(
                0xFF28404E.toInt(),
                0xFF0A98D4.toInt(),
                0xFF5DCBF6.toInt(),
                0xFF28404E.toInt(),
            ),
            floatArrayOf(0f, 0.45f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    val hintShimmerMatrix = remember { Matrix() }

    val agslShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_SLIDER_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val agslBrush = remember(agslShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
            ShaderBrush(agslShader)
        } else {
            null
        }
    }

    fun fireLaunch() {
        val confirmCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(confirmCode)
        physics.progress = 1f
        isDragging = false
        frameTick++
        latestOnLaunch()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(pillHeight)
            .onSizeChanged { physics.pillWidthPx = it.width }
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = MlrTokens.ShadowTint,
                spotColor = MlrTokens.ShadowTint,
            )
            .clip(CircleShape)
            .background(MlrTokens.SurfaceCard)
            .semantics {
                contentDescription = cdText
                role = Role.Button
            }
            .pointerInput(knobSizePx, knobMarginPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (latestIsRevealing) return@awaitEachGesture

                    val w = size.width.toFloat()
                    if (w <= 1f) return@awaitEachGesture
                    val travelSpan = (w - knobMarginPx * 2f - knobSizePx).coerceAtLeast(1f)
                    val currentKnobCenter = knobMarginPx + knobSizePx * 0.5f + travelSpan * physics.progress
                    val grabOffset = if (abs(down.position.x - currentKnobCenter) <= knobSizePx * 0.95f) {
                        down.position.x - currentKnobCenter
                    } else {
                        0f
                    }

                    isDragging = true
                    down.consume()

                    val pointerId = down.id
                    var lastX = down.position.x
                    var launched = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()

                            val dx = change.position.x - lastX
                            lastX = change.position.x
                            physics.dragVelocityPulse = (abs(dx) / 18f).coerceIn(0f, 1f)

                            val targetCenter = (change.position.x - grabOffset)
                                .coerceIn(knobMarginPx + knobSizePx * 0.5f, w - knobMarginPx - knobSizePx * 0.5f)
                            val newProgress = ((targetCenter - knobMarginPx - knobSizePx * 0.5f) / travelSpan)
                                .coerceIn(0f, 1f)
                            physics.progress = newProgress
                            frameTick++

                            val milestone = (newProgress * 4f).toInt().coerceIn(0, 4)
                            if (milestone != physics.lastMilestone) {
                                physics.lastMilestone = milestone
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }

                            if (newProgress >= 0.96f) {
                                launched = true
                                fireLaunch()
                                break
                            }
                        }

                        if (!launched) {
                            if (physics.progress >= 0.86f) {
                                fireLaunch()
                            } else {
                                physics.lastMilestone = 0
                            }
                        }
                    } finally {
                        isDragging = false
                    }
                }
            },
    ) {
        // 1. Edge-to-edge 0dp inset 「琉璃流体 · 气泡重力」 GPU fluid layer (0 recompositions/frame!)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null && agslBrush != null) {
            AgslLiquidSliderLayer(
                shader = agslShader,
                shaderBrush = agslBrush,
                physics = physics,
                readFrameTick = { frameTick },
                shouldDraw = shouldDraw,
                cornerRadius = 30.dp,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LegacyLiquidSliderLayer(
                physics = physics,
                readFrameTick = { frameTick },
                shouldDraw = shouldDraw,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 2. Centered-right prompt text with subtle animated light shimmer (0 recompositions & 0 allocs/frame!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 58.dp, end = 20.dp),
        ) {
            if (!shouldDraw()) return@Canvas
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val hintAlpha = (1f - physics.progress * 2.2f).coerceIn(0f, 1f)
            if (hintAlpha <= 0.02f || size.width <= 1f || size.height <= 1f) return@Canvas

            val shimmerCycle = (physics.shaderTime * 0.42f) % 1.4f
            val shimmerCenter = shimmerCycle * 420f
            hintShimmerMatrix.setTranslate(shimmerCenter, 0f)
            hintShimmerShader.setLocalMatrix(hintShimmerMatrix)
            hintPaint.shader = hintShimmerShader
            hintPaint.alpha = (hintAlpha * 255f).roundToInt().coerceIn(0, 255)

            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawText(
                    hintText,
                    size.width * 0.5f,
                    size.height * 0.5f - hintBaselineOffsetPx,
                    hintPaint,
                )
            }
        }

        // 3. Concentric glossy ceramic floating thumb knob (offset computed strictly in layout phase!)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameTick
                    val travelSpan = (physics.pillWidthPx - knobMarginPx * 2f - knobSizePx).coerceAtLeast(0f)
                    val idleBreath = if (!isDragging && !latestIsRevealing && physics.progress < 0.01f) {
                        sin(physics.shaderTime * 2.4f) * idleBreathAmpPx
                    } else {
                        0f
                    }
                    IntOffset((knobMarginPx + travelSpan * physics.progress + idleBreath).roundToInt(), 0)
                }
                .size(knobSize)
                .graphicsLayer {
                    val knobScale = if (isDragging) 1.05f else 1.0f
                    scaleX = knobScale
                    scaleY = knobScale
                }
                .shadow(
                    elevation = if (isDragging) 10.dp else 7.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x3608466C),
                    spotColor = Color(0x3608466C),
                )
                .clip(CircleShape)
                .background(knobBgBrush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = MlrTokens.InkDisplay,
                modifier = Modifier
                    .size(22.dp)
                    .offset(x = 1.dp),
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslLiquidSliderLayer(
    shader: RuntimeShader,
    shaderBrush: ShaderBrush,
    physics: LiquidSliderPhysicsState,
    readFrameTick: () -> Long,
    shouldDraw: () -> Boolean,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (!shouldDraw()) return@Canvas
        @Suppress("UNUSED_VARIABLE")
        val tick = readFrameTick()
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        shader.setFloatUniform("iResolution", size.width, size.height)
        shader.setFloatUniform("iTime", physics.shaderTime)
        shader.setFloatUniform("iFill", physics.progress)
        shader.setFloatUniform("iCornerRadius", cornerRadius.toPx())
        shader.setFloatUniform("iGravity", physics.gravityX, physics.gravityY)
        shader.setFloatUniform("iSlosh", physics.sloshEnergy)
        drawRect(brush = shaderBrush)
    }
}

@Composable
private fun LegacyLiquidSliderLayer(
    physics: LiquidSliderPhysicsState,
    readFrameTick: () -> Long,
    shouldDraw: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val seeds = remember {
        FloatArray(16 * 3) { idx ->
            val i = idx / 3
            when (idx % 3) {
                0 -> (i * 0.371f) % 1f
                1 -> 0.16f + ((i * 0.618f) % 0.68f)
                else -> 1.3f + ((i * 0.29f) % 2.1f)
            }
        }
    }
    val brushCache = remember { LegacyLiquidBrushCache() }

    Canvas(modifier = modifier) {
        if (!shouldDraw()) return@Canvas
        @Suppress("UNUSED_VARIABLE")
        val tick = readFrameTick()
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val r = h * 0.5f
        val fillW = (h + (w - h) * physics.progress).coerceIn(h, w)
        val corner = CornerRadius(r, r)
        val timeSec = physics.shaderTime

        brushCache.ensure(fillW, h)
        brushCache.fillBrush?.let { fillBrush ->
            drawRoundRect(
                brush = fillBrush,
                size = Size(fillW, h),
                cornerRadius = corner,
            )
        }

        brushCache.sheenBrush?.let { sheenBrush ->
            drawRoundRect(
                brush = sheenBrush,
                size = Size(fillW, h * 0.44f),
                cornerRadius = corner,
            )
        }

        val swayAmpPx = 3.dp.toPx()
        for (idx in 0 until 16) {
            val b = idx * 3
            val sx = seeds[b]
            val sy = seeds[b + 1]
            val sr = seeds[b + 2]
            val px = ((sx + timeSec * (0.18f + (idx % 3) * 0.05f)) % 0.90f) * fillW + fillW * 0.04f
            val py = sy * h + sin(timeSec * 1.6f + idx) * swayAmpPx
            drawCircle(
                color = Color.White.copy(alpha = 0.84f),
                radius = sr.dp.toPx(),
                center = Offset(px, py),
            )
        }
    }
}

@Suppress("DEPRECATION")
private fun sliderDisplayRotation(context: Context): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display.rotation }.getOrNull() ?: Surface.ROTATION_0
    } else {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
    }
}
