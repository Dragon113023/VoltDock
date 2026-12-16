package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.os.Build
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
import kotlin.math.cos

private const val CHROMA_AGSL = """
uniform shader content;
uniform float2 uRes;
uniform float  uTime;
uniform float  uLight;
uniform float  uBat;
uniform float  uCharging;
uniform float  uWatts;
uniform float  uEnergy;
uniform float  uBass;
uniform float  uPlaying;
uniform float2 uTilt;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 rot2(float2 v, float a) {
    float c = cos(a);
    float s = sin(a);
    return float2(v.x * c - v.y * s, v.x * s + v.y * c);
}

float3 thinFilm(float phase) {
    return float3(0.54) + float3(0.46) * cos(float3(phase) + float3(0.0, 2.09439, 4.18879));
}

half4 sampleTypo(float2 uvPos) {
    if (uvPos.x < 0.0 || uvPos.x > 1.0 || uvPos.y < 0.0 || uvPos.y > 1.0) return half4(0.0);
    float2 px = float2(uvPos.x * uRes.x, (1.0 - uvPos.y) * uRes.y);
    return content.eval(clamp(px, float2(0.5), uRes - float2(0.5)));
}

float4 evalPane(float2 p, float2 center, float2 halfSz, float angle, float rad) {
    float2 q = rot2(p - center, angle);
    float d = sdRoundBox(q, halfSz, rad);
    float mask = 1.0 - smoothstep(-0.005, 0.005, d);
    float rim = smoothstep(-0.022, -0.002, d) * mask;
    float2 ln = clamp(q / halfSz, -1.0, 1.0);
    return float4(mask, rim, ln.x, ln.y);
}

half4 main(float2 fragCoord) {
    float aspect = uRes.x / max(1.0, uRes.y);
    float2 uv = float2(fragCoord.x / max(1.0, uRes.x), 1.0 - fragCoord.y / max(1.0, uRes.y));
    float2 p = (uv - 0.5) * float2(aspect, 1.0);
    float t = uTime;

    float3 col = mix(float3(0.012, 0.013, 0.018), float3(0.958, 0.954, 0.942), uLight);

    float musicLift = uPlaying * (uBass * 0.045 + uEnergy * 0.03);
    float2 c1 = float2(-0.46 + sin(t * 0.28) * 0.09 + uTilt.x * 0.08, 0.05 + cos(t * 0.22) * 0.05 + uTilt.y * 0.05);
    float2 c2 = float2( 0.02 + cos(t * 0.23) * 0.11 - uTilt.x * 0.05, 0.09 + sin(t * 0.31) * 0.06 - uTilt.y * 0.04);
    float2 c3 = float2( 0.48 + sin(t * 0.25 + 1.8) * 0.09 + uTilt.x * 0.09, 0.02 + cos(t * 0.27 + 0.9) * 0.05);

    float4 p1 = evalPane(p, c1, float2(0.32, 0.31 + musicLift), -0.18 + sin(t * 0.21) * 0.06 + uTilt.x * 0.07, 0.055);
    float4 p2 = evalPane(p, c2, float2(0.34, 0.33 + musicLift * 0.8), 0.11 + cos(t * 0.19) * 0.05 - uTilt.x * 0.05, 0.058);
    float4 p3 = evalPane(p, c3, float2(0.31, 0.30 + musicLift), -0.14 + sin(t * 0.24 + 2.0) * 0.06 + uTilt.x * 0.06, 0.052);

    float m1 = p1.x, r1 = p1.y; float2 n1 = p1.zw;
    float m2 = p2.x, r2 = p2.y; float2 n2 = p2.zw;
    float m3 = p3.x, r3 = p3.y; float2 n3 = p3.zw;

    float sh1 = exp(-length((p - c1 - float2(0.03, -0.05)) * float2(1.4, 1.5)) * 2.4);
    float sh2 = exp(-length((p - c2 - float2(0.02, -0.05)) * float2(1.3, 1.4)) * 2.3);
    float sh3 = exp(-length((p - c3 - float2(0.03, -0.05)) * float2(1.4, 1.5)) * 2.4);

    float3 dCol1 = thinFilm(0.9 + n1.x * 1.45 + n1.y * 0.85 + t * 0.22 + uTilt.x * 1.4);
    float3 dCol2 = thinFilm(2.8 + n2.x * 1.35 - n2.y * 0.95 - t * 0.18 + uTilt.x * 1.6);
    float3 dCol3 = thinFilm(4.7 - n3.x * 1.40 + n3.y * 0.90 + t * 0.20 - uTilt.x * 1.3);

    if (uLight < 0.5) {
        col += (dCol1 * sh1 + dCol2 * sh2 + dCol3 * sh3) * 0.16 * (1.0 - uLight * 2.0);
    } else {
        float3 wash = (float3(1.0) - dCol1) * sh1 + (float3(1.0) - dCol2) * sh2 + (float3(1.0) - dCol3) * sh3;
        col -= wash * 0.095 * ((uLight - 0.5) * 2.0);
    }

    // Rear dichroic pane (#1) behind typography
    float3 paneTint1 = mix(dCol1 * 0.42, mix(float3(1.0), dCol1, 0.36), uLight);
    float ds1 = (n1.x + n1.y * 0.45 - 0.25) / 0.22;
    float spec1 = exp(-(ds1 * ds1)) * 0.25;
    float3 glass1 = mix(paneTint1 + float3(spec1), mix(float3(1.0), dCol1, 0.52) + float3(spec1 * 0.5), uLight);
    col = mix(col, mix(col, glass1, mix(0.42, 0.48, uLight)) + dCol1 * r1 * mix(0.65, 0.38, uLight), m1);

    // Monumental typography sandwiched in optical depth
    float2 refr = (n2 * m2 * 0.012 + n3 * m3 * 0.012) * float2(1.0 / aspect, 1.0);
    float disp = 0.004 * (m2 + m3);
    float tR = float(sampleTypo(uv - refr * 0.85 - float2(disp, 0.0)).a);
    float tG = float(sampleTypo(uv - refr).a);
    float tB = float(sampleTypo(uv - refr * 1.15 + float2(disp, 0.0)).a);
    float tA = max(tG, max(tR, tB) * 0.6);

    float3 baseInk = mix(float3(0.97, 0.97, 0.98), float3(0.06, 0.065, 0.08), uLight);
    float3 chromaEdge = float3(tR - tG, 0.0, tB - tG) * mix(1.4, -0.8, uLight);
    col = mix(col, clamp(baseInk + chromaEdge, 0.0, 1.0), tA);

    // Front dichroic panes (#2 & #3) with overlap optical path-length color shift
    float overlap12 = m1 * m2;
    float overlap23 = m2 * m3;
    float3 col2 = mix(dCol2, thinFilm(4.2 + (n2.x - n1.x) * 2.2 + t * 0.35), overlap12 * 0.85);
    float3 col3 = mix(dCol3, thinFilm(1.6 + (n3.x + n2.y) * 2.2 - t * 0.30), overlap23 * 0.85);

    float ds2 = (n2.x - n2.y * 0.35 + 0.32 - uTilt.x * 0.3) / 0.18;
    float ds3 = (n3.x + n3.y * 0.35 - 0.28 + uTilt.x * 0.3) / 0.18;
    float spec2 = exp(-(ds2 * ds2)) * 0.24;
    float spec3 = exp(-(ds3 * ds3)) * 0.24;

    float glazeAmt = mix(0.28, 0.34, uLight);
    if (m2 > 0.001) {
        float3 g2 = mix(col2 * 0.88 + float3(spec2), mix(col, col2, 0.56) + float3(spec2 * 0.5), uLight);
        col = mix(col, mix(col, g2, glazeAmt) + col2 * r2 * mix(0.72, 0.45, uLight) + float3(r2 * 0.28), m2);
    }
    if (m3 > 0.001) {
        float3 g3 = mix(col3 * 0.88 + float3(spec3), mix(col, col3, 0.56) + float3(spec3 * 0.5), uLight);
        col = mix(col, mix(col, g3, glazeAmt) + col3 * r3 * mix(0.72, 0.45, uLight) + float3(r3 * 0.28), m3);
    }

    // Dichroic spectrum battery filament along bottom-left
    float barY = 0.106;
    float barL = 0.055;
    float barR = 0.36;
    float barT = clamp((uv.x - barL) / (barR - barL), 0.0, 1.0);
    float inBar = step(barL, uv.x) * step(uv.x, barR);
    float dy = abs(uv.y - barY);
    float rail = smoothstep(0.0030, 0.0008, dy) * inBar;
    float fill = smoothstep(uBat + 0.004, uBat - 0.004, barT) * inBar;
    float3 specBarCol = uBat < 0.20 ? float3(1.0, 0.30, 0.24)
        : thinFilm(barT * 3.8 + t * (uCharging > 0.5 ? 1.4 + uWatts : 0.25));
    col = mix(col, mix(float3(1.0), float3(0.0), uLight), rail * 0.13);
    col = mix(col, specBarCol, smoothstep(0.0040, 0.0008, dy) * fill * 0.94);

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

/**
 * 09 · CHROMA (二向色镜)
 * Three floating architectural dichroic glass panes shifting hue via real optical thin-film
 * interference across monumental numerals, with OLED Void / Pure Gallery White toggle.
 */
@Composable
fun ChromaClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val tilt = rememberAtelierTilt(animate)
    val media = rememberAtelierMedia(animate)
    var lightGallery by remember { mutableStateOf(false) }
    val lightBlend by animateFloatAsState(
        targetValue = if (lightGallery) 1f else 0f,
        animationSpec = tween(420),
        label = "chromaLight",
    )

    val (hh, mm) = formatClockHourMinute(time, settings)
    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)
    val wattsNorm = (battery.estimatedWatts / 120f).coerceIn(0f, 1f)

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createSafeRuntimeShader(CHROMA_AGSL)
        } else null
    }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.WHITE
        }
    }

    val inkColor = lerpColorRgb(Color(0xFFF6F6F8), Color(0xFF141418), lightBlend)
    val fallbackBg = lerpColorRgb(Color(0xFF040407), Color(0xFFF5F4F0), lightBlend)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(fallbackBg),
    ) {
        val hDp = maxHeight
        val wDp = maxWidth

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = animTime.value
                    tilt.step(0.10f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && size.width > 1f && size.height > 1f) {
                        shader.setFloatUniform("uRes", size.width, size.height)
                        shader.setFloatUniform("uTime", t)
                        shader.setFloatUniform("uLight", lightBlend)
                        shader.setFloatUniform("uBat", batFrac)
                        shader.setFloatUniform("uCharging", if (battery.isCharging) 1f else 0f)
                        shader.setFloatUniform("uWatts", wattsNorm)
                        shader.setFloatUniform("uEnergy", media.energy(t))
                        shader.setFloatUniform("uBass", media.bass(t))
                        shader.setFloatUniform("uPlaying", if (media.isPlaying) 1f else 0f)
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
            val useAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null

            if (!useAgsl) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x408052FF), Color(0x36FF62C0), Color(0x3838D8FF)),
                    ),
                )
            }

            val fontSizePx = (h * 0.64f).coerceAtMost(w * 0.285f)
            textPaint.textSize = fontSizePx
            textPaint.color = if (useAgsl) {
                android.graphics.Color.WHITE
            } else {
                if (lightGallery) android.graphics.Color.rgb(20, 22, 26) else android.graphics.Color.WHITE
            }
            val fm = textPaint.fontMetrics
            val baselineY = h * 0.44f - (fm.ascent + fm.descent) * 0.5f
            val gap = fontSizePx * 0.285f

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.drawText(hh[0].toString(), w * 0.305f - gap, baselineY, textPaint)
                nc.drawText(hh[1].toString(), w * 0.305f + gap, baselineY, textPaint)
                nc.drawText(mm[0].toString(), w * 0.695f - gap, baselineY, textPaint)
                nc.drawText(mm[1].toString(), w * 0.695f + gap, baselineY, textPaint)
            }

            val colA = 0.42f + 0.58f * (0.5f + 0.5f * cos(secF * ATELIER_TWO_PI))
            val r = fontSizePx * 0.042f
            val dotCol = (if (useAgsl) Color.White else inkColor).copy(alpha = colA)
            drawCircle(dotCol, radius = r, center = Offset(w * 0.50f, h * 0.44f - fontSizePx * 0.145f))
            drawCircle(dotCol, radius = r, center = Offset(w * 0.50f, h * 0.44f + fontSizePx * 0.145f))
        }

        AtelierMetaStrip(
            time = time,
            battery = battery,
            settings = settings,
            inkColor = inkColor,
            boltColor = if (lightGallery) Color(0xFFD4621A) else Color(0xFFFFD08A),
            fontSize = (hDp.value * 0.031f).coerceIn(10f, 16f).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = wDp * 0.055f, bottom = hDp * 0.132f),
        )

        AtelierMusicControls(
            media = media,
            inkColor = inkColor,
            playBgColor = inkColor.copy(alpha = 0.10f),
            playBorderColor = inkColor.copy(alpha = 0.18f),
            buttonSize = (hDp * 0.092f).coerceIn(24.dp, 40.dp),
            animate = animate,
            onToggleVariant = { lightGallery = !lightGallery },
            variantDotColor = if (lightGallery) Color(0xFF14151A) else Color(0xFFF5F4F0),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = wDp * 0.052f, bottom = hDp * 0.075f),
        )
    }
}
