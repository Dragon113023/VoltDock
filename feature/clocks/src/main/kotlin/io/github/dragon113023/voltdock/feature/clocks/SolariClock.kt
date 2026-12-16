package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * 11 · SOLARI (机械滚筒)
 * MoMA Cifra 3 / Braun inspired 3D curved rotating cylindrical mechanical digit drums
 * with authentic cosine vertical foreshortening, mechanical carry-roll easing, and a 5th
 * continuously rolling vermilion seconds drum. Supports Matte Obsidian / Museum Chalk finishes.
 */
@Composable
fun SolariClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val media = rememberAtelierMedia(animate)
    var creamMode by remember { mutableStateOf(false) }
    val cmBlend by animateFloatAsState(
        targetValue = if (creamMode) 1f else 0f,
        animationSpec = tween(420),
        label = "solariCream",
    )

    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)
    val digitPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val drumClipPath = remember { Path() }

    val cShellA = lerpColorRgb(Color(0xFF16171B), Color(0xFFF0EEE7), cmBlend)
    val cShellB = lerpColorRgb(Color(0xFF0B0C0F), Color(0xFFE0DDD5), cmBlend)
    val cInk = lerpColorRgb(Color(0xFFF4F2EC), Color(0xFF141518), cmBlend)
    val cDrumTop = lerpColorRgb(Color(0xFF0A0B0E), Color(0xFFC6C3BC), cmBlend)
    val cDrumMid = lerpColorRgb(Color(0xFF191B20), Color(0xFFF4F2EC), cmBlend)
    val cDrumHi = lerpColorRgb(Color(0xFF26282E), Color(0xFFFEFDF9), cmBlend)
    val cDrumBot = lerpColorRgb(Color(0xFF090A0D), Color(0xFFBEBBB4), cmBlend)
    val vermilion = Color(0xFFE8451C)

    fun smoothStep(u: Float): Float {
        val c = u.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun DrawScope.drawCylinderDrum(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        valueFloat: Float,
        modulus: Int,
        isRed: Boolean,
        twoDigit: Boolean = false,
    ) {
        val r = h * 0.072f

        // Recessed CNC housing bevel lip
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = lerpFloat(0.85f, 0.25f, cmBlend)),
                    Color.White.copy(alpha = lerpFloat(0.14f, 0.85f, cmBlend)),
                ),
                startY = y - 3f,
                endY = y + h + 3f,
            ),
            topLeft = Offset(x - 3f, y - 3f),
            size = Size(w + 6f, h + 6f),
            cornerRadius = CornerRadius(r + 3f, r + 3f),
        )

        drumClipPath.reset()
        drumClipPath.addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(r, r)))
        clipPath(drumClipPath) {
            // 3D cylindrical vertical lighting
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to if (isRed) Color(0xFF962208) else cDrumTop,
                    0.18f to if (isRed) Color(0xFFDF4118) else cDrumMid,
                    0.42f to if (isRed) Color(0xFFF55528) else cDrumHi,
                    0.76f to if (isRed) Color(0xFFDF4118) else cDrumMid,
                    1.00f to if (isRed) Color(0xFF861D06) else cDrumBot,
                    startY = y,
                    endY = y + h,
                ),
                topLeft = Offset(x, y),
                size = Size(w, h),
            )

            // Center curved tangent gleam
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isRed) 0.16f else lerpFloat(0.06f, 0.42f, cmBlend)),
                        Color.Transparent,
                    ),
                    startY = y + h * 0.24f,
                    endY = y + h * 0.46f,
                ),
                topLeft = Offset(x, y + h * 0.24f),
                size = Size(w, h * 0.22f),
            )

            // Render prev / current / next numerals curved onto cylindrical surface
            val baseInt = floor(valueFloat).toInt()
            val frac = valueFloat - baseInt
            val cylR = h * 0.56f
            val angularPitch = 0.84f
            val fontSize = if (twoDigit) min(w * 0.62f, h * 0.34f) else min(w * 0.82f, h * 0.68f)
            digitPaint.textSize = fontSize
            val fm = digitPaint.fontMetrics
            val inkCol = if (isRed) Color(0xFFFFF8F2) else cInk

            for (d in -1..1) {
                val valNum = ((baseInt + d) % modulus + modulus) % modulus
                val phi = (d - frac) * angularPitch
                if (abs(phi) > 1.38f) continue

                val py = y + h * 0.5f + sin(phi) * cylR
                val scaleY = cos(phi).coerceAtLeast(0.08f)
                val fade = scaleY.pow(1.55f)
                val str = if (twoDigit) valNum.toString().padStart(2, '0') else valNum.toString()

                drawIntoCanvas { c ->
                    val nc = c.nativeCanvas
                    nc.save()
                    nc.translate(x + w * 0.5f, py)
                    nc.scale(1f, scaleY)
                    digitPaint.color = inkCol.copy(alpha = fade).toArgb()
                    nc.drawText(str, 0f, -(fm.ascent + fm.descent) * 0.5f, digitPaint)
                    nc.restore()
                }
            }

            // Deep top & bottom recessed aperture curvature shadows
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                    startY = y,
                    endY = y + h * 0.25f,
                ),
                topLeft = Offset(x, y),
                size = Size(w, h * 0.25f),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                    startY = y + h * 0.75f,
                    endY = y + h,
                ),
                topLeft = Offset(x, y + h * 0.75f),
                size = Size(w, h * 0.25f),
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(cShellB),
    ) {
        val hDp = maxHeight
        val wDp = maxWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val t = animTime.value
            val secF = computeSmoothSeconds(time, animate)

            // Molded Solari Cifra chassis
            drawRect(brush = Brush.verticalGradient(listOf(cShellA, cShellB)))

            // Mechanical carry-roll during the final 0.48s of each minute
            val carryWindow = 0.48f
            val mCarry = if (secF > 60f - carryWindow) smoothStep((secF - (60f - carryWindow)) / carryWindow) else 0f
            val m1Val = (time.minute % 10) + mCarry
            val m10Val = (time.minute / 10) + if (time.minute % 10 == 9) mCarry else 0f

            val hDisp = if (settings.use24HourFormat) time.hour24 else time.hour12
            val hCarry = if (time.minute == 59) mCarry else 0f
            val h1Val = (hDisp % 10) + hCarry
            val h10Carry = if (hDisp % 10 == 9 || (!settings.use24HourFormat && hDisp == 12) || (settings.use24HourFormat && hDisp == 23)) hCarry else 0f
            val h10Val = (hDisp / 10) + h10Carry

            val topY = h * 0.11f
            val drumH = h * 0.62f
            val padL = w * 0.052f
            val showSec = settings.showSeconds
            val drumW = if (showSec) w * 0.172f else w * 0.205f
            val pairGap = w * 0.014f
            val colonGap = w * 0.044f
            val secGap = w * 0.026f
            val secW = w * 0.118f

            val x0 = padL
            val x1 = x0 + drumW + pairGap
            val x2 = x1 + drumW + colonGap
            val x3 = x2 + drumW + pairGap
            val xSec = x3 + drumW + secGap

            drawCylinderDrum(x0, topY, drumW, drumH, h10Val, 10, isRed = false)
            drawCylinderDrum(x1, topY, drumW, drumH, h1Val, 10, isRed = false)
            drawCylinderDrum(x2, topY, drumW, drumH, m10Val, 6, isRed = false)
            drawCylinderDrum(x3, topY, drumW, drumH, m1Val, 10, isRed = false)

            // Pulsing vermilion separator dots
            val colX = x1 + drumW + colonGap * 0.5f
            val colA = 0.40f + 0.60f * (0.5f + 0.5f * cos(secF * ATELIER_TWO_PI))
            val dotR = h * 0.017f
            drawCircle(vermilion.copy(alpha = colA), radius = dotR, center = Offset(colX, topY + drumH * 0.37f))
            drawCircle(vermilion.copy(alpha = colA), radius = dotR, center = Offset(colX, topY + drumH * 0.63f))

            // 5th Signature Vermilion Continuously Rolling Seconds Drum
            if (showSec) {
                drawCylinderDrum(xSec, topY, secW, drumH, secF, 60, isRed = true, twoDigit = true)
            }

            // Dual mechanical battery & acoustic rhythm ribbon beneath drums
            val ribY = h * 0.785f
            val ribW = w - padL * 2f
            val ribH = 4.5f
            drawRoundRect(
                color = lerpColorRgb(Color.White, Color.Black, cmBlend).copy(alpha = 0.10f),
                topLeft = Offset(padL, ribY),
                size = Size(ribW, ribH),
                cornerRadius = CornerRadius(ribH * 0.5f, ribH * 0.5f),
            )
            // Left 30%: Battery reserve bar
            val batSpan = ribW * 0.30f
            drawRoundRect(
                color = if (batFrac < 0.20f) Color(0xFFFF3B30) else if (battery.isCharging) vermilion else cInk,
                topLeft = Offset(padL, ribY),
                size = Size((batSpan * batFrac).coerceAtLeast(6f), ribH),
                cornerRadius = CornerRadius(ribH * 0.5f, ribH * 0.5f),
            )
            // Right 64%: Live acoustic rhythm / progress groove
            val musX = padL + ribW * 0.36f
            val musSpan = ribW * 0.64f
            val playPos = if (media.isPlaying) (0.25f + 0.55f * (0.5f + 0.5f * sin(t * 0.18f))) else 0.35f
            drawRoundRect(
                color = cInk.copy(alpha = if (media.isPlaying) 0.70f else 0.26f),
                topLeft = Offset(musX, ribY),
                size = Size((musSpan * playPos).coerceAtLeast(6f), ribH),
                cornerRadius = CornerRadius(ribH * 0.5f, ribH * 0.5f),
            )
            val phX = musX + musSpan * playPos
            val tickH = 10f + if (media.isPlaying) media.bass(t) * 12f else 0f
            drawLine(
                color = vermilion,
                start = Offset(phX, ribY + ribH * 0.5f - tickH * 0.5f),
                end = Offset(phX, ribY + ribH * 0.5f + tickH * 0.5f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
        }

        AtelierMetaStrip(
            time = time,
            battery = battery,
            settings = settings,
            inkColor = cInk,
            boltColor = vermilion,
            fontSize = (hDp.value * 0.032f).coerceIn(10f, 16f).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = wDp * 0.052f, bottom = hDp * 0.068f),
        )

        AtelierMusicControls(
            media = media,
            inkColor = cInk,
            playBgColor = cInk.copy(alpha = 0.09f),
            playBorderColor = cInk.copy(alpha = 0.16f),
            buttonSize = (hDp * 0.092f).coerceIn(24.dp, 40.dp),
            animate = animate,
            onToggleVariant = { creamMode = !creamMode },
            variantDotColor = if (creamMode) Color(0xFF15161A) else Color(0xFFECEAE2),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = wDp * 0.052f, bottom = hDp * 0.055f),
        )
    }
}
