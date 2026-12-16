/* FACE 03 · FERRO — Real-Time 3D WebGL2 Raymarched Magnetic Ferrofluid Sculpture
 * Photorealistic liquid-obsidian / chrome SDF ferrofluid with audio-reactive
 * Rosensweig instability spikes, smooth-union charging mercury droplets,
 * and monumental pure-OLED typography. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  const FRAG = `#version 300 es
  precision highp float;
  in vec2 vUv;
  out vec4 fragColor;

  uniform vec2 uRes;
  uniform float uTime;
  uniform float uEnergy;
  uniform float uBass;
  uniform vec4 uBands;     // 4 smoothed frequency bands
  uniform float uPlaying;  // 0..1 smooth play blend
  uniform float uCharging; // 0 or 1
  uniform float uBat;      // 0..1
  uniform float uWatts;    // 0..1
  uniform float uPulse;    // 0..1 tap shockwave ripple
  uniform vec2 uTilt;
  uniform vec3 uAccent;

  // Polynomial smooth minimum for viscous liquid-metal fusion
  float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
  }

  mat2 rot(float a) {
    float c = cos(a), s = sin(a);
    return mat2(c, -s, s, c);
  }

  // Smooth Rosensweig magnetic spike field on unit sphere direction n
  float spikeField(vec3 p) {
    vec3 n = normalize(p + 1e-5);
    float t = uTime;

    // Slowly tumble magnetic field lines in 3D
    vec3 q1 = n;
    q1.xz *= rot(t * 0.24 + uTilt.x * 0.6);
    q1.xy *= rot(t * 0.17 + uTilt.y * 0.4);

    vec3 q2 = n;
    q2.yz *= rot(-t * 0.31);
    q2.xz *= rot(t * 0.21);

    // Low-order heavy liquid lobes (always subtly alive like breathing mercury)
    float breath = sin(q1.x * 3.1 + t * 0.9) * cos(q1.y * 3.0 - t * 0.7) * sin(q1.z * 3.2 + t * 0.6);

    // Medium-order magnetic Rosensweig crowns (driven by bass + lower mids)
    float wA = sin(q1.x * 6.8 + t * 1.45) * sin(q1.y * 6.8 - t * 1.15) * sin(q1.z * 6.8 + t * 0.95);
    float crownA = pow(max(0.0, wA * 0.5 + 0.5), 3.0);

    // High-order crisp ferrofluid peaks (driven by mids/highs when music plays)
    float wB = cos(q2.x * 10.5 - t * 2.15) * cos(q2.y * 10.2 + t * 1.85) * cos(q2.z * 10.4 - t * 1.55);
    float crownB = pow(max(0.0, wB * 0.5 + 0.5), 3.6);

    // Tap shockwave concentric ripple
    float shock = sin(n.y * 12.0 - uPulse * 14.0) * exp(-uPulse * 2.2) * uPulse * 0.13;

    float idleAmp = 0.052 + 0.025 * uCharging;
    float musicAmp = uPlaying * (0.24 * uBass + 0.20 * uBands.y);
    float highAmp  = uPlaying * (0.18 * uBands.z + 0.14 * uBands.w);

    return breath * (idleAmp + uPlaying * 0.095 * uBands.x)
         + crownA * (0.068 + musicAmp)
         + crownB * (0.032 + highAmp)
         + shock;
  }

  float map(vec3 p) {
    // Main ferrofluid magnetic core
    float baseR = 0.76 + uBass * 0.045 * uPlaying + sin(uTime * 1.3) * 0.012;
    float disp = spikeField(p);
    float d = length(p) - (baseR + disp);

    // Smooth-union orbiting liquid-mercury charging droplets absorbed into the core
    if (uCharging > 0.01) {
      float spd = 0.55 + uWatts * 0.75;
      for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float phase = fract(uTime * (0.22 + spd * 0.14) + fi * 0.333);
        // Spiral inward from outer void into the ferrofluid core
        float dist = mix(1.42, 0.52, pow(phase, 1.35));
        float ang = uTime * (0.8 + fi * 0.25) + fi * 2.094;
        float elev = sin(uTime * 0.7 + fi * 1.9) * 0.42 * (1.0 - phase * 0.6);
        vec3 dp = vec3(cos(ang) * dist, elev, sin(ang) * dist * 0.7);
        float dropR = mix(0.075, 0.135, sin(phase * 3.14159)) * uCharging;
        float dd = length(p - dp) - dropR;
        d = smin(d, dd, 0.24);
      }
    }
    return d * 0.62; // conservative step factor for crisp sharp spikes
  }

  vec3 calcNormal(vec3 p) {
    vec2 e = vec2(0.0028, -0.0028);
    return normalize(
      e.xyy * map(p + e.xyy) +
      e.yyx * map(p + e.yyx) +
      e.yxy * map(p + e.yxy) +
      e.xxx * map(p + e.xxx)
    );
  }

  // Analytical Leica-style dark studio softbox environment reflection
  vec3 studioEnv(vec3 r) {
    vec3 env = vec3(0.022, 0.026, 0.036);

    // Primary overhead circular architectural softbox ring (high contrast liquid chrome reflection)
    float ringY = smoothstep(0.20, 0.58, r.y) * (1.0 - smoothstep(0.76, 0.95, r.y));
    float ringAz = 0.60 + 0.40 * cos(atan(r.z, r.x) - 0.55);
    env += vec3(0.98, 0.99, 1.0) * ringY * ringAz * 2.15;

    // Sharp key strip light upper-left (warm pearl)
    vec3 keyDir = normalize(vec3(-0.62, 0.54, 0.56));
    float keySpec = pow(max(0.0, dot(r, keyDir)), 20.0);
    float keyBroad = pow(max(0.0, dot(r, keyDir)), 3.2);
    env += vec3(1.0, 0.95, 0.88) * (keySpec * 2.8 + keyBroad * 0.52);

    // Sculptural lower-left cool titanium studio bounce strip (carves dark silhouette cleanly!)
    vec3 lowRimDir = normalize(vec3(-0.78, -0.42, 0.44));
    float lowRim = pow(max(0.0, dot(r, lowRimDir)), 7.0);
    env += vec3(0.58, 0.72, 1.0) * lowRim * 1.15;

    // Cool-iris sculptural rim strip right-back (gives razor edge on pitch-black OLED)
    vec3 rimDir = normalize(vec3(0.84, 0.16, -0.50));
    float rimSpec = pow(max(0.0, dot(r, rimDir)), 10.0);
    env += mix(vec3(0.72, 0.80, 1.0), uAccent, 0.45) * rimSpec * 1.85;

    // Warm champagne studio floor bounce
    vec3 floorDir = normalize(vec3(0.18, -0.82, 0.54));
    float floorBounce = pow(max(0.0, dot(r, floorDir)), 4.5);
    env += vec3(0.62, 0.48, 0.34) * floorBounce * 0.72;

    return env;
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    // Shift 3D sculpture gracefully to left-center of 20:9 frame
    vec2 uv = (vUv - vec2(0.325, 0.50)) * vec2(aspect, 1.0);

    // Subtle pure-black OLED backdrop with whisper aura only behind orb
    vec3 col = vec3(0.0);
    float bgRad = length(uv);
    float aura = exp(-bgRad * 3.1) * (0.045 + uEnergy * 0.055 * uPlaying);
    col += mix(vec3(0.28, 0.34, 0.48), uAccent, 0.48) * aura;

    // Camera setup with subtle gyro/tilt parallax
    vec3 ro = vec3(uTilt.x * 0.28, uTilt.y * 0.20, 2.75);
    vec3 rd = normalize(vec3(uv * 1.18, -1.65));

    // Bounding sphere early-out for blazing 60fps OLED black pixels
    float b = dot(ro, rd);
    float c = dot(ro, ro) - 1.65 * 1.65;
    float disc = b * b - c;

    if (disc > 0.0) {
      float t = max(0.2, -b - sqrt(disc));
      float tMax = -b + sqrt(disc);
      bool hit = false;
      vec3 pos = ro;

      for (int i = 0; i < 58; i++) {
        pos = ro + rd * t;
        float d = map(pos);
        if (d < 0.0022) { hit = true; break; }
        t += d;
        if (t > tMax) break;
      }

      if (hit) {
        vec3 N = calcNormal(pos);
        vec3 V = -rd;
        vec3 R = reflect(-V, N);

        float ndv = clamp(dot(N, V), 0.0, 1.0);
        // Liquid obsidian-chrome Fresnel (deep glossy obsidian core + razor silver-mercury rim!)
        float fresnel = 0.14 + 0.86 * pow(1.0 - ndv, 2.35);
        float rimGlow = pow(1.0 - ndv, 3.6);

        // Quick 2-tap valley ambient occlusion for dramatic spike depth
        float ao = clamp(0.42 + 0.58 * (map(pos + N * 0.14) / 0.09), 0.14, 1.0);

        vec3 refl = studioEnv(R);

        // Subtle thin-film oil-slick metallic iridescence on grazing spike tips
        float iridPhase = (1.0 - ndv) * 4.2 + length(pos) * 2.4;
        vec3 irid = 0.5 + 0.5 * cos(iridPhase + vec3(0.0, 2.05, 4.1));
        vec3 rimTint = mix(vec3(0.95, 0.96, 1.0), irid, 0.26 + 0.18 * uPlaying);

        // Glossy pitch-black ferrofluid body + crisp studio chrome reflections + razor silver edge halo
        vec3 body = vec3(0.012, 0.014, 0.020) * ao;
        vec3 surf = body + refl * fresnel * rimTint * ao + vec3(0.78, 0.84, 0.96) * rimGlow * 0.46;

        // Sharp highlight sparkle on spike tips facing overhead light
        vec3 L1 = normalize(vec3(-0.55, 0.72, 0.65));
        vec3 H1 = normalize(L1 + V);
        float tipSpec = pow(max(0.0, dot(N, H1)), 96.0);
        surf += vec3(1.0, 0.98, 0.95) * tipSpec * 1.45 * ao;

        // Ultra-subtle edge anti-aliasing fade
        col = surf;
      }
    }

    // Minimal curved hair-thin battery arc tucked cleanly beneath the ferrofluid orb
    float arcR = 0.462;
    vec2 ap = uv - vec2(0.0, 0.0);
    float radD = abs(length(ap) - arcR);
    float ang = atan(ap.y, ap.x); // -pi..pi, bottom is -pi/2
    // Bottom symmetric 90-deg arc centered at -pi/2 (-3pi/4 .. -pi/4)
    float normArc = (ang - (-2.35619)) / 1.57079; // 0 left .. 1 right
    if (normArc >= 0.0 && normArc <= 1.0) {
      float line = smoothstep(0.0042, 0.001, radD);
      float filled = smoothstep(uBat + 0.005, uBat - 0.005, normArc);
      vec3 batCol = uBat < 0.2 ? vec3(1.0, 0.32, 0.25) : mix(vec3(0.82, 0.85, 0.90), vec3(1.0, 0.84, 0.56), uCharging * 0.6);
      col += vec3(0.14, 0.15, 0.18) * line * (1.0 - filled);
      col += batCol * line * filled * (0.82 + 0.18 * sin(uTime * 3.0) * uCharging);
    }

    // Filmic roll-off
    col = col / (1.0 + col * 0.18);
    fragColor = vec4(col, 1.0);
  }`;

  AT.register({
    id: 'ferro',
    name: 'FERRO',
    zh: '磁流体雕塑',
    tag: '3D RAYMARCHED FERROFLUID · WEBGL2',
    desc: '纯黑 OLED 虚空中悬浮一颗实时 3D 光线步进渲染的液态黑铬磁流体雕塑：播放音乐时表面瞬间竖起尖锐的 Rosensweig 磁尖峰随节拍律动，充电时外围液态水银滴被磁场牵引吸入融合。',
    hint: '直接轻触左侧 3D 磁流体球体可击发液态涟漪并切换播放/暂停',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#000;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      // Right-column monumental pure-OLED typography + minimal music control
      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;right:6.2%;top:8.5%;bottom:9.5%;width:38%;
        display:flex;flex-direction:column;justify-content:space-between;align-items:flex-end;
        text-align:right;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div style="display:flex;align-items:center;gap:1.5cqw;font-size:3.0cqh;font-weight:400;letter-spacing:0.16em;color:rgba(255,255,255,0.42);font-variant-numeric:tabular-nums;">
          <span class="fr-date"></span>
          <span style="opacity:0.35">·</span>
          <span class="fr-bat" style="display:inline-flex;align-items:center;gap:0.4cqw;color:rgba(255,255,255,0.72)"></span>
        </div>

        <div class="fr-clock" style="
          display:flex;flex-direction:column;align-items:flex-end;
          font-variant-numeric:tabular-nums;line-height:0.84;
          letter-spacing:-0.055em;
        ">
          <div class="fr-hh" style="
            font-size:35cqh;font-weight:500;
            background:linear-gradient(180deg,#FFFFFF 0%,#D8DCE4 100%);
            -webkit-background-clip:text;-webkit-text-fill-color:transparent;
          "></div>
          <div class="fr-mm" style="
            font-size:35cqh;font-weight:200;
            background:linear-gradient(180deg,#E8EBF0 0%,#7F8694 100%);
            -webkit-background-clip:text;-webkit-text-fill-color:transparent;
          "></div>
        </div>

        <div style="display:flex;align-items:center;gap:1.8cqw;pointer-events:auto;">
          <div style="line-height:1.25;">
            <div class="fr-title" style="font-size:3.6cqh;font-weight:400;letter-spacing:-0.01em;color:rgba(255,255,255,0.88)"></div>
            <div class="fr-artist" style="font-size:2.7cqh;font-weight:300;color:rgba(255,255,255,0.40)"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.6cqw;">
            <button data-act="prev" style="background:none;border:none;color:rgba(255,255,255,0.48);width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.prev}</button>
            <button data-act="play" style="background:rgba(255,255,255,0.10);border:1px solid rgba(255,255,255,0.14);color:#fff;width:6.8cqh;height:6.8cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.pause}</button>
            <button data-act="next" style="background:none;border:none;color:rgba(255,255,255,0.48);width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.fr-date');
      const elBat = ui.querySelector('.fr-bat');
      const elHH = ui.querySelector('.fr-hh');
      const elMM = ui.querySelector('.fr-mm');
      const elTitle = ui.querySelector('.fr-title');
      const elArtist = ui.querySelector('.fr-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');

      let pulse = 0;
      const fireShock = () => { pulse = 1.0; };

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); fireShock(); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); fireShock(); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); fireShock(); });

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', (e) => {
          const r = canvas.getBoundingClientRect();
          if ((e.clientX - r.left) / Math.max(1, r.width) < 0.62) {
            AT.togglePlay();
            fireShock();
          }
        });
      }

      const gl = canvas.getContext('webgl2', { antialias: false, alpha: false, powerPreference: 'high-performance' });
      let prog = null, quad = null, uni = {};
      if (gl) {
        prog = AT.createGLProgram(gl, AT.FULLSCREEN_VERT, FRAG);
        quad = AT.createQuadVAO(gl, prog);
        ['uRes', 'uTime', 'uEnergy', 'uBass', 'uBands', 'uPlaying', 'uCharging', 'uBat', 'uWatts', 'uPulse', 'uTilt', 'uAccent']
          .forEach((n) => { uni[n] = gl.getUniformLocation(prog, n); });
      }

      function hexToVec3(hex) {
        const v = parseInt(hex.slice(1), 16);
        return [((v >> 16) & 255) / 255, ((v >> 8) & 255) / 255, (v & 255) / 255];
      }

      let smoothPlay = 1;
      let lastPlay = null;
      let lastTitle = '';

      return {
        tick(s) {
          const rect = canvas.getBoundingClientRect();
          // Raymarcher at slightly moderated DPR (up to 1.5x) stays locked 60fps everywhere & razor sharp
          const scale = Math.min(ctx.dpr, 1.5);
          const cw = Math.max(2, Math.round(rect.width * scale));
          const ch = Math.max(2, Math.round(rect.height * scale));
          if (canvas.width !== cw || canvas.height !== ch) {
            canvas.width = cw;
            canvas.height = ch;
          }

          smoothPlay = AT.lerp(smoothPlay, s.music ? 1 : 0, 1 - Math.exp(-s.dt * 5.0));
          pulse = Math.max(0, pulse - s.dt * 1.1);

          if (gl && prog) {
            gl.viewport(0, 0, cw, ch);
            gl.useProgram(prog);
            gl.bindVertexArray(quad.vao);
            gl.uniform2f(uni.uRes, cw, ch);
            gl.uniform1f(uni.uTime, s.t);
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform4f(uni.uBands, s.bands[1], s.bands[5], s.bands[9], s.bands[13]);
            gl.uniform1f(uni.uPlaying, smoothPlay);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uPulse, pulse);
            gl.uniform2f(uni.uTilt, s.tiltX, s.tiltY);
            const acc = hexToVec3(s.track.accent);
            gl.uniform3f(uni.uAccent, acc[0], acc[1], acc[2]);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const boltHtml = s.charging
            ? `<span style="width:2.6cqh;height:2.6cqh;display:inline-flex;color:#FFCA7A">${AT.ICONS.bolt}</span>`
            : '';
          elBat.innerHTML = `${boltHtml}${s.batPct}%`;
          elHH.textContent = s.hh;
          elMM.textContent = s.mm;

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
