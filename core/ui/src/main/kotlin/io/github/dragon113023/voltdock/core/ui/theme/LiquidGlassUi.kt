package io.github.dragon113023.voltdock.core.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Typeface
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

// =================================================================================================
// 1. AGSL SHADERS — Faithful Android 13+ ports of `bilalgursen/liquid-glass` (`engine.ts`)
// =================================================================================================

/**
 * Authentic `GlassCard` shader ported from `bilalgursen/liquid-glass` (`engine.ts` lines 1098-1125,
 * `components.md` line 1485):
 * - Radial rim pull (`radial = 0.065`) bending colour behind the `28dp` rounded perimeter inward
 *   toward the card's centre as `(1 - |d| / band)^bendCurve`
 * - 16-tap golden-angle spiral Gaussian frost (`blur = 3dp`) strictly inside the rounded box SDF
 * - `1.5x` vivid colour boost + `0.85` crisp light-mode white tint (no fake hard edge stroke!)
 * - Runs statically via `RenderEffect` (0% idle GPU cost!).
 */
private const val LIQUID_GLASS_CARD_AGSL = """
uniform shader content;
uniform float2 iResolution;
uniform float  iRadius;
uniform float  iBlurPx;
uniform float  iTint;
uniform float  iDensity;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 radialBend(float2 q, float d, float2 halfSz, float radialPx) {
    float band = max(min(halfSz.x, halfSz.y) * 0.44, 1.0);
    float ratio = clamp(1.0 - abs(d) / band, 0.0, 1.0);
    float k = pow(ratio, 2.35) * (1.0 - smoothstep(-0.5 * iDensity, 1.5 * iDensity, d));
    return -q / max(length(q), 1e-4) * k * radialPx;
}

float3 sampleBackdrop(float2 pos, float2 maxCoord) {
    half4 c = content.eval(clamp(pos, float2(0.5), maxCoord));
    return float3(c.rgb) + float3(0.961, 0.961, 0.961) * (1.0 - float(c.a));
}

half4 main(float2 fragCoord) {
    float2 halfSz = iResolution * 0.5;
    float2 q = fragCoord - halfSz;
    float r = min(iRadius, min(halfSz.x, halfSz.y));
    float dq = sdRoundRect(q, halfSz, r);
    if (dq > 1.5) {
        return half4(0.0);
    }

    float2 maxCoord = max(iResolution - float2(1.0), float2(1.0));
    // Exact 6.5% radial rim pull from liquid-glass GlassCard
    float radialPx = max(iResolution.x, iResolution.y) * 0.065;
    float sigma = max(iBlurPx, 0.5);

    // 16-tap golden-angle spiral Gaussian frost inside the card SDF (exact engine.ts frostedRadial!)
    float3 sum = float3(0.0);
    float total = 0.0;
    for (int i = 0; i < 16; i++) {
        float f = float(i) + 0.5;
        float rad = sqrt(f / 16.0) * 2.4 * sigma;
        float ang = f * 2.39996323;
        float2 tap = q + rad * float2(cos(ang), sin(ang));
        float dt = sdRoundRect(tap, halfSz, r);
        float w = exp(-0.5 * rad * rad / (sigma * sigma)) * step(dt, 0.0);
        float2 bentPos = halfSz + tap + radialBend(tap, dt, halfSz, radialPx);
        sum += sampleBackdrop(bentPos, maxCoord) * w;
        total += w;
    }

    float3 frosted = total > 1e-4
        ? sum / total
        : sampleBackdrop(halfSz + q + radialBend(q, dq, halfSz, radialPx), maxCoord);

    // Exact 1.5x colour vividness boost + light-mode 0.85 white frost tint
    float luma = dot(frosted, float3(0.2126, 0.7152, 0.0722));
    float3 vivid = clamp(mix(float3(luma), frosted, 1.5), 0.0, 1.0);
    float3 glass = mix(vivid, float3(1.0), clamp(iTint, 0.0, 1.0));

    // Subtle crystal depth at very outer edge (soft optical bevel, no hard fake line on light glass)
    float edgeSoft = smoothstep(-10.0 * iDensity, 0.0, dq);
    glass = mix(glass, float3(1.0), edgeSoft * 0.16);

    float aa = 1.0 - smoothstep(-0.75, 0.75, dq);
    return half4(half3(clamp(glass, 0.0, 1.0) * aa), half(aa));
}
"""

