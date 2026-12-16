package io.github.dragon113023.voltdock.feature.settings

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dragon113023.voltdock.core.ui.theme.LIQUID_GLASS_ORION_PILL_TRACK_AGSL
import io.github.dragon113023.voltdock.core.ui.theme.LocalAppBackgroundBackdrop
import io.github.dragon113023.voltdock.core.ui.theme.rememberOrionNebulaShader
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Faithful 1:1 Android 13+ AGSL [RenderEffect] port of `GlassSlideToConfirm` from the
 * `liquid-glass` skill (`bilalgursen/liquid-glass/src/components/liquid-glass/glass-slide-to-confirm.tsx`
 * + `engine.ts` light-mode optics):
 * - At rest (`pc = 0`): pristine pure-white frosted glass disc (zero muddy gray inner ring!)
 * - While dragged (`pc -> 1`): 100% crystal-clear transparent water lens (zero milky white washout)
 *   refract-bending the `#3291FF` gooey trailing fill, pinched liquid bridge, and shimmering label
 *   with crisp natural RGB chromatic dispersion along the steep outer-35% bevel
 * - On confirm (`iDissolve -> 1`): dissolves cleanly into `#3291FF` Apple blue with pop swell + halo.
 */
private const val LIQUID_GLASS_LENS_AGSL = """
uniform shader content;
uniform float2 iResolution;
uniform float2 iCenter;
uniform float2 iHalf;
uniform float  iUnit;
uniform float  iPress;
uniform float  iDissolve;
uniform float  iGlow;
uniform float  iDensity;

float sdEllipse(float2 p, float2 ab) {
    float2 s = max(ab, float2(1.0));
    float2 q = p / s;
    float k0 = length(q);
    float k1 = length(p / (s * s));
    return k0 * (k0 - 1.0) / max(k1, 1e-5);
}

float3 samplePage(float2 pos, float2 maxCoord) {
    half4 s = content.eval(clamp(pos, float2(0.5), maxCoord));
    float3 pageBg = float3(0.06, 0.07, 0.11);
    return float3(s.rgb) + pageBg * (1.0 - float(s.a));
}

half4 main(float2 fragCoord) {
    float2 local = fragCoord - iCenter;
    float scale = max(iUnit, 0.45);
    float pc = clamp(iPress, 0.0, 1.0);
    float optics = 0.92;
    float shSoft = 34.0 * optics * mix(0.42, 1.0, pc) * scale;
    float maxReach = max(iHalf.x, iHalf.y) + shSoft + 22.0 * scale;

    // Fast-path early exit for pixels outside glass + shadow bounds (1 texture read)
    if (abs(local.x) > maxReach || abs(local.y) > maxReach) {
        return content.eval(fragCoord);
    }

    half4 bg = content.eval(fragCoord);
    float dist = sdEllipse(local, iHalf);
    float frost = 1.0 - pc;

    // 1. Soft wide diffused drop shadow outside glass
    float shStrength = 0.145 * mix(0.48, 1.0, pc) * (1.0 + 0.30 * iDissolve);
    float shOff = 22.0 * optics * mix(0.32, 0.95, pc) * scale;
    float dSh = sdEllipse(local - float2(0.0, shOff * 0.46), iHalf * 0.95);
    float shAlpha = (1.0 - smoothstep(-shSoft * 0.25, max(shSoft, 1.0), dSh))
        * shStrength
        * (1.0 - smoothstep(-1.0, 1.0, -dist));

    // Confirmation blue-white halo glow
    float haloAlpha = 0.0;
    if (iGlow > 0.001) {
        float border = min(
            min(fragCoord.x, iResolution.x - fragCoord.x),
            min(fragCoord.y, iResolution.y - fragCoord.y)
        );
        haloAlpha = exp(-max(dist, 0.0) / (22.0 * scale))
            * 0.22 * iGlow
            * smoothstep(0.0, 10.0 * iDensity, border);
    }

    float3 haloTint = float3(0.35, 0.68, 1.0);
    float3 outRgb = float3(bg.rgb) * (1.0 - shAlpha) + haloTint * haloAlpha;
    float outA = clamp(shAlpha + float(bg.a) * (1.0 - shAlpha) + haloAlpha, 0.0, 1.0);

    float mask = 1.0 - smoothstep(-0.75, 1.15, dist);
    if (mask <= 0.001) {
        return half4(half3(clamp(outRgb, 0.0, 1.0)), half(outA));
    }

    // 2. Analytical dome bevel & normal
    float bevel = mix(32.0, 56.0, pc) * scale;
    float tDome = clamp(-dist / max(bevel, 1.0), 0.0, 1.0);
    float h = sqrt(max(0.0, 1.0 - (1.0 - tDome) * (1.0 - tDome)));
    float2 dir = normalize(local / max(iHalf * iHalf, float2(1.0)) + float2(1e-6));
    float nz = clamp(h, 0.0, 1.0);
    float edge = 1.0 - smoothstep(0.0, bevel * 0.36, -dist);

    // 3. Refraction: pure crystal-clear transparent water when held (zero white washout!),
    //    pristine pure white at rest, vibrant #3291FF Apple blue on confirm!
    float3 fillBlue = float3(0.196, 0.569, 1.0);
    float3 restColor = mix(float3(1.0, 1.0, 1.0), fillBlue, iDissolve);
    float frostCover = clamp(max(frost, iDissolve), 0.0, 1.0);
    float3 glass = restColor;

    if (frostCover < 0.992) {
        float refractPx = mix(6.0, 34.0, pc) * optics * mix(0.08, 1.0, pc) * scale;
        float2 magnified = local / (0.12 * pc * h + 1.0);
        float2 bend = -dir * refractPx * pow(edge, 1.85);
        float split = 0.16 * pc;

        float2 maxCoord = max(iResolution - float2(1.0), float2(1.0));
        float2 basePos = iCenter + magnified;
        float3 refracted = float3(
            samplePage(basePos + bend * (1.0 + split), maxCoord).r,
            samplePage(basePos + bend, maxCoord).g,
            samplePage(basePos + bend * (1.0 - split), maxCoord).b
        );

        // Refined chroma polish strictly where natural dispersion occurred (no neutral washout!)
        float maxC = max(refracted.r, max(refracted.g, refracted.b));
        float minC = min(refracted.r, min(refracted.g, refracted.b));
        float chroma = maxC - minC;
        float luma = dot(refracted, float3(0.2126, 0.7152, 0.0722));
        float satBoost = 1.0 + 0.28 * smoothstep(0.02, 0.16, chroma) * edge * pc;
        refracted = clamp(mix(float3(luma), refracted, satBoost), 0.0, 1.0);

        glass = mix(refracted, restColor, frostCover);
    }

    // 4. Clean 3D liquid meniscus depth (active ONLY while glass is clear -> resting white disc stays 100% pristine!)
    float up = clamp(-dir.y, 0.0, 1.0);
    float right = clamp(dir.x, 0.0, 1.0);
    float left = clamp(-dir.x, 0.0, 1.0);
    float down = clamp(dir.y, 0.0, 1.0);
    float clearActive = pc * (1.0 - iDissolve);

    float topMeniscus = smoothstep(-bevel * 0.36, -0.8 * iDensity, dist)
        * (up * 0.88 + left * 0.50 + right * 0.24)
        * 0.11 * clearActive;
    glass *= (1.0 - topMeniscus);

    // Subtle luminous lower meniscus bounce on clear glass
    float lowerGlow = smoothstep(-bevel * 0.44, -1.2 * iDensity, dist)
        * pow(down, 1.7)
        * 0.10 * clearActive;
    glass += float3(1.0) * lowerGlow;

    // 5. Crisp directional studio rim highlight + Fresnel sheen
    float fresnel = pow(clamp(1.0 - nz, 0.0, 1.0), 4.6);
    float rimW = max(1.05 * iDensity, scale) * 1.05;
    float rimLine = 1.0 - smoothstep(0.0, rimW * 1.6, abs(dist + rimW * 1.35));
    float studio = down * down * 0.92 + right * right * 0.84 + left * left * 0.78 + up * up * 0.40;
    glass += float3(1.0) * (rimLine * studio * (0.76 * clearActive + 0.20 * iDissolve) + fresnel * 0.10 * clearActive);

    // Whisper-fine optical outer contour (subtle on clear glass, ultra-clean on resting white disc)
    float outerEdge = (1.0 - smoothstep(0.0, 1.3 * iDensity, abs(dist + 0.4 * iDensity)))
        * mix(0.035, 0.085, clearActive) * (1.0 - iDissolve * 0.6);
    glass *= (1.0 - outerEdge);

    glass = clamp(glass, 0.0, 1.0);
    float3 finRgb = mix(outRgb, glass, mask);
    float finA = mix(outA, 1.0, mask);
    return half4(half3(clamp(finRgb, 0.0, 1.0)), half(clamp(finA, 0.0, 1.0)));
}
"""

