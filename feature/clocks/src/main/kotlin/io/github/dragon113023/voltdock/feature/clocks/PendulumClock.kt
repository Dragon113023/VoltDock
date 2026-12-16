package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.BlurMaskFilter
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 10 · PENDULUM (重力单摆)
 * Alexander Calder / Bauhaus kinetic circular pendulum hinged at top-center, swinging with exact
 * 1-second harmonic physics + real gravity tilt offset, optically inverting every numeral stroke
 * inside its circular silhouette while tracing live battery along its curved gravity arc.
 */
@Composable
fun PendulumClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val tilt = rememberAtelierTilt(animate)
    val media = rememberAtelierMedia(animate)
    var darkSumi by remember { mutableStateOf(false) }
    val darkBlend by animateFloatAsState(
        targetValue = if (darkSumi) 1f else 0f,
        animationSpec = tween(420),
        label = "pendulumDark",
    )

    val (hh, mm) = formatClockHourMinute(time, settings)
    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)

    val numPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val shadowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val clipCircle = remember { Path() }

    val cWall = lerpColorRgb(Color(0xFFF0EDE6), Color(0xFF0B0C0F), darkBlend)
    val cWallTop = lerpColorRgb(Color(0xFFF7F5F0), Color(0xFF16181E), darkBlend)
    val cInk = lerpColorRgb(Color(0xFF121316), Color(0xFFF2F0EA), darkBlend)
    val cBobA = lerpColorRgb(Color(0xFF16171B), Color(0xFFE4C486), darkBlend)
    val cBobB = lerpColorRgb(Color(0xFF0A0B0D), Color(0xFFB08A4C), darkBlend)
    val cInvInk = lerpColorRgb(Color(0xFFF5F1E8), Color(0xFF0C0D10), darkBlend)
    val cAccent = lerpColorRgb(Color(0xFFDC441C), Color(0xFFEEC476), darkBlend)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(cWall),
    ) {
        val hDp = maxHeight
        val wDp = maxWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val t = animTime.value
            val secF = computeSmoothSeconds(time, animate)
            tilt.step(0.10f)

            // Matte architectural gallery wall with subtle overhead skylight gradient
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(cWallTop, cWall),
                    center = Offset(w * 0.50f, -h * 0.10f),
                    radius = w * 0.85f,
                ),
            )

            // Real top-center pendulum hinge geometry
            val pivotX = w * 0.50f
            val pivotY = h * 0.055f
            val armLen = h * 0.445f
            val maxAngle = 0.68f
            val theta = (sin(secF * PI.toFloat()) * maxAngle + tilt.smoothX * 0.24f)
            val bobX = pivotX + sin(theta) * armLen
            val bobY = pivotY + cos(theta) * armLen
            val bobR = h * 0.215f

            // Curved battery trajectory scale along pendulum arc
            val arcR = armLen + bobR + h * 0.068f
            val arcSpanDeg = (maxAngle * 0.90f * 2f) * (180f / PI.toFloat())
            val startDeg = 90f + arcSpanDeg * 0.5f // bottom-left
            val arcTopLeft = Offset(pivotX - arcR, pivotY - arcR)
            val arcSize = Size(arcR * 2f, arcR * 2f)

            // Unfilled arc track
            drawArc(
                color = cInk.copy(alpha = 0.12f),
                startAngle = startDeg,
                sweepAngle = -arcSpanDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 2.4f, cap = StrokeCap.Round),
            )
            // Filled battery arc (sweeps left -> right)
            val batColor = if (batFrac < 0.20f) Color(0xFFFF3B30) else if (battery.isCharging) cAccent else cInk
            drawArc(
                color = batColor,
                startAngle = startDeg,
                sweepAngle = -arcSpanDeg * batFrac,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 4.2f, cap = StrokeCap.Round),
            )
            if (battery.isCharging) {
                val tipRad = ((startDeg - arcSpanDeg * batFrac) * PI / 180.0).toFloat()
                val pAlpha = 0.55f + 0.45f * sin(t * 3.5f)
                drawCircle(
                    color = cAccent.copy(alpha = pAlpha),
                    radius = 5.5f,
                    center = Offset(pivotX + cos(tipRad) * arcR, pivotY + sin(tipRad) * arcR),
                )
            }

            // Helper to render monumental centered HH:MM numerals in any ink color
            fun drawMonumentalDigits(fillCol: Color, colonCol: Color) {
                val fs = (h * 0.56f).coerceAtMost(w * 0.27f)
                numPaint.textSize = fs
                numPaint.color = fillCol.toArgb()
                val fm = numPaint.fontMetrics
                val baseY = h * 0.48f - (fm.ascent + fm.descent) * 0.5f
                val gap = fs * 0.285f
                drawIntoCanvas { c ->
                    val nc = c.nativeCanvas
                    nc.drawText(hh[0].toString(), w * 0.305f - gap, baseY, numPaint)
                    nc.drawText(hh[1].toString(), w * 0.305f + gap, baseY, numPaint)
                    nc.drawText(mm[0].toString(), w * 0.695f - gap, baseY, numPaint)
                    nc.drawText(mm[1].toString(), w * 0.695f + gap, baseY, numPaint)
                }
                val cr = fs * 0.040f
                drawCircle(colonCol, radius = cr, center = Offset(w * 0.50f, h * 0.48f - fs * 0.14f))
                drawCircle(colonCol, radius = cr, center = Offset(w * 0.50f, h * 0.48f + fs * 0.14f))
            }

            // Layer 1: Base monumental typography on gallery wall
            drawMonumentalDigits(cInk, cAccent)

            // Layer 2: Soft directional cast shadow of wire & pendulum bob
            val shOffX = h * 0.045f - tilt.smoothX * h * 0.03f
            val shOffY = h * 0.065f
            drawLine(
                color = Color.Black.copy(alpha = lerpFloat(0.09f, 0.44f, darkBlend)),
                start = Offset(pivotX + shOffX * 0.35f, pivotY + shOffY * 0.35f),
                end = Offset(bobX + shOffX, bobY + shOffY),
                strokeWidth = 3f,
            )
            shadowPaint.color = android.graphics.Color.argb(
                (lerpFloat(36f, 148f, darkBlend)).toInt(),
                18,
                16,
                14,
            )
            drawIntoCanvas { c ->
                c.nativeCanvas.drawCircle(bobX + shOffX, bobY + shOffY, bobR * 1.01f, shadowPaint)
            }

            // Layer 3: Tension wire & precision hinge pin
            drawLine(
                color = lerpColorRgb(Color(0xFF121316), Color(0xFFEBD096), darkBlend).copy(alpha = 0.62f),
                start = Offset(pivotX, pivotY),
                end = Offset(bobX, bobY),
                strokeWidth = 2.2f,
            )
            drawCircle(cAccent, radius = 5.5f, center = Offset(pivotX, pivotY))

            // Layer 4: Weighted circular pendulum disc + razor-sharp optical typographic inversion!
            clipCircle.reset()
            clipCircle.addOval(Rect(bobX - bobR, bobY - bobR, bobX + bobR, bobY + bobR))
            clipPath(clipCircle) {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(cBobA, cBobB),
                        start = Offset(bobX - bobR, bobY - bobR),
                        end = Offset(bobX + bobR, bobY + bobR),
                    ),
                    radius = bobR,
                    center = Offset(bobX, bobY),
                )
                if (media.isPlaying) {
                    val pulseR = bobR * (0.28f + media.bass(t) * 0.56f)
                    drawCircle(
                        color = lerpColorRgb(Color(0xFFFFF0D7), Color(0xFF12100C), darkBlend)
                            .copy(alpha = 0.16f + media.energy(t) * 0.16f),
                        radius = pulseR,
                        center = Offset(bobX, bobY),
                        style = Stroke(width = 2.2f),
                    )
                }
                // Inverted monumental numerals clipped identically inside swinging bob
                drawMonumentalDigits(cInvInk, cAccent)

                // Specular chamfer highlight along disc perimeter
                drawCircle(
                    color = lerpColorRgb(Color.White.copy(alpha = 0.18f), Color(0xFFFFF8E1).copy(alpha = 0.45f), darkBlend),
                    radius = bobR - 1.2f,
                    center = Offset(bobX, bobY),
                    style = Stroke(width = 2.4f),
                )
            }
            // Central balance rivet
            drawCircle(cAccent, radius = 4.5f, center = Offset(bobX, bobY))
        }

        AtelierMetaStrip(
            time = time,
            battery = battery,
            settings = settings,
            inkColor = cInk,
            boltColor = cAccent,
            fontSize = (hDp.value * 0.031f).coerceIn(10f, 16f).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = wDp * 0.052f, bottom = hDp * 0.052f),
        )

        AtelierMusicControls(
            media = media,
            inkColor = cInk,
            playBgColor = cInk.copy(alpha = 0.08f),
            playBorderColor = cInk.copy(alpha = 0.16f),
            buttonSize = (hDp * 0.088f).coerceIn(22.dp, 38.dp),
            animate = animate,
            onToggleVariant = { darkSumi = !darkSumi },
            variantDotColor = if (darkSumi) Color(0xFFF0EDE6) else Color(0xFF141518),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = wDp * 0.052f, bottom = hDp * 0.044f),
        )
    }
}
