package io.github.dragon113023.voltdock.feature.clocks

import android.graphics.Paint
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val CORONA_AGSL = """
uniform float2 uRes;
uniform float  uTime;
uniform float  uSecFrac;
uniform float  uDayFrac;
uniform float  uBat;
uniform float  uCharging;
uniform float  uWatts;
uniform float  uEnergy;
uniform float  uBass;
uniform float2 uTilt;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i + float2(0.0, 0.0)), hash(i + float2(1.0, 0.0)), u.x),
        mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x),
        u.y
    );
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    float2x2 m = float2x2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = m * p * 2.04 + float2(13.1, 7.7);
        a *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float aspect = uRes.x / max(1.0, uRes.y);
    float2 uv = float2(fragCoord.x / max(1.0, uRes.x), 1.0 - fragCoord.y / max(1.0, uRes.y));
    float2 p = (uv - float2(0.50, 0.525)) * float2(aspect, 1.0);
    float2 sunP = p - uTilt * float2(0.018, 0.014);
    float2 moonP = p + uTilt * float2(0.008, 0.006);

    float rMoon = 0.325;
    float dMoon = length(moonP);
    float dSun = length(sunP);
    float ang = atan(sunP.y, sunP.x);

    // 24-hour celestial Kelvin atmospheric color palette
    float3 cNightCore = float3(0.84, 0.88, 1.00);
    float3 cNightOut  = float3(0.38, 0.30, 0.96);
    float3 cDawnCore  = float3(1.00, 0.88, 0.76);
    float3 cDawnOut   = float3(0.96, 0.44, 0.34);
    float3 cDayCore   = float3(0.98, 0.96, 0.93);
    float3 cDayOut    = float3(0.32, 0.58, 1.00);
    float3 cDuskCore  = float3(1.00, 0.85, 0.58);
    float3 cDuskOut   = float3(0.98, 0.38, 0.12);

    float3 coreCol = cNightCore;
    float3 outerCol = cNightOut;
    float h = uDayFrac * 24.0;
    if (h >= 5.0 && h < 8.5) {
        float k = smoothstep(5.0, 8.5, h);
        coreCol = mix(cNightCore, cDawnCore, k);
        outerCol = mix(cNightOut, cDawnOut, k);
    } else if (h >= 8.5 && h < 12.0) {
        float k = smoothstep(8.5, 12.0, h);
        coreCol = mix(cDawnCore, cDayCore, k);
        outerCol = mix(cDawnOut, cDayOut, k);
    } else if (h >= 12.0 && h < 16.5) {
        coreCol = cDayCore;
        outerCol = cDayOut;
    } else if (h >= 16.5 && h < 19.5) {
        float k = smoothstep(16.5, 19.5, h);
        coreCol = mix(cDayCore, cDuskCore, k);
        outerCol = mix(cDayOut, cDuskOut, k);
    } else if (h >= 19.5 && h < 22.0) {
        float k = smoothstep(19.5, 22.0, h);
        coreCol = mix(cDuskCore, cNightCore, k);
        outerCol = mix(cDuskOut, cNightOut, k);
    }

    float3 col = float3(0.0);

    float distOut = max(0.0, dSun - rMoon * 0.96);
    float windSpeed = 0.14 + uCharging * (0.12 + uWatts * 0.18);
    float2 dir = normalize(sunP + float2(0.00001));
    float2 flowUv = dir * 2.4 - dir * (uTime * windSpeed) + float2(uTime * 0.03, -uTime * 0.02);
    float n1 = fbm(flowUv * 1.45 + float2(dSun * 2.4, 0.0));
    float n2 = fbm(dir * 4.2 - dir * (uTime * windSpeed * 1.35) + float2(n1 * 1.4));

    float rays = 0.55 + 0.45 * sin(ang * 3.0 + n1 * 4.2 + uTime * 0.12);
    float fineRays = 0.65 + 0.35 * cos(ang * 9.0 - n2 * 5.0);
    float breath = 1.0 + uBass * 0.16 + uEnergy * 0.08 + uCharging * 0.06 * sin(uTime * 2.2);

    float innerCorona = exp(-distOut * 11.5) * (0.85 + 0.35 * n2) * breath;
    float midCorona = exp(-distOut * 4.4) * (0.45 + 0.72 * n1 * rays) * breath;
    float outerPlume = exp(-distOut * 2.15) * pow(max(0.0001, n1 * fineRays), 1.45) * 0.52 * breath;

    float eqStretch = 0.78 + 0.32 * pow(max(0.0001, abs(dir.x)), 1.6);
    float3 coronaCol = coreCol * innerCorona * 1.15
        + mix(coreCol, outerCol, 0.55) * midCorona * 0.78 * eqStretch
        + outerCol * outerPlume * 0.85 * eqStretch;

    // Battery-encoded chromosphere limb arc clockwise from 12 o'clock
    float cwFrac = fract(0.25 - atan(moonP.y, moonP.x) / 6.2831853);
    float inBatArc = smoothstep(uBat + 0.008, uBat - 0.004, cwFrac);
    float rimDist = abs(dMoon - (rMoon + 0.006));
    float chromoCore = exp(-rimDist * 190.0) * inBatArc;
    float chromoHalo = exp(-rimDist * 38.0) * inBatArc * 0.42;
    float3 batRimCol = uBat < 0.20 ? float3(1.0, 0.30, 0.22) : mix(coreCol, float3(1.0, 0.96, 0.88), 0.55);
    float faintRim = exp(-rimDist * 140.0) * 0.24;

    // Orbiting Diamond-Ring starburst seconds flare
    float secAng = 1.5707963 - uSecFrac * 6.2831853;
    float2 flarePos = float2(cos(secAng), sin(secAng)) * (rMoon + 0.004);
    float2 fp = moonP - flarePos;
    float fDist = length(fp);

    float diamondCore = exp(-fDist * 52.0) * 1.85 + exp(-fDist * 13.0) * 0.52;
    float s1 = exp(-abs(fp.x) * 145.0) * exp(-abs(fp.y) * 9.5);
    float s2 = exp(-abs(fp.y) * 145.0) * exp(-abs(fp.x) * 9.5);
    float2 dfp = float2(fp.x + fp.y, fp.x - fp.y) * 0.7071;
    float s3 = exp(-abs(dfp.x) * 175.0) * exp(-abs(dfp.y) * 14.0);
    float s4 = exp(-abs(dfp.y) * 175.0) * exp(-abs(dfp.x) * 14.0);
    float spikes = (s1 + s2) * 0.65 + (s3 + s4) * 0.32;

    float3 diamondCol = mix(coreCol, float3(1.0, 0.99, 0.97), 0.72) * (diamondCore + spikes * 1.15);

    float outsideMoon = smoothstep(rMoon - 0.004, rMoon + 0.004, dMoon);
    col += coronaCol * outsideMoon;
    col += batRimCol * (chromoCore * 1.25 + chromoHalo) + coreCol * faintRim;
    col += diamondCol * (0.45 + 0.55 * outsideMoon);

    col = float3(1.0) - exp(-col * 1.18);
    col = max(float3(0.0), col - float3(0.003));
    return half4(half3(col), 1.0);
}
"""

