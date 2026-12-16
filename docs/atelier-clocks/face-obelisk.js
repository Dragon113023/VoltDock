/* FACE 06 · OBELISK — Tadao Ando Architectural Shadow-Casting Monolithic Numerals
 * Edge-to-edge monumental architectural digits extruded from warm travertine limestone
 * or obsidian basalt. A real-time orbiting gallery sun casts volumetric 2D raymarched
 * soft-penumbra long shadows, while a vertical Tadao Ando light-slit reveals live battery.
 * Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  const FRAG = `#version 300 es
  precision highp float;
  in vec2 vUv;
  out vec4 fragColor;

  uniform sampler2D uMaskTex;
  uniform vec2 uRes;
  uniform float uTime;
  uniform vec2 uLightDir;  // normalized 2D directional sun azimuth in aspect space
  uniform float uDark;     // 0.0 = Warm Travertine Stone, 1.0 = Obsidian Basalt Gallery
  uniform float uBat;      // 0..1 Tadao Ando light-slit elevation
  uniform float uCharging; // 0 or 1
  uniform float uWatts;    // 0..1
  uniform float uEnergy;   // audio energy 0..1
  uniform float uBass;     // audio bass 0..1
  uniform float uPlaying;  // 0..1

  float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
  }

  float sampleH(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return 0.0;
    return texture(uMaskTex, vec2(uv.x, 1.0 - uv.y)).a;
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    vec2 uv = vUv;

    // Fine mineral stone micro-grain (travertine / honed basalt)
    float grain = (hash(floor(gl_FragCoord.xy)) - 0.5) * mix(0.022, 0.016, uDark);

    // Architectural material palettes
    vec3 wallDay   = vec3(0.922, 0.908, 0.882);
    vec3 monoDay   = vec3(0.958, 0.946, 0.924);
    vec3 shadDay   = vec3(0.680, 0.658, 0.625);

    vec3 wallNight = vec3(0.044, 0.047, 0.055);
    vec3 monoNight = vec3(0.085, 0.090, 0.104);
    vec3 shadNight = vec3(0.008, 0.009, 0.012);

    vec3 wallBase = mix(wallDay, wallNight, uDark);
    vec3 monoBase = mix(monoDay, monoNight, uDark);
    vec3 shadTint = mix(shadDay, shadNight, uDark);

    // Sample current monolith height + directional gradient for chamfer bevel lighting
    float h = sampleH(uv);
    vec2 px = vec2(1.0 / uRes.x, 1.0 / uRes.y) * 2.2;
    float gx = sampleH(uv + vec2(px.x, 0.0)) - sampleH(uv - vec2(px.x, 0.0));
    float gy = sampleH(uv + vec2(0.0, px.y)) - sampleH(uv - vec2(0.0, px.y));
    vec2 grad = vec2(gx, gy);

    // ---- Real-Time 28-Step Soft-Penumbra Directional Long Shadow Raymarch ----
    vec2 marchStep = vec2(uLightDir.x / aspect, uLightDir.y);
    float shadowAcc = 0.0;
    float aoAcc = 0.0;

    if (h < 0.96) {
      float totalDist = 0.21;
      for (int i = 1; i <= 28; i++) {
        float fi = float(i) / 28.0;
        // Slight radial expansion for authentic architectural soft penumbra
        float stepDist = fi * totalDist;
        vec2 suv = uv + marchStep * stepDist;
        float sh = sampleH(suv);
        // Stronger shadow near the base of the monolith, silky penumbra farther away
        float weight = pow(1.0 - fi, 1.15);
        shadowAcc = max(shadowAcc, sh * weight);
      }
      // Subtle ambient occlusion crease tightly hugging monolith base
      for (int j = 0; j < 6; j++) {
        float a = float(j) * 1.0472;
        vec2 off = vec2(cos(a) / aspect, sin(a)) * 0.011;
        aoAcc += sampleH(uv + off);
      }
      aoAcc = clamp(aoAcc / 6.0, 0.0, 1.0);
    }

    // Directional grazing gallery illumination across the stone wall
    vec2 pCentered = (uv - 0.5) * vec2(aspect, 1.0);
    float lightFalloff = dot(pCentered, uLightDir) * 0.16;
    vec3 wallCol = wallBase + vec3(1.0, 0.96, 0.90) * lightFalloff * mix(0.28, 0.12, uDark);

    // Apply cast architectural shadow + base crease AO to the wall
    float shadowFactor = clamp(shadowAcc * mix(0.92, 0.96, uDark) + aoAcc * 0.22, 0.0, 1.0);
    wallCol = mix(wallCol, shadTint, shadowFactor);

    // ---- Monolith Top Surface & Sun-Grazed Chamfer Bevel ----
    float bevelDot = dot(normalize(grad + 1e-5), uLightDir) * smoothstep(0.01, 0.35, length(grad));
    vec3 sunRimCol = mix(vec3(1.0, 0.97, 0.91), vec3(0.92, 0.95, 1.0), uDark * 0.35);
    vec3 monoCol = monoBase
      + sunRimCol * max(0.0, bevelDot) * mix(0.16, 0.34, uDark)
      - vec3(0.25, 0.24, 0.22) * max(0.0, -bevelDot) * mix(0.45, 0.30, uDark)
      + vec3(lightFalloff * mix(0.10, 0.05, uDark));

    vec3 col = mix(wallCol, monoCol, smoothstep(0.25, 0.72, h));

    // ---- Tadao Ando Vertical Architectural Light-Slit (Live Battery Meter at x = 0.50) ----
    float slitX = 0.50;
    float slitTop = 0.805;
    float slitBot = 0.235;
    float slitH = slitTop - slitBot;
    float slitT = clamp((uv.y - slitBot) / slitH, 0.0, 1.0);
    float inSlitY = step(slitBot, uv.y) * step(uv.y, slitTop);
    float dxSlit = abs(uv.x - slitX) * aspect;

    // Deep carved recessed stone groove
    float groove = smoothstep(0.013, 0.004, dxSlit) * inSlitY;
    col = mix(col, mix(vec3(0.56, 0.54, 0.50), vec3(0.012, 0.013, 0.016), uDark), groove * 0.85);

    // Illuminated vertical sunlight shaft rising to exact battery %
    float litMask = smoothstep(uBat + 0.006, uBat - 0.006, slitT) * inSlitY;
    float slitCore = smoothstep(0.0065, 0.0018, dxSlit) * litMask;
    float chargeBreath = 1.0 + uCharging * (0.14 * sin(uTime * (2.4 + uWatts * 3.0)));

    // Warm architectural sunlight spill bathing adjacent monolith faces!
    float slitYDist = max(0.0, max(slitBot - uv.y, uv.y - (slitBot + slitH * uBat)));
    float spillDist = length(vec2(dxSlit * 0.95, slitYDist * 1.1));
    float lightSpill = exp(-spillDist * 8.5) * chargeBreath;

    vec3 slitLightCol = uBat < 0.20
      ? vec3(1.0, 0.34, 0.22)
      : mix(vec3(1.0, 0.72, 0.34), vec3(1.0, 0.82, 0.48), uDark * 0.5);

    col += slitLightCol * lightSpill * mix(0.22, 0.44, uDark);
    col = mix(col, mix(slitLightCol * 1.35, vec3(1.0, 0.97, 0.90), 0.55), slitCore * chargeBreath);

    // ---- Delicate Kinetic Acoustic Light-Thread along Architectural Floor Plinth ----
    float lineY = 0.132;
    float waveY = lineY + uPlaying * sin(uv.x * 26.0 - uTime * 4.5) * (0.003 + uBass * 0.007) * sin(uv.x * 3.14159);
    float dWave = abs(uv.y - waveY);
    float inSpan = smoothstep(0.04, 0.10, uv.x) * smoothstep(0.96, 0.90, uv.x);
    float thread = smoothstep(0.0030, 0.0006, dWave) * inSpan;
    vec3 threadCol = mix(vec3(0.18, 0.17, 0.16), vec3(0.86, 0.84, 0.78), uDark);
    col = mix(col, threadCol, thread * (0.16 + uPlaying * (0.28 + uEnergy * 0.30)));

    col += grain;
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
  }`;

  AT.register({
    id: 'obelisk',
    name: 'OBELISK',
    zh: '光影石碑',
    tag: 'ARCHITECTURAL SHADOWS · TADAO ANDO',
    desc: '致敬安藤忠雄光之教堂与瑞士纪念碑字体：铺满 20:9 视野的巨型建筑浮雕数字从石灰华或玄武岩墙面拔地而起，实时光线步进投射随日照与重力倾斜移动的柔和长影，中轴狭缝光柱即真实电量。',
    hint: '轻触墙面切换「日光洞石 / 暗廊玄武岩」· 倾斜手机或拖动时间轴观看建筑阴影随太阳移动',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      // Ultra-minimal bottom plinth margin (zero boxes, zero meaningless text)
      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;left:5.2%;right:5.2%;bottom:4.8%;
        display:flex;justify-content:space-between;align-items:center;
        pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div style="display:flex;align-items:center;gap:1.5cqw;font-size:3.0cqh;font-weight:500;letter-spacing:0.16em;font-variant-numeric:tabular-nums;opacity:0.62;">
          <span class="ob-date"></span>
          <span style="opacity:0.35">·</span>
          <span class="ob-bat" style="display:inline-flex;align-items:center;gap:0.4cqw;"></span>
        </div>

        <div style="display:flex;align-items:center;gap:1.6cqw;pointer-events:auto;">
          <div style="display:flex;align-items:baseline;gap:0.85cqw;white-space:nowrap;">
            <span class="ob-title" style="font-size:3.2cqh;font-weight:500;letter-spacing:-0.01em;opacity:0.84;"></span>
            <span class="ob-artist" style="font-size:2.6cqh;font-weight:400;opacity:0.54;"></span>
          </div>
          <div style="display:flex;align-items:center;gap:0.4cqw;">
            <button data-act="prev" class="ob-btn" style="background:none;border:none;width:5.0cqh;height:5.0cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.55">${AT.ICONS.prev}</button>
            <button data-act="play" class="ob-btn" style="background:none;border:none;width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.88">${AT.ICONS.pause}</button>
            <button data-act="next" class="ob-btn" style="background:none;border:none;width:5.0cqh;height:5.0cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.55">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.ob-date');
      const elBat = ui.querySelector('.ob-bat');
      const elTitle = ui.querySelector('.ob-title');
      const elArtist = ui.querySelector('.ob-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.ob-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      // Default to Warm Travertine Stone (Day Gallery) — instantly unforgettable contrast in the 6-face lineup!
      let darkGallery = !!ctx.store.darkGallery;
      let darkBlend = darkGallery ? 1 : 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          darkGallery = !darkGallery;
          ctx.store.darkGallery = darkGallery;
        });
      }

      // Offscreen high-res architectural monolith elevation mask
      const maskCanvas = document.createElement('canvas');
      maskCanvas.width = 1400;
      maskCanvas.height = 630;
      const mctx = maskCanvas.getContext('2d');
      let lastKey = '';

      function renderMonolithMask(s) {
        const key = `${s.hh}:${s.mm}`;
        if (key === lastKey) return false;
        lastKey = key;

        const W = maskCanvas.width, H = maskCanvas.height;
        mctx.clearRect(0, 0, W, H);

        // Bold, sculptural, wide architectural numerals filling left & right flanks around central light-slit
        const fontSize = Math.round(H * 0.72);
        mctx.font = `800 ${fontSize}px "Inter", "Helvetica Neue", "SF Pro Display", "Arial Black", sans-serif`;
        mctx.textAlign = 'center';
        mctx.textBaseline = 'middle';
        mctx.fillStyle = '#FFFFFF';

        // Slightly blur micro-edge (1.6px) to create smooth architectural bevel normal in shader!
        mctx.filter = 'blur(1.6px)';

        const cy = H * 0.47;
        const drawFlank = (str, centerX) => {
          const gap = fontSize * 0.280;
          mctx.fillText(str[0], centerX - gap, cy);
          mctx.fillText(str[1], centerX + gap, cy);
        };
        drawFlank(s.hh, W * 0.270);
        drawFlank(s.mm, W * 0.730);
        mctx.filter = 'none';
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

        ['uMaskTex', 'uRes', 'uTime', 'uLightDir', 'uDark', 'uBat', 'uCharging', 'uWatts', 'uEnergy', 'uBass', 'uPlaying']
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

          darkBlend = AT.lerp(darkBlend, darkGallery ? 1 : 0, 1 - Math.exp(-s.dt * 7.5));
          smoothPlay = AT.lerp(smoothPlay, s.music ? 1 : 0, 1 - Math.exp(-s.dt * 5.5));

          // Sun azimuth sweeps gracefully with time-of-day + gentle seconds drift + live gyro tilt
          const sunAngle = (0.72 * Math.PI) - s.dayFrac * 0.85 * Math.PI
            + Math.sin(s.t * 0.22) * 0.12 - s.tiltX * 0.58;
          const lx = Math.cos(sunAngle);
          const ly = Math.max(0.28, Math.sin(sunAngle) * 0.85 + 0.35 - s.tiltY * 0.32);
          const lLen = Math.hypot(lx, ly);

          if (gl && prog) {
            if (renderMonolithMask(s)) {
              gl.bindTexture(gl.TEXTURE_2D, tex);
              gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, maskCanvas);
            }
            gl.viewport(0, 0, cw, ch);
            gl.useProgram(prog);
            gl.bindVertexArray(quad.vao);
            gl.activeTexture(gl.TEXTURE0);
            gl.bindTexture(gl.TEXTURE_2D, tex);
            gl.uniform1i(uni.uMaskTex, 0);
            gl.uniform2f(uni.uRes, cw, ch);
            gl.uniform1f(uni.uTime, s.t);
            gl.uniform2f(uni.uLightDir, lx / lLen, ly / lLen);
            gl.uniform1f(uni.uDark, darkBlend);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform1f(uni.uPlaying, smoothPlay);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          // Update ink contrast smoothly between Day Stone and Night Basalt
          const v = Math.round(AT.lerp(24, 240, darkBlend));
          const ink = `rgb(${v},${v},${v})`;
          ui.style.color = ink;
          btns.forEach((b) => { b.style.color = ink; });

          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const boltCol = darkBlend > 0.5 ? '#FFCA7A' : '#C86D14';
          const bolt = s.charging
            ? `<span style="width:2.5cqh;height:2.5cqh;display:inline-flex;color:${boltCol}">${AT.ICONS.bolt}</span>`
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
          if (gl) {
            try { gl.getExtension('WEBGL_lose_context')?.loseContext(); } catch (e) {}
          }
        },
      };
    },
  });
})();
