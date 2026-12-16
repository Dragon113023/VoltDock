package io.github.dragon113023.voltdock.feature.clocks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private class ConstellationNode(
    val bx: Float,
    val by: Float,
    val dist: Float,
    var x: Float,
    var y: Float,
    val r: Float,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val phase: Float,
    val colorIndex: Int,
    val threshold: Float,
    val ambient: Boolean,
)

/**
 * Dala 01 · 智域星云 (Constellation Split)
 *
 * - Pure #000000 void canvas (zero panels, cards, borders, or shadows)
 * - Left monolithic weight-400 sculptural time (-0.04em tracking) + weight-200 ultra-light telemetry
 * - Right organic brain-silhouette constellation of 116 glowing 3D regular square pyramids + 22 ambient void pyramids
 * - Tap the pyramid cloud to scatter stardust; tap time or ghost nav to toggle 24H/12H and seconds.
 */
@Composable
fun DalaConstellationClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val animTime = rememberDalaAnimTime(animate)

    // Interactive overrides (initialized from user's DockSettings)
    var use24HourOverride by remember(settings.use24HourFormat) { mutableStateOf(settings.use24HourFormat) }
    var showSecondsOverride by remember(settings.showSeconds) { mutableStateOf(settings.showSeconds) }
    var pulseStartTime by remember { mutableFloatStateOf(-10f) }
    var touchNx by remember { mutableFloatStateOf(-1f) }
    var touchNy by remember { mutableFloatStateOf(-1f) }
    var touchStartTime by remember { mutableFloatStateOf(-10f) }

    // Pre-generate deterministic brain-silhouette constellation of 3D regular square pyramids
    val nodes = remember {
        val rng = DalaRng(202601L)
        buildList {
            for (i in 0 until 116) {
                val lobe = if (i % 10 == 0) 2 else (i % 2)
                val a = rng.nextFloat() * TWO_PI_F
                val rad = rng.nextFloat().pow(0.56f)
                val bx: Float
                val by: Float
                when (lobe) {
                    0 -> {
                        bx = -0.17f + cos(a) * 0.34f * rad
                        by = -0.05f + sin(a) * 0.37f * rad - abs(cos(a)) * 0.04f
                    }
                    1 -> {
                        bx = 0.16f + cos(a) * 0.35f * rad
                        by = -0.02f + sin(a) * 0.35f * rad + sin(a * 2f) * 0.04f
                    }
                    else -> {
                        bx = (rng.nextFloat() - 0.5f) * 0.32f
                        by = 0.24f + rng.nextFloat() * 0.17f
                    }
                }
                val dist = hypot(bx, by)
                add(
                    ConstellationNode(
                        bx = bx,
                        by = by,
                        dist = dist,
                        x = bx,
                        y = by,
                        r = 0.016f + rng.nextFloat() * 0.020f,
                        rx = rng.nextFloat() * TWO_PI_F,
                        ry = rng.nextFloat() * TWO_PI_F,
                        rz = rng.nextFloat() * TWO_PI_F,
                        sx = (rng.nextFloat() - 0.5f) * 0.9f,
                        sy = (rng.nextFloat() - 0.5f) * 1.1f,
                        sz = (rng.nextFloat() - 0.5f) * 0.7f,
                        phase = rng.nextFloat() * TWO_PI_F,
                        colorIndex = (rng.nextFloat() * DalaSpectrum.size).toInt().coerceIn(0, DalaSpectrum.lastIndex),
                        threshold = (dist / 0.52f).coerceIn(0.04f, 0.98f),
                        ambient = false,
                    ),
                )
            }
            for (i in 0 until 22) {
                val ax = rng.nextFloat() * 2f - 1f
                val ay = rng.nextFloat() * 2f - 1f
                add(
                    ConstellationNode(
                        bx = ax,
                        by = ay,
                        dist = 1f,
                        x = ax,
                        y = ay,
                        r = 0.011f + rng.nextFloat() * 0.014f,
                        rx = rng.nextFloat() * TWO_PI_F,
                        ry = rng.nextFloat() * TWO_PI_F,
                        rz = rng.nextFloat() * TWO_PI_F,
                        sx = (rng.nextFloat() - 0.5f) * 0.5f,
                        sy = (rng.nextFloat() - 0.5f) * 0.6f,
                        sz = (rng.nextFloat() - 0.5f) * 0.4f,
                        phase = rng.nextFloat() * TWO_PI_F,
                        colorIndex = (rng.nextFloat() * DalaSpectrum.size).toInt().coerceIn(0, DalaSpectrum.lastIndex),
                        threshold = 0f,
                        ambient = true,
                    ),
                )
            }
        }
    }
    val drawBuf = remember { PyramidDrawBuffer() }
    val lastFrameT = remember { FloatArray(1) { Float.NaN } }

    val batFrac = (battery.levelPercent.coerceIn(0, 100)) / 100f
    val isLowBat = !battery.isCharging && battery.levelPercent <= 20
    val isHot = battery.temperatureCelsius >= 38f
    val isFull = battery.isCharging && battery.levelPercent >= 99
    val etaMin = dalaEstimateEtaMinutes(battery)

    val hourStr = (if (use24HourOverride) time.hour24 else time.hour12).toString().padStart(2, '0')
    val minStr = time.minute.toString().padStart(2, '0')
    val secStr = time.second.toString().padStart(2, '0')
    val amPm = if (time.isAm) "AM" else "PM"

    val eyebrowText = remember(battery, isLowBat, isHot, isFull, time.shortWeekdayEn, time.dayOfMonth) {
        when {
            isLowBat -> "LOW POWER · ${battery.levelPercent}% REMAINING"
            isHot -> "THERMAL WATCH · ${"%.1f".format(battery.temperatureCelsius)}°C"
            battery.isCharging -> if (isFull) {
                "FULLY CHARGED · 100%"
            } else {
                val wText = if (battery.estimatedWatts > 0.2f) " · ${"%.1f".format(battery.estimatedWatts)}W" else ""
                "CHARGING$wText · ${battery.levelPercent}%"
            }
            else -> "STANDBY · ${battery.levelPercent}% · ${time.shortWeekdayEn} ${time.dayOfMonth.toString().padStart(2, '0')}"
        }
    }
    val eyebrowColor = if (isLowBat || isHot || battery.isCharging) DalaSaffronSpark else DalaAshGray

    val bodyText = remember(battery, isLowBat, isFull, etaMin, time.dateLabel, time.dayOfWeekLabel) {
        buildAnnotatedString {
            if (battery.isCharging) {
                if (isFull) {
                    withStyle(SpanStyle(color = DalaBoneWhite)) { append("Battery full. ") }
                    append("Pyramid constellation at equilibrium.")
                } else {
                    withStyle(SpanStyle(color = DalaBoneWhite)) { append("${battery.levelPercent}% charged ") }
                    if (battery.estimatedWatts > 0.2f) {
                        append("at ${"%.1f".format(battery.estimatedWatts)}W. ")
                    }
                    append("Full in approx. $etaMin min.")
                }
            } else {
                withStyle(SpanStyle(color = DalaBoneWhite)) {
                    append("${time.dateLabel} · ${time.dayOfWeekLabel}. ")
                }
                append(
                    if (isLowBat) {
                        "Connect power to restore constellation."
                    } else {
                        "Cell temperature ${"%.1f".format(battery.temperatureCelsius)}°C."
                    },
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DalaVoid),
    ) {
        val hVal = maxHeight.value
        val wVal = maxWidth.value

        // Full-bleed 3D Glowing Square Pyramid Constellation Canvas (zero-recomposition draw loop)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = animTime.value
            val prevT = lastFrameT[0]
            val dt = if (prevT.isNaN()) 0f else (t - prevT).coerceIn(0f, 0.05f)
            val snapPositions = prevT.isNaN() || !animate
            val smoothAlpha = if (snapPositions) 1f else (1f - exp(-9f * dt)).coerceIn(0.05f, 1f)
            lastFrameT[0] = t

            val w = size.width
            val ch = size.height
            val cx = w * 0.72f
            val cy = ch * 0.50f
            val scale = min(w * 0.44f, ch * 0.90f)
            val watts = if (battery.isCharging) battery.estimatedWatts.coerceIn(0f, 65f) else 0f
            val speed = if (battery.isCharging) (0.8f + watts / 18f) else 0.25f
            val rotRate = if (battery.isCharging) (0.75f + watts / 35f) else 0.30f
            val strokeW = (density * 1.05f).coerceAtLeast(1.1f)
            val waveAge = t - pulseStartTime
            val touchAge = t - touchStartTime
            val palette = if (isHot) DalaWarmSpectrum else DalaSpectrum

            for (i in nodes.indices) {
                val p = nodes[i]
                if (p.ambient) {
                    val ax = (p.bx * 0.5f + 0.5f) * w + sin(t * 0.25f + p.phase) * w * 0.015f
                    val ay = (p.by * 0.5f + 0.5f) * ch + cos(t * 0.20f + p.phase) * ch * 0.025f
                    val col = if (isHot && i % 3 == 0) DalaSaffronSpark else DalaSpectrum[p.colorIndex]
                    drawGlowingSquarePyramid(
                        buf = drawBuf,
                        cx = ax,
                        cy = ay,
                        radius = p.r * scale * 0.85f,
                        rx = p.rx + t * p.sx,
                        ry = p.ry + t * p.sy,
                        rz = p.rz + t * p.sz,
                        color = col,
                        alpha = 0.24f,
                        strokeWidth = strokeW * 0.85f,
                        haloScale = 3.4f,
                    )
                    continue
                }

                val breathe = 1f + 0.022f * sin(t * 1.15f + p.phase)
                val chargePull = if (battery.isCharging) sin(t * speed - p.dist * 7f) * 0.022f else 0f
                var tx = p.bx * (breathe + chargePull)
                var ty = p.by * (breathe + chargePull)
                var boostAlpha = 0f

                if (waveAge in 0f..1.6f) {
                    val waveR = waveAge * 0.65f
                    val diff = abs(p.dist - waveR)
                    if (diff < 0.14f) {
                        val k = (1f - diff / 0.14f) * (1f - waveAge / 1.6f)
                        val dir = atan2(p.by, p.bx)
                        tx += cos(dir) * k * 0.12f
                        ty += sin(dir) * k * 0.12f
                        boostAlpha = k * 0.42f
                    }
                }
                if (touchNx >= 0f && touchAge in 0f..1.4f) {
                    val px = cx + tx * scale
                    val py = cy + ty * scale
                    val dx = px - touchNx * w
                    val dy = py - touchNy * ch
                    val d = hypot(dx, dy) / scale
                    if (d in 0.001f..0.35f) {
                        val f = (1f - d / 0.35f) * (1f - touchAge / 1.4f) * 0.16f
                        tx += (dx / (d * scale)) * f
                        ty += (dy / (d * scale)) * f
                    }
                }

                p.x = lerpFloat(p.x, tx, smoothAlpha)
                p.y = lerpFloat(p.y, ty, smoothAlpha)

                val lit = p.threshold <= max(0.12f, batFrac)
                val alpha = (if (lit) 0.88f else 0.16f) + boostAlpha
                val col = if (isLowBat) {
                    if (i % 4 == 0) DalaSaffronSpark else DalaElectricIris
                } else {
                    palette[p.colorIndex % palette.size]
                }
                val sz = p.r * scale * if (lit) (1f + boostAlpha * 0.45f) else 0.72f
                drawGlowingSquarePyramid(
                    buf = drawBuf,
                    cx = cx + p.x * scale,
                    cy = cy + p.y * scale,
                    radius = sz,
                    rx = p.rx + t * p.sx * rotRate,
                    ry = p.ry + t * p.sy * rotRate,
                    rz = p.rz + t * p.sz * rotRate,
                    color = col,
                    alpha = alpha,
                    strokeWidth = strokeW,
                    haloScale = if (lit) 3.4f else 2.0f,
                )
            }
        }

        // Scoped right-half stardust tap target so left-half taps still reach StandbyScreen HUD/double-tap
        if (animate) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(0.52f)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { offset ->
                                val fullW = size.width / 0.52f
                                touchNx = (fullW * 0.48f + offset.x) / fullW
                                touchNy = offset.y / size.height.coerceAtLeast(1)
                                touchStartTime = animTime.value
                                pulseStartTime = animTime.value
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                        )
                    },
            )
        }

        // Foreground Left Monolithic Column (zero cards, zero borders, pure floating typography)
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val maxTimeDpByWidth = (wVal * 0.46f) / 3.15f
        val timeDp = min(hVal * 0.30f, maxTimeDpByWidth)
        val timeSize = (timeDp / fontScale).sp
        val tailSize = ((timeDp * 0.29f) / fontScale).sp

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.56f)
                .padding(
                    start = (wVal * 0.055f).dp,
                    end = (wVal * 0.025f).dp,
                    top = (hVal * 0.075f).dp,
                    bottom = (hVal * 0.075f).dp,
                ),
        ) {
            // Top-right minimal 24H / SEC controls
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy((wVal * 0.024f).dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DalaGhostButton(
                    label = if (use24HourOverride) "24H" else "12H",
                    active = true,
                    fontSize = (hVal * 0.030f).sp,
                    onClick = {
                        use24HourOverride = !use24HourOverride
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )
                DalaGhostButton(
                    label = "SEC",
                    active = showSecondsOverride,
                    fontSize = (hVal * 0.030f).sp,
                    onClick = {
                        showSecondsOverride = !showSecondsOverride
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )
            }

            // Vertically centered Sculptural Time + Ultra-Light Body Copy
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Text(
                    text = eyebrowText,
                    color = eyebrowColor,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (hVal * 0.030f).sp,
                    letterSpacing = (hVal * 0.030f * 0.025f).sp,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height((hVal * 0.018f).dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        use24HourOverride = !use24HourOverride
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                ) {
                    Text(
                        text = hourStr,
                        color = DalaBoneWhite,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Normal, // Strict Dala weight 400
                            fontSize = timeSize,
                            lineHeight = timeSize * 0.90f,
                            letterSpacing = timeSize * (-0.04f),
                            fontFeatureSettings = "tnum",
                        ),
                        softWrap = false,
                        maxLines = 1,
                    )
                    Text(
                        text = ":",
                        color = DalaElectricIris.copy(
                            alpha = if (!showSecondsOverride || !settings.showSeconds || time.second % 2 == 0) 0.96f else 0.45f,
                        ),
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = timeSize,
                        lineHeight = timeSize * 0.90f,
                        softWrap = false,
                        maxLines = 1,
                    )
                    Text(
                        text = minStr,
                        color = DalaBoneWhite,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Normal,
                            fontSize = timeSize,
                            lineHeight = timeSize * 0.90f,
                            letterSpacing = timeSize * (-0.04f),
                            fontFeatureSettings = "tnum",
                        ),
                        softWrap = false,
                        maxLines = 1,
                    )
                    val tailText = if (showSecondsOverride) secStr else if (!use24HourOverride) amPm else ""
                    if (tailText.isNotEmpty()) {
                        Spacer(modifier = Modifier.width((wVal * 0.012f).dp))
                        Text(
                            text = tailText,
                            color = DalaSilverMist,
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Light,
                                fontSize = tailSize,
                                fontFeatureSettings = "tnum",
                            ),
                            modifier = Modifier.padding(bottom = (timeDp * 0.11f).dp),
                            softWrap = false,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.height((hVal * 0.025f).dp))
                Text(
                    text = bodyText,
                    color = DalaSilverMist,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraLight, // Strict Dala weight 200 body
                    fontSize = (hVal * 0.040f).sp,
                    lineHeight = (hVal * 0.058f).sp,
                    maxLines = 2,
                )
            }
        }
    }
}
