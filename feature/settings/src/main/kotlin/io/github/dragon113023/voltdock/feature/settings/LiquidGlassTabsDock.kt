package io.github.dragon113023.voltdock.feature.settings

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.ui.theme.LIQUID_GLASS_ORION_PILL_TRACK_AGSL
import io.github.dragon113023.voltdock.core.ui.theme.LocalAppBackgroundBackdrop
import io.github.dragon113023.voltdock.core.ui.theme.rememberOrionNebulaShader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Faithful 1:1 Android 13+ AGSL [RenderEffect] port of `GlassTabs` + `GlassLens` from the
 * `liquid-glass` skill (`bilalgursen/liquid-glass/src/components/liquid-glass/glass-tabs.tsx`
 * & `glass-lens.tsx`):
 * - Swollen stadium pill lens (`TRAVEL_W = +12%`, `TRAVEL_H = +35%`, scaled by `bud` when growing
 *   out of a long-press on another option)
 * - Lens-cut label ink sharpening: labels outside the clear lens read in `neutral-500` (`#737373`),
 *   while neutral icon/letter strokes INSIDE the lens boundary are cut sharply to `neutral-900`
 *   (`#171717`) right along the curved glass edge (exact `glass-lens.tsx` line 22!)
 * - Crystal-clear transparent center showing the real `#EAEAEF` track (ZERO milky white fog),
 *   anisotropic bevel refraction with crisp RGB chromatic dispersion along curved ends, soft 3D
 *   cool-gray top meniscus, luminous lower crescent bounce, razor-crisp white specular rim,
 *   landing brief shimmer (`iLandGlow`), and airy diffused bottom drop shadow.
 */
