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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val ORBITAL_MODES = listOf("ORBIT", "VORTEX", "ARC")

private class OrbitalNode(
    val index: Int,
    var x: Float,
    var y: Float,
    val colorIndex: Int,
    val rx: Float,
    val ry: Float,
    val sx: Float,
    val sy: Float,
)

private class OrbitalSpark(
    val angle: Float,
    val phaseOffset: Float,
    val colorIndex: Int,
    val speed: Float,
    val rx: Float,
    val ry: Float,
)

private class OrbitalAmbient(
    val nx: Float,
    val ny: Float,
    val r: Float,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val colorIndex: Int,
)

/**
 * Dala 02 · 轨道日晷 (Orbital Chrono)
 *
 * Reversed zigzag split:
 * - Left 48%: zero circular bezels or borders — built purely from 60 tumbling glowing 3D regular square
 *   pyramids, faceted glowing hour/minute needle hands, a violet jewel center pyramid, and an orbiting
 *   Saffron Spark second pyramid (+ 14 inward-streaming charging pyramids while plugged in).
 * - Right 52%: ORBIT / VORTEX / ARC formation switchers, weight-400 -0.04em time, weight-200
 *   ultra-light telemetry, singular #8052ff pill CTA cycling ORBIT / VORTEX / ARC, and matching dots.
 */
