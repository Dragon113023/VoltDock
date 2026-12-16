/* FACE 12 · PHOSPHOR — Tektronix CRT Vector Lissajous Acoustic Oscilloscope
 * Real phosphor decay persistence buffer rendering a living 3D-projected harmonic
 * Lissajous electron beam synced to live music (or analog vector clock when paused),
 * paired with custom single-stroke glowing CRT vector numerals. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  // Custom precision beveled single-stroke Tektronix vector digit paths (normalized 0..1 x 0..1)
  const VECTOR_DIGITS = {
    '0': [[[0.20,0.02],[0.80,0.02],[0.98,0.16],[0.98,0.84],[0.80,0.98],[0.20,0.98],[0.02,0.84],[0.02,0.16],[0.20,0.02]], [[0.18,0.82],[0.82,0.18]]],
    '1': [[[0.26,0.16],[0.54,0.02],[0.54,0.98]], [[0.22,0.98],[0.84,0.98]]],
    '2': [[[0.06,0.18],[0.24,0.02],[0.78,0.02],[0.96,0.18],[0.96,0.38],[0.04,0.98],[0.98,0.98]]],
    '3': [[[0.08,0.14],[0.24,0.02],[0.78,0.02],[0.96,0.16],[0.96,0.36],[0.78,0.48],[0.38,0.48]], [[0.78,0.48],[0.98,0.62],[0.98,0.84],[0.78,0.98],[0.22,0.98],[0.04,0.84]]],
    '4': [[[0.76,0.98],[0.76,0.02],[0.04,0.66],[0.98,0.66]]],
    '5': [[[0.92,0.02],[0.10,0.02],[0.06,0.44],[0.76,0.44],[0.96,0.58],[0.96,0.84],[0.76,0.98],[0.22,0.98],[0.04,0.84]]],
    '6': [[[0.88,0.10],[0.74,0.02],[0.24,0.02],[0.04,0.20],[0.04,0.84],[0.22,0.98],[0.78,0.98],[0.96,0.84],[0.96,0.58],[0.78,0.46],[0.04,0.46]]],
    '7': [[[0.04,0.02],[0.96,0.02],[0.36,0.98]]],
    '8': [[[0.24,0.48],[0.06,0.36],[0.06,0.16],[0.24,0.02],[0.76,0.02],[0.94,0.16],[0.94,0.36],[0.76,0.48],[0.24,0.48],[0.04,0.62],[0.04,0.84],[0.24,0.98],[0.76,0.98],[0.96,0.84],[0.96,0.62],[0.76,0.48]]],
    '9': [[[0.96,0.52],[0.22,0.52],[0.04,0.38],[0.04,0.16],[0.22,0.02],[0.78,0.02],[0.96,0.16],[0.96,0.82],[0.76,0.98],[0.24,0.98],[0.10,0.90]]],
  };

  AT.register({
    id: 'phosphor',
    name: 'PHOSPHOR',
    zh: '磷光示波器',
    tag: 'CRT VECTOR OSCILLOSCOPE · LISSAJOUS',
    desc: '致敬经典泰克实验室矢量示波器：真实磷光余辉缓冲绘制高能电子束，播放音乐时左侧示波管实时编织 3D 利萨如声学光结，暂停时化为带余辉彗尾的矢量指针钟；右侧为白热核心矢量数字。',
    hint: '轻触左侧示波管切换「P31 实验室翠绿磷光 / P39 复古琥珀金磷光」',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;background:#020503;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      // Persistent offscreen phosphor trail canvas for the left CRT scope
      const scopeTrail = document.createElement('canvas');
      const stCtx = scopeTrail.getContext('2d');

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;right:5.2%;bottom:7.6%;width:45%;
        display:flex;justify-content:space-between;align-items:center;gap:1.5cqw;
        pointer-events:none;
        font-family:"JetBrains Mono","SF Mono","Inter",monospace;
      `;
      ui.innerHTML = `
        <div style="min-width:0;line-height:1.3;">
          <div class="ph-title" style="font-size:3.3cqh;font-weight:500;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"></div>
          <div class="ph-artist" style="font-size:2.5cqh;opacity:0.55;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"></div>
        </div>
        <div style="display:flex;align-items:center;gap:0.65cqw;pointer-events:auto;">
          <button data-act="prev" class="ph-btn" style="background:none;border:none;width:5.2cqh;height:5.2cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.65">${AT.ICONS.prev}</button>
          <button data-act="play" class="ph-btn ph-play" style="background:transparent;width:6.8cqh;height:6.8cqh;padding:1.5cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.pause}</button>
          <button data-act="next" class="ph-btn" style="background:none;border:none;width:5.2cqh;height:5.2cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.65">${AT.ICONS.next}</button>
        </div>
      `;
      root.appendChild(ui);

      const elTitle = ui.querySelector('.ph-title');
      const elArtist = ui.querySelector('.ph-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.ph-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let amberMode = !!ctx.store.amberMode;
      let amBlend = amberMode ? 1 : 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', (e) => {
          const r = canvas.getBoundingClientRect();
          if ((e.clientX - r.left) / Math.max(1, r.width) < 0.56) {
            amberMode = !amberMode;
            ctx.store.amberMode = amberMode;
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

      function drawVectorDigit(ch, x, y, w, h, mainCol, coreCol, lw) {
        const strokes = VECTOR_DIGITS[ch];
        if (!strokes) return;
        const trace = () => {
          g.beginPath();
          strokes.forEach((pts) => {
            pts.forEach(([px, py], i) => {
              const sx = x + px * w;
              const sy = y + py * h;
              if (i === 0) g.moveTo(sx, sy);
              else g.lineTo(sx, sy);
            });
          });
        };
        g.lineCap = 'round';
        g.lineJoin = 'round';

        // Outer phosphor bloom pass
        g.save();
        g.shadowColor = mainCol;
        g.shadowBlur = lw * 5.2;
        g.strokeStyle = mainCol;
        g.lineWidth = lw * 1.45;
        trace();
        g.stroke();
        g.restore();

        // Incandescent white-hot electron beam core pass
        g.strokeStyle = coreCol;
        g.lineWidth = lw * 0.52;
        trace();
        g.stroke();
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

          const scopeSize = Math.max(64, Math.round(H * 0.86 * ctx.dpr));
          if (scopeTrail.width !== scopeSize || scopeTrail.height !== scopeSize) {
            scopeTrail.width = scopeSize;
            scopeTrail.height = scopeSize;
            stCtx.fillStyle = '#020503';
            stCtx.fillRect(0, 0, scopeSize, scopeSize);
          }

          amBlend = AT.lerp(amBlend, amberMode ? 1 : 0, 1 - Math.exp(-s.dt * 8));
          const ab = amBlend;

          // P31 Laboratory Emerald <-> P39 Warm Vintage Amber Gold
          const cBg = lRGB([2, 6, 4], [7, 5, 2], ab);
          const cBeam = lRGB([52, 255, 146], [255, 178, 48], ab);
          const cCore = lRGB([224, 255, 236], [255, 245, 214], ab);
          const cGrid = lRGBA([52, 255, 146], [255, 178, 48], ab, 0.13);
          const cDim = lRGBA([52, 255, 146], [255, 178, 48], ab, 0.50);

          ui.style.color = cBeam;
          btns.forEach((b) => { b.style.color = cBeam; });
          btnPlay.style.border = `1px solid ${lRGBA([52, 255, 146], [255, 178, 48], ab, 0.35)}`;

          if (lastTitle !== s.track.title) {
            lastTitle = s.track.title;
            elTitle.textContent = s.track.title;
            elArtist.textContent = s.track.artist;
          }
          if (lastPlay !== s.music) {
            lastPlay = s.music;
            btnPlay.innerHTML = s.music ? AT.ICONS.pause : AT.ICONS.play;
          }

          // ---- Update Persistent CRT Phosphor Buffer (Left Circular Tube) ----
          const SS = scopeSize;
          const sr = SS * 0.44;
          const sc = SS * 0.5;
          // True exponential phosphor persistence decay!
          stCtx.fillStyle = lRGBA([2, 6, 4], [7, 5, 2], ab, s.music ? 0.19 : 0.11);
          stCtx.fillRect(0, 0, SS, SS);

          stCtx.save();
          stCtx.lineCap = 'round';
          stCtx.lineJoin = 'round';
          if (s.music) {
            // Living 3D-rotated Harmonic Lissajous Acoustic Ribbon!
            const ratios = [[3, 2], [4, 3], [5, 4], [5, 3]];
            const [fx, fy] = ratios[AT.state.trackIndex % ratios.length];
            const rotY = s.t * 0.55 + s.tiltX * 1.1;
            const rotX = s.t * 0.32 + s.tiltY * 0.7;
            const amp = sr * (0.64 + s.bass * 0.22);

            const drawKnot = (color, width, blur) => {
              stCtx.save();
              stCtx.shadowColor = cBeam;
              stCtx.shadowBlur = blur;
              stCtx.strokeStyle = color;
              stCtx.lineWidth = width;
              stCtx.beginPath();
              const N = 160;
              for (let i = 0; i <= N; i++) {
                const u = (i / N) * Math.PI * 2;
                const bIdx = i % 16;
                const mod = 1.0 + s.bands[bIdx] * 0.16;
                const x3 = Math.sin(u * fx + s.t * 1.15) * mod;
                const y3 = Math.sin(u * fy + Math.PI * 0.25) * mod;
                const z3 = Math.cos(u * (fx - 1) - s.t * 0.85) * 0.65;
                // Gentle 3D rotation
                const xr = x3 * Math.cos(rotY) + z3 * Math.sin(rotY);
                const zr = -x3 * Math.sin(rotY) + z3 * Math.cos(rotY);
                const yr = y3 * Math.cos(rotX) - zr * Math.sin(rotX);
                const px = sc + xr * amp;
                const py = sc + yr * amp;
                if (i === 0) stCtx.moveTo(px, py);
                else stCtx.lineTo(px, py);
              }
              stCtx.closePath();
              stCtx.stroke();
              stCtx.restore();
            };

            drawKnot(cBeam, Math.max(2, SS * 0.0085), SS * 0.032);
            drawKnot(cCore, Math.max(1, SS * 0.0032), 0);
          } else {
            // Serene Vector Analog Scope Clock with glowing sweeping comet tail!
            const sa = (s.secF / 60) * Math.PI * 2 - Math.PI / 2;
            const ma = (s.minF / 60) * Math.PI * 2 - Math.PI / 2;
            const ha = (s.hrF / 12) * Math.PI * 2 - Math.PI / 2;

            stCtx.shadowColor = cBeam;
            stCtx.shadowBlur = SS * 0.025;
            // Hour & Minute vector beams
            stCtx.strokeStyle = cBeam;
            stCtx.lineWidth = SS * 0.011;
            stCtx.beginPath();
            stCtx.moveTo(sc, sc);
            stCtx.lineTo(sc + Math.cos(ha) * sr * 0.52, sc + Math.sin(ha) * sr * 0.52);
            stCtx.moveTo(sc, sc);
            stCtx.lineTo(sc + Math.cos(ma) * sr * 0.76, sc + Math.sin(ma) * sr * 0.76);
            stCtx.stroke();

            // Sweeping live second beam (leaves genuine phosphor afterglow wedge!)
            stCtx.strokeStyle = cCore;
            stCtx.lineWidth = SS * 0.006;
            stCtx.beginPath();
            stCtx.moveTo(sc, sc);
            stCtx.lineTo(sc + Math.cos(sa) * sr * 0.86, sc + Math.sin(sa) * sr * 0.86);
            stCtx.stroke();
          }
          stCtx.restore();

          // ---- Main Canvas Composite ----
          g.save();
          g.scale(ctx.dpr, ctx.dpr);
          g.fillStyle = cBg;
          g.fillRect(0, 0, W, H);

          // Left CRT Oscilloscope Tube
          const tcx = W * 0.265;
          const tcy = H * 0.50;
          const tR = H * 0.415;

          // Subtle CRT phosphor screen glass radial luminance
          const crtGlow = g.createRadialGradient(tcx, tcy, tR * 0.1, tcx, tcy, tR * 1.15);
          crtGlow.addColorStop(0, lRGBA([40, 220, 120], [240, 160, 40], ab, 0.085));
          crtGlow.addColorStop(1, 'rgba(0,0,0,0)');
          g.fillStyle = crtGlow;
          g.fillRect(0, 0, W * 0.56, H);

          g.save();
          g.beginPath();
          g.arc(tcx, tcy, tR, 0, Math.PI * 2);
          g.clip();

          // Draw live persistent phosphor trail canvas
          g.drawImage(scopeTrail, tcx - tR, tcy - tR, tR * 2, tR * 2);

          // Precision etched optical graticule crosshairs & concentric calibration rings
          g.strokeStyle = cGrid;
          g.lineWidth = 0.8;
          g.beginPath();
          g.moveTo(tcx - tR, tcy); g.lineTo(tcx + tR, tcy);
          g.moveTo(tcx, tcy - tR); g.lineTo(tcx, tcy + tR);
          g.arc(tcx, tcy, tR * 0.5, 0, Math.PI * 2);
          g.arc(tcx, tcy, tR * 0.88, 0, Math.PI * 2);
          g.stroke();

          // Fine crosshair graticule ticks
          for (let i = -4; i <= 4; i++) {
            if (i === 0) continue;
            const d = (i / 5) * tR;
            g.beginPath();
            g.moveTo(tcx + d, tcy - 3); g.lineTo(tcx + d, tcy + 3);
            g.moveTo(tcx - 3, tcy + d); g.lineTo(tcx + 3, tcy + d);
            g.stroke();
          }
          g.restore();

          // Outer scope tube chamfer bezel ring
          g.beginPath();
          g.arc(tcx, tcy, tR, 0, Math.PI * 2);
          g.strokeStyle = lRGBA([52, 255, 146], [255, 178, 48], ab, 0.34);
          g.lineWidth = 1.6;
          g.stroke();

          // ---- RIGHT 50%: Crisp Vector-Beam Numerals & Charge Bar ----
          const rx = W * 0.505;
          const rw = W * 0.442;

          // Whisper top date + battery readout
          g.font = `500 ${H * 0.032}px "JetBrains Mono","SF Mono","Inter",monospace`;
          g.fillStyle = cDim;
          g.textAlign = 'left';
          g.textBaseline = 'top';
          g.fillText(`${s.weekEn} ${AT.pad(s.month)}·${AT.pad(s.day)}`, rx, H * 0.115);

          g.textAlign = 'right';
          g.fillStyle = cBeam;
          g.fillText(`${s.charging ? '+ ' : ''}${s.batPct}%`, rx + rw, H * 0.115);

          // Monumental Custom Single-Stroke Vector Numerals (HH:MM)
          const digH = H * 0.345;
          const digW = rw * 0.195;
          const digY = H * 0.255;
          const dGap = rw * 0.036;
          const cGap = rw * 0.078;
          const lw = Math.max(2.2, H * 0.0115);

          const dx0 = rx;
          const dx1 = dx0 + digW + dGap;
          const dx2 = dx1 + digW + cGap;
          const dx3 = dx2 + digW + dGap;

          drawVectorDigit(s.hh[0], dx0, digY, digW, digH, cBeam, cCore, lw);
          drawVectorDigit(s.hh[1], dx1, digY, digW, digH, cBeam, cCore, lw);
          drawVectorDigit(s.mm[0], dx2, digY, digW, digH, cBeam, cCore, lw);
          drawVectorDigit(s.mm[1], dx3, digY, digW, digH, cBeam, cCore, lw);

          // Pulsing electron-beam colon dots
          const colX = dx1 + digW + cGap * 0.5;
          const colA = 0.32 + 0.68 * (0.5 + 0.5 * Math.cos(s.secF * Math.PI * 2));
          g.save();
          g.globalAlpha = colA;
          g.shadowColor = cBeam;
          g.shadowBlur = lw * 4.5;
          g.fillStyle = cCore;
          g.beginPath();
          g.arc(colX, digY + digH * 0.33, lw * 0.72, 0, Math.PI * 2);
          g.arc(colX, digY + digH * 0.67, lw * 0.72, 0, Math.PI * 2);
          g.fill();
          g.restore();

          // Vector Battery & Live Charge Oscilloscope Trace Line
          const traceY = H * 0.705;
          g.beginPath();
          g.moveTo(rx, traceY);
          g.lineTo(rx + rw, traceY);
          g.strokeStyle = cGrid;
          g.lineWidth = 1;
          g.stroke();

          // Live glowing charge waveform trace up to bat%
          const fillW = rw * s.bat;
          g.save();
          g.shadowColor = cBeam;
          g.shadowBlur = 10;
          g.strokeStyle = s.bat < 0.2 ? '#FF453A' : cBeam;
          g.lineWidth = 2.0;
          g.beginPath();
          const pts = 48;
          for (let i = 0; i <= pts; i++) {
            const u = i / pts;
            const px = rx + u * fillW;
            const wave = s.charging
              ? Math.sin(u * 18.0 - s.t * (4.5 + s.watts * 0.08)) * (H * 0.014) * Math.sin(u * Math.PI)
              : 0;
            const py = traceY + wave;
            if (i === 0) g.moveTo(px, py);
            else g.lineTo(px, py);
          }
          g.stroke();
          // Hot beam dot at the tip of the charge trace
          g.fillStyle = cCore;
          g.beginPath();
          g.arc(rx + fillW, traceY, 2.8, 0, Math.PI * 2);
          g.fill();
          g.restore();

          g.restore();
        },
        unmount() {},
      };
    },
  });
})();
