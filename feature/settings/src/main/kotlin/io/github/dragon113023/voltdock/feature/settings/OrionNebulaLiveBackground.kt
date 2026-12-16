package io.github.dragon113023.voltdock.feature.settings

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import java.lang.ref.SoftReference
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// =================================================================================================
// VoltDock Permanent Live Background — Flowing Orion Nebula (Preview 2 · 暖金霞云 · 竖幅倒映)
// Locked parameters approved by user:
//   - Source: Hubble Orion Nebula (1024×576 `R.drawable.bg_orion_nebula`)
//   - Framing: +90° portrait panoramic cover (uPan = 0%, ~85% nebula coverage, crisp 0px blur, 0% scrim)
//   - Flow: Dual-phase divergence-free curl advection (flowAmp = 62%, flowRate = 0.052 cycles/s)
//   - Stardust: Dual-depth drifting cosmic stardust & twinkling star glints (dust = 55%)
//   - 100% phase-locked via shared `liveTimeSec` with `LIQUID_GLASS_ORION_CRYSTAL_CARD_AGSL` so every
//     `GlassCard` refracts and frosts the exact flowing Orion Nebula passing directly behind it!
// =================================================================================================

private val OrionVoidFallbackColor = Color(0xFF06070C)

/**
 * Process-level soft cache so recreating SettingsScreen or switching configuration
 * never synchronously re-decodes the 1024x576 lossless nebula bitmap on the main thread.
 */
private object OrionNebulaBitmapCache {
    @Volatile
    private var cached: SoftReference<Bitmap>? = null

    fun getOrDecode(context: android.content.Context): Bitmap? {
        cached?.get()?.let { existing ->
            if (!existing.isRecycled) return existing
        }
        return synchronized(this) {
            cached?.get()?.let { existing ->
                if (!existing.isRecycled) return@synchronized existing
            }
            val decoded = runCatching {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inScaled = false
                }
                BitmapFactory.decodeResource(context.applicationContext.resources, R.drawable.bg_orion_nebula, opts)
            }.getOrNull()
            if (decoded != null) {
                cached = SoftReference(decoded)
            }
            decoded
        }
    }
}

