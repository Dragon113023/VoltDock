/* FACE 13 · KINTSUGI — Japanese Urushi Black Ceramic & Flowing 24K Molten Gold Charge Veins
 * Domain-warped Voronoi porcelain fractures heal progressively from bottom to top with
 * gleaming 24K molten gold as battery charges, catching directional metallic sheen on tilt
 * and pulsing softly with music. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  const FRAG = `#version 300 es
  precision highp float;
  in vec2 vUv;
  out vec4 fragColor;

  uniform vec2 uRes;
  uniform float uTime;
  uniform float uPorcelain; // 0.0 = Urushi Black Lacquer, 1.0 = Raku Ivory Porcelain
  uniform float uBat;       // 0..1 molten gold elevation through ceramic fractures
  uniform float uCharging;
  uniform float uWatts;
  uniform float uEnergy;
  uniform float uBass;
  uniform float uPlaying;
  uniform vec2 uTilt;

  vec2 hash2(vec2 p) {
    p = vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)));
    return fract(sin(p) * 43758.5453);
  }

  float hash1(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
  }

  float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(
      mix(hash1(i), hash1(i + vec2(1.0, 0.0)), u.x),
      mix(hash1(i + vec2(0.0, 1.0)), hash1(i + vec2(1.0, 1.0)), u.x),
      u.y
    );
  }

  // Exact Euclidean distance to nearest Voronoi border (authentic organic ceramic fracture lines)
  vec3 voronoiEdge(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);

    vec2 mg, mr;
    float md = 8.0;
    for (int j = -1; j <= 1; j++) {
      for (int i = -1; i <= 1; i++) {
        vec2 g = vec2(float(i), float(j));
        vec2 o = 0.14 + 0.72 * hash2(n + g);
        vec2 r = g + o - f;
        float d = dot(r, r);
        if (d < md) {
          md = d;
          mr = r;
          mg = g;
        }
      }
    }

    // Second pass: exact perpendicular distance to closest cell border
    md = 8.0;
    vec2 borderDir = vec2(0.0);
    for (int j = -1; j <= 1; j++) {
      for (int i = -1; i <= 1; i++) {
        vec2 g = mg + vec2(float(i), float(j));
        vec2 o = 0.14 + 0.72 * hash2(n + g);
        vec2 r = g + o - f;
        if (dot(mr - r, mr - r) > 0.0001) {
          float dist = dot(0.5 * (mr + r), normalize(r - mr));
          if (dist < md) {
            md = dist;
            borderDir = normalize(r - mr);
          }
        }
      }
    }
    return vec3(md, borderDir);
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    vec2 uv = vUv;
    vec2 p = (uv - 0.5) * vec2(aspect, 1.0);

    // Subtle organic warp so ceramic shards look hand-broken, never geometric polygons
    float w1 = noise(p * 3.4 + vec2(2.1, -1.3));
    float w2 = noise(p * 7.8 + vec2(-4.2, 5.1));
    vec2 wp = p * 2.15 + vec2(w1 - 0.5, w2 - 0.5) * 0.28;

    vec3 vMain = voronoiEdge(wp);
    vec3 vFine = voronoiEdge(wp * 2.1 + vec2(5.4, -3.2));

    // Varying organic seam thickness (slightly wider at shard junctions, razor-fine elsewhere)
    float seamW = 0.022 + 0.014 * w2;
    float crackMain = 1.0 - smoothstep(0.0, seamW, vMain.x);
    // Secondary hairline fissures appear mostly near main cracks
    float crackSub = (1.0 - smoothstep(0.0, 0.015, vFine.x)) * smoothstep(0.32, 0.05, vMain.x) * 0.72;
    float crack = clamp(max(crackMain, crackSub), 0.0, 1.0);

    // Subtle hand-burnished ceramic glaze surface (Urushi Obsidian <-> Raku Ivory)
    float ceramicTex = (noise(p * 26.0) - 0.5) * 0.025 + (hash1(floor(gl_FragCoord.xy)) - 0.5) * 0.015;
    float glazeSheen = exp(-length(p - vec2(-0.35 + uTilt.x * 0.55, 0.28 - uTilt.y * 0.35)) * 1.65);

    vec3 urushiBase = vec3(0.028, 0.027, 0.031) + vec3(0.045, 0.042, 0.048) * glazeSheen + ceramicTex * 0.6;
    vec3 rakuBase   = vec3(0.928, 0.914, 0.884) + vec3(0.048, 0.045, 0.038) * glazeSheen + ceramicTex;
    vec3 col = mix(urushiBase, rakuBase, uPorcelain);

    // Subtle shard edge bevel catch-light right beside every fracture
    float bevel = smoothstep(seamW * 2.6, seamW * 0.85, vMain.x) * (1.0 - crackMain);
    vec2 light2 = normalize(vec2(-0.55 + uTilt.x * 0.7, 0.75 - uTilt.y * 0.4));
    float bevelLit = dot(vMain.yz, light2);
    col += vec3(1.0, 0.96, 0.90) * max(0.0, bevelLit) * bevel * mix(0.09, 0.14, uPorcelain);
    col -= vec3(0.18) * max(0.0, -bevelLit) * bevel * mix(0.25, 0.45, uPorcelain);

    // ---- Battery-Driven 24K Molten Gold Fill Level (rises smoothly from bottom -> top!) ----
    float organicLevel = uv.y + (w1 - 0.5) * 0.14;
    float goldFillMask = smoothstep(uBat + 0.04, uBat - 0.05, organicLevel);

    // Unfilled fracture: dark quiet recessed stoneware seam
    vec3 emptySeam = mix(vec3(0.006, 0.006, 0.008), vec3(0.66, 0.63, 0.58), uPorcelain);
    col = mix(col, emptySeam, crack * (1.0 - goldFillMask) * 0.85);

    // Filled fracture: gleaming hammered 24K molten gold with anisotropic tilt glint!
    float specShift = dot(vMain.yz, light2) * 0.5 + 0.5;
    float leafSparkle = pow(clamp(specShift + 0.25 * sin(p.x * 9.0 + p.y * 7.0 + uTilt.x * 4.0), 0.0, 1.0), 3.0);
    // Flowing liquid-gold thermal energy travelling upward while charging
    float flowWave = 0.0;
    if (uCharging > 0.5) {
      float flowSpeed = 0.48 + uWatts * 0.65;
      flowWave = pow(0.5 + 0.5 * sin(uv.y * 12.0 - uTime * flowSpeed * 4.0 + w1 * 5.0), 3.5);
    }
    float musicGlow = uPlaying * (uBass * 0.45 + uEnergy * 0.25);

    vec3 goldDeep = vec3(0.68, 0.46, 0.14);
    vec3 goldMid  = vec3(0.96, 0.76, 0.34);
    vec3 goldHot  = vec3(1.00, 0.95, 0.76);
    vec3 goldCol  = mix(goldDeep, goldMid, 0.45 + 0.55 * w2);
    goldCol = mix(goldCol, goldHot, clamp(leafSparkle * 0.65 + flowWave * 0.45 + musicGlow * 0.35, 0.0, 1.0));

    // Low-battery ember shift (<20%)
    if (uBat < 0.20) {
      goldCol = mix(vec3(0.95, 0.30, 0.16), vec3(1.0, 0.66, 0.38), leafSparkle);
    }

    // Soft warm golden radiance bleeding gently from filled veins onto ceramic
    float veinHalo = exp(-vMain.x * 26.0) * goldFillMask;
    col += goldMid * veinHalo * (mix(0.24, 0.09, uPorcelain) + flowWave * 0.14 + musicGlow * 0.12);
    col = mix(col, goldCol, crack * goldFillMask);

    // Gentle museum vignette
    float vig = 1.0 - dot((uv - 0.5) * vec2(0.85, 1.05), (uv - 0.5) * vec2(0.85, 1.05)) * mix(0.42, 0.16, uPorcelain);
    col *= clamp(vig, 0.62, 1.0);
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
  }`;

  AT.register({
    id: 'kintsugi',
    name: 'KINTSUGI',
    zh: '金继瓷裂',
    tag: 'URUSHI CERAMIC & 24K GOLD · WEBGL2',
    desc: '源自日本传统金继工艺：手工黑漆陶与乐烧白瓷之上蔓延自然裂纹，随着手机电量充盈，24K 液态流金自下而上逐脉填满瓷裂，充电时金脉暖光缓缓流动并随倾角折射金属光泽。',
    hint: '轻触瓷面切换「黑漆乌金 / 乐烧白瓷」· 拖动电量滑块观看 24K 流金逐脉治愈瓷裂',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#08080a;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;inset:0;pointer-events:none;
        font-family:"Inter","SF Pro Display",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div class="kin-time" style="
          position:absolute;left:50%;top:45%;transform:translate(-50%,-50%);
          font-family:'Playfair Display','Didot','Bodoni MT','Georgia',serif;
          font-size:50cqh;font-weight:400;letter-spacing:-0.025em;line-height:1;
          font-variant-numeric:tabular-nums;white-space:nowrap;
        "></div>

        <div class="kin-meta" style="
          position:absolute;left:5.4%;bottom:8.6%;
          display:flex;align-items:center;gap:1.5cqw;
          font-size:3.1cqh;font-weight:400;letter-spacing:0.18em;
          font-variant-numeric:tabular-nums;
          text-shadow:0 1px 12px rgba(0,0,0,0.9);
        ">
          <span class="kin-date"></span>
          <span style="opacity:0.38">·</span>
          <span class="kin-bat" style="display:inline-flex;align-items:center;gap:0.45cqw;"></span>
        </div>

        <div class="kin-music" style="
          position:absolute;right:5.4%;bottom:7.8%;
          display:flex;align-items:center;gap:1.8cqw;
          pointer-events:auto;
          text-shadow:0 1px 12px rgba(0,0,0,0.9);
        ">
          <div style="text-align:right;line-height:1.22;">
            <div class="kin-title" style="font-size:3.4cqh;font-weight:500;"></div>
            <div class="kin-artist" style="font-size:2.6cqh;font-weight:300;opacity:0.55;"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.6cqw;">
            <button data-act="prev" class="kin-btn" style="background:none;border:none;width:5.2cqh;height:5.2cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.62">${AT.ICONS.prev}</button>
            <button data-act="play" class="kin-btn kin-play" style="border:none;width:6.8cqh;height:6.8cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.pause}</button>
            <button data-act="next" class="kin-btn" style="background:none;border:none;width:5.2cqh;height:5.2cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.62">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elTime = ui.querySelector('.kin-time');
      const elDate = ui.querySelector('.kin-date');
      const elBat = ui.querySelector('.kin-bat');
      const elTitle = ui.querySelector('.kin-title');
      const elArtist = ui.querySelector('.kin-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.kin-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let porcelain = !!ctx.store.porcelain;
      let porcBlend = porcelain ? 1 : 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          porcelain = !porcelain;
          ctx.store.porcelain = porcelain;
        });
      }

      const gl = canvas.getContext('webgl2', { antialias: true, alpha: false, powerPreference: 'high-performance' });
      let prog = null, quad = null, uni = {};

      if (gl) {
        prog = AT.createGLProgram(gl, AT.FULLSCREEN_VERT, FRAG);
        quad = AT.createQuadVAO(gl, prog);
        ['uRes', 'uTime', 'uPorcelain', 'uBat', 'uCharging', 'uWatts', 'uEnergy', 'uBass', 'uPlaying', 'uTilt']
          .forEach((n) => { uni[n] = gl.getUniformLocation(prog, n); });
      }

      let smoothPlay = 1;
      let lastPlay = null;
      let lastTitle = '';

      return {
        tick(s) {
          const rect = canvas.getBoundingClientRect();
          const scale = Math.min(ctx.dpr, 1.5);
          const cw = Math.max(2, Math.round(rect.width * scale));
          const ch = Math.max(2, Math.round(rect.height * scale));
          if (canvas.width !== cw || canvas.height !== ch) {
            canvas.width = cw;
            canvas.height = ch;
          }

          porcBlend = AT.lerp(porcBlend, porcelain ? 1 : 0, 1 - Math.exp(-s.dt * 7));
          smoothPlay = AT.lerp(smoothPlay, s.music ? 1 : 0, 1 - Math.exp(-s.dt * 5));

          if (gl && prog) {
            gl.viewport(0, 0, cw, ch);
            gl.useProgram(prog);
            gl.bindVertexArray(quad.vao);
            gl.uniform2f(uni.uRes, cw, ch);
            gl.uniform1f(uni.uTime, s.t);
            gl.uniform1f(uni.uPorcelain, porcBlend);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform1f(uni.uPlaying, smoothPlay);
            gl.uniform2f(uni.uTilt, s.tiltX, s.tiltY);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          const v = Math.round(AT.lerp(248, 22, porcBlend));
          const ink = `rgb(${v},${v - Math.round(AT.lerp(4, 2, porcBlend))},${v - Math.round(AT.lerp(12, 4, porcBlend))})`;
          ui.style.color = ink;
          elTime.style.textShadow = porcBlend < 0.5
            ? '0 8px 32px rgba(0,0,0,0.85), 0 0 18px rgba(0,0,0,0.65)'
            : '0 4px 18px rgba(240,236,226,0.75)';
          btns.forEach((b) => { b.style.color = ink; });
          btnPlay.style.background = porcBlend > 0.5 ? 'rgba(0,0,0,0.08)' : 'rgba(255,255,255,0.10)';

          elTime.textContent = `${s.hh}:${s.mm}`;
          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const bolt = s.charging
            ? `<span style="width:2.5cqh;height:2.5cqh;display:inline-flex;color:#EAB64D">${AT.ICONS.bolt}</span>`
            : '';
          elBat.innerHTML = `${bolt}${s.batPct}%`;

          if (lastTitle !== s.track.title) {
            lastTitle = s.track.title;
            elTitle.textContent = s.track.title;
            elArtist.textContent = s.track.artist;
          }
          if (lastPlay !== s.music) {
            lastPlay = s.music;
            btnPlay.innerHTML = s.music ? AT.ICONS.pause : AT.ICONS.play;
          }
        },
        unmount() {
          if (gl) { try { gl.getExtension('WEBGL_lose_context')?.loseContext(); } catch (e) {} }
        },
      };
    },
  });
})();