/**
 * Authentic `GlassButton` & `GlassButtonGroup` surface optics shader (`engine.ts` light-mode
 * tinted & clear crystal button body):
 * - Analytical rounded pill / box dome bevel height field `h = sqrt(1 - (1 - t)^2)`
 * - Soft cool-gray inner meniscus curve (top & left), luminous bottom bounce, Fresnel glow
 * - Razor-crisp directional studio specular rim (brightest top-left & bottom-right)
 * - Live interactive touch-point radial light (`uGlow`: `exp(-dot(gd, gd))`) centered right at the
 *   user's touch coordinates inside the glass body!
 */
private const val LIQUID_GLASS_CONTROL_AGSL = """
uniform float2 iResolution;
uniform float  iRadius;
uniform float  iDensity;
uniform float4 iTintColor; // rgb + alpha (e.g. white tinted glass)
uniform float2 iGlowPos;   // touch position in px
uniform float  iGlowPower; // 0..1 press glow strength

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 rectGrad(float2 p, float2 b, float r) {
    float2 inner = max(b - float2(r), float2(0.0));
    float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 q = abs(p) - inner;
    if (q.x > 0.0 || q.y > 0.0) {
        return normalize(s * max(q, 0.0) + float2(1e-5));
    }
    return q.x > q.y ? float2(s.x, 0.0) : float2(0.0, s.y);
}

half4 main(float2 fragCoord) {
    float2 halfSz = iResolution * 0.5;
    float2 local = fragCoord - halfSz;
    float r = min(iRadius, min(halfSz.x, halfSz.y));
    float dist = sdRoundRect(local, halfSz, r);
    float mask = 1.0 - smoothstep(-0.75, 0.75, dist);
    if (mask <= 0.001) {
        return half4(0.0);
    }

    float bevel = min(min(halfSz.x, halfSz.y) * 0.85, 18.0 * iDensity);
    float tDome = clamp(-dist / max(bevel, 1.0), 0.0, 1.0);
    float h = sqrt(max(0.0, 1.0 - (1.0 - tDome) * (1.0 - tDome)));
    float2 dir = rectGrad(local, halfSz, r);
    float nz = clamp(h, 0.0, 1.0);

    float up = clamp(-dir.y, 0.0, 1.0);
    float down = clamp(dir.y, 0.0, 1.0);
    float left = clamp(-dir.x, 0.0, 1.0);
    float right = clamp(dir.x, 0.0, 1.0);

    // Base glass tint + subtle vertical crystal luminance gradient
    float3 col = iTintColor.rgb;
    float vGrad = clamp((local.y / max(halfSz.y, 1.0)) * 0.5 + 0.5, 0.0, 1.0);
    col *= mix(1.0, 0.962, vGrad);

    // Subtle 3D glass meniscus shading along top & left dome curve
    float meniscus = smoothstep(-bevel * 0.52, -0.5 * iDensity, dist)
        * (up * 0.65 + left * 0.45 + right * 0.18) * 0.072;
    col *= (1.0 - meniscus);

    // Luminous bottom inner bounce (gives real liquid thickness!)
    float bottomBounce = smoothstep(-bevel * 0.62, -1.0 * iDensity, dist) * pow(down, 1.6) * 0.085;
    col += float3(1.0) * bottomBounce;

    // Interactive touch-point radial light glow (engine.ts uGlow!)
    if (iGlowPower > 0.005) {
        float glowR = max(min(iResolution.x, iResolution.y) * 0.95, 24.0 * iDensity);
        float2 gd = (fragCoord - iGlowPos) / glowR;
        float glowAt = iGlowPower * exp(-dot(gd, gd));
        col = mix(col, float3(1.0), clamp(glowAt * 0.45, 0.0, 0.45));
        col += float3(1.0) * (glowAt * 0.12);
    }

    // Crisp directional studio rim highlight + Fresnel sheen
    float fresnel = pow(clamp(1.0 - nz, 0.0, 1.0), 4.2);
    float rimW = 1.15 * iDensity;
    float rimLine = 1.0 - smoothstep(0.0, rimW * 1.6, abs(dist + rimW * 1.15));
    float studio = (up * up * 0.85 + left * left * 0.72 + right * right * 0.88 + down * down * 0.92);
    col += float3(1.0) * (rimLine * studio * (0.68 + 0.25 * iGlowPower) + fresnel * 0.14);

    // Fine optical hairline contour separating pure-white glass cleanly on #F5F5F5
    float outerContour = (1.0 - smoothstep(0.0, 1.25 * iDensity, abs(dist + 0.4 * iDensity))) * 0.105;
    col *= (1.0 - outerContour);

    float outA = clamp(iTintColor.a * mask, 0.0, 1.0);
    return half4(half3(clamp(col, 0.0, 1.0) * outA), half(outA));
}
"""

