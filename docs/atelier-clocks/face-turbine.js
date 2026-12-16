/* FACE 08 · TURBINE — Openworked Haute Horlogerie Flying Tourbillon & Mainspring Reserve
 * Authentic animated mechanical kinematics: 1-minute rotating titanium tourbillon carriage,
 * 4Hz oscillating gold balance wheel, breathing blued-steel hairspring, ruby pivot jewels,
 * and an exposed skeleton mainspring barrel that physically coils with live battery %.
 * Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  AT.register({
    id: 'turbine',
    name: 'TURBINE',
    zh: '镂空陀飞轮',
    tag: 'HAUTE HORLOGERIE · FLYING TOURBILLON',
    desc: '高定镂空飞行陀飞轮机械机芯：左侧 60 秒自转钛金属陀飞轮框架内嵌 4Hz 真实摆动玫瑰金摆轮与呼吸游丝，上方主发条盒卷紧度直觉映射实时电量；右侧悬浮拉丝金属时间与蓝宝石声学条。',
    hint: '轻触左侧陀飞轮切换「暗钌金玫瑰金 / 银钛烤蓝钢」机芯饰面',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;right:5.4%;top:11%;bottom:11%;width:44%;
        display:flex;flex-direction:column;justify-content:space-between;align-items:flex-end;
        text-align:right;pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div style="display:flex;align-items:center;gap:1.5cqw;font-size:3.1cqh;font-weight:500;letter-spacing:0.18em;font-variant-numeric:tabular-nums;opacity:0.55;">
          <span class="tb-date"></span>
          <span style="opacity:0.35">·</span>
          <span class="tb-bat" style="display:inline-flex;align-items:center;gap:0.45cqw;"></span>
        </div>

        <div class="tb-time" style="
          font-size:31cqh;font-weight:300;letter-spacing:-0.048em;line-height:0.92;
          font-variant-numeric:tabular-nums;
        "></div>

        <div style="width:100%;display:flex;flex-direction:column;align-items:flex-end;gap:1.8cqh;pointer-events:auto;">
          <div class="tb-prog-track" style="width:76%;height:2px;border-radius:99px;overflow:hidden;">
            <div class="tb-prog-fill" style="height:100%;width:30%;border-radius:99px;"></div>
          </div>
          <div style="display:flex;align-items:center;gap:2.0cqw;">
            <div style="line-height:1.25;">
              <div class="tb-title" style="font-size:3.8cqh;font-weight:500;letter-spacing:-0.01em;"></div>
              <div class="tb-artist" style="font-size:2.8cqh;font-weight:400;opacity:0.48;"></div>
            </div>
            <div style="display:flex;align-items:center;gap:0.6cqw;">
              <button data-act="prev" class="tb-btn" style="background:none;border:none;width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.58">${AT.ICONS.prev}</button>
              <button data-act="play" class="tb-btn tb-play" style="border:none;width:7.2cqh;height:7.2cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.pause}</button>
              <button data-act="next" class="tb-btn" style="background:none;border:none;width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.58">${AT.ICONS.next}</button>
            </div>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.tb-date');
      const elBat = ui.querySelector('.tb-bat');
      const elTime = ui.querySelector('.tb-time');
      const elTrack = ui.querySelector('.tb-prog-track');
      const elFill = ui.querySelector('.tb-prog-fill');
      const elTitle = ui.querySelector('.tb-title');
      const elArtist = ui.querySelector('.tb-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.tb-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let silverMode = !!ctx.store.silverMode;
      let smBlend = silverMode ? 1 : 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', (e) => {
          const r = canvas.getBoundingClientRect();
          if ((e.clientX - r.left) / Math.max(1, r.width) < 0.55) {
            silverMode = !silverMode;
            ctx.store.silverMode = silverMode;
          }
        });
      }

      const g = canvas.getContext('2d');

      function lRGB(a, b, t) {
        return `rgb(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))})`;
      }
      function lRGBA(a, b, t, al) {
        return `rgba(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))},${al})`;
      }

      function drawGear(cx, cy, rOuter, teeth, angle, fillStyle, strokeStyle, spokes) {
        g.save();
        g.translate(cx, cy);
        g.rotate(angle);
        const rRoot = rOuter * 0.87;
        const rRimIn = rOuter * 0.72;
        const step = (Math.PI * 2) / teeth;

        g.beginPath();
        for (let i = 0; i < teeth; i++) {
          const a0 = i * step;
          const a1 = a0 + step * 0.18;
          const a2 = a0 + step * 0.42;
          const a3 = a0 + step * 0.60;
          if (i === 0) g.moveTo(Math.cos(a0) * rRoot, Math.sin(a0) * rRoot);
          else g.lineTo(Math.cos(a0) * rRoot, Math.sin(a0) * rRoot);
          g.lineTo(Math.cos(a1) * rOuter, Math.sin(a1) * rOuter);
          g.lineTo(Math.cos(a2) * rOuter, Math.sin(a2) * rOuter);
          g.lineTo(Math.cos(a3) * rRoot, Math.sin(a3) * rRoot);
        }
        g.closePath();
        // Cut out openworked interior windows
        g.moveTo(rRimIn, 0);
        g.arc(0, 0, rRimIn, 0, Math.PI * 2, true);
        g.fillStyle = fillStyle;
        g.fill('evenodd');
        if (strokeStyle) {
          g.strokeStyle = strokeStyle;
          g.lineWidth = 0.7;
          g.stroke();
        }

        // Openworked curved spokes
        const spCount = spokes || 5;
        g.strokeStyle = fillStyle;
        g.lineWidth = rOuter * 0.085;
        g.lineCap = 'round';
        for (let k = 0; k < spCount; k++) {
          const a = (k / spCount) * Math.PI * 2;
          g.beginPath();
          g.moveTo(Math.cos(a) * rOuter * 0.18, Math.sin(a) * rOuter * 0.18);
          g.lineTo(Math.cos(a) * rRimIn * 1.03, Math.sin(a) * rRimIn * 1.03);
          g.stroke();
        }

        // Hub collar
        g.beginPath();
        g.arc(0, 0, rOuter * 0.22, 0, Math.PI * 2);
        g.fillStyle = fillStyle;
        g.fill();
        g.restore();
      }

      function drawRuby(cx, cy, r) {
        // Gold chaton setting
        g.beginPath();
        g.arc(cx, cy, r * 1.45, 0, Math.PI * 2);
        g.fillStyle = '#C8A068';
        g.fill();
        // Synthetic pigeon-blood ruby jewel
        const rg = g.createRadialGradient(cx - r * 0.3, cy - r * 0.3, r * 0.1, cx, cy, r);
        rg.addColorStop(0, '#FF688A');
        rg.addColorStop(0.55, '#D81845');
        rg.addColorStop(1, '#6E0720');
        g.beginPath();
        g.arc(cx, cy, r, 0, Math.PI * 2);
        g.fillStyle = rg;
        g.fill();
        // Micro pivot steel pin
        g.beginPath();
        g.arc(cx, cy, r * 0.32, 0, Math.PI * 2);
        g.fillStyle = '#E6E8EE';
        g.fill();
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
          }

          smBlend = AT.lerp(smBlend, silverMode ? 1 : 0, 1 - Math.exp(-s.dt * 7.5));
          const sb = smBlend;

          // Palette: Ruthenium Obsidian + Rose Gold <-> Brushed Silver Titanium + Blued Steel
          const cBg = lRGB([10, 11, 14], [235, 234, 230], sb);
          const cPlate = lRGB([22, 24, 30], [218, 217, 212], sb);
          const cBridge = lRGB([38, 41, 49], [244, 243, 239], sb);
          const cBridgeHi = lRGBA([255, 255, 255], [255, 255, 255], sb, AT.lerp(0.18, 0.92, sb));
          const cBridgeEdge = lRGBA([0, 0, 0], [40, 44, 52], sb, AT.lerp(0.65, 0.20, sb));
          const cGold = lRGB([214, 166, 108], [46, 92, 166], sb); // Rose Gold <-> Blued Steel!
          const cGoldHi = lRGB([246, 210, 158], [105, 158, 232], sb);
          const cSteel = lRGB([165, 170, 180], [88, 94, 104], sb);
          const cInk = lRGB([244, 242, 236], [18, 20, 24], sb);

          ui.style.color = cInk;
          btns.forEach((b) => { b.style.color = cInk; });
          btnPlay.style.background = lRGBA([255, 255, 255], [18, 20, 24], sb, AT.lerp(0.10, 0.08, sb));
          elTrack.style.background = lRGBA([255, 255, 255], [18, 20, 24], sb, 0.12);
          elFill.style.background = cGold;
          elFill.style.width = `${(s.trackFrac * 100).toFixed(2)}%`;

          elDate.textContent = `${s.weekEn} · ${s.monthEn} ${AT.pad(s.day)}`;
          const bolt = s.charging
            ? `<span style="width:2.4cqh;height:2.4cqh;display:inline-flex;color:${cGoldHi}">${AT.ICONS.bolt}</span>`
            : '';
          elBat.innerHTML = `${bolt}${s.batPct}%`;
          elTime.textContent = `${s.hh}:${s.mm}`;

          if (lastTitle !== s.track.title) {
            lastTitle = s.track.title;
            elTitle.textContent = s.track.title;
            elArtist.textContent = s.track.artist;
          }
          if (lastPlay !== s.music) {
            lastPlay = s.music;
            btnPlay.innerHTML = s.music ? AT.ICONS.pause : AT.ICONS.play;
          }

          // ---- Draw Mechanical Calibre Movement ----
          g.save();
          g.scale(ctx.dpr, ctx.dpr);

          // Main frosted dark ruthenium / brushed titanium movement ground
          g.fillStyle = cBg;
          g.fillRect(0, 0, W, H);

          // Subtle Geneva Stripes (Côtes de Genève) on left mechanical chassis
          g.save();
          const stripesX = W * 0.56;
          const stripeW = W * 0.032;
          for (let x = 0; x < stripesX; x += stripeW) {
            const sg = g.createLinearGradient(x, 0, x + stripeW, 0);
            sg.addColorStop(0, lRGBA([255, 255, 255], [0, 0, 0], sb, 0.01));
            sg.addColorStop(0.5, lRGBA([255, 255, 255], [255, 255, 255], sb, AT.lerp(0.035, 0.22, sb)));
            sg.addColorStop(1, lRGBA([0, 0, 0], [0, 0, 0], sb, 0.02));
            g.fillStyle = sg;
            g.fillRect(x, 0, stripeW, H);
          }
          g.restore();

          // Key horological coordinates (Left 52% of 20:9 stage)
          const tcx = W * 0.255;
          const tcy = H * 0.565;
          const tR = H * 0.345; // Flying Tourbillon aperture radius

          // Mainspring Power-Reserve Barrel (upper-right of tourbillon, meshed cleanly!)
          const bcx = tcx + tR * 1.12;
          const bcy = tcy - tR * 0.88;
          const bR = tR * 0.58;

          // Intermediate drive wheel (upper-left of tourbillon)
          const icx = tcx - tR * 1.05;
          const icy = tcy - tR * 0.72;
          const iR = tR * 0.44;

          // ---- 1. Exposed Mainspring Barrel (Live Battery Power Reserve!) ----
          g.save();
          // Recessed barrel cavity
          g.beginPath();
          g.arc(bcx, bcy, bR * 1.06, 0, Math.PI * 2);
          g.fillStyle = lRGB([6, 7, 10], [190, 189, 184], sb);
          g.fill();

          // Outer toothed barrel drum rotates very slowly with charging/time
          const barrelRot = s.t * (s.charging ? 0.35 + s.watts * 0.008 : 0.04);
          drawGear(bcx, bcy, bR, 36, barrelRot, cSteel, cBridgeEdge, 0);

          // Visible Coiled Mainspring inside barrel (tighter coils = higher battery %)
          g.save();
          g.translate(bcx, bcy);
          g.beginPath();
          const turns = 2.6 + s.bat * 3.8; // 2.6 loose turns at 0% -> 6.4 tight coils at 100%!
          const steps = 110;
          for (let i = 0; i <= steps; i++) {
            const u = i / steps;
            const ang = u * turns * Math.PI * 2 + barrelRot * 0.5;
            const rr = AT.lerp(bR * 0.24, bR * 0.72, u);
            const x = Math.cos(ang) * rr;
            const y = Math.sin(ang) * rr;
            if (i === 0) g.moveTo(x, y);
            else g.lineTo(x, y);
          }
          g.strokeStyle = s.bat < 0.2 ? '#FF3B30' : cGold;
          g.lineWidth = Math.max(1.2, bR * 0.048);
          g.stroke();

          // Barrel arbor center & ruby
          drawRuby(0, 0, bR * 0.13);
          g.restore();
          g.restore();

          // ---- 2. Intermediate Acoustic Gear (spins smoothly when music plays!) ----
          const musicGearRot = s.trackPos * 1.45;
          drawGear(icx, icy, iR, 24, -musicGearRot, cGold, cBridgeEdge, 5);
          drawRuby(icx, icy, iR * 0.14);

          // ---- 3. Recessed Flying Tourbillon Circular Aperture ----
          g.save();
          g.beginPath();
          g.arc(tcx, tcy, tR * 1.08, 0, Math.PI * 2);
          g.fillStyle = lRGB([5, 6, 8], [186, 185, 180], sb);
          g.fill();
          // Chamfered aperture rim
          g.strokeStyle = cBridgeHi;
          g.lineWidth = 1.6;
          g.stroke();

          // 60-second precision tourbillon track around aperture lip
          for (let i = 0; i < 60; i++) {
            const a = (i / 60) * Math.PI * 2 - Math.PI / 2;
            const maj = i % 5 === 0;
            g.beginPath();
            g.moveTo(tcx + Math.cos(a) * tR * (maj ? 0.96 : 1.00), tcy + Math.sin(a) * tR * (maj ? 0.96 : 1.00));
            g.lineTo(tcx + Math.cos(a) * tR * 1.055, tcy + Math.sin(a) * tR * 1.055);
            g.strokeStyle = maj ? cGoldHi : lRGBA([255, 255, 255], [20, 22, 26], sb, 0.26);
            g.lineWidth = maj ? 1.5 : 0.8;
            g.stroke();
          }

          // Fixed internal 4th gear ring inside aperture
          drawGear(tcx, tcy, tR * 0.88, 48, 0, lRGB([30, 33, 40], [160, 162, 168], sb), null, 0);

          // ---- 4. Rotating 1-Minute Tourbillon Carriage ----
          const cageAng = (s.secF / 60) * Math.PI * 2;
          g.save();
          g.translate(tcx, tcy);
          g.rotate(cageAng);

          // Subtle shadow under flying carriage
          g.save();
          g.beginPath();
          g.arc(0, tR * 0.04, tR * 0.72, 0, Math.PI * 2);
          g.fillStyle = 'rgba(0,0,0,0.35)';
          g.fill();
          g.restore();

          // Escape wheel (steps smoothly at 8Hz!)
          const beatStep = Math.floor(s.t * 8) * (Math.PI * 2 / 15);
          drawGear(tR * 0.28, -tR * 0.22, tR * 0.24, 15, beatStep, cGold, null, 3);

          // 4Hz Oscillating Gold Balance Wheel (authentic 28,800 vph watch beat!)
          const balAmp = 1.65 + s.energy * 0.25;
          const balOsc = Math.sin(s.t * Math.PI * 8.0) * balAmp;
          g.save();
          g.rotate(balOsc);
          // Rim of balance wheel
          g.beginPath();
          g.arc(0, 0, tR * 0.68, 0, Math.PI * 2);
          g.strokeStyle = cGoldHi;
          g.lineWidth = tR * 0.075;
          g.stroke();
          // Micro poising inertia screws around balance rim (12 tiny screws)
          for (let k = 0; k < 12; k++) {
            const a = (k / 12) * Math.PI * 2;
            g.beginPath();
            g.arc(Math.cos(a) * tR * 0.74, Math.sin(a) * tR * 0.74, tR * 0.026, 0, Math.PI * 2);
            g.fillStyle = cGold;
            g.fill();
          }
          // Balance crossbar
          g.beginPath();
          g.moveTo(-tR * 0.66, 0);
          g.lineTo(tR * 0.66, 0);
          g.strokeStyle = cGold;
          g.lineWidth = tR * 0.052;
          g.stroke();
          g.restore();

          // Breathing Blued-Steel Hairspring (physically expands & contracts in sync with balance wheel!)
          const breath = 1.0 + Math.sin(s.t * Math.PI * 8.0) * 0.085;
          g.beginPath();
          const hTurns = 4.2;
          for (let i = 0; i <= 90; i++) {
            const u = i / 90;
            const a = u * hTurns * Math.PI * 2;
            const r = AT.lerp(tR * 0.11, tR * 0.42 * breath, u);
            const x = Math.cos(a) * r;
            const y = Math.sin(a) * r;
            if (i === 0) g.moveTo(x, y);
            else g.lineTo(x, y);
          }
          g.strokeStyle = sb < 0.5 ? '#66B0FF' : '#2458B8';
          g.lineWidth = Math.max(1.0, tR * 0.017);
          g.stroke();

          // Sculpted 3-Arm Openworked Titanium Tourbillon Upper Bridge
          const bGrad = g.createLinearGradient(-tR * 0.85, -tR * 0.85, tR * 0.85, tR * 0.85);
          bGrad.addColorStop(0, lRGB([212, 216, 224], [255, 255, 255], sb));
          bGrad.addColorStop(0.5, lRGB([112, 118, 130], [176, 178, 184], sb));
          bGrad.addColorStop(1, lRGB([188, 192, 202], [236, 236, 232], sb));

          for (let k = 0; k < 3; k++) {
            g.save();
            g.rotate(k * (Math.PI * 2 / 3) - Math.PI / 2);
            g.beginPath();
            g.moveTo(-tR * 0.065, -tR * 0.16);
            g.lineTo(-tR * 0.025, -tR * 0.88);
            g.lineTo(tR * 0.025, -tR * 0.88);
            g.lineTo(tR * 0.065, -tR * 0.16);
            g.closePath();
            g.fillStyle = bGrad;
            g.fill();
            g.strokeStyle = cBridgeEdge;
            g.lineWidth = 0.8;
            g.stroke();
            g.restore();
          }

          // Pointed Seconds Index Tip on top arm (reads 0..60s against aperture scale!)
          g.beginPath();
          g.moveTo(0, -tR * 1.00);
          g.lineTo(-tR * 0.042, -tR * 0.84);
          g.lineTo(tR * 0.042, -tR * 0.84);
          g.closePath();
          g.fillStyle = '#E0244A';
          g.fill();

          // Center Titanium Hub & Ruby Jewel
          drawRuby(0, 0, tR * 0.105);
          g.restore(); // end rotating tourbillon cage

          // ---- 5. Architectural Chamfered Structural Bridge Span ----
          g.save();
          g.beginPath();
          g.moveTo(tcx - tR * 1.35, tcy + tR * 0.92);
          g.quadraticCurveTo(tcx, tcy + tR * 1.18, tcx + tR * 1.32, tcy + tR * 0.62);
          g.strokeStyle = cBridge;
          g.lineWidth = tR * 0.12;
          g.lineCap = 'round';
          g.stroke();
          g.strokeStyle = cBridgeHi;
          g.lineWidth = 1.2;
          g.stroke();
          g.restore();

          g.restore(); // end tourbillon aperture
          g.restore();
        },
        unmount() {},
      };
    },
  });
})();