/**
 * 05 · CORONA (日冕时刻)
 * Volumetric FBM solar eclipse shifting seamlessly through real 24h atmospheric Kelvin color
 * temperatures, with battery encoded as the luminous chromosphere rim arc and seconds orbiting
 * as a diamond-ring diffraction flare. Tap the eclipse umbra to toggle Zen / Music controls.
 */
@Composable
fun CoronaClock(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val animTime = rememberAtelierAnimClock(animate)
    val tilt = rememberAtelierTilt(animate)
    val media = rememberAtelierMedia(animate)
    val haptic = LocalHapticFeedback.current
    var zenMode by remember { mutableStateOf(false) }

    val (hh, mm) = formatClockHourMinute(time, settings)
    val batFrac = (battery.levelPercent / 100f).coerceIn(0.02f, 1f)
    val wattsNorm = (battery.estimatedWatts / 120f).coerceIn(0f, 1f)
    val dayFrac = computeDayFraction(time)

    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createSafeRuntimeShader(CORONA_AGSL)
        } else null
    }
    val shaderPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val hDp = maxHeight

        // Full-bleed Volumetric Solar Eclipse Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = animTime.value
            val secF = computeSmoothSeconds(time, animate)
            tilt.step(0.10f)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && size.width > 1f && size.height > 1f) {
                shader.setFloatUniform("uRes", size.width, size.height)
                shader.setFloatUniform("uTime", t)
                shader.setFloatUniform("uSecFrac", secF / 60f)
                shader.setFloatUniform("uDayFrac", dayFrac)
                shader.setFloatUniform("uBat", batFrac)
                shader.setFloatUniform("uCharging", if (battery.isCharging) 1f else 0f)
                shader.setFloatUniform("uWatts", wattsNorm)
                shader.setFloatUniform("uEnergy", media.energy(t))
                shader.setFloatUniform("uBass", media.bass(t))
                shader.setFloatUniform("uTilt", tilt.smoothX, tilt.smoothY)
                shaderPaint.shader = shader
                drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, shaderPaint) }
            } else {
                // High-craft radial corona fallback for Android 8-12 (API 26-32)
                val cx = size.width * 0.50f
                val cy = size.height * 0.475f
                val rMoon = size.height * 0.325f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xDDF4F7FF), Color(0x66588EFF), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = rMoon * 2.1f,
                    ),
                    radius = rMoon * 2.1f,
                    center = Offset(cx, cy),
                )
                drawCircle(color = Color.Black, radius = rMoon, center = Offset(cx, cy))
                drawArc(
                    color = Color(0xFFF6F5EE),
                    startAngle = -90f,
                    sweepAngle = 360f * batFrac,
                    useCenter = false,
                    topLeft = Offset(cx - rMoon - 2f, cy - rMoon - 2f),
                    size = androidx.compose.ui.geometry.Size((rMoon + 2f) * 2f, (rMoon + 2f) * 2f),
                    style = Stroke(width = 3f),
                )
                val sa = (secF / 60f) * ATELIER_TWO_PI - (PI / 2.0).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = rMoon * 0.06f,
                    center = Offset(cx + cos(sa) * rMoon, cy + sin(sa) * rMoon),
                )
            }
        }

        // Ultra-pure 21:1 Typography Centered Inside the Pitch-Black Lunar Umbra
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = hDp * 0.05f)
                .size(hDp * 0.62f)
                .clip(CircleShape)
                .clickable(
                    enabled = animate,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    zenMode = !zenMode
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(hDp * 0.018f),
            ) {
                if (settings.showDate) {
                    Text(
                        text = "${time.shortWeekdayEn} ${time.dayOfMonth.toString().padStart(2, '0')}",
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.46f),
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Normal,
                            fontSize = (hDp.value * 0.030f).coerceIn(9f, 15f).sp,
                            letterSpacing = (hDp.value * 0.007f).sp,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                Text(
                    text = "$hh:$mm",
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.97f),
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.ExtraLight,
                        fontSize = (hDp.value * 0.175f).coerceIn(32f, 96f).sp,
                        letterSpacing = (-hDp.value * 0.005f).sp,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
                if (settings.showBatteryPill) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (battery.isCharging) {
                            AtelierBoltGlyph(
                                color = Color(0xFFFFCA7A),
                                size = (hDp * 0.030f).coerceIn(9.dp, 15.dp),
                            )
                        }
                        Text(
                            text = "${battery.levelPercent}%",
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.60f),
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Normal,
                                fontSize = (hDp.value * 0.030f).coerceIn(9f, 15f).sp,
                                letterSpacing = (hDp.value * 0.004f).sp,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }

        // Whisper-quiet Bottom Music Controls (toggleable by tapping eclipse center)
        AnimatedVisibility(
            visible = !zenMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = hDp * 0.045f),
        ) {
            AtelierMusicControls(
                media = media,
                inkColor = Color.White.copy(alpha = 0.90f),
                playBgColor = Color.Black.copy(alpha = 0.32f),
                playBorderColor = Color.White.copy(alpha = 0.16f),
                buttonSize = (hDp * 0.088f).coerceIn(22.dp, 38.dp),
                animate = animate,
            )
        }
    }
}