/**
 * Authentic `GlassBadge` curved refractive lens shader (`components.md` line 789-860):
 * - Drawn OVER the scrolling badge text so the curved pill rim genuinely bends & magnifies the
 *   flowing characters as they enter and exit both rounded ends
 * - Vibrant tinted glass face (`tint = 0.82`) + crisp directional studio rim + top liquid sheen.
 */
private const val LIQUID_GLASS_BADGE_AGSL = """
uniform shader content;
uniform float2 iResolution;
uniform float  iDensity;
uniform float4 iBgColor;

float sdPill(float2 p, float2 halfSz) {
    float r = min(halfSz.x, halfSz.y);
    float2 q = abs(p) - (halfSz - float2(r));
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 pillGrad(float2 p, float2 halfSz) {
    float r = min(halfSz.x, halfSz.y);
    float2 b = max(halfSz - float2(r), float2(0.0));
    float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 q = abs(p) - b;
    if (q.x > 0.0 || q.y > 0.0) {
        return normalize(s * max(q, 0.0) + float2(1e-5));
    }
    return q.x > q.y ? float2(s.x, 0.0) : float2(0.0, s.y);
}

half4 main(float2 fragCoord) {
    float2 halfSz = iResolution * 0.5;
    float2 local = fragCoord - halfSz;
    float dist = sdPill(local, halfSz);
    float mask = 1.0 - smoothstep(-0.7, 0.7, dist);
    if (mask <= 0.001) {
        return half4(0.0);
    }

    float bevel = min(halfSz.x, halfSz.y) * 0.92;
    float tDome = clamp(-dist / max(bevel, 1.0), 0.0, 1.0);
    float h = sqrt(max(0.0, 1.0 - (1.0 - tDome) * (1.0 - tDome)));
    float2 dir = pillGrad(local, halfSz);
    float edge = 1.0 - smoothstep(0.0, bevel * 0.62, -dist);

    // Curved lens refraction bending flowing letters around both rounded pill ends (zero top/bottom ghosting!)
    float2 maxCoord = max(iResolution - float2(1.0), float2(1.0));
    float2 magnified = local / (0.14 * h + 1.0);
    float2 bend = float2(-dir.x * (6.8 * iDensity), -dir.y * (1.8 * iDensity)) * pow(edge, 1.75);
    float2 samplePos = clamp(halfSz + magnified + bend, float2(0.5), maxCoord);

    half4 textSample = content.eval(samplePos);
    float3 baseCol = iBgColor.rgb;

    // Slight curved liquid shading across the badge body
    float up = clamp(-dir.y, 0.0, 1.0);
    float down = clamp(dir.y, 0.0, 1.0);
    float3 glass = mix(baseCol * 0.92, baseCol * 1.08, clamp(0.5 - local.y / max(halfSz.y * 2.0, 1.0), 0.0, 1.0));

    // Composite refracted flowing text cleanly inside the glass lens
    float txtAlpha = clamp(float(textSample.a), 0.0, 1.0);
    glass = mix(glass, float3(1.0), txtAlpha * 0.95);

    // Top crystal highlight + studio rim sheen
    float topSheen = smoothstep(-bevel * 0.85, -0.5 * iDensity, dist) * pow(up, 1.8) * 0.34;
    float rimW = 1.0 * iDensity;
    float rimLine = 1.0 - smoothstep(0.0, rimW * 1.5, abs(dist + rimW));
    float studio = up * up * 0.95 + down * down * 0.65 + (dir.x * dir.x) * 0.72;
    glass += float3(1.0) * (topSheen + rimLine * studio * 0.42);

    float outA = mask;
    return half4(half3(clamp(glass, 0.0, 1.0) * outA), half(outA));
}
"""

// =================================================================================================
// 2. AUTHENTIC `liquid-glass` SKILL COMPONENTS (for Home Screen & reusable across app)
// =================================================================================================

private val HeroCardShaderPool: RuntimeShaderPool? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RuntimeShaderPool(LIQUID_GLASS_CARD_AGSL, maxSize = 8)
    } else {
        null
    }
}

private val ControlSurfaceShaderPool: RuntimeShaderPool? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RuntimeShaderPool(LIQUID_GLASS_CONTROL_AGSL, maxSize = 16)
    } else {
        null
    }
}

private val BadgeShaderPool: RuntimeShaderPool? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RuntimeShaderPool(LIQUID_GLASS_BADGE_AGSL, maxSize = 6)
    } else {
        null
    }
}

