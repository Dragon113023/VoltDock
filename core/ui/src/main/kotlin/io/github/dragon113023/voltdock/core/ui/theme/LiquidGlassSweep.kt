package io.github.dragon113023.voltdock.core.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// Liquid Glass UI — Sweep Transition Engine (`bilalgursen/liquid-glass` 1:1 Android AGSL Port)
// Ported faithfully from:
//   - `glass-gather.ts`        (page lean-in pull + golden-spiral ring haze + `uKeep` mask)
//   - `glass-wave-model.ts`    (Jakub Antalik's Distortion Waves timeline, 7-lump rim, particles, OKLab)
//   - `glass-wave-renderer.ts` (optical wave lens, 5-tap spectral aberration, progressive blur, OKLab band + rim)
//   - `glass-sweep.ts`         (pullPage -> gather/strike -> wave choreography & kit cosine palette)
// =================================================================================================

/**
 * Android 13+ AGSL port of `glass-gather.ts` (`pullPage` + `gather` + `strike`):
 * Draws the live screen radially inward toward [iOrigin] (`d * iGather * 0.16 * exp(-dist / (0.45 * iSpan))`),
 * adds a golden-angle spiral ring of optical haze around the point (clear right at the point),
 * and keeps [iKeep] (the active `GlassSlideToConfirm` slider) razor-sharp and live via signed-distance masking.
 */
private const val LIQUID_GLASS_GATHER_AGSL = """
uniform shader content;
uniform float2 iResolution;
uniform float  iDpr;
uniform float2 iOrigin;
uniform float  iSpan;
uniform float  iReach;
uniform float  iScale;
uniform float  iGather;
uniform float  iHaze;
uniform float4 iKeep;      // cx, cy, halfW, halfH in px (z <= 0 disables)
uniform float  iKeepR;     // corner radius in px
uniform float  iKeepSoft;  // soft feather in px

half4 sampleContent(float2 p, float2 maxCoord) {
    return content.eval(clamp(p, float2(0.5), maxCoord));
}

half4 softSample(float2 p, float r, float2 maxCoord) {
    if (r < 0.4) return sampleContent(p, maxCoord);
    half4 acc = sampleContent(p, maxCoord);
    for (int i = 1; i < 12; i++) {
        float fi = float(i);
        float a = fi * 2.39996323;
        float rad = sqrt(fi / 12.0) * r;
        acc += sampleContent(p + float2(cos(a), sin(a)) * rad, maxCoord);
    }
    return acc / 12.0;
}

half4 main(float2 fragCoord) {
    float2 maxCoord = max(iResolution - float2(1.0), float2(1.0));
    float2 d = fragCoord - iOrigin;
    float dist = length(d);
    float within = 1.0 - smoothstep(0.6 * iReach, iReach, dist);

    // Exact glass-gather.ts exponential pull + golden-spiral ring haze
    float near = exp(-dist / max(0.45 * iSpan, 1.0));
    float2 move = d * iGather * 0.16 * near * within;
    float hazeStart = 48.0 * iDpr;
    float blur = iHaze * (16.0 * iDpr) * iScale * near * near
        * smoothstep(hazeStart, hazeStart + 0.22 * iSpan, dist) * within;

    // Keep the slider control itself razor-sharp and live while the page leans around it
    if (iKeep.z > 0.0) {
        float2 q = abs(fragCoord - iKeep.xy) - iKeep.zw + float2(iKeepR);
        float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - iKeepR;
        float keepMask = smoothstep(-0.5 * iDpr - iKeepSoft, 0.5 * iDpr, sd);
        move *= keepMask;
        blur *= keepMask;
    }

    if (dot(move, move) < 0.04 && blur < 0.35) {
        return content.eval(fragCoord);
    }

    return softSample(fragCoord + move, blur, maxCoord);
}
"""

/**
 * Android 13+ AGSL port of `glass-wave-renderer.ts` (Distortion Waves single-pass shader):
 * - Organic wobbling wave SDF (`fieldAt`) with exact 2-harmonic ring swell
 * - Optical lens displacement + 5-tap spectral chromatic aberration (`spectrum[5]`)
 * - Progressive golden-spiral blur across the advancing crest (`blurAhead` / `blurBehind`)
 * - Smooth organic reveal between the live screen and pure OLED `#000000` black:
 *     - `iMode < 0.5`: Exit sweep (Home screen ahead -> OLED black behind) + `letGo` gather release + `iUnder` disc hole
 *     - `iMode >= 0.5`: Arrival sweep (OLED black ahead -> live Watchface behind)
 * - 7-stop OKLab kit palette band with `iAheadLab` / `iBehindLab` fringes + white-hot crest core
 * - 7-lump animated luminous screen perimeter glow + shimmering white-hot border hairline + dithering
 */
