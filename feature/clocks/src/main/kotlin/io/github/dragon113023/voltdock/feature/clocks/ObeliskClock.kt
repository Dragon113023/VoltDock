package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.BlurMaskFilter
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
import androidx.compose.ui.geometry.Size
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
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private const val OBELISK_AGSL = """
uniform shader content;
uniform float2 uRes;
uniform float  uTime;
uniform float2 uLightDir;
uniform float  uDark;
uniform float  uBat;
uniform float  uCharging;
uniform float  uWatts;
uniform float  uEnergy;
uniform float  uBass;
uniform float  uPlaying;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453);
}

float sampleH(float2 uvPos) {
    if (uvPos.x < 0.0 || uvPos.x > 1.0 || uvPos.y < 0.0 || uvPos.y > 1.0) return 0.0;
    float2 px = float2(uvPos.x * uRes.x, (1.0 - uvPos.y) * uRes.y);
    return float(content.eval(clamp(px, float2(0.5), uRes - float2(0.5))).a);
}

half4 main(float2 fragCoord) {
    float aspect = uRes.x / max(1.0, uRes.y);
    float2 uv = float2(fragCoord.x / max(1.0, uRes.x), 1.0 - fragCoord.y / max(1.0, uRes.y));

    float grain = (hash(floor(fragCoord)) - 0.5) * mix(0.022, 0.016, uDark);

    float3 wallDay   = float3(0.922, 0.908, 0.882);
    float3 monoDay   = float3(0.958, 0.946, 0.924);
    float3 shadDay   = float3(0.680, 0.658, 0.625);

    float3 wallNight = float3(0.044, 0.047, 0.055);
    float3 monoNight = float3(0.085, 0.090, 0.104);
    float3 shadNight = float3(0.008, 0.009, 0.012);

    float3 wallBase = mix(wallDay, wallNight, uDark);
    float3 monoBase = mix(monoDay, monoNight, uDark);
    float3 shadTint = mix(shadDay, shadNight, uDark);

    float h = sampleH(uv);
    float2 px = float2(1.0 / max(1.0, uRes.x), 1.0 / max(1.0, uRes.y)) * 2.4;
    float gx = sampleH(uv + float2(px.x, 0.0)) - sampleH(uv - float2(px.x, 0.0));
    float gy = sampleH(uv + float2(0.0, px.y)) - sampleH(uv - float2(0.0, px.y));
    float2 grad = float2(gx, gy);

    // 22-step soft-penumbra architectural long-shadow raymarch
    float2 marchStep = float2(uLightDir.x / aspect, uLightDir.y);
    float shadowAcc = 0.0;
    float aoAcc = 0.0;
    if (h < 0.96) {
        float totalDist = 0.21;
        for (int i = 1; i <= 22; i++) {
            float fi = float(i) / 22.0;
            float sh = sampleH(uv + marchStep * (fi * totalDist));
            float weight = pow(max(0.0001, 1.0 - fi), 1.15);
            shadowAcc = max(shadowAcc, sh * weight);
        }
        for (int j = 0; j < 6; j++) {
            float a = float(j) * 1.0472;
            float2 off = float2(cos(a) / aspect, sin(a)) * 0.011;
            aoAcc += sampleH(uv + off);
        }
        aoAcc = clamp(aoAcc / 6.0, 0.0, 1.0);
    }

    float2 pCentered = (uv - 0.5) * float2(aspect, 1.0);
    float lightFalloff = dot(pCentered, uLightDir) * 0.16;
    float3 wallCol = wallBase + float3(1.0, 0.96, 0.90) * lightFalloff * mix(0.28, 0.12, uDark);

    float shadowFactor = clamp(shadowAcc * mix(0.92, 0.96, uDark) + aoAcc * 0.22, 0.0, 1.0);
    wallCol = mix(wallCol, shadTint, shadowFactor);

    float bevelDot = dot(normalize(grad + float2(0.00001)), uLightDir) * smoothstep(0.01, 0.35, length(grad));
    float3 sunRimCol = mix(float3(1.0, 0.97, 0.91), float3(0.92, 0.95, 1.0), uDark * 0.35);
    float3 monoCol = monoBase
        + sunRimCol * max(0.0, bevelDot) * mix(0.16, 0.34, uDark)
        - float3(0.25, 0.24, 0.22) * max(0.0, -bevelDot) * mix(0.45, 0.30, uDark)
        + float3(lightFalloff * mix(0.10, 0.05, uDark));

    float3 col = mix(wallCol, monoCol, smoothstep(0.25, 0.72, h));

    // Tadao Ando central vertical architectural battery light-slit
    float slitX = 0.50;
    float slitTop = 0.805;
    float slitBot = 0.235;
    float slitH = slitTop - slitBot;
    float slitT = clamp((uv.y - slitBot) / slitH, 0.0, 1.0);
    float inSlitY = step(slitBot, uv.y) * step(uv.y, slitTop);
    float dxSlit = abs(uv.x - slitX) * aspect;

    float groove = smoothstep(0.013, 0.004, dxSlit) * inSlitY;
    col = mix(col, mix(float3(0.56, 0.54, 0.50), float3(0.012, 0.013, 0.016), uDark), groove * 0.85);

    float litMask = smoothstep(uBat + 0.006, uBat - 0.006, slitT) * inSlitY;
    float slitCore = smoothstep(0.0065, 0.0018, dxSlit) * litMask;
    float chargeBreath = 1.0 + uCharging * (0.14 * sin(uTime * (2.4 + uWatts * 3.0)));

    float slitYDist = max(0.0, max(slitBot - uv.y, uv.y - (slitBot + slitH * uBat)));
    float spillDist = length(float2(dxSlit * 0.95, slitYDist * 1.1));
    float lightSpill = exp(-spillDist * 8.5) * chargeBreath;

    float3 slitLightCol = uBat < 0.20
        ? float3(1.0, 0.34, 0.22)
        : mix(float3(1.0, 0.72, 0.34), float3(1.0, 0.82, 0.48), uDark * 0.5);

    col += slitLightCol * lightSpill * mix(0.22, 0.44, uDark);
    col = mix(col, mix(slitLightCol * 1.35, float3(1.0, 0.97, 0.90), 0.55), slitCore * chargeBreath);

    // Subtle acoustic floor light-thread
    float lineY = 0.132;
    float waveY = lineY + uPlaying * sin(uv.x * 26.0 - uTime * 4.5) * (0.003 + uBass * 0.007) * sin(uv.x * 3.14159);
    float dWave = abs(uv.y - waveY);
    float inSpan = smoothstep(0.04, 0.10, uv.x) * smoothstep(0.96, 0.90, uv.x);
    float thread = smoothstep(0.0030, 0.0006, dWave) * inSpan;
    float3 threadCol = mix(float3(0.18, 0.17, 0.16), float3(0.86, 0.84, 0.78), uDark);
    col = mix(col, threadCol, thread * (0.16 + uPlaying * (0.28 + uEnergy * 0.30)));

    col += float3(grain);
    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

/**
 * 06 · OBELISK (光影石碑)
 * Tadao Ando inspired extruded architectural numerals with real-time 2D raymarched soft-penumbra
 * directional sun shadows, central vertical glowing battery light-slit, and Warm Travertine /
 * Obsidian Basalt material toggle.
 */
@Composable
fun ObeliskClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val tilt = rememberAtelierTilt(animate)
    val media = rememberAtelierMedia(animate)
    var darkGallery by remember { mutableStateOf(false) }
    val darkBlend by animateFloatAsState(
        targetValue = if (darkGallery) 1f else 0f,
        animationSpec = tween(420),
        label = "obeliskDark",
    )

    val (hh, mm) = formatClockHourMinute(time, settings)
    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)
    val wattsNorm = (battery.estimatedWatts / 120f).coerceIn(0f, 1f)
    val dayFrac = computeDayFraction(time)

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createSafeRuntimeShader(OBELISK_AGSL)
        } else null
    }
    val maskPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.WHITE
            maskFilter = BlurMaskFilter(3.5f, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val fallbackShadowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.argb(72, 95, 88, 78)
            maskFilter = BlurMaskFilter(22f, BlurMaskFilter.Blur.NORMAL)
        }
    }

    val inkColor = lerpColorRgb(Color(0xFF181818), Color(0xFFF0EFEA), darkBlend)
    val bgFallback = lerpColorRgb(Color(0xFFECE8E0), Color(0xFF0C0D10), darkBlend)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(bgFallback),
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
                        val sunAngle = (0.72f * PI.toFloat()) - dayFrac * 0.85f * PI.toFloat() +
                            sin(t * 0.22f) * 0.12f - tilt.smoothX * 0.58f
                        val lx = cos(sunAngle)
                        val ly = max(0.28f, sin(sunAngle) * 0.85f + 0.35f - tilt.smoothY * 0.32f)
                        val len = hypot(lx, ly).coerceAtLeast(0.001f)

                        shader.setFloatUniform("uRes", size.width, size.height)
                        shader.setFloatUniform("uTime", t)
                        shader.setFloatUniform("uLightDir", lx / len, ly / len)
                        shader.setFloatUniform("uDark", darkBlend)
                        shader.setFloatUniform("uBat", batFrac)
                        shader.setFloatUniform("uCharging", if (battery.isCharging) 1f else 0f)
                        shader.setFloatUniform("uWatts", wattsNorm)
                        shader.setFloatUniform("uEnergy", media.energy(t))
                        shader.setFloatUniform("uBass", media.bass(t))
                        shader.setFloatUniform("uPlaying", if (media.isPlaying) 1f else 0f)
                        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
                    } else {
                        renderEffect = null
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            val fontSizePx = (h * 0.72f).coerceAtMost(w * 0.31f)
            val gap = fontSizePx * 0.280f
            val useAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null

            maskPaint.textSize = fontSizePx
            val fm = maskPaint.fontMetrics
            val baselineY = h * 0.47f - (fm.ascent + fm.descent) * 0.5f

            if (!useAgsl) {
                // Clean architectural shadow & light-slit fallback for API 26-32
                fallbackShadowPaint.textSize = fontSizePx
                drawIntoCanvas { c ->
                    val nc = c.nativeCanvas
                    val ox = -h * 0.035f
                    val oy = h * 0.045f
                    nc.drawText(hh[0].toString(), w * 0.270f - gap + ox, baselineY + oy, fallbackShadowPaint)
                    nc.drawText(hh[1].toString(), w * 0.270f + gap + ox, baselineY + oy, fallbackShadowPaint)
                    nc.drawText(mm[0].toString(), w * 0.730f - gap + ox, baselineY + oy, fallbackShadowPaint)
                    nc.drawText(mm[1].toString(), w * 0.730f + gap + ox, baselineY + oy, fallbackShadowPaint)
                }
                val slitTop = h * 0.195f
                val slitBot = h * 0.765f
                val litTop = slitBot - (slitBot - slitTop) * batFrac
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFE7A8), Color(0xFFFFB84D))),
                    topLeft = Offset(w * 0.50f - 3f, litTop),
                    size = Size(6f, slitBot - litTop),
                )
            }

            maskPaint.color = if (useAgsl) {
                android.graphics.Color.WHITE
            } else {
                if (darkGallery) android.graphics.Color.rgb(24, 26, 30) else android.graphics.Color.rgb(246, 243, 237)
            }
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.drawText(hh[0].toString(), w * 0.270f - gap, baselineY, maskPaint)
                nc.drawText(hh[1].toString(), w * 0.270f + gap, baselineY, maskPaint)
                nc.drawText(mm[0].toString(), w * 0.730f - gap, baselineY, maskPaint)
                nc.drawText(mm[1].toString(), w * 0.730f + gap, baselineY, maskPaint)
            }
        }

        // Bottom-Left Architectural Plinth Metadata
        AtelierMetaStrip(
            time = time,
            battery = battery,
            settings = settings,
            inkColor = inkColor,
            boltColor = if (darkGallery) Color(0xFFFFCA7A) else Color(0xFFC86D14),
            fontSize = (hDp.value * 0.031f).coerceIn(10f, 16f).sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = wDp * 0.052f, bottom = hDp * 0.044f),
        )

        // Bottom-Right Music Controls + Stone/Basalt Material Switcher Dot
        AtelierMusicControls(
            media = media,
            inkColor = inkColor,
            playBgColor = inkColor.copy(alpha = 0.08f),
            playBorderColor = inkColor.copy(alpha = 0.16f),
            buttonSize = (hDp * 0.088f).coerceIn(22.dp, 38.dp),
            animate = animate,
            onToggleVariant = { darkGallery = !darkGallery },
            variantDotColor = if (darkGallery) Color(0xFFEBE7DE) else Color(0xFF1D1F24),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = wDp * 0.052f, bottom = hDp * 0.036f),
        )
    }
}