private val BtnPressScaleSpec = spring<Float>(dampingRatio = 0.48f, stiffness = 360f)
private val BtnPressGlowSpec = spring<Float>(dampingRatio = 0.70f, stiffness = 340f)
private val BtnPullReturnSpec = spring<Offset>(dampingRatio = 0.44f, stiffness = 340f)
private val GroupPressScaleSpec = spring<Float>(dampingRatio = 0.48f, stiffness = 360f)
private val GroupPressGlowSpec = spring<Float>(dampingRatio = 0.68f, stiffness = 340f)
private val GlassCardPressScaleSpec = spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)

private class HeroCardRenderEffectCache {
    var w: Float = -1f
    var h: Float = -1f
    var radiusPx: Float = -1f
    var tint: Float = -1f
    var density: Float = -1f
    var effect: ComposeRenderEffect? = null
}

private class BadgeRenderEffectCache {
    var w: Float = -1f
    var h: Float = -1f
    var density: Float = -1f
    var bgColor: Color = Color.Unspecified
    var effect: ComposeRenderEffect? = null
}

private class BadgeTextMetrics(
    val token: String,
    val tokenWidth: Float,
    val centerBaselineOffset: Float,
)

/**
 * Authentic `GlassCard` (`bilalgursen/liquid-glass` — Verb: Hold):
 * Renders vibrant wallpaper colour bands & floating discs behind a genuine Android 13+ AGSL
 * radial-pull (`6.5%`), 3dp golden-spiral Gaussian frosted (`1.5x` vivid, `85%` light-mode white
 * tint) glass sheet. Stays still under the pointer and runs at 0% idle GPU cost!
 */
@Composable
fun LiquidGlassHeroCard(
    modifier: Modifier = Modifier,
    radius: Dp = MlrTokens.RadiusCardLg,
    tint: Float = 0.85f,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val density = LocalDensity.current
    val cardShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            HeroCardShaderPool?.acquire()
        } else {
            null
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cardShader != null) {
        DisposableEffect(cardShader) {
            onDispose { HeroCardShaderPool?.release(cardShader) }
        }
    }
    val effectCache = remember(cardShader) { HeroCardRenderEffectCache() }

    Box(
        modifier = modifier
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = Color(0x200A0A16),
                spotColor = Color(0x200A0A16),
            )
            .clip(shape),
    ) {
        // Layer 0: LiquidGlass wallpaper bands & hard-edged colour discs refracted by the card rim!
        val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && cardShader != null) {
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) {
                        renderEffect = null
                        return@graphicsLayer
                    }
                    val rPx = radius.toPx()
                    val d = density.density
                    if (effectCache.effect == null ||
                        effectCache.w != w ||
                        effectCache.h != h ||
                        effectCache.radiusPx != rPx ||
                        effectCache.tint != tint ||
                        effectCache.density != d
                    ) {
                        cardShader.setFloatUniform("iResolution", w, h)
                        cardShader.setFloatUniform("iRadius", rPx)
                        cardShader.setFloatUniform("iBlurPx", 3.2.dp.toPx())
                        cardShader.setFloatUniform("iTint", tint)
                        cardShader.setFloatUniform("iDensity", d)
                        effectCache.w = w
                        effectCache.h = h
                        effectCache.radiusPx = rPx
                        effectCache.tint = tint
                        effectCache.density = d
                        effectCache.effect = RenderEffect
                            .createRuntimeShaderEffect(cardShader, "content")
                            .asComposeRenderEffect()
                    }
                    renderEffect = effectCache.effect
                }
        } else {
            Modifier.matchParentSize()
        }

        Box(
            modifier = glassModifier.drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) {
                    return@drawWithCache onDrawBehind {}
                }
                val baseGradient = Brush.linearGradient(
                    0.0f to Color(0xFFF4F8FF),
                    0.35f to Color(0xFFF6F2FF),
                    0.70f to Color(0xFFFFF5F8),
                    1.0f to Color(0xFFF3FBF8),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )
                val minDim = minOf(w, h)
                val disc1Center = Offset(w * 0.08f, h * 0.06f)
                val disc2Center = Offset(w * 0.92f, h * 0.14f)
                val disc3Center = Offset(w * 0.12f, h * 0.96f)
                val disc4Center = Offset(w * 0.94f, h * 0.92f)
                val disc1Color = Color(0xFF0A84FF).copy(alpha = 0.58f)
                val disc2Color = Color(0xFFBF5AF2).copy(alpha = 0.52f)
                val disc3Color = Color(0xFF30D158).copy(alpha = 0.46f)
                val disc4Color = Color(0xFFFF9F0A).copy(alpha = 0.44f)
                val fallbackWhite = Color.White.copy(alpha = 0.86f)

                onDrawBehind {
                    drawRect(brush = baseGradient)
                    drawCircle(color = disc1Color, radius = minDim * 0.42f, center = disc1Center)
                    drawCircle(color = disc2Color, radius = minDim * 0.46f, center = disc2Center)
                    drawCircle(color = disc3Color, radius = minDim * 0.38f, center = disc3Center)
                    drawCircle(color = disc4Color, radius = minDim * 0.40f, center = disc4Center)
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        drawRect(color = fallbackWhite)
                    }
                }
            },
        )

        // Layer 1: Crisp card foreground content (never blurred, stays sharp!)
        content()
    }
}