private const val LIQUID_GLASS_SWEEP_WAVE_AGSL = """
uniform shader content;
uniform float2 iResolution;   // px
uniform float2 iSizePt;       // wave point space (W / ptScale, H / ptScale)
uniform float  iPtScale;      // px per wave point
uniform float  iMode;         // 0.0 = Exit (content -> black), 1.0 = Arrival (black -> content)

// Wave front state
uniform float2 iFrontOrigin;  // (ox, oy) in pt
uniform float  iSpine;
uniform float  iRadius;
uniform float  iSquash;
uniform float  iTime;
uniform float  iEnergy;
uniform float  iSwell;
uniform float  iGlow;
uniform float  iClearRadius;
uniform float  iRim;
uniform float  iTilt;
uniform float  iRing;         // >0.5 for center ring
uniform float  iHold;
uniform float  iHairClearRadius;

// Releasing gather lean + kept thumb disc (used in Exit mode)
uniform float  iGather;
uniform float  iGatherSpan;   // px
uniform float4 iUnder;        // cx, cy, halfW, halfH in px
uniform float  iUnderR;       // px
uniform float  iUnderA;       // 0..1

// Wave style optics
uniform float  iAmplitude;
uniform float  iLensWidth;
uniform float  iAberration;
uniform float  iBlur;
uniform float  iBlurAhead;
uniform float  iBlurBehind;
uniform float  iLead;
uniform float  iTail;
uniform float  iStrength;

// Rim + hairline style
uniform float  iRimWidth;
uniform float  iRimSoftness;
uniform float  iCorner;
uniform float  iUneven;
uniform float  iPulse;
uniform float  iHairW;
uniform float  iHairO;
uniform float  iHairWhite;

// 7 animated rim lumps (centre, length, depth) — unrolled for universal OEM SkSL compatibility
uniform float3 iLump0;
uniform float3 iLump1;
uniform float3 iLump2;
uniform float3 iLump3;
uniform float3 iLump4;
uniform float3 iLump5;
uniform float3 iLump6;

// 7-stop OKLab kit palette + ahead/behind fringes
uniform float3 iPal0;
uniform float3 iPal1;
uniform float3 iPal2;
uniform float3 iPal3;
uniform float3 iPal4;
uniform float3 iPal5;
uniform float3 iPal6;
uniform float3 iAheadLab;
uniform float3 iBehindLab;

const float COVER_ZONE = 60.0;
const float PI = 3.14159265;

float3 sampleContentRgb(float2 posPx, float2 maxCoord) {
    half4 c = content.eval(clamp(posPx, float2(0.5), maxCoord));
    return float3(c.rgb);
}

float3 sampleBlurred(float2 posPx, float blurPx, float2 maxCoord) {
    if (blurPx < 0.65) return sampleContentRgb(posPx, maxCoord);
    float3 acc = sampleContentRgb(posPx, maxCoord);
    for (int i = 1; i < 9; i++) {
        float fi = float(i);
        float a = fi * 2.39996323;
        float rad = sqrt(fi / 9.0) * blurPx;
        acc += sampleContentRgb(posPx + float2(cos(a), sin(a)) * rad, maxCoord);
    }
    return acc / 9.0;
}

float3 sampleSoft4(float2 posPx, float blurPx, float angleOff, float2 maxCoord) {
    if (blurPx < 0.65) return sampleContentRgb(posPx, maxCoord);
    float3 acc = sampleContentRgb(posPx, maxCoord);
    float r = blurPx * 0.74;
    acc += sampleContentRgb(posPx + float2(cos(angleOff), sin(angleOff)) * r, maxCoord);
    acc += sampleContentRgb(posPx + float2(cos(angleOff + 2.0943951), sin(angleOff + 2.0943951)) * r, maxCoord);
    acc += sampleContentRgb(posPx + float2(cos(angleOff + 4.1887902), sin(angleOff + 4.1887902)) * r, maxCoord);
    return acc * 0.25;
}

float3 sampleLensed(float2 sPt, float2 splitPt, float blurPt, float2 maxCoord) {
    float2 sPx = sPt * iPtScale;
    float blurPx = blurPt * iPtScale;
    if (dot(splitPt, splitPt) < 0.0625) {
        return sampleBlurred(sPx, blurPx, maxCoord);
    }
    float2 spPx = splitPt * iPtScale;
    // Exact 5-tap spectral dispersion (`glass-wave-renderer.ts` spectrum[5]) with golden-rotated 4-tap blur per band
    float3 c0 = sampleSoft4(sPx - spPx, blurPx, 0.0, maxCoord);
    float3 c1 = sampleSoft4(sPx - spPx * 0.5, blurPx, 1.2566, maxCoord);
    float3 c2 = sampleSoft4(sPx, blurPx, 2.5132, maxCoord);
    float3 c3 = sampleSoft4(sPx + spPx * 0.5, blurPx, 3.7699, maxCoord);
    float3 c4 = sampleSoft4(sPx + spPx, blurPx, 5.0265, maxCoord);
    return c0 * float3(0.571, 0.0, 0.0)
         + c1 * float3(0.343, 0.206, 0.0)
         + c2 * float3(0.086, 0.588, 0.086)
         + c3 * float3(0.0, 0.206, 0.343)
         + c4 * float3(0.0, 0.0, 0.571);
}

float edgeSDF(float2 p, float2 halfSize, float radius) {
    float r = min(radius, min(halfSize.x, halfSize.y));
    float2 q = abs(p) - (halfSize - float2(r));
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 perimeterAt(float2 p, float2 halfSize, float r) {
    float ex = max(halfSize.x - r, 0.0);
    float ey = max(halfSize.y - r, 0.0);
    float arc = 0.5 * PI * r;
    float P = 4.0 * (ex + ey + arc);
    float ax = abs(p.x);
    float ay = abs(p.y);
    if (ax > ex && ay > ey) {
        float2 v = p - float2(p.x >= 0.0 ? ex : -ex, p.y >= 0.0 ? ey : -ey);
        float a;
        float base;
        if (p.x >= 0.0 && p.y < 0.0) { a = atan(v.x, -v.y); base = ex; }
        else if (p.x >= 0.0) { a = atan(v.y, v.x); base = ex + arc + 2.0 * ey; }
        else if (p.y >= 0.0) { a = atan(-v.x, v.y); base = 3.0 * ex + 2.0 * arc + 2.0 * ey; }
        else { a = atan(-v.y, -v.x); base = 3.0 * ex + 3.0 * arc + 4.0 * ey; }
        return float2(base + r * clamp(a, 0.0, 0.5 * PI), P);
    }
    bool sideHit = ax > ex ? true : (ay > ey ? false : (halfSize.x - ax) < (halfSize.y - ay));
    if (sideHit) {
        return float2(p.x >= 0.0 ? ex + arc + (p.y + ey) : 3.0 * ex + 3.0 * arc + 2.0 * ey + (ey - p.y), P);
    }
    return float2(p.y < 0.0 ? (p.x >= 0.0 ? p.x : P + p.x) : ex + 2.0 * arc + 2.0 * ey + (ex - p.x), P);
}

float lumpVal(float s, float P, float3 lump) {
    float ds = s - lump.x;
    ds -= P * floor(ds / max(P, 1.0) + 0.5);
    float k = ds / max(lump.y, 1.0);
    return lump.z * exp(-k * k);
}

float rimThickness(float s, float P) {
    float t = 0.08;
    t += lumpVal(s, P, iLump0);
    t += lumpVal(s, P, iLump1);
    t += lumpVal(s, P, iLump2);
    t += lumpVal(s, P, iLump3);
    t += lumpVal(s, P, iLump4);
    t += lumpVal(s, P, iLump5);
    t += lumpVal(s, P, iLump6);
    return t / 1.0498;
}

float dither(float2 p) {
    return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715)))) - 0.5;
}

float3 palStop(int idx) {
    if (idx == 0) return iPal0;
    if (idx == 1) return iPal1;
    if (idx == 2) return iPal2;
    if (idx == 3) return iPal3;
    if (idx == 4) return iPal4;
    if (idx == 5) return iPal5;
    return iPal6;
}

float3 paletteAt(float u) {
    float x = fract(u) * 7.0;
    int i = int(floor(x));
    if (i < 0) i = 0;
    if (i > 6) i = 6;
    int j = (i == 6) ? 0 : (i + 1);
    float m = fract(x);
    m = m * m * (3.0 - 2.0 * m);
    return mix(palStop(i), palStop(j), m);
}

float3 oklabToSRGB(float3 c) {
    float l = c.x + 0.3963377774 * c.y + 0.2158037573 * c.z;
    float m = c.x - 0.1055613458 * c.y - 0.0638541728 * c.z;
    float s = c.x - 0.0894841775 * c.y - 1.2914855480 * c.z;
    l = l * l * l;
    m = m * m * m;
    s = s * s * s;
    float3 lin = clamp(float3(
         4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
    ), 0.0, 1.0);
    float3 hi = 1.055 * pow(max(lin, float3(1e-5)), float3(1.0 / 2.4)) - 0.055;
    return mix(12.92 * lin, hi, step(float3(0.0031308), lin));
}

half4 main(float2 fragCoord) {
    float2 maxCoord = max(iResolution - float2(1.0), float2(1.0));
    float2 p = fragCoord / max(iPtScale, 1e-3);

    // 1. Exact Distortion Waves fieldAt(p)
    float2 raw = p - iFrontOrigin;
    float cs = cos(iTilt);
    float sn = sin(iTilt);
    float2 q = float2(cs * raw.x + sn * raw.y, -sn * raw.x + cs * raw.y);
    float mx = q.x * iSquash;
    float2 v = float2(max(abs(mx) - iSpine, 0.0), q.y);
    float l = max(length(v), 1e-3);
    float sx = q.x >= 0.0 ? 1.0 : -1.0;
    float2 grad = float2(v.x * sx * iSquash, v.y) / l;
    float g = max(length(grad), 1e-3);

    float bend;
    if (iRing > 0.5) {
        float ang = atan(q.y, q.x + 1e-6);
        bend = 0.62 * sin(2.0 * ang + iTime * 1.1) + 0.38 * sin(3.0 * ang - iTime * 1.5 + 1.7);
    } else {
        float sc = mx * 0.0058;
        bend = 0.62 * sin(sc + iTime * 1.1) + 0.38 * sin(sc * 2.1 - iTime * 1.5 + 1.7);
    }
    float2 nn = grad / g;
    float d = (l - iRadius) / g + iSwell * bend;
    float2 n = float2(cs * nn.x - sn * nn.y, sn * nn.x + cs * nn.y);

    float held = iHold > 0.0 ? smoothstep(iHold * 0.9, iHold * 1.8, length(raw)) : 1.0;

    // 2. Optical lens displacement + progressive blur + 5-tap spectral dispersion
    float u = d / max(iLensWidth * (d > 0.0 ? 0.85 : 1.5), 1.0);
    float lift = exp(-u * u);
    float2 swollen = n * iEnergy * iAmplitude * lift * held;
    float2 sPt = p - swollen;
    float2 splitPt = swollen * iAberration;

    // Releasing gather lean (Exit mode, first ~240ms as the page springs back)
    if (iMode < 0.5 && iGather > 0.002) {
        float2 pxD = fragCoord - iFrontOrigin * iPtScale;
        float pxDist = length(pxD);
        float near = exp(-pxDist / max(0.45 * iGatherSpan, 1.0));
        float within = 1.0 - smoothstep(0.69 * iGatherSpan, 1.15 * iGatherSpan, pxDist);
        sPt += (pxD * iGather * 0.16 * near * within) / max(iPtScale, 1e-3);
    }

    float bu = d / max(d > 0.0 ? iBlurAhead : iBlurBehind, 1.0);
    float blurPt = iEnergy * iBlur * exp(-bu * bu) * held;

    // Keep confirmed thumb disc clear in front right as the ring emerges from under it
    float clearBand = 1.0;
    float underMask = 0.0;
    if (iMode < 0.5 && iUnder.z > 0.0 && iUnderA > 0.001) {
        float2 uq = abs(fragCoord - iUnder.xy) - iUnder.zw + float2(iUnderR);
        float uEdge = length(max(uq, 0.0)) + min(max(uq.x, uq.y), 0.0) - iUnderR;
        clearBand = mix(1.0, smoothstep(-0.75, 0.75, uEdge), iUnderA);
        underMask = (1.0 - smoothstep(-0.75, 0.75, uEdge)) * iUnderA;
    }

    // Content vs pure OLED black mix across the wave crest
    float cover = smoothstep(-COVER_ZONE, COVER_ZONE, d);
    float contentWeight = (iMode < 0.5) ? max(cover, underMask) : (1.0 - cover);

    float3 col = float3(0.0);
    if (contentWeight > 0.002) {
        float3 sampled = (underMask > 0.99)
            ? sampleContentRgb(fragCoord, maxCoord)
            : sampleLensed(sPt, splitPt, blurPt, maxCoord);
        col = sampled * contentWeight;
    }

    // 3. OKLab multi-hue wave band + 7-lump animated perimeter rim + white hairline
    float2 c = p - iSizePt * 0.5;
    float inset = max(-edgeSDF(c, iSizePt * 0.5, iCorner), 0.0);
    float rimReach = max(iRimWidth * 2.2 * (1.0 + 1.9 * iUneven), iHairW * 0.5 + 0.75);
    bool nearEdge = iRim > 0.001 && inset < rimReach;

    if (iGlow <= 0.001 && !nearEdge) {
        float3 finalRgb = clamp(col + float3(dither(fragCoord) / 255.0), 0.0, 1.0);
        return half4(half3(finalRgb), 1.0);
    }

    float turn = atan(q.y, q.x + 1e-6);
    float along = q.x * 0.0068;
    float lobes = (iRing > 0.5)
        ? (0.5 + 0.5 * sin(2.0 * turn + iTime * 1.4) * cos(turn - iTime * 0.7 + 1.2))
        : (0.5 + 0.5 * sin(along * 1.3 + iTime * 1.4) * cos(along * 0.6 - iTime * 0.7 + 1.2));

    float bandA = 0.0;
    if (iGlow > 0.001 && d < iLead) {
        if (d >= 0.0) {
            float k = 1.0 - d / max(iLead, 1.0);
            bandA = k * k * k * (k * (k * 6.0 - 15.0) + 10.0);
        } else {
            float tailSpan = max(iTail * mix(0.6, 1.3, lobes), 1.0);
            bandA = pow(max(1.0 - clamp(-d / tailSpan, 0.0, 1.0), 0.0), 2.3);
        }
        bandA *= iGlow * iStrength * mix(0.6, 1.0, exp(-inset / 140.0)) * held * clearBand;
    }

    float aroundA = atan(c.y / max(iSizePt.y, 1.0), c.x / max(iSizePt.x, 1.0) + 1e-6);
    float rimA = 0.0;
    float hairA = 0.0;
    float shimmer = 0.5;
    if (nearEdge) {
        float2 edge = perimeterAt(c, iSizePt * 0.5, iCorner);
        float thickness = 1.0;
        if (iUneven > 0.0) {
            thickness = max(1.0 + (rimThickness(edge.x, edge.y) - 1.0) * iUneven, 0.04);
        }
        float hk = inset / max(iRimWidth * thickness, 0.25);
        float hug = exp(-hk * hk);
        float reached = 1.0 - smoothstep(-iLead * 0.7, iLead * 0.5, d);
        float kept = smoothstep(-iRimSoftness, iRimSoftness, d + (iRadius - iClearRadius) / g);
        shimmer = 0.5 + 0.5 * sin(iTime * 3.4 - (edge.x / max(edge.y, 1.0)) * 4.0 * PI);
        rimA = hug * reached * kept * iRim * mix(1.0, 0.7 + 0.3 * shimmer, iPulse);
        if (iHairW > 0.0) {
            float line = 1.0 - smoothstep(iHairW * 0.5, iHairW * 0.5 + 0.75, inset);
            float hairKept = smoothstep(-iRimSoftness, iRimSoftness, d + (iRadius - iHairClearRadius) / g);
            hairA = line * reached * hairKept * iRim * iHairO
                * mix(0.5, 1.0, smoothstep(0.1, 1.5, thickness))
                * mix(1.0, 0.55 + 0.45 * shimmer, iPulse);
        }
    }

    float a = 1.0 - (1.0 - bandA) * (1.0 - rimA);
    float total = 1.0 - (1.0 - a) * (1.0 - hairA);
    if (total <= 0.0005) {
        float3 finalRgb = clamp(col + float3(dither(fragCoord) / 255.0), 0.0, 1.0);
        return half4(half3(finalRgb), 1.0);
    }

    float flow = 0.62 + ((iRing > 0.5) ? (turn / (2.0 * PI)) : (along * 0.2))
        + iTime * 0.13 + d * 0.0015 + ((iRing > 0.5) ? 0.0 : (0.05 * sin(q.y * 0.009 + iTime)));
    float3 lab = paletteAt(flow);
    float da = (d - 30.0) / 50.0;
    float db = (d + 84.0) / 72.0;
    float dc = (d + 8.0) / 26.0;
    lab = mix(lab, iAheadLab, 0.5 * exp(-(da * da)));
    lab = mix(lab, iBehindLab, 0.5 * exp(-(db * db)));
    lab.yz *= 1.22;
    lab = mix(lab, float3(0.99, 0.0, 0.0), 0.7 * exp(-(dc * dc)));

    float3 rimLab = paletteAt(aroundA / (2.0 * PI) + iTime * (0.12 + 0.25 * iPulse) + inset * 0.0012);
    rimLab.yz *= 1.1;
    lab = mix(lab, rimLab, rimA / (rimA + bandA + 1e-4));

    float3 rgb = oklabToSRGB(lab);
    if (hairA > 0.0) {
        float3 hair = mix(oklabToSRGB(rimLab), float3(1.0), iHairWhite * (0.5 + 0.5 * shimmer));
        rgb = (rgb * a * (1.0 - hairA) + hair * hairA) / max(total, 1e-4);
    }

    float noise = dither(fragCoord) * 2.0 / 255.0;
    float over = clamp(total + noise, 0.0, 1.0);
    float3 outRgb = col * (1.0 - over) + clamp(rgb + float3(noise), 0.0, 1.0) * over;
    return half4(half3(clamp(outRgb, 0.0, 1.0)), 1.0);
}
"""

