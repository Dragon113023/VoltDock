/* FACE 14 · SILK — Real-Time 3D Billowing Acoustic Silk Drapery & Fabric Sheen BRDF
 * Overlapping flowing 3D satin folds with anisotropic grazing velvet/silk highlights,
 * undulating harmonically with live music frequencies and phone tilt.
 * Tap anywhere to cycle 3 couture silk dyes: Midnight Sapphire, Obsidian Champagne, Crimson Velvet.
 * Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  const FRAG = `#version 300 es
  precision highp float;
  in vec2 vUv;
  out vec4 fragColor;

  uniform vec2 uRes;
  uniform float uTime;
  uniform float uPalette;  // 0..2 smooth dye selector
  uniform float uBat;
  uniform float uCharging;
  uniform float uWatts;
  uniform float uEnergy;
  uniform float uBass;
  uniform float uPlaying;
  uniform vec2 uTilt;

  // Multi-fold 3D silk cloth elevation field
  float clothZ(vec2 p, float t, float foldOffset) {
    float waveSpd = 0.42 + uPlaying * 0.25;
    float amp = 1.0 + uPlaying * (uBass * 0.32 + uEnergy * 0.22);

    // Diagonal sculptural drapery folds (Issey Miyake fluid pleats)
    float u = p.x * 1.65 + p.y * 1.15 + foldOffset;
    float v = p.x * 0.65 - p.y * 1.45;

    float f1 = sin(u * 3.1 - t * waveSpd + sin(v * 1.8 + t * 0.35) * 1.35) * 0.52;
    float f2 = sin(u * 5.8 + v * 2.1 + t * waveSpd * 0.85) * 0.24;
    float f3 = cos(v * 3.6 - u * 1.9 - t * 0.48) * 0.18;
    float f4 = sin(u * 10.5 - v * 4.2 + t * 0.9) * (0.045 + uPlaying * uEnergy * 0.035);
    return (f1 + f2 + f3 + f4) * amp;
  }

  vec3 silkDye(float idx, out vec3 deepCol, out vec3 midCol, out vec3 sheenCol) {
    // 0: Midnight Sapphire Silk
    vec3 d0 = vec3(0.010, 0.016, 0.045), m0 = vec3(0.08, 0.20, 0.56), s0 = vec3(0.68, 0.84, 1.00);
    // 1: Obsidian Champagne Silk
    vec3 d1 = vec3(0.022, 0.018, 0.014), m1 = vec3(0.36, 0.27, 0.17), s1 = vec3(1.00, 0.91, 0.74);
    // 2: Crimson Velvet Silk
    vec3 d2 = vec3(0.032, 0.006, 0.012), m2 = vec3(0.46, 0.07, 0.14), s2 = vec3(1.00, 0.64, 0.62);

    float k1 = clamp(idx, 0.0, 1.0);
    float k2 = clamp(idx - 1.0, 0.0, 1.0);
    deepCol  = mix(mix(d0, d1, k1), d2, k2);
    midCol   = mix(mix(m0, m1, k1), m2, k2);
    sheenCol = mix(mix(s0, s1, k1), s2, k2);
    return sheenCol;
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    vec2 uv = vUv;
    vec2 p = (uv - 0.5) * vec2(aspect, 1.0);
    float t = uTime;

    vec3 deepCol, midCol, sheenCol;
    silkDye(uPalette, deepCol, midCol, sheenCol);

    // Subtle silk micro-weave normal ripple + analytical cloth surface normal
    vec2 dp = p + uTilt * vec2(0.08, 0.05);
    float e = 0.012;
    float zC = clothZ(dp, t, 0.0);
    float zX = clothZ(dp + vec2(e, 0.0), t, 0.0);
    float zY = clothZ(dp + vec2(0.0, e), t, 0.0);
    vec3 N = normalize(vec3(-(zX - zC) / e * 0.42, -(zY - zC) / e * 0.42, 1.0));

    // Fine anisotropic woven silk thread shimmer
    float weave = 0.96 + 0.04 * sin((p.x * 220.0 + p.y * 140.0) + zC * 8.0);

    vec3 V = normalize(vec3(-p.x * 0.25, -p.y * 0.25, 1.0));
    vec3 L1 = normalize(vec3(-0.55 + uTilt.x * 0.5, 0.65 - uTilt.y * 0.35, 0.72));
    vec3 L2 = normalize(vec3(0.70, -0.35, 0.62));

    float ndl1 = max(0.0, dot(N, L1));
    float ndl2 = max(0.0, dot(N, L2));
    float ndv  = clamp(dot(N, V), 0.0, 1.0);

    // True Charlie / Ashikhmin grazing silk sheen (brightest along curved fold ridges!)
    float grazing = pow(1.0 - ndv, 2.1);
    vec3 H1 = normalize(L1 + V);
    vec3 H2 = normalize(L2 + V);
    float spec1 = pow(max(0.0, dot(N, H1)), 18.0);
    float spec2 = pow(max(0.0, dot(N, H2)), 26.0);

    // Valley ambient occlusion deepens the troughs into pure OLED velvet
    float foldDepth = smoothstep(-0.78, 0.75, zC);
    vec3 col = mix(deepCol * 0.28, midCol, foldDepth * (0.28 + 0.72 * ndl1));
    col += midCol * ndl2 * 0.24 * foldDepth;
    col += sheenCol * (grazing * 0.62 + spec1 * 0.56 + spec2 * 0.26) * (0.35 + 0.65 * foldDepth);
    col *= weave;

    // Subtle secondary translucent sheer silk veil gliding gently across lower-right
    float zVeil = clothZ(dp * 1.25 + vec2(0.6, -0.3), t * 1.15, 2.3);
    float veilCrest = pow(clamp(zVeil * 0.65 + 0.45, 0.0, 1.0), 4.0);
    col += sheenCol * veilCrest * 0.14 * (0.5 + 0.5 * uPlaying);

    // Whisper-thin woven gold-silk battery filament along bottom-left
    float barY = 0.106;
    float barL = 0.055, barR = 0.36;
    float barT = clamp((uv.x - barL) / (barR - barL), 0.0, 1.0);
    float inBar = step(barL, uv.x) * step(uv.x, barR);
    float dy = abs(uv.y - barY);
    float rail = smoothstep(0.0028, 0.0008, dy) * inBar;
    float fill = smoothstep(uBat + 0.004, uBat - 0.004, barT) * inBar;
    float photon = uCharging > 0.5 ? exp(-abs(barT - fract(t * (0.4 + uWatts * 0.5)) * uBat) * 18.0) * fill : 0.0;
    vec3 batCol = uBat < 0.2 ? vec3(1.0, 0.32, 0.24) : mix(sheenCol, vec3(1.0, 0.94, 0.82), 0.55);
    col = mix(col, vec3(1.0), rail * 0.15);
    col = mix(col, batCol, smoothstep(0.0036, 0.0008, dy) * fill * 0.90);
    col += vec3(1.0) * photon * exp(-dy * 80.0) * 0.75;

    // Soft editorial vignette preserving deep OLED margins
    float vig = 1.0 - dot((uv - 0.5) * vec2(0.88, 1.08), (uv - 0.5) * vec2(0.88, 1.08)) * 0.46;
    col *= clamp(vig, 0.52, 1.0);
    col = col / (1.0 + col * 0.18);
    fragColor = vec4(col, 1.0);
  }`;

  AT.register({
    id: 'silk',
    name: 'SILK',
    zh: '流体丝绸',
    tag: '3D ACOUSTIC SILK DRAPERY · WEBGL2',
    desc: '实时 3D 丝绸褶皱波纹与各向异性织物光泽渲染：深邃褶谷沉入纯黑丝绒，曲面褶脊泛起珍珠般流动丝光，随音乐节拍如交响幕布般柔曼起伏。',
    hint: '轻触丝绸切换三套高定色织「午夜蓝宝石 / 曜石香槟金 / 绯红丝绒」',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#040610;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;inset:0;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
        color:rgba(252,251,248,0.96);
      `;
      ui.innerHTML = `
        <div class="sk-time" style="
          position:absolute;left:50%;top:43.5%;transform:translate(-50%,-50%);
          font-size:43cqh;font-weight:200;letter-spacing:-0.045em;line-height:1;
          font-variant-numeric:tabular-nums;white-space:nowrap;
          text-shadow:0 8px 36px rgba(0,0,0,0.45);
        "></div>

        <div style="
          position:absolute;left:5.5%;bottom:13.2%;
          display:flex;align-items:center;gap:1.5cqw;
          font-size:3.0cqh;font-weight:400;letter-spacing:0.16em;
          color:rgba(255,255,255,0.68);font-variant-numeric:tabular-nums;
          text-shadow:0 1px 10px rgba(0,0,0,0.55);
        ">
          <span class="sk-date"></span>
          <span style="opacity:0.4">·</span>
          <span class="sk-bat" style="display:inline-flex;align-items:center;gap:0.45cqw;color:rgba(255,255,255,0.92)"></span>
        </div>

        <div style="
          position:absolute;right:5.2%;bottom:7.8%;
          display:flex;align-items:center;gap:1.9cqw;
          pointer-events:auto;
          text-shadow:0 1px 12px rgba(0,0,0,0.65);
        ">
          <div style="text-align:right;line-height:1.22;">
            <div class="sk-title" style="font-size:3.5cqh;font-weight:500;color:rgba(255,255,255,0.94)"></div>
            <div class="sk-artist" style="font-size:2.6cqh;font-weight:300;color:rgba(255,255,255,0.58)"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.65cqw;">
            <button data-act="prev" style="background:none;border:none;color:rgba(255,255,255,0.68);width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.prev}</button>
            <button data-act="play" style="background:rgba(255,255,255,0.14);border:1px solid rgba(255,255,255,0.22);color:#fff;width:6.8cqh;height:6.8cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;backdrop-filter:blur(8px)">${AT.ICONS.pause}</button>
            <button data-act="next" style="background:none;border:none;color:rgba(255,255,255,0.68);width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elTime = ui.querySelector('.sk-time');
      const elDate = ui.querySelector('.sk-date');
      const elBat = ui.querySelector('.sk-bat');
      const elTitle = ui.querySelector('.sk-title');
      const elArtist = ui.querySelector('.sk-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      // Default palette = 1 (Obsidian Champagne) or 0 (Midnight Sapphire) — Sapphire looks super vivid next to Kintsugi gold!
      let palTarget = ctx.store.palTarget != null ? ctx.store.palTarget : 0;
      let palCur = palTarget;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          palTarget = (palTarget + 1) % 3;
          ctx.store.palTarget = palTarget;
        });
      }

      const gl = canvas.getContext('webgl2', { antialias: true, alpha: false, powerPreference: 'high-performance' });
      let prog = null, quad = null, uni = {};

      if (gl) {
        prog = AT.createGLProgram(gl, AT.FULLSCREEN_VERT, FRAG);
        quad = AT.createQuadVAO(gl, prog);
        ['uRes', 'uTime', 'uPalette', 'uBat', 'uCharging', 'uWatts', 'uEnergy', 'uBass', 'uPlaying', 'uTilt']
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

          palCur = AT.lerp(palCur, palTarget, 1 - Math.exp(-s.dt * 5.5));
          smoothPlay = AT.lerp(smoothPlay, s.music ? 1 : 0, 1 - Math.exp(-s.dt * 5.0));

          if (gl && prog) {
            gl.viewport(0, 0, cw, ch);
            gl.useProgram(prog);
            gl.bindVertexArray(quad.vao);
            gl.uniform2f(uni.uRes, cw, ch);
            gl.uniform1f(uni.uTime, s.t);
            gl.uniform1f(uni.uPalette, palCur);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform1f(uni.uPlaying, smoothPlay);
            gl.uniform2f(uni.uTilt, s.tiltX, s.tiltY);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          elTime.textContent = `${s.hh}:${s.mm}`;
          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const bolt = s.charging
            ? `<span style="width:2.5cqh;height:2.5cqh;display:inline-flex;color:#FFE2A8">${AT.ICONS.bolt}</span>`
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