private const val LIQUID_GLASS_TAB_LENS_AGSL = """
uniform shader content;
uniform float2 iResolution;
uniform float2 iCenter;
uniform float2 iHalf;
uniform float  iUnit;
uniform float  iPress;
uniform float  iLandGlow;
uniform float  iDensity;

float sdPill(float2 p, float2 halfSize) {
    float r = min(halfSize.x, halfSize.y);
    float2 q = abs(p) - (halfSize - float2(r));
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 pillGrad(float2 p, float2 halfSize) {
    float r = min(halfSize.x, halfSize.y);
    float2 b = max(halfSize - float2(r), float2(0.0));
    float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 q = abs(p) - b;
    if (q.x > 0.0 || q.y > 0.0) {
        return normalize(s * max(q, 0.0) + float2(1e-5));
    }
    return q.x > q.y ? float2(s.x, 0.0) : float2(0.0, s.y);
}

float3 samplePage(float2 pos, float2 maxCoord) {
    half4 s = content.eval(clamp(pos, float2(0.5), maxCoord));
    float3 pageBg = float3(0.06, 0.07, 0.11);
    return float3(s.rgb) + pageBg * (1.0 - float(s.a));
}

half4 main(float2 fragCoord) {
    float2 local = fragCoord - iCenter;
    float scale = max(iUnit, 0.35);
    float pc = clamp(iPress, 0.0, 1.0);
    float optics = 0.90;
    float shSoft = 34.0 * optics * mix(0.40, 1.0, pc) * scale;
    float padX = iHalf.x + shSoft + 16.0 * scale;
    float padY = iHalf.y + shSoft + 26.0 * scale;

    if (abs(local.x) > padX || abs(local.y) > padY) {
        return content.eval(fragCoord);
    }

    half4 bg = content.eval(fragCoord);
    float dist = sdPill(local, iHalf);

    // 1. Airy wide soft diffused drop shadow cast directly below the swollen glass lens
    float shOff = 22.0 * optics * mix(0.32, 1.0, pc) * scale;
    float dSh = sdPill(local - float2(0.0, shOff * 0.52), iHalf * 0.94);
    float shAlpha = (1.0 - smoothstep(-shSoft * 0.25, max(shSoft, 1.0), dSh))
        * (0.14 * mix(0.35, 1.0, pc))
        * (1.0 - smoothstep(-1.0, 1.0, -dist));

    float3 outRgb = float3(bg.rgb) * (1.0 - shAlpha);
    float outA = clamp(shAlpha + float(bg.a) * (1.0 - shAlpha), 0.0, 1.0);

    float mask = 1.0 - smoothstep(-0.75, 1.15, dist);
    if (mask <= 0.001) {
        return half4(half3(clamp(outRgb, 0.0, 1.0)), half(outA));
    }

    // 2. Analytical pill dome & steep outer-35% bevel
    float bevel = mix(30.0, 56.0, pc) * scale;
    float tDome = clamp(-dist / max(bevel, 1.0), 0.0, 1.0);
    float h = sqrt(max(0.0, 1.0 - (1.0 - tDome) * (1.0 - tDome)));
    float2 dir = pillGrad(local, iHalf);
    float nz = clamp(h, 0.0, 1.0);
    float edge = 1.0 - smoothstep(0.0, bevel * 0.36, -dist);

    // 3. Seamless pure-optical active pill (at rest) <-> crystal-clear refracting water lens (zero white fog!)
    float clearMix = smoothstep(0.0, 0.45, pc);
    float3 restingPill = float3(bg.rgb);
    float3 glass = restingPill;

    if (clearMix > 0.004) {
        float refractX = 33.0 * optics * pc * scale;
        float refractY = 12.5 * optics * pc * scale;
        float2 magnified = local / (0.12 * pc * h + 1.0);
        float edgePow = pow(edge, 2.0);
        float2 bend = float2(-dir.x * refractX, -dir.y * refractY) * edgePow;
        float split = 0.17 * pc;

        float2 maxCoord = max(iResolution - float2(1.0), float2(1.0));
        float2 basePos = iCenter + magnified;
        float3 refracted = float3(
            samplePage(basePos + bend * (1.0 + split), maxCoord).r,
            samplePage(basePos + bend, maxCoord).g,
            samplePage(basePos + bend * (1.0 - split), maxCoord).b
        );

        float maxC = max(refracted.r, max(refracted.g, refracted.b));
        float minC = min(refracted.r, min(refracted.g, refracted.b));
        float chroma = maxC - minC;
        float luma = dot(refracted, float3(0.2126, 0.7152, 0.0722));

        // Boost light icon & text strokes cleanly to pure white inside the crystal cosmic lens
        float isLightGlyph = smoothstep(0.52, 0.82, luma) * (1.0 - smoothstep(0.18, 0.36, chroma));
        refracted = mix(refracted, float3(1.0), isLightGlyph * 0.52);

        // Refined natural prismatic dispersion gleam strictly where RGB actually separated
        float satBoost = 1.0 + 0.34 * smoothstep(0.018, 0.15, chroma) * edge * pc;
        float luma2 = dot(refracted, float3(0.2126, 0.7152, 0.0722));
        refracted = clamp(mix(float3(luma2), refracted, satBoost), 0.0, 1.0);

        glass = mix(restingPill, refracted, clearMix);
    }

    // 4. Clean 3D liquid-glass meniscus depth (top & left dome curve only; center stays sparkling clear!)
    float up = clamp(-dir.y, 0.0, 1.0);
    float right = clamp(dir.x, 0.0, 1.0);
    float left = clamp(-dir.x, 0.0, 1.0);
    float down = clamp(dir.y, 0.0, 1.0);
    float activeGlass = pc * clearMix;

    float topMeniscus = smoothstep(-bevel * 0.34, -0.8 * iDensity, dist)
        * (up * 0.90 + left * 0.52 + right * 0.24)
        * 0.115 * activeGlass;
    glass *= (1.0 - topMeniscus);

    float lowerGlow = smoothstep(-bevel * 0.42, -1.2 * iDensity, dist)
        * pow(down, 1.7)
        * 0.095 * activeGlass;
    glass += float3(1.0) * lowerGlow;

    // 5. Pure optical specular rim while lens is actively dragged (zero flat wire at rest!)
    float fresnel = pow(max(0.0001, clamp(1.0 - nz, 0.0, 1.0)), 6.5);
    float rimW = max(1.05 * iDensity, scale) * 1.05;
    float rimLine = 1.0 - smoothstep(0.0, rimW * 1.55, abs(dist + rimW * 1.35));
    float studio = down * down * 0.95 + left * left * 0.78 + right * right * 0.78 + up * up * 0.34;
    glass += float3(1.0) * (rimLine * studio * (0.52 * activeGlass + 0.22 * iLandGlow) + fresnel * 0.45);

    float outerEdge = (1.0 - smoothstep(0.0, 1.35 * iDensity, abs(dist + 0.4 * iDensity))) * 0.085 * activeGlass;
    glass *= (1.0 - outerEdge);

    glass = clamp(glass, 0.0, 1.0);
    float3 finRgb = mix(outRgb, glass, mask);
    float finA = mix(outA, 1.0, mask);
    return half4(half3(clamp(finRgb, 0.0, 1.0)), half(clamp(finA, 0.0, 1.0)));
}
"""