// =================================================================================================
// 2. EXACT `glass-wave-model.ts` DATA MODEL, KIT PALETTE, BEZIER EASING, RIM LUMPS & PARTICLES
// =================================================================================================

@Immutable
data class SweepRgb(val r: Float, val g: Float, val b: Float)
@Immutable
data class SweepOkLab(val l: Float, val a: Float, val b: Float)

@Immutable
data class SweepPalette(
    val colors: List<SweepOkLab>,
    val ahead: SweepOkLab,
    val behind: SweepOkLab,
)

@Immutable
data class SweepWaveStyle(
    val travel: Float = 1.65f,
    val linger: Float = -0.20f,
    val rimFade: Float = 1.55f,
    val amplitude: Float = 26.0f,
    val lensWidth: Float = 104.0f,
    val aberration: Float = 0.76f,
    val swell: Float = 15.5f,
    val blur: Float = 14.0f,
    val blurAhead: Float = 68.0f,
    val blurBehind: Float = 165.0f,
    val lead: Float = 94.0f,
    val tail: Float = 210.0f,
    val strength: Float = 0.92f,
    val rimWidth: Float = 14.0f,
    val rimUnevenness: Float = 1.0f,
    val rimStrength: Float = 0.84f,
    val rimSoftness: Float = 250.0f,
    val cornerRadius: Float = 36.0f,
    val rimPulse: Float = 0.65f,
    val hairlineWidth: Float = 1.7f,
    val hairlineOpacity: Float = 0.92f,
    val hairlineWhite: Float = 0.95f,
    val hairlineLinger: Float = 0.42f,
    val hairlineFade: Float = 1.65f,
    val particleCount: Int = 84,
    val particleSize: Float = 2.0f,
    val particleLife: Float = 1.85f,
    val particleSpread: Float = 0.80f,
) {
    /** Total duration in seconds for wave + rim + hairline + particles (`glass-wave-model.ts:275`). */
    val totalDurationSec: Float
        get() = max(
            max(travel * 0.62f, linger + rimFade),
            max(linger + hairlineLinger + hairlineFade, particleLife),
        )
}

