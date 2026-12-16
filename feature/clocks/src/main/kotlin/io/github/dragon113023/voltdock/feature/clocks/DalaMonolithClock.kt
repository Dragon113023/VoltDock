package io.github.dragon113023.voltdock.feature.clocks

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private class MonolithParticle(
    val tOffset: Float,
    val spread: Float,
    val r: Float,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val colorIndex: Int,
    val phase: Float,
    var x: Float,
    var y: Float,
)

/**
 * Dala 03 · 浮字纪元 (Monolith Field)
 *
 * Monumental staggered weight-400 -0.04em numerals (HH top-left, MM bottom-right) floating on
 * pure #000000 void, bridged across the center negative space by a living diagonal river of 84
 * glowing 3D regular square pyramids.
 *
 * Interactive behaviors:
 * - Tap the singular #8052ff pill to morph the pyramid field smoothly between RIVER / HALO / DRIFT
 * - Tap HH or MM to toggle 24H/12H and burst Saffron Spark (#ffb829) glowing pyramids outward
 */
@Composable
fun DalaMonolithClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val animTime = rememberDalaAnimTime(animate)

    var formMode by remember { mutableIntStateOf(0) } // 0: RIVER, 1: HALO, 2: DRIFT
    var use24HourOverride by remember(settings.use24HourFormat) { mutableStateOf(settings.use24HourFormat) }
    var burstStartTime by remember { mutableFloatStateOf(-10f) }
    var burstSide by remember { mutableIntStateOf(0) } // 0: HH top-left, 1: MM bottom-right

    val particles = remember {
        val rng = DalaRng(202603L)
        List(84) { i ->
            MonolithParticle(
                tOffset = i / 84f,
                spread = (rng.nextFloat() - 0.5f) * 2f,
                r = 0.015f + rng.nextFloat() * 0.022f,
                rx = rng.nextFloat() * TWO_PI_F,
                ry = rng.nextFloat() * TWO_PI_F,
                rz = rng.nextFloat() * TWO_PI_F,
                sx = (rng.nextFloat() - 0.5f) * 1.1f,
                sy = (rng.nextFloat() - 0.5f) * 1.2f,
                sz = (rng.nextFloat() - 0.5f) * 0.8f,
                colorIndex = (rng.nextFloat() * DalaSpectrum.size).toInt().coerceIn(0, DalaSpectrum.lastIndex),
                phase = rng.nextFloat() * TWO_PI_F,
                x = 0.5f,
                y = 0.5f,
            )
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

    val eyebrowText = remember(battery, isLowBat, isFull) {
        if (battery.isCharging) {
            if (isFull) {
                "100% · EQUILIBRIUM"
            } else {
                val wText = if (battery.estimatedWatts > 0.2f) " · ${"%.1f".format(battery.estimatedWatts)}W" else ""
                "CHARGING · ${battery.levelPercent}%$wText"
            }
        } else {
            "${if (isLowBat) "LOW BATTERY" else "ON BATTERY"} · ${battery.levelPercent}%"
        }
    }

    val copyText = remember(
        battery,
        isFull,
        isLowBat,
        etaMin,
        settings.showSeconds,
        if (battery.isCharging && settings.showSeconds) secStr else "",
        time.shortMonthEn,
        time.dayOfMonth,
        time.shortWeekdayEn,
        time.dayOfWeekLabel,
    ) {
        buildAnnotatedString {
            if (battery.isCharging) {
                withStyle(SpanStyle(color = DalaBoneWhite)) {
                    append(if (isFull) "Full capacity. " else "$etaMin minutes remaining. ")
                }
                append("${time.shortMonthEn} ${time.dayOfMonth.toString().padStart(2, '0')} · ${time.shortWeekdayEn}")
                if (settings.showSeconds) append(" · ${secStr}s")
            } else {
                withStyle(SpanStyle(color = DalaBoneWhite)) {
                    append("${time.shortMonthEn} ${time.dayOfMonth.toString().padStart(2, '0')} · ${time.dayOfWeekLabel}. ")
                }
                append(if (isLowBat) "Connect power soon." else "StandBy active · ${battery.levelPercent}%.")
            }
        }
    }

    val pillLabel = when (formMode) {
        0 -> "MORPH · RIVER"
        1 -> "MORPH · HALO"
        else -> "MORPH · DRIFT"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DalaVoid),
    ) {
        val hVal = maxHeight.value
        val wVal = maxWidth.value

        // Full-bleed living diagonal river / halo / drift of 84 glowing 3D regular square pyramids
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = animTime.value
            val prevT = lastFrameT[0]
            val dt = if (prevT.isNaN()) 0f else (t - prevT).coerceIn(0f, 0.05f)
            val snapPositions = prevT.isNaN() || !animate
            val smoothAlpha = if (snapPositions) 1f else (1f - exp(-9f * dt)).coerceIn(0.05f, 1f)
            lastFrameT[0] = t

            val w = size.width
            val ch = size.height
            val watts = if (battery.isCharging) battery.estimatedWatts.coerceIn(0f, 65f) else 0f
            val flowSpeed = if (battery.isCharging) (0.045f + watts * 0.0038f) else 0.009f
            val rotRate = if (battery.isCharging) (0.85f + watts / 32f) else 0.32f
            val strokeW = (density * 1.0f).coerceAtLeast(1.05f)
            val burstAge = t - burstStartTime
            val palette = if (isHot) DalaWarmSpectrum else DalaSpectrum

            for (i in particles.indices) {
                val p = particles[i]
                val u = (p.tOffset + t * flowSpeed) % 1f
                var tx: Float
                var ty: Float
                when (formMode) {
                    0 -> {
                        // Diagonal river cleanly bridging center void between HH and MM
                        val diagX = lerpFloat(0.32f, 0.68f, u)
                        val diagY = lerpFloat(0.76f, 0.24f, u)
                        val bend = sin(u * PI.toFloat() * 3.5f - t * 1.6f) * 0.026f
                        val spreadWidth = (0.04f + sin(u * PI.toFloat()) * 0.12f) * p.spread
                        tx = diagX + spreadWidth * 0.65f
                        ty = diagY + bend + spreadWidth * 0.72f
                    }
                    1 -> {
                        // Central elliptical halo crown
                        val a = u * TWO_PI_F
                        val rx = 0.28f + p.spread * 0.045f
                        val ry = 0.34f + p.spread * 0.055f
                        tx = 0.50f + cos(a) * rx
                        ty = 0.50f + sin(a) * ry
                    }
                    else -> {
                        // Tranquil scattered void starfield (golden-ratio distribution)
                        tx = (0.08f + ((i * 0.6180339f) % 1f) * 0.84f) + sin(t * 0.35f + p.phase) * 0.025f
                        ty = (0.08f + ((i * 0.381966f + 0.17f) % 1f) * 0.84f) + cos(t * 0.30f + p.phase) * 0.030f
                    }
                }

                var burstBoost = 0f
                if (burstAge in 0f..1.0f) {
                    val bx = if (burstSide == 0) 0.22f else 0.78f
                    val by = if (burstSide == 0) 0.28f else 0.72f
                    val dx = tx - bx
                    val dy = ty - by
                    val d = hypot(dx, dy)
                    if (d in 0.001f..0.42f) {
                        val k = (1f - d / 0.42f) * (1f - burstAge)
                        tx += (dx / d) * k * 0.09f
                        ty += (dy / d) * k * 0.09f
                        burstBoost = k
                    }
                }

                p.x = lerpFloat(p.x, tx, smoothAlpha)
                p.y = lerpFloat(p.y, ty, smoothAlpha)

                val lit = if (formMode == 0) {
                    u <= max(0.08f, batFrac)
                } else {
                    p.tOffset <= max(0.12f, batFrac)
                }
                val baseCol = palette[p.colorIndex % palette.size]
                val col = when {
                    burstBoost > 0.25f -> DalaSaffronSpark
                    isLowBat && i % 3 == 0 -> DalaSaffronSpark
                    else -> baseCol
                }
                val alpha = (if (lit) 0.88f else 0.16f) + burstBoost * 0.40f
                val sz = p.r * ch * if (lit) (1f + burstBoost * 0.45f) else 0.72f
                drawGlowingSquarePyramid(
                    buf = drawBuf,
                    cx = p.x * w,
                    cy = p.y * ch,
                    radius = sz,
                    rx = p.rx + t * p.sx * rotRate,
                    ry = p.ry + t * p.sy * rotRate,
                    rz = p.rz + t * p.sz * rotRate,
                    color = col,
                    alpha = alpha,
                    strokeWidth = strokeW,
                    haloScale = if (lit) 3.6f else 2.0f,
                )
            }
        }

        val numSize = (hVal * 0.44f).sp
        val padX = (wVal * 0.055f).dp
        val padY = (hVal * 0.06f).dp

        // Top-Left Monumental Hour Numeral (weight 400, -0.04em tracking)
        Text(
            text = hourStr,
            color = DalaBoneWhite,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = numSize,
            lineHeight = numSize * 0.86f,
            letterSpacing = numSize * (-0.04f),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = padX, top = padY)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    use24HourOverride = !use24HourOverride
                    burstSide = 0
                    burstStartTime = animTime.value
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
        )

        // Bottom-Right Monumental Minute Numeral (weight 400, -0.04em tracking)
        Text(
            text = minStr,
            color = DalaBoneWhite,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = numSize,
            lineHeight = numSize * 0.86f,
            letterSpacing = numSize * (-0.04f),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = padX, bottom = padY)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    use24HourOverride = !use24HourOverride
                    burstSide = 1
                    burstStartTime = animTime.value
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
        )

        // Top-Right Airy Editorial Telemetry Block
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxWidth(0.42f)
                .padding(end = padX, top = (hVal * 0.075f).dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy((hVal * 0.020f).dp),
        ) {
            Text(
                text = eyebrowText,
                color = DalaSaffronSpark,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = (hVal * 0.029f).sp,
                letterSpacing = (hVal * 0.029f * 0.025f).sp,
                textAlign = TextAlign.End,
                maxLines = 1,
            )
            Text(
                text = copyText,
                color = DalaSilverMist,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraLight, // Strict Dala weight 200
                fontSize = (hVal * 0.038f).sp,
                lineHeight = (hVal * 0.054f).sp,
                textAlign = TextAlign.End,
                maxLines = 2,
            )
        }

        // Bottom-Left Singular Electric Iris Morph Pill + Carousel Dots
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = padX, bottom = (hVal * 0.075f).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((wVal * 0.026f).dp),
        ) {
            DalaVioletPill(
                label = pillLabel,
                fontSize = (hVal * 0.027f).sp,
                horizontalPadding = (wVal * 0.026f).dp.coerceAtLeast(10.dp),
                verticalPadding = (hVal * 0.022f).dp.coerceAtLeast(5.dp),
                onClick = {
                    formMode = (formMode + 1) % 3
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
            )
            DalaCarouselDots(
                count = 3,
                activeIndex = formMode,
                dotSize = (hVal * 0.019f).dp.coerceAtLeast(4.dp),
                onSelect = { idx ->
                    formMode = idx
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
            )
        }
    }
}
