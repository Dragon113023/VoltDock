package io.github.dragon113023.voltdock.core.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// 1. SHARED AGSL SHADER — Faithful Android 13+ port of `bilalgursen/liquid-glass`
//    `src/components/liquid-glass/controls/glass/runtime.ts` (`FRAGMENT`)
// =================================================================================================

/**
 * Exact Android 13+ AGSL [RenderEffect] port of `bilalgursen/liquid-glass`'s control glass pass
 * (`controls/glass/runtime.ts` `FRAGMENT`, used by both `Switch` and `RangeSlider`):
 * - Rounded stadium pill SDF in design units with squash-and-stretch (`uStretch`)
 * - Hero slider bevel height field (`centre flatness = 1.4` -> inverse `0.7142857`),
 *   finite-difference surface normal (`strength = 42`), steep outer-35% refraction edge
 * - Anisotropic RGB chromatic dispersion (`disp = uDisp * 0.35`) bending the track & `#3291FF`
 *   accent fill beneath the lens
 * - Top reflection, frosted pure-white resting pill (`#FFFFFF -> #E9EBEF`), 3-band inner meniscus
 *   shading, directional studio rim light + Fresnel (`pow(1 - nz, 6)`), warm caustic bounce,
 *   pointer touch light (`uLight`), and dual tight + ambient diffused drop shadow
 * - Premultiplied alpha preserving crystal-clear translucency where the swollen lens overhangs
 *   above/below the track over a cosmic [LiquidGlassSkillCard]!
 */
private const val LIQUID_GLASS_CONTROL_LENS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float  uUnit;
uniform float2 uCenter;
uniform float2 uStretch;
uniform float2 uHalf;
uniform float  uRadius;
uniform float  uBevel;
uniform float  uRefract;
uniform float2 uShift;
uniform float  uMag;
uniform float  uDisp;
uniform float3 uSurface;
uniform float  uTopRefl;
uniform float3 uFrostCenter;
uniform float3 uFrostEdge;
uniform float  uFrost;
uniform float  uInner;
uniform float  uDevicePx;
uniform float  uRim;
uniform float  uCaustic;
uniform float4 uLight;      // xy = offset from center in design units, z = radius, w = intensity
uniform float  uShSoft;
uniform float  uShOff;
uniform float  uShOp;