/** Mutable per-frame front state (reused every frame for zero allocations at 144Hz). */
class SweepWaveFront {
    var ox: Float = 0f
    var oy: Float = 0f
    var tilt: Float = 0f
    var spine: Float = 0f
    var radius: Float = 0f
    var moved: Float = 0f
    var squash: Float = 1f
    var time: Float = 0f
    var energy: Float = 0f
    var swell: Float = 0f
    var glow: Float = 0f
    var clearRadius: Float = 0f
    var hairClearRadius: Float = 0f
    var rim: Float = 0f
    var flying: Float = 0f
    var hasCleared: Boolean = false
    var hold: Float = 0f
    var reach: Float = 0f
}

@Immutable
data class SweepParticle(
    val index: Int,
    val heading: Float,
    val pace: Float,
    val drift: Float,
    val sway: Float,
    val swayRate: Float,
    val twinkleRate: Float,
    val phase: Float,
    val life: Float,
    val size: Float,
    val brightness: Float,
) {
    @JvmField internal val cosHeading: Float = cos(heading)
    @JvmField internal val sinHeading: Float = sin(heading)
}

class SweepParticleSpot {
    var x: Float = 0f
    var y: Float = 0f
    var alpha: Float = 0f
}

object LiquidGlassSweepModel {
    const val COVER_ZONE = 60f
    private const val OVERSHOOT = 100f
    private const val SETTLE_START = 0.20f
    private const val SETTLE_END = 0.55f
    private const val PHONE_AREA = 393f * 852f