/**
 * Authentic `GlassButton` (`bilalgursen/liquid-glass` — Verb: Press):
 * - Real AGSL 3D dome bevel, directional studio rim, Fresnel sheen, and live touch-point radial glow
 * - Signature rubber-band gel pull (`pull = true`): dragging slightly pulls the pill along the finger,
 *   stretching gently along the pull axis and swinging back like gel on release!
 * - Zero idle GPU cost and zero per-frame recompositions during press/pull animations.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    tintColor: Color = Color.White,
    pullEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestOnClick by rememberUpdatedState(onClick)

    var pressed by remember { mutableStateOf(false) }
    val boxSize = remember { IntArray(2) }
    var glowPos by remember { mutableStateOf(Offset.Zero) }
    var livePull by remember { mutableStateOf(Offset.Zero) }

    val pullAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val releaseJobHolder = remember { arrayOfNulls<Job>(1) }

    val pressScaleState = animateFloatAsState(
        targetValue = if (pressed) 1.045f else 1f,
        animationSpec = BtnPressScaleSpec,
        label = "lgBtnScale",
    )
    val glowPowerState = animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = BtnPressGlowSpec,
        label = "lgBtnGlow",
    )

    val controlShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ControlSurfaceShaderPool?.acquire()
        } else {
            null
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && controlShader != null) {
        DisposableEffect(controlShader) {
            onDispose { ControlSurfaceShaderPool?.release(controlShader) }
        }
    }

    val maxPullPx = with(density) { 6.5.dp.toPx() }
    val cancelSlopPx = with(density) { 44.dp.toPx() }
    val shape = CircleShape

    Box(
        modifier = modifier
            .height(height)
            .onSizeChanged {
                boxSize[0] = it.width
                boxSize[1] = it.height
            }
            .graphicsLayer {
                val p = livePull
                translationX = p.x
                translationY = p.y
                val invMax = 1f / maxPullPx.coerceAtLeast(1f)
                val stretchX = (abs(p.x) * invMax) * 0.038f - (abs(p.y) * invMax) * 0.020f
                val stretchY = (abs(p.y) * invMax) * 0.038f - (abs(p.x) * invMax) * 0.020f
                val s = pressScaleState.value
                scaleX = s + stretchX
                scaleY = s + stretchY
            }
            .shadow(
                elevation = if (pressed) 14.dp else 9.dp,
                shape = shape,
                ambientColor = Color(0x220E1018),
                spotColor = Color(0x220E1018),
            )
            .clip(shape)
            .pointerInput(pullEnabled, maxPullPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downPos = down.position
                    val pointerId = down.id
                    releaseJobHolder[0]?.cancel()
                    releaseJobHolder[0] = null
                    pressed = true
                    glowPos = downPos
                    down.consume()

                    var inside = true
                    var completed = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                completed = true
                                break
                            }
                            change.consume()
                            val pos = change.position
                            glowPos = pos
                            val dx = pos.x - downPos.x
                            val dy = pos.y - downPos.y
                            inside = pos.x in -cancelSlopPx..(boxSize[0] + cancelSlopPx) &&
                                pos.y in -cancelSlopPx..(boxSize[1] + cancelSlopPx)
                            if (pullEnabled) {
                                val rx = maxPullPx * tanh(dx / (maxPullPx * 2.4f))
                                val ry = maxPullPx * tanh(dy / (maxPullPx * 2.4f))
                                livePull = Offset(rx, ry)
                            }
                        }
                    } finally {
                        pressed = false
                        if (livePull != Offset.Zero) {
                            if (pullEnabled) {
                                val startPull = livePull
                                releaseJobHolder[0]?.cancel()
                                releaseJobHolder[0] = scope.launch {
                                    pullAnim.snapTo(startPull)
                                    pullAnim.animateTo(
                                        targetValue = Offset.Zero,
                                        animationSpec = BtnPullReturnSpec,
                                    ) {
                                        livePull = value
                                    }
                                }
                            } else {
                                livePull = Offset.Zero
                            }
                        }
                    }
                    if (completed && inside) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        latestOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassControlSurfaceCanvas(
            shader = controlShader,
            tintColor = tintColor,
            glowPos = { glowPos },
            glowPower = { glowPowerState.value },
            density = density.density,
            modifier = Modifier.matchParentSize(),
        )
        content()
    }
}

/**
 * Authentic `GlassButtonGroup` (`bilalgursen/liquid-glass` — Verb: Share):
 * Holds 2–5 related actions in ONE shared body of white tinted liquid glass (`44dp` tall).
 * Pressing ANY item inside the group swells and illuminates the whole glass body centered on the
 * touched item, while the items themselves stay plain (no glass-on-glass).
 */
