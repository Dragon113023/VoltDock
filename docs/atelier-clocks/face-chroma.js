/* FACE 09 · CHROMA — Floating Dichroic Architectural Glass & Thin-Film Spectral Interference
 * Three overlapping translucent dichroic glass planes drift and tilt across monumental
 * typography, shifting color via real thin-film interference physics and music resonance.
 * Tap anywhere to switch between OLED Void and Pure Gallery White. Zero meaningless text.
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
  uniform float uLight;    // 0.0 = OLED Void, 1.0 = Gallery Pure White
  uniform float uBat;
  uniform float uCharging;
  uniform float uWatts;
  uniform float uEnergy;
  uniform float uBass;
  uniform float uPlaying;
  uniform vec2 uTilt;

  float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
  }

  mat2 rot(float a) {
    float c = cos(a), s = sin(a);
    return mat2(c, -s, s, c);
  }

  // Real optical thin-film spectral interference ramp
  vec3 thinFilm(float phase) {
    return 0.54 + 0.46 * cos(phase + vec3(0.0, 2.09439, 4.18879));
  }

  vec4 sampleTypo(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return vec4(0.0);
    return texture(uTypoTex, vec2(uv.x, 1.0 - uv.y));
  }

  void evalPane(vec2 p, vec2 center, vec2 halfSz, float angle, float rad,
                out float mask, out float rim, out vec2 localN) {
    vec2 q = rot(angle) * (p - center);
    float d = sdRoundBox(q, halfSz, rad);
    mask = 1.0 - smoothstep(-0.005, 0.005, d);
    rim = smoothstep(-0.022, -0.002, d) * mask;
    localN = clamp(q / halfSz, -1.0, 1.0);
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    vec2 uv = vUv;
    vec2 p = (uv - 0.5) * vec2(aspect, 1.0);
    float t = uTime;

    // Background: True OLED Void <-> Pure Matte Gallery White
    vec3 bgDark = vec3(0.012, 0.013, 0.018);
    vec3 bgLight = vec3(0.958, 0.954, 0.942);
    vec3 col = mix(bgDark, bgLight, uLight);

    // 3 Sculptural Floating Dichroic Glass Planes (orbiting calmly, breathing with music)
    float musicLift = uPlaying * (uBass * 0.045 + uEnergy * 0.03);
    vec2 c1 = vec2(-0.46 + sin(t * 0.28) * 0.09 + uTilt.x * 0.08,  0.05 + cos(t * 0.22) * 0.05 + uTilt.y * 0.05);
    vec2 c2 = vec2( 0.02 + cos(t * 0.23) * 0.11 - uTilt.x * 0.05,  0.09 + sin(t * 0.31) * 0.06 - uTilt.y * 0.04);
    vec2 c3 = vec2( 0.48 + sin(t * 0.25 + 1.8) * 0.09 + uTilt.x * 0.09, 0.02 + cos(t * 0.27 + 0.9) * 0.05);

    float m1, r1, m2, r2, m3, r3;
    vec2 n1, n2, n3;
    evalPane(p, c1, vec2(0.32, 0.31 + musicLift), -0.18 + sin(t * 0.21) * 0.06 + uTilt.x * 0.07, 0.055, m1, r1, n1);
    evalPane(p, c2, vec2(0.34, 0.33 + musicLift * 0.8),  0.11 + cos(t * 0.19) * 0.05 - uTilt.x * 0.05, 0.058, m2, r2, n2);
    evalPane(p, c3, vec2(0.31, 0.30 + musicLift), -0.14 + sin(t * 0.24 + 2.0) * 0.06 + uTilt.x * 0.06, 0.052, m3, r3, n3);

    // Soft transmitted dichroic caustic shadows cast onto the gallery wall behind planes
    float sh1 = exp(-length((p - c1 - vec2(0.03, -0.05)) * vec2(1.4, 1.5)) * 2.4);
    float sh2 = exp(-length((p - c2 - vec2(0.02, -0.05)) * vec2(1.3, 1.4)) * 2.3);
    float sh3 = exp(-length((p - c3 - vec2(0.03, -0.05)) * vec2(1.4, 1.5)) * 2.4);

    vec3 dCol1 = thinFilm(0.9 + n1.x * 1.45 + n1.y * 0.85 + t * 0.22 + uTilt.x * 1.4);
    vec3 dCol2 = thinFilm(2.8 + n2.x * 1.35 - n2.y * 0.95 - t * 0.18 + uTilt.x * 1.6);
    vec3 dCol3 = thinFilm(4.7 - n3.x * 1.40 + n3.y * 0.90 + t * 0.20 - uTilt.x * 1.3);

    if (uLight < 0.5) {
      col += (dCol1 * sh1 + dCol2 * sh2 + dCol3 * sh3) * 0.16 * (1.0 - uLight * 2.0);
    } else {
      // Soft tinted architectural prism wash on gallery white wall!
      vec3 wash = (1.0 - dCol1) * sh1 + (1.0 - dCol2) * sh2 + (1.0 - dCol3) * sh3;
      col -= wash * 0.095 * ((uLight - 0.5) * 2.0);
    }

    // ---- Rear Dichroic Pane (#1) behind Typography ----
    vec3 paneTint1 = mix(dCol1 * 0.42, mix(vec3(1.0), dCol1, 0.36), uLight);
    float spec1 = exp(-pow((n1.x + n1.y * 0.45 - 0.25) / 0.22, 2.0)) * 0.25;
    vec3 glass1 = mix(paneTint1 + vec3(spec1), mix(vec3(1.0), dCol1, 0.52) + vec3(spec1 * 0.5), uLight);
    col = mix(col, mix(col, glass1, mix(0.42, 0.48, uLight)) + dCol1 * r1 * mix(0.65, 0.38, uLight), m1);

    // ---- Monumental Crisp Typography Layer (sandwiched in physical optical depth!) ----
    // Slight glass refraction distortion where front panes (#2 & #3) overlap the numbers
    vec2 refr = (n2 * m2 * 0.012 + n3 * m3 * 0.012) * vec2(1.0 / aspect, 1.0);
    float disp = 0.004 * (m2 + m3);
    float tR = sampleTypo(uv - refr * 0.85 - vec2(disp, 0.0)).a;
    float tG = sampleTypo(uv - refr).a;
    float tB = sampleTypo(uv - refr * 1.15 + vec2(disp, 0.0)).a;
    float tA = max(tG, max(tR, tB) * 0.6);

    vec3 inkDark = vec3(0.97, 0.97, 0.98);
    vec3 inkLight = vec3(0.06, 0.065, 0.08);
    vec3 baseInk = mix(inkDark, inkLight, uLight);
    // Chromatic dispersion glint at letter edges inside dichroic glass
    vec3 chromaEdge = vec3(tR - tG, 0.0, tB - tG) * mix(1.4, -0.8, uLight);
    col = mix(col, clamp(baseInk + chromaEdge, 0.0, 1.0), tA);

    // ---- Front Dichroic Panes (#2 & #3) overlaying with True Optical Path-Length Interference ----
    // Overlap zone creates rich complementary color shift!
    float overlap12 = m1 * m2;
    float overlap23 = m2 * m3;
    vec3 col2 = mix(dCol2, thinFilm(4.2 + (n2.x - n1.x) * 2.2 + t * 0.35), overlap12 * 0.85);
    vec3 col3 = mix(dCol3, thinFilm(1.6 + (n3.x + n2.y) * 2.2 - t * 0.30), overlap23 * 0.85);

    float spec2 = exp(-pow((n2.x - n2.y * 0.35 + 0.32 - uTilt.x * 0.3) / 0.18, 2.0)) * 0.24;
    float spec3 = exp(-pow((n3.x + n3.y * 0.35 - 0.28 + uTilt.x * 0.3) / 0.18, 2.0)) * 0.24;

    // Translucent optical glaze preserves razor legibility of time while bathing it in real dichroic color
    float glazeAmt = mix(0.28, 0.34, uLight);
    if (m2 > 0.001) {
      vec3 g2 = mix(col2 * 0.88 + vec3(spec2), mix(col, col2, 0.56) + vec3(spec2 * 0.5), uLight);
      col = mix(col, mix(col, g2, glazeAmt) + col2 * r2 * mix(0.72, 0.45, uLight) + vec3(r2 * 0.28), m2);
    }
    if (m3 > 0.001) {
      vec3 g3 = mix(col3 * 0.88 + vec3(spec3), mix(col, col3, 0.56) + vec3(spec3 * 0.5), uLight);
      col = mix(col, mix(col, g3, glazeAmt) + col3 * r3 * mix(0.72, 0.45, uLight) + vec3(r3 * 0.28), m3);
    }

    // ---- Dichroic Spectrum Battery Filament along bottom-left ----
    float barY = 0.106;
    float barL = 0.055, barR = 0.36;
    float barT = clamp((uv.x - barL) / (barR - barL), 0.0, 1.0);
    float inBar = step(barL, uv.x) * step(uv.x, barR);
    float dy = abs(uv.y - barY);
    float rail = smoothstep(0.0030, 0.0008, dy) * inBar;
    float fill = smoothstep(uBat + 0.004, uBat - 0.004, barT) * inBar;
    vec3 specBarCol = uBat < 0.2 ? vec3(1.0, 0.30, 0.24) : thinFilm(barT * 3.8 + t * (uCharging > 0.5 ? 1.4 + uWatts : 0.25));
    col = mix(col, mix(vec3(1.0), vec3(0.0), uLight), rail * 0.13);
    col = mix(col, specBarCol, smoothstep(0.0040, 0.0008, dy) * fill * 0.94);

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
  }`;

  AT.register({
    id: 'chroma',
    name: 'CHROMA',
    zh: '二向色镜',
    tag: 'DICHROIC GLASS INTERFERENCE · WEBGL2',
    desc: '三片悬浮于空间中的二向色光学玻璃随视角与音乐轻缓交叠，利用真实薄膜干涉光学方程在交汇处流转出琉璃金、品红与钴蓝光谱，雕塑级大字穿梭于玻璃前后景深之间。',
    hint: '轻触画布切换「纯黑暗房 / 极白画廊」· 拖动陀螺仪滑块观察二向色镜干涉变色',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#040407;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;inset:0;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div class="ch-meta" style="
          position:absolute;left:5.5%;bottom:13.2%;
          display:flex;align-items:center;gap:1.5cqw;
          font-size:3.0cqh;font-weight:500;letter-spacing:0.15em;
          font-variant-numeric:tabular-nums;opacity:0.65;
        ">
          <span class="ch-date"></span>
          <span style="opacity:0.4">·</span>
          <span class="ch-bat" style="display:inline-flex;align-items:center;gap:0.4cqw;"></span>
        </div>

        <div class="ch-music" style="
          position:absolute;right:5.2%;bottom:7.8%;
          display:flex;align-items:center;gap:1.9cqw;
          pointer-events:auto;
        ">
          <div style="text-align:right;line-height:1.22;">
            <div class="ch-title" style="font-size:3.5cqh;font-weight:500;"></div>
            <div class="ch-artist" style="font-size:2.6cqh;font-weight:400;opacity:0.52;"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.65cqw;">
            <button data-act="prev" class="ch-btn" style="background:none;border:none;width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.60">${AT.ICONS.prev}</button>
            <button data-act="play" class="ch-btn ch-play" style="border:none;width:6.8cqh;height:6.8cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.pause}</button>
            <button data-act="next" class="ch-btn" style="background:none;border:none;width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.60">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.ch-date');
      const elBat = ui.querySelector('.ch-bat');
      const elTitle = ui.querySelector('.ch-title');
      const elArtist = ui.querySelector('.ch-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.ch-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let lightGallery = !!ctx.store.lightGallery;
      let lightBlend = lightGallery ? 1 : 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          lightGallery = !lightGallery;
          ctx.store.lightGallery = lightGallery;
        });
      }

      const typoCanvas = document.createElement('canvas');
      typoCanvas.width = 1600;
      typoCanvas.height = 720;
      const tctx = typoCanvas.getContext('2d');
      let lastKey = '';

      function renderTypo(s) {
        const colonOn = Math.round((0.42 + 0.58 * (0.5 + 0.5 * Math.cos(s.secF * Math.PI * 2))) * 14);
        const key = `${s.hh}:${s.mm}:${colonOn}`;
        if (key === lastKey) return false;
        lastKey = key;

        const W = typoCanvas.width, H = typoCanvas.height;
        tctx.clearRect(0, 0, W, H);
        const fs = Math.round(H * 0.64);
        tctx.font = `600 ${fs}px "Inter","SF Pro Display","Helvetica Neue",sans-serif`;
        tctx.textAlign = 'center';
        tctx.textBaseline = 'middle';
        tctx.fillStyle = '#FFFFFF';

        const cy = H * 0.44;
        const gap = fs * 0.285;
        tctx.fillText(s.hh[0], W * 0.305 - gap, cy);
        tctx.fillText(s.hh[1], W * 0.305 + gap, cy);
        tctx.fillText(s.mm[0], W * 0.695 - gap, cy);
        tctx.fillText(s.mm[1], W * 0.695 + gap, cy);

        tctx.save();
        tctx.globalAlpha = 0.4 + (colonOn / 14) * 0.6;
        const r = fs * 0.042;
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
        ['uTypoTex', 'uRes', 'uTime', 'uLight', 'uBat', 'uCharging', 'uWatts', 'uEnergy', 'uBass', 'uPlaying', 'uTilt']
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

          lightBlend = AT.lerp(lightBlend, lightGallery ? 1 : 0, 1 - Math.exp(-s.dt * 7));
          smoothPlay = AT.lerp(smoothPlay, s.music ? 1 : 0, 1 - Math.exp(-s.dt * 5));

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
            gl.uniform1f(uni.uLight, lightBlend);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform1f(uni.uPlaying, smoothPlay);
            gl.uniform2f(uni.uTilt, s.tiltX, s.tiltY);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          const v = Math.round(AT.lerp(246, 20, lightBlend));
          const ink = `rgb(${v},${v},${v})`;
          ui.style.color = ink;
          btns.forEach((b) => { b.style.color = ink; });
          btnPlay.style.background = lightBlend > 0.5 ? 'rgba(0,0,0,0.08)' : 'rgba(255,255,255,0.11)';

          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const bolt = s.charging
            ? `<span style="width:2.5cqh;height:2.5cqh;display:inline-flex;color:${lightBlend > 0.5 ? '#D4621A' : '#FFD08A'}">${AT.ICONS.bolt}</span>`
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
