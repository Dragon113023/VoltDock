/* FACE 02 · ORBITA — Ressence-Inspired Oil-Filled Planetary Horology & Tactile Music Wheel
 * True epicyclic kinematics: hour, seconds, and power sub-dials orbit flush inside
 * the rotating master minute carrier disc while counter-rotating to keep every numeral upright.
 * Paired with a B&O-inspired rotating anodized music disc. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  AT.register({
    id: 'orbita',
    name: 'ORBITA',
    zh: '流体行星盘',
    tag: 'PLANETARY HOROLOGY · OIL-FILLED SAPPHIRE',
    desc: '致敬 Ressence Type 3 注油蓝宝石机械表盘：彻底取消传统中轴指针，小时、秒钟与电量三个行星子盘嵌平于主分钟圆盘内持续公转，同时反向自转保持刻度永远正向朝上；右侧配阳极氧化旋转音乐碟。',
    hint: '轻触左侧行星表盘切换「黑曜石蓝宝石 / 钛白瓷面」· 点击右侧碟片控制播放',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      // Right-column minimal interactive controls (positioned cleanly over the right half)
      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;right:5.2%;top:10.5%;bottom:10.5%;width:39.5%;
        display:flex;flex-direction:column;justify-content:space-between;
        pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div>
          <div class="orb-date" style="font-size:3.2cqh;font-weight:500;letter-spacing:0.20em;opacity:0.48;margin-bottom:1.4cqh;"></div>
          <div class="orb-time" style="font-size:26.5cqh;font-weight:300;letter-spacing:-0.05em;line-height:0.92;font-variant-numeric:tabular-nums;"></div>
        </div>
        <div class="orb-sep" style="height:1px;width:100%;opacity:0.13;"></div>
        <div class="orb-audio" style="display:flex;align-items:center;gap:2.8cqw;pointer-events:auto;">
          <div class="orb-disc-hit" style="width:26cqh;height:26cqh;flex-shrink:0;cursor:pointer;border-radius:50%;"></div>
          <div style="min-width:0;flex:1;">
            <div class="orb-title" style="font-size:4.6cqh;font-weight:500;letter-spacing:-0.015em;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"></div>
            <div class="orb-artist" style="font-size:3.3cqh;font-weight:400;opacity:0.52;margin-top:0.5cqh;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"></div>
            <div style="display:flex;align-items:center;gap:1.1cqw;margin-top:2.4cqh;">
              <button data-act="prev" class="orb-btn" style="background:none;border:none;width:5.8cqh;height:5.8cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;transition:transform .15s,opacity .2s">${AT.ICONS.prev}</button>
              <button data-act="play" class="orb-btn orb-play" style="border:none;width:7.8cqh;height:7.8cqh;padding:1.8cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;transition:transform .15s,background .2s">${AT.ICONS.pause}</button>
              <button data-act="next" class="orb-btn" style="background:none;border:none;width:5.8cqh;height:5.8cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%;transition:transform .15s,opacity .2s">${AT.ICONS.next}</button>
            </div>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.orb-date');
      const elTime = ui.querySelector('.orb-time');
      const elSep = ui.querySelector('.orb-sep');
      const elTitle = ui.querySelector('.orb-title');
      const elArtist = ui.querySelector('.orb-artist');
      const discHit = ui.querySelector('.orb-disc-hit');
      const btnPrev = ui.querySelector('[data-act="prev"]');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btnNext = ui.querySelector('[data-act="next"]');

      btnPrev.addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      btnNext.addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });
      discHit.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      // Light / Dark titanium material toggle on tapping the watch dial
      let lightMode = !!ctx.store.lightMode;
      let themeBlend = lightMode ? 1 : 0;
      let discAngle = 0;
      let discVel = 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', (e) => {
          const r = canvas.getBoundingClientRect();
          const nx = (e.clientX - r.left) / Math.max(1, r.width);
          if (nx < 0.58) {
            lightMode = !lightMode;
            ctx.store.lightMode = lightMode;
          }
        });
      }

      const g = canvas.getContext('2d');

      function mixColor(a, b, t) {
        return `rgb(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))})`;
      }
      function mixRgba(a, b, t, alpha) {
        return `rgba(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))},${alpha})`;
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

          themeBlend = AT.lerp(themeBlend, lightMode ? 1 : 0, 1 - Math.exp(-s.dt * 8));
          const tb = themeBlend;

          // Smooth rotational inertia for the right-hand music wheel
          const targetVel = s.music ? 1.15 : 0;
          discVel = AT.lerp(discVel, targetVel, 1 - Math.exp(-s.dt * 4.5));
          discAngle += discVel * s.dt;

          // Palette interpolation (Dark Obsidian Sapphire <-> Titanium Ivory)
          const cBg = mixColor([6, 7, 10], [238, 236, 230], tb);
          const cDial = mixColor([11, 13, 18], [246, 244, 239], tb);
          const cDisc = mixColor([15, 17, 23], [242, 240, 234], tb);
          const cSeam = mixRgba([0, 0, 0], [40, 38, 34], tb, AT.lerp(0.85, 0.20, tb));
          const cSeamHi = mixRgba([255, 255, 255], [255, 255, 255], tb, AT.lerp(0.08, 0.85, tb));
          const cInk = mixColor([244, 243, 238], [18, 19, 22], tb);
          const cMuted = mixRgba([244, 243, 238], [18, 19, 22], tb, 0.42);
          const cAccent = mixColor([255, 92, 42], [230, 68, 24], tb);
          const cCharge = s.bat < 0.2 ? '#FF4238' : (s.charging ? '#34D399' : cAccent);

          // Apply matching text colors to right UI
          ui.style.color = cInk;
          elSep.style.background = cInk;
          btnPrev.style.color = cInk;
          btnNext.style.color = cInk;
          btnPrev.style.opacity = '0.52';
          btnNext.style.opacity = '0.52';
          btnPlay.style.background = mixRgba([255, 255, 255], [18, 19, 22], tb, AT.lerp(0.12, 0.08, tb));
          btnPlay.style.color = cInk;

          elDate.textContent = `${s.weekEn} · ${s.monthEn} ${AT.pad(s.day)}`;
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

          // ---- Draw Canvas ----
          g.save();
          g.scale(ctx.dpr, ctx.dpr);
          g.fillStyle = cBg;
          g.fillRect(0, 0, W, H);

          // Ambient soft stage studio light behind dial
          const cx = W * 0.295;
          const cy = H * 0.50;
          const R = H * 0.435;

          const bgGlow = g.createRadialGradient(cx, cy, R * 0.4, cx, cy, R * 1.45);
          bgGlow.addColorStop(0, mixRgba([38, 48, 72], [255, 255, 255], tb, AT.lerp(0.18, 0.65, tb)));
          bgGlow.addColorStop(1, 'rgba(0,0,0,0)');
          g.fillStyle = bgGlow;
          g.fillRect(0, 0, W * 0.62, H);

          // Outer machined case shadow
          g.save();
          g.beginPath();
          g.arc(cx, cy, R * 1.035, 0, Math.PI * 2);
          g.shadowColor = mixRgba([0, 0, 0], [30, 28, 22], tb, AT.lerp(0.8, 0.16, tb));
          g.shadowBlur = R * 0.18;
          g.shadowOffsetY = R * 0.04;
          const bezelGrad = g.createLinearGradient(cx - R, cy - R, cx + R, cy + R);
          bezelGrad.addColorStop(0, mixColor([58, 62, 72], [255, 254, 252], tb));
          bezelGrad.addColorStop(0.5, mixColor([22, 24, 30], [218, 215, 208], tb));
          bezelGrad.addColorStop(1, mixColor([42, 46, 56], [242, 240, 234], tb));
          g.fillStyle = bezelGrad;
          g.fill();
          g.restore();

          // Main oil-filled dial base
          g.beginPath();
          g.arc(cx, cy, R, 0, Math.PI * 2);
          g.fillStyle = cDial;
          g.fill();

          // Fixed Outer 60-Minute Chapter Ring
          for (let i = 0; i < 60; i++) {
            const ang = (i / 60) * Math.PI * 2 - Math.PI / 2;
            const isMajor = i % 5 === 0;
            const isQuarter = i % 15 === 0;
            const rOut = R * 0.965;
            const rIn = R * (isQuarter ? 0.895 : isMajor ? 0.912 : 0.938);
            g.beginPath();
            g.moveTo(cx + Math.cos(ang) * rIn, cy + Math.sin(ang) * rIn);
            g.lineTo(cx + Math.cos(ang) * rOut, cy + Math.sin(ang) * rOut);
            g.strokeStyle = isMajor ? cInk : cMuted;
            g.lineWidth = isQuarter ? R * 0.015 : isMajor ? R * 0.010 : R * 0.0055;
            g.lineCap = 'round';
            g.stroke();
          }

          // Subtle quarter-hour chapter indices (15, 30, 45, 60)
          g.font = `500 ${R * 0.068}px "Inter","SF Pro Display",sans-serif`;
          g.fillStyle = cMuted;
          g.textAlign = 'center';
          g.textBaseline = 'middle';
          [60, 15, 30, 45].forEach((val, idx) => {
            const a = idx * Math.PI / 2 - Math.PI / 2;
            const tx = cx + Math.cos(a) * R * 0.842;
            const ty = cy + Math.sin(a) * R * 0.842;
            // Only draw outside carrier if space allows — actually put them subtly on the chapter rim!
            // Skip inside carrier so they never collide with rotating master disc; instead keep chapter ticks ultra pure!
          });

          // ---- Rotating Master Minute Carrier Disc ----
          const rMaster = R * 0.865;
          const minAngle = (s.minF / 60) * Math.PI * 2; // 0 at 12 o'clock, clockwise

          g.save();
          g.translate(cx, cy);
          g.rotate(minAngle);

          // Master disc surface + razor-thin flush seam + subtle radial satin tone
          g.beginPath();
          g.arc(0, 0, rMaster, 0, Math.PI * 2);
          const masterGrad = g.createRadialGradient(-rMaster * 0.25, -rMaster * 0.25, rMaster * 0.05, 0, 0, rMaster);
          masterGrad.addColorStop(0, mixColor([24, 27, 36], [248, 246, 241], tb));
          masterGrad.addColorStop(1, cDisc);
          g.fillStyle = masterGrad;
          g.fill();
          g.lineWidth = Math.max(1, R * 0.0065);
          g.strokeStyle = cSeam;
          g.stroke();
          g.beginPath();
          g.arc(0, 0, rMaster - R * 0.006, 0, Math.PI * 2);
          g.lineWidth = Math.max(0.7, R * 0.0035);
          g.strokeStyle = mixRgba([255, 255, 255], [255, 255, 255], tb, AT.lerp(0.14, 0.9, tb));
          g.stroke();

          // Signature Minute Pointer Wedge pointing straight up (12 o'clock in carrier space -> current minute!)
          g.beginPath();
          g.moveTo(0, -rMaster * 0.995);
          g.lineTo(-R * 0.026, -rMaster * 0.84);
          g.lineTo(R * 0.026, -rMaster * 0.84);
          g.closePath();
          g.fillStyle = cAccent;
          g.fill();

          // Hairline minute track tail
          g.beginPath();
          g.moveTo(0, -rMaster * 0.83);
          g.lineTo(0, -rMaster * 0.68);
          g.strokeStyle = cAccent;
          g.lineWidth = R * 0.011;
          g.lineCap = 'round';
          g.stroke();

          // Helper to draw an embedded flush planetary sub-dial
          function drawPlanet(lx, ly, rad, renderInside) {
            g.save();
            g.translate(lx, ly);
            // Flush disc groove
            g.beginPath();
            g.arc(0, 0, rad, 0, Math.PI * 2);
            g.fillStyle = mixColor([18, 21, 29], [250, 248, 244], tb);
            g.fill();
            g.lineWidth = Math.max(1, R * 0.0065);
            g.strokeStyle = cSeam;
            g.stroke();
            g.beginPath();
            g.arc(0, 0, rad - R * 0.005, 0, Math.PI * 2);
            g.lineWidth = Math.max(0.5, R * 0.003);
            g.strokeStyle = cSeamHi;
            g.stroke();

            // Counter-rotate so everything inside stays 100% upright in world space!
            g.rotate(-minAngle);
            renderInside(rad);
            g.restore();
          }

          // 1) HOUR PLANETARY SUB-DIAL (below center in carrier space -> opposite minute pointer)
          const rHour = rMaster * 0.435;
          drawPlanet(0, rMaster * 0.43, rHour, (r) => {
            // 12 crisp hour baton ticks
            for (let h = 0; h < 12; h++) {
              const a = (h / 12) * Math.PI * 2 - Math.PI / 2;
              const isCard = h % 3 === 0;
              g.beginPath();
              g.moveTo(Math.cos(a) * r * (isCard ? 0.78 : 0.84), Math.sin(a) * r * (isCard ? 0.78 : 0.84));
              g.lineTo(Math.cos(a) * r * 0.92, Math.sin(a) * r * 0.92);
              g.strokeStyle = isCard ? cInk : cMuted;
              g.lineWidth = isCard ? r * 0.042 : r * 0.022;
              g.lineCap = 'round';
              g.stroke();
            }
            // Upright crisp Swiss cardinal hour numerals (12, 3, 6, 9)
            g.font = `500 ${r * 0.24}px "Inter","SF Pro Display",sans-serif`;
            g.fillStyle = cInk;
            g.textAlign = 'center';
            g.textBaseline = 'middle';
            const cardinals = [[12, 0, -0.57], [3, 0.59, 0], [6, 0, 0.59], [9, -0.59, 0]];
            cardinals.forEach(([num, ox, oy]) => {
              g.fillText(String(num), ox * r, oy * r + r * 0.015);
            });

            // Precision Hour Hand
            const hrAng = (s.hrF / 12) * Math.PI * 2 - Math.PI / 2;
            g.beginPath();
            g.moveTo(-Math.cos(hrAng) * r * 0.14, -Math.sin(hrAng) * r * 0.14);
            g.lineTo(Math.cos(hrAng) * r * 0.52, Math.sin(hrAng) * r * 0.52);
            g.strokeStyle = cInk;
            g.lineWidth = r * 0.075;
            g.lineCap = 'round';
            g.stroke();

            // Center pivot jewel
            g.beginPath();
            g.arc(0, 0, r * 0.07, 0, Math.PI * 2);
            g.fillStyle = cAccent;
            g.fill();
          });

          // 2) SECONDS PLANETARY SUB-DIAL (upper-left in carrier space)
          const rSec = rMaster * 0.255;
          const secOrbDist = rMaster * 0.56;
          const secOrbAng = -Math.PI * 0.765; // -137.7 deg
          drawPlanet(Math.cos(secOrbAng) * secOrbDist, Math.sin(secOrbAng) * secOrbDist, rSec, (r) => {
            for (let i = 0; i < 12; i++) {
              const a = (i / 12) * Math.PI * 2 - Math.PI / 2;
              g.beginPath();
              g.moveTo(Math.cos(a) * r * 0.78, Math.sin(a) * r * 0.78);
              g.lineTo(Math.cos(a) * r * 0.90, Math.sin(a) * r * 0.90);
              g.strokeStyle = i % 3 === 0 ? cInk : cMuted;
              g.lineWidth = i % 3 === 0 ? r * 0.045 : r * 0.025;
              g.lineCap = 'round';
              g.stroke();
            }
            // Sweeping 60fps vermilion second hand
            const sa = (s.secF / 60) * Math.PI * 2 - Math.PI / 2;
            g.beginPath();
            g.moveTo(-Math.cos(sa) * r * 0.22, -Math.sin(sa) * r * 0.22);
            g.lineTo(Math.cos(sa) * r * 0.74, Math.sin(sa) * r * 0.74);
            g.strokeStyle = cAccent;
            g.lineWidth = r * 0.055;
            g.lineCap = 'round';
            g.stroke();

            g.beginPath();
            g.arc(0, 0, r * 0.075, 0, Math.PI * 2);
            g.fillStyle = cInk;
            g.fill();
          });

          // 3) BATTERY / POWER MICRO-PLANET (upper-right in carrier space)
          const rBat = rMaster * 0.225;
          const batOrbDist = rMaster * 0.56;
          const batOrbAng = -Math.PI * 0.235; // -42.3 deg
          drawPlanet(Math.cos(batOrbAng) * batOrbDist, Math.sin(batOrbAng) * batOrbDist, rBat, (r) => {
            const startA = Math.PI * 0.75;
            const spanA = Math.PI * 1.5;
            // Track arc
            g.beginPath();
            g.arc(0, 0, r * 0.74, startA, startA + spanA);
            g.strokeStyle = mixRgba([255, 255, 255], [0, 0, 0], tb, 0.12);
            g.lineWidth = r * 0.11;
            g.lineCap = 'round';
            g.stroke();

            // Active battery arc
            const endA = startA + spanA * AT.clamp(s.bat, 0.02, 1);
            g.beginPath();
            g.arc(0, 0, r * 0.74, startA, endA);
            g.strokeStyle = cCharge;
            g.lineWidth = r * 0.11;
            g.lineCap = 'round';
            g.stroke();

            // Subtle charging pulse ember at arc tip
            if (s.charging) {
              const pulse = 0.55 + 0.45 * Math.sin(s.t * 3.8);
              g.beginPath();
              g.arc(Math.cos(endA) * r * 0.74, Math.sin(endA) * r * 0.74, r * 0.11, 0, Math.PI * 2);
              g.fillStyle = `rgba(255,255,255,${(pulse * 0.85).toFixed(2)})`;
              g.fill();
            }

            // Crisp upright numeric battery %
            g.font = `600 ${r * 0.46}px "Inter","SF Pro Display",sans-serif`;
            g.fillStyle = cInk;
            g.textAlign = 'center';
            g.textBaseline = 'middle';
            g.fillText(String(s.batPct), 0, r * 0.04);
          });

          g.restore(); // end rotating carrier disc

          // ---- Oil-Filled Domed Sapphire Crystal Fresnel Glare ----
          g.save();
          g.beginPath();
          g.arc(cx, cy, R, 0, Math.PI * 2);
          g.clip();

          // Subtle convex dome edge darkening (oil-filled depth)
          const domeShade = g.createRadialGradient(cx, cy, R * 0.76, cx, cy, R * 1.02);
          domeShade.addColorStop(0, 'rgba(0,0,0,0)');
          domeShade.addColorStop(0.82, 'rgba(0,0,0,0)');
          domeShade.addColorStop(1, mixRgba([0, 0, 0], [30, 28, 22], tb, AT.lerp(0.52, 0.18, tb)));
          g.fillStyle = domeShade;
          g.fillRect(cx - R, cy - R, R * 2, R * 2);

          // Curved sapphire specular highlight gliding gently with tilt
          const gx = cx - R * 0.36 + s.tiltX * R * 0.18;
          const gy = cy - R * 0.42 + s.tiltY * R * 0.15;
          const glare = g.createRadialGradient(gx, gy, R * 0.02, gx, gy, R * 0.92);
          glare.addColorStop(0, mixRgba([205, 228, 255], [255, 255, 255], tb, AT.lerp(0.16, 0.38, tb)));
          glare.addColorStop(0.45, mixRgba([165, 200, 255], [255, 255, 255], tb, AT.lerp(0.045, 0.11, tb)));
          glare.addColorStop(1, 'rgba(255,255,255,0)');
          g.fillStyle = glare;
          g.fillRect(cx - R, cy - R, R * 2, R * 2);

          // Crisp hairline curved rim reflection
          g.beginPath();
          g.arc(cx, cy, R * 0.985, -Math.PI * 0.88 + s.tiltX * 0.15, -Math.PI * 0.24 + s.tiltX * 0.15);
          g.strokeStyle = mixRgba([218, 236, 255], [255, 255, 255], tb, AT.lerp(0.36, 0.82, tb));
          g.lineWidth = Math.max(1.2, R * 0.010);
          g.lineCap = 'round';
          g.stroke();
          g.restore();

          // ---- Right Column: B&O-Inspired Tactile Rotating Music Disc ----
          const hitR = discHit.getBoundingClientRect();
          const rootR = root.getBoundingClientRect();
          if (hitR.width > 4) {
            const dcx = (hitR.left - rootR.left) + hitR.width * 0.5;
            const dcy = (hitR.top - rootR.top) + hitR.height * 0.5;
            const dR = hitR.width * 0.46;

            // Outer song progress ring
            g.beginPath();
            g.arc(dcx, dcy, dR * 1.07, 0, Math.PI * 2);
            g.strokeStyle = mixRgba([255, 255, 255], [0, 0, 0], tb, 0.10);
            g.lineWidth = Math.max(1.5, dR * 0.055);
            g.stroke();

            g.beginPath();
            g.arc(dcx, dcy, dR * 1.07, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * s.trackFrac);
            g.strokeStyle = s.track.accent;
            g.lineWidth = Math.max(1.5, dR * 0.06);
            g.lineCap = 'round';
            g.stroke();

            // Rotating anodized aluminum / micro-vinyl disc
            g.save();
            g.translate(dcx, dcy);
            g.rotate(discAngle);

            g.beginPath();
            g.arc(0, 0, dR, 0, Math.PI * 2);
            g.fillStyle = mixColor([22, 24, 31], [224, 221, 214], tb);
            g.fill();

            // Anisotropic metallic sheen wedges
            for (let k = 0; k < 2; k++) {
              g.save();
              g.rotate(k * Math.PI - discAngle * 0.7 + s.tiltX * 0.35);
              const sheen = g.createLinearGradient(-dR, -dR * 0.4, dR, dR * 0.4);
              sheen.addColorStop(0, 'rgba(255,255,255,0)');
              sheen.addColorStop(0.5, mixRgba([255, 255, 255], [255, 255, 255], tb, AT.lerp(0.14, 0.55, tb)));
              sheen.addColorStop(1, 'rgba(255,255,255,0)');
              g.beginPath();
              g.moveTo(0, 0);
              g.arc(0, 0, dR * 0.98, -0.42, 0.42);
              g.closePath();
              g.fillStyle = sheen;
              g.fill();
              g.restore();
            }

            // Fine concentric acoustic grooves
            for (let r = 0.46; r <= 0.90; r += 0.11) {
              g.beginPath();
              g.arc(0, 0, dR * r, 0, Math.PI * 2);
              g.strokeStyle = mixRgba([255, 255, 255], [0, 0, 0], tb, 0.08);
              g.lineWidth = 0.7;
              g.stroke();
            }

            // Rotational tactile index notch
            g.beginPath();
            g.arc(dR * 0.72, 0, dR * 0.055, 0, Math.PI * 2);
            g.fillStyle = cAccent;
            g.fill();

            // Inner harmonic color label & machined spindle hole
            g.beginPath();
            g.arc(0, 0, dR * 0.34, 0, Math.PI * 2);
            g.fillStyle = s.track.accent;
            g.fill();

            g.beginPath();
            g.arc(0, 0, dR * 0.10, 0, Math.PI * 2);
            g.fillStyle = cBg;
            g.fill();
            g.restore();
          }

          g.restore();
        },
        unmount() {},
      };
    },
  });
})();
