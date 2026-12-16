package io.github.dragon113023.voltdock.feature.clocks

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val NothingWhite = Color(0xFFF5F6F8)
private val NothingSignalRed = Color(0xFFE5252A)
private val NothingCardBg = Color(0xFF17191E)
private val NothingCardBorder = Color(0xFF282B33)
private val NothingDivider = Color(0xFF24272F)
private val NothingDimDot = Color(0xFF23262E)
private val NothingCardShape = RoundedCornerShape(22.dp)

/**
 * Industrial minimalist dot-matrix dual-column clock inspired by Nothing OS & Teenage Engineering.
 *
 * Features crisp circular dot-matrix typography, a pulsing signal-red colon & seconds indicator,
 * and a live animated dotted charging ring with traveling current wave.
 */
@Composable
fun NothingDotMatrixClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val hourValue = if (settings.use24HourFormat) time.hour24 else time.hour12
    val hourStr = hourValue.toString().padStart(2, '0')
    val minStr = time.minute.toString().padStart(2, '0')

    // Lifecycle-aware draw-phase animation clock (0 recompositions/frame; 0.6f matches calm static preview)
    val needsAnim = animate && (settings.showSeconds || battery.isCharging)
    val animSeconds = rememberClockAnimSeconds(animate = needsAnim, initialSeconds = 0.6f)
    val boltPath = remember { Path() }

    val dateLine1 = if (settings.showDate) time.shortWeekdayEn else "VOLT"
    val dateLine2 = remember(settings.showDate, time.dayOfMonth, time.shortMonthEn) {
        if (settings.showDate) "${time.dayOfMonth.toString().padStart(2, '0')} ${time.shortMonthEn}" else "DOCK"
    }
    val batLine1 = remember(battery.levelPercent) { "${battery.levelPercent}%" }
    val batLine2 = remember(battery.isCharging, battery.estimatedWatts, battery.temperatureCelsius) {
        when {
            battery.isCharging && battery.estimatedWatts > 0.5f -> "${"%.0f".format(battery.estimatedWatts)}W"
            battery.isCharging -> "CHG"
            battery.temperatureCelsius > 0f -> "${"%.0f".format(battery.temperatureCelsius)}C"
            else -> "BAT"
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Column (64%): Massive Pure-White Circular Dot-Matrix Time + Signal-Red Accents
        Box(
            modifier = Modifier
                .weight(0.64f)
                .fillMaxHeight()
                .padding(end = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val redAlpha = if (settings.showSeconds) {
                    val p = animSeconds.value % 2f
                    val u = if (p <= 1f) p else 2f - p
                    0.38f + 0.62f * FastOutSlowInEasing.transform(u)
                } else {
                    0.92f
                }
                drawNothingTimeMatrix(
                    hourStr = hourStr,
                    minStr = minStr,
                    redAlpha = redAlpha,
                    showSecondDot = settings.showSeconds,
                    secondProgress = time.second / 60f,
                )
            }
        }

        // Razor-thin vertical hairline divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight(0.86f)
                .background(NothingDivider),
        )

        Spacer(modifier = Modifier.width(18.dp))

        // Right Column (36%): Stacked Industrial Micro-Widget Modules
        Column(
            modifier = Modifier
                .weight(0.36f)
                .fillMaxHeight(0.90f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Module: Dot-Matrix Date Card (never reads animSeconds -> 0fps idle)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(NothingCardShape)
                    .background(NothingCardBg)
                    .border(1.dp, NothingCardBorder, NothingCardShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCenteredDotMatrixLines(
                        line1 = dateLine1,
                        line2 = dateLine2,
                        color = NothingWhite,
                    )
                }
            }

            // Bottom Module: Dotted Charging Ring + Telemetry Card (reads animSeconds ONLY while charging)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(NothingCardShape)
                    .background(NothingCardBg)
                    .border(1.dp, NothingCardBorder, NothingCardShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val wavePhase: Float
                    val redPulse: Float
                    if (battery.isCharging) {
                        val t = animSeconds.value
                        wavePhase = (t / 2.4f) % 1f
                        val p = t % 2f
                        val u = if (p <= 1f) p else 2f - p
                        redPulse = 0.38f + 0.62f * FastOutSlowInEasing.transform(u)
                    } else {
                        wavePhase = 0.25f
                        redPulse = 0.90f
                    }
                    drawNothingBatteryModule(
                        battery = battery,
                        line1 = batLine1,
                        line2 = batLine2,
                        boltPath = boltPath,
                        wavePhase = wavePhase,
                        redPulse = redPulse,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawNothingTimeMatrix(
    hourStr: String,
    minStr: String,
    redAlpha: Float,
    showSecondDot: Boolean,
    secondProgress: Float,
) {
    // 4 digits (5 cols each) + colon (2 cols) + gaps + trailing red dot
    val totalCols = 27.6f
    val cell = minOf(size.width / totalCols, size.height / 7.8f)
    val dotRadius = cell * 0.40f
    val contentW = 26.8f * cell
    val startX = ((size.width - contentW) / 2f).coerceAtLeast(cell * 0.5f)
    val startY = ((size.height - 7f * cell) / 2f).coerceAtLeast(cell * 0.5f)

    var cursorX = startX
    for (slot in 0 until 5) {
        if (slot == 2) {
            val cx = cursorX + cell * 0.85f
            val haloColor = NothingSignalRed.copy(alpha = 0.25f * redAlpha)
            val coreColor = NothingSignalRed.copy(alpha = 0.45f + 0.55f * redAlpha)
            for (rowIdx in 2..4 step 2) {
                val cy = startY + (rowIdx + 0.5f) * cell
                drawCircle(color = haloColor, radius = dotRadius * 1.55f, center = Offset(cx, cy))
                drawCircle(color = coreColor, radius = dotRadius * 1.04f, center = Offset(cx, cy))
            }
            cursorX += 2.3f * cell
        } else {
            val ch = when (slot) {
                0 -> hourStr[0]
                1 -> hourStr[1]
                3 -> minStr[0]
                else -> minStr[1]
            }
            val matrix = MatrixGlyphs.glyphFor(ch)
            for (r in matrix.indices) {
                val row = matrix[r]
                for (c in row.indices) {
                    if (row[c] == '#') {
                        val cx = cursorX + (c + 0.5f) * cell
                        val cy = startY + (r + 0.5f) * cell
                        drawCircle(
                            color = NothingWhite,
                            radius = dotRadius,
                            center = Offset(cx, cy),
                        )
                    }
                }
            }
            cursorX += 5.9f * cell
        }
    }

    // Signature trailing red status dot at bottom-right of time numerals
    if (showSecondDot) {
        val secDotCenter = Offset(
            x = cursorX + cell * 0.35f,
            y = startY + 6.5f * cell,
        )
        drawCircle(
            color = NothingSignalRed.copy(alpha = 0.22f * redAlpha),
            radius = dotRadius * 1.7f,
            center = secDotCenter,
        )
        drawCircle(
            color = NothingSignalRed.copy(alpha = 0.5f + 0.5f * redAlpha),
            radius = dotRadius * 1.02f,
            center = secDotCenter,
        )

        // Minimal micro progress track along the very bottom of the left panel
        val trackDots = 20
        val filledTrack = (secondProgress * trackDots).toInt().coerceIn(0, trackDots)
        val trackY = (startY + 7.9f * cell).coerceAtMost(size.height - 6.dp.toPx())
        val trackW = contentW * 0.62f
        val trackStartX = (size.width - trackW) / 2f
        val trackStep = trackW / (trackDots - 1)
        val trackDotR = minOf(1.6.dp.toPx(), cell * 0.22f).coerceAtLeast(1f)
        val trackLitColor = NothingSignalRed.copy(alpha = 0.78f)
        for (i in 0 until trackDots) {
            drawCircle(
                color = if (i <= filledTrack) trackLitColor else NothingDimDot,
                radius = trackDotR,
                center = Offset(trackStartX + i * trackStep, trackY),
            )
        }
    }
}

private fun DrawScope.drawCenteredDotMatrixLines(
    line1: String,
    line2: String,
    color: Color,
) {
    val maxCols = maxOf(measureCols(line1), measureCols(line2)).coerceAtLeast(10f)
    val dotPitch = minOf(size.width / (maxCols + 1f), size.height / 16.5f)
    val r = dotPitch * 0.38f
    val totalH = 15.8f * dotPitch
    val topY = (size.height - totalH) / 2f

    drawDotMatrixStringCentered(line1, topY, dotPitch, r, color)
    drawDotMatrixStringCentered(line2, topY + 8.8f * dotPitch, dotPitch, r, color)
}

private fun DrawScope.drawNothingBatteryModule(
    battery: BatteryStatus,
    line1: String,
    line2: String,
    boltPath: Path,
    wavePhase: Float,
    redPulse: Float,
) {
    val ringDiameter = minOf(size.height * 0.86f, size.width * 0.44f)
    val ringRadius = ringDiameter / 2f
    val ringCenter = Offset(ringRadius + 4.dp.toPx(), size.height / 2f)

    // 24 precision dots forming the circular charging ring
    val totalDots = 24
    val activeDots = ((battery.levelPercent.coerceIn(0, 100) / 100f) * totalDots)
        .toInt()
        .coerceIn(if (battery.levelPercent > 0) 1 else 0, totalDots)
    val ringDotRadius = (ringRadius * 0.085f).coerceIn(1.2.dp.toPx(), 3.2.dp.toPx())

    for (i in 0 until totalDots) {
        val angleRad = ((i * (360f / totalDots)) - 90f) * (PI / 180.0)
        val dx = ringCenter.x + (cos(angleRad) * (ringRadius - ringDotRadius * 1.4f)).toFloat()
        val dy = ringCenter.y + (sin(angleRad) * (ringRadius - ringDotRadius * 1.4f)).toFloat()

        val isFilled = i < activeDots
        val dotColor = when {
            isFilled && battery.isCharging -> {
                // Traveling current wave along active dots
                val waveIndex = wavePhase * activeDots
                val dist = abs(i - waveIndex)
                val highlight = (1f - (dist / 3.2f)).coerceIn(0f, 1f)
                if (i == activeDots - 1 || highlight > 0.55f) {
                    NothingSignalRed.copy(alpha = 0.65f + 0.35f * highlight)
                } else {
                    NothingWhite.copy(alpha = 0.78f + 0.22f * highlight)
                }
            }
            isFilled -> NothingWhite
            else -> NothingDimDot
        }

        drawCircle(
            color = dotColor,
            radius = if (isFilled) ringDotRadius else ringDotRadius * 0.82f,
            center = Offset(dx, dy),
        )
    }

    // Center crimson lightning bolt vector icon (reuses boltPath via rewind -> 0 allocations)
    val boltScale = ringRadius * 0.48f
    boltPath.rewind()
    boltPath.moveTo(ringCenter.x + boltScale * 0.14f, ringCenter.y - boltScale)
    boltPath.lineTo(ringCenter.x - boltScale * 0.52f, ringCenter.y + boltScale * 0.10f)
    boltPath.lineTo(ringCenter.x - boltScale * 0.04f, ringCenter.y + boltScale * 0.10f)
    boltPath.lineTo(ringCenter.x - boltScale * 0.18f, ringCenter.y + boltScale)
    boltPath.lineTo(ringCenter.x + boltScale * 0.52f, ringCenter.y - boltScale * 0.12f)
    boltPath.lineTo(ringCenter.x + boltScale * 0.04f, ringCenter.y - boltScale * 0.12f)
    boltPath.close()
    drawPath(
        path = boltPath,
        color = if (battery.isCharging) {
            NothingSignalRed.copy(alpha = 0.65f + 0.35f * redPulse)
        } else {
            Color(0xFF6B7280)
        },
    )

    // Right side of card: Dot-Matrix "84%" and "45W" / "32C"
    val textGap = minOf(14.dp.toPx(), size.width * 0.06f)
    val textLeft = ringCenter.x + ringRadius + textGap
    val availW = (size.width - textLeft).coerceAtLeast(24f)

    val maxCols = maxOf(measureCols(line1), measureCols(line2)).coerceAtLeast(16f)
    val dotPitch = minOf(availW / maxCols, size.height / 17f)
    val dotR = dotPitch * 0.37f
    val blockH = 15.8f * dotPitch
    val topY = (size.height - blockH) / 2f

    drawDotMatrixStringAt(line1, Offset(textLeft, topY), dotPitch, dotR, NothingWhite)
    drawDotMatrixStringAt(
        line2,
        Offset(textLeft, topY + 8.8f * dotPitch),
        dotPitch,
        dotR,
        if (battery.isCharging) NothingWhite.copy(alpha = 0.88f) else Color(0xFF8C94A4),
    )
}

private fun measureCols(text: String): Float {
    var cols = 0f
    text.forEachIndexed { idx, ch ->
        cols += MatrixGlyphs.glyphFor(ch).first().length
        if (idx < text.lastIndex) cols += 1.2f
    }
    return cols
}

private fun DrawScope.drawDotMatrixStringCentered(
    text: String,
    topY: Float,
    pitch: Float,
    radius: Float,
    color: Color,
) {
    val w = measureCols(text) * pitch
    val startX = ((size.width - w) / 2f).coerceAtLeast(0f)
    drawDotMatrixStringAt(text, Offset(startX, topY), pitch, radius, color)
}

private fun DrawScope.drawDotMatrixStringAt(
    text: String,
    topLeft: Offset,
    pitch: Float,
    radius: Float,
    color: Color,
) {
    var cursorX = topLeft.x
    text.forEach { ch ->
        val glyph = MatrixGlyphs.glyphFor(ch)
        val cols = glyph.first().length
        for (r in glyph.indices) {
            val line = glyph[r]
            for (c in line.indices) {
                if (line[c] == '#') {
                    drawCircle(
                        color = color,
                        radius = radius,
                        center = Offset(
                            cursorX + (c + 0.5f) * pitch,
                            topLeft.y + (r + 0.5f) * pitch,
                        ),
                    )
                }
            }
        }
        cursorX += (cols + 1.2f) * pitch
    }
}