    /** Exact `SWEEP.palette` cosine palette from `glass-sweep.ts:192-197` & `611-618`. */
    val KitPalette: SweepPalette by lazy { buildKitPalette() }

    /** Exit wave style tuned for mobile portrait slider -> pure OLED black launch. */
    val ExitWaveStyle = SweepWaveStyle(
        travel = 1.48f,
        linger = -0.18f,
        rimFade = 1.45f,
        amplitude = 26.0f,
        lensWidth = 104.0f,
        aberration = 0.78f,
        swell = 15.5f,
        blur = 13.5f,
        blurAhead = 68.0f,
        blurBehind = 165.0f,
        lead = 94.0f,
        tail = 215.0f,
        strength = 0.94f,
        rimWidth = 14.0f,
        rimStrength = 0.86f,
        rimSoftness = 240.0f,
        cornerRadius = 38.0f,
        rimPulse = 0.65f,
        hairlineWidth = 1.8f,
        hairlineOpacity = 0.94f,
        hairlineWhite = 0.96f,
        hairlineLinger = 0.36f,
        hairlineFade = 1.55f,
        particleCount = 84,
        particleSize = 2.0f,
        particleLife = 1.75f,
        particleSpread = 0.82f,
    )

    /** Arrival wave style tuned for landscape OLED watchface materialization. */
    val ArrivalWaveStyle = SweepWaveStyle(
        travel = 1.55f,
        linger = -0.15f,
        rimFade = 1.45f,
        amplitude = 22.0f,
        lensWidth = 96.0f,
        aberration = 0.72f,
        swell = 14.0f,
        blur = 12.0f,
        blurAhead = 64.0f,
        blurBehind = 150.0f,
        lead = 88.0f,
        tail = 195.0f,
        strength = 0.88f,
        rimWidth = 13.5f,
        rimStrength = 0.82f,
        rimSoftness = 235.0f,
        cornerRadius = 38.0f,
        rimPulse = 0.62f,
        hairlineWidth = 1.6f,
        hairlineOpacity = 0.90f,
        hairlineWhite = 0.95f,
        hairlineLinger = 0.35f,
        hairlineFade = 1.50f,
        particleCount = 76,
        particleSize = 1.9f,
        particleLife = 1.65f,
        particleSpread = 0.82f,
    )

    private val lumpHashA: FloatArray = FloatArray(7) { i -> lumpHash(i, 12.9898f, 1.3f) }
    private val lumpHashB: FloatArray = FloatArray(7) { i -> lumpHash(i, 78.233f, 4.1f) }
    private val lumpHashC: FloatArray = FloatArray(7) { i -> lumpHash(i, 39.425f, 2.7f) }

    private fun lumpHash(i: Int, a: Float, b: Float): Float {
        val v = sin(i * a + b) * 43758.5453f
        return v - floor(v)
    }

