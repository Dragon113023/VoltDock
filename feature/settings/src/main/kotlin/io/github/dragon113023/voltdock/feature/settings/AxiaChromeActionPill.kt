package io.github.dragon113023.voltdock.feature.settings

import android.graphics.RuntimeShader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import kotlin.math.PI

/**
 * 1:1 Android 13+ AGSL recreation of Axia's liquid-chrome prismatic pill
 * (`(5) X 上的 Axia ⎈♡：“Would you actually use this_ 👀” _ X.mp4`):
 * - Soft recessed outer stadium pill cradle (`#F4F5F8` + whisper hairline perimeter & outer shadow)
 * - Soft neutral drop shadow floating the inner white pill cleanly inside the outer well
 * - Razor-crisp `1.55dp` rotating liquid-chrome metallic rim computed via physical RGB angular
 *   chromatic dispersion across a high-contrast mirror-chrome environment (silver ↔ deep obsidian
 *   black ↔ blinding platinum flashes → naturally producing crisp red-gold & cyan-cobalt optical
 *   caustics strictly along every dark/bright reflection edge, ZERO cheap rainbow noise!)
 * - Satin pure-white pill interior (`#FAFAFD → #F5F6F9`) with inlaid inner lip depth.
 */
private const val AXIA_CHROME_PILL_AGSL = """
uniform float2 iResolution;
uniform float  iTime;
uniform float  iDensity;
uniform float  iPress;

float sdPill(float2 p, float2 hs) {
    float r = min(hs.x, hs.y);
    float2 q = abs(p) - (hs - float2(r));
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float chromeEnv(float a) {
    float w1 = sin(a);
    float w3 = cos(a * 3.0 - 0.55);

    // Clean brushed liquid-silver midtone base
    float base = 0.72 + 0.14 * w1;

    // Deep mirror-obsidian reflection valleys
    float dark1 = smoothstep(0.52, 0.82, sin(a + 0.35));
    float dark2 = smoothstep(0.62, 0.88, sin(a * 2.0 - 1.15));
    float v = base * (1.0 - 0.94 * dark1) * (1.0 - 0.92 * dark2);

    // Crisp platinum-white specular bursts triggering optical R/Y and C/B prism flares
    float flash1 = smoothstep(0.84, 0.97, sin(a + 1.05));
    float flash2 = smoothstep(0.80, 0.96, cos(a * 2.0 + 0.45));
    float flash3 = smoothstep(0.86, 0.98, w3);
    v = max(v, max(flash1, max(flash2, flash3 * 0.96)));
    return clamp(v, 0.0, 1.0);
}

float3 chromeDispersed(float a) {
    // Tight jewel-like angular chromatic offset (matches Axia's crisp prism glints)
    float delta = 0.060;
    float r = chromeEnv(a + delta);
    float g = chromeEnv(a);
    float b = chromeEnv(a - delta);
    float3 col = float3(r, g, b);

    // Boost chroma strictly where real dispersion split R/G/B (neutral silver & black stay pure)
    float maxC = max(r, max(g, b));
    float minC = min(r, min(g, b));
    float chroma = maxC - minC;
    float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
    return clamp(mix(float3(luma), col, 1.0 + 0.78 * smoothstep(0.025, 0.22, chroma)), 0.0, 1.0);
}

half4 main(float2 fragCoord) {
    float2 center = iResolution * 0.5;
    float2 local = fragCoord - center;

    // Outer recessed pill cradle sized inside the 118dp x 58dp bleed canvas
    float2 outerHalf = float2(52.0, 23.0) * iDensity;
    float dOuter = sdPill(local, outerHalf);
    float outerMask = 1.0 - smoothstep(-0.7, 0.7, dOuter);

    // Whisper-soft outer cradle grounding shadow (transparent alpha outside!)
    float dOuterSh = sdPill(local - float2(0.0, 1.4 * iDensity), outerHalf);
    float outerShA = (1.0 - smoothstep(-1.0 * iDensity, 5.5 * iDensity, dOuterSh)) * 0.055 * (1.0 - outerMask);

    float3 outRgb = float3(0.0);
    float outA = outerShA;

    if (outerMask > 0.001) {
        float vGrad = clamp((local.y / max(outerHalf.y, 1.0)) * 0.5 + 0.5, 0.0, 1.0);
        float3 wellCol = mix(float3(0.955, 0.957, 0.966), float3(0.978, 0.980, 0.986), vGrad);
        float outerRim = (1.0 - smoothstep(0.0, 1.15 * iDensity, abs(dOuter + 0.5 * iDensity))) * 0.065;
        wellCol *= (1.0 - outerRim);
        outRgb = mix(outRgb, wellCol, outerMask);
        outA = mix(outA, 1.0, outerMask);
    }

    // Inner floating liquid-chrome pill (subtly depresses on press!)
    float pressScale = 1.0 - 0.032 * clamp(iPress, 0.0, 1.0);
    float2 innerHalf = float2(46.0, 18.0) * iDensity * pressScale;
    float dInner = sdPill(local, innerHalf);

    // Soft diffused charcoal shadow cast onto the outer cradle beneath the inner pill
    float shLift = mix(2.8, 1.3, clamp(iPress, 0.0, 1.0)) * iDensity;
    float dSh = sdPill(local - float2(0.0, shLift), innerHalf * 0.97);
    float shAlpha = (1.0 - smoothstep(-2.2 * iDensity, 7.2 * iDensity, dSh))
        * mix(0.145, 0.09, clamp(iPress, 0.0, 1.0))
        * (1.0 - smoothstep(-0.8, 0.8, -dInner));
    outRgb = mix(outRgb, float3(0.0), shAlpha);
    outA = clamp(shAlpha + outA * (1.0 - shAlpha), 0.0, 1.0);

    float innerMask = 1.0 - smoothstep(-0.65, 0.65, dInner);
    if (innerMask > 0.001) {
        float rimThick = 1.58 * iDensity;
        float rimBand = 1.0 - smoothstep(rimThick - 0.50 * iDensity, rimThick + 0.42 * iDensity, -dInner);

        // Satin pure-white pill interior
        float vy = clamp((local.y / max(innerHalf.y, 1.0)) * 0.5 + 0.5, 0.0, 1.0);
        float3 faceCol = mix(float3(0.996, 0.997, 1.0), float3(0.966, 0.969, 0.976), vy);

        // Subtle inlaid bezel lip shadow right inside the metallic ring
        float innerLip = (1.0 - smoothstep(rimThick, rimThick + 3.0 * iDensity, -dInner)) * 0.032;
        faceCol *= (1.0 - innerLip);

        float3 pillCol = faceCol;
        // Skip 18 trig ops + atan() across the ~85% pure-white pill interior where rimBand == 0
        if (rimBand > 0.001) {
            float2 normP = local / float2(innerHalf.x * 0.82, innerHalf.y);
            float angle = atan(normP.y, normP.x) - iTime * 1.65;
            float3 rimCol = chromeDispersed(angle);
            float tStroke = clamp(-dInner / max(rimThick, 1.0), 0.0, 1.0);
            float ridge = 1.0 - abs(tStroke * 2.0 - 1.0);
            rimCol = clamp(rimCol * (0.90 + 0.18 * ridge), 0.0, 1.0);
            pillCol = mix(faceCol, rimCol, rimBand);
        }

        outRgb = mix(outRgb, pillCol, innerMask);
        outA = mix(outA, 1.0, innerMask);
    }

    return half4(half3(clamp(outRgb, 0.0, 1.0) * outA), half(clamp(outA, 0.0, 1.0)));
}
"""

