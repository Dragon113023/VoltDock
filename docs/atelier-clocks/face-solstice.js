/* FACE 01 · SOLSTICE — Optical Crystal Prism & Real-Time Chromatic Refraction
 * WebGL2 cylindrical/reeded glass refraction with true Abbe RGB dispersion,
 * projected spectral caustics, optical charge beam, and frameless acoustic light prism.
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
  uniform float uLensX;       // 0..1 horizontal center of crystal prism
  uniform float uReeded;      // 0.0 = pure cylindrical crystal lens, 1.0 = architectural fluted glass
  uniform float uBat;         // 0..1
  uniform float uCharging;    // 0 or 1
  uniform float uWatts;       // 0..1 normalized charge speed
  uniform float uEnergy;      // audio energy 0..1
  uniform float uBass;        // audio bass 0..1
  uniform vec2 uTilt;         // -1..1
  uniform vec3 uAccent;       // subtle track harmonic accent

  // Rounded box SDF in aspect-corrected space
  float sdRoundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
  }

  vec4 sampleTypo(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return vec4(0.0);
    // Flip Y for canvas texture orientation
    return texture(uTypoTex, vec2(uv.x, 1.0 - uv.y));
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    vec2 uv = vUv;
    vec2 p = (uv - 0.5) * vec2(aspect, 1.0);

    // Subtle deep velvet obsidian gradient (pure OLED near-black)
    vec3 col = vec3(0.008, 0.009, 0.014);

    // Sculptural vertical optical prism slab (cant -6.5 deg)
    float cant = -0.115 + uTilt.x * 0.04;
    float cs = cos(cant), sn = sin(cant);
    vec2 lensCenter = vec2((uLensX - 0.5) * aspect, 0.085 + uTilt.y * 0.02);
    vec2 lp = p - lensCenter;
    vec2 rlp = vec2(lp.x * cs - lp.y * sn, lp.x * sn + lp.y * cs);

    vec2 slabHalf = vec2(0.24, 0.345);
    float slabR = 0.064;
    float dSlab = sdRoundedBox(rlp, slabHalf, slabR);

    // Soft spectral caustic wash spilled onto the obsidian void behind/beside the prism
    float haloDist = length(vec2(rlp.x * 1.1, rlp.y * 0.72));
    float causticPulse = 1.0 + uBass * 0.42 + uEnergy * 0.2;
    vec3 warmCaustic = vec3(1.0, 0.62, 0.28) * exp(-length(rlp - vec2(-0.22, -0.05)) * 4.2) * 0.16 * causticPulse;
    vec3 coolCaustic = mix(vec3(0.45, 0.36, 1.0), uAccent, 0.45) * exp(-length(rlp - vec2(0.22, 0.06)) * 4.0) * 0.17 * causticPulse;
    float ambientBeam = exp(-abs(rlp.x) * 4.5) * exp(-abs(rlp.y) * 1.4) * 0.055;
    col += warmCaustic + coolCaustic + vec3(0.85, 0.90, 1.0) * ambientBeam;

    // Base sharp typography behind the glass
    vec4 baseT = sampleTypo(uv);
    // Subtle luminous warmth on typography near prism
    float nearPrism = smoothstep(0.55, 0.0, max(dSlab, 0.0));
    vec3 baseTextCol = baseT.rgb * mix(vec3(0.86, 0.86, 0.84), vec3(1.0, 0.99, 0.97), nearPrism);
    col = mix(col, baseTextCol, baseT.a);

    // ---- Inside Optical Crystal Prism ----
    float glassMask = 1.0 - smoothstep(-0.004, 0.004, dSlab);
    if (glassMask > 0.001) {
      // Normalized local coordinates across crystal width (-1..1) and height (-1..1)
      vec2 nl = clamp(rlp / slabHalf, -1.0, 1.0);

      // Compute cylindrical + chamfered surface normal
      float bevelEdge = smoothstep(0.72, 1.0, abs(nl.x));
      float nxCyl = nl.x * 0.58 + sign(nl.x) * pow(abs(nl.x), 3.0) * 0.65;
      float nyCyl = nl.y * 0.12 + sign(nl.y) * pow(abs(nl.y), 4.0) * 0.45;

      // Optional vertical fluted / reeded architectural glass ribs
      float flutePhase = rlp.x * 58.0;
      float nxFlute = sin(flutePhase) * 0.85 + nl.x * 0.18;
      float nx = mix(nxCyl, nxFlute, uReeded);
      float ny = mix(nyCyl, nyCyl * 0.5, uReeded);

      // Rotate refraction offset back to screen UV
      vec2 refrLocal = vec2(nx, ny);
      vec2 refrScreen = vec2(refrLocal.x * cs + refrLocal.y * sn, -refrLocal.x * sn + refrLocal.y * cs);
      refrScreen.x /= aspect;

      // Slight vertical magnification inside cylindrical lens
      vec2 magShift = vec2(0.0, -rlp.y * 0.055 * (1.0 - 0.55 * uReeded));

      // Real Abbe RGB chromatic dispersion (separate R, G, B refraction rays!)
      float dispStrength = mix(0.056, 0.032, uReeded) * (1.0 + uBass * 0.20);
      vec2 uvR = uv - refrScreen * (dispStrength * 0.76) + magShift;
      vec2 uvG = uv - refrScreen * (dispStrength * 1.00) + magShift;
      vec2 uvB = uv - refrScreen * (dispStrength * 1.28) + magShift;

      // Extra micro-sample for silky anti-aliased optical refraction
      vec4 tR = sampleTypo(uvR);
      vec4 tG = sampleTypo(uvG);
      vec4 tB = sampleTypo(uvB);

      // Crisp dispersed refracted typography
      vec3 refracted = vec3(tR.r * tR.a, tG.g * tG.a, tB.b * tB.a);
      // Enhance spectral brilliance where channels separate at digit edges
      float chromaSplit = length(vec2(tR.a - tG.a, tB.a - tG.a));
      vec3 prismFire = vec3(
        max(0.0, tR.a - tB.a) * 1.35,
        chromaSplit * 0.45,
        max(0.0, tB.a - tR.a) * 1.45
      );

      // Deep tinted crystal interior
      vec3 glassBg = vec3(0.024, 0.026, 0.038)
        + warmCaustic * 1.5
        + coolCaustic * 1.5;

      // Internal fluted specular stripes when in reeded mode
      float fluteSheen = pow(max(0.0, cos(flutePhase + 0.5 + uTilt.x * 2.0)), 14.0) * 0.22 * uReeded;

      // Curved glass studio specular highlight band (sweeps with tilt)
      float specPos = -0.52 + uTilt.x * 0.25;
      float frontSheen = exp(-pow((nl.x - specPos) / 0.16, 2.0)) * 0.14 * (1.0 - 0.5 * uReeded);
      float backSheen = exp(-pow((nl.x - (0.68 + uTilt.x * 0.15)) / 0.11, 2.0)) * 0.09;

      // Sharp Fresnel outer crystal rim reflection (gives physical crystal thickness)
      float edgeBand = smoothstep(-0.026, -0.002, dSlab);
      float topLeftLight = clamp(0.55 - nl.x * 0.45 + nl.y * 0.35, 0.15, 1.0);
      vec3 rimCol = mix(vec3(0.95, 0.97, 1.0), vec3(1.0, 0.84, 0.62), clamp(-nl.x * 0.5 + 0.5, 0.0, 1.0));
      vec3 fresnelRim = rimCol * edgeBand * (0.34 + 0.38 * topLeftLight);

      // Subtle inner prism edge spectral rainbow line
      float innerSpectral = smoothstep(-0.048, -0.012, dSlab) * (1.0 - smoothstep(-0.012, -0.001, dSlab));
      vec3 spectralEdge = vec3(
        smoothstep(-0.1, -0.9, nl.x) * 0.32,
        0.10,
        smoothstep(0.1, 0.9, nl.x) * 0.38
      ) * innerSpectral;

      vec3 glassCol = glassBg
        + refracted * 1.18
        + prismFire * 0.65
        + vec3(frontSheen + backSheen + fluteSheen)
        + fresnelRim
        + spectralEdge;

      col = mix(col, glassCol, glassMask);
    }

    // Exterior razor-sharp grazing prism shadow & caustic lip
    float outerLip = exp(-max(dSlab, 0.0) * 90.0) * step(0.0, dSlab);
    col += vec3(0.75, 0.82, 1.0) * outerLip * 0.18;

    // ---- Minimal Optical Charge Light-Beam along bottom edge ----
    float barY = 0.115;
    float barLeft = 0.055;
    float barRight = 0.42;
    float barT = clamp((uv.x - barLeft) / (barRight - barLeft), 0.0, 1.0);
    float inBarX = step(barLeft, uv.x) * step(uv.x, barRight);
    float dyBar = abs(uv.y - barY);

    // Track rail
    float rail = smoothstep(0.0032, 0.0008, dyBar) * inBarX;
    col += vec3(0.16, 0.17, 0.21) * rail;

    // Active filled optical light filament
    float fillMask = smoothstep(uBat + 0.003, uBat - 0.003, barT) * inBarX;
    float coreLine = smoothstep(0.0042, 0.0008, dyBar) * fillMask;
    float glowLine = exp(-dyBar * 95.0) * fillMask;
    vec3 chargeCol = uBat < 0.20 ? vec3(1.0, 0.34, 0.26)
      : mix(vec3(0.92, 0.93, 0.96), vec3(1.0, 0.78, 0.42), uCharging * 0.65);

    // Traveling charging photon pulse along the filament
    float photon = 0.0;
    if (uCharging > 0.5) {
      float pPos = fract(uTime * (0.38 + uWatts * 0.55)) * uBat;
      photon = exp(-abs(barT - pPos) * 18.0) * fillMask * exp(-dyBar * 70.0);
    }
    col += chargeCol * (coreLine * 0.92 + glowLine * 0.28) + vec3(1.0, 0.92, 0.75) * photon * 0.85;

    // Subtle filmic vignette for OLED depth
    float vig = 1.0 - dot((uv - 0.5) * vec2(0.85, 1.1), (uv - 0.5) * vec2(0.85, 1.1)) * 0.38;
    col *= clamp(vig, 0.68, 1.0);

    // Soft tone curve
    col = col / (1.0 + col * 0.14);
    fragColor = vec4(col, 1.0);
  }`;

  AT.register({
    id: 'solstice',
    name: 'SOLSTICE',
    zh: '日晷折射',
    tag: 'OPTICAL PRISM · WEBGL2',
    desc: '一块悬浮于纯黑虚空之上的柱面光学水晶棱镜，随时间平滑掠过雕塑级巨型时间数字，实时呈现真实斯涅耳折射与阿贝色散焦散光斑。',
    hint: '左右拖拽可亲自滑动水晶棱镜 · 轻触画布在「光学柱镜 / 长虹玻璃」间切换',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#030305;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      // Minimal frameless overlay (ZERO filler text, ZERO boxes)
      const hud = document.createElement('div');
      hud.style.cssText = `
        position:absolute;inset:0;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
        color:rgba(245,244,240,0.88);
      `;
      hud.innerHTML = `
        <div class="sol-meta" style="
          position:absolute;left:5.5%;bottom:14.2%;
          display:flex;align-items:center;gap:1.6cqw;
          font-size:3.1cqh;font-weight:400;letter-spacing:0.14em;
          color:rgba(244,242,236,0.52);font-variant-numeric:tabular-nums;
        ">
          <span class="sol-date"></span>
          <span style="opacity:0.35">·</span>
          <span class="sol-bat" style="display:inline-flex;align-items:center;gap:0.45cqw;color:rgba(248,246,240,0.78)"></span>
        </div>
        <div class="sol-music" style="
          position:absolute;right:5.2%;bottom:8.8%;
          display:flex;align-items:center;gap:2.2cqw;
          pointer-events:auto;
        ">
          <div class="sol-eq" style="display:flex;align-items:flex-end;gap:0.38cqw;height:4.4cqh;padding-bottom:0.3cqh;">
            <i style="width:0.26cqw;border-radius:99px;background:rgba(255,214,158,0.85);height:30%;transition:height 60ms linear"></i>
            <i style="width:0.26cqw;border-radius:99px;background:rgba(248,246,242,0.9);height:65%;transition:height 60ms linear"></i>
            <i style="width:0.26cqw;border-radius:99px;background:rgba(164,174,255,0.9);height:85%;transition:height 60ms linear"></i>
            <i style="width:0.26cqw;border-radius:99px;background:rgba(248,246,242,0.85);height:50%;transition:height 60ms linear"></i>
            <i style="width:0.26cqw;border-radius:99px;background:rgba(255,196,138,0.8);height:35%;transition:height 60ms linear"></i>
          </div>
          <div style="text-align:right;line-height:1.22;">
            <div class="sol-title" style="font-size:3.4cqh;font-weight:400;letter-spacing:-0.01em;color:rgba(250,249,245,0.88)"></div>
            <div class="sol-artist" style="font-size:2.6cqh;font-weight:300;letter-spacing:0.04em;color:rgba(250,249,245,0.44)"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.7cqw;">
            <button data-act="prev" style="background:none;border:none;color:rgba(255,255,255,0.52);width:5.4cqh;height:5.4cqh;padding:1.1cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;transition:color .2s,transform .15s">${AT.ICONS.prev}</button>
            <button data-act="play" style="background:rgba(255,255,255,0.09);border:1px solid rgba(255,255,255,0.14);color:#fff;width:6.8cqh;height:6.8cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;backdrop-filter:blur(8px);transition:transform .15s,background .2s">${AT.ICONS.pause}</button>
            <button data-act="next" style="background:none;border:none;color:rgba(255,255,255,0.52);width:5.4cqh;height:5.4cqh;padding:1.1cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;transition:color .2s,transform .15s">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(hud);

      const elDate = hud.querySelector('.sol-date');
      const elBat = hud.querySelector('.sol-bat');
      const elTitle = hud.querySelector('.sol-title');
      const elArtist = hud.querySelector('.sol-artist');
      const eqBars = [...hud.querySelectorAll('.sol-eq i')];
      const btnPlay = hud.querySelector('[data-act="play"]');

      hud.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      hud.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      // State: reeded glass toggle & interactive horizontal drag
      let reededTarget = ctx.store.reeded ? 1 : 0;
      let reededCur = reededTarget;
      let dragActive = false;
      let dragMoved = false;
      let downX = 0;
      let manualLensX = null;
      let manualTimer = 0;
      let smoothLensX = 0.5;

      if (ctx.interactive) {
        canvas.style.cursor = 'ew-resize';
        canvas.addEventListener('pointerdown', (e) => {
          dragActive = true;
          dragMoved = false;
          downX = e.clientX;
        });
        window.addEventListener('pointermove', (e) => {
          if (!dragActive) return;
          if (Math.abs(e.clientX - downX) > 6) dragMoved = true;
          const r = canvas.getBoundingClientRect();
          if (r.width > 0) {
            manualLensX = AT.clamp((e.clientX - r.left) / r.width, 0.12, 0.88);
            manualTimer = 4.5;
          }
        });
        window.addEventListener('pointerup', () => {
          if (dragActive && !dragMoved) {
            reededTarget = reededTarget > 0.5 ? 0 : 1;
            ctx.store.reeded = reededTarget > 0.5;
          }
          dragActive = false;
        });
      }

      // Offscreen high-DPI typography canvas
      const typoCanvas = document.createElement('canvas');
      typoCanvas.width = 1600;
      typoCanvas.height = 720;
      const tctx = typoCanvas.getContext('2d');
      let lastTypoKey = '';

      function renderTypoTexture(s) {
        const colonAlpha = 0.42 + 0.58 * (0.5 + 0.5 * Math.cos(s.secF * Math.PI * 2));
        const key = `${s.hh}:${s.mm}:${Math.round(colonAlpha * 20)}`;
        if (key === lastTypoKey) return false;
        lastTypoKey = key;

        const W = typoCanvas.width, H = typoCanvas.height;
        tctx.clearRect(0, 0, W, H);

        // Monumental, ultra-clean architectural numerals
        const fontSize = Math.round(H * 0.60);
        tctx.font = `300 ${fontSize}px "Inter", "SF Pro Display", "Helvetica Neue", "Segoe UI", sans-serif`;
        tctx.textBaseline = 'middle';
        tctx.textAlign = 'center';

        const cy = H * 0.42;
        const grad = tctx.createLinearGradient(0, cy - fontSize * 0.46, 0, cy + fontSize * 0.46);
        grad.addColorStop(0.0, '#FFFFFF');
        grad.addColorStop(0.55, '#F2F1EC');
        grad.addColorStop(1.0, '#C7C6C0');
        tctx.fillStyle = grad;

        // Optically balanced HH and MM spacing around minimalist geometric colon
        const drawPair = (str, centerX) => {
          const d0 = str[0], d1 = str[1];
          const gap = fontSize * 0.275;
          tctx.fillText(d0, centerX - gap, cy);
          tctx.fillText(d1, centerX + gap, cy);
        };
        drawPair(s.hh, W * 0.312);
        drawPair(s.mm, W * 0.688);

        // Minimalist geometric colon (two soft micro-squares)
        tctx.save();
        tctx.globalAlpha = colonAlpha;
        tctx.fillStyle = '#F8F7F2';
        const dotR = fontSize * 0.036;
        tctx.beginPath();
        tctx.arc(W * 0.50, cy - fontSize * 0.145, dotR, 0, Math.PI * 2);
        tctx.arc(W * 0.50, cy + fontSize * 0.145, dotR, 0, Math.PI * 2);
        tctx.fill();
        tctx.restore();
        return true;
      }

      // Initialize WebGL2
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

        ['uTypoTex', 'uRes', 'uTime', 'uLensX', 'uReeded', 'uBat', 'uCharging', 'uWatts', 'uEnergy', 'uBass', 'uTilt', 'uAccent']
          .forEach((n) => { uni[n] = gl.getUniformLocation(prog, n); });
      }

      function hexToVec3(hex) {
        const v = parseInt(hex.slice(1), 16);
        return [((v >> 16) & 255) / 255, ((v >> 8) & 255) / 255, (v & 255) / 255];
      }

      let lastPlayIcon = null;
      let lastTrackTitle = '';

      return {
        tick(s) {
          const rect = canvas.getBoundingClientRect();
          const cw = Math.max(2, Math.round(rect.width * ctx.dpr));
          const ch = Math.max(2, Math.round(rect.height * ctx.dpr));
          if (canvas.width !== cw || canvas.height !== ch) {
            canvas.width = cw;
            canvas.height = ch;
          }

          // Smooth prism glide across active typography span
          if (manualTimer > 0 && !dragActive) manualTimer = Math.max(0, manualTimer - s.dt);
          // Graceful 60-second sweeping figure (0.20..0.80) keeping prism always refracting digits cleanly
          const secSweep = 0.5 + 0.30 * Math.sin((s.secF / 60) * Math.PI * 2 - Math.PI * 0.15);
          const targetLensX = manualTimer > 0 && manualLensX !== null
            ? manualLensX
            : AT.clamp(secSweep + s.tiltX * 0.08, 0.18, 0.82);
          smoothLensX = AT.lerp(smoothLensX, targetLensX, 1 - Math.exp(-s.dt * (dragActive ? 22 : 5.5)));
          reededCur = AT.lerp(reededCur, reededTarget, 1 - Math.exp(-s.dt * 7));

          if (gl && prog) {
            if (renderTypoTexture(s)) {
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
            gl.uniform1f(uni.uLensX, smoothLensX);
            gl.uniform1f(uni.uReeded, reededCur);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform2f(uni.uTilt, s.tiltX, s.tiltY);
            const acc = hexToVec3(s.track.accent);
            gl.uniform3f(uni.uAccent, acc[0], acc[1], acc[2]);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          // Update minimal overlay
          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const boltHtml = s.charging
            ? `<span style="width:2.7cqh;height:2.7cqh;display:inline-flex;color:#FFBE6B">${AT.ICONS.bolt}</span>`
            : '';
          elBat.innerHTML = `${boltHtml}${s.batPct}%`;

          if (lastTrackTitle !== s.track.title) {
            lastTrackTitle = s.track.title;
            elTitle.textContent = s.track.title;
            elArtist.textContent = s.track.artist;
          }
          if (lastPlayIcon !== s.music) {
            lastPlayIcon = s.music;
            btnPlay.innerHTML = s.music ? AT.ICONS.pause : AT.ICONS.play;
          }

          // Frameless audio prism bars
          const idxs = [1, 4, 7, 10, 13];
          for (let i = 0; i < 5; i++) {
            const v = s.music ? 18 + s.bands[idxs[i]] * 82 : 14;
            eqBars[i].style.height = v.toFixed(0) + '%';
            eqBars[i].style.opacity = s.music ? '0.92' : '0.28';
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
