/* FACE 04 · NAGRA — Milled Anodized Aluminum Precision Acoustic Deck
 * Inspired by Dieter Rams' Braun Atelier & Teenage Engineering TP-7.
 * Conical anisotropic brushed aluminum platter with inertial motor spin & touch-brake,
 * recessed obsidian sapphire clock window, optical VU segments, and zero fake decals.
 */
(function () {
  const AT = window.ATELIER;

  // Pre-bake subtle bead-blasted aluminum micro-grain pattern once
  function createGrainPattern() {
    const c = document.createElement('canvas');
    c.width = 96;
    c.height = 96;
    const g = c.getContext('2d');
    const img = g.createImageData(96, 96);
    let seed = 918273;
    for (let i = 0; i < img.data.length; i += 4) {
      seed = (seed * 1664525 + 1013904223) >>> 0;
      const v = (seed >>> 24) & 255;
      img.data[i] = v;
      img.data[i + 1] = v;
      img.data[i + 2] = v;
      img.data[i + 3] = 10;
    }
    g.putImageData(img, 0, 0);
    return c;
  }
  const GRAIN_TILE = createGrainPattern();

  AT.register({
    id: 'nagra',
    name: 'NAGRA',
    zh: '铝壳声学机',
    tag: 'CNC ANODIZED ALUMINUM · TP-7 / BRAUN',
    desc: '致敬 Dieter Rams 与 Teenage Engineering TP-7：整块阳极氧化喷砂铝机身，左侧铣削凹槽内嵌锥面拉丝铝质声学转盘（带真实电机惯性与按压刹停手感），右侧深凹黑曜石玻璃窗内显精密时间与游标秒尺。',
    hint: '按住左侧铝质转盘可直接物理刹停 · 点击右上铝机身切换「原色喷砂银 / 深空枪灰」',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      // Machined interactive overlay (tactile transport buttons + touch-brake platter hit area)
      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;inset:0;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div class="ng-platter-hit" style="
          position:absolute;left:7.8%;top:6.8%;width:31.0%;aspect-ratio:1/1;
          border-radius:50%;pointer-events:auto;cursor:grab;
        "></div>

        <div class="ng-controls" style="
          position:absolute;left:7.8%;bottom:6.8%;width:31.0%;
          display:flex;justify-content:center;align-items:center;gap:1.8cqw;
          pointer-events:auto;
        ">
          <button data-act="prev" class="ng-key" style="width:11.5cqh;height:8.4cqh;border-radius:2.2cqh;border:none;cursor:pointer;display:grid;place-items:center;padding:2.2cqh;transition:transform 90ms ease">${AT.ICONS.prev}</button>
          <button data-act="play" class="ng-key ng-key-main" style="width:16cqh;height:8.4cqh;border-radius:2.2cqh;border:none;cursor:pointer;display:flex;align-items:center;justify-content:center;gap:1.1cqh;padding:2.0cqh;transition:transform 90ms ease">
            <span class="ng-led" style="width:1.4cqh;height:1.4cqh;border-radius:50%;flex-shrink:0"></span>
            <span class="ng-play-ico" style="width:3.8cqh;height:3.8cqh;display:grid;place-items:center">${AT.ICONS.pause}</span>
          </button>
          <button data-act="next" class="ng-key" style="width:11.5cqh;height:8.4cqh;border-radius:2.2cqh;border:none;cursor:pointer;display:grid;place-items:center;padding:2.2cqh;transition:transform 90ms ease">${AT.ICONS.next}</button>
        </div>

        <div class="ng-track-row" style="
          position:absolute;left:45.2%;right:4.8%;bottom:21.5%;
          display:flex;justify-content:space-between;align-items:baseline;gap:2cqw;
          pointer-events:none;
        ">
          <div style="min-width:0;display:flex;align-items:baseline;gap:1.2cqw;overflow:hidden;">
            <span class="ng-title" style="font-size:3.9cqh;font-weight:600;letter-spacing:-0.015em;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"></span>
            <span class="ng-artist" style="font-size:3.1cqh;font-weight:400;opacity:0.46;white-space:nowrap;"></span>
          </div>
          <div class="ng-bat" style="font-size:3.3cqh;font-weight:600;letter-spacing:0.02em;font-variant-numeric:tabular-nums;flex-shrink:0;display:inline-flex;align-items:center;gap:0.55cqw;"></div>
        </div>
      `;
      root.appendChild(ui);

      const platterHit = ui.querySelector('.ng-platter-hit');
      const keys = [...ui.querySelectorAll('.ng-key')];
      const led = ui.querySelector('.ng-led');
      const playIco = ui.querySelector('.ng-play-ico');
      const elTitle = ui.querySelector('.ng-title');
      const elArtist = ui.querySelector('.ng-artist');
      const elBat = ui.querySelector('.ng-bat');

      let darkShell = !!ctx.store.darkShell;
      let darkBlend = darkShell ? 1 : 0;
      let platterAngle = 0;
      let platterVel = 0;
      let handBraking = false;

      keys.forEach((btn) => {
        btn.addEventListener('pointerdown', () => { btn.style.transform = 'translateY(1.5px) scale(0.97)'; });
        const up = () => { btn.style.transform = ''; };
        btn.addEventListener('pointerup', up);
        btn.addEventListener('pointerleave', up);
      });

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      ui.querySelector('[data-act="play"]').addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      // TP-7 signature touch-brake interaction on the milled aluminum platter
      if (ctx.interactive) {
        let pressStart = 0;
        platterHit.addEventListener('pointerdown', (e) => {
          e.stopPropagation();
          handBraking = true;
          pressStart = performance.now();
          platterHit.style.cursor = 'grabbing';
        });
        window.addEventListener('pointerup', () => {
          if (handBraking) {
            handBraking = false;
            platterHit.style.cursor = 'grab';
            // Quick tap toggles play/pause; press & hold acts as temporary vinyl brake!
            if (performance.now() - pressStart < 210) {
              AT.togglePlay();
            }
          }
        });

        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          darkShell = !darkShell;
          ctx.store.darkShell = darkShell;
        });
      }

      const g = canvas.getContext('2d');
      let grainPat = null;

      function lerpRGB(a, b, t) {
        return `rgb(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))})`;
      }
      function lerpRGBA(a, b, t, alpha) {
        return `rgba(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))},${alpha})`;
      }

      function rrect(x, y, w, h, r) {
        const rr = Math.min(r, w / 2, h / 2);
        g.beginPath();
        g.moveTo(x + rr, y);
        g.arcTo(x + w, y, x + w, y + h, rr);
        g.arcTo(x + w, y + h, x, y + h, rr);
        g.arcTo(x, y + h, x, y, rr);
        g.arcTo(x, y, x + w, y, rr);
        g.closePath();
      }

      let lastPlay = null;
      let lastTitle = '';

      return {
        tick(s) {
          const rect = canvas.getBoundingClientRect();
          const W = Math.max(2, rect.width);
          const H = Math.max(2, rect.height);
          const cw = Math.round(W * ctx.dpr);
          const ch = Math.round(H * ctx.dpr);
          if (canvas.width !== cw || canvas.height !== ch) {
            canvas.width = cw;
            canvas.height = ch;
            grainPat = null;
          }

          darkBlend = AT.lerp(darkBlend, darkShell ? 1 : 0, 1 - Math.exp(-s.dt * 8));
          const db = darkBlend;

          // Physical motor spin-up & bearing friction inertia
          const targetVel = (s.music && !handBraking) ? 1.55 : 0;
          const accel = handBraking ? 22.0 : (targetVel > platterVel ? 5.2 : 2.6);
          platterVel = AT.lerp(platterVel, targetVel, 1 - Math.exp(-s.dt * accel));
          platterAngle += platterVel * s.dt;

          // Sync tactile hardware button aesthetics with shell finish
          const keyBg = lerpRGB([236, 235, 230], [32, 34, 39], db);
          const keyInk = lerpRGB([28, 30, 34], [234, 234, 230], db);
          const keyShadow = db < 0.5
            ? '0 2px 6px rgba(0,0,0,0.12), inset 0 1px 0 rgba(255,255,255,0.92), inset 0 -1px 0 rgba(0,0,0,0.08)'
            : '0 3px 8px rgba(0,0,0,0.55), inset 0 1px 0 rgba(255,255,255,0.10), inset 0 -1px 0 rgba(0,0,0,0.45)';
          keys.forEach((k) => {
            k.style.background = keyBg;
            k.style.color = keyInk;
            k.style.boxShadow = keyShadow;
          });
          const activePlay = s.music && !handBraking;
          led.style.background = activePlay ? '#FF4416' : lerpRGB([176, 174, 168], [66, 68, 74], db);
          led.style.boxShadow = activePlay ? '0 0 8px rgba(255,68,22,0.85)' : 'none';

          ui.querySelector('.ng-track-row').style.color = keyInk;
          if (lastTitle !== s.track.title) {
            lastTitle = s.track.title;
            elTitle.textContent = s.track.title;
            elArtist.textContent = s.track.artist;
          }
          if (lastPlay !== activePlay) {
            lastPlay = activePlay;
            playIco.innerHTML = activePlay ? AT.ICONS.pause : AT.ICONS.play;
          }
          const chDot = s.charging
            ? `<span style="width:1.45cqh;height:1.45cqh;border-radius:50%;background:#FF4416;box-shadow:0 0 6px rgba(255,68,22,0.75);display:inline-block"></span>`
            : '';
          elBat.innerHTML = `${chDot}${s.batPct}%`;

          // ---- Render Machined Aluminum Body on Canvas ----
          g.save();
          g.scale(ctx.dpr, ctx.dpr);

          // Base anodized bead-blasted aluminum surface with subtle directional sheen
          const bodyGrad = g.createLinearGradient(0, 0, W, H);
          bodyGrad.addColorStop(0, lerpRGB([238, 237, 232], [28, 30, 35], db));
          bodyGrad.addColorStop(0.55, lerpRGB([228, 227, 221], [20, 21, 25], db));
          bodyGrad.addColorStop(1, lerpRGB([218, 216, 209], [14, 15, 18], db));
          g.fillStyle = bodyGrad;
          g.fillRect(0, 0, W, H);

          // Micro bead-blasted texture
          if (!grainPat) grainPat = g.createPattern(GRAIN_TILE, 'repeat');
          if (grainPat) {
            g.save();
            g.globalAlpha = AT.lerp(0.65, 0.45, db);
            g.fillStyle = grainPat;
            g.fillRect(0, 0, W, H);
            g.restore();
          }

          // Subtle outer CNC machined inner chamfer frame
          const padX = W * 0.022, padY = H * 0.042;
          rrect(padX, padY, W - padX * 2, H - padY * 2, H * 0.055);
          g.strokeStyle = lerpRGBA([255, 255, 255], [255, 255, 255], db, AT.lerp(0.55, 0.06, db));
          g.lineWidth = 1;
          g.stroke();

          // ---- LEFT 42%: Milled Circular Well & Conical Brushed Aluminum Platter ----
          const hitR = platterHit.getBoundingClientRect();
          const rootR = root.getBoundingClientRect();
          const pcx = hitR.width > 4 ? (hitR.left - rootR.left) + hitR.width * 0.5 : W * 0.235;
          const pcy = hitR.width > 4 ? (hitR.top - rootR.top) + hitR.height * 0.5 : H * 0.44;
          const pR = hitR.width > 4 ? hitR.width * 0.49 : H * 0.34;

          // Recessed milled circular well
          g.beginPath();
          g.arc(pcx, pcy, pR * 1.075, 0, Math.PI * 2);
          g.fillStyle = lerpRGB([194, 192, 185], [10, 11, 13], db);
          g.fill();

          // Well inner top-cast shadow + bottom specular rim
          g.save();
          g.beginPath();
          g.arc(pcx, pcy, pR * 1.075, 0, Math.PI * 2);
          g.clip();
          const wellSh = g.createLinearGradient(pcx, pcy - pR * 1.08, pcx, pcy + pR * 1.08);
          wellSh.addColorStop(0, lerpRGBA([0, 0, 0], [0, 0, 0], db, AT.lerp(0.24, 0.72, db)));
          wellSh.addColorStop(0.22, 'rgba(0,0,0,0)');
          wellSh.addColorStop(0.84, 'rgba(0,0,0,0)');
          wellSh.addColorStop(1, lerpRGBA([255, 255, 255], [255, 255, 255], db, AT.lerp(0.65, 0.12, db)));
          g.fillStyle = wellSh;
          g.fillRect(pcx - pR * 1.2, pcy - pR * 1.2, pR * 2.4, pR * 2.4);
          g.restore();

          // Subtle full groove + progress arc etched around the platter well lip
          g.beginPath();
          g.arc(pcx, pcy, pR * 1.045, 0, Math.PI * 2);
          g.strokeStyle = lerpRGBA([0, 0, 0], [255, 255, 255], db, AT.lerp(0.08, 0.07, db));
          g.lineWidth = Math.max(1.5, pR * 0.020);
          g.stroke();

          g.beginPath();
          g.arc(pcx, pcy, pR * 1.045, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * s.trackFrac);
          g.strokeStyle = '#FF4416';
          g.lineWidth = Math.max(1.8, pR * 0.024);
          g.lineCap = 'round';
          g.stroke();

          // ---- Rotating Machined Aluminum Platter ----
          g.save();
          g.translate(pcx, pcy);

          // Platter drop shadow inside milled well
          g.save();
          g.beginPath();
          g.arc(0, pR * 0.035, pR * 0.99, 0, Math.PI * 2);
          g.fillStyle = lerpRGBA([0, 0, 0], [0, 0, 0], db, AT.lerp(0.20, 0.65, db));
          g.shadowColor = 'rgba(0,0,0,0.35)';
          g.shadowBlur = pR * 0.12;
          g.fill();
          g.restore();

          // Platter base disc
          g.beginPath();
          g.arc(0, 0, pR, 0, Math.PI * 2);
          g.fillStyle = lerpRGB([224, 223, 218], [38, 40, 46], db);
          g.fill();

          // Conical anisotropic lathe-turned aluminum highlight wedges (responds to tilt!)
          g.save();
          g.beginPath();
          g.arc(0, 0, pR, 0, Math.PI * 2);
          g.clip();
          const tiltRot = s.tiltX * 0.45 - 0.55;
          for (let i = 0; i < 4; i++) {
            g.save();
            g.rotate(tiltRot + i * Math.PI * 0.5);
            const isLight = i % 2 === 0;
            const gr = g.createLinearGradient(-pR * 0.65, -pR * 0.65, pR * 0.65, pR * 0.65);
            if (isLight) {
              gr.addColorStop(0, 'rgba(255,255,255,0)');
              gr.addColorStop(0.5, lerpRGBA([255, 255, 255], [255, 255, 255], db, AT.lerp(0.68, 0.18, db)));
              gr.addColorStop(1, 'rgba(255,255,255,0)');
            } else {
              gr.addColorStop(0, 'rgba(0,0,0,0)');
              gr.addColorStop(0.5, lerpRGBA([60, 58, 52], [0, 0, 0], db, AT.lerp(0.11, 0.36, db)));
              gr.addColorStop(1, 'rgba(0,0,0,0)');
            }
            g.beginPath();
            g.moveTo(0, 0);
            g.arc(0, 0, pR * 1.05, -0.58, 0.58);
            g.closePath();
            g.fillStyle = gr;
            g.fill();
            g.restore();
          }

          // Ultra-fine concentric lathe grooves
          for (let r = 0.28; r < 0.96; r += 0.055) {
            g.beginPath();
            g.arc(0, 0, pR * r, 0, Math.PI * 2);
            g.strokeStyle = lerpRGBA([0, 0, 0], [255, 255, 255], db, AT.lerp(0.035, 0.035, db));
            g.lineWidth = 0.6;
            g.stroke();
          }
          g.restore();

          // Platter chamfered specular rim
          g.beginPath();
          g.arc(0, 0, pR - 0.8, 0, Math.PI * 2);
          g.strokeStyle = lerpRGBA([255, 255, 255], [255, 255, 255], db, AT.lerp(0.85, 0.16, db));
          g.lineWidth = 1.4;
          g.stroke();

          // ---- Rotating Geometric Details on the Platter ----
          g.save();
          g.rotate(platterAngle);

          // 3 TP-7 milled radial detent flutes (120 deg apart)
          for (let k = 0; k < 3; k++) {
            g.save();
            g.rotate(k * (Math.PI * 2 / 3));
            const slW = pR * 0.078, slH = pR * 0.30, slY = -pR * 0.67;
            rrect(-slW / 2, slY, slW, slH, slW / 2);
            g.fillStyle = lerpRGB([196, 194, 188], [22, 24, 28], db);
            g.fill();
            g.strokeStyle = lerpRGBA([255, 255, 255], [255, 255, 255], db, AT.lerp(0.55, 0.08, db));
            g.lineWidth = 0.8;
            g.stroke();
            g.restore();
          }

          // Iconic single vermilion-orange index dot on rotating aluminum surface
          g.beginPath();
          g.arc(0, -pR * 0.78, pR * 0.046, 0, Math.PI * 2);
          g.fillStyle = '#FF4416';
          g.fill();

          // Center anodized spindle cap
          g.beginPath();
          g.arc(0, 0, pR * 0.20, 0, Math.PI * 2);
          const capGrad = g.createLinearGradient(-pR * 0.2, -pR * 0.2, pR * 0.2, pR * 0.2);
          capGrad.addColorStop(0, lerpRGB([246, 245, 240], [56, 59, 68], db));
          capGrad.addColorStop(1, lerpRGB([194, 192, 186], [24, 26, 30], db));
          g.fillStyle = capGrad;
          g.fill();
          g.strokeStyle = lerpRGBA([0, 0, 0], [0, 0, 0], db, AT.lerp(0.14, 0.55, db));
          g.lineWidth = 1;
          g.stroke();

          // Inner recessed pin
          g.beginPath();
          g.arc(0, 0, pR * 0.068, 0, Math.PI * 2);
          g.fillStyle = lerpRGB([32, 34, 38], [10, 11, 13], db);
          g.fill();

          g.restore(); // end platter rotation
          g.restore(); // end platter center

          // ---- RIGHT 50%: Deep Recessed Obsidian Sapphire Time Window ----
          const wx = W * 0.452;
          const wy = H * 0.095;
          const ww = W * 0.500;
          const wh = H * 0.575;
          const wr = H * 0.044;

          // Milled aluminum outer bevel lip around glass window
          rrect(wx - 2, wy - 2, ww + 4, wh + 4, wr + 2);
          const lipGrad = g.createLinearGradient(wx, wy, wx, wy + wh);
          lipGrad.addColorStop(0, lerpRGBA([0, 0, 0], [0, 0, 0], db, AT.lerp(0.22, 0.72, db)));
          lipGrad.addColorStop(1, lerpRGBA([255, 255, 255], [255, 255, 255], db, AT.lerp(0.88, 0.14, db)));
          g.fillStyle = lipGrad;
          g.fill();

          // Obsidian glass interior
          g.save();
          rrect(wx, wy, ww, wh, wr);
          g.fillStyle = '#090A0D';
          g.fill();
          g.clip();

          // Subtle recessed top interior glass shadow
          const winSh = g.createLinearGradient(wx, wy, wx, wy + wh * 0.18);
          winSh.addColorStop(0, 'rgba(0,0,0,0.75)');
          winSh.addColorStop(1, 'rgba(0,0,0,0)');
          g.fillStyle = winSh;
          g.fillRect(wx, wy, ww, wh * 0.22);

          // Ultra-quiet date tucked in upper-right inside glass
          g.font = `500 ${H * 0.032}px "Inter","SF Pro Display",sans-serif`;
          g.fillStyle = 'rgba(244,240,232,0.38)';
          g.textAlign = 'right';
          g.textBaseline = 'top';
          g.fillText(`${s.weekEn}  ${AT.pad(s.month)}·${AT.pad(s.day)}`, wx + ww - ww * 0.055, wy + wh * 0.095);

          // Crisp luminous warm-ivory architectural numerals inside obsidian glass
          const timeSize = Math.min(wh * 0.54, ww * 0.295);
          g.font = `400 ${timeSize}px "Inter","SF Pro Display","Helvetica Neue",sans-serif`;
          g.textAlign = 'center';
          g.textBaseline = 'middle';
          const tcy = wy + wh * 0.465;

          // Subtle warm phosphor bloom
          g.save();
          g.shadowColor = 'rgba(255, 232, 198, 0.24)';
          g.shadowBlur = timeSize * 0.14;
          g.fillStyle = '#F8F5EE';
          const hhCenter = wx + ww * 0.292;
          const mmCenter = wx + ww * 0.708;
          const dGap = timeSize * 0.278;
          g.fillText(s.hh[0], hhCenter - dGap, tcy);
          g.fillText(s.hh[1], hhCenter + dGap, tcy);
          g.fillText(s.mm[0], mmCenter - dGap, tcy);
          g.fillText(s.mm[1], mmCenter + dGap, tcy);

          // Pulsing crisp vermilion-amber geometric colon
          const colA = 0.35 + 0.65 * (0.5 + 0.5 * Math.cos(s.secF * Math.PI * 2));
          g.fillStyle = `rgba(255, 84, 38, ${colA.toFixed(2)})`;
          const cr = timeSize * 0.038;
          g.beginPath();
          g.arc(wx + ww * 0.50, tcy - timeSize * 0.14, cr, 0, Math.PI * 2);
          g.arc(wx + ww * 0.50, tcy + timeSize * 0.14, cr, 0, Math.PI * 2);
          g.fill();
          g.restore();

          // Precision Vernier Seconds Caliper Scale along bottom of glass window
          const vx0 = wx + ww * 0.06;
          const vw = ww * 0.88;
          const vy = wy + wh * 0.84;
          const tickCount = 60;
          for (let i = 0; i <= tickCount; i++) {
            const tx = vx0 + (i / tickCount) * vw;
            const maj = i % 5 === 0;
            g.beginPath();
            g.moveTo(tx, vy - (maj ? wh * 0.038 : wh * 0.02));
            g.lineTo(tx, vy + wh * 0.015);
            g.strokeStyle = maj ? 'rgba(244,240,232,0.34)' : 'rgba(244,240,232,0.13)';
            g.lineWidth = maj ? 1.2 : 0.8;
            g.stroke();
          }
          // Glowing vermilion seconds cursor gliding smoothly along the Vernier track
          const secX = vx0 + (s.secF / 60) * vw;
          g.beginPath();
          g.moveTo(secX, vy - wh * 0.062);
          g.lineTo(secX, vy + wh * 0.028);
          g.strokeStyle = '#FF4416';
          g.lineWidth = Math.max(2, ww * 0.005);
          g.lineCap = 'round';
          g.stroke();

          // Subtle diagonal sapphire anti-reflective glass glint
          const glassGlint = g.createLinearGradient(wx, wy, wx + ww * 0.55, wy + wh * 0.85);
          glassGlint.addColorStop(0, 'rgba(255,255,255,0.055)');
          glassGlint.addColorStop(0.45, 'rgba(255,255,255,0.015)');
          glassGlint.addColorStop(0.46, 'rgba(255,255,255,0)');
          glassGlint.addColorStop(1, 'rgba(255,255,255,0)');
          g.fillStyle = glassGlint;
          g.fillRect(wx, wy, ww, wh);
          g.restore();

          // ---- RIGHT BOTTOM BAY: Precision Optical VU Segments & Mechanical Battery Slot ----
          const bayY = H * 0.835;
          const bayH = H * 0.072;

          // Left 62% of bottom bay: 16-segment recessed optical audio VU bar
          const vuX = wx;
          const vuW = ww * 0.62;
          const segs = 16;
          const segGap = Math.max(2, vuW * 0.016);
          const segW = (vuW - segGap * (segs - 1)) / segs;

          const activeLevel = activePlay ? AT.clamp(s.energy * 1.18 + s.bass * 0.35, 0.05, 1.0) : 0;
          for (let i = 0; i < segs; i++) {
            const sx = vuX + i * (segW + segGap);
            const frac = (i + 1) / segs;
            const bandVal = activePlay ? s.bands[i] : 0;
            const lit = activePlay && (frac <= activeLevel || bandVal > 0.72);
            const isPeak = i >= 12;

            rrect(sx, bayY, segW, bayH, segW * 0.32);
            if (lit) {
              g.fillStyle = isPeak ? '#FF4416' : lerpRGB([28, 30, 34], [244, 240, 232], db);
            } else {
              g.fillStyle = lerpRGBA([0, 0, 0], [255, 255, 255], db, AT.lerp(0.09, 0.08, db));
            }
            g.fill();
          }

          // Right 32% of bottom bay: Machined Recessed Battery Fuel Gauge
          const bx = wx + ww * 0.68;
          const bw = ww * 0.32;
          rrect(bx, bayY, bw, bayH, bayH * 0.5);
          g.fillStyle = lerpRGB([198, 196, 189], [10, 11, 13], db);
          g.fill();

          const inset = Math.max(2, bayH * 0.14);
          const fillW = Math.max(bayH * 0.5, (bw - inset * 2) * s.bat);
          rrect(bx + inset, bayY + inset, fillW, bayH - inset * 2, (bayH - inset * 2) * 0.5);
          g.fillStyle = s.bat < 0.2 ? '#FF3B30' : (s.charging ? '#FF4416' : lerpRGB([32, 34, 38], [234, 232, 226], db));
          g.fill();

          g.restore();
        },
        unmount() {},
      };
    },
  });
})();
