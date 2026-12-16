package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val SOLSTICE_AGSL = """
uniform shader content;
uniform float2 uRes;
uniform float  uTime;
uniform float  uLensX;
uniform float  uReeded;
uniform float  uBat;
uniform float  uCharging;
uniform float  uWatts;
uniform float  uEnergy;
uniform float  uBass;
uniform float2 uTilt;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 sampleTypo(float2 uvPos) {
    if (uvPos.x < 0.0 || uvPos.x > 1.0 || uvPos.y < 0.0 || uvPos.y > 1.0) return half4(0.0);
    float2 px = float2(uvPos.x * uRes.x, (1.0 - uvPos.y) * uRes.y);
    return content.eval(clamp(px, float2(0.5), uRes - float2(0.5)));
}

half4 main(float2 fragCoord) {
    float aspect = uRes.x / max(1.0, uRes.y);
    float2 uv = float2(fragCoord.x / max(1.0, uRes.x), 1.0 - fragCoord.y / max(1.0, uRes.y));
    float2 p = (uv - 0.5) * float2(aspect, 1.0);

    float3 col = float3(0.008, 0.009, 0.014);

    float cant = -0.115 + uTilt.x * 0.04;
    float cs = cos(cant);
    float sn = sin(cant);
    float2 lensCenter = float2((uLensX - 0.5) * aspect, 0.085 + uTilt.y * 0.02);
    float2 lp = p - lensCenter;
    float2 rlp = float2(lp.x * cs - lp.y * sn, lp.x * sn + lp.y * cs);

    float2 slabHalf = float2(0.24, 0.345);
    float slabR = 0.064;
    float dSlab = sdRoundedBox(rlp, slabHalf, slabR);

    float causticPulse = 1.0 + uBass * 0.42 + uEnergy * 0.20;
    float3 warmCaustic = float3(1.0, 0.62, 0.28) * exp(-length(rlp - float2(-0.22, -0.05)) * 4.2) * 0.16 * causticPulse;
    float3 coolCaustic = float3(0.46, 0.42, 1.0) * exp(-length(rlp - float2(0.22, 0.06)) * 4.0) * 0.17 * causticPulse;
    float ambientBeam = exp(-abs(rlp.x) * 4.5) * exp(-abs(rlp.y) * 1.4) * 0.055;
    col += warmCaustic + coolCaustic + float3(0.85, 0.90, 1.0) * ambientBeam;

    half4 baseT = sampleTypo(uv);
    float nearPrism = smoothstep(0.55, 0.0, max(dSlab, 0.0));
    float3 baseTextCol = float3(baseT.rgb) * mix(float3(0.86, 0.86, 0.84), float3(1.0, 0.99, 0.97), nearPrism);
    col = mix(col, baseTextCol, float(baseT.a));

    float glassMask = 1.0 - smoothstep(-0.004, 0.004, dSlab);
    if (glassMask > 0.001) {
        float2 nl = clamp(rlp / slabHalf, -1.0, 1.0);
        float nxCyl = nl.x * 0.58 + sign(nl.x) * pow(max(abs(nl.x), 0.0001), 3.0) * 0.65;
        float nyCyl = nl.y * 0.12 + sign(nl.y) * pow(max(abs(nl.y), 0.0001), 4.0) * 0.45;

        float flutePhase = rlp.x * 58.0;
        float nxFlute = sin(flutePhase) * 0.85 + nl.x * 0.18;
        float nx = mix(nxCyl, nxFlute, uReeded);
        float ny = mix(nyCyl, nyCyl * 0.5, uReeded);

        float2 refrScreen = float2(nx * cs + ny * sn, -nx * sn + ny * cs);
        refrScreen.x /= aspect;

        float2 magShift = float2(0.0, -rlp.y * 0.055 * (1.0 - 0.55 * uReeded));
        float dispStrength = mix(0.056, 0.032, uReeded) * (1.0 + uBass * 0.20);

        half4 tR = sampleTypo(uv - refrScreen * (dispStrength * 0.76) + magShift);
        half4 tG = sampleTypo(uv - refrScreen * (dispStrength * 1.00) + magShift);
        half4 tB = sampleTypo(uv - refrScreen * (dispStrength * 1.28) + magShift);

        float3 refracted = float3(float(tR.r * tR.a), float(tG.g * tG.a), float(tB.b * tB.a));
        float chromaSplit = length(float2(float(tR.a - tG.a), float(tB.a - tG.a)));
        float3 prismFire = float3(
            max(0.0, float(tR.a - tB.a)) * 1.35,
            chromaSplit * 0.45,
            max(0.0, float(tB.a - tR.a)) * 1.45
        );

        float3 glassBg = float3(0.024, 0.026, 0.038) + warmCaustic * 1.5 + coolCaustic * 1.5;
        float fluteSheen = pow(max(0.0001, cos(flutePhase + 0.5 + uTilt.x * 2.0)), 14.0) * 0.22 * uReeded;

        float specPos = -0.52 + uTilt.x * 0.25;
        float ds1 = (nl.x - specPos) / 0.16;
        float ds2 = (nl.x - (0.68 + uTilt.x * 0.15)) / 0.11;
        float frontSheen = exp(-(ds1 * ds1)) * 0.14 * (1.0 - 0.5 * uReeded);
        float backSheen = exp(-(ds2 * ds2)) * 0.09;

        float edgeBand = smoothstep(-0.026, -0.002, dSlab);
        float topLeftLight = clamp(0.55 - nl.x * 0.45 + nl.y * 0.35, 0.15, 1.0);
        float3 rimCol = mix(float3(0.95, 0.97, 1.0), float3(1.0, 0.84, 0.62), clamp(-nl.x * 0.5 + 0.5, 0.0, 1.0));
        float3 fresnelRim = rimCol * edgeBand * (0.34 + 0.38 * topLeftLight);

        float innerSpectral = smoothstep(-0.048, -0.012, dSlab) * (1.0 - smoothstep(-0.012, -0.001, dSlab));
        float3 spectralEdge = float3(
            smoothstep(-0.1, -0.9, nl.x) * 0.32,
            0.10,
            smoothstep(0.1, 0.9, nl.x) * 0.38
        ) * innerSpectral;

        float3 glassCol = glassBg
            + refracted * 1.18
            + prismFire * 0.65
            + float3(frontSheen + backSheen + fluteSheen)
            + fresnelRim
            + spectralEdge;

        col = mix(col, glassCol, glassMask);
    }

    float outerLip = exp(-max(dSlab, 0.0) * 90.0) * step(0.0, dSlab);
    col += float3(0.75, 0.82, 1.0) * outerLip * 0.18;

    // Optical charge light-beam along bottom-left
    float barY = 0.115;
    float barLeft = 0.055;
    float barRight = 0.42;
    float barT = clamp((uv.x - barLeft) / (barRight - barLeft), 0.0, 1.0);
    float inBarX = step(barLeft, uv.x) * step(uv.x, barRight);
    float dyBar = abs(uv.y - barY);

    float rail = smoothstep(0.0032, 0.0008, dyBar) * inBarX;
    col += float3(0.16, 0.17, 0.21) * rail;

    float fillMask = smoothstep(uBat + 0.003, uBat - 0.003, barT) * inBarX;
    float coreLine = smoothstep(0.0042, 0.0008, dyBar) * fillMask;
    float glowLine = exp(-dyBar * 95.0) * fillMask;
    float3 chargeCol = uBat < 0.20 ? float3(1.0, 0.34, 0.26)
        : mix(float3(0.92, 0.93, 0.96), float3(1.0, 0.78, 0.42), uCharging * 0.65);

    float photon = 0.0;
    if (uCharging > 0.5) {
        float pPos = fract(uTime * (0.38 + uWatts * 0.55)) * uBat;
        photon = exp(-abs(barT - pPos) * 18.0) * fillMask * exp(-dyBar * 70.0);
    }
    col += chargeCol * (coreLine * 0.92 + glowLine * 0.28) + float3(1.0, 0.92, 0.75) * photon * 0.85;

    float vig = 1.0 - dot((uv - 0.5) * float2(0.85, 1.1), (uv - 0.5) * float2(0.85, 1.1)) * 0.38;
    col *= clamp(vig, 0.68, 1.0);
    col = col / (1.0 + col * 0.14);
    return half4(half3(col), 1.0);
}
"""