/**
 * Synchronized liquid-chrome steel-blue metallic icon reflection shader matching Axia's
 * magnifying glass & sparkle gleam (deep midnight sapphire-obsidian -> brushed steel blue ->
 * crisp silver specular highlight sweeping in lockstep with the outer chrome rim, always high
 * contrast on the white pill face!).
 */
private const val AXIA_CHROME_ICON_AGSL = """
uniform float2 iSize;
uniform float  iTime;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iSize, float2(1.0));
    float2 p = uv * 2.0 - 1.0;

    // Rotating diagonal chrome reflection wave synchronized with outer pill rim
    float ang = iTime * 1.65;
    float2 sweepDir = float2(cos(ang), sin(ang));
    float band = dot(p, sweepDir);

    // Rich midnight sapphire-ink base -> brushed steel-blue -> crisp bright silver glint
    float3 deepInk = float3(0.045, 0.082, 0.175);
    float3 steelBlue = float3(0.275, 0.425, 0.640);
    float3 chromeGlint = float3(0.84, 0.91, 1.0);

    float midWave = smoothstep(-0.65, 0.45, band);
    float specFlash = smoothstep(0.42, 0.72, band) * (1.0 - smoothstep(0.72, 0.96, band));

    float3 col = mix(deepInk, steelBlue, midWave * 0.78);
    col = mix(col, chromeGlint, specFlash * 0.72);

    // Subtle warm/cyan micro-glint right beside the specular line
    float warmEdge = smoothstep(0.30, 0.46, band) * (1.0 - smoothstep(0.46, 0.60, band));
    col += float3(0.22, 0.08, 0.02) * warmEdge * 0.45;

    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

// Exact 100-rotation seamless wrap period for `iTime * 1.65` (zero angular snap jump!)
private val AXIA_TIME_WRAP_PERIOD = (2.0 * PI / 1.65 * 100.0).toFloat()

private val LegacyChromeRimColors = listOf(
    Color(0xFF141820),
    Color(0xFFFF3B1F),
    Color(0xFFFFD036),
    Color(0xFFFFFFFF),
    Color(0xFF00D0FF),
    Color(0xFF1F45FF),
    Color(0xFF141820),
    Color(0xFFB5BAC4),
    Color(0xFF141820),
)

/**
 * Top-right Home action pill modeled 1:1 after Axia's liquid-chrome chromatic rim pill
 * (`(5) X 上的 Axia ⎈♡：“Would you actually use this_ 👀” _ X.mp4`).
 *
 * Keeps both Home header actions (`RocketLaunch` 3s wake test + `Shield` permissions/settings with
 * alert dot), renders at 144Hz with zero recompositions while [isLive] is true, and automatically
 * pauses when off-screen (0% background GPU cost).
 */
@Composable
fun AxiaChromeActionPill(
    testCountdownSec: Int,
    showPermissionDot: Boolean,
    isLive: Boolean,
    onQuickWakeTest: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    modifier: Modifier = Modifier,
    shouldDraw: () -> Boolean = { true },
) {
    val view = LocalView.current
    val latestOnQuickWakeTest by rememberUpdatedState(onQuickWakeTest)
    val latestOnOpenSettingsTab by rememberUpdatedState(onOpenSettingsTab)
    val latestShouldDraw by rememberUpdatedState(shouldDraw)

    val leftInteraction = remember { MutableInteractionSource() }
    val rightInteraction = remember { MutableInteractionSource() }
    val leftPressed by leftInteraction.collectIsPressedAsState()
    val rightPressed by rightInteraction.collectIsPressedAsState()
    val anyPressed = leftPressed || rightPressed

    val pressProgressState = animateFloatAsState(
        targetValue = if (anyPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "axiaPillPress",
    )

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

    // Continuous 144Hz zero-recomposition time driver (pauses completely when off-screen or backgrounded!)
    var animTime by remember { mutableFloatStateOf(0.45f) }
    LaunchedEffect(isLive, isResumed) {
        if (!isLive || !isResumed) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L && latestShouldDraw()) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val next = animTime + dt
                    animTime = if (next >= AXIA_TIME_WRAP_PERIOD) next - AXIA_TIME_WRAP_PERIOD else next
                }
                lastNanos = nanos
            }
        }
    }

    val pillShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(AXIA_CHROME_PILL_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val pillBrush = remember(pillShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && pillShader != null) {
            ShaderBrush(pillShader)
        } else {
            null
        }
    }
    val legacyRimBrush = remember(pillBrush) {
        if (pillBrush == null) Brush.sweepGradient(LegacyChromeRimColors) else null
    }
    val legacyRimStroke = remember(pillBrush, view.resources.displayMetrics.density) {
        if (pillBrush == null) Stroke(width = 1.6f * view.resources.displayMetrics.density) else null
    }

    // Outer container sized tightly to the visible 104dp x 46dp cradle; Canvas bleeds slightly for outer shadow
    Box(
        modifier = modifier
            .width(104.dp)
            .height(46.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Axia Liquid-Chrome Recessed Cradle + Floating Chrome-Rimmed Satin Pill (0 recompositions/frame!)
        Canvas(
            modifier = Modifier.requiredSize(width = 118.dp, height = 58.dp),
        ) {
            if (!shouldDraw()) return@Canvas
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && pillShader != null && pillBrush != null) {
                pillShader.setFloatUniform("iResolution", w, h)
                pillShader.setFloatUniform("iTime", animTime)
                pillShader.setFloatUniform("iDensity", density)
                pillShader.setFloatUniform("iPress", pressProgressState.value)
                drawRect(brush = pillBrush)
            } else {
                // Clean metallic fallback for API 26–32 (zero per-frame Brush allocations)
                val outerW = 104.dp.toPx()
                val outerH = 46.dp.toPx()
                val ox = (w - outerW) * 0.5f
                val oy = (h - outerH) * 0.5f
                drawRoundRect(
                    color = Color(0xFFF4F5F8),
                    topLeft = Offset(ox, oy),
                    size = Size(outerW, outerH),
                    cornerRadius = CornerRadius(outerH * 0.5f, outerH * 0.5f),
                )
                val innerW = 92.dp.toPx()
                val innerH = 36.dp.toPx()
                val ix = (w - innerW) * 0.5f
                val iy = (h - innerH) * 0.5f
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(ix, iy),
                    size = Size(innerW, innerH),
                    cornerRadius = CornerRadius(innerH * 0.5f, innerH * 0.5f),
                )
                if (legacyRimBrush != null && legacyRimStroke != null) {
                    drawRoundRect(
                        brush = legacyRimBrush,
                        topLeft = Offset(ix, iy),
                        size = Size(innerW, innerH),
                        cornerRadius = CornerRadius(innerH * 0.5f, innerH * 0.5f),
                        style = legacyRimStroke,
                    )
                }
            }
        }

        // 2. Interactive Rocket & Shield items inside the inner 92dp x 36dp chrome pill
        Row(
            modifier = Modifier
                .width(92.dp)
                .height(36.dp)
                .graphicsLayer {
                    val s = 1f - 0.032f * pressProgressState.value
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            // Left: Quick 3s Lock-Screen Wake Test (Rocket / countdown)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = leftInteraction,
                        indication = null,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnQuickWakeTest()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (testCountdownSec > 0) {
                    Text(
                        text = "${testCountdownSec}s",
                        color = Color(0xFFFF4D4F),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    ChromeTintedIcon(
                        modifier = Modifier.size(18.dp),
                        animTime = { animTime },
                        shouldDraw = shouldDraw,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = stringResource(R.string.test_wake_button),
                            tint = Color(0xFF121826),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Hairline brushed-silver divider between Rocket & Shield
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD6DAE2)),
            )

            // Right: Permissions & Settings Shield + Coral Alert Dot
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = rightInteraction,
                        indication = null,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnOpenSettingsTab()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ChromeTintedIcon(
                        modifier = Modifier.size(18.dp),
                        animTime = { animTime },
                        shouldDraw = shouldDraw,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = stringResource(R.string.section_permissions),
                            tint = Color(0xFF121826),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (showPermissionDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-2).dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MlrTokens.AlertDot),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Masks the synchronized liquid-chrome reflection shader cleanly onto a vector icon via
 * `BlendMode.SrcIn` inside an offscreen layer (0 recompositions per frame!).
 * Each icon owns its own [RuntimeShader] instance to prevent uniform-mutation races.
 */
@Composable
private fun ChromeTintedIcon(
    animTime: () -> Float,
    shouldDraw: () -> Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val iconShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(AXIA_CHROME_ICON_AGSL) }.getOrNull()
        } else {
            null
        }
    }
    val iconBrush = remember(iconShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && iconShader != null) {
            ShaderBrush(iconShader)
        } else {
            null
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && iconShader != null && iconBrush != null) {
        Box(
            modifier = modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    if (!shouldDraw()) return@drawWithContent
                    drawContent()
                    iconShader.setFloatUniform("iSize", size.width, size.height)
                    iconShader.setFloatUniform("iTime", animTime())
                    drawRect(brush = iconBrush, blendMode = BlendMode.SrcIn)
                },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            content()
        }
    }
}