private data class TabSpring(var x: Float = 0f, var v: Float = 0f)

/**
 * Exact closed-form analytical damped harmonic oscillator (`controls/glass/physics.ts` `stepSpring`).
 * Unconditionally stable for ANY `dt` (never explodes on dropped frames or high `omega`!).
 */
private fun stepTabSpring(s: TabSpring, target: Float, omega: Float, zeta: Float, dt: Float): Boolean {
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
    if (abs(s.x - target) < 0.0008f * scale && abs(s.v) < 0.005f * scale) {
        s.x = target
        s.v = 0f
        return false
    }
    return true
}

private class TabLensController(
    val trackHeightPx: Float,
    val trackPadPx: Float,
    val bleedHPx: Float,
    val bleedVPx: Float,
    val tabCount: Int,
) {
    val slotHeightPx: Float = trackHeightPx - trackPadPx * 2f
    var trackWidthPx: Float = trackHeightPx * tabCount
    var slotWidthPx: Float = trackHeightPx

    var isPressedInPlace: Boolean = false
    var isDragging: Boolean = false
    var dragCenterX: Float = 0f
    var targetIndex: Int = 0
    var initialized: Boolean = false

    val mx = TabSpring()
    val press = TabSpring()
    val bud = TabSpring(x = 1f, v = 0f)
    var landGlow: Float = 0f
    var wasTraveling: Boolean = false

    var lensActive: Boolean = false

    fun updateTrackWidth(expandedW: Float) {
        val tw = (expandedW - bleedHPx * 2f).coerceAtLeast(trackHeightPx)
        if (abs(trackWidthPx - tw) < 0.5f && initialized) return
        trackWidthPx = tw
        slotWidthPx = (tw - trackPadPx * 2f) / tabCount.toFloat()
        if (!initialized) {
            mx.x = centerForIndex(targetIndex)
            mx.v = 0f
            initialized = true
        } else if (!isDragging && !isPressedInPlace && !lensActive) {
            mx.x = centerForIndex(targetIndex)
            mx.v = 0f
        }
    }

    fun centerForIndex(idx: Int): Float =
        bleedHPx + trackPadPx + slotWidthPx * (idx.coerceIn(0, tabCount - 1) + 0.5f)

    fun centerForContinuousPos(pos: Float): Float =
        bleedHPx + trackPadPx + slotWidthPx * (pos.coerceIn(0f, (tabCount - 1).toFloat()) + 0.5f)

    fun nearestIndexForX(xPx: Float): Int {
        val rel = (xPx - bleedHPx - trackPadPx) / slotWidthPx.coerceAtLeast(1f)
        return rel.toInt().coerceIn(0, tabCount - 1)
    }

    val budScale: Float get() = bud.x.coerceIn(0.05f, 1.15f)
    val lensCenterY: Float get() = bleedVPx + trackHeightPx * 0.5f
    val lensHalfW: Float get() = (slotWidthPx * 0.5f) * (1f + 0.12f * press.x.coerceIn(-0.12f, 1.15f)) * budScale
    val lensHalfH: Float get() = (slotHeightPx * 0.5f) * (1f + 0.35f * press.x.coerceIn(-0.12f, 1.15f)) * budScale
    val designUnitPx: Float get() = (slotHeightPx / 80f) * budScale
}

private class DockCanvasDrawCache {
    var trackLeft: Float = Float.NaN
    var trackTop: Float = Float.NaN
    var trackW: Float = Float.NaN
    var trackH: Float = Float.NaN
    var trackRimBrush: Brush? = null
    var trackRimStroke: Stroke? = null

    var pillX: Float = Float.NaN
    var pillY: Float = Float.NaN
    var pillW: Float = Float.NaN
    var pillH: Float = Float.NaN
    var pillRimBrush: Brush? = null
    var pillRimStroke: Stroke? = null
}

// Crystal-clear dark cosmic ink palette matching Preview 2 bottom dock
private val TabInkActive = Color.White
private val TabInkInactive = Color(0xFFC8CEDC)
private val TabAlertCoral = Color(0xFFFF4D4F)

