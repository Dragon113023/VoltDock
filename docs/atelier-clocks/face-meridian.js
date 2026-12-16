/* FACE 07 · MERIDIAN — Real-Time Optical Pool Caustics & Interactive Ripple Refraction
 * Monumental ceramic numerals submerged beneath crystal-clear architectural water.
 * Dual-octave interference caustics shimmer across the submerged digits, while tapping
 * anywhere drops a real physical stone ripple that refracts the clock as it expands.
 * Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  const FRAG = `#version 300 es
  precision highp float;
  in vec2 vUv;
  out vec4 fragColor;

  uniform sampler2D uTypoTex;
  uniform vec2 uRes;
  uniform float uTime;
  uniform float uNightPool;  // 0.0 = Sunlit Aegean Azure, 1.0 = Midnight Kyoto Obsidian Pool
  uniform float uBat;
  uniform float uCharging;
  uniform float uWatts;
  uniform float uEnergy;
  uniform float uBass;
  uniform float uPlaying;
  uniform vec2 uTilt;
  // Up to 4 interactive tap ripples: xy = center in aspect space, z = startTime, w = strength
  uniform vec4 uRipples[4];

  vec4 sampleTypo(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return vec4(0.0);
    return texture(uTypoTex, vec2(uv.x, 1.0 - uv.y));
  }

  // Analytical multi-wave water surface height for smooth organic pool motion
  float waveHeight(vec2 p, float t) {
    float h = 0.0;
    h += sin(dot(p, vec2(4.6, 2.3)) + t * 1.35) * 0.28;
    h += sin(dot(p, vec2(-3.2, 5.1)) - t * 1.15) * 0.24;
    h += sin(dot(p, vec2(6.8, -4.4)) + t * 1.85) * 0.14;
    h += cos(dot(p, vec2(-7.5, -3.1)) + t * 1.55) * 0.11;
    h += sin(dot(p, vec2(2.1, -8.2)) - t * 1.40) * 0.09;

    // Gentle acoustic bass rings radiating from lower-right sound origin
    if (uPlaying > 0.02) {
      float ad = length(p - vec2(0.75, -0.34));
      h += sin(ad * 26.0 - t * 6.5) * exp(-ad * 1.75) * (0.14 + uBass * 0.42) * uPlaying;
    }

    // Interactive stone-drop ripples
    for (int i = 0; i < 4; i++) {
      vec4 rip = uRipples[i];
      if (rip.w > 0.001) {
        float age = t - rip.z;
        if (age > 0.0 && age < 4.5) {
          float d = length(p - rip.xy);
          float radius = age * 0.72;
          float band = exp(-pow((d - radius) * 7.5, 2.0));
          float decay = exp(-age * 0.95) * rip.w;
          h += sin((d - radius) * 34.0) * band * decay * 0.85;
        }
      }
    }
    return h;
  }

  // Crisp luminous sunlight caustic web (interference convergence of refracted rays)
  float causticPattern(vec2 p, float t) {
    vec2 uv = p * 2.55;
    float c = 0.0;
    vec2 i = uv;
    float inten = 0.042;
    for (int n = 0; n < 4; n++) {
      float fn = float(n + 1);
      float tn = t * (0.45 - 0.16 / fn);
      i = uv + vec2(
        cos(tn - i.x) + sin(tn + i.y),
        sin(tn - i.y) + cos(tn + i.x)
      );
      c += 1.0 / max(0.08, length(vec2(
        uv.x / (sin(i.x + tn) / inten),
        uv.y / (cos(i.y + tn) / inten)
      )));
    }
    c /= 4.0;
    c = 1.16 - pow(c, 1.42);
    return clamp(pow(abs(c), 11.5), 0.0, 1.35);
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    vec2 uv = vUv;
    vec2 p = (uv - 0.5) * vec2(aspect, 1.0);

    // Compute analytical surface normal via finite differences
    float e = 0.008;
    float hC = waveHeight(p, uTime);
    float hX = waveHeight(p + vec2(e, 0.0), uTime);
    float hY = waveHeight(p + vec2(0.0, e), uTime);
    vec2 grad = vec2(hX - hC, hY - hC) / e;
    vec3 N = normalize(vec3(-grad.x * 0.14, -grad.y * 0.14, 1.0));

    // Subtle refraction offset for submerged ceramic typography & floor
    vec2 refrUv = uv + grad * vec2(0.0046 / aspect, 0.0046);
    // Slight chromatic dispersion along sharp ripple crests
    vec2 disp = grad * vec2(0.0014 / aspect, 0.0014);

    // Pool bed architectural gradient (Deep Santorini Cerulean Azure <-> Midnight Kyoto Obsidian)
    vec3 bedDay = mix(vec3(0.012, 0.145, 0.255), vec3(0.028, 0.295, 0.405), clamp(uv.y * 0.78 + uv.x * 0.30, 0.0, 1.0));
    vec3 bedNight = mix(vec3(0.006, 0.018, 0.038), vec3(0.018, 0.062, 0.112), clamp(uv.y * 0.8 + uv.x * 0.35, 0.0, 1.0));
    vec3 col = mix(bedDay, bedNight, uNightPool);

    // Submerged architectural floor tiles (ultra-quiet architectural joint lines)
    vec2 tileUv = (refrUv - 0.5) * vec2(aspect, 1.0) * 3.2;
    vec2 tileF = abs(fract(tileUv) - 0.5);
    float grout = smoothstep(0.494, 0.499, max(tileF.x, tileF.y));
    col = mix(col, col * 0.82, grout * 0.45);

    // Dual-layer sunlit caustic web projected onto pool floor
    vec2 cPos = p + uTilt * 0.12 + grad * 0.035;
    float c1 = causticPattern(cPos, uTime * 0.72);
    float c2 = causticPattern(cPos * 1.18 + vec2(1.7, -0.9), -uTime * 0.54 + 4.2);
    float caustics = clamp(c1 * 0.72 + c2 * 0.44, 0.0, 1.25);

    // Extra caustic brightening along active stone ripple rings
    float rippleGlow = clamp(length(grad) * 0.14, 0.0, 0.55);

    vec3 causticDayCol = vec3(0.56, 0.90, 0.98);
    vec3 causticNightCol = vec3(0.36, 0.74, 0.98);
    vec3 cCol = mix(causticDayCol, causticNightCol, uNightPool);
    col += cCol * (caustics * mix(0.34, 0.24, uNightPool) + rippleGlow * 0.14);

    // ---- Submerged Monumental Ceramic Numerals ----
    // Soft submerged depth shadow beneath digits on pool floor
    vec4 shT = sampleTypo(refrUv + vec2(-0.010, 0.015) + uTilt * 0.006);
    col = mix(col, col * mix(0.42, 0.32, uNightPool), shT.a * 0.82);

    // Refracted RGB-subtle submerged porcelain numerals
    float tR = sampleTypo(refrUv - disp).a;
    float tG = sampleTypo(refrUv).a;
    float tB = sampleTypo(refrUv + disp).a;
    vec3 digitTint = mix(vec3(0.95, 0.98, 1.00), vec3(0.86, 0.94, 1.00), uNightPool);
    // Caustic sunlight nets dance right across the submerged ceramic letters!
    vec3 litDigit = digitTint * (0.88 + caustics * mix(0.24, 0.24, uNightPool)) + cCol * rippleGlow * 0.18;
    vec3 refrDigit = vec3(tR, tG, tB) * litDigit;
    float digitAlpha = max(tG, max(tR, tB) * 0.65);
    col = mix(col, refrDigit, clamp(digitAlpha, 0.0, 1.0));

    // ---- Water Surface Specular Glints & Overhead Sun/Moon Reflection ----
    vec3 V = vec3(0.0, 0.0, 1.0);
    vec3 L = normalize(vec3(-0.35 + uTilt.x * 0.5, 0.52 - uTilt.y * 0.4, 0.85));
    vec3 H = normalize(L + V);
    float spec = pow(max(0.0, dot(N, H)), 92.0);
    col += mix(vec3(0.92, 0.98, 1.0), vec3(0.70, 0.86, 1.0), uNightPool) * spec * mix(0.32, 0.26, uNightPool);

    // ---- Subtle Submerged Waterline Battery Filament ----
    float barY = 0.108;
    float barL = 0.055, barR = 0.36;
    float barT = clamp((uv.x - barL) / (barR - barL), 0.0, 1.0);
    float inBar = step(barL, uv.x) * step(uv.x, barR);
    float dy = abs(uv.y - barY);
    float rail = smoothstep(0.0030, 0.0008, dy) * inBar;
    float fill = smoothstep(uBat + 0.004, uBat - 0.004, barT) * inBar;
    float shimmer = uCharging > 0.5 ? exp(-abs(barT - fract(uTime * (0.4 + uWatts * 0.5)) * uBat) * 16.0) * fill : 0.0;
    vec3 batCol = uBat < 0.2 ? vec3(1.0, 0.38, 0.30) : vec3(0.84, 0.97, 1.0);
    col = mix(col, vec3(1.0), rail * 0.14);
    col = mix(col, batCol, smoothstep(0.0038, 0.0008, dy) * fill * 0.88);
    col += vec3(1.0) * shimmer * exp(-dy * 80.0) * 0.7;

    // Gentle optical edge vignette + soft filmic roll-off so sunlit water never clips
    float vig = 1.0 - dot((uv - 0.5) * vec2(0.85, 1.05), (uv - 0.5) * vec2(0.85, 1.05)) * 0.38;
    col *= clamp(vig, 0.62, 1.0);
    col = col / (1.0 + col * 0.22);
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
  }`;

  AT.register({
    id: 'meridian',
    name: 'MERIDIAN',
    zh: '水光焦散',
    tag: 'OPTICAL POOL CAUSTICS · WEBGL2',
    desc: '巨型瓷白时间沉静潜于清澈水池之下，实时双层光学焦散光网随水流波纹在数字表面游曳；音乐律动激发细腻声波水纹，任意点击水面即可投石荡起真实折射涟漪。',
    hint: '轻点水面任意位置荡起物理折射波纹 · 双击切换「爱琴海日光池 / 京都月夜墨池」',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#042a40;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;inset:0;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
        color:rgba(242,250,255,0.92);
      `;
      ui.innerHTML = `
        <div style="
          position:absolute;left:5.5%;bottom:13.4%;
          display:flex;align-items:center;gap:1.5cqw;
          font-size:3.0cqh;font-weight:400;letter-spacing:0.15em;
          color:rgba(235,248,255,0.72);font-variant-numeric:tabular-nums;
          text-shadow:0 1px 10px rgba(0,22,40,0.45);
        ">
          <span class="mer-date"></span>
          <span style="opacity:0.4">·</span>
          <span class="mer-bat" style="display:inline-flex;align-items:center;gap:0.45cqw;color:rgba(255,255,255,0.92)"></span>
        </div>

        <div style="
          position:absolute;right:5.2%;bottom:8.0%;
          display:flex;align-items:center;gap:1.9cqw;
          pointer-events:auto;
          text-shadow:0 1px 10px rgba(0,22,40,0.45);
        ">
          <div style="text-align:right;line-height:1.22;">
            <div class="mer-title" style="font-size:3.5cqh;font-weight:500;color:rgba(255,255,255,0.92)"></div>
            <div class="mer-artist" style="font-size:2.6cqh;font-weight:300;color:rgba(230,245,255,0.62)"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.65cqw;">
            <button data-act="prev" style="background:none;border:none;color:rgba(255,255,255,0.68);width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.prev}</button>
            <button data-act="play" style="background:rgba(255,255,255,0.14);border:1px solid rgba(255,255,255,0.22);color:#fff;width:6.8cqh;height:6.8cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;backdrop-filter:blur(8px)">${AT.ICONS.pause}</button>
            <button data-act="next" style="background:none;border:none;color:rgba(255,255,255,0.68);width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.mer-date');
      const elBat = ui.querySelector('.mer-bat');
      const elTitle = ui.querySelector('.mer-title');
      const elArtist = ui.querySelector('.mer-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let nightPool = !!ctx.store.nightPool;
      let nightBlend = nightPool ? 1 : 0;
      const ripples = new Float32Array(16); // 4 vec4s
      let ripIdx = 0;
      let lastTapMs = 0;

      function addRipple(nx, ny, strength, nowSec) {
        const rect = canvas.getBoundingClientRect();
        const aspect = rect.width / Math.max(1, rect.height);
        const ax = (nx - 0.5) * aspect;
        const ay = (0.5 - ny);
        const off = (ripIdx % 4) * 4;
        ripples[off] = ax;
        ripples[off + 1] = ay;
        ripples[off + 2] = nowSec;
        ripples[off + 3] = strength;
        ripIdx++;
      }

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('pointerdown', (e) => {
          const r = canvas.getBoundingClientRect();
          const nx = (e.clientX - r.left) / Math.max(1, r.width);
          const ny = (e.clientY - r.top) / Math.max(1, r.height);
          addRipple(nx, ny, 1.0, performance.now() / 1000);
          const now = performance.now();
          if (now - lastTapMs < 320) {
            nightPool = !nightPool;
            ctx.store.nightPool = nightPool;
          }
          lastTapMs = now;
        });
      }

      // High-DPI submerged numeral texture
      const typoCanvas = document.createElement('canvas');
      typoCanvas.width = 1600;
      typoCanvas.height = 720;
      const tctx = typoCanvas.getContext('2d');
      let lastKey = '';

      function renderTypo(s) {
        const colonOn = Math.round((0.45 + 0.55 * (0.5 + 0.5 * Math.cos(s.secF * Math.PI * 2))) * 14);
        const key = `${s.hh}:${s.mm}:${colonOn}`;
        if (key === lastKey) return false;
        lastKey = key;

        const W = typoCanvas.width, H = typoCanvas.height;
        tctx.clearRect(0, 0, W, H);
        const fs = Math.round(H * 0.62);
        tctx.font = `600 ${fs}px "Inter","SF Pro Display","Helvetica Neue",sans-serif`;
        tctx.textAlign = 'center';
        tctx.textBaseline = 'middle';
        tctx.fillStyle = '#FFFFFF';

        const cy = H * 0.44;
        const gap = fs * 0.295;
        tctx.fillText(s.hh[0], W * 0.305 - gap, cy);
        tctx.fillText(s.hh[1], W * 0.305 + gap, cy);
        tctx.fillText(s.mm[0], W * 0.695 - gap, cy);
        tctx.fillText(s.mm[1], W * 0.695 + gap, cy);

        tctx.save();
        tctx.globalAlpha = 0.42 + (colonOn / 14) * 0.58;
        const r = fs * 0.044;
        tctx.beginPath();
        tctx.arc(W * 0.50, cy - fs * 0.145, r, 0, Math.PI * 2);
        tctx.arc(W * 0.50, cy + fs * 0.145, r, 0, Math.PI * 2);
        tctx.fill();
        tctx.restore();
        return true;
      }

      const gl = canvas.getContext('webgl2', { antialias: true, alpha: false, powerPreference: 'high-performance' });
      let prog = null, quad = null, tex = null, uni = {};

      if (gl) {
        prog = AT.createGLProgram(gl, AT.FULLSCREEN_VERT, FRAG);
        quad = AT.createQuadVAO(gl, prog);
        tex = gl.createTexture();
        gl.bindTexture(gl.TEXTURE_2D, tex);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
        ['uTypoTex', 'uRes', 'uTime', 'uNightPool', 'uBat', 'uCharging', 'uWatts', 'uEnergy', 'uBass', 'uPlaying', 'uTilt', 'uRipples']
          .forEach((n) => { uni[n] = gl.getUniformLocation(prog, n); });
      }

      let smoothPlay = 1;
      let lastPlay = null;
      let lastTitle = '';
      // Seed one gentle natural droplet ripple shortly after mount
      let seeded = false;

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

          if (!seeded && rect.width > 10) {
            seeded = true;
            addRipple(0.36, 0.44, 0.7, s.t - 0.5);
          }

          nightBlend = AT.lerp(nightBlend, nightPool ? 1 : 0, 1 - Math.exp(-s.dt * 6.5));
          smoothPlay = AT.lerp(smoothPlay, s.music ? 1 : 0, 1 - Math.exp(-s.dt * 5.0));

          if (gl && prog) {
            if (renderTypo(s)) {
              gl.bindTexture(gl.TEXTURE_2D, tex);
              gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, typoCanvas);
            }
            gl.viewport(0, 0, cw, ch);
            gl.useProgram(prog);
            gl.bindVertexArray(quad.vao);
            gl.activeTexture(gl.TEXTURE0);
            gl.bindTexture(gl.TEXTURE_2D, tex);
            gl.uniform1i(uni.uTypoTex, 0);
            gl.uniform2f(uni.uRes, cw, ch);
            gl.uniform1f(uni.uTime, s.t);
            gl.uniform1f(uni.uNightPool, nightBlend);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform1f(uni.uPlaying, smoothPlay);
            gl.uniform2f(uni.uTilt, s.tiltX, s.tiltY);
            gl.uniform4fv(uni.uRipples, ripples);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const bolt = s.charging
            ? `<span style="width:2.5cqh;height:2.5cqh;display:inline-flex;color:#A8F0FF">${AT.ICONS.bolt}</span>`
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