@Composable
fun LiquidGlassButtonGroup(
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    tintColor: Color = Color.White,
    content: @Composable RowScope.(onItemPressChange: (pressed: Boolean, centerXFraction: Float) -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var groupPressed by remember { mutableStateOf(false) }
    var glowXFraction by remember { mutableFloatStateOf(0.5f) }

    val pressScaleState = animateFloatAsState(
        targetValue = if (groupPressed) 1.04f else 1f,
        animationSpec = GroupPressScaleSpec,
        label = "lgGroupScale",
    )
    val glowPowerState = animateFloatAsState(
        targetValue = if (groupPressed) 1f else 0f,
        animationSpec = GroupPressGlowSpec,
        label = "lgGroupGlow",
    )

    val controlShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ControlSurfaceShaderPool?.acquire()
        } else {
            null
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && controlShader != null) {
        DisposableEffect(controlShader) {
            onDispose { ControlSurfaceShaderPool?.release(controlShader) }
        }
    }

    val onItemPressChange = remember {
        { isDown: Boolean, xFrac: Float ->
            groupPressed = isDown
            if (isDown) glowXFraction = xFrac
        }
    }

    val shape = CircleShape
    Box(
        modifier = modifier
            .height(height)
            .onSizeChanged { boxSize = it }
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = if (groupPressed) 14.dp else 9.dp,
                shape = shape,
                ambientColor = Color(0x220E1018),
                spotColor = Color(0x220E1018),
            )
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassControlSurfaceCanvas(
            shader = controlShader,
            tintColor = tintColor,
            glowPos = { Offset(boxSize.width * glowXFraction, boxSize.height * 0.5f) },
            glowPower = { glowPowerState.value },
            density = density.density,
            modifier = Modifier.matchParentSize(),
        )
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            content(onItemPressChange)
        }
    }
}

/**
 * Plain button item inside a [LiquidGlassButtonGroup] — notifies its parent group so the shared
 * glass body swells & lights up from this item's position.
 */
@Composable
fun LiquidGlassButtonGroupItem(
    onClick: () -> Unit,
    centerXFraction: Float,
    onPressChange: (pressed: Boolean, centerXFraction: Float) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val latestOnPressChange by rememberUpdatedState(onPressChange)
    val latestCenterX by rememberUpdatedState(centerXFraction)
    val latestPressed by rememberUpdatedState(isPressed)
    val wasPressedHolder = remember { booleanArrayOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed || wasPressedHolder[0]) {
            wasPressedHolder[0] = isPressed
            latestOnPressChange(isPressed, latestCenterX)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (latestPressed || wasPressedHolder[0]) {
                wasPressedHolder[0] = false
                latestOnPressChange(false, latestCenterX)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(42.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Vertical hairline separator inside a [LiquidGlassButtonGroup] (`GlassButtonGroupSeparator`).
 */
@Composable
fun LiquidGlassButtonGroupSeparator(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(1.dp)
            .height(18.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.09f)),
    )
}

@Composable
private fun LiquidGlassControlSurfaceCanvas(
    shader: RuntimeShader?,
    tintColor: Color,
    glowPos: () -> Offset,
    glowPower: () -> Float,
    density: Float,
    modifier: Modifier = Modifier,
) {
    val shaderBrush = remember(shader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            ShaderBrush(shader)
        } else {
            null
        }
    }
    val fallbackFillBrush = remember(tintColor) {
        Brush.verticalGradient(
            0.0f to tintColor.copy(alpha = 0.94f),
            1.0f to tintColor.copy(alpha = 0.86f),
        )
    }
    val fallbackRimStroke = remember(density) { Stroke(width = density) }
    val fallbackRimColor = remember { Color.White.copy(alpha = 0.85f) }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val r = minOf(w, h) * 0.5f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && shaderBrush != null) {
            val gp = glowPos()
            shader.setFloatUniform("iResolution", w, h)
            shader.setFloatUniform("iRadius", r)
            shader.setFloatUniform("iDensity", density)
            shader.setFloatUniform("iTintColor", tintColor.red, tintColor.green, tintColor.blue, tintColor.alpha)
            shader.setFloatUniform("iGlowPos", gp.x, gp.y)
            shader.setFloatUniform("iGlowPower", glowPower())
            drawRect(brush = shaderBrush)
        } else {
            val cr = CornerRadius(r, r)
            drawRoundRect(
                brush = fallbackFillBrush,
                cornerRadius = cr,
            )
            drawRoundRect(
                color = fallbackRimColor,
                cornerRadius = cr,
                style = fallbackRimStroke,
            )
        }
    }
}

