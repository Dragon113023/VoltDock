/* FACE 05 · CORONA — Real-Time WebGL2 Volumetric Solar Eclipse & Atmospheric Light
 * Living multi-octave FBM coronal plasma streamers, dynamic 24h Kelvin atmospheric palette,
 * battery-encoded luminous chromosphere arc, diamond-ring orbiting seconds flare,
 * and ultra-pure hairline typography inside the pitch-black lunar umbra. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  const FRAG = `#version 300 es
  precision highp float;
  in vec2 vUv;
  out vec4 fragColor;

  uniform vec2 uRes;
  uniform float uTime;
  uniform float uSecFrac;   // 0..1 smooth seconds
  uniform float uDayFrac;   // 0..1 time of day (controls real atmospheric Kelvin palette)
  uniform float uBat;       // 0..1 chromosphere arc progress
  uniform float uCharging;  // 0 or 1
  uniform float uWatts;     // 0..1
  uniform float uEnergy;    // audio energy 0..1
  uniform float uBass;      // audio bass 0..1
  uniform vec2 uTilt;

  // Hash & smooth value noise for volumetric coronal plasma
  float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
  }

  float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(
      mix(hash(i + vec2(0.0, 0.0)), hash(i + vec2(1.0, 0.0)), u.x),
      mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
      u.y
    );
  }

  float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    mat2 m = mat2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
      v += a * noise(p);
      p = m * p * 2.04 + vec2(13.1, 7.7);
      a *= 0.5;
    }
    return v;
  }

  // Smooth 24-hour celestial Kelvin color palette
  void dayPalette(float df, out vec3 coreCol, out vec3 outerCol) {
    // 0.00 midnight, 0.25 dawn, 0.50 noon, 0.75 dusk, 1.00 midnight
    vec3 cNightCore = vec3(0.84, 0.88, 1.00);
    vec3 cNightOut  = vec3(0.38, 0.30, 0.96);

    vec3 cDawnCore  = vec3(1.00, 0.88, 0.76);
    vec3 cDawnOut   = vec3(0.96, 0.44, 0.34);

    vec3 cDayCore   = vec3(0.98, 0.96, 0.93);
    vec3 cDayOut    = vec3(0.32, 0.58, 1.00);

    vec3 cDuskCore  = vec3(1.00, 0.85, 0.58);
    vec3 cDuskOut   = vec3(0.98, 0.38, 0.12);

    float h = df * 24.0;
    if (h < 5.0) {
      coreCol = cNightCore; outerCol = cNightOut;
    } else if (h < 8.5) {
      float k = smoothstep(5.0, 8.5, h);
      coreCol = mix(cNightCore, cDawnCore, k);
      outerCol = mix(cNightOut, cDawnOut, k);
    } else if (h < 12.0) {
      float k = smoothstep(8.5, 12.0, h);
      coreCol = mix(cDawnCore, cDayCore, k);
      outerCol = mix(cDawnOut, cDayOut, k);
    } else if (h < 16.5) {
      coreCol = cDayCore; outerCol = cDayOut;
    } else if (h < 19.5) {
      float k = smoothstep(16.5, 19.5, h);
      coreCol = mix(cDayCore, cDuskCore, k);
      outerCol = mix(cDayOut, cDuskOut, k);
    } else if (h < 22.0) {
      float k = smoothstep(19.5, 22.0, h);
      coreCol = mix(cDuskCore, cNightCore, k);
      outerCol = mix(cDuskOut, cNightOut, k);
    } else {
      coreCol = cNightCore; outerCol = cNightOut;
    }
  }

  void main() {
    float aspect = uRes.x / max(1.0, uRes.y);
    vec2 p = (vUv - vec2(0.50, 0.525)) * vec2(aspect, 1.0);
    // Subtle parallax shift between solar corona behind and lunar disc in front
    vec2 sunP = p - uTilt * vec2(0.018, 0.014);
    vec2 moonP = p + uTilt * vec2(0.008, 0.006);

    float rMoon = 0.325;
    float dMoon = length(moonP);
    float dSun  = length(sunP);
    float ang   = atan(sunP.y, sunP.x);

    vec3 coreCol, outerCol;
    dayPalette(uDayFrac, coreCol, outerCol);

    // Pure infinite OLED black base
    vec3 col = vec3(0.0);

    // ---- Volumetric Billowing Coronal Plasma Streamers ----
    float distOut = max(0.0, dSun - rMoon * 0.96);
    float windSpeed = 0.14 + uCharging * (0.12 + uWatts * 0.18);
    // Seamless polar coordinates (using cos/sin of angle so zero seam at +-pi!)
    vec2 dir = normalize(sunP + 1e-5);
    vec2 flowUv = dir * 2.4 - dir * (uTime * windSpeed) + vec2(uTime * 0.03, -uTime * 0.02);
    float n1 = fbm(flowUv * 1.45 + vec2(dSun * 2.4, 0.0));
    float n2 = fbm(dir * 4.2 - dir * (uTime * windSpeed * 1.35) + vec2(n1 * 1.4));

    // Radial plasma filaments stretched softly outward (authentic solar magnetic plumes)
    float rays = 0.55 + 0.45 * sin(ang * 3.0 + n1 * 4.2 + uTime * 0.12);
    float fineRays = 0.65 + 0.35 * cos(ang * 9.0 - n2 * 5.0);
    float breath = 1.0 + uBass * 0.16 + uEnergy * 0.08 + uCharging * 0.06 * sin(uTime * 2.2);

    // Multi-scale exponential atmospheric corona falloff
    float innerCorona = exp(-distOut * 11.5) * (0.85 + 0.35 * n2) * breath;
    float midCorona   = exp(-distOut * 4.4) * (0.45 + 0.72 * n1 * rays) * breath;
    float outerPlume  = exp(-distOut * 2.15) * pow(n1 * fineRays, 1.45) * 0.52 * breath;

    // Subtle horizontal equatorial solar streamer elongation (authentic NASA eclipse silhouette!)
    float eqStretch = 0.78 + 0.32 * pow(abs(dir.x), 1.6);
    vec3 coronaCol = coreCol * innerCorona * 1.15
                   + mix(coreCol, outerCol, 0.55) * midCorona * 0.78 * eqStretch
                   + outerCol * outerPlume * 0.85 * eqStretch;

    // ---- Battery-Encoded Luminous Chromosphere Rim Arc (0% -> 360 deg from 12 o'clock) ----
    // Angle clockwise from 12 o'clock (0..1)
    float cwFrac = fract((0.25 - atan(moonP.y, moonP.x) / 6.2831853));
    float inBatArc = smoothstep(uBat + 0.008, uBat - 0.004, cwFrac);
    float rimDist = abs(dMoon - (rMoon + 0.006));
    float chromoCore = exp(-rimDist * 190.0) * inBatArc;
    float chromoHalo = exp(-rimDist * 38.0) * inBatArc * 0.42;
    vec3 batRimCol = uBat < 0.20 ? vec3(1.0, 0.30, 0.22) : mix(coreCol, vec3(1.0, 0.96, 0.88), 0.55);

    // Subtle uncharged dark-side limb whisper so eclipse circle always reads cleanly
    float faintRim = exp(-rimDist * 140.0) * 0.24;

    // ---- Diamond-Ring Seconds Starburst Orbiting Along the Eclipse Limb ----
    float secAng = 1.5707963 - uSecFrac * 6.2831853; // clockwise from 12 o'clock
    vec2 flarePos = vec2(cos(secAng), sin(secAng)) * (rMoon + 0.004);
    vec2 fp = moonP - flarePos;
    float fDist = length(fp);

    // Bright diamond core + soft radial bloom
    float diamondCore = exp(-fDist * 52.0) * 1.85 + exp(-fDist * 13.0) * 0.52;
    // Crisp 4-point + diagonal optical diffraction spikes
    float s1 = exp(-abs(fp.x) * 145.0) * exp(-abs(fp.y) * 9.5);
    float s2 = exp(-abs(fp.y) * 145.0) * exp(-abs(fp.x) * 9.5);
    vec2 dfp = vec2(fp.x + fp.y, fp.x - fp.y) * 0.7071;
    float s3 = exp(-abs(dfp.x) * 175.0) * exp(-abs(dfp.y) * 14.0);
    float s4 = exp(-abs(dfp.y) * 175.0) * exp(-abs(dfp.x) * 14.0);
    float spikes = (s1 + s2) * 0.65 + (s3 + s4) * 0.32;

    vec3 diamondCol = mix(coreCol, vec3(1.0, 0.99, 0.97), 0.72) * (diamondCore + spikes * 1.15);

    // Combine sky corona (occluded cleanly inside pitch-black lunar umbra!)
    float outsideMoon = smoothstep(rMoon - 0.004, rMoon + 0.004, dMoon);
    col += coronaCol * outsideMoon;
    col += batRimCol * (chromoCore * 1.25 + chromoHalo) + coreCol * faintRim;
    // Diamond-ring flare naturally blooms slightly over the dark moon edge (real optical lens bloom!)
    col += diamondCol * (0.45 + 0.55 * outsideMoon);

    // Filmic HDR tone mapping preserving deep pure #000000 OLED black
    col = 1.0 - exp(-col * 1.18);
    // Clamp ultra-low dust to true #000000 for OLED battery savings
    col = max(vec3(0.0), col - 0.003);

    fragColor = vec4(col, 1.0);
  }`;

  AT.register({
    id: 'corona',
    name: 'CORONA',
    zh: '日冕时刻',
    tag: 'VOLUMETRIC ECLIPSE · WEBGL2',
    desc: '纯黑 OLED 宇宙中的实时体积日冕日食：日冕色温随 24 小时自然天色平滑演变（晨曦玫瑰金 → 正午钻银 → 暮色熔琥珀 → 午夜靛紫），电量直接化作日轮边缘辉光弧，秒钟化作绕轨滑动的钻石环星芒。',
    hint: '轻触日食中心可切换「纯粹禅境 / 极简音乐条」· 拖动底部时间轴预览全天日冕色温',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#000;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      // Pure hairline typography centered inside the pitch-black lunar umbra (21:1 OLED contrast)
      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;inset:0;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
        color:#FBFBF8;
      `;
      ui.innerHTML = `
        <div class="cor-center" style="
          position:absolute;left:50%;top:47.5%;transform:translate(-50%,-50%);
          display:flex;flex-direction:column;align-items:center;justify-content:center;
          text-align:center;
        ">
          <div class="cor-date" style="font-size:2.9cqh;font-weight:400;letter-spacing:0.22em;color:rgba(255,255,255,0.44);margin-bottom:1.6cqh;"></div>
          <div class="cor-time" style="
            font-size:18.6cqh;font-weight:200;letter-spacing:-0.035em;line-height:0.95;
            font-variant-numeric:tabular-nums;color:rgba(255,255,255,0.97);
          "></div>
          <div class="cor-bat" style="
            font-size:3.0cqh;font-weight:400;letter-spacing:0.14em;
            color:rgba(255,255,255,0.58);margin-top:2.0cqh;
            display:inline-flex;align-items:center;gap:0.45cqw;font-variant-numeric:tabular-nums;
          "></div>
        </div>

        <div class="cor-music" style="
          position:absolute;left:50%;bottom:5.2%;transform:translateX(-50%);
          display:flex;align-items:center;gap:1.8cqw;
          text-shadow:0 1px 12px rgba(0,0,0,0.92), 0 0 24px rgba(0,0,0,0.85);
          pointer-events:auto;transition:opacity .35s ease,transform .35s ease;
        ">
          <button data-act="prev" style="background:none;border:none;color:rgba(255,255,255,0.58);width:4.8cqh;height:4.8cqh;padding:0.9cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.prev}</button>
          <button data-act="play" style="background:none;border:none;color:rgba(255,255,255,0.94);width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.pause}</button>
          <button data-act="next" style="background:none;border:none;color:rgba(255,255,255,0.58);width:4.8cqh;height:4.8cqh;padding:0.9cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.next}</button>
          <span style="width:1px;height:2.8cqh;background:rgba(255,255,255,0.22)"></span>
          <div style="display:flex;align-items:baseline;gap:0.9cqw;white-space:nowrap;">
            <span class="cor-title" style="font-size:3.2cqh;font-weight:400;color:rgba(255,255,255,0.90)"></span>
            <span class="cor-artist" style="font-size:2.6cqh;font-weight:300;color:rgba(255,255,255,0.58)"></span>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.cor-date');
      const elTime = ui.querySelector('.cor-time');
      const elBat = ui.querySelector('.cor-bat');
      const elMusic = ui.querySelector('.cor-music');
      const elTitle = ui.querySelector('.cor-title');
      const elArtist = ui.querySelector('.cor-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let zenMode = !!ctx.store.zenMode;
      const syncZen = () => {
        elMusic.style.opacity = zenMode ? '0' : '1';
        elMusic.style.pointerEvents = zenMode ? 'none' : 'auto';
        elMusic.style.transform = zenMode ? 'translate(-50%, 6px)' : 'translate(-50%, 0)';
      };
      syncZen();

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          zenMode = !zenMode;
          ctx.store.zenMode = zenMode;
          syncZen();
        });
      }

      const gl = canvas.getContext('webgl2', { antialias: true, alpha: false, powerPreference: 'high-performance' });
      let prog = null, quad = null, uni = {};
      if (gl) {
        prog = AT.createGLProgram(gl, AT.FULLSCREEN_VERT, FRAG);
        quad = AT.createQuadVAO(gl, prog);
        ['uRes', 'uTime', 'uSecFrac', 'uDayFrac', 'uBat', 'uCharging', 'uWatts', 'uEnergy', 'uBass', 'uTilt']
          .forEach((n) => { uni[n] = gl.getUniformLocation(prog, n); });
      }

      let lastPlay = null;
      let lastTitle = '';

      return {
        tick(s) {
          const rect = canvas.getBoundingClientRect();
          const cw = Math.max(2, Math.round(rect.width * ctx.dpr));
          const ch = Math.max(2, Math.round(rect.height * ctx.dpr));
          if (canvas.width !== cw || canvas.height !== ch) {
            canvas.width = cw;
            canvas.height = ch;
          }

          if (gl && prog) {
            gl.viewport(0, 0, cw, ch);
            gl.useProgram(prog);
            gl.bindVertexArray(quad.vao);
            gl.uniform2f(uni.uRes, cw, ch);
            gl.uniform1f(uni.uTime, s.t);
            gl.uniform1f(uni.uSecFrac, s.secF / 60);
            gl.uniform1f(uni.uDayFrac, s.dayFrac);
            gl.uniform1f(uni.uBat, s.bat);
            gl.uniform1f(uni.uCharging, s.charging ? 1.0 : 0.0);
            gl.uniform1f(uni.uWatts, AT.clamp(s.watts / 120, 0, 1));
            gl.uniform1f(uni.uEnergy, s.energy);
            gl.uniform1f(uni.uBass, s.bass);
            gl.uniform2f(uni.uTilt, s.tiltX, s.tiltY);
            gl.drawArrays(gl.TRIANGLES, 0, 6);
          }

          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          elTime.textContent = `${s.hh}:${s.mm}`;
          const bolt = s.charging
            ? `<span style="width:2.5cqh;height:2.5cqh;display:inline-flex;color:#FFCA7A">${AT.ICONS.bolt}</span>`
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