    fun smoothstep(a: Float, b: Float, x: Float): Float {
        val diff = b - a
        if (abs(diff) < 1e-6f) return if (x < a) 0f else 1f
        val t = ((x - a) / diff).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** Exact `glass-sweep.ts:951` `ease(t)`. */
    fun ease(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    /** Exact `glass-sweep.ts:953` `land(t)` ("A blow: fastest as it starts, slowing as it lands"). */
    fun land(t: Float): Float {
        val c = 1f - t.coerceIn(0f, 1f)
        return 1f - c * c * c
    }

    /** Exact CSS cubic-bezier solver from `glass-wave-model.ts:280-297`. */
    fun cubicBezier(x1: Float, y1: Float, x2: Float, y2: Float, x: Float): Float {
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        fun sample(s: Float, a: Float, c: Float): Float {
            val r = 1f - s
            return 3f * r * r * s * a + 3f * r * s * s * c + s * s * s
        }
        var lo = 0f
        var hi = 1f
        for (i in 0 until 20) {
            val mid = (lo + hi) * 0.5f
            if (sample(mid, x1, x2) < x) lo = mid else hi = mid
        }
        return sample((lo + hi) * 0.5f, y1, y2)
    }

    /** Exact front travel curve: cubic-bezier(0.22, 1, 0.36, 1). */
    fun frontEase(x: Float): Float = cubicBezier(0.22f, 1f, 0.36f, 1f, x)

    /** Exact rim fade curve: cubic-bezier(0.42, 0, 0.58, 1). */
    fun rimEase(x: Float): Float = cubicBezier(0.42f, 0f, 0.58f, 1f, x)

    /** Screen scale factor `k` (`glass-sweep.ts:662`). */
    fun screenScale(widthPx: Float, heightPx: Float, density: Float): Float {
        val wDp = widthPx / density.coerceAtLeast(1f)
        val hDp = heightPx / density.coerceAtLeast(1f)
        return sqrt((wDp * hDp) / PHONE_AREA).coerceIn(0.6f, 2.2f)
    }

    /** Exact `waveFront` for center-ring mode (`glass-wave-model.ts:405-480`, `anticipation = 0`). */
    fun evaluateCenterWaveFront(
        elapsedSec: Float,
        originPtX: Float,
        originPtY: Float,
        startRadiusPt: Float,
        widthPt: Float,
        heightPt: Float,
        style: SweepWaveStyle,
        out: SweepWaveFront,
    ): SweepWaveFront {
        val dur = style.totalDurationSec.coerceAtLeast(0.01f)
        val t = elapsedSec.coerceIn(0f, dur)
        val x = (t / style.travel).coerceIn(0f, 1f)
        val moved = frontEase(x)

        // Furthest screen corner from wave origin in point space
        var reach = 0f
        for (i in 0 until 4) {
            val dx = (if ((i and 1) != 0) widthPt else 0f) - originPtX
            val dy = (if ((i and 2) != 0) heightPt else 0f) - originPtY
            reach = max(reach, hypot(dx.toDouble(), dy.toDouble()).toFloat())
        }
        val crossed = reach + style.swell + COVER_ZONE
        val settling = 1f - smoothstep(SETTLE_START, SETTLE_END, x)
        val radius = startRadiusPt + (crossed + OVERSHOOT - startRadiusPt) * moved

        val clearStart = startRadiusPt - style.rimSoftness
        val clearEnd = reach + style.rimSoftness + style.swell

        out.ox = originPtX
        out.oy = originPtY
        out.tilt = 0f
        out.spine = 0f
        out.radius = radius
        out.moved = moved
        out.squash = 1f
        out.time = t
        out.energy = smoothstep(0f, 0.05f, x) * settling
        out.swell = style.swell * smoothstep(0f, 0.30f, moved)
        out.glow = smoothstep(0f, 0.07f, x) * settling
        out.clearRadius = clearStart + (clearEnd - clearStart) *
            rimEase(((t - style.linger) / max(style.rimFade, 0.01f)).coerceIn(0f, 1f))
        out.hairClearRadius = clearStart + (clearEnd - clearStart) *
            rimEase(((t - style.linger - style.hairlineLinger) / max(style.hairlineFade, 0.01f)).coerceIn(0f, 1f))
        out.rim = style.rimStrength * smoothstep(0f, 0.10f, x) * (1f - smoothstep(0.88f, 1f, t / dur))
        out.flying = t
        out.hasCleared = radius > crossed
        out.hold = startRadiusPt
        out.reach = reach
        return out
    }

    /** Exact `rimLumps` from `glass-wave-model.ts:484-508`: fills 21 floats (7 × [centre, length, depth]). */
    fun fillRimLumps(
        time: Float,
        widthPt: Float,
        heightPt: Float,
        cornerRadiusPt: Float,
        pulse: Float,
        out21: FloatArray,
    ) {
        val ex = max(widthPt * 0.5f - cornerRadiusPt, 0f)
        val ey = max(heightPt * 0.5f - cornerRadiusPt, 0f)
        val perimeter = 4f * (ex + ey + 0.5f * PI.toFloat() * cornerRadiusPt)
        val seg = perimeter / 7f
        val speedMul = 1f + 2f * pulse
        val breathAmp = 0.25f + 0.30f * pulse
        val freqMul = 1f + pulse
        for (i in 0 until 7) {
            val a = lumpHashA[i]
            val b = lumpHashB[i]
            val c = lumpHashC[i]
            val centre = seg * (i + 0.35f * a) + time * (-22f + 44f * b) * speedMul
            val length = seg * (0.20f + 0.25f * c)
            val breath = breathAmp * sin(time * (1.1f + 1.2f * a) * freqMul + i * 2.4f)
            out21[i * 3] = centre
            out21[i * 3 + 1] = length
            out21[i * 3 + 2] = (0.2f + 2.6f * b) * (1f + breath)
        }
    }

    /** Exact `makeParticles` from `glass-wave-model.ts:536-560`. */
    fun makeParticles(style: SweepWaveStyle): List<SweepParticle> {
        val list = ArrayList<SweepParticle>(style.particleCount)
        for (k in 0 until style.particleCount) {
            val i = k + 1
            fun scatter(step: Double): Float = ((i * step) % 1.0).toFloat()
            val small = scatter(0.5497004779)
            list.add(
                SweepParticle(
                    index = i,
                    heading = scatter(0.7548776662) * 2f * PI.toFloat(),
                    pace = 0.35f + 0.72f * sqrt(scatter(0.8191725134)),
                    drift = 15f + 50f * scatter(0.6710436067),
                    sway = 3f + 11f * scatter(0.4142135624),
                    swayRate = 2.5f + 3.5f * scatter(0.7320508076),
                    twinkleRate = 8f + 12f * scatter(0.2360679775),
                    phase = scatter(0.6180339887) * 2f * PI.toFloat(),
                    life = style.particleLife * (0.4f + 0.6f * scatter(0.6457513111)),
                    size = style.particleSize * (0.55f + 0.45f * small * small),
                    brightness = 0.3f + 0.7f * scatter(0.6055512755),
                ),
            )
        }
        return list
    }

    /** Exact `particleAt` for center-ring flying particles (`glass-wave-model.ts:615-627`). */
    fun evaluateRingParticle(
        p: SweepParticle,
        front: SweepWaveFront,
        startRadiusPt: Float,
        style: SweepWaveStyle,
        out: SweepParticleSpot,
    ) {
        val twinkle = 0.5f + 0.5f * sin(front.time * p.twinkleRate + p.phase)
        val glint = p.brightness * (0.7f + 0.3f * twinkle)
        val burning = 1f - smoothstep(p.life * 0.55f, p.life, front.flying)
        val alpha = (burning * glint).coerceIn(0f, 1f)
        val spread = style.particleSpread.coerceIn(0f, 1f)
        val swaying = p.sway * sin(p.swayRate * front.flying + p.phase) * min(front.flying / 0.25f, 1f)
        val d = startRadiusPt + ((front.radius - startRadiusPt) * p.pace + p.drift * front.flying) * spread
        val dx = p.cosHeading
        val dy = p.sinHeading
        out.x = front.ox + dx * d - dy * swaying
        out.y = front.oy + dy * d + dx * swaying
        out.alpha = alpha
    }

    /** Exact sRGB [0..255] -> OKLab conversion from `glass-wave-model.ts:642-652`. */
    private fun rgbToOklab(c: SweepRgb): SweepOkLab {
        fun lin(v: Float): Double {
            val x = (v / 255f).toDouble().coerceIn(0.0, 1.0)
            return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        val r = lin(c.r)
        val g = lin(c.g)
        val b = lin(c.b)
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        return SweepOkLab(
            l = (0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s).toFloat(),
            a = (1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s).toFloat(),
            b = (0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s).toFloat(),
        )
    }

    private fun buildKitPalette(): SweepPalette {
        val a = floatArrayOf(0.3868f, 0.4775f, 0.9051f)
        val b = floatArrayOf(0.3987f, 0.2431f, 0.0931f)
        val c = floatArrayOf(0.5f, 0.5f, 0.5f)
        val d = floatArrayOf(0.4333f, 0.0268f, 0.7671f)
        fun at(t: Float): SweepRgb {
            fun ch(i: Int): Float =
                (a[i] + b[i] * cos(2f * PI.toFloat() * (c[i] * t + d[i]))).coerceIn(0f, 1f) * 255f
            return SweepRgb(ch(0), ch(1), ch(2))
        }
        fun blend(p: SweepRgb, q: SweepRgb, t: Float) = SweepRgb(
            p.r + (q.r - p.r) * t,
            p.g + (q.g - p.g) * t,
            p.b + (q.b - p.b) * t,
        )
        val stops = List(7) { i -> rgbToOklab(at(i / 7f)) }
        val ahead = rgbToOklab(blend(at(0.2f), SweepRgb(255f, 255f, 255f), 0.45f))
        val behind = rgbToOklab(blend(at(0.7f), SweepRgb(0f, 0f, 0f), 0.30f))
        return SweepPalette(colors = stops, ahead = ahead, behind = behind)
    }
}

// =================================================================================================
// 3. SHADER HOLDER & RENDER EFFECT BUILDERS (Zero-allocation per-frame updates for Android 13+)
// =================================================================================================

private val PAL_UNIFORM_NAMES = arrayOf("iPal0", "iPal1", "iPal2", "iPal3", "iPal4", "iPal5", "iPal6")
private val LUMP_UNIFORM_NAMES = arrayOf("iLump0", "iLump1", "iLump2", "iLump3", "iLump4", "iLump5", "iLump6")

class LiquidGlassSweepShaders {
    val gatherShader: RuntimeShader? by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_GLASS_GATHER_AGSL)
        } else {
            null
        }
    }

