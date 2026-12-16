package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.Paint
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings

private const val SILK_AGSL = """
uniform float2 uRes;
uniform float  uTime;
uniform float  uPalette;
uniform float  uBat;
uniform float  uCharging;
uniform float  uWatts;
uniform float  uEnergy;
uniform float  uBass;
uniform float  uPlaying;
uniform float2 uTilt;

float clothZ(float2 p, float t, float foldOffset) {
    float waveSpd = 0.42 + uPlaying * 0.25;
    float amp = 1.0 + uPlaying * (uBass * 0.32 + uEnergy * 0.22);
    float u = p.x * 1.65 + p.y * 1.15 + foldOffset;
    float v = p.x * 0.65 - p.y * 1.45;
    float f1 = sin(u * 3.1 - t * waveSpd + sin(v * 1.8 + t * 0.35) * 1.35) * 0.52;
    float f2 = sin(u * 5.8 + v * 2.1 + t * waveSpd * 0.85) * 0.24;
    float f3 = cos(v * 3.6 - u * 1.9 - t * 0.48) * 0.18;
    float f4 = sin(u * 10.5 - v * 4.2 + t * 0.90) * (0.045 + uPlaying * uEnergy * 0.035);
    return (f1 + f2 + f3 + f4) * amp;
}

half4 main(float2 fragCoord) {
    float aspect = uRes.x / max(1.0, uRes.y);
    float2 uv = float2(fragCoord.x / max(1.0, uRes.x), 1.0 - fragCoord.y / max(1.0, uRes.y));
    float2 p = (uv - 0.5) * float2(aspect, 1.0);
    float t = uTime;

    // 3 Couture Silk Dyes: 0 Midnight Sapphire, 1 Obsidian Champagne, 2 Crimson Velvet
    float3 d0 = float3(0.010, 0.016, 0.045); float3 m0 = float3(0.08, 0.20, 0.56); float3 s0 = float3(0.68, 0.84, 1.00);
    float3 d1 = float3(0.022, 0.018, 0.014); float3 m1 = float3(0.36, 0.27, 0.17); float3 s1 = float3(1.00, 0.91, 0.74);
    float3 d2 = float3(0.032, 0.006, 0.012); float3 m2 = float3(0.46, 0.07, 0.14); float3 s2 = float3(1.00, 0.64, 0.62);

    float k1 = clamp(uPalette, 0.0, 1.0);
    float k2 = clamp(uPalette - 1.0, 0.0, 1.0);
    float3 deepCol  = mix(mix(d0, d1, k1), d2, k2);
    float3 midCol   = mix(mix(m0, m1, k1), m2, k2);
    float3 sheenCol = mix(mix(s0, s1, k1), s2, k2);

    float2 dp = p + uTilt * float2(0.08, 0.05);
    float e = 0.012;
    float zC = clothZ(dp, t, 0.0);
    float zX = clothZ(dp + float2(e, 0.0), t, 0.0);
    float zY = clothZ(dp + float2(0.0, e), t, 0.0);
    float3 N = normalize(float3(-(zX - zC) / e * 0.42, -(zY - zC) / e * 0.42, 1.0));

    float weave = 0.96 + 0.04 * sin((p.x * 220.0 + p.y * 140.0) + zC * 8.0);

    float3 V = normalize(float3(-p.x * 0.25, -p.y * 0.25, 1.0));
    float3 L1 = normalize(float3(-0.55 + uTilt.x * 0.5, 0.65 - uTilt.y * 0.35, 0.72));
    float3 L2 = normalize(float3(0.70, -0.35, 0.62));

    float ndl1 = max(0.0, dot(N, L1));
    float ndl2 = max(0.0, dot(N, L2));
    float ndv = clamp(dot(N, V), 0.0, 1.0);

    float grazing = pow(max(0.0001, 1.0 - ndv), 2.1);
    float3 H1 = normalize(L1 + V);
    float3 H2 = normalize(L2 + V);
    float spec1 = pow(max(0.0001, dot(N, H1)), 18.0);
    float spec2 = pow(max(0.0001, dot(N, H2)), 26.0);

    float foldDepth = smoothstep(-0.78, 0.75, zC);
    float3 col = mix(deepCol * 0.28, midCol, foldDepth * (0.28 + 0.72 * ndl1));
    col += midCol * ndl2 * 0.24 * foldDepth;
    col += sheenCol * (grazing * 0.62 + spec1 * 0.56 + spec2 * 0.26) * (0.35 + 0.65 * foldDepth);
    col *= weave;

    float zVeil = clothZ(dp * 1.25 + float2(0.6, -0.3), t * 1.15, 2.3);
    float veilCrest = pow(max(0.0001, clamp(zVeil * 0.65 + 0.45, 0.0, 1.0)), 4.0);
    col += sheenCol * veilCrest * 0.14 * (0.5 + 0.5 * uPlaying);

    // Woven silk battery filament along bottom-left
    float barY = 0.106;
    float barL = 0.055;
    float barR = 0.36;
    float barT = clamp((uv.x - barL) / (barR - barL), 0.0, 1.0);
    float inBar = step(barL, uv.x) * step(uv.x, barR);
    float dy = abs(uv.y - barY);
    float rail = smoothstep(0.0028, 0.0008, dy) * inBar;
    float fill = smoothstep(uBat + 0.004, uBat - 0.004, barT) * inBar;
    float photon = uCharging > 0.5 ? exp(-abs(barT - fract(t * (0.4 + uWatts * 0.5)) * uBat) * 18.0) * fill : 0.0;
    float3 batCol = uBat < 0.20 ? float3(1.0, 0.32, 0.24) : mix(sheenCol, float3(1.0, 0.94, 0.82), 0.55);
    col = mix(col, float3(1.0), rail * 0.15);
    col = mix(col, batCol, smoothstep(0.0036, 0.0008, dy) * fill * 0.90);
    col += float3(1.0) * photon * exp(-dy * 80.0) * 0.75;

    float vig = 1.0 - dot((uv - 0.5) * float2(0.88, 1.08), (uv - 0.5) * float2(0.88, 1.08)) * 0.46;
    col *= clamp(vig, 0.52, 1.0);
    col = col / (1.0 + col * 0.18);
    return half4(half3(col), 1.0);
}
"""