private const val ORION_NEBULA_FLOW_AGSL = """
uniform shader nebulaTex;
uniform float2 iResolution;
uniform float2 iImgSize;
uniform float  iTime;
// Frame-constant uniforms hoisted to CPU:
// iFrameA = (fitScale, driftX, driftY, tSlow)
// iFrameB = (p0Factor, p1Factor, wBlend, viewAspect)
uniform float4 iFrameA;
uniform float4 iFrameB;

// Exact analytic curl of psi(p, tSlow) — 6 trig ops instead of 16 finite-difference trig ops per pixel!
float2 curlFlow(float2 p, float tSlow) {
    float ax = p.x * 3.4 + tSlow * 0.22;
    float ay = p.y * 2.9 - tSlow * 0.17;
    float argB = (p.x * 5.6 - p.y * 4.8) + 1.3 + tSlow * 0.14;
    float argC = (p.x * 8.4 + p.y * 7.2) - 0.9 - tSlow * 0.11;

    float sinAx = sin(ax);
    float cosAx = cos(ax);
    float sinAy = sin(ay);
    float cosAy = cos(ay);
    float cosB  = cos(argB);
    float sinC  = sin(argC);

    float dPsiDx = 3.4 * cosAx * cosAy + 2.8 * cosB - 2.184 * sinC;
    float dPsiDy = -2.9 * sinAx * sinAy - 2.4 * cosB - 1.872 * sinC;
    return float2(dPsiDy, -dPsiDx) * 0.42 + float2(0.42, 0.58);
}

float hash21(float2 p) {
    p = fract(p * float2(234.34, 435.345));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

half3 starDustLayer(float2 screenUv, float aspect, float t, float scale, float speed, float seedOffset) {
    float2 p = float2(screenUv.x * aspect, screenUv.y);
    p -= float2(0.018, 0.026) * t * speed;
    float2 ps = p * scale;
    float2 gv = fract(ps) - 0.5;
    float2 id = floor(ps) + seedOffset;
    float n = hash21(id);
    if (n < 0.72) return half3(0.0);

    float2 offs = float2(hash21(id + 13.7), hash21(id + 41.2)) - 0.5;
    float2 d = gv - offs * 0.68;
    float distSq = dot(d, d);
    // Early-out outside visible halo reach (at dist=0.374, halo < 0.0013 -> below 8-bit quantization)
    if (distSq > 0.14) return half3(0.0);

    float dist = sqrt(distSq);
    float twinkle = 0.45 + 0.55 * sin(t * (1.2 + fract(n * 19.3) * 2.2) + n * 48.0);
    float core = exp(-distSq * 165.0);
    float halo = exp(-dist * 14.0) * 0.24;
    float lum = (core + halo) * twinkle * smoothstep(0.72, 0.99, n);

    float hue = fract(n * 7.13);
    half3 col = mix(half3(0.76, 0.88, 1.0), half3(1.0, 0.84, 0.72), half(hue));
    col = mix(col, half3(0.98, 0.72, 0.92), half(smoothstep(0.65, 1.0, hue) * 0.5));
    return col * half(lum);
}

half3 sampleNebula(float2 uvNorm) {
    float2 px = clamp(uvNorm, float2(0.001), float2(0.999)) * iImgSize;
    return nebulaTex.eval(px).rgb;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0));
    float viewAspect = iFrameB.w;
    float invImgAspect = iImgSize.y / max(iImgSize.x, 1.0);

    // Exact Preview 2 (+90 deg portrait panoramic framing, uPan = 0%)
    float2 centered = (uv - 0.5) * float2(viewAspect, 1.0);
    float2 rotP = float2(-centered.y, centered.x);

    float fitScale = iFrameA.x;
    float2 imgUv = float2(rotP.x * invImgAspect, rotP.y) * fitScale + 0.5 + iFrameA.yz;

    // Dual-phase curl-flow nebula advection (62% flowAmp, 0.052 flowRate -> zero loop seam!)
    float2 vel = curlFlow(imgUv, iFrameA.w);

    half3 c0 = sampleNebula(imgUv - vel * iFrameB.x);
    half3 c1 = sampleNebula(imgUv - vel * iFrameB.y);
    half3 color = mix(c0, c1, half(iFrameB.z));

    // Subtle organic luminescent shimmer across ionized nebula filaments
    half luma = dot(color, half3(0.299, 0.587, 0.114));
    float waveGlow = sin(uv.x * 4.2 - uv.y * 5.0 + iTime * 0.42) * 0.5 + 0.5;
    half glowBoost = half(1.0 + (waveGlow - 0.45) * 0.13 * smoothstep(0.14, 0.68, float(luma)) * 0.868);
    color *= glowBoost;

    // Delicate dual-depth cosmic stardust motes (55% density)
    half3 d1 = starDustLayer(uv, viewAspect, iTime, 9.0, 1.0, 1.0);
    half3 d2 = starDustLayer(uv, viewAspect, iTime, 15.5, 0.55, 73.0);
    color += (d1 * half(0.72) + d2 * half(0.48)) * half(0.55);

    return half4(clamp(color, half3(0.0), half3(1.0)), half(1.0));
}
"""

/**
 * Decodes the bundled lossless 1024×576 Hubble Orion Nebula artwork once and caches it
 * in memory for both [OrionNebulaLiveBackground] and `LiquidGlassSkillCard` AGSL shaders.
 */
@Composable
fun rememberOrionNebulaBitmap(): Bitmap? {
    val context = LocalContext.current
    return remember(context.applicationContext) {
        OrionNebulaBitmapCache.getOrDecode(context)
    }
}

/**
 * Full-bleed live animated Flowing Orion Nebula background (0px blur, 0% scrim, +90° portrait
 * panoramic framing, dual-phase curl-flow advection, dual-depth cosmic stardust) synchronized 1:1
 * with `LIQUID_GLASS_ORION_CRYSTAL_CARD_AGSL` via [liveTimeSec] and [liveFrameTick].
 */