    val waveShader: RuntimeShader? by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_GLASS_SWEEP_WAVE_AGSL)
        } else {
            null
        }
    }

    private var paletteUploaded = false
    private var lastStyle: SweepWaveStyle? = null
    private var lastHairW: Float = Float.NaN
    private val lumpsBuffer = FloatArray(21)

    fun buildGatherEffect(
        widthPx: Float,
        heightPx: Float,
        density: Float,
        originPx: Offset,
        gather: Float,
        haze: Float,
        keepRectPx: Rect?,
        keepCornerPx: Float,
        keepSoftPx: Float,
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val shader = gatherShader ?: return null
        if (widthPx <= 1f || heightPx <= 1f || (gather <= 0.001f && haze <= 0.001f)) return null

        val span = min(widthPx, heightPx).coerceAtLeast(120f * density)
        val reach = span * 1.15f
        val scale = (span / (600f * density.coerceAtLeast(1f))).coerceIn(0.25f, 1f)

        shader.setFloatUniform("iResolution", widthPx, heightPx)
        shader.setFloatUniform("iDpr", density)
        shader.setFloatUniform("iOrigin", originPx.x, originPx.y)
        shader.setFloatUniform("iSpan", span)
        shader.setFloatUniform("iReach", reach)
        shader.setFloatUniform("iScale", scale)
        shader.setFloatUniform("iGather", gather.coerceIn(0f, 2f))
        shader.setFloatUniform("iHaze", haze.coerceIn(0f, 1f))
        if (keepRectPx != null && keepRectPx.width > 1f && keepRectPx.height > 1f) {
            shader.setFloatUniform(
                "iKeep",
                keepRectPx.center.x,
                keepRectPx.center.y,
                keepRectPx.width * 0.5f,
                keepRectPx.height * 0.5f,
            )
            shader.setFloatUniform("iKeepR", keepCornerPx)
            shader.setFloatUniform("iKeepSoft", keepSoftPx)
        } else {
            shader.setFloatUniform("iKeep", 0f, 0f, 0f, 0f)
            shader.setFloatUniform("iKeepR", 0f)
            shader.setFloatUniform("iKeepSoft", 0f)
        }

        return RenderEffect
            .createRuntimeShaderEffect(shader, "content")
            .asComposeRenderEffect()
    }

    fun buildWaveEffect(
        widthPx: Float,
        heightPx: Float,
        density: Float,
        front: SweepWaveFront,
        style: SweepWaveStyle,
        isArrivalMode: Boolean,
        residualGather: Float = 0f,
        underRectPx: Rect? = null,
        underCornerPx: Float = 0f,
        underAlpha: Float = 0f,
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val shader = waveShader ?: return null
        if (widthPx <= 1f || heightPx <= 1f) return null

        val k = LiquidGlassSweepModel.screenScale(widthPx, heightPx, density)
        val ptScale = k * density.coerceAtLeast(1f)
        val vw = widthPx / ptScale
        val vh = heightPx / ptScale

        if (!paletteUploaded) {
            val pal = LiquidGlassSweepModel.KitPalette
            for (i in 0 until 7) {
                val c = pal.colors[i]
                shader.setFloatUniform(PAL_UNIFORM_NAMES[i], c.l, c.a, c.b)
            }
            shader.setFloatUniform("iAheadLab", pal.ahead.l, pal.ahead.a, pal.ahead.b)
            shader.setFloatUniform("iBehindLab", pal.behind.l, pal.behind.a, pal.behind.b)
            shader.setFloatUniform("iRing", 1f)
            paletteUploaded = true
        }

        LiquidGlassSweepModel.fillRimLumps(
            time = front.time,
            widthPt = vw,
            heightPt = vh,
            cornerRadiusPt = style.cornerRadius,
            pulse = style.rimPulse,
            out21 = lumpsBuffer,
        )

        shader.setFloatUniform("iResolution", widthPx, heightPx)
        shader.setFloatUniform("iSizePt", vw, vh)
        shader.setFloatUniform("iPtScale", ptScale)
        shader.setFloatUniform("iMode", if (isArrivalMode) 1f else 0f)

        shader.setFloatUniform("iFrontOrigin", front.ox, front.oy)
        shader.setFloatUniform("iSpine", front.spine)
        shader.setFloatUniform("iRadius", front.radius)
        shader.setFloatUniform("iSquash", front.squash)
        shader.setFloatUniform("iTime", front.time)
        shader.setFloatUniform("iEnergy", front.energy)
        shader.setFloatUniform("iSwell", front.swell)
        shader.setFloatUniform("iGlow", front.glow)
        shader.setFloatUniform("iClearRadius", front.clearRadius)
        shader.setFloatUniform("iRim", front.rim)
        shader.setFloatUniform("iTilt", front.tilt)
        shader.setFloatUniform("iHold", front.hold)
        shader.setFloatUniform("iHairClearRadius", front.hairClearRadius)

        shader.setFloatUniform("iGather", residualGather.coerceIn(0f, 2f))
        shader.setFloatUniform("iGatherSpan", min(widthPx, heightPx).coerceAtLeast(120f * density))
        if (!isArrivalMode && underRectPx != null && underAlpha > 0.001f) {
            shader.setFloatUniform(
                "iUnder",
                underRectPx.center.x,
                underRectPx.center.y,
                underRectPx.width * 0.5f,
                underRectPx.height * 0.5f,
            )
            shader.setFloatUniform("iUnderR", underCornerPx)
            shader.setFloatUniform("iUnderA", underAlpha.coerceIn(0f, 1f))
        } else {
            shader.setFloatUniform("iUnder", 0f, 0f, 0f, 0f)
            shader.setFloatUniform("iUnderR", 0f)
            shader.setFloatUniform("iUnderA", 0f)
        }

        if (lastStyle != style) {
            shader.setFloatUniform("iAmplitude", style.amplitude)
            shader.setFloatUniform("iLensWidth", style.lensWidth)
            shader.setFloatUniform("iAberration", style.aberration)
            shader.setFloatUniform("iBlur", style.blur)
            shader.setFloatUniform("iBlurAhead", style.blurAhead)
            shader.setFloatUniform("iBlurBehind", style.blurBehind)
            shader.setFloatUniform("iLead", style.lead)
            shader.setFloatUniform("iTail", style.tail)
            shader.setFloatUniform("iStrength", style.strength)
            shader.setFloatUniform("iRimWidth", style.rimWidth)
            shader.setFloatUniform("iRimSoftness", style.rimSoftness)
            shader.setFloatUniform("iCorner", style.cornerRadius)
            shader.setFloatUniform("iUneven", style.rimUnevenness)
            shader.setFloatUniform("iPulse", style.rimPulse)
            shader.setFloatUniform("iHairO", style.hairlineOpacity)
            shader.setFloatUniform("iHairWhite", style.hairlineWhite)
            lastStyle = style
        }
        val hairW = style.hairlineWidth / sqrt(k)
        if (lastHairW != hairW) {
            shader.setFloatUniform("iHairW", hairW)
            lastHairW = hairW
        }

        for (i in 0 until 7) {
            shader.setFloatUniform(
                LUMP_UNIFORM_NAMES[i],
                lumpsBuffer[i * 3],
                lumpsBuffer[i * 3 + 1],
                lumpsBuffer[i * 3 + 2],
            )
        }

        return RenderEffect
            .createRuntimeShaderEffect(shader, "content")
            .asComposeRenderEffect()
    }
}