/**
 * 01 · SOLSTICE (日晷折射)
 * Sculptural cylindrical / reeded optical crystal prism gliding over monumental numerals
 * with real AGSL Snell refraction, Abbe RGB chromatic dispersion, optical battery photon bar,
 * and frameless music controls.
 */
@Composable
fun SolsticeClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val tilt = rememberAtelierTilt(animate)
    val media = rememberAtelierMedia(animate)
    var reededGlass by remember { mutableStateOf(false) }
    val reededFactor by animateFloatAsState(
        targetValue = if (reededGlass) 1f else 0f,
        animationSpec = tween(420),
        label = "solsticeReeded",
    )

    val (hh, mm) = formatClockHourMinute(time, settings)
    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)
    val wattsNorm = (battery.estimatedWatts / 120f).coerceIn(0f, 1f)
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createSafeRuntimeShader(SOLSTICE_AGSL)
        } else null
    }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.rgb(246, 245, 240)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030305)),
    ) {
        val hDp = maxHeight
        val wDp = maxWidth

        // Typography + AGSL Optical Crystal Prism Layer
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = animTime.value
                    tilt.step(0.10f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && size.width > 1f && size.height > 1f) {
                        val secF = computeSmoothSeconds(time, animate)
                        val lensX = (0.5f + 0.30f * sin((secF / 60f) * ATELIER_TWO_PI - 0.15f * PI.toFloat()) + tilt.smoothX * 0.08f)
                            .coerceIn(0.18f, 0.82f)
                        shader.setFloatUniform("uRes", size.width, size.height)
                        shader.setFloatUniform("uTime", t)
                        shader.setFloatUniform("uLensX", lensX)
                        shader.setFloatUniform("uReeded", reededFactor)
                        shader.setFloatUniform("uBat", batFrac)
                        shader.setFloatUniform("uCharging", if (battery.isCharging) 1f else 0f)
                        shader.setFloatUniform("uWatts", wattsNorm)
                        shader.setFloatUniform("uEnergy", media.energy(t))
                        shader.setFloatUniform("uBass", media.bass(t))
                        shader.setFloatUniform("uTilt", tilt.smoothX, tilt.smoothY)
                        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
                    } else {
                        renderEffect = null
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            val secF = computeSmoothSeconds(time, animate)

            // Fallback soft optical ambient glow on API 26-32
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shader == null) {
                val lensX = w * (0.5f + 0.30f * sin((secF / 60f) * ATELIER_TWO_PI - 0.15f * PI.toFloat()))
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38FF9E47), Color(0x287464FF), Color.Transparent),
                        center = Offset(lensX, h * 0.42f),
                        radius = h * 0.65f,
                    ),
                )
            }

            // Monumental crisp architectural HH : MM
            val fontSizePx = (h * 0.60f).coerceAtMost(w * 0.27f)
            textPaint.textSize = fontSizePx
            val fm = textPaint.fontMetrics
            val baselineY = h * 0.42f - (fm.ascent + fm.descent) * 0.5f
            val pairGap = fontSizePx * 0.275f

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.drawText(hh[0].toString(), w * 0.312f - pairGap, baselineY, textPaint)
                nc.drawText(hh[1].toString(), w * 0.312f + pairGap, baselineY, textPaint)
                nc.drawText(mm[0].toString(), w * 0.688f - pairGap, baselineY, textPaint)
                nc.drawText(mm[1].toString(), w * 0.688f + pairGap, baselineY, textPaint)
            }

            // Minimal geometric colon breathing smoothly with seconds
            val colonAlpha = 0.42f + 0.58f * (0.5f + 0.5f * cos(secF * ATELIER_TWO_PI))
            val dotR = fontSizePx * 0.036f
            val dotColor = Color(0xFFF8F7F2).copy(alpha = colonAlpha)
            drawCircle(dotColor, radius = dotR, center = Offset(w * 0.50f, h * 0.42f - fontSizePx * 0.145f))
            drawCircle(dotColor, radius = dotR, center = Offset(w * 0.50f, h * 0.42f + fontSizePx * 0.145f))
        }

        // Frameless Bottom-Left Metadata
        AtelierMetaStrip(
            time = time,
            battery = battery,
            settings = settings,
            inkColor = Color(0xFFF4F2EC),
            boltColor = Color(0xFFFFBE6B),
            fontSize = (hDp.value * 0.032f).coerceIn(10f, 16f).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = wDp * 0.055f, bottom = hDp * 0.142f),
        )

        // Frameless Bottom-Right Acoustic Light Prism & Real Media Controls (+ Lens/Reeded Toggle Dot)
        AtelierMusicControls(
            media = media,
            inkColor = Color(0xFFFAF9F5),
            playBgColor = Color.White.copy(alpha = 0.09f),
            playBorderColor = Color.White.copy(alpha = 0.15f),
            buttonSize = (hDp * 0.095f).coerceIn(24.dp, 42.dp),
            animate = animate,
            showEq = true,
            animTime = animTime,
            onToggleVariant = { reededGlass = !reededGlass },
            variantDotColor = if (reededGlass) Color(0xFFA4AEFF) else Color(0xFFFFC982),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = wDp * 0.052f, bottom = hDp * 0.082f),
        )
    }
}