float sdBox(float2 p, float2 halfSz, float r) {
    float2 q = abs(p) - halfSz + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float domeHeight(float d, float bevel) {
    float t = clamp(-d / max(bevel, 1.0), 0.0, 1.0);
    float inner = 1.0 - pow(max(t, 0.00001), 0.7142857142857143);
    return sqrt(max(0.0, 1.0 - inner * inner));
}

half4 main(float2 fragCoord) {
    float unitSafe = max(uUnit, 0.05);
    float2 p = fragCoord / unitSafe;
    float2 stretchSafe = max(uStretch, float2(0.5));
    float2 local = (p - uCenter) / stretchSafe;

    // Fast-path early exit outside lens + drop shadow bounds (1 texture read)
    float reachX = uHalf.x * stretchSafe.x + uShSoft * 1.65 + 16.0;
    float reachY = uHalf.y * stretchSafe.y + uShOff * 1.65 + uShSoft * 1.65 + 16.0;
    if (abs(p.x - uCenter.x) > reachX || abs(p.y - uCenter.y) > reachY) {
        return content.eval(fragCoord);
    }

    half4 base = content.eval(fragCoord);
    float dist = sdBox(local, uHalf, uRadius);

    // 1. Dual tight + ambient diffused glass drop shadow outside the lens (`runtime.ts` lines 821-823)
    float dNear = sdBox(local - float2(0.0, uShOff), uHalf, uRadius);
    float dFar  = sdBox(local - float2(0.0, uShOff * 1.6), uHalf, uRadius);
    float sNear = (1.0 - smoothstep(-6.0, max(uShSoft, 1.0), dNear)) * uShOp;
    float sFar  = (1.0 - smoothstep(-10.0, max(uShSoft * 1.5, 1.0), dFar)) * uShOp;
    float yGate = smoothstep(-0.1, 0.9, local.y / max(uHalf.y, 1.0)) * 0.92 + 0.08;
    float borderFade = smoothstep(
        0.0,
        14.0,
        min(min(fragCoord.x, fragCoord.y), min(uSize.x - fragCoord.x, uSize.y - fragCoord.y))
    );
    float shRaw = clamp((sNear + sFar) * yGate * smoothstep(-4.0, 14.0, dist), 0.0, 0.85) * borderFade;
    float keep = pow(clamp(1.0 - shRaw, 0.0001, 1.0), 0.45454545454545453);

    float3 outPremul = float3(base.rgb) * keep;
    float outAlpha = clamp(float(base.a) + (1.0 - float(base.a)) * (1.0 - keep), 0.0, 1.0);

    float aa = max(0.85 / unitSafe, 0.05);
    float mask = 1.0 - smoothstep(-aa, aa, dist);
    if (mask <= 0.001) {
        return half4(half3(clamp(outPremul, 0.0, 1.0)), half(outAlpha));
    }

    // 2. Analytical bevel height field, finite-difference normal (`strength = 42`), safe SDF direction
    float h = domeHeight(dist, uBevel);
    float dX = sdBox(local + float2(1.25, 0.0), uHalf, uRadius);
    float dY = sdBox(local + float2(0.0, 1.25), uHalf, uRadius);
    float hX = domeHeight(dX, uBevel);
    float hY = domeHeight(dY, uBevel);
    float3 normal = normalize(float3(-((float2(hX - h, hY - h) / 1.25) * 42.0), 1.0));

    float depth = clamp(1.0 - h, 0.0, 1.0);
    float edge = 1.0 - smoothstep(0.0, max(uBevel * 0.35, 0.5), -dist);
    float2 sdfSlope = float2(dX - dist, dY - dist);
    float2 sdfDir = dot(sdfSlope, sdfSlope) > 1e-8 ? normalize(sdfSlope) : float2(0.0);

    // 3. Refraction with RGB chromatic dispersion (`runtime.ts` lines 754-772)
    float2 refr = -(sdfDir * uRefract * pow(max(edge, 0.0001), 1.6));
    float2 origin = uCenter + uShift;
    float2 magnified = local / (uMag * h + 1.0);
    float disp = uDisp * 0.35;
    float2 maxCoord = max(uSize - float2(0.5), float2(1.0));

    float2 atR = clamp((origin + magnified + refr * (1.0 + disp)) * unitSafe, float2(0.5), maxCoord);
    float2 atG = clamp((origin + magnified + refr) * unitSafe, float2(0.5), maxCoord);
    float2 atB = clamp((origin + magnified + refr * (1.0 - disp)) * unitSafe, float2(0.5), maxCoord);

    half4 texR = content.eval(atR);
    half4 texG = content.eval(atG);
    half4 texB = content.eval(atB);

    float trackCov = clamp(max(float(texR.a), max(float(texG.a), float(texB.a))), 0.0, 1.0);
    float3 glass = float3(
        float(texR.r) + (1.0 - float(texR.a)) * uSurface.r,
        float(texG.g) + (1.0 - float(texG.a)) * uSurface.g,
        float(texB.b) + (1.0 - float(texB.a)) * uSurface.b
    );

    // 4. Top reflection (`runtime.ts` lines 775-776)
    float nx = local.x / max(uHalf.x, 1.0);
    float ny = local.y / max(uHalf.y, 1.0);
    float topMask = (1.0 - smoothstep(-0.05, 0.75, ny)) * (-0.12 * nx + 1.0) * uTopRefl * 0.6 + 0.02;
    float3 topFactor = clamp(float3(1.0) - float3(1.0, 1.0, 0.72) * topMask, float3(0.0001), float3(1.0));
    glass *= pow(topFactor, float3(0.45454545454545453));

    // 5. Frosted resting pill (`#FFFFFF -> #E9EBEF`, `runtime.ts` line 779)
    float3 frostCol = mix(uFrostCenter, uFrostEdge, pow(max(depth, 0.0001), 1.6));
    glass = mix(glass, frostCol, clamp(uFrost, 0.0, 1.0));

    // 6. 3-band inner meniscus shading (`runtime.ts` lines 782-788)
    float up    = clamp(-sdfDir.y, 0.0, 1.0);
    float left  = clamp(-sdfDir.x, 0.0, 1.0);
    float right = clamp( sdfDir.x, 0.0, 1.0);
    float down  = clamp( sdfDir.y, 0.0, 1.0);

    float s1 = smoothstep(uBevel * -0.19, uBevel * -0.024, dist) * (up + left * 0.6 + right * 0.3 + down * 0.15) * uInner * 2.2;
    glass *= pow(clamp(1.0 - s1, 0.0001, 1.0), 0.45454545454545453);

    float s2 = smoothstep(uBevel * -0.73, uBevel * -0.13, dist) * left * uInner * 2.0;
    glass *= pow(clamp(1.0 - s2, 0.0001, 1.0), 0.45454545454545453);

    float bandArg = abs((dist + uBevel * 0.45) / max(uBevel * 0.26, 0.5));
    float s3 = exp(-(bandArg * bandArg)) * (right * 0.9 + up * 0.5 + left * 0.4 + down * 0.3) * uInner * 1.5;
    glass *= pow(clamp(1.0 - s3, 0.0001, 1.0), 0.45454545454545453);

    // 7. Directional studio rim light + chromatic left/bottom tint + Fresnel (`runtime.ts` lines 796-801)
    float3 rimCol = mix(
        float3(1.0),
        mix(float3(0.82, 0.90, 1.08), float3(1.20, 0.95, 0.78), 1.0 - smoothstep(-0.5, 0.1, nx)),
        down * 0.6
    );
    rimCol = mix(rimCol, float3(0.24, 0.68, 1.18), left * 0.55);

    float rimW = max(uDevicePx * 1.1, 1.0);
    float rimRing = 1.0 - smoothstep(0.0, rimW * 1.65, abs(dist + rimW * 1.55));
    float sideY = abs(local.y / 30.0);
    float studioDir = right * right * exp(-(sideY * sideY)) * 0.90
        + down * down * 0.46
        + left * left * 0.58
        + up * up * 0.42;
    float fresnel = pow(clamp(1.0 - normal.z, 0.0001, 1.0), 6.0);
    float3 rimAdd = rimCol * (rimRing * studioDir * uRim + fresnel * (0.14 + 0.10 * right) * (1.0 - uFrost));

    // 8. Warm internal lower caustic (`runtime.ts` line 804)
    float3 causticAdd = float3(1.0, 0.92, 0.86) * (smoothstep(0.68, 0.98, depth) * down * uCaustic * 1.35);

    // 9. Pointer light radial glow (`runtime.ts` line 808)
    float glowW = uLight.w * max(1.0 - length((p - uCenter) - uLight.xy) / max(uLight.z, 0.001), 0.0);
    float3 glowAdd = float3(1.0) * (glowW * 0.36);

    float3 specular = rimAdd + causticAdd + glowAdd;

    // 10. Crystal-clear premultiplied compositing:
    //     - Resting white pill (uFrost -> 1) or track pixels (trackCov -> 1): fully opaque (bodyA = 1)
    //     - Clear glass overhang above/below track: airy crystal transparency with bright additive rim!
    float clearOverhangA = 0.24 + 0.26 * depth;
    float bodyA = clamp(max(max(uFrost, trackCov), clearOverhangA), 0.0, 1.0);
    float3 bodyGlass = clamp(mix(glass, float3(1.0), glowW * 0.45), 0.0, 1.0);
    float3 lensPremul = clamp(bodyGlass * bodyA + specular * (1.0 - uFrost * 0.65), 0.0, 1.0);
    float specPeak = max(specular.r, max(specular.g, specular.b));
    float lensAlpha = clamp(bodyA + specPeak * 0.85 * (1.0 - uFrost * 0.65), 0.0, 1.0);

    float3 finPremul = mix(outPremul, lensPremul, mask);
    float finAlpha = mix(outAlpha, lensAlpha, mask);
    return half4(half3(clamp(finPremul, 0.0, 1.0)), half(clamp(finAlpha, 0.0, 1.0)));
}
"""

// =================================================================================================
// 2. EXACT PHYSICS & OPTICS PORT (`controls/glass/physics.ts` + `draw.ts`)
// =================================================================================================

private data class GlassControlSpring(var x: Float = 0f, var v: Float = 0f)

/**
 * Exact closed-form damped harmonic oscillator from `controls/glass/physics.ts` (`stepSpring`).
 * 100% framerate-independent at 60/90/120/144Hz.
 */
private fun stepGlassControlSpring(
    s: GlassControlSpring,
    target: Float,
    omega: Float,
    zeta: Float,
    dt: Float,
): Boolean {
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
    val settled = abs(s.x - target) < 5e-4f * max(1f, abs(target)) && abs(s.v) < 0.005f
    if (settled) {
        s.x = target
        s.v = 0f
    }
    return !settled
}

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun saturateF(v: Float): Float = v.coerceIn(0f, 1f)

private data class ControlGlassOptics(
    val refraction: Float = 37f,
    val restRefraction: Float = 6f,
    val bevelWidth: Float = 62f,
    val cornerRadius: Float = 126f,
    val magnification: Float = 0f,
    val dispersion: Float = 0.12f,
    val rimIntensity: Float = 0.55f,
    val topReflection: Float = 0.30f,
    val innerShading: Float = 0.10f,
    val causticStrength: Float = 0.08f,
    val shadowOpacity: Float = 0.12f,
    val shadowSoftness: Float = 34f,
    val shadowOffset: Float = 22f,
) {
    fun scaled(k: Float): ControlGlassOptics = copy(
        refraction = refraction * k,
        restRefraction = restRefraction * k,
        bevelWidth = bevelWidth * k,
        shadowSoftness = shadowSoftness * k,
        shadowOffset = shadowOffset * k,
    )
}

private class EvaluatedLensState {
    var x: Float = 0f
    var y: Float = 0f
    var hx: Float = 1f
    var hy: Float = 1f
    var radius: Float = 1f
    var bevel: Float = 2f
    var refract: Float = 0f
    var mag: Float = 0f
    var disp: Float = 0f
    var frost: Float = 1f
    var rim: Float = 0f
    var caustic: Float = 0f
    var inner: Float = 0f
    var topRefl: Float = 0f
    var shadowOpacity: Float = 0f
    var shadowSoftness: Float = 20f
    var shadowOffset: Float = 11f
    var stretchX: Float = 1f
    var stretchY: Float = 1f
    var shiftX: Float = 0f

    fun populateFromPress(
        press: Float,
        restW: Float,
        restH: Float,
        lensW: Float,
        lensH: Float,
        frostAtRest: Float,
        o: ControlGlassOptics,
    ) {
        val p = press.coerceIn(-0.12f, 1.15f)
        val pc = saturateF(press)
        hx = lerpF(restW * 0.5f, lensW * 0.5f, p)
        hy = lerpF(restH * 0.5f, lensH * 0.5f, p)
        frost = frostAtRest * (1f - pc)
        val clear = 1f - frost
        radius = min(lerpF(restH * 0.5f, o.cornerRadius, pc), min(hx, hy) - 0.5f).coerceAtLeast(1f)
        bevel = max(lerpF(restH * 0.42f, o.bevelWidth, pc), 2f)
        refract = lerpF(o.restRefraction, o.refraction, pc) * lerpF(0.06f, 1f, clear)
        mag = o.magnification * pc
        disp = o.dispersion * clear
        rim = o.rimIntensity * lerpF(0.04f, 1f, clear)
        caustic = o.causticStrength * clear
        inner = o.innerShading * clear
        topRefl = o.topReflection * clear
        shadowOpacity = o.shadowOpacity * lerpF(0.55f, 1f, pc) * clear
        shadowSoftness = o.shadowSoftness * lerpF(0.6f, 1f, pc)
        shadowOffset = o.shadowOffset * lerpF(0.5f, 1f, pc)
    }
}

private val DefaultSliderOptics = ControlGlassOptics()
private val LiquidGlassKitBlue = Color(0xFF3291FF)
private val LiquidGlassDarkTrack = Color(0x52FFFFFF)
private val LiquidGlassLightTrack = Color(0xFFC6C5C9)

private val ControlLensShaderPool: RuntimeShaderPool? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RuntimeShaderPool(LIQUID_GLASS_CONTROL_LENS_AGSL, maxSize = 12)
    } else {
        null
    }
}

/**
 * Lazily acquires a pooled AGSL [RuntimeShader] only when a switch/slider actually animates
 * (`sim.lensActive == true`), so opening Settings or scrolling `LazyColumn` compiles ZERO shaders!
 */
private class ControlLensShaderHolder {
    var shader: RuntimeShader? = null
    var staticUploaded: Boolean = false
    var uploadedUnit: Float = Float.NaN

    fun getOrAcquire(): RuntimeShader? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val existing = shader
        if (existing != null) return existing
        val acquired = ControlLensShaderPool?.acquire() ?: return null
        shader = acquired
        staticUploaded = false
        uploadedUnit = Float.NaN
        return acquired
    }

    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val s = shader
            if (s != null) {
                shader = null
                staticUploaded = false
                uploadedUnit = Float.NaN
                ControlLensShaderPool?.release(s)
            }
        }
    }
}

// =================================================================================================
// 3. `LiquidGlassSwitch` — Exact port of `bilalgursen/liquid-glass/controls/Switch.tsx` (Verb: Flip)
// =================================================================================================

enum class LiquidGlassSwitchSize(val trackHeight: Dp) {
    SM(22.dp),
    MD(28.dp),
    LG(36.dp),
}

private const val SW_TRACK_W = 137f
private const val SW_TRACK_H = 60f
private const val SW_KNOB_W = 81f
private const val SW_KNOB_H = 51f
private const val SW_PAD = (SW_TRACK_H - SW_KNOB_H) * 0.5f // 4.5
private const val SW_TRAVEL = SW_TRACK_W - SW_KNOB_W - SW_PAD * 2f // 47
private const val SW_MARGIN_X = 56f
private const val SW_MARGIN_TOP = 46f
private const val SW_MARGIN_BOTTOM = 76f
private const val SW_FLICK_WINDOW_MS = 80L

private class LiquidSwitchSim(initialChecked: Boolean) {
    val pos = GlassControlSpring(x = if (initialChecked) 1f else 0f, v = 0f)
    val press = GlassControlSpring(x = 0f, v = 0f)
    var pressed: Boolean = false
    var dragPos: Float? = null
    var targetChecked: Boolean = initialChecked
    var pointerXDesign: Float = 0f
    var pointerYDesign: Float = 0f
    var lensActive: Boolean = false
    val lens = EvaluatedLensState()
}

/**
 * Authentic `Switch` (`bilalgursen/liquid-glass` — Verb: Flip):
 * - Exact iOS 26 / Liquid Glass proportions (`137 × 60` track, `81 × 51` elongated pill knob)
 * - Resting knob is a pristine pure-white pill (`#FFFFFF -> #E9EBEF`)
 * - While pressed, dragged, OR gliding across the track on a tap, the knob swells by `1.55x` into
 *   a crystal-clear refractive AGSL water lens that bends the `#3291FF` track beneath it with RGB
 *   chromatic dispersion, then settles smoothly back to white
 * - Supports tap, press-and-hold, drag, and flick gestures (while yielding cleanly to vertical
 *   `LazyColumn` scrolls!)
 * - Zero idle GPU cost: stops `withFrameNanos` and disables `RenderEffect` completely at rest!
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: LiquidGlassSwitchSize = LiquidGlassSwitchSize.MD,
    accentColor: Color = LiquidGlassKitBlue,
    inactiveTrackColor: Color = LiquidGlassDarkTrack,
    enabled: Boolean = true,
    lensScale: Float = 1.55f,
    refraction: Float = 26f,
    knobBounce: Float = 0.30f,
    contentDescriptionText: String? = null,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val latestChecked by rememberUpdatedState(checked)
    val latestOnChange by rememberUpdatedState(onCheckedChange)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestKnobBounce by rememberUpdatedState(knobBounce)

    val trackHeightDp = size.trackHeight
    val trackWidthDp = trackHeightDp * (SW_TRACK_W / SW_TRACK_H)
    val unitPx = with(density) { trackHeightDp.toPx() / SW_TRACK_H }
    val bleedLeftPx = SW_MARGIN_X * unitPx
    val bleedTopPx = SW_MARGIN_TOP * unitPx
    val bleedRightPx = SW_MARGIN_X * unitPx
    val bleedBottomPx = SW_MARGIN_BOTTOM * unitPx

    val sim = remember { LiquidSwitchSim(initialChecked = checked) }
    var awake by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val optics = remember(lensScale, refraction) {
        val k = (SW_KNOB_H * lensScale) / 120f
        DefaultSliderOptics.scaled(k).copy(
            refraction = refraction,
            cornerRadius = 999f,
        )
    }

    // Wake spring whenever `checked` changes externally (skip redundant frameTick on initial settled compose!)
    LaunchedEffect(checked) {
        val changed = sim.targetChecked != checked
        sim.targetChecked = checked
        val goal = if (checked) 1f else 0f
        if (abs(sim.pos.x - goal) > 0.002f || sim.press.x > 0.005f) {
            sim.lensActive = true
            awake = true
            frameTick++
        } else if (changed) {
            frameTick++
        }
    }

    // Active-only 120/144Hz spring loop (automatically stops at rest -> 0% idle GPU cost)
    LaunchedEffect(awake) {
        if (!awake) return@LaunchedEffect
        var lastNanos = 0L
        while (awake) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    val target = sim.dragPos ?: if (sim.targetChecked) 1f else 0f
                    val travelling = sim.dragPos == null && abs(sim.pos.x - target) > 0.08f
                    val movingPos = if (sim.dragPos != null) {
                        stepGlassControlSpring(sim.pos, target, omega = 40f, zeta = 1f, dt = dt)
                    } else {
                        stepGlassControlSpring(
                            sim.pos,
                            target,
                            omega = 15f,
                            zeta = (1f - latestKnobBounce).coerceIn(0.35f, 1f),
                            dt = dt,
                        )
                    }
                    val open = sim.pressed || travelling
                    val movingPress = stepGlassControlSpring(
                        sim.press,
                        if (open) 1f else 0f,
                        omega = 16f,
                        zeta = 0.60f,
                        dt = dt,
                    )
                    sim.lensActive = movingPos || movingPress || open || sim.press.x > 0.008f
                    frameTick = frameNanos
                    if (!sim.lensActive && !open) {
                        sim.pos.x = if (sim.targetChecked) 1f else 0f
                        sim.pos.v = 0f
                        sim.press.x = 0f
                        sim.press.v = 0f
                        awake = false
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    val shaderHolder = remember { ControlLensShaderHolder() }
    DisposableEffect(shaderHolder) {
        onDispose { shaderHolder.release() }
    }

    val restKnobH = SW_KNOB_H * unitPx
    val restTop = (SW_MARGIN_TOP + SW_TRACK_H * 0.5f) * unitPx - restKnobH * 0.5f
    val restingPillBrush = remember(restTop, restKnobH) {
        Brush.verticalGradient(
            0.0f to Color.White,
            0.72f to Color(0xFFF9FAFC),
            1.0f to Color(0xFFE9EBEF),
            startY = restTop,
            endY = restTop + restKnobH,
        )
    }
    val fallbackRimStroke = remember(density) { Stroke(width = with(density) { 1.2.dp.toPx() }) }

    val touchSlopPx = with(density) { 8.dp.toPx() }
    val dragThresholdPx = with(density) { 3.dp.toPx() }
    val flickSpeedPxPerMs = 0.11f * density.density

    Box(
        modifier = modifier
            .width(trackWidthDp)
            .height(trackHeightDp)
            .semantics {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
                if (contentDescriptionText != null) {
                    contentDescription = contentDescriptionText
                }
            }
            .layout { measurable, constraints ->
                val baseW = (if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth)
                    .coerceAtLeast(1)
                val baseH = (if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight)
                    .coerceAtLeast(1)
                val padL = bleedLeftPx.roundToInt()
                val padT = bleedTopPx.roundToInt()
                val padR = bleedRightPx.roundToInt()
                val padB = bleedBottomPx.roundToInt()
                val expandedW = baseW + padL + padR
                val expandedH = baseH + padT + padB
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = expandedW,
                        maxWidth = expandedW,
                        minHeight = expandedH,
                        maxHeight = expandedH,
                    ),
                )
                layout(baseW, baseH) {
                    placeable.place(-padL, -padT)
                }
            }
            .pointerInput(unitPx) {
                val trailX = FloatArray(16)
                val trailT = LongArray(16)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!latestEnabled) return@awaitEachGesture

                    val hitPad = 8.dp.toPx()
                    val trackLeft = bleedLeftPx
                    val trackTop = bleedTopPx
                    val trackRight = trackLeft + SW_TRACK_W * unitPx
                    val trackBottom = trackTop + SW_TRACK_H * unitPx
                    if (down.position.x < trackLeft - hitPad ||
                        down.position.x > trackRight + hitPad ||
                        down.position.y < trackTop - hitPad ||
                        down.position.y > trackBottom + hitPad
                    ) {
                        return@awaitEachGesture
                    }

                    val pointerId = down.id
                    val startX = down.position.x
                    val startY = down.position.y
                    val startPos = if (latestChecked) 1f else 0f
                    var movedHorizontally = false
                    var cancelledByVerticalScroll = false
                    var completedNaturally = false

                    var trailCount = 0
                    fun pushTrail(x: Float, t: Long) {
                        if (trailCount < 16) {
                            trailX[trailCount] = x
                            trailT[trailCount] = t
                            trailCount++
                        } else {
                            for (i in 0 until 15) {
                                trailX[i] = trailX[i + 1]
                                trailT[i] = trailT[i + 1]
                            }
                            trailX[15] = x
                            trailT[15] = t
                        }
                    }
                    pushTrail(startX, down.uptimeMillis)

                    sim.pressed = true
                    sim.pointerXDesign = startX / unitPx
                    sim.pointerYDesign = startY / unitPx
                    sim.lensActive = true
                    awake = true
                    frameTick++

                    var lastX = startX
                    var lastTime = down.uptimeMillis

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            lastTime = change.uptimeMillis
                            if (!change.pressed) {
                                change.consume()
                                completedNaturally = true
                                break
                            }

                            val dx = change.position.x - startX
                            val dy = change.position.y - startY
                            lastX = change.position.x
                            sim.pointerXDesign = change.position.x / unitPx
                            sim.pointerYDesign = change.position.y / unitPx
                            pushTrail(lastX, change.uptimeMillis)

                            if (!movedHorizontally && abs(dy) > touchSlopPx && abs(dy) > abs(dx) * 1.25f) {
                                // Yield cleanly to vertical LazyColumn scroll
                                cancelledByVerticalScroll = true
                                break
                            }

                            if (!movedHorizontally && abs(dx) >= dragThresholdPx) {
                                movedHorizontally = true
                            }
                            if (movedHorizontally) {
                                change.consume()
                                sim.dragPos = saturateF(startPos + dx / (SW_TRAVEL * unitPx))
                                awake = true
                                frameTick++
                            }
                        }
                    } finally {
                        sim.pressed = false
                        if (!completedNaturally || cancelledByVerticalScroll) {
                            sim.dragPos = null
                            awake = true
                            frameTick++
                        }
                    }

                    if (!completedNaturally || cancelledByVerticalScroll) {
                        return@awaitEachGesture
                    }

                    val next = if (!movedHorizontally) {
                        !latestChecked
                    } else {
                        var refIdx = 0
                        while (refIdx < trailCount - 1 && lastTime - trailT[refIdx] > SW_FLICK_WINDOW_MS) {
                            refIdx++
                        }
                        val span = (lastTime - trailT[refIdx]).coerceAtLeast(1L)
                        val speed = if (span <= SW_FLICK_WINDOW_MS * 2L) {
                            (lastX - trailX[refIdx]) / span.toFloat()
                        } else {
                            0f
                        }
                        if (abs(speed) >= flickSpeedPxPerMs) {
                            speed > 0f
                        } else {
                            (sim.dragPos ?: startPos) > 0.5f
                        }
                    }

                    sim.dragPos = null
                    sim.targetChecked = next
                    sim.lensActive = true
                    awake = true
                    frameTick++

                    if (next != latestChecked) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        latestOnChange(next)
                    }
                }
            },
    ) {
        val alphaDisabled = if (enabled) 1f else 0.42f
        val lensModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = frameTick
                    alpha = alphaDisabled
                    if (!sim.lensActive || this.size.width <= 1f || this.size.height <= 1f) {
                        renderEffect = null
                        return@graphicsLayer
                    }
                    val lensShader = shaderHolder.getOrAcquire()
                    if (lensShader == null) {
                        renderEffect = null
                        return@graphicsLayer
                    }
                    clip = false
                    val l = sim.lens
                    l.populateFromPress(
                        press = sim.press.x,
                        restW = SW_KNOB_W,
                        restH = SW_KNOB_H,
                        lensW = SW_KNOB_W * lensScale,
                        lensH = SW_KNOB_H * lensScale,
                        frostAtRest = 1f,
                        o = optics,
                    )
                    l.x = SW_MARGIN_X + SW_PAD + SW_KNOB_W * 0.5f + sim.pos.x * SW_TRAVEL
                    l.y = SW_MARGIN_TOP + SW_TRACK_H * 0.5f

                    if (!shaderHolder.staticUploaded) {
                        lensShader.setFloatUniform("uStretch", 1f, 1f)
                        lensShader.setFloatUniform("uShift", 0f, 0f)
                        lensShader.setFloatUniform("uSurface", 0.08f, 0.10f, 0.16f)
                        lensShader.setFloatUniform("uFrostCenter", 1.0f, 1.0f, 1.0f)
                        lensShader.setFloatUniform("uFrostEdge", 0.914f, 0.922f, 0.937f)
                        shaderHolder.staticUploaded = true
                    }
                    if (shaderHolder.uploadedUnit != unitPx) {
                        lensShader.setFloatUniform("uUnit", unitPx)
                        lensShader.setFloatUniform("uDevicePx", (1f / unitPx).coerceAtLeast(0.5f))
                        shaderHolder.uploadedUnit = unitPx
                    }

                    val pc = saturateF(sim.press.x)
                    lensShader.setFloatUniform("uSize", this.size.width, this.size.height)
                    lensShader.setFloatUniform("uCenter", l.x, l.y)
                    lensShader.setFloatUniform("uHalf", l.hx, l.hy)
                    lensShader.setFloatUniform("uRadius", l.radius)
                    lensShader.setFloatUniform("uBevel", l.bevel)
                    lensShader.setFloatUniform("uRefract", l.refract)
                    lensShader.setFloatUniform("uMag", l.mag)
                    lensShader.setFloatUniform("uDisp", l.disp)
                    lensShader.setFloatUniform("uTopRefl", l.topRefl)
                    lensShader.setFloatUniform("uFrost", l.frost)
                    lensShader.setFloatUniform("uInner", l.inner)
                    lensShader.setFloatUniform("uRim", l.rim)
                    lensShader.setFloatUniform("uCaustic", l.caustic)
                    lensShader.setFloatUniform(
                        "uLight",
                        (sim.pointerXDesign - l.x).coerceIn(-l.hx, l.hx),
                        (sim.pointerYDesign - l.y).coerceIn(-l.hy, l.hy),
                        max(l.hx, l.hy) * 1.45f,
                        if (sim.pressed) 0.55f * pc else 0f,
                    )
                    lensShader.setFloatUniform("uShSoft", l.shadowSoftness)
                    lensShader.setFloatUniform("uShOff", l.shadowOffset)
                    lensShader.setFloatUniform("uShOp", l.shadowOpacity)

                    renderEffect = RenderEffect
                        .createRuntimeShaderEffect(lensShader, "content")
                        .asComposeRenderEffect()
                }
        } else {
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = alphaDisabled }
        }

        Canvas(modifier = lensModifier) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val trackX = bleedLeftPx
            val trackY = bleedTopPx
            val trackW = SW_TRACK_W * unitPx
            val trackH = SW_TRACK_H * unitPx
            val trackR = trackH * 0.5f

            // 1. Inactive pill track + subtle translucent glass hairline contour
            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(trackX, trackY),
                size = Size(trackW, trackH),
                cornerRadius = CornerRadius(trackR, trackR),
            )

            // 2. Active accent fill (`#3291FF`) cross-fading smoothly with `pos.x` (`Switch.tsx` line 104)
            val fillOpacity = saturateF(sim.pos.x)
            if (fillOpacity > 0.002f) {
                drawRoundRect(
                    color = accentColor.copy(alpha = accentColor.alpha * fillOpacity),
                    topLeft = Offset(trackX, trackY),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(trackR, trackR),
                )
            }

            // 3. Draw resting white pill directly when settled (0% idle GPU cost!) OR fallback on API 26-32
            val drawCanvasKnob = !sim.lensActive || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            if (drawCanvasKnob) {
                val p = sim.press.x.coerceIn(-0.12f, 1.15f)
                val pc = saturateF(sim.press.x)
                val knobW = lerpF(SW_KNOB_W, SW_KNOB_W * lensScale, if (sim.lensActive) p else 0f) * unitPx
                val knobH = lerpF(SW_KNOB_H, SW_KNOB_H * lensScale, if (sim.lensActive) p else 0f) * unitPx
                val cx = (SW_MARGIN_X + SW_PAD + SW_KNOB_W * 0.5f + sim.pos.x * SW_TRAVEL) * unitPx
                val cy = (SW_MARGIN_TOP + SW_TRACK_H * 0.5f) * unitPx
                val left = cx - knobW * 0.5f
                val top = cy - knobH * 0.5f
                val r = knobH * 0.5f
                val clear = if (sim.lensActive) pc else 0f

                // Subtle soft drop shadow under the pill
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.14f + 0.08f * clear),
                    topLeft = Offset(left, top + 1.5.dp.toPx() * (1f + clear)),
                    size = Size(knobW, knobH),
                    cornerRadius = CornerRadius(r, r),
                )

                // Pristine pure-white resting pill (zero allocation via cached Brush) -> translucent crystal on API 26-32
                if (clear <= 0.001f) {
                    drawRoundRect(
                        brush = restingPillBrush,
                        topLeft = Offset(left, top),
                        size = Size(knobW, knobH),
                        cornerRadius = CornerRadius(r, r),
                    )
                } else {
                    val pillAlpha = lerpF(1f, 0.34f, clear)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = pillAlpha),
                            0.72f to Color(0xFFF9FAFC).copy(alpha = pillAlpha),
                            1.0f to Color(0xFFE9EBEF).copy(alpha = pillAlpha),
                            startY = top,
                            endY = top + knobH,
                        ),
                        topLeft = Offset(left, top),
                        size = Size(knobW, knobH),
                        cornerRadius = CornerRadius(r, r),
                    )
                }
                if (clear > 0.05f) {
                    val inset = 0.75.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.85f * clear),
                            0.5f to Color.White.copy(alpha = 0.25f * clear),
                            1.0f to Color.White.copy(alpha = 0.75f * clear),
                            start = Offset(left, top),
                            end = Offset(left + knobW, top + knobH),
                        ),
                        topLeft = Offset(left + inset, top + inset),
                        size = Size((knobW - inset * 2f).coerceAtLeast(1f), (knobH - inset * 2f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                        style = fallbackRimStroke,
                    )
                }
            }
        }
    }
}

// =================================================================================================
// 4. `LiquidGlassRangeSlider` — Exact port of `bilalgursen/liquid-glass/controls/RangeSlider.tsx`
//    (Verb: Slide)
// =================================================================================================

enum class LiquidGlassSliderSize(val trackHeight: Dp) {
    SM(8.dp),
    MD(10.dp),
    LG(12.dp),
}

private const val SL_TRACK = 32f
private const val SL_REST_W = 132f
private const val SL_REST_H = 68f
private const val SL_LENS_W = 245f
private const val SL_LENS_H = 120f
private const val SL_PRESS_LEAD = 22f
private const val SL_MIN_LENS = SL_REST_H / SL_LENS_H
private const val SL_MARGIN_X = 76f
private const val SL_MARGIN_TOP = 74f
private const val SL_MARGIN_BOTTOM = 110f

private class LiquidSliderSim(initialFraction: Float) {
    val valueSpring = GlassControlSpring(x = initialFraction, v = 0f)
    val press = GlassControlSpring(x = 0f, v = 0f)
    var stretch: Float = 0f
    var pressed: Boolean = false
    var targetFraction: Float = initialFraction
    var trackWidthPx: Float = 200f
    var pointerXDesign: Float = 0f
    var pointerYDesign: Float = 0f
    var lensActive: Boolean = false
    val lens = EvaluatedLensState()

    fun lengthDesign(unitPx: Float): Float = (trackWidthPx / max(unitPx, 0.05f)).coerceAtLeast(1f)

    fun computeGlassCenterX(
        unitPx: Float,
        scale: Float,
        lensHx: Float,
        pc: Float,
    ): Float {
        val len = lengthDesign(unitPx)
        val inset = lensHx * (1f - 0.44f * pc)
        val raw = valueSpring.x * len - SL_PRESS_LEAD * scale * pc
        return raw.coerceIn(inset, max(inset, len - inset))
    }
}

/**
 * Authentic `RangeSlider` (`bilalgursen/liquid-glass` — Verb: Slide):
 * - Compact white pill thumb at rest (`132 × 68` on a `32`-unit track) that opens into a wide,
 *   luminous crystal-clear glass lens (`245 × 120`) while held
 * - Velocity-driven squash-and-stretch (`motionStretch = 3`, `motionSmoothing = 30`) with internal
 *   refractive backdrop lag (`shiftX = stretch * -60`) and RGB chromatic dispersion (`0.12`)
 * - Supports optional [startIcon] / [endIcon] (e.g. moon / sun for brightness, matching the skill's
 *   RangeSlider brightness demo!)
 * - Conflict-free gestures inside `LazyColumn` + `HorizontalPager`: yields cleanly to vertical
 *   scrolling while locking horizontal drags immediately so `HorizontalPager` never steals input
 * - Zero idle GPU cost: stops `withFrameNanos` and disables `RenderEffect` completely at rest!
 */
@Composable
fun LiquidGlassRangeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    step: Float = 0f,
    size: LiquidGlassSliderSize = LiquidGlassSliderSize.MD,
    accentColor: Color = LiquidGlassKitBlue,
    inactiveTrackColor: Color = LiquidGlassDarkTrack,
    startIcon: ImageVector? = null,
    endIcon: ImageVector? = null,
    iconTint: Color = Color(0xFFD2D8EA),
    lensScale: Float = 1f,
    refraction: Float = 37f,
    dispersion: Float = 0.12f,
    rimIntensity: Float = 0.55f,
    motionStretch: Float = 3f,
    motionSmoothing: Float = 30f,
    pressSpeed: Float = 16f,
    pressBounce: Float = 0.40f,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    val density = LocalDensity.current

    val minV = valueRange.start
    val maxV = valueRange.endInclusive
    val span = (maxV - minV).coerceAtLeast(1e-5f)
    val initialFrac = saturateF((value - minV) / span)

    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestMotionStretch by rememberUpdatedState(motionStretch)
    val latestMotionSmoothing by rememberUpdatedState(motionSmoothing)
    val latestPressSpeed by rememberUpdatedState(pressSpeed)
    val latestPressBounce by rememberUpdatedState(pressBounce)
    val latestUnitPx by rememberUpdatedState(with(density) { size.trackHeight.toPx() / SL_TRACK })

    val unitPx = latestUnitPx
    val areaHeightDp = with(density) { (SL_REST_H * unitPx).toDp() + 10.dp }
    val areaHeightPx = with(density) { areaHeightDp.toPx() }
    val bleedLeftPx = SL_MARGIN_X * unitPx
    val bleedRightPx = SL_MARGIN_X * unitPx
    val bleedTopPx = (SL_MARGIN_TOP - SL_REST_H * 0.5f) * unitPx
    val bleedBottomPx = (SL_MARGIN_BOTTOM - SL_REST_H * 0.5f) * unitPx
    val areaCenterY = bleedTopPx + areaHeightPx * 0.5f

    val clampedScale = lensScale.coerceIn(SL_MIN_LENS, 1f)
    val heldW = SL_LENS_W * clampedScale
    val heldH = SL_LENS_H * clampedScale
    val optics = remember(clampedScale, refraction, dispersion, rimIntensity) {
        val full = DefaultSliderOptics.copy(
            refraction = refraction,
            dispersion = dispersion,
            rimIntensity = rimIntensity,
        )
        if (clampedScale == 1f) full else full.scaled(clampedScale)
    }

    val sim = remember { LiquidSliderSim(initialFraction = initialFrac) }
    var awake by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }

    // Sync external value changes smoothly (skip redundant frameTick on initial settled compose!)
    LaunchedEffect(initialFrac) {
        if (!sim.pressed) {
            val changed = abs(sim.targetFraction - initialFrac) > 1e-5f
            sim.targetFraction = initialFrac
            if (abs(sim.valueSpring.x - initialFrac) > 0.001f || sim.press.x > 0.005f) {
                awake = true
                frameTick++
            } else if (changed) {
                frameTick++
            }
        }
    }

    // Active-only 120/144Hz physics loop (automatically stops at rest -> 0% idle GPU cost)
    LaunchedEffect(awake) {
        if (!awake) return@LaunchedEffect
        var lastNanos = 0L
        while (awake) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    val moving = stepGlassControlSpring(
                        sim.valueSpring,
                        sim.targetFraction,
                        omega = max(latestMotionSmoothing, 0.01f),
                        zeta = 1f,
                        dt = dt,
                    )
                    // Velocity-driven squash & stretch (`RangeSlider.tsx` lines 203-205)
                    val speed = sim.valueSpring.v * sim.lengthDesign(latestUnitPx)
                    val targetStretch = (speed * 3e-5f * latestMotionStretch).coerceIn(-0.04f, 0.04f)
                    sim.stretch += (targetStretch - sim.stretch) * min(1f, dt * 18f)

                    val zeta = (1f - latestPressBounce).coerceIn(0.05f, 1f)
                    val pressing = stepGlassControlSpring(
                        sim.press,
                        if (sim.pressed) 1f else 0f,
                        omega = max(latestPressSpeed, 0.01f),
                        zeta = zeta,
                        dt = dt,
                    )

                    val stretchActive = abs(sim.stretch) > 1e-4f
                    sim.lensActive = sim.pressed || pressing || sim.press.x > 0.008f || stretchActive
                    frameTick = frameNanos

                    if (!moving && !pressing && !sim.pressed && !stretchActive && sim.press.x <= 0.008f) {
                        sim.valueSpring.x = sim.targetFraction
                        sim.valueSpring.v = 0f
                        sim.press.x = 0f
                        sim.press.v = 0f
                        sim.stretch = 0f
                        sim.lensActive = false
                        awake = false
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    val shaderHolder = remember { ControlLensShaderHolder() }
    DisposableEffect(shaderHolder) {
        onDispose { shaderHolder.release() }
    }

    val restThumbH = SL_REST_H * unitPx
    val restThumbTop = areaCenterY - restThumbH * 0.5f
    val restingThumbBrush = remember(restThumbTop, restThumbH) {
        Brush.verticalGradient(
            0.0f to Color.White,
            0.72f to Color(0xFFF9FAFC),
            1.0f to Color(0xFFE9EBEF),
            startY = restThumbTop,
            endY = restThumbTop + restThumbH,
        )
    }
    val fallbackRimStroke = remember(density) { Stroke(width = with(density) { 1.2.dp.toPx() }) }

    val touchSlopPx = with(density) { 8.dp.toPx() }
    val iconSizeDp = (size.trackHeight + 6.dp).coerceAtLeast(16.dp)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (startIcon != null) {
            Icon(
                imageVector = startIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSizeDp),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(areaHeightDp)
                .layout { measurable, constraints ->
                    val trackW = (if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth)
                        .coerceAtLeast(1)
                    val baseH = (if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight)
                        .coerceAtLeast(1)
                    sim.trackWidthPx = trackW.toFloat()
                    val padL = bleedLeftPx.roundToInt()
                    val padR = bleedRightPx.roundToInt()
                    val padT = bleedTopPx.roundToInt()
                    val padB = bleedBottomPx.roundToInt()
                    val expandedW = trackW + padL + padR
                    val expandedH = baseH + padT + padB
                    val placeable = measurable.measure(
                        constraints.copy(
                            minWidth = expandedW,
                            maxWidth = expandedW,
                            minHeight = expandedH,
                            maxHeight = expandedH,
                        ),
                    )
                    layout(trackW, baseH) {
                        placeable.place(-padL, -padT)
                    }
                }
                .pointerInput(unitPx, minV, maxV, step) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!latestEnabled) return@awaitEachGesture

                        val trackLeft = bleedLeftPx
                        val trackW = sim.trackWidthPx.coerceAtLeast(1f)
                        val hitHalfH = with(density) { 24.dp.toPx() }

                        if (down.position.x < trackLeft - 14.dp.toPx() ||
                            down.position.x > trackLeft + trackW + 14.dp.toPx() ||
                            abs(down.position.y - areaCenterY) > hitHalfH
                        ) {
                            return@awaitEachGesture
                        }

                        val pointerId = down.id
                        val downLocalX = down.position.x - trackLeft
                        val startY = down.position.y
                        val beforeValue = latestValue
                        val beforeFrac = saturateF((beforeValue - minV) / span)
                        var lastEmitted = beforeValue

                        fun emitStep(frac: Float, prevHapticBucket: Int): Int {
                            val clamped = saturateF(frac)
                            val raw = minV + clamped * span
                            val stepped = if (step > 0f) {
                                (minV + ((raw - minV) / step).roundToInt() * step).coerceIn(minV, maxV)
                            } else {
                                raw.coerceIn(minV, maxV)
                            }
                            val nextFrac = saturateF((stepped - minV) / span)
                            sim.targetFraction = nextFrac
                            awake = true
                            frameTick++
                            if (abs(stepped - lastEmitted) > 1e-5f) {
                                lastEmitted = stepped
                                latestOnChange(stepped)
                            }
                            val bucket = (nextFrac * 16f).roundToInt()
                            if (bucket != prevHapticBucket) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            return bucket
                        }

                        // Compute whether the touch landed on the thumb or on the track (`RangeSlider.tsx` line 250)
                        val curHx = lerpF(SL_REST_W * 0.5f, heldW * 0.5f, saturateF(sim.press.x))
                        val curGx = sim.computeGlassCenterX(unitPx, clampedScale, curHx, saturateF(sim.press.x))
                        val tappedTrackFar = abs(downLocalX / unitPx - curGx) > curHx + 8f

                        var startFraction = beforeFrac
                        var hapticBucket = (beforeFrac * 16f).roundToInt()
                        var lockedHorizontal = !tappedTrackFar
                        var moved = false
                        var cancelledByVerticalScroll = false
                        var completedNaturally = false

                        sim.pressed = true
                        sim.pointerXDesign = down.position.x / unitPx
                        sim.pointerYDesign = down.position.y / unitPx
                        sim.lensActive = true
                        awake = true
                        frameTick++

                        // If grabbing directly on the pill thumb, consume down so HorizontalPager won't steal it
                        if (!tappedTrackFar) {
                            down.consume()
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }

                        var lastLocalX = downLocalX

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    completedNaturally = true
                                    break
                                }

                                val curLocalX = change.position.x - trackLeft
                                val dx = curLocalX - downLocalX
                                val dy = change.position.y - startY
                                lastLocalX = curLocalX
                                sim.pointerXDesign = change.position.x / unitPx
                                sim.pointerYDesign = change.position.y / unitPx

                                if (!lockedHorizontal) {
                                    if (abs(dy) > touchSlopPx && abs(dy) > abs(dx) * 1.25f) {
                                        // Yield cleanly to vertical LazyColumn scroll
                                        cancelledByVerticalScroll = true
                                        break
                                    }
                                    if (abs(dx) > touchSlopPx * 0.5f) {
                                        lockedHorizontal = true
                                        if (tappedTrackFar) {
                                            startFraction = saturateF(downLocalX / trackW)
                                            hapticBucket = emitStep(startFraction, hapticBucket)
                                        }
                                    }
                                }

                                if (lockedHorizontal) {
                                    change.consume()
                                    if (abs(dx) > 3f) moved = true
                                    val nextFrac = saturateF(startFraction + dx / trackW)
                                    hapticBucket = emitStep(nextFrac, hapticBucket)
                                }
                            }
                        } finally {
                            sim.pressed = false
                            awake = true
                            frameTick++
                        }

                        if (!completedNaturally || cancelledByVerticalScroll) {
                            if (!moved) {
                                sim.targetFraction = beforeFrac
                                if (abs(lastEmitted - beforeValue) > 1e-5f) {
                                    latestOnChange(beforeValue)
                                }
                            } else {
                                latestOnChangeFinished()
                            }
                        } else if (!moved && tappedTrackFar) {
                            // Clean tap on the track -> jump directly to tapped position!
                            emitStep(saturateF(lastLocalX / trackW), hapticBucket)
                            latestOnChangeFinished()
                        } else if (moved || abs(lastEmitted - beforeValue) > 1e-5f) {
                            latestOnChangeFinished()
                        }
                    }
                },
        ) {
            val alphaDisabled = if (enabled) 1f else 0.42f

            val lensModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        @Suppress("UNUSED_VARIABLE")
                        val tick = frameTick
                        alpha = alphaDisabled
                        if (!sim.lensActive || this.size.width <= 1f || this.size.height <= 1f) {
                            renderEffect = null
                            return@graphicsLayer
                        }
                        val lensShader = shaderHolder.getOrAcquire()
                        if (lensShader == null) {
                            renderEffect = null
                            return@graphicsLayer
                        }
                        clip = false
                        val l = sim.lens
                        l.populateFromPress(
                            press = sim.press.x,
                            restW = SL_REST_W,
                            restH = SL_REST_H,
                            lensW = heldW,
                            lensH = heldH,
                            frostAtRest = 1f,
                            o = optics,
                        )
                        val pc = saturateF(sim.press.x)
                        val gx = sim.computeGlassCenterX(unitPx, clampedScale, l.hx, pc)
                        l.x = SL_MARGIN_X + gx
                        l.y = areaCenterY / unitPx
                        l.stretchX = 1f + abs(sim.stretch)
                        l.stretchY = 1f - abs(sim.stretch) * 0.45f
                        l.shiftX = sim.stretch * -60f

                        if (!shaderHolder.staticUploaded) {
                            lensShader.setFloatUniform("uSurface", 0.08f, 0.10f, 0.16f)
                            lensShader.setFloatUniform("uFrostCenter", 1.0f, 1.0f, 1.0f)
                            lensShader.setFloatUniform("uFrostEdge", 0.914f, 0.922f, 0.937f)
                            shaderHolder.staticUploaded = true
                        }
                        if (shaderHolder.uploadedUnit != unitPx) {
                            lensShader.setFloatUniform("uUnit", unitPx)
                            lensShader.setFloatUniform("uDevicePx", (1f / unitPx).coerceAtLeast(0.5f))
                            shaderHolder.uploadedUnit = unitPx
                        }

                        lensShader.setFloatUniform("uSize", this.size.width, this.size.height)
                        lensShader.setFloatUniform("uCenter", l.x, l.y)
                        lensShader.setFloatUniform("uStretch", l.stretchX, l.stretchY)
                        lensShader.setFloatUniform("uHalf", l.hx, l.hy)
                        lensShader.setFloatUniform("uRadius", l.radius)
                        lensShader.setFloatUniform("uBevel", l.bevel)
                        lensShader.setFloatUniform("uRefract", l.refract)
                        lensShader.setFloatUniform("uShift", l.shiftX, 0f)
                        lensShader.setFloatUniform("uMag", l.mag)
                        lensShader.setFloatUniform("uDisp", l.disp)
                        lensShader.setFloatUniform("uTopRefl", l.topRefl)
                        lensShader.setFloatUniform("uFrost", l.frost)
                        lensShader.setFloatUniform("uInner", l.inner)
                        lensShader.setFloatUniform("uRim", l.rim)
                        lensShader.setFloatUniform("uCaustic", l.caustic)
                        lensShader.setFloatUniform(
                            "uLight",
                            (sim.pointerXDesign - l.x).coerceIn(-l.hx, l.hx),
                            (sim.pointerYDesign - l.y).coerceIn(-l.hy, l.hy),
                            max(l.hx, l.hy) * 1.45f,
                            if (sim.pressed) 0.55f * pc else 0f,
                        )
                        lensShader.setFloatUniform("uShSoft", l.shadowSoftness)
                        lensShader.setFloatUniform("uShOff", l.shadowOffset)
                        lensShader.setFloatUniform("uShOp", l.shadowOpacity)

                        renderEffect = RenderEffect
                            .createRuntimeShaderEffect(lensShader, "content")
                            .asComposeRenderEffect()
                    }
            } else {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = alphaDisabled }
            }

            Canvas(modifier = lensModifier) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick
                val trackX = bleedLeftPx
                val trackW = sim.trackWidthPx.coerceAtLeast(1f)
                val trackH = SL_TRACK * unitPx
                val trackTop = areaCenterY - trackH * 0.5f
                val trackR = trackH * 0.5f

                // 1. Inactive pill track (`drawTrack` from `draw.ts`)
                drawRoundRect(
                    color = inactiveTrackColor,
                    topLeft = Offset(trackX, trackTop),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(trackR, trackR),
                )

                // 2. Active accent fill pill (`#3291FF`)
                val fillW = max(trackH, sim.valueSpring.x * trackW).coerceIn(0f, trackW)
                if (sim.valueSpring.x > 0.001f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(trackX, trackTop),
                        size = Size(fillW, trackH),
                        cornerRadius = CornerRadius(trackR, trackR),
                    )
                }

                // 3. Draw resting white pill directly at rest (0% idle GPU cost!) OR fallback on API 26-32
                val drawCanvasThumb = !sim.lensActive || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                if (drawCanvasThumb) {
                    val p = if (sim.lensActive) sim.press.x.coerceIn(-0.12f, 1.15f) else 0f
                    val pc = saturateF(p)
                    val sx = 1f + abs(sim.stretch)
                    val sy = 1f - abs(sim.stretch) * 0.45f
                    val thumbW = lerpF(SL_REST_W, heldW, p) * sx * unitPx
                    val thumbH = lerpF(SL_REST_H, heldH, p) * sy * unitPx
                    val gx = sim.computeGlassCenterX(unitPx, clampedScale, thumbW / (2f * unitPx), pc)
                    val cx = trackX + gx * unitPx
                    val cy = areaCenterY
                    val left = cx - thumbW * 0.5f
                    val top = cy - thumbH * 0.5f
                    val r = thumbH * 0.5f

                    // Soft grounding shadow
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.16f + 0.08f * pc),
                        topLeft = Offset(left, top + 2.dp.toPx() * (1f + pc)),
                        size = Size(thumbW, thumbH),
                        cornerRadius = CornerRadius(r, r),
                    )

                    if (pc <= 0.001f && abs(sim.stretch) <= 1e-4f) {
                        drawRoundRect(
                            brush = restingThumbBrush,
                            topLeft = Offset(left, top),
                            size = Size(thumbW, thumbH),
                            cornerRadius = CornerRadius(r, r),
                        )
                    } else {
                        val pillAlpha = lerpF(1f, 0.34f, pc)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = pillAlpha),
                                0.72f to Color(0xFFF9FAFC).copy(alpha = pillAlpha),
                                1.0f to Color(0xFFE9EBEF).copy(alpha = pillAlpha),
                                startY = top,
                                endY = top + thumbH,
                            ),
                            topLeft = Offset(left, top),
                            size = Size(thumbW, thumbH),
                            cornerRadius = CornerRadius(r, r),
                        )
                    }

                    if (pc > 0.05f) {
                        val inset = 0.75.dp.toPx()
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                0.0f to Color.White.copy(alpha = 0.85f * pc),
                                0.5f to Color.White.copy(alpha = 0.25f * pc),
                                1.0f to Color.White.copy(alpha = 0.75f * pc),
                                start = Offset(left, top),
                                end = Offset(left + thumbW, top + thumbH),
                            ),
                            topLeft = Offset(left + inset, top + inset),
                            size = Size((thumbW - inset * 2f).coerceAtLeast(1f), (thumbH - inset * 2f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                            style = fallbackRimStroke,
                        )
                    }
                }
            }
        }

        if (endIcon != null) {
            Icon(
                imageVector = endIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSizeDp),
            )
        }
    }
}
