package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.cos

private const val MERIDIAN_AGSL = """
uniform shader content;
uniform float2 uRes;
uniform float  uTime;
uniform float  uNightPool;
uniform float  uBat;
uniform float  uCharging;
uniform float  uWatts;
uniform float  uEnergy;
uniform float  uBass;
uniform float  uPlaying;
uniform float2 uTilt;
uniform float4 uRip0;
uniform float4 uRip1;
uniform float4 uRip2;

half4 sampleTypo(float2 uvPos) {
    if (uvPos.x < 0.0 || uvPos.x > 1.0 || uvPos.y < 0.0 || uvPos.y > 1.0) return half4(0.0);
    float2 px = float2(uvPos.x * uRes.x, (1.0 - uvPos.y) * uRes.y);
    return content.eval(clamp(px, float2(0.5), uRes - float2(0.5)));
}

float evalRipple(float2 p, float t, float4 rip) {
    if (rip.w <= 0.001) return 0.0;
    float age = t - rip.z;
    if (age <= 0.0 || age >= 4.5) return 0.0;
    float d = length(p - rip.xy);
    float radius = age * 0.72;
    float dr = (d - radius) * 7.5;
    float band = exp(-(dr * dr));
    float decay = exp(-age * 0.95) * rip.w;
    return sin((d - radius) * 34.0) * band * decay * 0.85;
}

float waveHeight(float2 p, float t) {
    float h = 0.0;
    h += sin(dot(p, float2(4.6, 2.3)) + t * 1.35) * 0.28;
    h += sin(dot(p, float2(-3.2, 5.1)) - t * 1.15) * 0.24;
    h += sin(dot(p, float2(6.8, -4.4)) + t * 1.85) * 0.14;
    h += cos(dot(p, float2(-7.5, -3.1)) + t * 1.55) * 0.11;
    h += sin(dot(p, float2(2.1, -8.2)) - t * 1.40) * 0.09;

    if (uPlaying > 0.02) {
        float ad = length(p - float2(0.75, -0.34));
        h += sin(ad * 26.0 - t * 6.5) * exp(-ad * 1.75) * (0.14 + uBass * 0.42) * uPlaying;
    }

    h += evalRipple(p, t, uRip0);
    h += evalRipple(p, t, uRip1);
    h += evalRipple(p, t, uRip2);
    return h;
}

float causticPattern(float2 p, float t) {
    float2 uv = p * 2.55;
    float c = 0.0;
    float2 i = uv;
    float inten = 0.042;
    for (int n = 0; n < 4; n++) {
        float fn = float(n + 1);
        float tn = t * (0.45 - 0.16 / fn);
        i = uv + float2(
            cos(tn - i.x) + sin(tn + i.y),
            sin(tn - i.y) + cos(tn + i.x)
        );
        float sx = sin(i.x + tn) / inten;
        float cy = cos(i.y + tn) / inten;
        c += 1.0 / max(0.08, length(float2(uv.x / (abs(sx) < 0.001 ? 0.001 : sx), uv.y / (abs(cy) < 0.001 ? 0.001 : cy))));
    }
    c /= 4.0;
    c = 1.16 - pow(max(0.0001, c), 1.42);
    return clamp(pow(max(0.0001, abs(c)), 11.5), 0.0, 1.35);
}

half4 main(float2 fragCoord) {
    float aspect = uRes.x / max(1.0, uRes.y);
    float2 uv = float2(fragCoord.x / max(1.0, uRes.x), 1.0 - fragCoord.y / max(1.0, uRes.y));
    float2 p = (uv - 0.5) * float2(aspect, 1.0);

    float e = 0.008;
    float hC = waveHeight(p, uTime);
    float hX = waveHeight(p + float2(e, 0.0), uTime);
    float hY = waveHeight(p + float2(0.0, e), uTime);
    float2 grad = float2(hX - hC, hY - hC) / e;
    float3 N = normalize(float3(-grad.x * 0.14, -grad.y * 0.14, 1.0));

    float2 refrUv = uv + grad * float2(0.0046 / aspect, 0.0046);
    float2 disp = grad * float2(0.0014 / aspect, 0.0014);

    float3 bedDay = mix(float3(0.012, 0.145, 0.255), float3(0.028, 0.295, 0.405), clamp(uv.y * 0.78 + uv.x * 0.30, 0.0, 1.0));
    float3 bedNight = mix(float3(0.006, 0.018, 0.038), float3(0.018, 0.062, 0.112), clamp(uv.y * 0.80 + uv.x * 0.35, 0.0, 1.0));
    float3 col = mix(bedDay, bedNight, uNightPool);

    float2 tileUv = (refrUv - 0.5) * float2(aspect, 1.0) * 3.2;
    float2 tileF = abs(fract(tileUv) - 0.5);
    float grout = smoothstep(0.494, 0.499, max(tileF.x, tileF.y));
    col = mix(col, col * 0.82, grout * 0.45);

    float2 cPos = p + uTilt * 0.12 + grad * 0.035;
    float c1 = causticPattern(cPos, uTime * 0.72);
    float c2 = causticPattern(cPos * 1.18 + float2(1.7, -0.9), -uTime * 0.54 + 4.2);
    float caustics = clamp(c1 * 0.72 + c2 * 0.44, 0.0, 1.25);
    float rippleGlow = clamp(length(grad) * 0.14, 0.0, 0.55);

    float3 cCol = mix(float3(0.56, 0.90, 0.98), float3(0.36, 0.74, 0.98), uNightPool);
    col += cCol * (caustics * mix(0.34, 0.24, uNightPool) + rippleGlow * 0.14);

    // Submerged shadow & refracted ceramic numerals
    half4 shT = sampleTypo(refrUv + float2(-0.010, 0.015) + uTilt * 0.006);
    col = mix(col, col * mix(0.42, 0.32, uNightPool), float(shT.a) * 0.82);

    float tR = float(sampleTypo(refrUv - disp).a);
    float tG = float(sampleTypo(refrUv).a);
    float tB = float(sampleTypo(refrUv + disp).a);
    float3 digitTint = mix(float3(0.95, 0.98, 1.00), float3(0.86, 0.94, 1.00), uNightPool);
    float3 litDigit = digitTint * (0.88 + caustics * 0.24) + cCol * rippleGlow * 0.18;
    float3 refrDigit = float3(tR, tG, tB) * litDigit;
    float digitAlpha = max(tG, max(tR, tB) * 0.65);
    col = mix(col, refrDigit, clamp(digitAlpha, 0.0, 1.0));

    float3 V = float3(0.0, 0.0, 1.0);
    float3 L = normalize(float3(-0.35 + uTilt.x * 0.5, 0.52 - uTilt.y * 0.4, 0.85));
    float3 H = normalize(L + V);
    float spec = pow(max(0.0001, dot(N, H)), 92.0);
    col += mix(float3(0.92, 0.98, 1.0), float3(0.70, 0.86, 1.0), uNightPool) * spec * mix(0.32, 0.26, uNightPool);

    // Submerged waterline battery filament
    float barY = 0.108;
    float barL = 0.055;
    float barR = 0.36;
    float barT = clamp((uv.x - barL) / (barR - barL), 0.0, 1.0);
    float inBar = step(barL, uv.x) * step(uv.x, barR);
    float dy = abs(uv.y - barY);
    float rail = smoothstep(0.0030, 0.0008, dy) * inBar;
    float fill = smoothstep(uBat + 0.004, uBat - 0.004, barT) * inBar;
    float shimmer = uCharging > 0.5 ? exp(-abs(barT - fract(uTime * (0.4 + uWatts * 0.5)) * uBat) * 16.0) * fill : 0.0;
    float3 batCol = uBat < 0.20 ? float3(1.0, 0.38, 0.30) : float3(0.84, 0.97, 1.0);
    col = mix(col, float3(1.0), rail * 0.14);
    col = mix(col, batCol, smoothstep(0.0038, 0.0008, dy) * fill * 0.88);
    col += float3(1.0) * shimmer * exp(-dy * 80.0) * 0.70;

    float vig = 1.0 - dot((uv - 0.5) * float2(0.85, 1.05), (uv - 0.5) * float2(0.85, 1.05)) * 0.38;
    col *= clamp(vig, 0.62, 1.0);
    col = col / (1.0 + col * 0.22);
    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

private class MeridianRippleRing {
    val data = FloatArray(12) // 3 ripples x (ax, ay, startTime, strength)
    var nextSlot = 0

    fun drop(ax: Float, ay: Float, nowSec: Float, strength: Float = 1f) {
        val off = (nextSlot % 3) * 4
        data[off] = ax
        data[off + 1] = ay
        data[off + 2] = nowSec
        data[off + 3] = strength
        nextSlot++
    }
}

/**
 * 07 · MERIDIAN (水光焦散)
 * Submerged ceramic numerals beneath real-time Santorini cerulean / Kyoto midnight pool water
 * with dual-octave interference sunlight caustics and interactive stone-drop water ripples.
 */
@Composable
fun MeridianClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val tilt = rememberAtelierTilt(animate)
    val media = rememberAtelierMedia(animate)
    var nightPool by remember { mutableStateOf(false) }
    val nightBlend by animateFloatAsState(
        targetValue = if (nightPool) 1f else 0f,
        animationSpec = tween(480),
        label = "meridianNight",
    )
    val ripples = remember {
        MeridianRippleRing().apply {
            drop(-0.28f, 0.06f, ATELIER_STATIC_POSE_TIME - 0.55f, 0.75f)
        }
    }

    val (hh, mm) = formatClockHourMinute(time, settings)
    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)
    val wattsNorm = (battery.estimatedWatts / 120f).coerceIn(0f, 1f)

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createSafeRuntimeShader(MERIDIAN_AGSL)
        } else null
    }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.WHITE
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF042A40)),
    ) {
        val hDp = maxHeight
        val wDp = maxWidth

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (animate) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { pos ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val aspect = w / h
                                    val ax = (pos.x / w - 0.5f) * aspect
                                    val ay = (0.5f - pos.y / h)
                                    ripples.drop(ax, ay, animTime.value, 1.0f)
                                },
                            )
                        }
                    } else Modifier,
                )
                .graphicsLayer {
                    val t = animTime.value
                    tilt.step(0.10f)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && size.width > 1f && size.height > 1f) {
                        val d = ripples.data
                        shader.setFloatUniform("uRes", size.width, size.height)
                        shader.setFloatUniform("uTime", t)
                        shader.setFloatUniform("uNightPool", nightBlend)
                        shader.setFloatUniform("uBat", batFrac)
                        shader.setFloatUniform("uCharging", if (battery.isCharging) 1f else 0f)
                        shader.setFloatUniform("uWatts", wattsNorm)
                        shader.setFloatUniform("uEnergy", media.energy(t))
                        shader.setFloatUniform("uBass", media.bass(t))
                        shader.setFloatUniform("uPlaying", if (media.isPlaying) 1f else 0f)
                        shader.setFloatUniform("uTilt", tilt.smoothX, tilt.smoothY)
                        shader.setFloatUniform("uRip0", d[0], d[1], d[2], d[3])
                        shader.setFloatUniform("uRip1", d[4], d[5], d[6], d[7])
                        shader.setFloatUniform("uRip2", d[8], d[9], d[10], d[11])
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
                        colors = if (nightPool) {
                            listOf(Color(0xFF041020), Color(0xFF0D2F4C))
                        } else {
                            listOf(Color(0xFF083959), Color(0xFF15698C))
                        },
                    ),
                )
            }

            val fontSizePx = (h * 0.62f).coerceAtMost(w * 0.28f)
            textPaint.textSize = fontSizePx
            val fm = textPaint.fontMetrics
            val baselineY = h * 0.44f - (fm.ascent + fm.descent) * 0.5f
            val gap = fontSizePx * 0.295f

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.drawText(hh[0].toString(), w * 0.305f - gap, baselineY, textPaint)
                nc.drawText(hh[1].toString(), w * 0.305f + gap, baselineY, textPaint)
                nc.drawText(mm[0].toString(), w * 0.695f - gap, baselineY, textPaint)
                nc.drawText(mm[1].toString(), w * 0.695f + gap, baselineY, textPaint)
            }

            val colA = 0.42f + 0.58f * (0.5f + 0.5f * cos(secF * ATELIER_TWO_PI))
            val r = fontSizePx * 0.044f
            val cCol = Color.White.copy(alpha = colA)
            drawCircle(cCol, radius = r, center = Offset(w * 0.50f, h * 0.44f - fontSizePx * 0.145f))
            drawCircle(cCol, radius = r, center = Offset(w * 0.50f, h * 0.44f + fontSizePx * 0.145f))
        }

        // Bottom-Left Metadata
        AtelierMetaStrip(
            time = time,
            battery = battery,
            settings = settings,
            inkColor = Color(0xFFF2FAFF),
            boltColor = Color(0xFFA8F0FF),
            fontSize = (hDp.value * 0.031f).coerceIn(10f, 16f).sp,
            shadowColor = Color(0x70001628),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = wDp * 0.055f, bottom = hDp * 0.134f),
        )

        // Bottom-Right Music Controls + Day/Night Pool Switcher Dot
        AtelierMusicControls(
            media = media,
            inkColor = Color.White,
            playBgColor = Color.White.copy(alpha = 0.14f),
            playBorderColor = Color.White.copy(alpha = 0.22f),
            buttonSize = (hDp * 0.092f).coerceIn(24.dp, 40.dp),
            animate = animate,
            onToggleVariant = { nightPool = !nightPool },
            variantDotColor = if (nightPool) Color(0xFF4CA8D8) else Color(0xFF0A1E34),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = wDp * 0.052f, bottom = hDp * 0.075f),
        )
    }
}
