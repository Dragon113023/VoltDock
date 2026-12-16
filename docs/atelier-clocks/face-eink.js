/* FACE 15 · EINK — Swiss International Typographic E-Ink Poster & Halftone Stipple Turntable
 * Matte Carta e-paper surface with fibrous grain, pure Josef Müller-Brockmann grid,
 * authentic localized e-ink refresh invert pulse on minute change, 10-block geometric
 * ink battery bar, and live rotating Bayer-halftone stipple disc. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  // Pre-bake subtle Carta e-paper fiber micro-grain
  function createPaperGrain() {
    const c = document.createElement('canvas');
    c.width = 128;
    c.height = 128;
    const g = c.getContext('2d');
    const img = g.createImageData(128, 128);
    let seed = 445566;
    for (let i = 0; i < img.data.length; i += 4) {
      seed = (seed * 1664525 + 1013904223) >>> 0;
      const v = (seed >>> 24) & 255;
      img.data[i] = v;
      img.data[i + 1] = v - 2;
      img.data[i + 2] = v - 6;
      img.data[i + 3] = 11;
    }
    g.putImageData(img, 0, 0);
    return c;
  }
  const PAPER_TILE = createPaperGrain();

  AT.register({
    id: 'eink',
    name: 'E·INK',
    zh: '墨水屏版画',
    tag: 'SWISS E-PAPER · HALFTONE STIPPLE',
    desc: '致敬 ReMarkable 纸感墨水屏与瑞士国际主义网格海报：零渐变零阴影的纯粹发丝线栅格，分钟跳变时局部触发真实墨水屏反白刷新脉冲；右侧嵌 10 格几何墨块电量与实时旋转网点半调声学圆盘。',
    hint: '轻触画布切换「暖白纸感墨水 / 暗石板反色墨水」并体验真实局部墨水屏刷新',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;right:5.6%;bottom:8.4%;width:28.6%;
        display:flex;flex-direction:column;gap:1.5cqh;
        pointer-events:none;
        font-family:"Inter","Helvetica Neue","SF Pro Display",sans-serif;
      `;
      ui.innerHTML = `
        <div style="display:flex;align-items:center;justify-content:space-between;gap:1cqw;pointer-events:auto;">
          <div style="min-width:0;line-height:1.25;">
            <div class="ei-title" style="font-size:3.5cqh;font-weight:600;letter-spacing:-0.015em;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"></div>
            <div class="ei-artist" style="font-size:2.6cqh;font-weight:400;opacity:0.55;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"></div>
          </div>
          <div style="display:flex;align-items:center;gap:0.5cqw;flex-shrink:0;">
            <button data-act="prev" class="ei-btn" style="background:none;border:none;width:5.0cqh;height:5.0cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.prev}</button>
            <button data-act="play" class="ei-btn ei-play" style="background:none;width:6.6cqh;height:6.6cqh;padding:1.5cqh;cursor:pointer;display:grid;place-items:center;border-radius:50%">${AT.ICONS.pause}</button>
            <button data-act="next" class="ei-btn" style="background:none;border:none;width:5.0cqh;height:5.0cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elTitle = ui.querySelector('.ei-title');
      const elArtist = ui.querySelector('.ei-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.ei-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      let darkInk = !!ctx.store.darkInk;
      let flashTimer = 0; // authentic e-ink localized inversion refresh!
      let lastMinuteKey = '';
      let stippleAngle = 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          darkInk = !darkInk;
          ctx.store.darkInk = darkInk;
          flashTimer = 0.16; // crisp e-ink refresh pulse!
        });
      }

      const g = canvas.getContext('2d');
      let paperPat = null;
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
            paperPat = null;
          }

          // Trigger authentic brief e-ink refresh flash when minute flips!
          const mKey = `${s.hh}:${s.mm}`;
          if (lastMinuteKey && lastMinuteKey !== mKey) {
            flashTimer = 0.14;
          }
          lastMinuteKey = mKey;
          if (flashTimer > 0) flashTimer = Math.max(0, flashTimer - s.dt);

          if (s.music) stippleAngle += s.dt * 0.65;

          const flashing = flashTimer > 0.05;
          const invert = darkInk !== flashing;

          const cPaper = invert ? '#151618' : '#ECEAE2';
          const cInk = invert ? '#EAE8E0' : '#121315';
          const cMuted = invert ? 'rgba(234,232,224,0.45)' : 'rgba(18,19,21,0.45)';
          const cRule = invert ? 'rgba(234,232,224,0.22)' : 'rgba(18,19,21,0.22)';
          const cAccent = invert ? '#F05A30' : '#D93B18'; // Single Swiss poster signal-vermilion dot

          ui.style.color = cInk;
          btns.forEach((b) => { b.style.color = cInk; });
          btnPlay.style.border = `1.5px solid ${cInk}`;

          if (lastTitle !== s.track.title) {
            lastTitle = s.track.title;
            elTitle.textContent = s.track.title;
            elArtist.textContent = s.track.artist;
          }
          if (lastPlay !== s.music) {
            lastPlay = s.music;
            btnPlay.innerHTML = s.music ? AT.ICONS.pause : AT.ICONS.play;
          }

          // ---- Render Pure Swiss E-Ink Grid Canvas ----
          g.save();
          g.scale(ctx.dpr, ctx.dpr);

          // Matte Carta e-paper surface
          g.fillStyle = cPaper;
          g.fillRect(0, 0, W, H);
          if (!paperPat) paperPat = g.createPattern(PAPER_TILE, 'repeat');
          if (paperPat) {
            g.save();
            g.globalAlpha = invert ? 0.25 : 0.72;
            g.fillStyle = paperPat;
            g.fillRect(0, 0, W, H);
            g.restore();
          }

          // Strict Swiss International Typographic Grid bounds
          const mx = W * 0.036;
          const my = H * 0.068;
          const gw = W - mx * 2;
          const gh = H - my * 2;
          const splitX = mx + gw * 0.645; // Golden-ratio asymmetric column split
          const rightMidY = my + gh * 0.36;

          // Razor-sharp 1.25px outer frame & inner Swiss rules (ZERO drop shadows!)
          g.strokeStyle = cInk;
          g.lineWidth = 1.4;
          g.strokeRect(mx, my, gw, gh);

          g.beginPath();
          g.moveTo(splitX, my);
          g.lineTo(splitX, my + gh);
          g.moveTo(splitX, rightMidY);
          g.lineTo(mx + gw, rightMidY);
          g.strokeStyle = cInk;
          g.lineWidth = 1.25;
          g.stroke();

          // ---- LEFT 64.5%: Monumental Swiss Editorial Poster Numerals ----
          const leftW = splitX - mx;
          const fs = Math.min(gh * 0.64, leftW * 0.35);
          g.font = `600 ${fs}px "Inter","Helvetica Neue","SF Pro Display",sans-serif`;
          g.fillStyle = cInk;
          g.textAlign = 'center';
          g.textBaseline = 'middle';

          const lcx = mx + leftW * 0.50;
          const lcy = my + gh * 0.48;
          const dGap = fs * 0.278;

          // Crisp HH and MM separated by a Swiss vermilion geometric colon
          const hhX = mx + leftW * 0.27;
          const mmX = mx + leftW * 0.73;
          g.fillText(s.hh[0], hhX - dGap, lcy);
          g.fillText(s.hh[1], hhX + dGap, lcy);
          g.fillText(s.mm[0], mmX - dGap, lcy);
          g.fillText(s.mm[1], mmX + dGap, lcy);

          // Single crisp vermilion seconds pulse dot (pure Josef Müller-Brockmann restraint!)
          const pulseOn = (s.s % 2) === 0;
          g.fillStyle = pulseOn ? cAccent : cInk;
          const cR = fs * 0.044;
          g.beginPath();
          g.arc(lcx, lcy - fs * 0.145, cR, 0, Math.PI * 2);
          g.arc(lcx, lcy + fs * 0.145, cR, 0, Math.PI * 2);
          g.fill();

          // Bottom hairline seconds progress bar inside left poster column
          const secBarY = my + gh - H * 0.048;
          const secBarL = mx + leftW * 0.06;
          const secBarW = leftW * 0.88;
          g.fillStyle = cRule;
          g.fillRect(secBarL, secBarY, secBarW, 2.0);
          g.fillStyle = cInk;
          g.fillRect(secBarL, secBarY, secBarW * (s.secF / 60), 2.5);
          // Vermilion seconds tip block
          g.fillStyle = cAccent;
          g.fillRect(secBarL + secBarW * (s.secF / 60) - 3, secBarY - 3, 6, 8.5);

          // ---- RIGHT UPPER BAY: Typographic Date & 10-Block Geometric Ink Battery ----
          const rx = splitX + gw * 0.028;
          const rw = (mx + gw) - rx - gw * 0.028;
          const ry = my + gh * 0.055;

          g.font = `600 ${H * 0.072}px "Inter","Helvetica Neue",sans-serif`;
          g.fillStyle = cInk;
          g.textAlign = 'left';
          g.textBaseline = 'top';
          g.fillText(`${s.monthEn} ${AT.pad(s.day)}`, rx, ry);

          g.font = `500 ${H * 0.036}px "Inter","Helvetica Neue",sans-serif`;
          g.fillStyle = cMuted;
          g.textAlign = 'right';
          g.fillText(s.weekEn, rx + rw, ry + H * 0.022);

          // 10-Block Geometric Swiss Battery Matrix + numeric %
          const bY = rightMidY - gh * 0.115;
          const bH = gh * 0.056;
          const blocks = 10;
          const bGap = 4;
          const bAreaW = rw * 0.68;
          const bW = (bAreaW - bGap * (blocks - 1)) / blocks;
          const filledBlocks = Math.round(s.bat * blocks);

          for (let i = 0; i < blocks; i++) {
            const bx = rx + i * (bW + bGap);
            const isFilled = i < filledBlocks;
            if (isFilled) {
              g.fillStyle = (s.bat < 0.2) ? cAccent : (s.charging && i === filledBlocks - 1 && pulseOn ? cAccent : cInk);
              g.fillRect(bx, bY, bW, bH);
            } else {
              g.strokeStyle = cRule;
              g.lineWidth = 1.2;
              g.strokeRect(bx + 0.6, bY + 0.6, bW - 1.2, bH - 1.2);
            }
          }

          g.font = `600 ${H * 0.042}px "Inter","Helvetica Neue",sans-serif`;
          g.fillStyle = cInk;
          g.textAlign = 'right';
          g.textBaseline = 'middle';
          g.fillText(`${s.batPct}%`, rx + rw, bY + bH * 0.52);

          // ---- RIGHT LOWER BAY: Real-Time Rotating Monochrome Halftone Stipple Disc ----
          const discAreaTop = rightMidY + gh * 0.045;
          const discAreaBot = my + gh - H * 0.155;
          const dcx = splitX + ((mx + gw) - splitX) * 0.50;
          const dcy = (discAreaTop + discAreaBot) * 0.50;
          const dR = Math.min(((mx + gw) - splitX) * 0.36, (discAreaBot - discAreaTop) * 0.47);

          if (dR > 12) {
            // Crisp outer halftone progress ring
            g.beginPath();
            g.arc(dcx, dcy, dR * 1.08, 0, Math.PI * 2);
            g.strokeStyle = cRule;
            g.lineWidth = 1.2;
            g.stroke();

            g.beginPath();
            g.arc(dcx, dcy, dR * 1.08, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * s.trackFrac);
            g.strokeStyle = cAccent;
            g.lineWidth = 2.4;
            g.stroke();

            // Ordered Concentric Halftone Stipple Matrix (authentic printmaking / e-ink dither!)
            g.save();
            g.translate(dcx, dcy);
            g.rotate(stippleAngle);
            const rings = 6;
            for (let rIdx = 1; rIdx <= rings; rIdx++) {
              const frac = rIdx / rings;
              const rr = dR * (0.24 + frac * 0.72);
              const count = Math.round(8 + rIdx * 6);
              const bandVal = s.music ? s.bands[(rIdx * 2) % 16] : 0.25;
              for (let k = 0; k < count; k++) {
                const a = (k / count) * Math.PI * 2;
                // Modulate dot radius cleanly like an acoustic print halftone!
                const wave = 0.5 + 0.5 * Math.sin(a * 3.0 + rIdx * 0.9);
                const dotR = Math.max(0.8, (dR * 0.042) * (0.45 + 0.55 * wave * (0.65 + bandVal * 0.75)));
                g.beginPath();
                g.arc(Math.cos(a) * rr, Math.sin(a) * rr, dotR, 0, Math.PI * 2);
                g.fillStyle = (rIdx === rings && k === 0) ? cAccent : cInk;
                g.fill();
              }
            }
            // Center spindle pinhole
            g.beginPath();
            g.arc(0, 0, dR * 0.14, 0, Math.PI * 2);
            g.strokeStyle = cInk;
            g.lineWidth = 1.5;
            g.stroke();
            g.beginPath();
            g.arc(0, 0, dR * 0.045, 0, Math.PI * 2);
            g.fillStyle = cAccent;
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