@Composable
fun DalaOrbitalClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val animTime = rememberDalaAnimTime(animate)

    var geomMode by remember { mutableIntStateOf(0) } // 0: ORBIT, 1: VORTEX, 2: ARC
    var use24HourOverride by remember(settings.use24HourFormat) { mutableStateOf(settings.use24HourFormat) }
    var chimeStartTime by remember { mutableFloatStateOf(-10f) }

    val ringNodes = remember {
        val rng = DalaRng(202602L)
        List(60) { i ->
            OrbitalNode(
                index = i,
                x = 0f,
                y = 0f,
                colorIndex = i % DalaSpectrum.size,
                rx = rng.nextFloat() * TWO_PI_F,
                ry = rng.nextFloat() * TWO_PI_F,
                sx = 0.35f + rng.nextFloat() * 0.5f,
                sy = 0.40f + rng.nextFloat() * 0.6f,
            )
        }
    }
    val sparks = remember {
        val rng = DalaRng(202692L)
        List(14) {
            OrbitalSpark(
                angle = rng.nextFloat() * TWO_PI_F,
                phaseOffset = 0.45f + rng.nextFloat() * 0.55f,
                colorIndex = (rng.nextFloat() * DalaSpectrum.size).toInt().coerceIn(0, DalaSpectrum.lastIndex),
                speed = 0.25f + rng.nextFloat() * 0.4f,
                rx = rng.nextFloat() * TWO_PI_F,
                ry = rng.nextFloat() * TWO_PI_F,
            )
        }
    }
    val ambients = remember {
        val rng = DalaRng(202792L)
        List(16) {
            OrbitalAmbient(
                nx = rng.nextFloat(),
                ny = rng.nextFloat(),
                r = 0.011f + rng.nextFloat() * 0.012f,
                rx = rng.nextFloat() * TWO_PI_F,
                ry = rng.nextFloat() * TWO_PI_F,
                rz = rng.nextFloat() * TWO_PI_F,
                colorIndex = (rng.nextFloat() * DalaSpectrum.size).toInt().coerceIn(0, DalaSpectrum.lastIndex),
            )
        }
    }
    val drawBuf = remember { PyramidDrawBuffer() }
    val needlePath = remember { Path() }
    // [0]=lastT, [1]=lastW, [2]=lastH
    val frameTracker = remember { floatArrayOf(Float.NaN, 0f, 0f) }

    val batFrac = (battery.levelPercent.coerceIn(0, 100)) / 100f
    val isLowBat = !battery.isCharging && battery.levelPercent <= 20
    val isHot = battery.temperatureCelsius >= 38f
    val isFull = battery.isCharging && battery.levelPercent >= 99
    val etaMin = dalaEstimateEtaMinutes(battery)

    val hourStr = (if (use24HourOverride) time.hour24 else time.hour12).toString().padStart(2, '0')
    val minStr = time.minute.toString().padStart(2, '0')
    val mainTimeText = "$hourStr:$minStr"

    val latestTime by rememberUpdatedState(time)

    val eyebrowText = remember(
        battery.isCharging,
        battery.estimatedWatts,
        time.shortWeekdayEn,
        time.dayOfMonth,
        time.shortMonthEn,
    ) {
        val wLabel = if (battery.isCharging) {
            if (battery.estimatedWatts > 0.2f) "${"%.1f".format(battery.estimatedWatts)}W" else "CHARGING"
        } else {
            "BATTERY"
        }
        "${time.shortWeekdayEn} ${time.dayOfMonth.toString().padStart(2, '0')} ${time.shortMonthEn} · $wLabel"
    }

    val subText = remember(battery, isFull, isLowBat, etaMin) {
        buildAnnotatedString {
            if (battery.isCharging) {
                withStyle(SpanStyle(color = DalaBoneWhite)) { append("${battery.levelPercent}% charged") }
                append(if (isFull) " · Equilibrium reached" else " · $etaMin min to full")
                append(" · ${"%.1f".format(battery.temperatureCelsius)}°C")
            } else {
                withStyle(SpanStyle(color = DalaBoneWhite)) { append("${battery.levelPercent}% remaining") }
                append(if (isLowBat) " · Low power alert" else " · Cell ${"%.1f".format(battery.temperatureCelsius)}°C")
            }
        }
    }

    val modePillLabel = "MODE · ${ORBITAL_MODES[geomMode]}"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DalaVoid),
    ) {
        val hVal = maxHeight.value
        val wVal = maxWidth.value

        // Left-anchored procedural 3D Square Pyramid Orbital Dial Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = animTime.value
            val w = size.width
            val ch = size.height
            val prevT = frameTracker[0]
            val dt = if (prevT.isNaN()) 0f else (t - prevT).coerceIn(0f, 0.05f)
            val sizeChanged = frameTracker[1] != w || frameTracker[2] != ch
            val snapPositions = prevT.isNaN() || !animate || sizeChanged
            val smoothAlpha = if (snapPositions) 1f else (1f - exp(-10f * dt)).coerceIn(0.06f, 1f)
            frameTracker[0] = t
            frameTracker[1] = w
            frameTracker[2] = ch

            val snapTime = latestTime
            val secFloat = snapTime.second + snapTime.millisInSecond / 1000f
            val minFloat = snapTime.minute + secFloat / 60f
            val hrFloat = (snapTime.hour24 % 12) + minFloat / 60f
            val dayFrac = (snapTime.hour24 * 3600f + snapTime.minute * 60f + secFloat) / 86400f

            val cx = w * 0.26f
            val cy = ch * 0.50f
            val dialR = min(w * 0.21f, ch * 0.39f)
            val strokeW = (density * 1.0f).coerceAtLeast(1.05f)
            val chimeAge = t - chimeStartTime

            // 1. Ambient drifting void pyramids
            for (i in ambients.indices) {
                val a = ambients[i]
                val px = a.nx * w + sin(dayFrac * TWO_PI_F + i) * w * 0.014f
                val py = a.ny * ch + cos(t * 0.25f + i) * ch * 0.018f
                drawGlowingSquarePyramid(
                    buf = drawBuf,
                    cx = px,
                    cy = py,
                    radius = a.r * ch,
                    rx = a.rx + t * 0.25f,
                    ry = a.ry + t * 0.30f,
                    rz = a.rz,
                    color = DalaSpectrum[a.colorIndex],
                    alpha = 0.20f,
                    strokeWidth = strokeW * 0.8f,
                    haloScale = 3.4f,
                )
            }

            // 2. Inward-streaming charging pyramids when plugged in
            if (battery.isCharging) {
                val spMult = 0.4f + battery.estimatedWatts.coerceIn(0f, 65f) / 22f
                for (i in sparks.indices) {
                    val sp = sparks[i]
                    val prog = (t * sp.speed * spMult + sp.phaseOffset) % 1f
                    val dist = lerpFloat(dialR * 1.46f, dialR * 0.96f, prog)
                    val px = cx + cos(sp.angle) * dist
                    val py = cy + sin(sp.angle) * dist
                    val fade = sin(prog * PI.toFloat())
                    drawGlowingSquarePyramid(
                        buf = drawBuf,
                        cx = px,
                        cy = py,
                        radius = dialR * 0.056f * (1f - prog * 0.35f),
                        rx = sp.rx + t * 1.6f,
                        ry = sp.ry + t * 1.2f,
                        rz = sp.angle,
                        color = DalaSpectrum[sp.colorIndex],
                        alpha = fade * 0.78f,
                        strokeWidth = strokeW * 0.85f,
                        haloScale = 3.6f,
                    )
                }
            }

            // 3. 60 tumbling 3D square pyramids morphing between Orbit / Vortex / Arc
            val litCount = (batFrac * 60f).roundToInt()
            for (i in ringNodes.indices) {
                val item = ringNodes[i]
                val frac = i / 60f
                val tx: Float
                val ty: Float
                val rotZ: Float
                when (geomMode) {
                    0 -> {
                        val a = frac * TWO_PI_F - HALF_PI_F
                        tx = cx + cos(a) * dialR
                        ty = cy + sin(a) * dialR
                        rotZ = a + HALF_PI_F
                    }
                    1 -> {
                        val a = frac * (PI.toFloat() * 3.4f) - HALF_PI_F + t * 0.08f
                        val rr = lerpFloat(dialR * 0.36f, dialR * 1.08f, frac)
                        tx = cx + cos(a) * rr
                        ty = cy + sin(a) * rr
                        rotZ = a + HALF_PI_F
                    }
                    else -> {
                        val a = lerpFloat(-PI.toFloat() * 1.25f, PI.toFloat() * 0.25f, frac)
                        tx = cx + cos(a) * (dialR * 1.04f)
                        ty = cy + sin(a) * (dialR * 1.04f)
                        rotZ = a + HALF_PI_F
                    }
                }

                if (snapPositions || (item.x == 0f && item.y == 0f)) {
                    item.x = tx
                    item.y = ty
                } else {
                    item.x = lerpFloat(item.x, tx, smoothAlpha)
                    item.y = lerpFloat(item.y, ty, smoothAlpha)
                }

                var chimeFlip = 0f
                if (chimeAge in 0f..1.5f) {
                    val lag = chimeAge - frac * 0.7f
                    if (lag in 0f..0.5f) chimeFlip = sin((lag / 0.5f) * PI.toFloat()) * PI.toFloat()
                }

                val isMajor = i % 5 == 0
                val isLit = i < litCount
                val col = when {
                    isHot && i % 2 == 0 -> DalaSaffronSpark
                    else -> DalaSpectrum[item.colorIndex]
                }
                val sz = dialR * if (isMajor) 0.095f else 0.056f
                val alpha = if (isLit) (if (isMajor) 0.96f else 0.78f) else (if (isMajor) 0.24f else 0.12f)
                drawGlowingSquarePyramid(
                    buf = drawBuf,
                    cx = item.x,
                    cy = item.y,
                    radius = sz,
                    rx = item.rx + t * item.sx + chimeFlip,
                    ry = item.ry + t * item.sy,
                    rz = rotZ,
                    color = col,
                    alpha = alpha,
                    strokeWidth = if (isMajor) strokeW * 1.15f else strokeW * 0.9f,
                    haloScale = if (isMajor) 3.6f else 3.0f,
                )
            }

            // 4. Faceted crystalline hour & minute needle hands + center jewel pyramid + orbiting amber second pyramid
            val hAng = (hrFloat / 12f) * TWO_PI_F - HALF_PI_F
            val mAng = (minFloat / 60f) * TWO_PI_F - HALF_PI_F
            val sAng = (secFloat / 60f) * TWO_PI_F - HALF_PI_F

            drawDalaFacetedNeedle(
                buf = drawBuf,
                path = needlePath,
                cx = cx,
                cy = cy,
                angleRad = hAng,
                length = dialR * 0.52f,
                halfWidth = dialR * 0.072f,
                color = DalaElectricIris,
                strokeWidth = strokeW * 1.35f,
            )
            drawDalaFacetedNeedle(
                buf = drawBuf,
                path = needlePath,
                cx = cx,
                cy = cy,
                angleRad = mAng,
                length = dialR * 0.76f,
                halfWidth = dialR * 0.048f,
                color = DalaBoneWhite,
                strokeWidth = strokeW * 1.15f,
            )

            // Center violet jewel pyramid
            drawGlowingSquarePyramid(
                buf = drawBuf,
                cx = cx,
                cy = cy,
                radius = dialR * 0.078f,
                rx = t * 0.9f,
                ry = t * 1.2f,
                rz = 0f,
                color = DalaElectricIris,
                alpha = 0.92f,
                strokeWidth = strokeW,
                haloScale = 3.8f,
            )

            // Orbiting Saffron Spark second pyramid (when seconds enabled)
            if (settings.showSeconds) {
                val sx = cx + cos(sAng) * (dialR * 0.84f)
                val sy = cy + sin(sAng) * (dialR * 0.84f)
                drawGlowingSquarePyramid(
                    buf = drawBuf,
                    cx = sx,
                    cy = sy,
                    radius = dialR * 0.095f,
                    rx = t * 1.8f,
                    ry = t * 2.3f,
                    rz = sAng,
                    color = DalaSaffronSpark,
                    alpha = 0.98f,
                    strokeWidth = strokeW * 1.2f,
                    haloScale = 4.2f,
                )
            }
        }

        // Scoped left-half dial tap target so right-half taps reach StandbyScreen HUD/double-tap
        if (animate) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(0.48f)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                chimeStartTime = animTime.value
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                        )
                    },
            )
        }

        // Right Monolithic Column (floating on pure black void)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.50f)
                .padding(
                    start = (wVal * 0.02f).dp,
                    end = (wVal * 0.055f).dp,
                    top = (hVal * 0.075f).dp,
                    bottom = (hVal * 0.075f).dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: ORBIT / VORTEX / ARC formation switchers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy((wVal * 0.020f).dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ORBITAL_MODES.forEachIndexed { idx, label ->
                        DalaGhostButton(
                            label = label,
                            active = geomMode == idx,
                            fontSize = (hVal * 0.028f).sp,
                            onClick = {
                                geomMode = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                        )
                    }
                }
            }

            // Center Sculptural Time + Ultra-Light Telemetry
            Column {
                Text(
                    text = eyebrowText,
                    color = DalaSaffronSpark,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (hVal * 0.030f).sp,
                    letterSpacing = (hVal * 0.030f * 0.025f).sp,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height((hVal * 0.016f).dp))

                val numSize = (hVal * 0.30f).sp
                Text(
                    text = mainTimeText,
                    color = DalaBoneWhite,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal, // Strict Dala weight 400
                    fontSize = numSize,
                    lineHeight = numSize * 0.90f,
                    letterSpacing = numSize * (-0.04f),
                    maxLines = 1,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        use24HourOverride = !use24HourOverride
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )
                Spacer(modifier = Modifier.height((hVal * 0.022f).dp))
                Text(
                    text = subText,
                    color = DalaSilverMist,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraLight, // Strict Dala weight 200
                    fontSize = (hVal * 0.039f).sp,
                    lineHeight = (hVal * 0.056f).sp,
                    maxLines = 2,
                )
            }

            // Bottom: Singular Electric Iris Formation Pill (cycles ORBIT / VORTEX / ARC) + 3 Dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DalaVioletPill(
                    label = modePillLabel,
                    fontSize = (hVal * 0.028f).sp,
                    horizontalPadding = (wVal * 0.026f).dp.coerceAtLeast(10.dp),
                    verticalPadding = (hVal * 0.022f).dp.coerceAtLeast(5.dp),
                    onClick = {
                        geomMode = (geomMode + 1) % ORBITAL_MODES.size
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )
                DalaCarouselDots(
                    count = ORBITAL_MODES.size,
                    activeIndex = geomMode,
                    dotSize = (hVal * 0.019f).dp.coerceAtLeast(4.dp),
                    onSelect = { idx ->
                        geomMode = idx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                )
            }
        }
    }
}