/**
 * Authentic `GlassBadge` (`bilalgursen/liquid-glass` — Verb: Flow, `components.md` line 789):
 * A `22dp × 62dp` curved refractive glass pill whose short word (`LIVE` / `实时`) flows smoothly
 * beneath the glass lens and bends around both rounded ends via Android 13+ AGSL `RenderEffect`.
 * Automatically pauses its animation when [isLive] is false or lifecycle is not RESUMED.
 */
@Composable
fun LiquidGlassBadge(
    text: String,
    isLive: Boolean,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFFFF5A1F),
) {
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isLive, isResumed) {
        if (!isLive || !isResumed) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phase = (phase + dt * 0.42f) % 1f
                }
                lastNanos = nanos
            }
        }
    }

    val badgeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            BadgeShaderPool?.acquire()
        } else {
            null
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && badgeShader != null) {
        DisposableEffect(badgeShader) {
            onDispose { BadgeShaderPool?.release(badgeShader) }
        }
    }
    val effectCache = remember(badgeShader) { BadgeRenderEffectCache() }

    val textSizePx = with(density) { 10.5.sp.toPx() }
    val textPaint = remember(textSizePx) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
            letterSpacing = 0.06f
        }
    }
    val textMetrics = remember(text, textPaint) {
        val token = "$text  ·  "
        val tokenWidth = textPaint.measureText(token).coerceAtLeast(18f)
        val fm = textPaint.fontMetrics
        BadgeTextMetrics(
            token = token,
            tokenWidth = tokenWidth,
            centerBaselineOffset = (fm.ascent + fm.descent) * 0.5f,
        )
    }

    val shape = CircleShape
    Box(
        modifier = modifier
            .width(62.dp)
            .height(22.dp)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = backgroundColor.copy(alpha = 0.35f),
                spotColor = backgroundColor.copy(alpha = 0.35f),
            )
            .clip(shape),
    ) {
        val lensModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && badgeShader != null) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) {
                        renderEffect = null
                        return@graphicsLayer
                    }
                    val d = density.density
                    if (effectCache.effect == null ||
                        effectCache.w != w ||
                        effectCache.h != h ||
                        effectCache.density != d ||
                        effectCache.bgColor != backgroundColor
                    ) {
                        badgeShader.setFloatUniform("iResolution", w, h)
                        badgeShader.setFloatUniform("iDensity", d)
                        badgeShader.setFloatUniform(
                            "iBgColor",
                            backgroundColor.red,
                            backgroundColor.green,
                            backgroundColor.blue,
                            backgroundColor.alpha,
                        )
                        effectCache.w = w
                        effectCache.h = h
                        effectCache.density = d
                        effectCache.bgColor = backgroundColor
                        effectCache.effect = RenderEffect
                            .createRuntimeShaderEffect(badgeShader, "content")
                            .asComposeRenderEffect()
                    }
                    renderEffect = effectCache.effect
                }
        } else {
            Modifier
                .fillMaxSize()
                .background(backgroundColor)
        }

        Canvas(modifier = lensModifier) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val token = textMetrics.token
            val tokenW = textMetrics.tokenWidth
            val offset = -(phase * tokenW)
            val baselineY = h * 0.5f - textMetrics.centerBaselineOffset

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                var x = offset
                while (x < w + tokenW) {
                    native.drawText(token, x, baselineY, textPaint)
                    x += tokenW
                }
            }
        }
    }
}