/**
 * 14 · SILK (流体丝绸)
 * Full-bleed AGSL 3D billowing acoustic silk drapery with anisotropic grazing fabric sheen BRDF
 * and three couture silk dyes (Midnight Sapphire, Obsidian Champagne, Crimson Velvet).
 */
@Composable
fun SilkClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val tilt = rememberAtelierTilt(animate)
    val media = rememberAtelierMedia(animate)
    var dyeIndex by remember { mutableIntStateOf(0) } // 0: Sapphire, 1: Champagne, 2: Crimson
    val palSmooth by animateFloatAsState(
        targetValue = dyeIndex.toFloat(),
        animationSpec = tween(550),
        label = "silkPalette",
    )

    val (hh, mm) = formatClockHourMinute(time, settings)
    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)
    val wattsNorm = (battery.estimatedWatts / 120f).coerceIn(0f, 1f)

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createSafeRuntimeShader(SILK_AGSL)
        } else null
    }
    val shaderPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

    val dyeDotColor = when (dyeIndex) {
        0 -> Color(0xFF4B7BFF)
        1 -> Color(0xFFE3C086)
        else -> Color(0xFFD84654)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040610)),
    ) {
        val hDp = maxHeight
        val wDp = maxWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = animTime.value
            tilt.step(0.10f)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && size.width > 1f && size.height > 1f) {
                shader.setFloatUniform("uRes", size.width, size.height)
                shader.setFloatUniform("uTime", t)
                shader.setFloatUniform("uPalette", palSmooth)
                shader.setFloatUniform("uBat", batFrac)
                shader.setFloatUniform("uCharging", if (battery.isCharging) 1f else 0f)
                shader.setFloatUniform("uWatts", wattsNorm)
                shader.setFloatUniform("uEnergy", media.energy(t))
                shader.setFloatUniform("uBass", media.bass(t))
                shader.setFloatUniform("uPlaying", if (media.isPlaying) 1f else 0f)
                shader.setFloatUniform("uTilt", tilt.smoothX, tilt.smoothY)
                shaderPaint.shader = shader
                drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, shaderPaint) }
            } else {
                val fallbackColors = when (dyeIndex) {
                    1 -> listOf(Color(0xFF0C0A07), Color(0xFF4C3924), Color(0xFF0B0907))
                    2 -> listOf(Color(0xFF140408), Color(0xFF661424), Color(0xFF0E0306))
                    else -> listOf(Color(0xFF040814), Color(0xFF1A3A8A), Color(0xFF050816))
                }
                drawRect(brush = Brush.linearGradient(fallbackColors))
            }
        }

        // Airy Monumental Editorial Time Floating Over Silk
        Text(
            text = "$hh:$mm",
            style = TextStyle(
                color = Color(0xFFFCFBF8).copy(alpha = 0.96f),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraLight,
                fontSize = (hDp.value * 0.42f).coerceIn(58f, 210f).sp,
                letterSpacing = (-hDp.value * 0.016f).sp,
                fontFeatureSettings = "tnum",
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.48f),
                    offset = Offset(0f, 8f),
                    blurRadius = 32f,
                ),
            ),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = hDp * 0.11f),
        )

        AtelierMetaStrip(
            time = time,
            battery = battery,
            settings = settings,
            inkColor = Color.White,
            boltColor = Color(0xFFFFE2A8),
            fontSize = (hDp.value * 0.031f).coerceIn(10f, 16f).sp,
            shadowColor = Color(0x88000000),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = wDp * 0.055f, bottom = hDp * 0.132f),
        )

        AtelierMusicControls(
            media = media,
            inkColor = Color.White,
            playBgColor = Color.White.copy(alpha = 0.14f),
            playBorderColor = Color.White.copy(alpha = 0.22f),
            buttonSize = (hDp * 0.092f).coerceIn(24.dp, 40.dp),
            animate = animate,
            onToggleVariant = { dyeIndex = (dyeIndex + 1) % 3 },
            variantDotColor = dyeDotColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = wDp * 0.052f, bottom = hDp * 0.075f),
        )
    }
}