// =================================================================================================
// 4. ZERO-ALLOCATION PARTICLE PASS + API 26–32 COMPOSE CANVAS FALLBACK
// =================================================================================================

/**
 * Draws the twinkling luminous light specks thrown outward by the Distortion Wave
 * (`glass-wave-model.ts` `WaveParticles` + `glass-wave-renderer.ts` `DOT_FRAG`).
 */
fun DrawScope.drawLiquidGlassSweepParticles(
    front: SweepWaveFront,
    particles: List<SweepParticle>,
    startRadiusPt: Float,
    style: SweepWaveStyle,
    density: Float,
    scratchSpot: SweepParticleSpot,
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return
    val k = LiquidGlassSweepModel.screenScale(w, h, density)
    val ptScale = k * density.coerceAtLeast(1f)
    val sizeScale = ptScale / sqrt(k)

    for (i in particles.indices) {
        val p = particles[i]
        LiquidGlassSweepModel.evaluateRingParticle(p, front, startRadiusPt, style, scratchSpot)
        val a = scratchSpot.alpha
        if (a <= 0.008f) continue
        val px = scratchSpot.x * ptScale
        val py = scratchSpot.y * ptScale
        if (px < -16f || px > w + 16f || py < -16f || py > h + 16f) continue
        val r = (p.size * sizeScale * 0.55f).coerceAtLeast(1.1f)
        // Soft outer halo + crisp bright core matching DOT_FRAG
        drawCircle(
            color = Color(0xFFB8E8FF).copy(alpha = (a * 0.34f).coerceIn(0f, 1f)),
            radius = r * 2.1f,
            center = Offset(px, py),
        )
        drawCircle(
            color = Color.White.copy(alpha = a),
            radius = r,
            center = Offset(px, py),
        )
    }
}

/**
 * Graceful Compose Canvas fallback on Android 8–12 (API 26–32) where AGSL `RuntimeShader`
 * is unavailable: draws the same Kit palette luminous ring crest + edge glow + OLED veil.
 */
fun DrawScope.drawLiquidGlassSweepFallbackWave(
    front: SweepWaveFront,
    style: SweepWaveStyle,
    density: Float,
    isArrivalMode: Boolean,
) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return
    val k = LiquidGlassSweepModel.screenScale(w, h, density)
    val ptScale = k * density.coerceAtLeast(1f)
    val center = Offset(front.ox * ptScale, front.oy * ptScale)
    val radiusPx = (front.radius * ptScale).coerceAtLeast(1f)
    val leadPx = style.lead * ptScale
    val tailPx = style.tail * ptScale
    val outerPx = radiusPx + leadPx

    if (!isArrivalMode) {
        // Exit mode: pure OLED black core expanding outward behind the luminous crest
        val blackStop = ((radiusPx - LiquidGlassSweepModel.COVER_ZONE * ptScale) / outerPx).coerceIn(0f, 0.92f)
        val crestStop = (radiusPx / outerPx).coerceIn(blackStop + 0.01f, 0.96f)
        val glow = front.glow.coerceIn(0f, 1f)
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Color.Black,
                blackStop to Color.Black,
                ((blackStop + crestStop) * 0.5f) to Color(0xFF4F46FF).copy(alpha = 0.88f * glow),
                crestStop to Color(0xFFE6FAFF).copy(alpha = 0.95f * glow),
                ((crestStop + 1f) * 0.5f) to Color(0xFF35D6F2).copy(alpha = 0.52f * glow),
                1.00f to Color.Transparent,
                center = center,
                radius = outerPx,
            ),
            radius = outerPx,
            center = center,
        )
        if (front.hasCleared) {
            drawRect(color = Color.Black)
        }
    } else {
        // Arrival mode: luminous crest ring expanding across the watchface
        val glow = front.glow.coerceIn(0f, 1f)
        if (glow > 0.01f) {
            val innerPx = (radiusPx - tailPx * 0.5f).coerceAtLeast(0f)
            val innerStop = (innerPx / outerPx).coerceIn(0f, 0.88f)
            val crestStop = (radiusPx / outerPx).coerceIn(innerStop + 0.01f, 0.96f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to Color.Transparent,
                    innerStop to Color.Transparent,
                    ((innerStop + crestStop) * 0.5f) to Color(0xFF5A4BFF).copy(alpha = 0.55f * glow),
                    crestStop to Color(0xFFE6FAFF).copy(alpha = 0.85f * glow),
                    1.00f to Color.Transparent,
                    center = center,
                    radius = outerPx,
                ),
                radius = outerPx,
                center = center,
            )
        }
    }

    // Perimeter luminous rim glow
    val rimAlpha = (front.rim * 0.65f).coerceIn(0f, 1f)
    if (rimAlpha > 0.01f) {
        val strokePx = style.rimWidth * ptScale * 0.9f
        drawRect(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFF35D6F2).copy(alpha = rimAlpha),
                    Color(0xFF2F7DFF).copy(alpha = rimAlpha),
                    Color(0xFF5A4BFF).copy(alpha = rimAlpha),
                    Color(0xFF9A4DFF).copy(alpha = rimAlpha),
                    Color(0xFF35D6F2).copy(alpha = rimAlpha),
                ),
                center = Offset(w * 0.5f, h * 0.5f),
            ),
            style = Stroke(width = strokePx),
        )
    }
}