private val SkillFillBlue = Color(0xFF3291FF)

private data class SpringState(var x: Float = 0f, var v: Float = 0f)

/**
 * Exact closed-form analytical damped harmonic oscillator (unconditionally stable for any `dt`).
 */
private fun stepSpring(s: SpringState, target: Float, omega: Float, zeta: Float, dt: Float) {
    val d = s.x - target
    if (zeta > 0.9995f) {
        val b = s.v + omega * d
        val e = exp(-omega * dt)
        s.x = target + (d + b * dt) * e
        s.v = (s.v - omega * b * dt) * e
    } else {
        val wd = omega * sqrt(max(1e-5f, 1f - zeta * zeta))
        val b = (s.v + zeta * omega * d) / wd
        val e = exp(-zeta * omega * dt)
        val c = cos(wd * dt)
        val sn = sin(wd * dt)
        val x = (d * c + b * sn) * e
        s.x = target + x
        s.v = e * wd * (b * c - d * sn) - zeta * omega * x
    }
    val scale = max(1f, abs(target))
    if (abs(s.x - target) < 0.0005f * scale && abs(s.v) < 0.001f * scale) {
        s.x = target
        s.v = 0f
    }
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Live mutable layout & physics state read strictly in draw/graphicsLayer phases so
 * 144Hz dragging + gooey fill bridge + chevron-to-check morph trigger ZERO Compose recompositions.
 */
private class GlassSliderController(
    val trackHeightPx: Float,
    val thumbInsetPx: Float,
    val bleedHPx: Float,
    val bleedVPx: Float,
    val overflowPx: Float,
    val fillShownPx: Float,
) {
    val thumbDiameterPx: Float = trackHeightPx - thumbInsetPx * 2f
    val designUnitPx: Float = thumbDiameterPx / 80f

    var hostWidthPx: Float = 0f
    var trackWidthPx: Float = trackHeightPx
    var travelPx: Float = 0f

    // Cached root coordinates updated in onGloballyPositioned without triggering snapshot churn
    var canvasRootX: Float = 0f
    var canvasRootY: Float = 0f
    var lastAnchorX: Float = Float.NaN
    var lastAnchorY: Float = Float.NaN
    var lastAnchorW: Float = Float.NaN
    var lastAnchorH: Float = Float.NaN

    fun updateHostWidth(expandedWidthPx: Float) {
        if (expandedWidthPx <= 0f) return
        hostWidthPx = expandedWidthPx
        trackWidthPx = (expandedWidthPx - bleedHPx * 2f).coerceAtLeast(trackHeightPx)
        travelPx = (trackWidthPx - trackHeightPx).coerceAtLeast(0f)
    }

    var isDragging: Boolean = false
    var dragGoalPx: Float = 0f
    var isLocked: Boolean = false
    var isConfirmed: Boolean = false
    var launchDispatched: Boolean = false
    var hasEverTouched: Boolean = false
    var lastHapticStep: Int = 0

    // Exact official LiquidGlass spring ensemble (including TAIL & MORPH!)
    val xSpring = SpringState()
    val tailSpring = SpringState()
    val pressSpring = SpringState()
    val swellSpring = SpringState()
    val collapseSpring = SpringState()
    val dissolveSpring = SpringState()
    val morphSpring = SpringState()
    val popXSpring = SpringState()
    val popYSpring = SpringState()

    // Per-frame render state
    var shownX: Float = 0f
    var tailX: Float = 0f
    var squashVal: Float = 0f
    var pressVal: Float = 0f
    var swellVal: Float = 0f
    var stretchXVal: Float = 1f
    var stretchYVal: Float = 1f
    var collapseVal: Float = 0f
    var dissolveVal: Float = 0f
    var morphVal: Float = 0f
    var glowVal: Float = 0f
    var speedVal: Float = 0f
    var shimmerPhase: Float = 0f

    val thumbCx: Float get() = bleedHPx + thumbInsetPx + thumbDiameterPx * 0.5f + shownX
    val thumbCy: Float get() = bleedVPx + trackHeightPx * 0.5f
    val thumbHx: Float get() = (thumbDiameterPx * 0.5f) * (1f + 0.12f * pressVal) * stretchXVal
    val thumbHy: Float get() = (thumbDiameterPx * 0.5f) * (1f + 0.12f * pressVal) * stretchYVal
    val isLensEffectNeeded: Boolean
        get() = isDragging || isLocked || pressVal > 0.008f || abs(shownX) > 0.5f || glowVal > 0.01f

    fun hasActiveSprings(): Boolean =
        xSpring.x != 0f || xSpring.v != 0f ||
            tailSpring.x != 0f || tailSpring.v != 0f ||
            pressSpring.x != 0f || pressSpring.v != 0f ||
            swellSpring.x != 0f || swellSpring.v != 0f ||
            collapseSpring.x != 0f || collapseSpring.v != 0f ||
            dissolveSpring.x != 0f || dissolveSpring.v != 0f ||
            morphSpring.x != 0f || morphSpring.v != 0f ||
            popXSpring.x != 0f || popXSpring.v != 0f ||
            popYSpring.x != 0f || popYSpring.v != 0f

    fun reset() {
        isLocked = false
        isConfirmed = false
        launchDispatched = false
        isDragging = false
        dragGoalPx = 0f
        lastHapticStep = 0
        xSpring.x = 0f; xSpring.v = 0f
        tailSpring.x = 0f; tailSpring.v = 0f
        pressSpring.x = 0f; pressSpring.v = 0f
        swellSpring.x = 0f; swellSpring.v = 0f
        collapseSpring.x = 0f; collapseSpring.v = 0f
        dissolveSpring.x = 0f; dissolveSpring.v = 0f
        morphSpring.x = 0f; morphSpring.v = 0f
        popXSpring.x = 0f; popXSpring.v = 0f
        popYSpring.x = 0f; popYSpring.v = 0f
        shownX = 0f
        tailX = 0f
        squashVal = 0f
        pressVal = 0f
        swellVal = 0f
        stretchXVal = 1f
        stretchYVal = 1f
        collapseVal = 0f
        dissolveVal = 0f
        morphVal = 0f
        glowVal = 0f
        speedVal = 0f
    }
}

// Exact 3-point stroke coordinates from `glass-slide-to-confirm.tsx` (24x24 viewBox)
private val CHEVRON_PTS = floatArrayOf(9.5f, 5.5f, 16f, 12f, 9.5f, 18.5f)
private val CHECK_PTS = floatArrayOf(4.5f, 12.75f, 10.5f, 18.75f, 19.5f, 5.25f)

/**
 * Full 1:1 Android Compose + AGSL implementation of `GlassSlideToConfirm` from the `liquid-glass`
 * skill (`fill = true`, `#3291FF` Apple-blue gooey trailing fill with pinching bridge neck, dual-color
 * shimmering label, crystal-clear refracting glass thumb, membrane bulge, and smooth chevron-to-check
 * stroke morph on confirm).
 */
@Composable
fun GlassSlideToConfirm(
    isLive: Boolean,
    isRevealing: Boolean,
    onLaunchTriggered: () -> Unit,
    modifier: Modifier = Modifier,
    shouldDraw: () -> Boolean = { true },
    onPullProgress: (Float) -> Unit = {},
    onConfirmStarted: () -> Unit = {},
    onAnchorLayout: (confirmCenterInRoot: Offset, keepRectInRoot: Rect, discRectInRoot: Rect) -> Unit = { _, _, _ -> },
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val density = LocalDensity.current
    val latestOnLaunch by rememberUpdatedState(onLaunchTriggered)
    val latestOnPullProgress by rememberUpdatedState(onPullProgress)
    val latestOnConfirmStarted by rememberUpdatedState(onConfirmStarted)
    val latestOnAnchorLayout by rememberUpdatedState(onAnchorLayout)
    val latestShouldDraw by rememberUpdatedState(shouldDraw)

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

    // Generous, tactile `liquid-glass` height (`76dp` track, `68dp` thumb, `4dp` inset)
    val trackHeight = 76.dp
    val thumbInset = 4.dp
    val bleedV = 22.dp
    val bleedH = 16.dp

    val trackHeightPx = with(density) { trackHeight.toPx() }
    val thumbInsetPx = with(density) { thumbInset.toPx() }
    val bleedVPx = with(density) { bleedV.toPx() }
    val bleedHPx = with(density) { bleedH.toPx() }
    val overflowPx = with(density) { 16.dp.toPx() }
    val fillShownPx = with(density) { 6.dp.toPx() }

    val ctrl = remember(density.density) {
        GlassSliderController(
            trackHeightPx = trackHeightPx,
            thumbInsetPx = thumbInsetPx,
            bleedHPx = bleedHPx,
            bleedVPx = bleedVPx,
            overflowPx = overflowPx,
            fillShownPx = fillShownPx,
        )
    }

    val backdrop = LocalAppBackgroundBackdrop.current
    val nebulaBitmapShader = rememberOrionNebulaShader(backdrop)

    // Split draw ticks: shimmerTick only invalidates Layer 1; physicsTick only ticks when moving/dragging/confirming
    // so resting idle state triggers ZERO RenderEffect graphicsLayer invalidations and ZERO Layer 2 redraws!
    var shimmerTick by remember { mutableLongStateOf(0L) }
    var physicsTick by remember { mutableLongStateOf(0L) }
    var confirmedTrigger by remember { mutableStateOf(false) }

    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_LENS_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val trackGlassShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_ORION_PILL_TRACK_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    // Bind static nebula texture & image dimensions once instead of per-frame JNI setInputShader()
    val trackGlassBrush = remember(trackGlassShader, nebulaBitmapShader, backdrop.nebulaBitmap) {
        val bmp = backdrop.nebulaBitmap
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            trackGlassShader != null &&
            nebulaBitmapShader != null &&
            bmp != null &&
            !bmp.isRecycled
        ) {
            trackGlassShader.setInputShader("nebulaTex", nebulaBitmapShader)
            trackGlassShader.setFloatUniform("iImgSize", bmp.width.toFloat(), bmp.height.toFloat())
            ShaderBrush(trackGlassShader)
        } else {
            null
        }
    }
    val trackPath = remember { Path() }
    val fillPath = remember { Path() }
    val markPath = remember { Path() }

    val cdText = stringResource(R.string.hero_launch_button)
    val slideLabel = stringResource(R.string.hero_slide_short_hint)
    val confirmedLabel = stringResource(R.string.hero_slide_confirmed)

    val labelTextSizePx = with(density) { 16.5.sp.toPx() }
    val bandHalfPx = with(density) { 46.dp.toPx() }
    val labelPaint = remember(labelTextSizePx) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = labelTextSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(5f, 0f, 1.5f, android.graphics.Color.argb(140, 0, 0, 0))
        }
    }
    val slideLabelWidthPx = remember(labelPaint, slideLabel) {
        labelPaint.measureText(slideLabel).coerceAtLeast(80f)
    }
    val labelBaselineOffsetPx = remember(labelPaint) {
        val fm = labelPaint.fontMetrics
        (fm.ascent + fm.descent) * 0.5f
    }
    val fillLabelPaint = remember(labelTextSizePx) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = labelTextSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val statusPaint = remember(labelTextSizePx) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = labelTextSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.RIGHT
        }
    }
    val shimmerBaseRgb = android.graphics.Color.rgb(214, 220, 232)
    val shimmerPeakRgb = android.graphics.Color.WHITE
    val shimmerShader = remember(bandHalfPx, shimmerBaseRgb, shimmerPeakRgb) {
        LinearGradient(
            -bandHalfPx,
            0f,
            bandHalfPx,
            0f,
            intArrayOf(
                shimmerBaseRgb,
                shimmerPeakRgb,
                shimmerBaseRgb,
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    val shimmerMatrix = remember { Matrix() }

    // Hoisted Stroke instances so Layer 1 / Layer 2 draw passes perform zero heap allocations
    val legacyTrackStroke = remember(density.density) { Stroke(width = with(density) { 1.0.dp.toPx() }) }
    val discRimStroke = remember(density.density) { Stroke(width = with(density) { 1.4.dp.toPx() }) }
    val markStroke = remember(density.density) {
        Stroke(
            width = with(density) { 2.8.dp.toPx() },
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
    }
    val markShadowStroke = remember(density.density) {
        Stroke(
            width = with(density) { 4.8.dp.toPx() },
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
    }

    // Clean reset after returning from StandBy
    LaunchedEffect(isRevealing) {
        if (!isRevealing && ctrl.isLocked && ctrl.launchDispatched) {
            ctrl.reset()
            confirmedTrigger = false
            latestOnPullProgress(0f)
            shimmerTick++
            physicsTick++
        }
    }

    // Idle nudge every 4.2s until touched (exact HINT_EVERY = 4200)
    LaunchedEffect(isLive, isResumed) {
        if (!isLive || !isResumed) return@LaunchedEffect
        while (true) {
            delay(4_200L)
            if (latestShouldDraw() && !ctrl.hasEverTouched && !ctrl.isDragging && !ctrl.isLocked && ctrl.travelPx > 10f) {
                ctrl.xSpring.v = 8f * ctrl.thumbDiameterPx
            }
        }
    }

    // Bridge seamlessly from confirmed #3291FF blue check disc -> bottom-right full-screen OLED reveal
    LaunchedEffect(confirmedTrigger) {
        if (confirmedTrigger && !ctrl.launchDispatched) {
            delay(260L)
            ctrl.launchDispatched = true
            latestOnLaunch()
        }
    }

    // 144Hz zero-recomposition spring physics + 2.0s shimmer loop (0% off-screen GPU usage, ~0 idle overhead)
    LaunchedEffect(isLive, isResumed) {
        if (!isLive || !isResumed) {
            if (!ctrl.isLocked && ctrl.isDragging) {
                ctrl.isDragging = false
            }
            return@LaunchedEffect
        }
        var lastNanos = 0L
        var shimmerClock = ctrl.shimmerPhase * 2.0f
        var lastReportedPull = 0f
        var wasPhysicsActive = ctrl.isLensEffectNeeded || ctrl.hasActiveSprings()

        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val visible = latestShouldDraw()
                    if (!visible && !ctrl.isLocked) {
                        lastNanos = frameNanos
                        return@withFrameNanos
                    }

                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    shimmerClock = (shimmerClock + dt) % 2.0f
                    ctrl.shimmerPhase = shimmerClock / 2.0f

                    val physicsActiveNow = ctrl.isDragging ||
                        ctrl.isLocked ||
                        ctrl.glowVal > 0f ||
                        ctrl.hasActiveSprings()

                    if (physicsActiveNow || wasPhysicsActive) {
                        val travel = ctrl.travelPx.coerceAtLeast(1f)
                        val goal = when {
                            ctrl.isLocked -> travel
                            ctrl.isDragging -> if (ctrl.dragGoalPx < 0f) {
                                (ctrl.thumbInsetPx * ctrl.dragGoalPx) / (ctrl.thumbDiameterPx * 0.5f - ctrl.dragGoalPx)
                            } else {
                                min(ctrl.dragGoalPx, travel)
                            }
                            else -> 0f
                        }

                        if (ctrl.isDragging) {
                            stepSpring(ctrl.xSpring, goal, omega = 40f, zeta = 0.999f, dt = dt)
                        } else {
                            stepSpring(ctrl.xSpring, goal, omega = 14f, zeta = 0.75f, dt = dt)
                        }

                        // Exact official `TAIL = { omega: 17, zeta: 0.8 }` trailing ~90ms behind thumb!
                        stepSpring(ctrl.tailSpring, ctrl.xSpring.x, omega = 17f, zeta = 0.8f, dt = dt)

                        val lensOpen = ctrl.isDragging ||
                            (!ctrl.isLocked && abs(ctrl.xSpring.x - goal) > ctrl.thumbDiameterPx * 0.06f)
                        stepSpring(ctrl.pressSpring, if (lensOpen) 1f else 0f, omega = 16f, zeta = 0.6f, dt = dt)
                        stepSpring(ctrl.swellSpring, if (ctrl.isDragging) 1f else 0f, omega = 24f, zeta = 0.32f, dt = dt)

                        val arrived = ctrl.isLocked && abs(ctrl.xSpring.x - travel) <= ctrl.thumbDiameterPx * 0.14f
                        stepSpring(ctrl.collapseSpring, if (arrived) 1f else 0f, omega = 13.4f, zeta = 1.0f, dt = dt)

                        val confirmedNow = ctrl.isLocked && ctrl.collapseSpring.x >= 0.90f
                        if (confirmedNow && !ctrl.isConfirmed) {
                            ctrl.isConfirmed = true
                            confirmedTrigger = true
                            ctrl.popXSpring.v += 29f
                            ctrl.popYSpring.v += 18.7f
                            ctrl.glowVal = 1f
                        }

                        stepSpring(ctrl.dissolveSpring, if (confirmedNow) 1f else 0f, omega = 40f, zeta = 1.0f, dt = dt)
                        // Exact `MORPH = { omega: 20, zeta: 1 }` bending chevron vertices into check!
                        stepSpring(ctrl.morphSpring, if (confirmedNow) 1f else 0f, omega = 20f, zeta = 1.0f, dt = dt)
                        stepSpring(ctrl.popXSpring, 0f, omega = 17f, zeta = 0.42f, dt = dt)
                        stepSpring(ctrl.popYSpring, 0f, omega = 12f, zeta = 0.34f, dt = dt)
                        ctrl.glowVal = (ctrl.glowVal - dt * 2.2f).coerceAtLeast(0f)

                        val r = ctrl.thumbDiameterPx * 0.5f
                        val push = if (ctrl.isDragging) 0f else max(0f, -ctrl.xSpring.x)
                        val squash = min(0.20f, (1.15f * push) / ctrl.thumbDiameterPx)
                        val at = max(ctrl.xSpring.x, -(ctrl.thumbInsetPx + r * squash))
                        val speed = (abs(ctrl.xSpring.v) / (22f * ctrl.thumbDiameterPx)).coerceIn(0f, 1f)

                        ctrl.shownX = at
                        ctrl.tailX = ctrl.tailSpring.x
                        ctrl.squashVal = squash
                        ctrl.pressVal = ctrl.pressSpring.x.coerceIn(-0.12f, 1.15f)
                        ctrl.swellVal = ctrl.swellSpring.x
                        ctrl.speedVal = speed
                        ctrl.stretchXVal = (1f + 0.20f * speed) * (1f - squash) * (1f + 0.12f * ctrl.popXSpring.x)
                        ctrl.stretchYVal = (1f - 0.12f * speed) * (1f + 0.60f * squash) * (1f + 0.12f * ctrl.popYSpring.x)
                        ctrl.collapseVal = ctrl.collapseSpring.x.coerceIn(0f, 1f)
                        ctrl.dissolveVal = ctrl.dissolveSpring.x.coerceIn(0f, 1f)
                        ctrl.morphVal = ctrl.morphSpring.x.coerceIn(0f, 1f)

                        val pullNow = if (ctrl.isLocked) 1f else (at / travel).coerceIn(0f, 1f)
                        if (abs(pullNow - lastReportedPull) > 0.0015f || (pullNow == 0f && lastReportedPull != 0f)) {
                            lastReportedPull = pullNow
                            latestOnPullProgress(pullNow)
                        }

                        physicsTick = frameNanos
                        wasPhysicsActive = ctrl.isDragging ||
                            ctrl.isLocked ||
                            ctrl.glowVal > 0f ||
                            ctrl.hasActiveSprings()
                    }

                    shimmerTick = frameNanos
                }
                lastNanos = frameNanos
            }
        }
    }

    fun commitConfirm() {
        if (ctrl.isLocked) return
        ctrl.isLocked = true
        ctrl.isDragging = false
        val confirmCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(confirmCode)
        physicsTick++
        latestOnConfirmStarted()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                ctrl.canvasRootX = pos.x - bleedHPx
                ctrl.canvasRootY = pos.y - bleedVPx
                val w = coords.size.width.toFloat()
                val h = coords.size.height.toFloat()
                if (w > 1f && h > 1f &&
                    (abs(pos.x - ctrl.lastAnchorX) > 0.5f ||
                        abs(pos.y - ctrl.lastAnchorY) > 0.5f ||
                        abs(w - ctrl.lastAnchorW) > 0.5f ||
                        abs(h - ctrl.lastAnchorH) > 0.5f)
                ) {
                    ctrl.lastAnchorX = pos.x
                    ctrl.lastAnchorY = pos.y
                    ctrl.lastAnchorW = w
                    ctrl.lastAnchorH = h
                    val discCenterX = pos.x + w - h * 0.5f
                    val discCenterY = pos.y + h * 0.5f
                    val keepRect = Rect(
                        left = pos.x - bleedHPx,
                        top = pos.y - bleedVPx,
                        right = pos.x + w + bleedHPx,
                        bottom = pos.y + h + bleedVPx,
                    )
                    val discR = ctrl.thumbDiameterPx * 0.5f
                    val discRect = Rect(
                        left = discCenterX - discR,
                        top = discCenterY - discR,
                        right = discCenterX + discR,
                        bottom = discCenterY + discR,
                    )
                    latestOnAnchorLayout(Offset(discCenterX, discCenterY), keepRect, discRect)
                }
            }
            .layout { measurable, constraints ->
                val padX = bleedHPx.roundToInt()
                val padY = bleedVPx.roundToInt()
                val expandedW = constraints.maxWidth + padX * 2
                val expandedH = constraints.maxHeight + padY * 2
                ctrl.updateHostWidth(expandedW.toFloat())
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = expandedW,
                        maxWidth = expandedW,
                        minHeight = expandedH,
                        maxHeight = expandedH,
                    ),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(-padX, -padY)
                }
            }
            .semantics {
                contentDescription = cdText
                role = Role.Button
            }
            .pointerInput(ctrl) {
                val trailX = FloatArray(16)
                val trailT = LongArray(16)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val travel = ctrl.travelPx
                    if (ctrl.isLocked || travel <= 10f) return@awaitEachGesture

                    val thumbLeft = ctrl.bleedHPx + ctrl.thumbInsetPx + ctrl.xSpring.x
                    val touchSlop = 22.dp.toPx()
                    if (down.position.x < thumbLeft - touchSlop ||
                        down.position.x > thumbLeft + ctrl.thumbDiameterPx + touchSlop
                    ) {
                        return@awaitEachGesture
                    }

                    ctrl.hasEverTouched = true
                    ctrl.isDragging = true
                    val grabOffset = down.position.x - ctrl.xSpring.x
                    ctrl.dragGoalPx = ctrl.xSpring.x
                    ctrl.lastHapticStep = 0
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    down.consume()

                    var trailCount = 0
                    fun pushTrail(xVal: Float, tMs: Long) {
                        if (trailCount < 16) {
                            trailX[trailCount] = xVal
                            trailT[trailCount] = tMs
                            trailCount++
                        } else {
                            for (i in 0 until 15) {
                                trailX[i] = trailX[i + 1]
                                trailT[i] = trailT[i + 1]
                            }
                            trailX[15] = xVal
                            trailT[15] = tMs
                        }
                    }
                    pushTrail(ctrl.dragGoalPx, down.uptimeMillis)

                    val pointerId = down.id
                    var lastUpTime = down.uptimeMillis
                    var confirmedMidDrag = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            lastUpTime = change.uptimeMillis
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()

                            val liveTravel = ctrl.travelPx.coerceAtLeast(1f)
                            ctrl.dragGoalPx = change.position.x - grabOffset
                            pushTrail(ctrl.dragGoalPx, change.uptimeMillis)

                            val progressNow = (ctrl.dragGoalPx / liveTravel).coerceIn(0f, 1f)
                            val step = (progressNow * 3f).toInt().coerceIn(0, 3)
                            if (step != ctrl.lastHapticStep && step > 0) {
                                ctrl.lastHapticStep = step
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }

                            if (ctrl.dragGoalPx >= liveTravel * 0.97f) {
                                confirmedMidDrag = true
                                commitConfirm()
                                break
                            }
                        }

                        if (!confirmedMidDrag && !ctrl.isLocked) {
                            val liveTravel = ctrl.travelPx.coerceAtLeast(1f)
                            val way = (ctrl.dragGoalPx.coerceIn(0f, liveTravel)) / liveTravel
                            var refIdx = 0
                            while (refIdx < trailCount - 1 && lastUpTime - trailT[refIdx] > 80L) {
                                refIdx++
                            }
                            val dtMs = (lastUpTime - trailT[refIdx]).coerceAtLeast(1L)
                            val flickSpeedPxPerMs = (ctrl.dragGoalPx - trailX[refIdx]) / dtMs.toFloat()
                            val flickThreshold = 0.6f * density.density

                            if (way >= 0.90f || (way >= 0.50f && flickSpeedPxPerMs >= flickThreshold)) {
                                commitConfirm()
                            }
                        }
                    } finally {
                        if (!ctrl.isLocked) {
                            ctrl.isDragging = false
                        }
                    }
                }
            },
    ) {
        // === LAYER 1: MEMBRANE TRACK + SHIMMER LABEL + GOOEY #3291FF LIQUID FILL + WHITE COPY, REFRACTED BY AGSL ===
        val lensModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Reads physicsTick ONLY — 0 graphicsLayer invalidations while slider is idle at rest!
                    @Suppress("UNUSED_VARIABLE")
                    val tick = physicsTick
                    if (!shouldDraw() || !ctrl.isLensEffectNeeded || size.width <= 1f || size.height <= 1f) {
                        renderEffect = null
                        return@graphicsLayer
                    }
                    clip = false
                    lensShader.setFloatUniform("iResolution", size.width, size.height)
                    lensShader.setFloatUniform("iCenter", ctrl.thumbCx, ctrl.thumbCy)
                    lensShader.setFloatUniform("iHalf", ctrl.thumbHx, ctrl.thumbHy)
                    lensShader.setFloatUniform("iUnit", ctrl.designUnitPx)
                    lensShader.setFloatUniform("iPress", ctrl.pressVal)
                    lensShader.setFloatUniform("iDissolve", ctrl.dissolveVal)
                    lensShader.setFloatUniform("iGlow", ctrl.glowVal)
                    lensShader.setFloatUniform("iDensity", density.density)
                    renderEffect = RenderEffect
                        .createRuntimeShaderEffect(lensShader, "content")
                        .asComposeRenderEffect()
                }
        } else {
            Modifier.fillMaxSize()
        }

        Canvas(modifier = lensModifier) {
            if (!shouldDraw()) return@Canvas
            @Suppress("UNUSED_VARIABLE")
            val sTick = shimmerTick
            @Suppress("UNUSED_VARIABLE")
            val pTick = physicsTick
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            if (ctrl.hostWidthPx <= 0f) ctrl.updateHostWidth(w)

            val travel = ctrl.travelPx.coerceAtLeast(1f)
            val pNorm = (ctrl.shownX / travel).coerceIn(0f, 1f)
            val off = ctrl.collapseVal * travel
            val lead = min(ctrl.overflowPx, 0.75f * min(ctrl.thumbInsetPx, max(0f, -ctrl.shownX)))
            val stretch = min(ctrl.overflowPx, 0.78f * max(0f, ctrl.shownX - travel))

            val leftX = ctrl.bleedHPx + off - lead
            val rightX = ctrl.bleedHPx + ctrl.trackWidthPx + stretch
            val curTrackW = (rightX - leftX).coerceAtLeast(ctrl.trackHeightPx)
            val topY = ctrl.bleedVPx
            val cy = topY + ctrl.trackHeightPx * 0.5f
            val radius = ctrl.trackHeightPx * 0.5f

            val amp = max(0f, ctrl.swellVal) * 0.043f * ctrl.trackHeightPx * (1f + 0.8f * ctrl.speedVal)
            val reach = (1.35f * ctrl.thumbDiameterPx) * 0.5f
            val tCx = ctrl.thumbCx

            // 1A. Recessed light-gray membrane track (`bg-black/[0.068]` with bell bulge around held thumb)
            val bedAlpha = (1f - ctrl.dissolveVal).coerceIn(0f, 1f)
            if (bedAlpha > 0.005f) {
                trackPath.rewind()
                if (amp > 0.05f && curTrackW > ctrl.trackHeightPx + 2f) {
                    fun rise(atX: Float): Float {
                        val dNorm = (atX - tCx) / reach
                        return amp * exp(-dNorm * dNorm)
                    }
                    val xStart = leftX + radius
                    val xEnd = leftX + curTrackW - radius
                    val steps = 28
                    trackPath.moveTo(xStart, topY - rise(xStart))
                    for (i in 1..steps) {
                        val px = xStart + (xEnd - xStart) * (i / steps.toFloat())
                        trackPath.lineTo(px, topY - rise(px))
                    }
                    val rEnd = rise(xEnd)
                    trackPath.arcTo(
                        rect = Rect(xEnd - radius, cy - (radius + rEnd), xEnd + radius, cy + (radius + rEnd)),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false,
                    )
                    for (i in steps downTo 0) {
                        val px = xStart + (xEnd - xStart) * (i / steps.toFloat())
                        trackPath.lineTo(px, topY + ctrl.trackHeightPx + rise(px))
                    }
                    val rStart = rise(xStart)
                    trackPath.arcTo(
                        rect = Rect(xStart - radius, cy - (radius + rStart), xStart + radius, cy + (radius + rStart)),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false,
                    )
                    trackPath.close()
                } else {
                    trackPath.addRoundRect(
                        RoundRect(
                            rect = Rect(leftX, topY, leftX + curTrackW, topY + ctrl.trackHeightPx),
                            cornerRadius = CornerRadius(radius, radius),
                        ),
                    )
                }

                // Crystal-clear dark cosmic pill track refracting the live Flowing Orion Nebula!
                @Suppress("UNUSED_VARIABLE")
                val bgTick = backdrop.liveFrameTick()
                val bmp = backdrop.nebulaBitmap
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    bmp != null &&
                    !bmp.isRecycled &&
                    trackGlassShader != null &&
                    trackGlassBrush != null
                ) {
                    val vw = if (backdrop.viewportWidthPx > 1f) backdrop.viewportWidthPx else w
                    val vh = if (backdrop.viewportHeightPx > 1f) backdrop.viewportHeightPx else h
                    trackGlassShader.setFloatUniform("iTrackOrigin", leftX, topY)
                    trackGlassShader.setFloatUniform("iTrackSize", curTrackW, ctrl.trackHeightPx)
                    trackGlassShader.setFloatUniform("iCanvasRoot", ctrl.canvasRootX, ctrl.canvasRootY)
                    trackGlassShader.setFloatUniform("iViewport", vw, vh)
                    trackGlassShader.setFloatUniform("iBlurPx", 0f)
                    trackGlassShader.setFloatUniform("iVeilAlpha", 0f)
                    trackGlassShader.setFloatUniform("iAlpha", bedAlpha)
                    trackGlassShader.setFloatUniform("iDensity", density.density)
                    trackGlassShader.setFloatUniform("iTime", backdrop.liveTimeSec())
                    trackGlassShader.setFloatUniform("iStyleMode", 0f)
                    drawPath(path = trackPath, brush = trackGlassBrush)
                } else {
                    // API 26–32 crystal-clear dark glass capsule fallback
                    drawPath(
                        path = trackPath,
                        color = Color(0xFF121622).copy(alpha = 0.42f * bedAlpha),
                    )
                    drawPath(
                        path = trackPath,
                        brush = Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.44f * bedAlpha),
                            0.5f to Color.White.copy(alpha = 0.16f * bedAlpha),
                            1.0f to Color.White.copy(alpha = 0.32f * bedAlpha),
                            start = Offset(leftX, topY),
                            end = Offset(leftX + curTrackW, topY + ctrl.trackHeightPx),
                        ),
                        style = legacyTrackStroke,
                    )
                }
            }

            // Label layout coordinates shared by gray shimmer label & white copy inside the blue fill
            val labelAlpha = ((1f - 0.65f * pNorm) * (1f - smoothstep(0f, 0.34f, ctrl.collapseVal))).coerceIn(0f, 1f)
            val statusAlpha = smoothstep(0.5f, 1.0f, ctrl.collapseVal)
            val textAreaLeft = ctrl.bleedHPx + ctrl.trackHeightPx
            val textAreaRight = ctrl.bleedHPx + ctrl.trackWidthPx - 12.dp.toPx()
            val textCenterX = (textAreaLeft + textAreaRight) * 0.5f + (12f * pNorm).dp.toPx()
            val baselineY = cy - labelBaselineOffsetPx

            // 1B. Shimmering track label (cached width & baseline -> zero Skia text shaping/allocs per frame!)
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                if (labelAlpha > 0.01f) {
                    val shimmerX = textCenterX - slideLabelWidthPx * 0.78f + ctrl.shimmerPhase * (slideLabelWidthPx * 1.56f)
                    shimmerMatrix.setTranslate(shimmerX, 0f)
                    shimmerShader.setLocalMatrix(shimmerMatrix)
                    labelPaint.shader = shimmerShader
                    labelPaint.alpha = (labelAlpha * 255f).roundToInt().coerceIn(0, 255)
                    native.drawText(slideLabel, textCenterX, baselineY, labelPaint)
                }

                if (statusAlpha > 0.01f) {
                    val statusRightX = ctrl.bleedHPx + ctrl.trackWidthPx - ctrl.trackHeightPx - 14.dp.toPx()
                    statusPaint.alpha = (statusAlpha * 255f).roundToInt().coerceIn(0, 255)
                    native.drawText(confirmedLabel, statusRightX, baselineY, statusPaint)
                }
            }

            // 1C. Signature `liquid-glass` Gooey `#3291FF` Blue Trailing Fill + Pinched Bridge Neck
            //     (exact `glass-slide-to-confirm.tsx` lines 465-535!)
            val d = ctrl.thumbDiameterPx
            val r = d * 0.5f
            val back = min(0f, ctrl.shownX + r * ctrl.squashVal)
            val tailAt = max(0f, ctrl.tailX - off - back)
            val headAt = max(0f, ctrl.shownX - off - back)
            val gap = headAt - tailAt
            val outReach = max(tailAt, headAt) - 0.5f
            val pc = ctrl.pressVal.coerceIn(0f, 1f)
            val showBase = pc + (1f - pc) * (outReach / ctrl.fillShownPx).coerceIn(0f, 1f)
            val fillAlpha = (if (outReach > 0f || pc > 0.05f) showBase else 0f) * (1f - ctrl.dissolveVal)

            if (fillAlpha > 0.01f && outReach > -0.4f) {
                val fillLeft = ctrl.bleedHPx + ctrl.thumbInsetPx + off + back
                val fillTop = topY + ctrl.thumbInsetPx
                val fillBot = fillTop + d
                val x0 = fillLeft + r
                val xA = fillLeft + tailAt + r
                val xB = fillLeft + headAt + r
                val lift = amp * 0.80f // FILL_BULGE = 0.8

                fun riseFill(atX: Float): Float {
                    if (lift <= 0.02f) return 0f
                    val dNorm = (atX - xB) / reach
                    return lift * exp(-dNorm * dNorm)
                }

                fillPath.rewind()
                val firstRise = riseFill(x0)
                val xEnd = if (gap > 0.5f) xB else xA
                val lastRise = riseFill(xEnd)

                fillPath.moveTo(x0, fillTop - firstRise)
                val bodySteps = if (xA > x0 + 2f) 14 else 1
                for (i in 1..bodySteps) {
                    val px = x0 + (xA - x0) * (i / bodySteps.toFloat())
                    fillPath.lineTo(px, fillTop - riseFill(px))
                }

                // Gooey pinched bridge neck connecting trailing blue pill to moving glass lens!
                if (gap > 0.5f) {
                    val waist = min(0.20f * gap, 0.74f * r) // NECK_SLOPE = 0.2, NECK_PINCH = 0.74
                    val midX = xA + gap * 0.5f
                    val neckTop = fillTop + waist
                    fillPath.cubicTo(midX, neckTop, midX, neckTop, xB, fillTop - riseFill(xB))
                }

                // Right cap under/behind the glass thumb
                fillPath.arcTo(
                    rect = Rect(xEnd - r, cy - (r + lastRise), xEnd + r, cy + (r + lastRise)),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )

                // Mirror bottom pinched neck
                if (gap > 0.5f) {
                    val waist = min(0.20f * gap, 0.74f * r)
                    val midX = xA + gap * 0.5f
                    val neckBot = fillBot - waist
                    fillPath.cubicTo(midX, neckBot, midX, neckBot, xA, fillBot + riseFill(xA))
                }

                for (i in bodySteps - 1 downTo 0) {
                    val px = x0 + (xA - x0) * (i / bodySteps.toFloat())
                    fillPath.lineTo(px, fillBot + riseFill(px))
                }

                // Left cap anchored at start of track
                fillPath.arcTo(
                    rect = Rect(x0 - r, cy - (r + firstRise), x0 + r, cy + (r + firstRise)),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                fillPath.close()

                drawPath(
                    path = fillPath,
                    color = SkillFillBlue.copy(alpha = fillAlpha.coerceIn(0f, 1f)),
                )

                // Crisp pure-white label copy clipped strictly inside the `#3291FF` liquid fill!
                if (labelAlpha > 0.01f) {
                    clipPath(fillPath) {
                        drawIntoCanvas { canvas ->
                            fillLabelPaint.alpha = (labelAlpha * fillAlpha * 255f).roundToInt().coerceIn(0, 255)
                            canvas.nativeCanvas.drawText(slideLabel, textCenterX, baselineY, fillLabelPaint)
                        }
                    }
                }
            }
        }

        // === LAYER 2: ZERO-RECOMPOSITION MORPHING CHEVRON -> CHECK OVERLAY (+ Resting/API 26-32 Disc) ===
        // Reads physicsTick ONLY — 0 redraws per second while slider is resting idle!
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!shouldDraw()) return@Canvas
            @Suppress("UNUSED_VARIABLE")
            val tick = physicsTick
            val cx = ctrl.thumbCx
            val cy = ctrl.thumbCy
            val hx = ctrl.thumbHx
            val hy = ctrl.thumbHy
            val pc = ctrl.pressVal.coerceIn(0f, 1f)

            // Draw pristine white disc directly at rest (0% idle RenderEffect FBO overhead!) or on API 26-32
            if (!ctrl.isLensEffectNeeded || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                val discColor = lerp(Color.White, SkillFillBlue, ctrl.dissolveVal)
                val discAlpha = max((1f - pc) * 0.98f, ctrl.dissolveVal).coerceIn(0.24f, 1f)
                drawOval(
                    color = Color.Black.copy(alpha = 0.14f),
                    topLeft = Offset(cx - hx, cy - hy + 3.dp.toPx()),
                    size = Size(hx * 2f, hy * 2f),
                )
                drawOval(
                    color = discColor.copy(alpha = discAlpha),
                    topLeft = Offset(cx - hx, cy - hy),
                    size = Size(hx * 2f, hy * 2f),
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.80f * (1f - ctrl.dissolveVal * 0.6f)),
                    topLeft = Offset(cx - hx, cy - hy),
                    size = Size(hx * 2f, hy * 2f),
                    style = discRimStroke,
                )
            }

            // Exact `liquid-glass` 3-point stroke: crisp Chevron (`›`) morphing smoothly into Check (`✓`)!
            val k = ctrl.morphVal.coerceIn(0f, 1f)
            val iconSizePx = 24.dp.toPx()
            val scale24 = iconSizePx / 24f

            val x0 = (CHEVRON_PTS[0] + (CHECK_PTS[0] - CHEVRON_PTS[0]) * k - 12f) * scale24
            val y0 = (CHEVRON_PTS[1] + (CHECK_PTS[1] - CHEVRON_PTS[1]) * k - 12f) * scale24
            val x1 = (CHEVRON_PTS[2] + (CHECK_PTS[2] - CHEVRON_PTS[2]) * k - 12f) * scale24
            val y1 = (CHEVRON_PTS[3] + (CHECK_PTS[3] - CHEVRON_PTS[3]) * k - 12f) * scale24
            val x2 = (CHEVRON_PTS[4] + (CHECK_PTS[4] - CHEVRON_PTS[4]) * k - 12f) * scale24
            val y2 = (CHEVRON_PTS[5] + (CHECK_PTS[5] - CHEVRON_PTS[5]) * k - 12f) * scale24

            markPath.rewind()
            markPath.moveTo(x0, y0)
            markPath.lineTo(x1, y1)
            markPath.lineTo(x2, y2)

            // Icon color: crisp dark ink on frosted white resting disc & at x=0 -> pure white as soon
            // as the `#3291FF` blue liquid fills behind the clear glass (and on confirm over the blue disc)!
            val blueUnderThumb = smoothstep(0f, ctrl.fillShownPx * 2.5f, max(0f, ctrl.shownX))
            val whiteFactor = max(smoothstep(0.25f, 0.72f, pc) * blueUnderThumb, ctrl.dissolveVal).coerceIn(0f, 1f)
            val iconColor = lerp(Color(0xFF18181B), Color.White, whiteFactor)

            withTransform({
                translate(cx, cy)
            }) {
                // Soft subtle shadow only while clear glass is over blue fill so white chevron pops crisply
                val dragShadowA = (whiteFactor * (1f - ctrl.dissolveVal) * 0.22f).coerceIn(0f, 0.22f)
                if (dragShadowA > 0.01f) {
                    drawPath(
                        path = markPath,
                        color = Color.Black.copy(alpha = dragShadowA),
                        style = markShadowStroke,
                    )
                }
                drawPath(
                    path = markPath,
                    color = iconColor,
                    style = markStroke,
                )
            }
        }
    }
}
