/* FACE 11 · SOLARI — MoMA Cifra 3 / Braun 3D Rotating Cylindrical Mechanical Drums
 * Five recessed precision curved drums (4 monumental time drums + 1 continuously rolling
 * vermilion seconds drum) with authentic cosine cylindrical foreshortening and recessed
 * lighting, paired with tactile mid-century audio transport. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  AT.register({
    id: 'solari',
    name: 'SOLARI',
    zh: '机械滚筒',
    tag: '3D CYLINDER DRUMS · CIFRA 3 / BRAUN',
    desc: '致敬纽约现代艺术博物馆永久馆藏 Solari Cifra 3 与 Braun 工业经典：四枚深凹 3D 曲面机械数字滚筒配真实余弦透视滚转，最右侧朱红微距秒筒持续丝滑滚动，底部集成极简声学进度与机械电量槽。',
    hint: '轻触外壳切换「哑光曜石黑 / 博物馆暖白」· 观察最右侧朱红秒滚筒连续 3D 曲面滚动',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;left:5.4%;right:5.4%;bottom:7.2%;
        display:flex;justify-content:space-between;align-items:center;gap:2cqw;
        pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div style="display:flex;align-items:center;gap:1.8cqw;font-size:3.1cqh;font-weight:500;letter-spacing:0.14em;font-variant-numeric:tabular-nums;">
          <span class="sl-date" style="opacity:0.50;"></span>
          <span class="sl-bat" style="display:inline-flex;align-items:center;gap:0.55cqw;opacity:0.86;"></span>
        </div>

        <div style="display:flex;align-items:center;gap:2.0cqw;pointer-events:auto;">
          <div style="text-align:right;line-height:1.22;">
            <div class="sl-title" style="font-size:3.5cqh;font-weight:600;letter-spacing:-0.015em;"></div>
            <div class="sl-artist" style="font-size:2.6cqh;font-weight:400;opacity:0.48;"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.7cqw;">
            <button data-act="prev" class="sl-btn" style="background:none;border:none;width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.58">${AT.ICONS.prev}</button>
            <button data-act="play" class="sl-btn sl-play" style="border:none;width:7.0cqh;height:7.0cqh;padding:1.6cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.pause}</button>
            <button data-act="next" class="sl-btn" style="background:none;border:none;width:5.4cqh;height:5.4cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.58">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.sl-date');
      const elBat = ui.querySelector('.sl-bat');
      const elTitle = ui.querySelector('.sl-title');
      const elArtist = ui.querySelector('.sl-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.sl-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let creamMode = !!ctx.store.creamMode;
      let cmBlend = creamMode ? 1 : 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          creamMode = !creamMode;
          ctx.store.creamMode = creamMode;
        });
      }

      const g = canvas.getContext('2d');

      function lRGB(a, b, t) {
        return `rgb(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))})`;
      }
      function lRGBA(a, b, t, al) {
        return `rgba(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))},${al})`;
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

      // Draw a single 3D curved cylindrical digit drum
      function drawDrum(x, y, w, h, valueFloat, modulus, opts) {
        const { drumTop, drumMid, drumBot, ink, isRed, radius, labelFmt } = opts;
        const r = radius || h * 0.08;

        // Outer machined recessed housing bezel
        rrect(x - 2, y - 2, w + 4, h + 4, r + 2);
        const lip = g.createLinearGradient(x, y, x, y + h);
        lip.addColorStop(0, lRGBA([0, 0, 0], [0, 0, 0], cmBlend, AT.lerp(0.85, 0.25, cmBlend)));
        lip.addColorStop(1, lRGBA([255, 255, 255], [255, 255, 255], cmBlend, AT.lerp(0.14, 0.85, cmBlend)));
        g.fillStyle = lip;
        g.fill();

        g.save();
        rrect(x, y, w, h, r);
        g.clip();

        // 3D cylindrical vertical lighting gradient
        const cyl = g.createLinearGradient(x, y, x, y + h);
        cyl.addColorStop(0.00, drumTop);
        cyl.addColorStop(0.18, drumMid);
        cyl.addColorStop(0.42, isRed ? '#F55528' : lRGB([38, 40, 46], [254, 253, 250], cmBlend));
        cyl.addColorStop(0.76, drumMid);
        cyl.addColorStop(1.00, drumBot);
        g.fillStyle = cyl;
        g.fillRect(x, y, w, h);

        // Subtle horizontal mechanical drum grain & center tangent gleam
        const gleam = g.createLinearGradient(x, y + h * 0.26, x, y + h * 0.44);
        gleam.addColorStop(0, 'rgba(255,255,255,0)');
        gleam.addColorStop(0.5, isRed ? 'rgba(255,255,255,0.16)' : lRGBA([255, 255, 255], [255, 255, 255], cmBlend, AT.lerp(0.06, 0.45, cmBlend)));
        gleam.addColorStop(1, 'rgba(255,255,255,0)');
        g.fillStyle = gleam;
        g.fillRect(x, y + h * 0.24, w, h * 0.22);

        // Render prev / current / next numerals mapped onto the curved cylinder surface!
        const baseInt = Math.floor(valueFloat);
        const frac = valueFloat - baseInt;
        const cylR = h * 0.56;
        const angularPitch = 0.84; // radians between adjacent numbers on the wheel
        const fontSize = labelFmt ? Math.min(w * 0.62, h * 0.34) : Math.min(w * 0.82, h * 0.68);
        g.font = `600 ${fontSize}px "Inter","Helvetica Neue","SF Pro Display",sans-serif`;
        g.textAlign = 'center';
        g.textBaseline = 'middle';

        for (let d = -1; d <= 1; d++) {
          const val = ((baseInt + d) % modulus + modulus) % modulus;
          const phi = (d - frac) * angularPitch; // angle from center tangent
          if (Math.abs(phi) > 1.38) continue;

          const py = y + h * 0.5 + Math.sin(phi) * cylR;
          const scaleY = Math.max(0.08, Math.cos(phi));
          const fade = Math.pow(scaleY, 1.55);

          g.save();
          g.translate(x + w * 0.5, py);
          g.scale(1.0, scaleY);
          g.globalAlpha = fade;
          g.fillStyle = ink;
          const str = labelFmt ? labelFmt(val) : String(val);
          g.fillText(str, 0, fontSize * 0.03);
          g.restore();
        }

        // Deep top & bottom recessed aperture curvature shadows (the unmistakable 3D cylinder feel!)
        const topSh = g.createLinearGradient(x, y, x, y + h * 0.24);
        topSh.addColorStop(0, 'rgba(0,0,0,0.72)');
        topSh.addColorStop(1, 'rgba(0,0,0,0)');
        g.fillStyle = topSh;
        g.fillRect(x, y, w, h * 0.25);

        const botSh = g.createLinearGradient(x, y + h * 0.76, x, y + h);
        botSh.addColorStop(0, 'rgba(0,0,0,0)');
        botSh.addColorStop(1, 'rgba(0,0,0,0.68)');
        g.fillStyle = botSh;
        g.fillRect(x, y + h * 0.75, w, h * 0.26);

        g.restore();
      }

      // Smooth mechanical roll easing in last 0.45s before minute/hour flip
      function rollEase(t) {
        return t * t * (3 - 2 * t);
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

          cmBlend = AT.lerp(cmBlend, creamMode ? 1 : 0, 1 - Math.exp(-s.dt * 7.5));
          const cb = cmBlend;

          const cShellA = lRGB([22, 23, 27], [240, 238, 231], cb);
          const cShellB = lRGB([11, 12, 15], [224, 221, 213], cb);
          const cInk = lRGB([244, 242, 236], [20, 21, 24], cb);
          const cDrumTop = lRGB([10, 11, 14], [198, 195, 188], cb);
          const cDrumMid = lRGB([25, 27, 32], [244, 242, 236], cb);
          const cDrumBot = lRGB([9, 10, 13], [190, 187, 180], cb);

          ui.style.color = cInk;
          btns.forEach((b) => { b.style.color = cInk; });
          btnPlay.style.background = lRGBA([255, 255, 255], [20, 21, 24], cb, AT.lerp(0.10, 0.08, cb));

          elDate.textContent = `${s.weekEn} · ${s.monthEn} ${AT.pad(s.day)}`;
          const dotCol = s.bat < 0.2 ? '#FF3B30' : (s.charging ? '#E8451C' : cInk);
          elBat.innerHTML = `<span style="width:1.45cqh;height:1.45cqh;border-radius:50%;background:${dotCol};${s.charging ? 'box-shadow:0 0 7px rgba(232,69,28,0.8);' : ''}display:inline-block"></span>${s.batPct}%`;

          if (lastTitle !== s.track.title) {
            lastTitle = s.track.title;
            elTitle.textContent = s.track.title;
            elArtist.textContent = s.track.artist;
          }
          if (lastPlay !== s.music) {
            lastPlay = s.music;
            btnPlay.innerHTML = s.music ? AT.ICONS.pause : AT.ICONS.play;
          }

          // ---- Render Canvas ----
          g.save();
          g.scale(ctx.dpr, ctx.dpr);

          // Precision molded Cifra chassis
          const bg = g.createLinearGradient(0, 0, 0, H);
          bg.addColorStop(0, cShellA);
          bg.addColorStop(1, cShellB);
          g.fillStyle = bg;
          g.fillRect(0, 0, W, H);

          // Compute continuous rolling digit floats (mechanical carry during last 0.45s of minute!)
          const secRollWindow = 0.48;
          const mCarry = s.secF > (60 - secRollWindow)
            ? rollEase((s.secF - (60 - secRollWindow)) / secRollWindow)
            : 0;
          const m1Val = (s.m % 10) + mCarry;
          const m10Carry = (s.m % 10 === 9) ? mCarry : 0;
          const m10Val = Math.floor(s.m / 10) + m10Carry;

          const hCarry = (s.m === 59) ? mCarry : 0;
          const hDisp = s.dispH;
          const h1Val = (hDisp % 10) + hCarry;
          const h10Carry = (hDisp % 10 === 9 || (!s.use24h && hDisp === 12) || (s.use24h && hDisp === 23)) ? hCarry : 0;
          const h10Val = Math.floor(hDisp / 10) + h10Carry;

          // Drum geometry (4 monumental drums + slim vermilion continuous seconds drum!)
          const topY = H * 0.11;
          const drumH = H * 0.62;
          const padL = W * 0.052;
          const drumW = W * 0.172;
          const pairGap = W * 0.014;
          const colonGap = W * 0.044;
          const secGap = W * 0.026;
          const secW = W * 0.118;

          const x0 = padL;
          const x1 = x0 + drumW + pairGap;
          const x2 = x1 + drumW + colonGap;
          const x3 = x2 + drumW + pairGap;
          const xSec = x3 + drumW + secGap;

          const mainOpts = {
            drumTop: cDrumTop,
            drumMid: cDrumMid,
            drumBot: cDrumBot,
            ink: cInk,
            isRed: false,
            radius: H * 0.045,
          };

          drawDrum(x0, topY, drumW, drumH, h10Val, 10, mainOpts);
          drawDrum(x1, topY, drumW, drumH, h1Val, 10, mainOpts);
          drawDrum(x2, topY, drumW, drumH, m10Val, 6, mainOpts);
          drawDrum(x3, topY, drumW, drumH, m1Val, 10, mainOpts);

          // Center machined vertical separator pins between HH and MM
          const colX = x1 + drumW + colonGap * 0.5;
          const colA = 0.40 + 0.60 * (0.5 + 0.5 * Math.cos(s.secF * Math.PI * 2));
          g.fillStyle = `rgba(232, 69, 28, ${colA.toFixed(2)})`;
          const dotR = H * 0.017;
          g.beginPath();
          g.arc(colX, topY + drumH * 0.37, dotR, 0, Math.PI * 2);
          g.arc(colX, topY + drumH * 0.63, dotR, 0, Math.PI * 2);
          g.fill();

          // 5th Slim Signature Vermilion Continuously Rolling Seconds Drum!
          drawDrum(xSec, topY, secW, drumH, s.secF, 60, {
            drumTop: '#962208',
            drumMid: '#DF4118',
            drumBot: '#861D06',
            ink: '#FFF8F2',
            isRed: true,
            radius: H * 0.045,
            labelFmt: (v) => AT.pad(v),
          });

          // ---- Hairline Analog Music Progress & Battery Ribbon below the Drums ----
          const ribY = H * 0.785;
          const ribW = W - padL * 2;
          // Recessed micro groove across full width
          rrect(padL, ribY, ribW, 3.2, 1.6);
          g.fillStyle = lRGBA([255, 255, 255], [0, 0, 0], cb, AT.lerp(0.08, 0.10, cb));
          g.fill();

          // Left 28% of groove = Battery reserve; Right 68% = Song track progress
          const batSpan = ribW * 0.28;
          rrect(padL, ribY, Math.max(4, batSpan * s.bat), 3.2, 1.6);
          g.fillStyle = s.bat < 0.2 ? '#FF3B30' : (s.charging ? '#E8451C' : cInk);
          g.fill();

          const musX = padL + ribW * 0.34;
          const musSpan = ribW * 0.66;
          rrect(musX, ribY, Math.max(4, musSpan * s.trackFrac), 3.2, 1.6);
          g.fillStyle = cInk;
          g.globalAlpha = s.music ? 0.72 : 0.28;
          g.fill();
          g.globalAlpha = 1;

          // Tiny vertical acoustic playhead tick vibrating gently with music bass
          const phX = musX + musSpan * s.trackFrac;
          const tickH = 7 + (s.music ? s.bass * 7 : 0);
          g.beginPath();
          g.moveTo(phX, ribY + 1.6 - tickH * 0.5);
          g.lineTo(phX, ribY + 1.6 + tickH * 0.5);
          g.strokeStyle = '#E8451C';
          g.lineWidth = 2.2;
          g.lineCap = 'round';
          g.stroke();

          g.restore();
        },
        unmount() {},
      };
    },
  });
})();
