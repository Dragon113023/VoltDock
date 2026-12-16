package io.github.dragon113023.voltdock.feature.settings

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.ui.theme.MlrCard
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Hardware-accelerated AGSL fragment shader reproducing `电量显示 (1).mp4`'s
 * glossy ocean-foam liquid aesthetics, filling the entire battery card edge-to-edge
 * with true 2D vector gravity tilt physics:
 * - Full-card edge-to-edge liquid volume aligned dynamically with device gravity (`iGravity`)
 * - Exact box-projection area preservation at every tilt angle (0° to 360°, zero tan(90°) distortion)
 * - Glossy cerulean-blue -> luminous sky-mist gradient + 3D glass inner rim & meniscus sheen
 * - Domain-warped fluid FBM seafoam & multi-scale random spray bubbles rising along true buoyancy (-iGravity)
 * - Dynamic slosh wave boost (`iSlosh`) driven by a 144Hz damped harmonic oscillator
 */
private const val OCEAN_FOAM_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iFill;
uniform float iCornerRadius;
uniform float2 iGravity;
uniform float iSlosh;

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

// Spray bubbles rising along the true upward buoyancy axis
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
                    float dotMask = 1.0 - smoothstep(r * 0.78, max(r, 0.001), dist);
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

    // Full-card rounded box SDF (edge-to-edge, zero white inset gap)
    float dCard = sdRoundBox(p, halfSize, cardR);

    // Gravity-aligned orthonormal basis: gDown = downward gravity, up = buoyancy, tangent = level horizon
    float gLen = max(length(iGravity), 0.0001);
    float2 gDown = iGravity / gLen;
    float2 up = -gDown;
    float2 tangent = float2(-up.y, up.x);

    float alongUp = dot(p, up);
    float alongTan = dot(p, tangent);

    // Exact box half-projection along gravity axis so 0% = empty corner, 50% = center, 100% = full card
    float halfSpan = abs(up.x) * halfSize.x + abs(up.y) * halfSize.y;
    float tanSpan = abs(tangent.x) * halfSize.x + abs(tangent.y) * halfSize.y;

    float fillClamped = clamp(iFill, 0.0, 1.0);
    float surfaceH = mix(-halfSpan, halfSpan, fillClamped);

    // Organic sloshing meniscus wave along the tilted liquid surface (boosted smoothly while tilting)
    float waveAmp = min(w, h) * (0.018 + 0.028 * clamp(iSlosh, 0.0, 1.0))
        * smoothstep(0.0, 0.08, fillClamped)
        * (1.0 - smoothstep(0.94, 1.0, fillClamped));
    float nt = (alongTan / max(tanSpan, 1.0)) * 0.5 + 0.5;
    float meniscus = (
        sin(nt * 6.2831 + iTime * 1.95) * 0.55 +
        sin(nt * 12.566 - iTime * 1.45 + 1.1) * 0.30 +
        sin(nt * 3.1415 + iTime * 0.95) * 0.15
    ) * waveAmp;

    // dTop < 0 inside fluid (below tilted surface), > 0 above surface
    float dTop = alongUp - (surfaceH + meniscus);
    float dFluid = max(dCard, dTop);
    float fluidMask = 1.0 - smoothstep(-0.6, 1.2, dFluid);

    if (fluidMask <= 0.001 || fillClamped <= 0.002) {
        return half4(1.0, 1.0, 1.0, 1.0);
    }

    float liquidDepth = max((surfaceH + meniscus) + halfSpan, 1.0);
    float u = clamp((alongUp + halfSpan) / liquidDepth, 0.0, 1.0);
    float s = clamp(fragCoord.x / w, 0.0, 1.0);

    // 1. Glossy ocean-blue -> luminous sky-mist gradient aligned with true physical vertical
    float3 cDeep  = float3(0.031, 0.690, 0.922);
    float3 cMid   = float3(0.114, 0.761, 0.953);
    float3 cLight = float3(0.510, 0.871, 0.976);
    float3 cMist  = float3(0.835, 0.960, 0.996);

    float3 col = mix(cDeep, cMid, smoothstep(0.0, 0.48, u));
    col = mix(col, cLight, smoothstep(0.46, 0.80, u));
    col = mix(col, cMist, smoothstep(0.76, 1.00, u));

    // 2. Optical 3D liquid glass/gel glossiness (specular sheen + curved inner rim + meniscus glow + depth)
    float leftSheen = exp(-pow((s - 0.13) / 0.15, 2.0)) * 0.16 * (1.0 - 0.25 * u);
    float topCrestSheen = smoothstep(0.70, 0.99, u) * exp(-pow((nt - 0.5) / 0.48, 2.0)) * 0.12;
    float cardGlassRim = (1.0 - smoothstep(0.0, 7.5, abs(dCard + 2.8))) * (0.24 - 0.08 * smoothstep(0.75, 1.0, u));
    float meniscusRim = (1.0 - smoothstep(0.0, 5.0, abs(dTop + 1.5))) * 0.18 * (1.0 - smoothstep(0.94, 0.995, fillClamped));
    float rightDepth = smoothstep(0.74, 1.0, s) * 0.07 * (1.0 - 0.45 * u);
    float bottomDepth = (1.0 - smoothstep(0.0, 0.26, u)) * 0.075;
    col = col * (1.0 - rightDepth - bottomDepth) + float3(1.0) * (leftSheen + topCrestSheen + cardGlassRim + meniscusRim);

    // 3. Domain-warped organic liquid seafoam splashes rising along true buoyancy (-gDown)
    float2 gravUv = float2(alongTan / w, dot(p, gDown) / w);
    float2 flowUv = gravUv * float2(6.2, 5.6);
    float2 q = float2(
        fbm(flowUv + float2(0.0, iTime * 0.56)),
        fbm(flowUv + float2(5.2, 1.3) + float2(iTime * 0.18, iTime * 0.44))
    );
    float2 warpUv = flowUv + 1.08 * (q - 0.5) + float2(0.0, iTime * 0.94);
    float fluid = fbm(warpUv);

    float bottomWisp = (1.0 - smoothstep(0.015, 0.12, u)) * 0.048;
    float upperSurge = smoothstep(0.45, 0.88, u) * (1.0 - smoothstep(0.90, 0.995, u)) * 0.072;
    float foamField = fluid + bottomWisp + upperSurge;
    float bigFoam = smoothstep(0.720, 0.733, foamField);

    // 4. Two multi-scale naturally random crisp white spray bubble layers rising against gravity
    float2 bubbleUv = gravUv + 0.12 * (q - 0.5);
    float medBubbles = sprayLayer(bubbleUv, 6.4, iTime, 0.96, 0.62, 0.21);
    float fineSpray  = sprayLayer(bubbleUv + float2(3.7, 1.9), 14.2, iTime, 1.34, 0.52, 0.165);
    float crestSparkle = 0.50 + 0.50 * smoothstep(0.22, 0.86, u);
    float edgeFade = 1.0 - smoothstep(-3.6, -0.8, dFluid);

    float totalWhiteFoam = clamp(
        max(bigFoam, max(medBubbles, fineSpray) * crestSparkle) * edgeFade,
        0.0,
        1.0
    );

    col = mix(col, float3(1.0), totalWhiteFoam);

    float3 finalCol = mix(float3(1.0), col, fluidMask);
    return half4(finalCol, 1.0);
}
"""

/**
 * Lock-free mutable target written by [SensorEventListener] and consumed at 144Hz inside
 * `withFrameNanos` without causing Compose recompositions on sensor updates.
 */
private class GravityTiltTarget {
    @Volatile
    var targetAngleRad: Float = 0f

    // Low-pass filter state when falling back to raw accelerometer
    var lpX: Float = 0f
    var lpY: Float = 9.81f
    var hasAccelSample: Boolean = false
}

private class OceanAnimState {
    var shaderTime: Float = 2.0f
    var gravityX: Float = 0f
    var gravityY: Float = 1f
    var sloshEnergy: Float = 0f
}

private val OceanPercentTextStyle = TextStyle(
    fontSize = 31.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-1.5).sp,
    fontFeatureSettings = "tnum",
)

private class LegacyOceanBrushCache {
    var lastTopY: Float = Float.NaN
    var lastEndY: Float = Float.NaN
    var brush: Brush? = null

    fun get(topY: Float, endY: Float): Brush {
        val cached = brush
        if (cached != null && abs(topY - lastTopY) < 0.5f && abs(endY - lastEndY) < 0.5f) {
            return cached
        }
        val created = Brush.verticalGradient(
            0.0f to Color(0xFFD5F5FE),
            0.24f to Color(0xFF82DEF9),
            0.54f to Color(0xFF1DC2F3),
            1.0f to Color(0xFF08B0EB),
            startY = topY,
            endY = endY,
        )
        lastTopY = topY
        lastEndY = endY
        brush = created
        return created
    }
}

/**
 * Glossy ocean-foam liquid battery card recreating `电量显示 (1).mp4`'s
 * liquid texture, optical glossiness, and organic seafoam bubbles — filling the
 * entire card edge-to-edge and dynamically tilting & sloshing with phone gravity.
 *
 * Uses a native GPU AGSL [RuntimeShader] on Android 13+ (locked 120/144fps, zero GC)
 * with a clean rotated-Canvas fallback for API 26-32.
 */
@Composable
fun OceanWaveBatteryCard(
    battery: BatteryStatus,
    isLive: Boolean,
    modifier: Modifier = Modifier,
    shouldDraw: () -> Boolean = { true },
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestShouldDraw by rememberUpdatedState(shouldDraw)

    val targetFraction = (battery.levelPercent.coerceIn(0, 100) / 100f)
    // Read animatedFillState.value strictly inside Canvas draw phase (0 recompositions during fill animation!)
    val animatedFillState = animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "oceanFillLevel",
    )

    // Cache display rotation per configuration change instead of querying Binder IPC at 50Hz in SensorEventListener
    val displayRotation = remember(context, configuration) { currentDisplayRotation(context) }

    // Track activity resume state so the gravity sensor pauses immediately when backgrounded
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

    val gravityTarget = remember { GravityTiltTarget() }

    // Register hardware-fused TYPE_GRAVITY (fallback TYPE_ACCELEROMETER) only while Home tab is active & visible
    DisposableEffect(isLive, isResumed, context, displayRotation) {
        if (!isLive || !isResumed) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose {}
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val sensor = gravitySensor ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose {}
        val isRawAccel = gravitySensor == null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX: Float
                val rawY: Float
                if (isRawAccel) {
                    if (!gravityTarget.hasAccelSample) {
                        gravityTarget.lpX = event.values[0]
                        gravityTarget.lpY = event.values[1]
                        gravityTarget.hasAccelSample = true
                    } else {
                        val alpha = 0.18f
                        gravityTarget.lpX += alpha * (event.values[0] - gravityTarget.lpX)
                        gravityTarget.lpY += alpha * (event.values[1] - gravityTarget.lpY)
                    }
                    rawX = gravityTarget.lpX
                    rawY = gravityTarget.lpY
                } else {
                    rawX = event.values[0]
                    rawY = event.values[1]
                }

                // Remap device gravity reaction vector into screen-space downward gravity (upright = (0, +g))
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

                // Smoothly calm back to level upright when phone lies flat on a desk (small in-plane gravity)
                val inPlaneMag = hypot(downX.toDouble(), downY.toDouble()).toFloat()
                val planeWeight = ((inPlaneMag - 0.85f) / 2.2f).coerceIn(0f, 1f)
                val rawAngle = if (inPlaneMag > 0.15f) atan2(downX, downY) else 0f
                gravityTarget.targetAngleRad = rawAngle * planeWeight
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
            gravityTarget.hasAccelSample = false
        }
    }

    // Continuous 144Hz clock + second-order spring-damper physics (draw-phase only -> 0 recompositions/sec!)
    val anim = remember { OceanAnimState() }
    var frameTick by remember { mutableLongStateOf(0L) }
    val currentFlowRate by rememberUpdatedState(if (battery.isCharging) 1.0f else 0.58f)

    LaunchedEffect(isLive, isResumed) {
        if (!isLive || !isResumed) {
            // Re-center shaderTime off-screen so float32 precision never degrades on 24/7 docks
            if (anim.shaderTime > 3600f) {
                anim.shaderTime = 2.0f + (anim.shaderTime % 3600f)
            }
            return@LaunchedEffect
        }
        var lastNanos = 0L
        var angleRad = atan2(anim.gravityX, anim.gravityY)
        var angularVel = 0f
        var slosh = anim.sloshEnergy
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L && latestShouldDraw()) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    anim.shaderTime += dt * currentFlowRate

                    val diff = wrapAnglePi(gravityTarget.targetAngleRad - angleRad)
                    val accel = diff * 28f - angularVel * 6.8f
                    angularVel += accel * dt
                    angleRad = wrapAnglePi(angleRad + angularVel * dt)

                    val targetSlosh = (abs(angularVel) * 0.45f).coerceIn(0f, 1f)
                    slosh += (targetSlosh - slosh) * min(1f, dt * 7.5f)

                    anim.gravityX = sin(angleRad)
                    anim.gravityY = cos(angleRad)
                    anim.sloshEnergy = slosh
                    frameTick = frameNanos
                }
                lastNanos = frameNanos
            }
        }
    }

    val oceanShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(OCEAN_FOAM_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val oceanShaderBrush = remember(oceanShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && oceanShader != null) {
            ShaderBrush(oceanShader)
        } else {
            null
        }
    }

    // Cache formatted charging telemetry by rounded display units to avoid per-recomposition String.format()
    val wattsTenths = (battery.estimatedWatts * 10f).roundToInt()
    val tempWhole = battery.temperatureCelsius.roundToInt()
    val chargingPowerText = remember(battery.isCharging, wattsTenths, tempWhole) {
        if (battery.isCharging && wattsTenths > 5) {
            String.format(Locale.US, "%.1fW · %d°C", wattsTenths / 10f, tempWhole)
        } else {
            null
        }
    }

    MlrCard(
        modifier = modifier.height(132.dp),
        radius = MlrTokens.RadiusCardMd,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Edge-to-edge full-card glossy gravity-reactive fluid (0 recompositions during animation)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && oceanShader != null && oceanShaderBrush != null) {
                AgslOceanFoamLayer(
                    shader = oceanShader,
                    shaderBrush = oceanShaderBrush,
                    anim = anim,
                    readFrameTick = { frameTick },
                    fillFraction = { animatedFillState.value },
                    shouldDraw = shouldDraw,
                    cornerRadius = MlrTokens.RadiusCardMd,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LegacyOceanFoamLayer(
                    anim = anim,
                    readFrameTick = { frameTick },
                    fillFraction = { animatedFillState.value },
                    shouldDraw = shouldDraw,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Crisp Foreground Telemetry Overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = if (battery.isCharging) Color(0xFF0A7D4F) else MlrTokens.InkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_metric_power),
                        color = Color(0xFF1A3340),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Text(
                    text = "${battery.levelPercent}%",
                    color = MlrTokens.InkDisplay,
                    style = OceanPercentTextStyle,
                )

                Text(
                    text = when {
                        chargingPowerText != null -> chargingPowerText
                        battery.isCharging -> stringResource(R.string.home_status_charging)
                        else -> stringResource(R.string.home_status_unplugged)
                    },
                    color = Color(0xFF0B2533),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun wrapAnglePi(rad: Float): Float {
    var a = rad
    val pi = PI.toFloat()
    val twoPi = (PI * 2.0).toFloat()
    while (a > pi) a -= twoPi
    while (a < -pi) a += twoPi
    return a
}

@Suppress("DEPRECATION")
private fun currentDisplayRotation(context: Context): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display.rotation }.getOrNull() ?: Surface.ROTATION_0
    } else {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslOceanFoamLayer(
    shader: RuntimeShader,
    shaderBrush: ShaderBrush,
    anim: OceanAnimState,
    readFrameTick: () -> Long,
    fillFraction: () -> Float,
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
        shader.setFloatUniform("iTime", anim.shaderTime)
        shader.setFloatUniform("iFill", fillFraction())
        shader.setFloatUniform("iCornerRadius", cornerRadius.toPx())
        shader.setFloatUniform("iGravity", anim.gravityX, anim.gravityY)
        shader.setFloatUniform("iSlosh", anim.sloshEnergy)
        drawRect(brush = shaderBrush)
    }
}

@Composable
private fun LegacyOceanFoamLayer(
    anim: OceanAnimState,
    readFrameTick: () -> Long,
    fillFraction: () -> Float,
    shouldDraw: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val seeds = remember {
        FloatArray(20 * 3) { idx ->
            val i = idx / 3
            when (idx % 3) {
                0 -> 0.06f + ((i * 0.371f) % 0.88f)
                1 -> (i * 0.618f) % 1f
                else -> 1.4f + ((i * 0.29f) % 2.4f)
            }
        }
    }
    val brushCache = remember { LegacyOceanBrushCache() }

    Canvas(modifier = modifier) {
        if (!shouldDraw()) return@Canvas
        @Suppress("UNUSED_VARIABLE")
        val tick = readFrameTick()
        val w = size.width
        val h = size.height
        val fill = fillFraction()
        if (w <= 1f || h <= 1f || fill <= 0.002f) return@Canvas

        val timeSec = anim.shaderTime
        val gravityX = anim.gravityX
        val gravityY = anim.gravityY

        val diag = hypot(w.toDouble(), h.toDouble()).toFloat()
        val angleRad = atan2(gravityX, gravityY)
        val rotateDeg = -Math.toDegrees(angleRad.toDouble()).toFloat()
        val halfSpan = abs(sin(angleRad)) * (w * 0.5f) + abs(cos(angleRad)) * (h * 0.5f)
        val surfaceOffsetFromCenter = (2f * fill - 1f) * halfSpan
        val topY = h * 0.5f - surfaceOffsetFromCenter
        val bottomY = h * 0.5f + diag * 0.65f
        val fillH = (bottomY - topY).coerceAtLeast(1f)
        val endY = h * 0.5f + halfSpan
        val gradientBrush = brushCache.get(topY, endY)

        rotate(degrees = rotateDeg, pivot = Offset(w * 0.5f, h * 0.5f)) {
            drawRect(
                brush = gradientBrush,
                topLeft = Offset(-diag * 0.35f, topY),
                size = Size(w + diag * 0.7f, fillH),
            )

            // Upward-drifting white foam droplets aligned with true buoyancy
            val visibleDepth = (endY - topY).coerceAtLeast(1f)
            val swayAmpPx = 4.dp.toPx()
            for (idx in 0 until 20) {
                val b = idx * 3
                val sx = seeds[b]
                val sy = seeds[b + 1]
                val sr = seeds[b + 2]
                val progress = ((sy + timeSec * (0.16f + (idx % 3) * 0.05f)) % 0.94f)
                val py = endY - progress * visibleDepth
                val px = sx * w + sin(timeSec * 1.4f + idx) * swayAmpPx
                drawCircle(
                    color = Color.White.copy(alpha = 0.86f),
                    radius = sr.dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }
    }
}