@Composable
fun OrionNebulaLiveBackground(
    nebulaBitmap: Bitmap?,
    liveTimeSec: () -> Float,
    liveFrameTick: () -> Long,
    modifier: Modifier = Modifier,
) {
    val bitmapShader = remember(nebulaBitmap) {
        if (nebulaBitmap != null && !nebulaBitmap.isRecycled && nebulaBitmap.width > 0 && nebulaBitmap.height > 0) {
            BitmapShader(nebulaBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        } else {
            null
        }
    }

    val nebulaShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(ORION_NEBULA_FLOW_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    // Bind static input texture & image dimensions once instead of every frame (0 per-frame JNI shader binds!)
    val nebulaBrush = remember(nebulaShader, bitmapShader, nebulaBitmap) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            nebulaShader != null &&
            bitmapShader != null &&
            nebulaBitmap != null &&
            !nebulaBitmap.isRecycled
        ) {
            nebulaShader.setInputShader("nebulaTex", bitmapShader)
            nebulaShader.setFloatUniform(
                "iImgSize",
                nebulaBitmap.width.toFloat(),
                nebulaBitmap.height.toFloat(),
            )
            ShaderBrush(nebulaShader)
        } else {
            null
        }
    }

    val fallbackImageBitmap = remember(nebulaBitmap, nebulaBrush) {
        if (nebulaBrush == null && nebulaBitmap != null && !nebulaBitmap.isRecycled) {
            nebulaBitmap.asImageBitmap()
        } else {
            null
        }
    }

    // Precomputed starfield seeds for API 26–32 fallback (avoids 48 trig calls/frame)
    val fallbackStars = remember(fallbackImageBitmap) {
        if (fallbackImageBitmap != null) {
            FloatArray(24 * 4) { idx ->
                val i = idx / 4
                val seed = i * 19.37f
                when (idx % 4) {
                    0 -> sin(seed) * 0.5f + 0.5f
                    1 -> cos(seed * 1.7f) * 0.5f + 0.5f
                    2 -> 1.2f + (i % 5) * 0.35f
                    else -> 1.1f + (i % 3) * 0.65f
                }
            }
        } else {
            null
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val tick = liveFrameTick()
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val t = liveTimeSec()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            nebulaBitmap != null &&
            !nebulaBitmap.isRecycled &&
            nebulaShader != null &&
            nebulaBrush != null
        ) {
            val viewAspect = w / max(h, 1f)
            val imgAspect = nebulaBitmap.width.toFloat() / max(nebulaBitmap.height.toFloat(), 1f)
            val breath = 1.08f + 0.018f * sin(t * 0.22f)
            val fitScale = min(imgAspect, 1f / max(viewAspect, 0.001f)) / breath
            val driftX = sin(t * 0.14f) * 0.009f
            val driftY = cos(t * 0.11f) * 0.008f
            val tSlow = t * 0.35f

            val amp = 0.62f * 0.048f
            val cyc = t * 0.052f
            val p0 = cyc - floor(cyc)
            val cycHalf = cyc + 0.5f
            val p1 = cycHalf - floor(cycHalf)
            val tri = abs(2f * p0 - 1f)
            val wBlend = tri * tri * (3f - 2f * tri)
            val p0Factor = (p0 - 0.5f) * amp
            val p1Factor = (p1 - 0.5f) * amp

            nebulaShader.setFloatUniform("iResolution", w, h)
            nebulaShader.setFloatUniform("iTime", t)
            nebulaShader.setFloatUniform("iFrameA", fitScale, driftX, driftY, tSlow)
            nebulaShader.setFloatUniform("iFrameB", p0Factor, p1Factor, wBlend, viewAspect)
            // Opaque AGSL fill covers 100% of pixels — no underlying void overdraw needed!
            drawRect(brush = nebulaBrush)
            return@Canvas
        }

        // Only paint fallback void when AGSL shader is unavailable
        drawRect(color = OrionVoidFallbackColor)

        // Clean API 26–32 fallback: +90° rotated Orion Nebula cover crop with gentle cosmic breathing + stardust
        if (fallbackImageBitmap != null) {
            val iw = fallbackImageBitmap.width.toFloat().coerceAtLeast(1f)
            val ih = fallbackImageBitmap.height.toFloat().coerceAtLeast(1f)
            val breath = 1.08f + 0.018f * sin(t * 0.22f)
            val scale = max(w / ih, h / iw) * breath
            val drawW = (iw * scale).roundToInt()
            val drawH = (ih * scale).roundToInt()
            val swayX = sin(t * 0.14f) * w * 0.012f
            val swayY = cos(t * 0.11f) * h * 0.010f

            withTransform({
                translate(left = w * 0.5f + swayX, top = h * 0.5f + swayY)
                rotate(degrees = 90f, pivot = Offset.Zero)
            }) {
                drawImage(
                    image = fallbackImageBitmap,
                    dstOffset = IntOffset(-drawW / 2, -drawH / 2),
                    dstSize = IntSize(drawW, drawH),
                )
            }

            // Subtle drifting stardust glints
            val stars = fallbackStars
            if (stars != null) {
                for (i in 0 until 24) {
                    val b = i * 4
                    val baseX = stars[b] - t * 0.012f
                    val baseY = stars[b + 1] - t * 0.018f
                    val sx = (((baseX % 1f) + 1f) % 1f) * w
                    val sy = (((baseY % 1f) + 1f) % 1f) * h
                    val twinkle = 0.22f + 0.55f * (0.5f + 0.5f * sin(t * stars[b + 2] + i * 19.37f))
                    drawCircle(
                        color = Color(0xFFF5E6FF).copy(alpha = min(twinkle * 0.55f, 0.7f)),
                        radius = stars[b + 3] * density,
                        center = Offset(sx, sy),
                    )
                }
            }
        }
    }
}
