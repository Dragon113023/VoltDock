/* VoltDock × Dala — Three Clock Faces strictly adhering to DESIGN.md
 * Upgraded Particle System:
 *  - True 3D Regular Square Pyramids (正四棱锥: 5 vertices, 8 edges, 4 triangular faces + 1 square base)
 *    tumbling in 3D space with depth-shaded front/back edges & crystalline facet sheen
 *  - Natural optical halo / bloom via pre-baked multi-stop radial glow sprites
 *    composited additively ('lighter') on pure #000000 void at 60fps
 *  - Strictly preserves Dala tokens: #000000 void, weight-400 -0.04em display,
 *    weight-200 ultra-light body, #ffb829 eyebrows, singular #8052ff pill CTA
 */
(function () {
  const { h, pad, clamp, lerp } = VD;

  const FONT = `'PPNeueMontreal', 'Inter', ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif`;
  const SPECTRUM = ['#8052ff', '#ffb829', '#15846e', '#e048b8', '#3b82f6', '#a78bfa', '#2dd4bf'];
  const WARM_SPEC = ['#ffb829', '#ff7a3d', '#e048b8', '#8052ff', '#ffb829'];
  const ALL_COLORS = [...new Set([...SPECTRUM, ...WARM_SPEC, '#ffffff'])];

  // Exact Regular Square Pyramid (正四棱锥: 1 apex + 4 square base vertices, centered at centroid)
  const PYR_V = [
    [ 0.00, -0.92,  0.00], // 0: apex
    [ 0.68,  0.36,  0.68], // 1: base front-right
    [-0.68,  0.36,  0.68], // 2: base front-left
    [-0.68,  0.36, -0.68], // 3: base back-left
    [ 0.68,  0.36, -0.68], // 4: base back-right
  ];
  const PYR_E = [
    [0, 1], [0, 2], [0, 3], [0, 4], // 4 lateral edges
    [1, 2], [2, 3], [3, 4], [4, 1], // 4 square base edges
  ];
  const PYR_F = [
    [0, 1, 2], [0, 2, 3], [0, 3, 4], [0, 4, 1], // 4 triangular lateral faces
    [1, 2, 3, 4],                                // 1 square base face
  ];

  // Parse hex -> "r,g,b"
  function hexRgb(hex) {
    const n = parseInt(hex.slice(1), 16);
    return `${(n >> 16) & 255},${(n >> 8) & 255},${n & 255}`;
  }

  // Pre-bake soft exponential-falloff radial glow sprites for buttery 60fps optical bloom
  const glowCache = {};
  function getGlowSprite(hex) {
    if (glowCache[hex]) return glowCache[hex];
    const sz = 96;
    const c = document.createElement('canvas');
    c.width = sz; c.height = sz;
    const g = c.getContext('2d');
    const rgb = hexRgb(hex);
    const half = sz / 2;
    const grad = g.createRadialGradient(half, half, 0, half, half, half);
    grad.addColorStop(0.00, `rgba(${rgb}, 0.42)`);
    grad.addColorStop(0.20, `rgba(${rgb}, 0.21)`);
    grad.addColorStop(0.48, `rgba(${rgb}, 0.07)`);
    grad.addColorStop(0.78, `rgba(${rgb}, 0.018)`);
    grad.addColorStop(1.00, `rgba(${rgb}, 0)`);
    g.fillStyle = grad;
    g.fillRect(0, 0, sz, sz);
    glowCache[hex] = c;
    return c;
  }
  ALL_COLORS.forEach(getGlowSprite);

  // Scratch buffer for 5 projected vertices (zero GC per frame)
  const P5 = [[0, 0, 0], [0, 0, 0], [0, 0, 0], [0, 0, 0], [0, 0, 0]];

  /**
   * Draw a true 3D Regular Square Pyramid (正四棱锥) with natural optical halo.
   * 5 vertices (apex + square base), 8 depth-shaded edges, 5 faceted faces.
   */
  function drawPyramid(ctx, x, y, r, rx, ry, rz, color, alpha, lw, haloScale) {
    if (alpha <= 0.015 || r < 0.8) return;
    const a = clamp(alpha, 0, 1);

    // 1. Natural luminous halo (additive optical bloom on pure black void)
    const hs = (haloScale || 3.4) * r;
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    ctx.globalAlpha = a * 0.54;
    ctx.drawImage(getGlowSprite(color), x - hs, y - hs, hs * 2, hs * 2);
    ctx.restore();

    // 2. Rotate & perspective-project 5 vertices
    const sx = Math.sin(rx), cx = Math.cos(rx);
    const sy = Math.sin(ry), cy = Math.cos(ry);
    const sz = Math.sin(rz), cz = Math.cos(rz);
    const fov = 3.6;

    for (let i = 0; i < 5; i++) {
      const vx = PYR_V[i][0], vy = PYR_V[i][1], vz = PYR_V[i][2];
      const y1 = vy * cx - vz * sx;
      const z1 = vy * sx + vz * cx;
      const x2 = vx * cy + z1 * sy;
      const z2 = -vx * sy + z1 * cy;
      const x3 = x2 * cz - y1 * sz;
      const y3 = x2 * sz + y1 * cz;
      const persp = fov / (fov - z2 * 0.65);
      P5[i][0] = x + x3 * r * persp;
      P5[i][1] = y + y3 * r * persp;
      P5[i][2] = z2;
    }

    // 3. Translucent crystalline facets (4 triangular sides + 1 square base)
    ctx.save();
    const rgb = hexRgb(color);
    for (let i = 0; i < 5; i++) {
      const f = PYR_F[i];
      let avgZ = 0;
      for (let k = 0; k < f.length; k++) avgZ += P5[f[k]][2];
      avgZ /= f.length;
      const p0 = P5[f[0]], p1 = P5[f[1]], p2 = P5[f[2]];
      const area = (p1[0] - p0[0]) * (p2[1] - p0[1]) - (p1[1] - p0[1]) * (p2[0] - p0[0]);
      if (avgZ > -0.22) {
        const isBase = i === 4;
        const shade = clamp((isBase ? 0.05 : 0.07) + (avgZ + 0.32) * 0.13 + (area > 0 ? 0.045 : 0), 0.035, 0.24);
        ctx.beginPath();
        ctx.moveTo(p0[0], p0[1]);
        for (let k = 1; k < f.length; k++) ctx.lineTo(P5[f[k]][0], P5[f[k]][1]);
        ctx.closePath();
        ctx.fillStyle = `rgba(${rgb}, ${(shade * a).toFixed(3)})`;
        ctx.fill();
      }
    }

    // 4. Depth-shaded 8 wireframe edges (4 lateral + 4 square base edges)
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    for (let i = 0; i < 8; i++) {
      const p0 = P5[PYR_E[i][0]], p1 = P5[PYR_E[i][1]];
      const midZ = (p0[2] + p1[2]) * 0.5;
      const depthK = clamp(0.36 + (midZ + 1) * 0.39, 0.32, 1.0);
      ctx.beginPath();
      ctx.moveTo(p0[0], p0[1]);
      ctx.lineTo(p1[0], p1[1]);
      ctx.strokeStyle = color;
      ctx.globalAlpha = a * depthK;
      ctx.lineWidth = lw * (0.70 + (midZ + 1) * 0.24);
      ctx.stroke();
    }

    // 5. Specular pinpoint glint on the apex (or closest front vertex)
    if (r >= 3.0 && a > 0.35) {
      let hi = 0;
      if (P5[0][2] < -0.1) {
        for (let i = 1; i < 5; i++) if (P5[i][2] > P5[hi][2]) hi = i;
      }
      ctx.globalCompositeOperation = 'lighter';
      ctx.fillStyle = '#ffffff';
      ctx.globalAlpha = a * 0.48;
      ctx.beginPath();
      ctx.arc(P5[hi][0], P5[hi][1], Math.max(0.75, lw * 0.68), 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();
  }

  // Shared Dala SVG angular logo mark (faceted tetrahedral prism icon — only place gradient is used)
  function dalaLogo(idPrefix) {
    return h('span', {
      class: 'dl-logo',
      html: `<svg viewBox="0 0 24 24" aria-hidden="true"><defs><linearGradient id="${idPrefix}-lg" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#8052ff"/><stop offset="100%" stop-color="#15846e"/></linearGradient></defs><polygon points="12,2 22,19 12,15" fill="url(#${idPrefix}-lg)" opacity="0.95"/><polygon points="12,2 2,19 12,15" fill="#8052ff" opacity="0.55"/><polygon points="2,19 22,19 12,15" fill="#15846e" opacity="0.72"/><path d="M12,2 L22,19 L2,19 Z M12,2 L12,15 L22,19 M12,15 L2,19" fill="none" stroke="#ffffff" stroke-opacity="0.35" stroke-width="0.7"/></svg><span>DALA</span>`,
    });
  }

  // Keep canvas crisp at container size * DPR
  function syncCanvas(canvas) {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = Math.max(1, Math.round(canvas.clientWidth * dpr));
    const hgt = Math.max(1, Math.round(canvas.clientHeight * dpr));
    if (canvas.width !== w || canvas.height !== hgt) {
      canvas.width = w;
      canvas.height = hgt;
    }
    return { w, h: hgt, dpr };
  }

  // Shared base rules for all 3 Dala faces (pure void, font features, pill, ghost, dots)
  VD.css('dala-shared', `
    .dl-face{background:#000000;color:#ffffff;font-family:${FONT};font-feature-settings:"ss01" on;user-select:none;-webkit-user-select:none}
    .dl-face canvas.dl-bg{position:absolute;inset:0;width:100%;height:100%;display:block}
    .dl-logo{display:inline-flex;align-items:center;gap:1.4cqh;font-size:3.1cqh;font-weight:600;letter-spacing:.08em;color:#ffffff;text-transform:uppercase}
    .dl-logo svg{width:3.8cqh;height:3.8cqh;display:block}
    .dl-eyebrow{font-size:2.9cqh;font-weight:600;letter-spacing:.025em;text-transform:uppercase;color:#ffb829;line-height:1.2}
    .dl-body{font-size:3.8cqh;font-weight:200;line-height:1.48;color:#bdbdbd;letter-spacing:0}
    .dl-body strong{font-weight:200;color:#ffffff}
    .dl-pill{display:inline-flex;align-items:center;justify-content:center;gap:1.2cqh;background:#8052ff;color:#ffffff;border:none;border-radius:9999px;padding:2.4cqh 3.2cqw;font-family:${FONT};font-size:2.7cqh;font-weight:600;letter-spacing:.025em;text-transform:uppercase;line-height:1;transition:transform .22s cubic-bezier(.2,.8,.2,1),opacity .2s}
    .dl-pill:active{transform:scale(.95)}
    .dl-ghost{background:none;border:none;padding:0;font-family:${FONT};font-size:2.8cqh;font-weight:600;letter-spacing:.025em;text-transform:uppercase;color:#9a9a9a;transition:color .22s}
    .dl-ghost.on,.dl-ghost:hover{color:#ffffff}
    .dl-dots{display:inline-flex;align-items:center;gap:1.8cqh}
    .dl-dot{width:1.8cqh;height:1.8cqh;border-radius:9999px;background:#3a3a3d;transition:background .25s,transform .25s}
    .dl-dot.on{background:#8052ff;transform:scale(1.18)}
  `);

  /* =========================================================================
   * FACE 01 · DALA CONSTELLATION SPLIT (智域星云)
   * Hero two-column asymmetric split: monolithic left typography on pure void
   * + right organic brain-silhouette constellation of 3D luminous tetrahedra.
   * ========================================================================= */
  VD.register({
    id: 'dala-constellation',
    name: 'Dala 01 · 智域星云',
    mount(root, ctx) {
      root.classList.add('dl-face');
      VD.css('dala-constellation', `
        .f-dala-constellation .ui{position:relative;z-index:2;width:100%;height:100%;padding:7cqh 5.5cqw;display:flex;flex-direction:column;justify-content:space-between;pointer-events:none}
        .f-dala-constellation .top{display:flex;align-items:center;justify-content:space-between;width:46cqw;pointer-events:auto}
        .f-dala-constellation .nav{display:flex;gap:2.6cqw;align-items:center}
        .f-dala-constellation .hero{width:48cqw;margin-top:auto;margin-bottom:auto;pointer-events:auto}
        .f-dala-constellation .time{font-size:35cqh;font-weight:400;line-height:.88;letter-spacing:-.04em;color:#ffffff;margin-top:2.4cqh;white-space:nowrap;display:flex;align-items:baseline}
        .f-dala-constellation .time .sep{color:#8052ff;display:inline-block;width:.22em;text-align:center;transition:opacity .35s}
        .f-dala-constellation .time .sec{font-size:8.5cqh;font-weight:200;letter-spacing:-.02em;color:#9a9a9a;margin-left:1.2cqw;min-width:3.2cqw}
        .f-dala-constellation .copy{margin-top:3.2cqh;max-width:40cqw}
        .f-dala-constellation .foot{display:flex;align-items:center;gap:3cqw;pointer-events:auto}
        .f-dala-constellation .hit-cloud{position:absolute;right:0;top:0;width:54cqw;height:100%;z-index:1}
      `);

      const canvas = h('canvas', { class: 'dl-bg' });
      const hitCloud = h('div', { class: 'hit-cloud' });

      const g24 = h('button', { class: 'dl-ghost on', type: 'button' }, '24H');
      const gSec = h('button', { class: 'dl-ghost', type: 'button' }, 'SEC');
      const top = h('div', { class: 'top' }, [dalaLogo('d1'), h('div', { class: 'nav' }, [g24, gSec])]);

      const eye = h('div', { class: 'dl-eyebrow' }, 'CHARGING · LIVE TELEMETRY');
      const hhEl = h('span', {}, '00');
      const sepEl = h('span', { class: 'sep' }, ':');
      const mmEl = h('span', {}, '00');
      const secEl = h('span', { class: 'sec' }, '');
      const timeEl = h('div', { class: 'time' }, [hhEl, sepEl, mmEl, secEl]);
      const copyEl = h('div', { class: 'dl-body copy' }, '');
      const hero = h('div', { class: 'hero' }, [eye, timeEl, copyEl]);

      const pill = h('button', { class: 'dl-pill', type: 'button' }, 'NEXT INSIGHT');
      const dots = [0, 1, 2].map((i) => h('span', { class: 'dl-dot' + (i === 0 ? ' on' : '') }));
      const foot = h('div', { class: 'foot' }, [pill, h('div', { class: 'dl-dots' }, dots)]);

      root.append(canvas, hitCloud, h('div', { class: 'ui' }, [top, hero, foot]));

      // 132 3D tetrahedra forming the organic brain constellation + 30 ambient void tetrahedra
      const rng = VD.rng(202601);
      const pts = [];
      for (let i = 0; i < 132; i++) {
        const lobe = i % 10 === 0 ? 2 : (i % 2);
        let bx, by;
        const a = rng() * Math.PI * 2;
        const rad = Math.pow(rng(), 0.56);
        if (lobe === 0) {
          bx = -0.17 + Math.cos(a) * 0.34 * rad;
          by = -0.05 + Math.sin(a) * 0.37 * rad - Math.abs(Math.cos(a)) * 0.04;
        } else if (lobe === 1) {
          bx = 0.16 + Math.cos(a) * 0.35 * rad;
          by = -0.02 + Math.sin(a) * 0.35 * rad + Math.sin(a * 2) * 0.04;
        } else {
          bx = (rng() - 0.5) * 0.32;
          by = 0.24 + rng() * 0.17;
        }
        const dist = Math.hypot(bx, by);
        pts.push({
          bx, by, dist,
          x: bx, y: by,
          r: 0.015 + rng() * 0.020,
          rx: rng() * Math.PI * 2, ry: rng() * Math.PI * 2, rz: rng() * Math.PI * 2,
          sx: (rng() - 0.5) * 0.9, sy: (rng() - 0.5) * 1.1, sz: (rng() - 0.5) * 0.7,
          phase: rng() * Math.PI * 2,
          ci: Math.floor(rng() * SPECTRUM.length),
          threshold: clamp(dist / 0.52, 0.04, 0.98),
          ambient: false,
        });
      }
      for (let i = 0; i < 30; i++) {
        pts.push({
          bx: rng() * 2 - 1,
          by: rng() * 2 - 1,
          dist: 1,
          x: rng() * 2 - 1, y: rng() * 2 - 1,
          r: 0.011 + rng() * 0.014,
          rx: rng() * Math.PI * 2, ry: rng() * Math.PI * 2, rz: rng() * Math.PI * 2,
          sx: (rng() - 0.5) * 0.5, sy: (rng() - 0.5) * 0.6, sz: (rng() - 0.5) * 0.4,
          phase: rng() * Math.PI * 2,
          ci: Math.floor(rng() * SPECTRUM.length),
          threshold: 0,
          ambient: true,
        });
      }

      let is12 = ctx.store.is12 || 0;
      let showSec = ctx.store.showSec || 0;
      let infoIdx = ctx.store.infoIdx || 0;
      let pulseT = -10;
      let touchPt = null;

      function syncButtons() {
        g24.textContent = is12 ? '12H' : '24H';
        g24.classList.toggle('on', true);
        gSec.classList.toggle('on', !!showSec);
        dots.forEach((d, i) => d.classList.toggle('on', i === infoIdx));
        pill.textContent = ['NEXT INSIGHT', 'AUDIO VIEW', 'POWER VIEW'][infoIdx];
      }
      syncButtons();

      ctx.tap(g24, () => { ctx.store.is12 = is12 = 1 - is12; syncButtons(); ctx.vib(); });
      ctx.tap(timeEl, () => { ctx.store.is12 = is12 = 1 - is12; syncButtons(); ctx.vib(); });
      ctx.tap(gSec, () => { ctx.store.showSec = showSec = 1 - showSec; syncButtons(); ctx.vib(); });
      ctx.tap(pill, () => {
        ctx.store.infoIdx = infoIdx = (infoIdx + 1) % 3;
        pulseT = performance.now() / 1000;
        syncButtons();
        ctx.vib();
        ctx.toast(['电量洞察', '温控与日程', '当前声景'][infoIdx]);
      });
      dots.forEach((d, i) => ctx.tap(d, () => {
        ctx.store.infoIdx = infoIdx = i;
        pulseT = performance.now() / 1000;
        syncButtons();
        ctx.vib();
      }));
      ctx.tap(hitCloud, (e) => {
        const rect = canvas.getBoundingClientRect();
        touchPt = {
          nx: (e.clientX - rect.left) / rect.width,
          ny: (e.clientY - rect.top) / rect.height,
          t: performance.now() / 1000,
        };
        pulseT = touchPt.t;
        ctx.vib();
      });

      const g = canvas.getContext('2d');
      return {
        tick(s) {
          const { w, h: ch, dpr } = syncCanvas(canvas);
          g.clearRect(0, 0, w, ch);

          hhEl.textContent = is12 ? pad(s.h12) : s.hh;
          mmEl.textContent = s.mi;
          sepEl.style.opacity = s.charging ? (0.45 + 0.55 * Math.abs(Math.sin(s.t * (1.2 + s.watts / 25)))) : (s.s % 2 ? 0.35 : 0.95);
          secEl.textContent = showSec ? s.ss : (is12 ? s.p : '');

          const hot = s.temp >= 38;
          if (s.lowBat) {
            eye.textContent = `LOW POWER · ${s.batPct}% REMAINING`;
            eye.style.color = '#ffb829';
          } else if (hot) {
            eye.textContent = `THERMAL WATCH · ${s.temp.toFixed(1)}°C`;
            eye.style.color = '#ffb829';
          } else if (s.charging) {
            eye.textContent = s.full ? `FULLY CHARGED · 100%` : `CHARGING · ${s.watts.toFixed(1)}W · ${s.batPct}%`;
            eye.style.color = '#ffb829';
          } else {
            eye.textContent = `STANDBY · ${s.batPct}% · ${s.weekEn} ${pad(s.day)}`;
            eye.style.color = '#9a9a9a';
          }

          if (infoIdx === 0) {
            copyEl.innerHTML = s.charging
              ? (s.full
                ? `<strong>Battery full.</strong> Pyramid constellation at equilibrium.`
                : `<strong>${s.batPct}% charged</strong> at ${s.watts.toFixed(1)}W. Full in approx. ${s.etaMin} min.`)
              : `<strong>Unplugged at ${s.batPct}%.</strong> ${s.lowBat ? 'Connect power to restore constellation.' : `Battery steady at ${s.temp.toFixed(1)}°C.`}`;
          } else if (infoIdx === 1) {
            copyEl.innerHTML = `<strong>${s.year}.${pad(s.month)}.${pad(s.day)} · ${s.weekZh}</strong>. Cell temperature ${s.temp.toFixed(1)}°C · Alarm ${s.alarm}.`;
          } else {
            copyEl.innerHTML = s.music
              ? `<strong>Now playing</strong> ${s.track.title} — ${s.track.artist}. Field synced to audio.`
              : `<strong>Silent studio.</strong> Ambient light ${Math.round(s.light * 100)}% · ${s.weather.c} ${s.weather.t}°C.`;
          }

          const cx = w * 0.72 + s.tilt * w * 0.03;
          const cy = ch * 0.50;
          const scale = Math.min(w * 0.44, ch * 0.90);
          const nowS = performance.now() / 1000;
          const waveAge = nowS - pulseT;
          const speed = s.charging ? (0.8 + s.watts / 18) : 0.25;
          const rotRate = s.charging ? (0.75 + s.watts / 35) : 0.3;
          const nightDim = s.night ? 0.46 : 1;
          const lw = Math.max(0.85, 1.15 * dpr);

          for (let i = 0; i < pts.length; i++) {
            const p = pts[i];
            if (p.ambient) {
              const ax = (p.bx * 0.5 + 0.5) * w + Math.sin(s.t * 0.25 + p.phase) * w * 0.015 + s.tilt * w * 0.05;
              const ay = (p.by * 0.5 + 0.5) * ch + Math.cos(s.t * 0.2 + p.phase) * ch * 0.025;
              const col = hot && i % 3 === 0 ? '#ffb829' : SPECTRUM[p.ci];
              drawPyramid(
                g, ax, ay, p.r * scale * 0.85,
                p.rx + s.t * p.sx, p.ry + s.t * p.sy, p.rz + s.t * p.sz,
                col, 0.26 * nightDim, lw * 0.85, 3.6
              );
              continue;
            }

            const breathe = 1 + (s.music ? 0.055 * Math.sin(s.t * 3.1 + p.phase) : 0.02 * Math.sin(s.t * 1.1 + p.phase));
            const chargePull = s.charging ? Math.sin(s.t * speed - p.dist * 7) * 0.022 : 0;
            let tx = p.bx * (breathe + chargePull);
            let ty = p.by * (breathe + chargePull);

            let boostAlpha = 0;
            if (waveAge >= 0 && waveAge < 1.6) {
              const waveR = waveAge * 0.65;
              const diff = Math.abs(p.dist - waveR);
              if (diff < 0.14) {
                const k = (1 - diff / 0.14) * (1 - waveAge / 1.6);
                const dir = Math.atan2(p.by, p.bx);
                tx += Math.cos(dir) * k * 0.12;
                ty += Math.sin(dir) * k * 0.12;
                boostAlpha = k * 0.45;
              }
            }
            if (touchPt && nowS - touchPt.t < 1.4) {
              const px = cx + tx * scale;
              const py = cy + ty * scale;
              const dx = px - touchPt.nx * w;
              const dy = py - touchPt.ny * ch;
              const d = Math.hypot(dx, dy) / scale;
              if (d < 0.35 && d > 0.001) {
                const f = (1 - d / 0.35) * (1 - (nowS - touchPt.t) / 1.4) * 0.16;
                tx += (dx / (d * scale)) * f;
                ty += (dy / (d * scale)) * f;
              }
            }

            p.x = lerp(p.x, tx, 0.12);
            p.y = lerp(p.y, ty, 0.12);

            const px = cx + p.x * scale;
            const py = cy + p.y * scale;
            const lit = p.threshold <= Math.max(0.12, s.bat);
            const alpha = (lit ? 0.88 : 0.16) * nightDim + boostAlpha;
            const palette = hot ? WARM_SPEC : SPECTRUM;
            const col = s.lowBat ? (i % 4 === 0 ? '#ffb829' : '#8052ff') : palette[p.ci % palette.length];
            const sz = p.r * scale * (lit ? (1 + boostAlpha * 0.45) : 0.72);
            drawPyramid(
              g, px, py, sz,
              p.rx + s.t * p.sx * rotRate,
              p.ry + s.t * p.sy * rotRate,
              p.rz + s.t * p.sz * rotRate,
              col, alpha, lw, lit ? 3.5 : 2.2
            );
          }

          root.style.opacity = s.night ? '0.86' : '1';
        },
      };
    },
  });

  /* =========================================================================
   * FACE 02 · DALA ORBITAL CHRONO (轨道日晷)
   * Reversed zigzag split: left procedural orbital dial of 60 tumbling 3D
   * regular tetrahedra + glowing crystalline needle hands + orbiting spark.
   * ========================================================================= */
  VD.register({
    id: 'dala-orbital',
    name: 'Dala 02 · 轨道日晷',
    mount(root, ctx) {
      root.classList.add('dl-face');
      VD.css('dala-orbital', `
        .f-dala-orbital .hit-dial{position:absolute;left:0;top:0;width:48cqw;height:100%;z-index:2}
        .f-dala-orbital .right{position:absolute;right:5.5cqw;top:7cqh;bottom:7cqh;width:46cqw;z-index:2;display:flex;flex-direction:column;justify-content:space-between}
        .f-dala-orbital .rtop{display:flex;align-items:center;justify-content:space-between}
        .f-dala-orbital .modes{display:flex;gap:2.4cqw}
        .f-dala-orbital .mid{margin:auto 0}
        .f-dala-orbital .num{font-size:32cqh;font-weight:400;line-height:.88;letter-spacing:-.04em;color:#ffffff;margin-top:2cqh;white-space:nowrap}
        .f-dala-orbital .sub{margin-top:2.8cqh;max-width:42cqw}
        .f-dala-orbital .rbot{display:flex;align-items:center;justify-content:space-between}
      `);

      const canvas = h('canvas', { class: 'dl-bg' });
      const hitDial = h('div', { class: 'hit-dial' });

      const modeNames = ['ORBIT', 'VORTEX', 'ARC'];
      const modeBtns = modeNames.map((m, i) => h('button', { class: 'dl-ghost' + (i === 0 ? ' on' : ''), type: 'button' }, m));
      const rtop = h('div', { class: 'rtop' }, [dalaLogo('d2'), h('div', { class: 'modes' }, modeBtns)]);

      const eye = h('div', { class: 'dl-eyebrow' }, '');
      const num = h('div', { class: 'num' }, '00:00');
      const sub = h('div', { class: 'dl-body sub' }, '');
      const mid = h('div', { class: 'mid' }, [eye, num, sub]);

      const pill = h('button', { class: 'dl-pill', type: 'button' }, 'START 25M FOCUS');
      const dots = [0, 1].map((i) => h('span', { class: 'dl-dot' + (i === 0 ? ' on' : '') }));
      const rbot = h('div', { class: 'rbot' }, [pill, h('div', { class: 'dl-dots' }, dots)]);

      root.append(canvas, hitDial, h('div', { class: 'right' }, [rtop, mid, rbot]));

      const rng = VD.rng(202602);
      const ring = Array.from({ length: 60 }, (_, i) => ({
        i, x: 0, y: 0,
        ci: i % SPECTRUM.length,
        rx: rng() * Math.PI * 2, ry: rng() * Math.PI * 2,
        sx: 0.35 + rng() * 0.5, sy: 0.4 + rng() * 0.6,
      }));
      const sparks = Array.from({ length: 18 }, () => ({
        a: rng() * Math.PI * 2,
        d: 0.45 + rng() * 0.55,
        ci: Math.floor(rng() * SPECTRUM.length),
        sp: 0.25 + rng() * 0.4,
        rx: rng() * Math.PI * 2, ry: rng() * Math.PI * 2,
      }));
      const amb = Array.from({ length: 22 }, () => ({
        nx: rng(), ny: rng(),
        r: 0.011 + rng() * 0.013,
        rx: rng() * Math.PI * 2, ry: rng() * Math.PI * 2, rz: rng() * Math.PI * 2,
        ci: Math.floor(rng() * SPECTRUM.length),
      }));

      let geomMode = ctx.store.geomMode || 0;
      let focusStart = ctx.store.focusStart || 0;
      let is12 = ctx.store.is12 || 0;
      let chimeT = -10;

      function syncUI() {
        modeBtns.forEach((b, i) => b.classList.toggle('on', i === geomMode));
        const running = focusStart > 0;
        pill.textContent = running ? 'STOP FOCUS' : 'START 25M FOCUS';
        dots[0].classList.toggle('on', !running);
        dots[1].classList.toggle('on', running);
      }
      syncUI();

      modeBtns.forEach((b, i) => ctx.tap(b, () => { ctx.store.geomMode = geomMode = i; syncUI(); ctx.vib(); }));
      ctx.tap(pill, () => {
        ctx.store.focusStart = focusStart = focusStart ? 0 : Date.now();
        syncUI();
        ctx.vib();
        ctx.toast(focusStart ? '25 分钟专注已开启' : '已返回充电星环');
      });
      dots.forEach((d, i) => ctx.tap(d, () => {
        ctx.store.focusStart = focusStart = i === 1 ? (focusStart || Date.now()) : 0;
        syncUI();
        ctx.vib();
      }));
      ctx.tap(num, () => { ctx.store.is12 = is12 = 1 - is12; ctx.vib(); });
      ctx.tap(hitDial, () => { chimeT = performance.now() / 1000; ctx.vib(); });

      // Helper to render an elongated faceted tetrahedral needle hand with halo
      function drawNeedle(g, cx, cy, ang, len, halfW, color, nightDim, lw) {
        g.save();
        g.translate(cx, cy);
        g.rotate(ang + Math.PI / 2);
        const rgb = hexRgb(color);
        // Subtle tip glow
        g.save();
        g.globalCompositeOperation = 'lighter';
        g.globalAlpha = 0.45 * nightDim;
        const tipGlow = halfW * 3.4;
        g.drawImage(getGlowSprite(color), -tipGlow, -len - tipGlow * 0.5, tipGlow * 2, tipGlow * 2);
        g.restore();
        // Left & right facets of an elongated tetrahedral needle
        g.beginPath();
        g.moveTo(0, -len);
        g.lineTo(-halfW, len * 0.14);
        g.lineTo(0, len * 0.04);
        g.closePath();
        g.fillStyle = `rgba(${rgb}, ${(0.22 * nightDim).toFixed(3)})`;
        g.fill();

        g.beginPath();
        g.moveTo(0, -len);
        g.lineTo(halfW, len * 0.14);
        g.lineTo(0, len * 0.04);
        g.closePath();
        g.fillStyle = `rgba(${rgb}, ${(0.10 * nightDim).toFixed(3)})`;
        g.fill();

        // Crisp edges + central ridge
        g.beginPath();
        g.moveTo(0, -len);
        g.lineTo(halfW, len * 0.14);
        g.lineTo(0, len * 0.04);
        g.lineTo(-halfW, len * 0.14);
        g.closePath();
        g.moveTo(0, -len);
        g.lineTo(0, len * 0.04);
        g.strokeStyle = color;
        g.lineWidth = lw;
        g.globalAlpha = 0.92 * nightDim;
        g.stroke();
        g.restore();
      }

      const g = canvas.getContext('2d');
      return {
        tick(s) {
          const { w, h: ch, dpr } = syncCanvas(canvas);
          g.clearRect(0, 0, w, ch);
          const cx = w * 0.26 + s.tilt * w * 0.02;
          const cy = ch * 0.50;
          const R = Math.min(w * 0.21, ch * 0.39);
          const nightDim = s.night ? 0.46 : 1;
          const lw = Math.max(0.85, 1.15 * dpr);
          const hot = s.temp >= 38;
          const nowS = performance.now() / 1000;
          const chimeAge = nowS - chimeT;

          const focusActive = focusStart > 0;
          const elapsed = focusActive ? Math.max(0, (Date.now() - focusStart) / 1000) : 0;
          const rem = Math.max(0, 1500 - elapsed);
          const focusFrac = focusActive ? clamp(rem / 1500, 0, 1) : s.bat;

          if (focusActive) {
            const fm = Math.floor(rem / 60), fs = Math.floor(rem % 60);
            eye.textContent = `FOCUS SESSION · ${pad(fm)}:${pad(fs)} LEFT`;
            eye.style.color = '#ffb829';
            num.textContent = `${pad(fm)}:${pad(fs)}`;
            sub.innerHTML = `<strong>${s.hh}:${s.mi}</strong> · ${s.charging ? `Charging ${s.watts.toFixed(1)}W (${s.batPct}%)` : `Battery ${s.batPct}%`} · ${s.temp.toFixed(1)}°C`;
          } else {
            eye.textContent = `${s.weekEn} ${pad(s.day)} ${s.monthEn} · ${s.charging ? `${s.watts.toFixed(1)}W` : 'BATTERY'}`;
            eye.style.color = '#ffb829';
            num.textContent = `${is12 ? pad(s.h12) : s.hh}:${s.mi}`;
            sub.innerHTML = s.charging
              ? `<strong>${s.batPct}% charged</strong> · ${s.full ? 'Equilibrium reached' : `${s.etaMin} min to full`} · ${s.temp.toFixed(1)}°C${s.music ? ` · ♪ ${s.track.title}` : ''}`
              : `<strong>${s.batPct}% remaining</strong> · ${s.lowBat ? 'Low power alert' : `Cell ${s.temp.toFixed(1)}°C`} · Alarm ${s.alarm}`;
          }

          // Ambient void tetrahedra
          for (let i = 0; i < amb.length; i++) {
            const a = amb[i];
            const px = a.nx * w + Math.sin(s.dayFrac * Math.PI * 2 + i) * w * 0.015;
            const py = a.ny * ch + Math.cos(s.t * 0.25 + i) * ch * 0.02;
            drawPyramid(g, px, py, a.r * ch, a.rx + s.t * 0.25, a.ry + s.t * 0.3, a.rz, SPECTRUM[a.ci], 0.20 * nightDim, lw * 0.8, 3.6);
          }

          // Inward charging spark tetrahedra
          if (s.charging) {
            const spMult = 0.4 + s.watts / 22;
            for (let i = 0; i < sparks.length; i++) {
              const sp = sparks[i];
              const prog = (s.t * sp.sp * spMult + sp.d) % 1;
              const dist = lerp(R * 1.48, R * 0.96, prog);
              const px = cx + Math.cos(sp.a) * dist;
              const py = cy + Math.sin(sp.a) * dist;
              const fade = Math.sin(prog * Math.PI);
              drawPyramid(
                g, px, py, R * 0.056 * (1 - prog * 0.35),
                sp.rx + s.t * 1.6, sp.ry + s.t * 1.2, sp.a,
                SPECTRUM[sp.ci], fade * 0.78 * nightDim, lw * 0.85, 3.8
              );
            }
          }

          // 60 orbital 3D tetrahedra
          const litCount = Math.round(focusFrac * 60);
          for (let i = 0; i < 60; i++) {
            const item = ring[i];
            const frac = i / 60;
            let tx, ty, rot;
            if (geomMode === 0) {
              const a = frac * Math.PI * 2 - Math.PI / 2;
              const pulse = s.music ? Math.sin(s.t * 4 + i * 0.4) * R * 0.03 : 0;
              tx = cx + Math.cos(a) * (R + pulse);
              ty = cy + Math.sin(a) * (R + pulse);
              rot = a + Math.PI / 2;
            } else if (geomMode === 1) {
              const a = frac * Math.PI * 3.4 - Math.PI / 2 + s.t * 0.08;
              const rr = lerp(R * 0.36, R * 1.08, frac);
              tx = cx + Math.cos(a) * rr;
              ty = cy + Math.sin(a) * rr;
              rot = a + Math.PI / 2;
            } else {
              const a = lerp(-Math.PI * 1.25, Math.PI * 0.25, frac);
              tx = cx + Math.cos(a) * (R * 1.04);
              ty = cy + Math.sin(a) * (R * 1.04);
              rot = a + Math.PI / 2;
            }

            if (item.x === 0 && item.y === 0) { item.x = tx; item.y = ty; }
            item.x = lerp(item.x, tx, 0.14);
            item.y = lerp(item.y, ty, 0.14);

            let chimeFlip = 0;
            if (chimeAge >= 0 && chimeAge < 1.5) {
              const lag = chimeAge - frac * 0.7;
              if (lag > 0 && lag < 0.5) chimeFlip = Math.sin((lag / 0.5) * Math.PI) * Math.PI;
            }

            const isMajor = i % 5 === 0;
            const isLit = i < litCount;
            const col = focusActive
              ? (isLit ? (i % 3 === 0 ? '#ffb829' : '#8052ff') : '#15846e')
              : (hot && i % 2 === 0 ? '#ffb829' : SPECTRUM[item.ci]);
            const sz = R * (isMajor ? 0.095 : 0.056);
            const alpha = (isLit ? (isMajor ? 0.96 : 0.78) : (isMajor ? 0.24 : 0.12)) * nightDim;
            drawPyramid(
              g, item.x, item.y, sz,
              item.rx + s.t * item.sx + chimeFlip,
              item.ry + s.t * item.sy,
              rot,
              col, alpha, isMajor ? lw * 1.15 : lw * 0.9, isMajor ? 3.8 : 3.2
            );
          }

          // Faceted tetrahedral hands + orbiting glowing Saffron Spark tetrahedron
          const hAng = (s.hrF / 12) * Math.PI * 2 - Math.PI / 2;
          const mAng = (s.minF / 60) * Math.PI * 2 - Math.PI / 2;
          const sAng = (s.secF / 60) * Math.PI * 2 - Math.PI / 2;

          drawNeedle(g, cx, cy, hAng, R * 0.52, R * 0.072, '#8052ff', nightDim, lw * 1.4);
          drawNeedle(g, cx, cy, mAng, R * 0.76, R * 0.048, '#ffffff', nightDim, lw * 1.15);

          // Center glowing jewel tetrahedron
          drawPyramid(g, cx, cy, R * 0.075, s.t * 0.9, s.t * 1.2, 0, '#8052ff', 0.9 * nightDim, lw, 4.0);

          // Second spark: orbiting tumbling Saffron Spark tetrahedron
          const sx = cx + Math.cos(sAng) * (R * 0.84);
          const sy = cy + Math.sin(sAng) * (R * 0.84);
          drawPyramid(g, sx, sy, R * 0.095, s.t * 1.8, s.t * 2.3, sAng, '#ffb829', 0.98 * nightDim, lw * 1.2, 4.4);

          g.save();
          g.fillStyle = '#ffffff';
          g.globalAlpha = 0.76 * nightDim;
          g.font = `200 ${Math.round(R * 0.24)}px ${FONT}`;
          g.textAlign = 'center';
          g.textBaseline = 'middle';
          g.fillText(`${s.batPct}%`, cx, cy + R * 0.34);
          g.restore();

          root.style.opacity = s.night ? '0.86' : '1';
        },
      };
    },
  });

  /* =========================================================================
   * FACE 03 · DALA MONOLITH FIELD (浮字纪元)
   * Monumental staggered sculptural numerals (HH top-left, MM bottom-right)
   * bridged by a diagonal living river of 3D luminous regular tetrahedra.
   * ========================================================================= */
  VD.register({
    id: 'dala-monolith',
    name: 'Dala 03 · 浮字纪元',
    mount(root, ctx) {
      root.classList.add('dl-face');
      VD.css('dala-monolith', `
        .f-dala-monolith .hh{position:absolute;left:5.5cqw;top:6cqh;font-size:48cqh;font-weight:400;line-height:.84;letter-spacing:-.04em;color:#ffffff;z-index:2;transition:transform .35s cubic-bezier(.2,.8,.2,1)}
        .f-dala-monolith .mm{position:absolute;right:5.5cqw;bottom:6cqh;font-size:48cqh;font-weight:400;line-height:.84;letter-spacing:-.04em;color:#ffffff;z-index:2;transition:transform .35s cubic-bezier(.2,.8,.2,1)}
        .f-dala-monolith .tr{position:absolute;right:5.5cqw;top:7.5cqh;width:38cqw;text-align:right;z-index:3;display:flex;flex-direction:column;align-items:flex-end;gap:2.2cqh}
        .f-dala-monolith .bl{position:absolute;left:5.5cqw;bottom:7.5cqh;width:44cqw;z-index:3;display:flex;flex-direction:column;align-items:flex-start;gap:2.8cqh}
        .f-dala-monolith .tabs{display:flex;gap:2.4cqw;align-items:center}
        .f-dala-monolith .act{display:flex;align-items:center;gap:2.8cqw}
      `);

      const canvas = h('canvas', { class: 'dl-bg' });
      const hhEl = h('div', { class: 'hh' }, '00');
      const mmEl = h('div', { class: 'mm' }, '00');

      const eye = h('div', { class: 'dl-eyebrow' }, '');
      const copy = h('div', { class: 'dl-body' }, '');
      const tr = h('div', { class: 'tr' }, [dalaLogo('d3'), eye, copy]);

      const tabNames = ['POWER', 'THERMAL', 'AUDIO'];
      const tabBtns = tabNames.map((t, i) => h('button', { class: 'dl-ghost' + (i === 0 ? ' on' : ''), type: 'button' }, t));
      const pill = h('button', { class: 'dl-pill', type: 'button' }, 'MORPH · RIVER');
      const dots = [0, 1, 2].map((i) => h('span', { class: 'dl-dot' + (i === 0 ? ' on' : '') }));
      const bl = h('div', { class: 'bl' }, [
        h('div', { class: 'tabs' }, tabBtns),
        h('div', { class: 'act' }, [pill, h('div', { class: 'dl-dots' }, dots)]),
      ]);

      root.append(canvas, hhEl, mmEl, tr, bl);

      const rng = VD.rng(202603);
      const particles = Array.from({ length: 96 }, (_, i) => ({
        t: i / 96,
        spread: (rng() - 0.5) * 2,
        r: 0.015 + rng() * 0.022,
        rx: rng() * Math.PI * 2, ry: rng() * Math.PI * 2, rz: rng() * Math.PI * 2,
        sx: (rng() - 0.5) * 1.1, sy: (rng() - 0.5) * 1.2, sz: (rng() - 0.5) * 0.8,
        ci: Math.floor(rng() * SPECTRUM.length),
        phase: rng() * Math.PI * 2,
        x: 0.5, y: 0.5,
      }));

      let form = ctx.store.form || 0;
      let tab = ctx.store.tab || 0;
      let is12 = ctx.store.is12 || 0;
      let burstT = -10;
      let burstSide = 0;

      const formLabels = ['MORPH · RIVER', 'MORPH · HALO', 'MORPH · DRIFT'];
      function syncUI() {
        tabBtns.forEach((b, i) => b.classList.toggle('on', i === tab));
        dots.forEach((d, i) => d.classList.toggle('on', i === form));
        pill.textContent = formLabels[form];
      }
      syncUI();

      tabBtns.forEach((b, i) => ctx.tap(b, () => { ctx.store.tab = tab = i; syncUI(); ctx.vib(); }));
      ctx.tap(pill, () => { ctx.store.form = form = (form + 1) % 3; syncUI(); ctx.vib(); ctx.toast(['能量星河', '环绕光晕', '静谧星尘'][form]); });
      dots.forEach((d, i) => ctx.tap(d, () => { ctx.store.form = form = i; syncUI(); ctx.vib(); }));
      ctx.tap(hhEl, () => { ctx.store.is12 = is12 = 1 - is12; burstSide = 0; burstT = performance.now() / 1000; ctx.vib(); });
      ctx.tap(mmEl, () => { ctx.store.is12 = is12 = 1 - is12; burstSide = 1; burstT = performance.now() / 1000; ctx.vib(); });

      const g = canvas.getContext('2d');
      return {
        tick(s) {
          const { w, h: ch, dpr } = syncCanvas(canvas);
          g.clearRect(0, 0, w, ch);
          const nightDim = s.night ? 0.46 : 1;
          const lw = Math.max(0.85, 1.15 * dpr);
          const hot = s.temp >= 38;
          const nowS = performance.now() / 1000;
          const burstAge = nowS - burstT;
          const rotRate = s.charging ? (0.85 + s.watts / 32) : 0.32;

          hhEl.textContent = is12 ? pad(s.h12) : s.hh;
          mmEl.textContent = s.mi;
          hhEl.style.transform = `translate3d(${(s.tilt * 1.4).toFixed(2)}cqw, 0, 0)`;
          mmEl.style.transform = `translate3d(${(-s.tilt * 1.4).toFixed(2)}cqw, 0, 0)`;

          if (tab === 0) {
            eye.textContent = s.charging
              ? (s.full ? '100% · EQUILIBRIUM' : `CHARGING · ${s.batPct}% · ${s.watts.toFixed(1)}W`)
              : `${s.lowBat ? 'LOW BATTERY' : 'ON BATTERY'} · ${s.batPct}%`;
            copy.innerHTML = s.charging
              ? `<strong>${s.full ? 'Full capacity.' : `${s.etaMin} minutes remaining.`}</strong> ${s.monthEn} ${pad(s.day)} · ${s.weekEn} · ${pad(s.s)}s`
              : `<strong>${s.monthEn} ${pad(s.day)} · ${s.weekZh}.</strong> ${s.lowBat ? 'Connect power soon.' : `Alarm set for ${s.alarm}.`}`;
          } else if (tab === 1) {
            eye.textContent = `THERMAL · ${s.temp.toFixed(1)}°C`;
            copy.innerHTML = hot
              ? `<strong>Elevated thermal load.</strong> ${s.watts.toFixed(1)}W active · adaptive regulation engaged.`
              : `<strong>Optimal cell temperature.</strong> Ambient ${Math.round(s.light * 100)}% · ${s.weather.c} ${s.weather.t}°C.`;
          } else {
            eye.textContent = s.music ? 'AUDIO FIELD · ACTIVE' : 'AUDIO FIELD · IDLE';
            copy.innerHTML = s.music
              ? `<strong>${s.track.title}</strong> — ${s.track.artist}. Pyramid wave synced.`
              : `<strong>No active playback.</strong> Tap any numeral to toggle ${is12 ? '24H' : '12H'} format.`;
          }

          const flowSpeed = s.charging ? (0.045 + s.watts * 0.0038) : 0.008;
          const waveAmp = s.music ? 0.075 : 0.024;
          const tiltBend = s.tilt * 0.09;

          for (let i = 0; i < particles.length; i++) {
            const p = particles[i];
            const u = (p.t + s.t * flowSpeed) % 1;
            let tx, ty;
            if (form === 0) {
              const diagX = lerp(0.32, 0.68, u);
              const diagY = lerp(0.76, 0.24, u);
              const bend = Math.sin(u * Math.PI) * tiltBend + Math.sin(u * Math.PI * 3.5 - s.t * (s.music ? 4.2 : 1.5)) * waveAmp;
              const width = (0.04 + Math.sin(u * Math.PI) * 0.12) * p.spread;
              tx = diagX + width * 0.65;
              ty = diagY + bend + width * 0.72;
            } else if (form === 1) {
              const a = u * Math.PI * 2;
              const rx = 0.28 + p.spread * 0.045;
              const ry = 0.34 + p.spread * 0.055;
              tx = 0.5 + Math.cos(a) * rx + s.tilt * 0.03;
              ty = 0.5 + Math.sin(a) * ry + (s.music ? Math.sin(a * 6 + s.t * 4) * 0.02 : 0);
            } else {
              tx = (0.08 + ((i * 0.6180339) % 1) * 0.84) + Math.sin(s.t * 0.35 + p.phase) * 0.025 + s.tilt * 0.04;
              ty = (0.08 + ((i * 0.381966 + 0.17) % 1) * 0.84) + Math.cos(s.t * 0.3 + p.phase) * 0.03;
            }

            let burstBoost = 0;
            if (burstAge >= 0 && burstAge < 1.0) {
              const bx = burstSide === 0 ? 0.22 : 0.78;
              const by = burstSide === 0 ? 0.28 : 0.72;
              const dx = tx - bx, dy = ty - by;
              const d = Math.hypot(dx, dy);
              if (d < 0.42 && d > 0.001) {
                const k = (1 - d / 0.42) * (1 - burstAge);
                tx += (dx / d) * k * 0.09;
                ty += (dy / d) * k * 0.09;
                burstBoost = k;
              }
            }

            p.x = lerp(p.x, tx, 0.12);
            p.y = lerp(p.y, ty, 0.12);

            const lit = form === 0 ? (u <= Math.max(0.08, s.bat)) : (p.t <= Math.max(0.12, s.bat));
            const baseCol = hot ? WARM_SPEC[p.ci % WARM_SPEC.length] : SPECTRUM[p.ci];
            const col = burstBoost > 0.25 ? '#ffb829' : (s.lowBat && i % 3 === 0 ? '#ffb829' : baseCol);
            const alpha = ((lit ? 0.88 : 0.16) + burstBoost * 0.4) * nightDim;
            const sz = p.r * ch * (lit ? 1 + burstBoost * 0.45 : 0.72);
            drawPyramid(
              g, p.x * w, p.y * ch, sz,
              p.rx + s.t * p.sx * rotRate,
              p.ry + s.t * p.sy * rotRate,
              p.rz + s.t * p.sz * rotRate,
              col, alpha, lw, lit ? 3.8 : 2.2
            );
          }

          root.style.opacity = s.night ? '0.86' : '1';
        },
      };
    },
  });
})();
