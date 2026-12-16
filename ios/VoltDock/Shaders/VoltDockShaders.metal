#include <metal_stdlib>
#include <SwiftUI/SwiftUI_Metal.h>
using namespace metal;

// =================================================================================================
// Shared Procedural Math & Analytic Curl-Flow Helpers
// =================================================================================================

static inline float vdHash21(float2 p) {
    p = fract(p * float2(234.34, 435.345));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

static inline float2 vdHash22(float2 p) {
    float3 p3 = fract(float3(p.x, p.y, p.x) * float3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

static inline float vdVNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = vdHash21(i);
    float b = vdHash21(i + float2(1.0, 0.0));
    float c = vdHash21(i + float2(0.0, 1.0));
    float d = vdHash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

static inline float vdFbm(float2 p) {
    float v = 0.0;
    float a = 0.52;
    for (int i = 0; i < 4; i++) {
        v += a * vdVNoise(p);
        float2 rp = float2(0.80 * p.x - 0.60 * p.y, 0.60 * p.x + 0.80 * p.y);
        p = rp * 2.04 + float2(17.1, 31.7);
        a *= 0.5;
    }
    return v;
}

static inline float2 vdCurlFlow(float2 p, float tSlow) {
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

static inline float3 vdSampleLayerUV(SwiftUI::Layer layer, float2 uvNorm, float2 layerSize) {
    float2 px = clamp(uvNorm, float2(0.001), float2(0.999)) * max(layerSize, float2(1.0));
    return float3(layer.sample(px).rgb);
}

static inline float3 vdStarDustLayer(float2 screenUv, float aspect, float t, float scale, float speed, float seedOffset) {
    float2 p = float2(screenUv.x * aspect, screenUv.y);
    p -= float2(0.018, 0.026) * t * speed;
    float2 ps = p * scale;
    float2 gv = fract(ps) - 0.5;
    float2 id = floor(ps) + seedOffset;
    float n = vdHash21(id);
    if (n < 0.72) return float3(0.0);

    float2 offs = float2(vdHash21(id + 13.7), vdHash21(id + 41.2)) - 0.5;
    float2 d = gv - offs * 0.68;
    float distSq = dot(d, d);
    if (distSq > 0.14) return float3(0.0);

    float dist = sqrt(distSq);
    float twinkle = 0.45 + 0.55 * sin(t * (1.2 + fract(n * 19.3) * 2.2) + n * 48.0);
    float core = exp(-distSq * 165.0);
    float halo = exp(-dist * 14.0) * 0.24;
    float lum = (core + halo) * twinkle * smoothstep(0.72, 0.99, n);

    float hue = fract(n * 7.13);
    float3 col = mix(float3(0.76, 0.88, 1.0), float3(1.0, 0.84, 0.72), hue);
    col = mix(col, float3(0.98, 0.72, 0.92), smoothstep(0.65, 1.0, hue) * 0.5);
    return col * lum;
}

static inline float vdSdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

static inline float2 vdRectGrad(float2 p, float2 b, float r) {
    float2 inner = max(b - float2(r), float2(0.0));
    float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 q = abs(p) - inner;
    if (q.x > 0.0 || q.y > 0.0) {
        return normalize(s * max(q, 0.0) + float2(1e-5));
    }
    return q.x > q.y ? float2(s.x, 0.0) : float2(0.0, s.y);
}

// =================================================================================================
// 1. Flowing Orion Nebula Live Background (.layerEffect on Image("bg_orion_nebula").resizable())
// =================================================================================================

[[ stitchable ]] half4 orionNebulaFlow(
    float2 position,
    SwiftUI::Layer layer,
    float2 resolution,
    float time
) {
    float2 resSafe = max(resolution, float2(1.0));
    float2 uv = position / resSafe;
    float viewAspect = resSafe.x / resSafe.y;
    float imgAspect = 1024.0 / 576.0;
    float invImgAspect = 1.0 / imgAspect;

    float2 centered = (uv - 0.5) * float2(viewAspect, 1.0);
    float2 rotP = float2(-centered.y, centered.x);

    float breath = 1.08 + 0.018 * sin(time * 0.22);
    float fitScale = min(imgAspect, 1.0 / max(viewAspect, 0.001)) / breath;
    float2 drift = float2(sin(time * 0.14) * 0.009, cos(time * 0.11) * 0.008);
    float2 imgUv = float2(rotP.x * invImgAspect, rotP.y) * fitScale + 0.5 + drift;

    float2 vel = vdCurlFlow(imgUv, time * 0.35);
    float amp = 0.62 * 0.048;
    float cyc = time * 0.052;
    float p0 = fract(cyc);
    float p1 = fract(cyc + 0.5);
    float tri = abs(2.0 * p0 - 1.0);
    float wBlend = tri * tri * (3.0 - 2.0 * tri);

    float3 c0 = vdSampleLayerUV(layer, imgUv - vel * (p0 - 0.5) * amp, resSafe);
    float3 c1 = vdSampleLayerUV(layer, imgUv - vel * (p1 - 0.5) * amp, resSafe);
    float3 color = mix(c0, c1, wBlend);

    float luma = dot(color, float3(0.299, 0.587, 0.114));
    float waveGlow = sin(uv.x * 4.2 - uv.y * 5.0 + time * 0.42) * 0.5 + 0.5;
    float glowBoost = 1.0 + (waveGlow - 0.45) * 0.13 * smoothstep(0.14, 0.68, luma) * 0.868;
    color *= glowBoost;

    float3 d1 = vdStarDustLayer(uv, viewAspect, time, 9.0, 1.0, 1.0);
    float3 d2 = vdStarDustLayer(uv, viewAspect, time, 15.5, 0.55, 73.0);
    color += (d1 * 0.72 + d2 * 0.48) * 0.55;

    color = clamp(color, float3(0.0), float3(1.0));
    return half4(half3(color), half(1.0));
}

// =================================================================================================
// 2. Pure Crystal Liquid Glass Card (User-tuned JSON: r=38, bevel=16, refract=2.0, sat=1.22, 0 wire)
// =================================================================================================

[[ stitchable ]] half4 liquidGlassCard(
    float2 position,
    SwiftUI::Layer layer,
    float2 resolution,
    float2 viewport,
    float2 cardOrigin,
    float radius,
    float time
) {
    float2 resSafe = max(resolution, float2(1.0));
    float2 halfSz = resSafe * 0.5;
    float2 q = position - halfSz;
    float r = min(radius, min(halfSz.x, halfSz.y));
    float dq = vdSdRoundRect(q, halfSz, r);
    if (dq > 1.5) {
        return half4(0.0h);
    }

    // Exact user-tuned card optics (bevelWidth=16pt, refractStrength=2.0, chromaSplit=0.25, blur=0, sat=1.22)
    float bevel = min(min(halfSz.x, halfSz.y) * 0.75, 16.0);
    float2 dir = vdRectGrad(q, halfSz, r);
    float edge = 1.0 - smoothstep(0.0, max(bevel, 1.0), -dq);

    float2 bend = -dir * (16.0 * 2.0) * pow(max(edge, 0.0001), 2.1)
        - (q / max(length(q), 1.0)) * (7.5 * 2.0) * pow(max(edge, 0.0001), 3.6);
    float split = 0.25 * pow(max(edge, 0.0001), 1.7);

    float2 vpSafe = max(viewport, float2(1.0));
    float2 screenBent = cardOrigin + position + bend;
    float2 uv = screenBent / vpSafe;
    float viewAspect = vpSafe.x / vpSafe.y;
    float imgAspect = 1024.0 / 576.0;

    float2 centered = (uv - 0.5) * float2(viewAspect, 1.0);
    float2 rotP = float2(-centered.y, centered.x);
    float breath = 1.08 + 0.018 * sin(time * 0.22);
    float fitScale = min(imgAspect, 1.0 / max(viewAspect, 0.001)) / breath;

    float2 baseImgUv = float2(rotP.x / imgAspect, rotP.y) * fitScale + 0.5;
    baseImgUv.x += sin(time * 0.14) * 0.009;
    baseImgUv.y += cos(time * 0.11) * 0.008;

    float2 vel = vdCurlFlow(baseImgUv, time * 0.35);
    float amp = 0.62 * 0.048;
    float cyc = time * 0.052;
    float p0 = fract(cyc);
    float p1 = fract(cyc + 0.5);
    float tri = abs(2.0 * p0 - 1.0);
    float wBlend = tri * tri * (3.0 - 2.0 * tri);
    float2 off0 = -vel * (p0 - 0.5) * amp;
    float2 off1 = -vel * (p1 - 0.5) * amp;

    float3 frosted = mix(
        vdSampleLayerUV(layer, baseImgUv + off0, resSafe),
        vdSampleLayerUV(layer, baseImgUv + off1, resSafe),
        wBlend
    );

    if (split > 0.004) {
        float kUvY = fitScale / vpSafe.y;
        float kUvX = kUvY / imgAspect;
        float2 dSplitPx = bend * (split * 2.2);
        float2 dSplitUv = float2(-dSplitPx.y * kUvX, dSplitPx.x * kUvY);
        float rEdge = vdSampleLayerUV(layer, baseImgUv + dSplitUv + off0, resSafe).r;
        float bEdge = vdSampleLayerUV(layer, baseImgUv - dSplitUv + off1, resSafe).b;
        frosted.r = mix(frosted.r, rEdge, 0.52);
        frosted.b = mix(frosted.b, bEdge, 0.52);
    }

    float baseLuma = dot(frosted, float3(0.299, 0.587, 0.114));
    float waveGlow = sin(uv.x * 4.2 - uv.y * 5.0 + time * 0.42) * 0.5 + 0.5;
    float glowBoost = 1.0 + (waveGlow - 0.45) * 0.13 * smoothstep(0.14, 0.68, baseLuma) * 0.868;
    frosted = clamp(frosted * glowBoost, float3(0.0), float3(1.0));

    float luma = dot(frosted, float3(0.2126, 0.7152, 0.0722));
    float3 glass = clamp(mix(float3(luma), frosted, 1.22), float3(0.0), float3(1.0));

    float aa = 1.0 - smoothstep(-0.75, 0.75, dq);
    return half4(half3(glass * aa), half(aa));
}

// =================================================================================================
// 3. Liquid Glass Pill Shader (styleMode: 0=Slider, 1=TabDock, 2=TabActivePill)
// =================================================================================================

[[ stitchable ]] half4 liquidGlassPill(
    float2 position,
    SwiftUI::Layer layer,
    float2 resolution,
    float2 viewport,
    float2 pillOrigin,
    float styleMode,
    float time
) {
    float2 resSafe = max(resolution, float2(1.0));
    float2 halfSz = resSafe * 0.5;
    float2 q = position - halfSz;
    float r = min(halfSz.x, halfSz.y);
    float dq = vdSdRoundRect(q, halfSz, r);
    if (dq > 1.5) {
        return half4(0.0h);
    }

    float bevelPt       = styleMode < 0.5 ? 11.0 : (styleMode < 1.5 ? 12.0 : 36.0);
    float refractStr    = styleMode < 0.5 ? 1.00 : (styleMode < 1.5 ? 0.60 : 1.45);
    float chromaSplit   = styleMode < 0.5 ? 0.22 : 0.25;
    float saturation    = styleMode < 0.5 ? 0.80 : (styleMode < 1.5 ? 1.84 : 0.80);
    float rimSpecular   = styleMode < 0.5 ? 0.33 : 0.00;
    float lightAngle    = styleMode < 0.5 ? 2.33874 : (styleMode < 1.5 ? 1.65806 : 1.48353);
    float twinDiagonal  = styleMode < 0.5 ? 0.04 : (styleMode < 1.5 ? 1.00 : 0.00);
    float rimChroma     = styleMode < 1.5 ? 0.39 : 1.00;
    float fresnelGlow   = (styleMode < 0.5 || styleMode >= 1.5) ? 0.45 : 0.00;
    float innerBounceIn = styleMode >= 1.5 ? 0.025 : 0.00;
    float blurPt        = styleMode >= 1.5 ? 0.80 : 0.00;

    float bevel = min(min(halfSz.x, halfSz.y) * 0.75, bevelPt);
    float tDome = clamp(-dq / max(bevel, 1.0), 0.0, 1.0);
    float h = sqrt(max(0.0, 1.0 - (1.0 - tDome) * (1.0 - tDome)));
    float2 dir = vdRectGrad(q, halfSz, r);
    float nz = clamp(h, 0.0, 1.0);
    float edge = 1.0 - smoothstep(0.0, max(bevel, 1.0), -dq);

    float2 bend = -dir * (16.0 * refractStr) * pow(max(edge, 0.0001), 2.1)
        - (q / max(length(q), 1.0)) * (7.5 * refractStr) * pow(max(edge, 0.0001), 3.6);
    float split = chromaSplit * pow(max(edge, 0.0001), 1.7);

    float2 vpSafe = max(viewport, float2(1.0));
    float2 uv = (pillOrigin + position + bend) / vpSafe;
    float viewAspect = vpSafe.x / vpSafe.y;
    float imgAspect = 1024.0 / 576.0;

    float2 centered = (uv - 0.5) * float2(viewAspect, 1.0);
    float2 rotP = float2(-centered.y, centered.x);
    float breath = 1.08 + 0.018 * sin(time * 0.22);
    float fitScale = min(imgAspect, 1.0 / max(viewAspect, 0.001)) / breath;

    float2 baseImgUv = float2(rotP.x / imgAspect, rotP.y) * fitScale + 0.5;
    baseImgUv.x += sin(time * 0.14) * 0.009;
    baseImgUv.y += cos(time * 0.11) * 0.008;

    float2 vel = vdCurlFlow(baseImgUv, time * 0.35);
    float amp = 0.62 * 0.048;
    float cyc = time * 0.052;
    float p0 = fract(cyc);
    float p1 = fract(cyc + 0.5);
    float tri = abs(2.0 * p0 - 1.0);
    float wBlend = tri * tri * (3.0 - 2.0 * tri);
    float2 off0 = -vel * (p0 - 0.5) * amp;
    float2 off1 = -vel * (p1 - 0.5) * amp;

    float kUvY = fitScale / vpSafe.y;
    float kUvX = kUvY / imgAspect;

    float3 frosted;
    if (blurPt < 0.25) {
        frosted = mix(
            vdSampleLayerUV(layer, baseImgUv + off0, resSafe),
            vdSampleLayerUV(layer, baseImgUv + off1, resSafe),
            wBlend
        );
    } else {
        float rBlur = 1.32 * blurPt;
        float2 oA = float2(-0.42 * rBlur * kUvX,  0.91 * rBlur * kUvY);
        float2 oB = float2(-0.91 * rBlur * kUvX, -0.42 * rBlur * kUvY);
        float3 p0Avg = 0.5 * (
            vdSampleLayerUV(layer, baseImgUv + oA + off0, resSafe) +
            vdSampleLayerUV(layer, baseImgUv - oA + off0, resSafe)
        );
        float3 p1Avg = 0.5 * (
            vdSampleLayerUV(layer, baseImgUv + oB + off1, resSafe) +
            vdSampleLayerUV(layer, baseImgUv - oB + off1, resSafe)
        );
        frosted = mix(p0Avg, p1Avg, wBlend);
    }

    if (split > 0.004) {
        float2 dSplitPx = bend * (split * 2.2);
        float2 dSplitUv = float2(-dSplitPx.y * kUvX, dSplitPx.x * kUvY);
        float rEdge = vdSampleLayerUV(layer, baseImgUv + dSplitUv + off0, resSafe).r;
        float bEdge = vdSampleLayerUV(layer, baseImgUv - dSplitUv + off1, resSafe).b;
        frosted.r = mix(frosted.r, rEdge, 0.52);
        frosted.b = mix(frosted.b, bEdge, 0.52);
    }

    float baseLuma = dot(frosted, float3(0.299, 0.587, 0.114));
    float waveGlow = sin(uv.x * 4.2 - uv.y * 5.0 + time * 0.42) * 0.5 + 0.5;
    float glowBoost = 1.0 + (waveGlow - 0.45) * 0.13 * smoothstep(0.14, 0.68, baseLuma) * 0.868;
    frosted = clamp(frosted * glowBoost, float3(0.0), float3(1.0));

    float luma = dot(frosted, float3(0.2126, 0.7152, 0.0722));
    float3 glass = clamp(mix(float3(luma), frosted, saturation), float3(0.0), float3(1.0));

    if (innerBounceIn > 0.001) {
        float down = clamp(dir.y, 0.0, 1.0);
        float right = clamp(dir.x, 0.0, 1.0);
        float bounce = smoothstep(-bevel * 0.78, -1.0, dq)
            * pow(max(0.0001, clamp(down * 0.82 + right * 0.58, 0.0, 1.0)), 1.7) * innerBounceIn;
        glass += float3(1.0, 0.98, 0.95) * bounce;
    }

    if (rimSpecular > 0.001 || fresnelGlow > 0.001) {
        float fresnel = pow(max(0.0001, clamp(1.0 - nz, 0.0, 1.0)), 6.5);
        float rimLine = 1.0 - smoothstep(0.0, 0.35, abs(dq + 0.60));
        float2 lightVec = float2(cos(lightAngle), sin(lightAngle));
        float dMain = clamp(dot(dir, lightVec), 0.0, 1.0);
        float dTwin = clamp(dot(dir, -lightVec), 0.0, 1.0);
        float specArc = pow(max(0.0001, dMain), 7.0) + twinDiagonal * pow(max(0.0001, dTwin), 7.84);
        float3 iridTint = mix(float3(0.80, 0.82, 1.0), float3(1.0, 0.86, 0.74), clamp(dir.x * 0.5 + 0.5, 0.0, 1.0));
        float3 rimCol = mix(float3(1.0), iridTint, rimChroma);
        float totalRim = clamp(
            rimLine * rimSpecular * specArc + fresnel * fresnelGlow * (0.45 + 0.55 * specArc),
            0.0,
            0.96
        );
        glass = mix(glass, rimCol, totalRim);
    }

    float aa = 1.0 - smoothstep(-0.75, 0.75, dq);
    return half4(half3(clamp(glass, float3(0.0), float3(1.0)) * aa), half(aa));
}

// =================================================================================================
// 4. Ocean-Wave Gravity-Tilted Liquid Battery Card (.colorEffect)
// =================================================================================================

static inline float vdSprayLayer(float2 uv, float scale, float t, float speed, float densityCut, float maxR) {
    float2 g = uv * scale + float2(0.0, t * speed);
    float2 id = floor(g);
    float2 f = fract(g) - 0.5;
    float acc = 0.0;
    float maxBound = maxR * 1.05;
    float maxBoundSq = maxBound * maxBound;
    for (int dy = -1; dy <= 1; dy++) {
        for (int dx = -1; dx <= 1; dx++) {
            float2 nb = float2(float(dx), float(dy));
            float2 cid = id + nb;
            float keep = vdHash21(cid + 19.3);
            if (keep > densityCut) {
                float2 rnd = vdHash22(cid);
                float2 drift = float2(
                    cos(t * (0.9 + rnd.y * 1.3) + rnd.x * 6.283) * 0.16,
                    sin(t * (1.1 + rnd.x * 1.2) + rnd.y * 6.283) * 0.12
                );
                float2 pos = nb + (rnd - 0.5) * 0.76 + drift;
                float2 dVec = f - pos;
                float distSq = dot(dVec, dVec);
                if (distSq < maxBoundSq) {
                    float dist = sqrt(distSq);
                    float sizeRand = fract(rnd.x * 13.37);
                    float r = maxR * (0.26 + 0.74 * sizeRand * sizeRand);
                    float pulse = 0.55 + 0.45 * sin(t * (1.3 + rnd.y * 1.9) + rnd.x * 9.0);
                    r *= (0.74 + 0.30 * pulse);
                    float dotMask = 1.0 - smoothstep(r * 0.78, max(r, 0.001), dist);
                    acc = max(acc, dotMask * (0.85 + 0.15 * pulse));
                }
            }
        }
    }
    return acc;
}

[[ stitchable ]] half4 oceanWaveBattery(
    float2 position,
    half4 currentColor,
    float2 resolution,
    float time,
    float fill,
    float cornerRadius,
    float2 gravity,
    float slosh
) {
    float w = max(resolution.x, 1.0);
    float h = max(resolution.y, 1.0);
    float2 halfSize = float2(w * 0.5, h * 0.5);
    float2 p = position - halfSize;
    float cardR = min(cornerRadius, min(w, h) * 0.5);

    float dCard = vdSdRoundRect(p, halfSize, cardR);

    float gLen = max(length(gravity), 0.0001);
    float2 gDown = gravity / gLen;
    float2 up = -gDown;
    float2 tangent = float2(-up.y, up.x);

    float alongUp = dot(p, up);
    float alongTan = dot(p, tangent);

    float halfSpan = abs(up.x) * halfSize.x + abs(up.y) * halfSize.y;
    float tanSpan = abs(tangent.x) * halfSize.x + abs(tangent.y) * halfSize.y;

    float fillClamped = clamp(fill, 0.0, 1.0);
    float surfaceH = mix(-halfSpan, halfSpan, fillClamped);

    float waveAmp = min(w, h) * (0.018 + 0.028 * clamp(slosh, 0.0, 1.0))
        * smoothstep(0.0, 0.08, fillClamped)
        * (1.0 - smoothstep(0.94, 1.0, fillClamped));
    float nt = (alongTan / max(tanSpan, 1.0)) * 0.5 + 0.5;
    float meniscus = (
        sin(nt * 6.2831 + time * 1.95) * 0.55 +
        sin(nt * 12.566 - time * 1.45 + 1.1) * 0.30 +
        sin(nt * 3.1415 + time * 0.95) * 0.15
    ) * waveAmp;

    float dTop = alongUp - (surfaceH + meniscus);
    float dFluid = max(dCard, dTop);
    float fluidMask = 1.0 - smoothstep(-0.6, 1.2, dFluid);

    if (fluidMask <= 0.001 || fillClamped <= 0.002) {
        return half4(1.0h, 1.0h, 1.0h, 1.0h);
    }

    float liquidDepth = max((surfaceH + meniscus) + halfSpan, 1.0);
    float u = clamp((alongUp + halfSpan) / liquidDepth, 0.0, 1.0);
    float s = clamp(position.x / w, 0.0, 1.0);

    float3 cDeep  = float3(0.031, 0.690, 0.922);
    float3 cMid   = float3(0.114, 0.761, 0.953);
    float3 cLight = float3(0.510, 0.871, 0.976);
    float3 cMist  = float3(0.835, 0.960, 0.996);

    float3 col = mix(cDeep, cMid, smoothstep(0.0, 0.48, u));
    col = mix(col, cLight, smoothstep(0.46, 0.80, u));
    col = mix(col, cMist, smoothstep(0.76, 1.00, u));

    float leftDx = (s - 0.13) / 0.15;
    float topDx = (nt - 0.5) / 0.48;
    float leftSheen = exp(-(leftDx * leftDx)) * 0.16 * (1.0 - 0.25 * u);
    float topCrestSheen = smoothstep(0.70, 0.99, u) * exp(-(topDx * topDx)) * 0.12;
    float cardGlassRim = (1.0 - smoothstep(0.0, 7.5, abs(dCard + 2.8))) * (0.24 - 0.08 * smoothstep(0.75, 1.0, u));
    float meniscusRim = (1.0 - smoothstep(0.0, 5.0, abs(dTop + 1.5))) * 0.18 * (1.0 - smoothstep(0.94, 0.995, fillClamped));
    float rightDepth = smoothstep(0.74, 1.0, s) * 0.07 * (1.0 - 0.45 * u);
    float bottomDepth = (1.0 - smoothstep(0.0, 0.26, u)) * 0.075;
    col = col * (1.0 - rightDepth - bottomDepth) + float3(1.0) * (leftSheen + topCrestSheen + cardGlassRim + meniscusRim);

    float2 gravUv = float2(alongTan / w, dot(p, gDown) / w);
    float2 flowUv = gravUv * float2(6.2, 5.6);
    float2 q = float2(
        vdFbm(flowUv + float2(0.0, time * 0.56)),
        vdFbm(flowUv + float2(5.2, 1.3) + float2(time * 0.18, time * 0.44))
    );
    float2 warpUv = flowUv + 1.08 * (q - 0.5) + float2(0.0, time * 0.94);
    float fluid = vdFbm(warpUv);

    float bottomWisp = (1.0 - smoothstep(0.015, 0.12, u)) * 0.048;
    float upperSurge = smoothstep(0.45, 0.88, u) * (1.0 - smoothstep(0.90, 0.995, u)) * 0.072;
    float foamField = fluid + bottomWisp + upperSurge;
    float bigFoam = smoothstep(0.720, 0.733, foamField);

    float2 bubbleUv = gravUv + 0.12 * (q - 0.5);
    float medBubbles = vdSprayLayer(bubbleUv, 6.4, time, 0.96, 0.62, 0.21);
    float fineSpray  = vdSprayLayer(bubbleUv + float2(3.7, 1.9), 14.2, time, 1.34, 0.52, 0.165);
    float crestSparkle = 0.50 + 0.50 * smoothstep(0.22, 0.86, u);
    float edgeFade = 1.0 - smoothstep(-3.6, -0.8, dFluid);

    float totalWhiteFoam = clamp(
        max(bigFoam, max(medBubbles, fineSpray) * crestSparkle) * edgeFade,
        0.0,
        1.0
    );

    col = mix(col, float3(1.0), totalWhiteFoam);
    float3 finalCol = mix(float3(1.0), col, fluidMask);
    return half4(half3(clamp(finalCol, float3(0.0), float3(1.0))), 1.0h);
}

// =================================================================================================
// 5. Atelier Clock Face Metal Shaders (Solstice, Corona, Meridian, Chroma, Silk)
// =================================================================================================

[[ stitchable ]] half4 solsticePrism(
    float2 position,
    half4 currentColor,
    float2 resolution,
    float time,
    float pulse
) {
    float2 uv = (position - resolution * 0.5) / max(min(resolution.x, resolution.y), 1.0);
    float3 col = float3(0.014, 0.016, 0.028);

    // Sweeping chromatic beam refracted through central faceted crystal prism
    float beamAngle = 0.34 + 0.16 * sin(time * 0.35);
    float ca = cos(beamAngle), sa = sin(beamAngle);
    float2 ruv = float2(ca * uv.x - sa * uv.y, sa * uv.x + ca * uv.y);

    float prismMask = smoothstep(0.56, 0.08, abs(uv.x) + abs(uv.y) * 1.15);
    float yR = ruv.y - 0.045 * (ruv.x + 0.45);
    float yG = ruv.y - 0.000 * (ruv.x + 0.45);
    float yB = ruv.y + 0.048 * (ruv.x + 0.45);
    float spread = 0.045 + 0.12 * smoothstep(-0.35, 0.65, ruv.x);

    float bR = exp(-(yR * yR) / max(spread * spread, 0.001));
    float bG = exp(-(yG * yG) / max(spread * spread, 0.001));
    float bB = exp(-(yB * yB) / max(spread * spread, 0.001));
    float rightFan = smoothstep(-0.22, 0.25, ruv.x);

    float3 spectrum = float3(bR * 1.15, bG * 0.92, bB * 1.25) * (0.28 + 0.55 * rightFan) * (1.0 + 0.22 * pulse);
    float facet = sin(uv.x * 16.0 - uv.y * 11.0 + time * 0.7) * 0.5 + 0.5;
    float edgeSpark = pow(max(0.0001, facet), 6.0) * prismMask * 0.32;
    col += spectrum * (0.42 + 0.58 * prismMask);
    col += float3(0.82, 0.90, 1.0) * edgeSpark;

    // Subtle deep crystal vignette
    float vig = 1.0 - smoothstep(0.45, 1.25, length(uv));
    col *= (0.45 + 0.55 * vig);
    return half4(half3(clamp(col, float3(0.0), float3(1.0))), 1.0h);
}

[[ stitchable ]] half4 coronaEclipse(
    float2 position,
    half4 currentColor,
    float2 resolution,
    float time,
    float dayProgress,
    float pulse
) {
    float2 uv = (position - resolution * 0.5) / max(min(resolution.x, resolution.y), 1.0);
    float r = length(uv);
    float ang = atan2(uv.y, uv.x);

    // 24-hour color temperature: deep indigo midnight -> ember amber sunrise -> solar gold noon -> violet dusk
    float warm = sin(dayProgress * 6.2831853 - 1.5707963) * 0.5 + 0.5;
    float3 coronaInner = mix(float3(0.42, 0.66, 1.0), float3(1.0, 0.68, 0.28), warm);
    float3 coronaOuter = mix(float3(0.18, 0.22, 0.62), float3(0.95, 0.26, 0.14), warm);

    float moonR = 0.265;
    float dRing = r - moonR;

    float turb = vdFbm(float2(ang * 2.4 + time * 0.15, r * 4.5 - time * 0.28));
    float streamers = pow(max(0.0001, 0.55 + 0.45 * sin(ang * 5.0 + turb * 3.2 - time * 0.35)), 2.2);
    float halo = exp(-max(dRing, 0.0) * (5.2 - 1.2 * pulse)) * (0.62 + 0.55 * streamers);
    float sharpRim = exp(-(dRing * dRing) / 0.00028) * 1.45;

    // Diamond ring flare orbiting slowly around rim
    float flareAng = -0.65 + sin(time * 0.18) * 0.22;
    float2 flarePos = float2(cos(flareAng), sin(flareAng)) * moonR;
    float flareDist = length(uv - flarePos);
    float diamond = exp(-flareDist * 16.0) * (1.25 + 0.35 * pulse);

    float3 col = float3(0.008, 0.009, 0.015);
    col += mix(coronaOuter, coronaInner, smoothstep(0.32, 0.0, max(dRing, 0.0))) * halo * 0.85;
    col += float3(1.0, 0.94, 0.84) * sharpRim;
    col += float3(1.0, 0.96, 0.88) * diamond;

    // Pure black occulting lunar disc
    float occult = smoothstep(moonR - 0.006, moonR + 0.006, r);
    col *= occult;
    col += float3(1.0, 0.96, 0.88) * diamond * 0.35;

    return half4(half3(clamp(col, float3(0.0), float3(1.0))), 1.0h);
}

[[ stitchable ]] half4 meridianCaustics(
    float2 position,
    half4 currentColor,
    float2 resolution,
    float time,
    float pulse
) {
    float2 uv = position / max(resolution, float2(1.0));
    float2 p = uv * float2(resolution.x / max(resolution.y, 1.0), 1.0) * 3.4;

    float t = time * 0.55;
    float v1 = sin(p.x * 2.1 + t + sin(p.y * 1.8 - t * 0.7));
    float v2 = sin(p.y * 2.4 - t * 0.85 + cos(p.x * 1.9 + t * 0.6));
    float v3 = sin((p.x + p.y) * 1.7 + t * 0.95);
    float ridge = 1.0 - abs(v1 + v2 + v3) * 0.333;
    float caustic = pow(max(0.0001, clamp(ridge, 0.0, 1.0)), 4.2);

    float ripple = vdFbm(p * 1.3 + float2(t * 0.35, -t * 0.25));
    float caustic2 = pow(max(0.0001, 1.0 - abs(ripple * 2.0 - 1.0)), 3.2);

    float3 poolDeep = float3(0.015, 0.14, 0.24);
    float3 poolMid  = float3(0.03, 0.38, 0.52);
    float3 sunTint  = float3(0.74, 0.98, 1.0);

    float grad = clamp(1.0 - uv.y * 0.75 + uv.x * 0.22, 0.0, 1.0);
    float3 col = mix(poolDeep, poolMid, grad);
    col += sunTint * (caustic * 0.62 + caustic2 * 0.34) * (0.85 + 0.30 * pulse);

    return half4(half3(clamp(col, float3(0.0), float3(1.0))), 1.0h);
}

[[ stitchable ]] half4 chromaDichroic(
    float2 position,
    half4 currentColor,
    float2 resolution,
    float time,
    float pulse
) {
    float2 uv = (position - resolution * 0.5) / max(min(resolution.x, resolution.y), 1.0);
    float3 col = float3(0.016, 0.016, 0.024);

    // Three floating dichroic interference glass panes
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float ang = 0.25 * (fi - 1.0) + sin(time * (0.26 + fi * 0.09) + fi * 2.1) * 0.16;
        float ca = cos(ang), sa = sin(ang);
        float2 shift = float2(
            sin(time * (0.31 + fi * 0.11) + fi * 1.7) * 0.24,
            cos(time * (0.24 + fi * 0.08) + fi * 2.4) * 0.12
        );
        float2 q = uv - shift;
        float2 rq = float2(ca * q.x - sa * q.y, sa * q.x + ca * q.y);
        float d = vdSdRoundRect(rq, float2(0.36 + fi * 0.06, 0.24 - fi * 0.02), 0.055);
        float fillMask = 1.0 - smoothstep(-0.012, 0.012, d);
        float rimMask = 1.0 - smoothstep(0.0, 0.014, abs(d));

        // Thin-film spectral phase interference
        float phase = (rq.x * 3.8 + rq.y * 2.6 + time * 0.55 + fi * 2.094);
        float3 thinFilm = 0.5 + 0.5 * cos(phase + float3(0.0, 2.094, 4.188));
        col += thinFilm * fillMask * (0.18 + 0.07 * pulse);
        col += (thinFilm * 0.65 + 0.35) * rimMask * 0.55;
    }

    return half4(half3(clamp(col, float3(0.0), float3(1.0))), 1.0h);
}

[[ stitchable ]] half4 silkAcoustic(
    float2 position,
    half4 currentColor,
    float2 resolution,
    float time,
    float pulse
) {
    float2 uv = position / max(resolution, float2(1.0));
    float x = uv.x * 3.2;
    float y = uv.y * 2.6;
    float t = time * 0.68;

    float wave = sin(x * 1.9 + t + sin(y * 2.1 - t * 0.6) * 1.15);
    float wave2 = sin(x * 3.6 - y * 1.8 - t * 0.85) * 0.45;
    float fold = wave + wave2 + 0.25 * sin((x - y) * 5.2 + t * 1.3) * (0.6 + 0.8 * pulse);

    // Analytic slope for anisotropic silk specular highlight
    float slope = cos(x * 1.9 + t + sin(y * 2.1 - t * 0.6) * 1.15);
    float sheen = pow(max(0.0001, 1.0 - abs(slope)), 5.0);

    float3 deepSilk = float3(0.045, 0.028, 0.075);
    float3 midSilk  = float3(0.24, 0.13, 0.34);
    float3 goldSheen = float3(0.96, 0.78, 0.64);
    float3 irisSheen = float3(0.56, 0.44, 1.0);

    float fNorm = clamp(fold * 0.35 + 0.5, 0.0, 1.0);
    float3 col = mix(deepSilk, midSilk, fNorm);
    col += mix(irisSheen, goldSheen, uv.x) * sheen * (0.55 + 0.35 * pulse);

    return half4(half3(clamp(col, float3(0.0), float3(1.0))), 1.0h);
}

// =================================================================================================
// 6. GPU OLED Night Red Eye-Care Filter (.colorEffect)
// =================================================================================================

[[ stitchable ]] half4 nightRedFilter(
    float2 position,
    half4 currentColor,
    float intensity
) {
    float3 c = float3(currentColor.rgb);
    float luma = dot(c, float3(0.299, 0.587, 0.114));
    float3 red = float3(luma * 0.92, luma * 0.055, luma * 0.028);
    float3 outCol = mix(c, red, clamp(intensity, 0.0, 1.0));
    return half4(half3(outCol), currentColor.a);
}