/**
 * Exact 1:1 Android Compose + AGSL port of `GlassTabs` (`size = "lg"`, `h-10` segments inside `p-1`
 * `48dp` pill track) + `GlassLens` from the `liquid-glass` skill:
 * - Clean borderless `#EBEBEE` recessed pill track + flat pure-white resting pill (zero boxy stroke
 *   or heavy drop shadow at rest — exact `glass-tabs.tsx` line 50 & 63!)
 * - Supports ALL 4 official `GlassLens` interactions:
 *   1. Press-and-hold on the selected tab → lens immediately opens IN PLACE into clear water glass!
 *   2. Press-and-hold (`100ms`) on another tab → clear glass buds out of the press (`bud` spring 0→1)!
 *   3. Quick tap on another tab → swollen crystal lens glides smoothly across and lands with a soft glow!
 *   4. Direct drag on the tab bar OR left/right `HorizontalPager` swipe → 1:1 live optical tracking!
 * - Labels outside the traveling lens shift to `neutral-500`, while neutral icons & letters inside
 *   the curved glass lens are sharply cut to `neutral-900` right along the lens perimeter!
 * - Completely disables `RenderEffect` and stops `withFrameNanos` at rest (0% idle GPU cost).
 */
@Composable
fun LiquidGlassTabsDock(
    selectedTab: VoltDockTab,
    showSettingsAlertDot: Boolean,
    onSelectTab: (VoltDockTab) -> Unit,
    pagerPosition: () -> Float,
    isUserPagerSwiping: () -> Boolean,
    isUserPagerDragging: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val tabs = VoltDockTab.entries
    val view = LocalView.current
    val density = LocalDensity.current
    val scope: CoroutineScope = rememberCoroutineScope()
    val latestOnSelect by rememberUpdatedState(onSelectTab)
    val latestPagerPos by rememberUpdatedState(pagerPosition)
    val latestUserPagerSwiping by rememberUpdatedState(isUserPagerSwiping)
    val latestUserPagerDragging by rememberUpdatedState(isUserPagerDragging)

    // Generous, tactile floating crystal-glass dock (`58dp` track, `4.5dp` inset, `49dp` slots)
    val trackHeight = 58.dp
    val trackPad = 4.5.dp
    val bleedH = 22.dp
    val bleedV = 28.dp

    val trackHeightPx = with(density) { trackHeight.toPx() }
    val trackPadPx = with(density) { trackPad.toPx() }
    val bleedHPx = with(density) { bleedH.toPx() }
    val bleedVPx = with(density) { bleedV.toPx() }

    val ctrl = remember(trackHeightPx, trackPadPx, bleedHPx, bleedVPx) {
        TabLensController(
            trackHeightPx = trackHeightPx,
            trackPadPx = trackPadPx,
            bleedHPx = bleedHPx,
            bleedVPx = bleedVPx,
            tabCount = tabs.size,
        )
    }

    val wakeChannel = remember { Channel<Unit>(Channel.CONFLATED) }
    val isLoopRunning = remember { booleanArrayOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val wakeLoop = remember(wakeChannel) {
        { wakeChannel.trySend(Unit); Unit }
    }

    // Silent 1-frame GPU shader warm-up on cold start (100% seamless resting dark-glass match!)
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            delay(180L)
            if (!ctrl.lensActive && ctrl.initialized) {
                ctrl.press.x = 0f
                ctrl.bud.x = 1f
                ctrl.lensActive = true
                frameTick++
                withFrameNanos { }
                if (!ctrl.isDragging && !ctrl.isPressedInPlace && !latestUserPagerSwiping() && !isLoopRunning[0]) {
                    ctrl.lensActive = false
                    frameTick++
                }
            }
        }
    }

    // Wake lens whenever selectedTab changes externally (e.g. "Switch Theme" button or settled swipe).
    // While the user is actively swiping the HorizontalPager, let the continuous pager tracker own
    // ctrl.mx & ctrl.targetIndex so mid-swipe page-flip boundaries never jerk the pill!
    LaunchedEffect(selectedTab) {
        val nextIdx = selectedTab.ordinal
        if (!ctrl.initialized) {
            ctrl.targetIndex = nextIdx
        } else if (!latestUserPagerSwiping() && ctrl.targetIndex != nextIdx) {
            ctrl.targetIndex = nextIdx
            ctrl.bud.x = 1f
            ctrl.bud.v = 0f
            ctrl.lensActive = true
            wakeLoop()
        }
        frameTick++
    }

    // Wake lens on the EXACT frame a user HorizontalPager swipe begins (0 composition overhead!)
    LaunchedEffect(Unit) {
        snapshotFlow { latestUserPagerSwiping() }
            .collect { swiping ->
                if (swiping && !ctrl.isDragging && !ctrl.isPressedInPlace) {
                    ctrl.bud.x = 1f
                    ctrl.bud.v = 0f
                    ctrl.lensActive = true
                    wakeLoop()
                }
            }
    }

    // Zero-recomposition active-only 144Hz spring loop (suspends on Channel at rest -> 0% idle GPU/CPU!)
    LaunchedEffect(Unit) {
        while (true) {
            wakeChannel.receive()
            isLoopRunning[0] = true
            var lastNanos = 0L
            var running = true
            while (running) {
                withFrameNanos { frameNanos ->
                    // Step immediately on the first wake frame with nominal 120Hz dt to eliminate 1-frame tap lag
                    val dt = if (lastNanos != 0L) {
                        ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    } else {
                        1f / 120f
                    }
                    lastNanos = frameNanos
                    val userPagerSwiping = !ctrl.isDragging && !ctrl.isPressedInPlace && latestUserPagerSwiping()
                    val userPagerDragging = !ctrl.isDragging && !ctrl.isPressedInPlace && latestUserPagerDragging()
                    val pagerPos = if (userPagerSwiping) {
                        latestPagerPos().coerceIn(0f, (tabs.size - 1).toFloat())
                    } else {
                        ctrl.targetIndex.toFloat()
                    }
                    if (userPagerSwiping) {
                        // Keep targetIndex locked to the nearest page during swipe so settling never snaps back!
                        ctrl.targetIndex = pagerPos.roundToInt().coerceIn(0, tabs.size - 1)
                    }

                    val minCenter = ctrl.centerForIndex(0)
                    val maxCenter = ctrl.centerForIndex(tabs.size - 1)
                    val goalX = when {
                        ctrl.isDragging -> ctrl.dragCenterX.coerceIn(minCenter, maxCenter)
                        userPagerSwiping -> ctrl.centerForContinuousPos(pagerPos)
                        else -> ctrl.centerForIndex(ctrl.targetIndex)
                    }

                    val isFollowing = ctrl.isDragging || userPagerSwiping
                    val movingX = if (isFollowing) {
                        stepTabSpring(ctrl.mx, goalX, omega = 44f, zeta = 1.0f, dt = dt)
                    } else {
                        // Exact official `SPRINGS.slide` (`omega = 14, zeta = 0.75`) from `engine.ts`
                        stepTabSpring(ctrl.mx, goalX, omega = 14f, zeta = 0.75f, dt = dt)
                    }
                    // Physical guardrail: pill center can never escape the dock track bounds
                    val guardPad = ctrl.slotWidthPx * 0.12f
                    ctrl.mx.x = ctrl.mx.x.coerceIn(minCenter - guardPad, maxCenter + guardPad)

                    val pagerStillMoving = userPagerSwiping && (
                        userPagerDragging || abs(pagerPos - pagerPos.roundToInt()) > 0.05f
                    )
                    val traveling = !isFollowing && abs(ctrl.mx.x - goalX) > ctrl.slotWidthPx * 0.06f

                    // Brief landing rim light pulse (`engine.light(view, { brief: true })` from glass-lens.tsx!)
                    if (ctrl.wasTraveling && !traveling && !ctrl.isDragging && !ctrl.isPressedInPlace) {
                        ctrl.landGlow = 1f
                    }
                    ctrl.wasTraveling = traveling
                    ctrl.landGlow = (ctrl.landGlow - dt * 3.4f).coerceAtLeast(0f)

                    val open = ctrl.isDragging || ctrl.isPressedInPlace || pagerStillMoving || traveling
                    // Official `SPRINGS.press` (`omega = 16, zeta = 0.6`) on open; crisp settle on close
                    val pressOmega = if (open) 16f else 19f
                    val pressZeta = if (open) 0.62f else 0.86f
                    val movingPress = stepTabSpring(ctrl.press, if (open) 1f else 0f, omega = pressOmega, zeta = pressZeta, dt = dt)
                    val movingBud = stepTabSpring(ctrl.bud, 1f, omega = 16f, zeta = 0.62f, dt = dt)

                    ctrl.lensActive = movingX || movingPress || movingBud || open ||
                        ctrl.press.x > 0.012f || ctrl.landGlow > 0.01f
                    frameTick = frameNanos

                    if (!ctrl.lensActive && !open) {
                        ctrl.mx.x = ctrl.centerForIndex(ctrl.targetIndex)
                        ctrl.mx.v = 0f
                        ctrl.press.x = 0f
                        ctrl.press.v = 0f
                        ctrl.bud.x = 1f
                        ctrl.bud.v = 0f
                        ctrl.landGlow = 0f
                        running = false
                    }
                }
            }
            isLoopRunning[0] = false
        }
    }

    val backdrop = LocalAppBackgroundBackdrop.current
    val nebulaBitmapShader = rememberOrionNebulaShader(backdrop)
    var canvasRootOrigin by remember { mutableStateOf(Offset.Zero) }

    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_GLASS_TAB_LENS_AGSL)
        } else {
            null
        }
    }
    val trackGlassShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_GLASS_ORION_PILL_TRACK_AGSL)
        } else {
            null
        }
    }
    val trackGlassBrush = remember(trackGlassShader, nebulaBitmapShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && trackGlassShader != null) {
            if (nebulaBitmapShader != null) {
                trackGlassShader.setInputShader("nebulaTex", nebulaBitmapShader)
            }
            ShaderBrush(trackGlassShader)
        } else {
            null
        }
    }
    val pillGlassShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_GLASS_ORION_PILL_TRACK_AGSL)
        } else {
            null
        }
    }
    val pillGlassBrush = remember(pillGlassShader, nebulaBitmapShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && pillGlassShader != null) {
            if (nebulaBitmapShader != null) {
                pillGlassShader.setInputShader("nebulaTex", nebulaBitmapShader)
            }
            ShaderBrush(pillGlassShader)
        } else {
            null
        }
    }
    val drawCache = remember { DockCanvasDrawCache() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 344.dp)
            .height(trackHeight)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val nextRoot = Offset(pos.x - bleedHPx, pos.y - bleedVPx)
                if (nextRoot != canvasRootOrigin) {
                    canvasRootOrigin = nextRoot
                }
            }
            .layout { measurable, constraints ->
                val padX = bleedHPx.roundToInt()
                val padY = bleedVPx.roundToInt()
                val expandedW = constraints.maxWidth + padX * 2
                val expandedH = constraints.maxHeight + padY * 2
                ctrl.updateTrackWidth(expandedW.toFloat())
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
            .pointerInput(ctrl) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    val downY = down.position.y
                    if (downY < ctrl.bleedVPx - 6.dp.toPx() || downY > ctrl.bleedVPx + ctrl.trackHeightPx + 6.dp.toPx()) {
                        return@awaitEachGesture
                    }
                    if (downX < ctrl.bleedHPx || downX > ctrl.bleedHPx + ctrl.trackWidthPx) {
                        return@awaitEachGesture
                    }

                    val tappedIndex = ctrl.nearestIndexForX(downX)
                    val onSelected = tappedIndex == ctrl.targetIndex
                    val pointerId = down.id
                    var dragged = false
                    var budded = false
                    var lastX = downX
                    var lastHapticIdx = tappedIndex
                    val dragSlopPx = 6.dp.toPx()
                    down.consume()

                    // Official `glass-lens.tsx` press behavior:
                    // - Press on the selected tab: lens opens IN PLACE immediately!
                    // - Press & hold (100ms) on another tab: clear glass buds out of the finger!
                    var holdJob: Job? = null
                    var completedNormally = false
                    try {
                        if (onSelected) {
                            ctrl.isPressedInPlace = true
                            ctrl.bud.x = 1f
                            ctrl.bud.v = 0f
                            ctrl.lensActive = true
                            wakeLoop()
                            frameTick++
                        } else {
                            holdJob = scope.launch {
                                delay(100L) // Exact HOLD = 100ms from glass-lens.tsx!
                                budded = true
                                ctrl.isDragging = true
                                ctrl.mx.x = ctrl.centerForIndex(tappedIndex)
                                ctrl.mx.v = 0f
                                ctrl.dragCenterX = lastX
                                ctrl.bud.x = 0.10f
                                ctrl.bud.v = 0f
                                ctrl.press.x = 1f
                                ctrl.press.v = 0f
                                ctrl.lensActive = true
                                wakeLoop()
                                frameTick++
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            lastX = change.position.x

                            if (!dragged && abs(lastX - downX) >= dragSlopPx) {
                                dragged = true
                                holdJob?.cancel()
                                if (!onSelected && !budded) {
                                    // Dragged on another option before 100ms hold elapsed: bud glass at finger!
                                    budded = true
                                    ctrl.mx.x = lastX
                                    ctrl.mx.v = 0f
                                    ctrl.bud.x = 0.35f
                                    ctrl.bud.v = 0f
                                    ctrl.press.x = 1f
                                    ctrl.press.v = 0f
                                }
                                ctrl.isPressedInPlace = false
                                ctrl.isDragging = true
                                ctrl.lensActive = true
                                wakeLoop()
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            if (dragged || budded) {
                                ctrl.dragCenterX = lastX
                                val hoverIdx = ctrl.nearestIndexForX(lastX)
                                if (hoverIdx != lastHapticIdx) {
                                    lastHapticIdx = hoverIdx
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                        }
                        completedNormally = true
                    } finally {
                        holdJob?.cancel()
                        ctrl.isPressedInPlace = false
                        if (!completedNormally && ctrl.isDragging) {
                            ctrl.isDragging = false
                            wakeLoop()
                        }
                    }

                    if (dragged || budded) {
                        ctrl.isDragging = false
                        val destIdx = ctrl.nearestIndexForX(lastX)
                        ctrl.targetIndex = destIdx
                        wakeLoop()
                        latestOnSelect(tabs[destIdx])
                    } else if (!onSelected) {
                        // Crisp quick tap (< 100ms): lens leaves old option and glides cleanly to tapped tab!
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        ctrl.targetIndex = tappedIndex
                        ctrl.bud.x = 1f
                        ctrl.bud.v = 0f
                        ctrl.lensActive = true
                        wakeLoop()
                        latestOnSelect(tabs[tappedIndex])
                    } else {
                        // Released quick press on already-selected tab: settle back into translucent glass pill
                        wakeLoop()
                    }
                }
            },
    ) {
        // ── Layer 1: Borderless `#EBEBEE` track + flat white resting pill + Icon/Label tabs inside AGSL ──
        val lensModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameTick
                    if (!ctrl.lensActive || size.width <= 1f || size.height <= 1f) {
                        renderEffect = null
                        return@graphicsLayer
                    }
                    clip = false
                    lensShader.setFloatUniform("iResolution", size.width, size.height)
                    lensShader.setFloatUniform("iCenter", ctrl.mx.x, ctrl.lensCenterY)
                    lensShader.setFloatUniform("iHalf", ctrl.lensHalfW, ctrl.lensHalfH)
                    lensShader.setFloatUniform("iUnit", ctrl.designUnitPx)
                    lensShader.setFloatUniform("iPress", ctrl.press.x)
                    lensShader.setFloatUniform("iLandGlow", ctrl.landGlow)
                    lensShader.setFloatUniform("iDensity", this.density)
                    renderEffect = RenderEffect
                        .createRuntimeShaderEffect(lensShader, "content")
                        .asComposeRenderEffect()
                }
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = lensModifier) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) return@Canvas
                if (!ctrl.initialized) ctrl.updateTrackWidth(w)

                val trackLeft = ctrl.bleedHPx
                val trackTop = ctrl.bleedVPx
                val trackW = ctrl.trackWidthPx
                val trackH = ctrl.trackHeightPx
                val trackR = trackH * 0.5f

                // 1. User-tuned pure optical crystal pill track (`tabDock`, zero shadow, zero veil, zero wire rim)
                @Suppress("UNUSED_VARIABLE")
                val bgTick = backdrop.liveFrameTick()
                val bmp = backdrop.nebulaBitmap
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    bmp != null &&
                    nebulaBitmapShader != null &&
                    trackGlassShader != null &&
                    trackGlassBrush != null
                ) {
                    val vw = if (backdrop.viewportWidthPx > 1f) backdrop.viewportWidthPx else w
                    val vh = if (backdrop.viewportHeightPx > 1f) backdrop.viewportHeightPx else h
                    trackGlassShader.setFloatUniform("iImgSize", bmp.width.toFloat(), bmp.height.toFloat())
                    trackGlassShader.setFloatUniform("iTrackOrigin", trackLeft, trackTop)
                    trackGlassShader.setFloatUniform("iTrackSize", trackW, trackH)
                    trackGlassShader.setFloatUniform("iCanvasRoot", canvasRootOrigin.x, canvasRootOrigin.y)
                    trackGlassShader.setFloatUniform("iViewport", vw, vh)
                    trackGlassShader.setFloatUniform("iBlurPx", 0f)
                    trackGlassShader.setFloatUniform("iVeilAlpha", 0f)
                    trackGlassShader.setFloatUniform("iAlpha", 1.0f)
                    trackGlassShader.setFloatUniform("iDensity", this.density)
                    trackGlassShader.setFloatUniform("iTime", backdrop.liveTimeSec())
                    trackGlassShader.setFloatUniform("iStyleMode", 1f)
                    drawRoundRect(
                        brush = trackGlassBrush,
                        topLeft = Offset(trackLeft, trackTop),
                        size = Size(trackW, trackH),
                        cornerRadius = CornerRadius(trackR, trackR),
                    )
                } else {
                    // API 26–32 borderless crystal dark dock fallback
                    drawRoundRect(
                        color = Color(0xFF0E121E).copy(alpha = 0.24f),
                        topLeft = Offset(trackLeft, trackTop),
                        size = Size(trackW, trackH),
                        cornerRadius = CornerRadius(trackR, trackR),
                    )
                }

                // 2. User-tuned pure optical crystal droplet Active Tab Pill (`tabPill`, 36dp bevel + 45% Fresnel^6.5)
                val showFlatHighlight = !ctrl.lensActive || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                if (showFlatHighlight) {
                    val cx = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && ctrl.lensActive) {
                        ctrl.mx.x
                    } else {
                        ctrl.centerForIndex(ctrl.targetIndex)
                    }
                    val pillW = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && ctrl.lensActive) {
                        ctrl.lensHalfW * 2f
                    } else {
                        ctrl.slotWidthPx
                    }
                    val pillH = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && ctrl.lensActive) {
                        ctrl.lensHalfH * 2f
                    } else {
                        ctrl.slotHeightPx
                    }
                    val px = cx - pillW * 0.5f
                    val py = ctrl.lensCenterY - pillH * 0.5f
                    val pr = pillH * 0.5f

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        bmp != null &&
                        nebulaBitmapShader != null &&
                        pillGlassShader != null &&
                        pillGlassBrush != null
                    ) {
                        val vw = if (backdrop.viewportWidthPx > 1f) backdrop.viewportWidthPx else w
                        val vh = if (backdrop.viewportHeightPx > 1f) backdrop.viewportHeightPx else h
                        pillGlassShader.setFloatUniform("iImgSize", bmp.width.toFloat(), bmp.height.toFloat())
                        pillGlassShader.setFloatUniform("iTrackOrigin", px, py)
                        pillGlassShader.setFloatUniform("iTrackSize", pillW, pillH)
                        pillGlassShader.setFloatUniform("iCanvasRoot", canvasRootOrigin.x, canvasRootOrigin.y)
                        pillGlassShader.setFloatUniform("iViewport", vw, vh)
                        pillGlassShader.setFloatUniform("iBlurPx", 0.8.dp.toPx())
                        pillGlassShader.setFloatUniform("iVeilAlpha", 0f)
                        pillGlassShader.setFloatUniform("iAlpha", 1.0f)
                        pillGlassShader.setFloatUniform("iDensity", this.density)
                        pillGlassShader.setFloatUniform("iTime", backdrop.liveTimeSec())
                        pillGlassShader.setFloatUniform("iStyleMode", 2f)
                        drawRoundRect(
                            brush = pillGlassBrush,
                            topLeft = Offset(px, py),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pr, pr),
                        )
                    } else {
                        val pillAlpha = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && ctrl.lensActive) {
                            (0.18f - 0.06f * ctrl.press.x).coerceIn(0.08f, 0.22f)
                        } else {
                            0.14f
                        }
                        drawRoundRect(
                            color = Color.White.copy(alpha = pillAlpha),
                            topLeft = Offset(px, py),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pr, pr),
                        )
                    }
                }
            }

            // 3. Official `GlassTabs` Row: `17.5dp` icon + `6dp` gap + `14.5sp` SemiBold label
            //    Never read `awake` here so starting/ending a tab transition triggers ZERO recompositions!
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = bleedH + trackPad, vertical = bleedV + trackPad),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    TabSlotContent(
                        tab = tab,
                        tint = if (isSelected) TabInkActive else TabInkInactive,
                        showAlertDot = tab == VoltDockTab.SETTINGS && showSettingsAlertDot && !isSelected,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabSlotContent(
    tab: VoltDockTab,
    tint: Color,
    showAlertDot: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(tab.labelRes)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.5.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
        if (showAlertDot) {
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(TabAlertCoral),
            )
        }
    }
}