// =================================================================================================
// 3. EXISTING PRIMITIVES (Preserved intact for Next Alarm card & other screens)
// =================================================================================================

/**
 * Existing frosted glass card preserved intact for `Next Alarm` and secondary cards.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = MlrTokens.RadiusCardMd,
    accentOrbColor: Color = Color(0xFF0A84FF),
    secondaryOrbColor: Color? = null,
    orbIntensity: Float = 0.24f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.978f else 1f,
        animationSpec = GlassCardPressScaleSpec,
        label = "glassCardScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color(0x1F0A0A14),
                spotColor = Color(0x1F0A0A14),
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) {
                    return@drawWithCache onDrawBehind {}
                }
                val rPx = radius.toPx()
                val cr = CornerRadius(rPx, rPx)

                val baseFill = Brush.verticalGradient(
                    0.0f to Color(0xF0FFFFFF),
                    0.55f to Color(0xE6FFFFFF),
                    1.0f to Color(0xDCEFF3F8),
                )

                val primaryOrbCenter = Offset(w * 0.84f, h * 0.88f)
                val primaryOrbRadius = maxOf(w, h) * 0.78f
                val primaryOrb = Brush.radialGradient(
                    0.0f to accentOrbColor.copy(alpha = orbIntensity),
                    0.52f to accentOrbColor.copy(alpha = orbIntensity * 0.42f),
                    1.0f to Color.Transparent,
                    center = primaryOrbCenter,
                    radius = primaryOrbRadius,
                )

                val secondaryOrb = secondaryOrbColor?.let { sec ->
                    Brush.radialGradient(
                        0.0f to sec.copy(alpha = orbIntensity * 0.85f),
                        0.55f to sec.copy(alpha = orbIntensity * 0.30f),
                        1.0f to Color.Transparent,
                        center = Offset(w * 0.14f, h * 0.92f),
                        radius = maxOf(w, h) * 0.68f,
                    )
                }

                val rimPullBrush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.85f),
                    0.35f to Color.White.copy(alpha = 0.16f),
                    0.68f to Color(0x14000000),
                    1.0f to accentOrbColor.copy(alpha = (orbIntensity * 0.95f).coerceAtMost(0.32f)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )

                val topSheen = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.55f),
                    0.26f to Color.White.copy(alpha = 0.08f),
                    0.48f to Color.Transparent,
                    startY = 0f,
                    endY = h * 0.48f,
                )

                val specularRim = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.96f),
                    0.28f to Color.White.copy(alpha = 0.48f),
                    0.55f to Color(0x10141418),
                    0.82f to Color.White.copy(alpha = 0.65f),
                    1.0f to Color.White.copy(alpha = 0.90f),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )

                val rimStroke = Stroke(width = 1.25.dp.toPx())
                val innerBevelStroke = Stroke(width = 3.dp.toPx())
                val inset1 = 0.65.dp.toPx()
                val inset2 = 2.2.dp.toPx()

                onDrawBehind {
                    drawRoundRect(brush = baseFill, cornerRadius = cr)
                    drawRoundRect(brush = primaryOrb, cornerRadius = cr)
                    if (secondaryOrb != null) {
                        drawRoundRect(brush = secondaryOrb, cornerRadius = cr)
                    }
                    drawRoundRect(brush = topSheen, cornerRadius = cr)

                    drawRoundRect(
                        brush = rimPullBrush,
                        topLeft = Offset(inset2, inset2),
                        size = Size(w - inset2 * 2f, h - inset2 * 2f),
                        cornerRadius = CornerRadius((rPx - inset2).coerceAtLeast(0f)),
                        style = innerBevelStroke,
                        alpha = 0.45f,
                    )

                    drawRoundRect(
                        brush = specularRim,
                        topLeft = Offset(inset1, inset1),
                        size = Size(w - inset1 * 2f, h - inset1 * 2f),
                        cornerRadius = CornerRadius((rPx - inset1).coerceAtLeast(0f)),
                        style = rimStroke,
                    )
                }
            },
        content = content,
    )
}

/**
 * Legacy helper routed to the upgraded AGSL [LiquidGlassButton] so all circular/pill buttons across
 * other screens automatically inherit the authentic optical glass bevel & gel-pull feel too.
 */
@Composable
fun LiquidGlassButtonSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCircle: Boolean = false,
    accentTint: Color = Color.White,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassButton(
        onClick = onClick,
        modifier = modifier,
        height = if (isCircle) MlrTokens.RoundBtnSize else 40.dp,
        tintColor = accentTint,
        content = content,
    )
}
