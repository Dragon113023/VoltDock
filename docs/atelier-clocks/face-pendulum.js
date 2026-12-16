/* FACE 10 · PENDULUM — Alexander Calder / Bauhaus Kinetic Disc & Real-Time Type Inversion
 * A solid weighted circular pendulum swings with exact 1-second harmonic physics across
 * monumental architectural numerals, optically inverting every letterform inside its
 * silhouette while casting soft sculptural wall shadows. Zero meaningless text.
 */
(function () {
  const AT = window.ATELIER;

  AT.register({
    id: 'pendulum',
    name: 'PENDULUM',
    zh: '重力单摆',
    tag: 'KINETIC BAUHAUS · OPTICAL INVERSION',
    desc: '致敬亚历山大·考尔德动态雕塑与包豪斯海报：一根极细张力丝线悬挂实心圆摆，以精准 1 秒简谐物理节拍静谧摆动，圆摆掠过巨型字形时实时呈现 razor-sharp 光学反色剪影，底部弧轨即真实电量。',
    hint: '轻触画布切换「和纸曜石 / 墨夜黄铜」· 拖动陀螺仪滑块改变单摆重力平衡中心',
    mount(root, ctx) {
      root.style.cssText = 'position:relative;width:100%;height:100%;overflow:hidden;user-select:none;';

      const canvas = document.createElement('canvas');
      canvas.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;display:block;';
      root.appendChild(canvas);

      const ui = document.createElement('div');
      ui.style.cssText = `
        position:absolute;left:5.2%;right:5.2%;bottom:5.8%;
        display:flex;justify-content:space-between;align-items:center;
        pointer-events:none;
        font-family:"Inter","SF Pro Display","Helvetica Neue",system-ui,sans-serif;
      `;
      ui.innerHTML = `
        <div style="display:flex;align-items:center;gap:1.4cqw;font-size:3.0cqh;font-weight:500;letter-spacing:0.16em;font-variant-numeric:tabular-nums;opacity:0.55;">
          <span class="pd-date"></span>
          <span style="opacity:0.35">·</span>
          <span class="pd-bat" style="display:inline-flex;align-items:center;gap:0.4cqw;"></span>
        </div>

        <div style="display:flex;align-items:center;gap:1.7cqw;pointer-events:auto;">
          <div style="display:flex;align-items:baseline;gap:0.85cqw;white-space:nowrap;">
            <span class="pd-title" style="font-size:3.3cqh;font-weight:500;"></span>
            <span class="pd-artist" style="font-size:2.6cqh;font-weight:400;opacity:0.48;"></span>
          </div>
          <div style="display:flex;align-items:center;gap:0.45cqw;">
            <button data-act="prev" class="pd-btn" style="background:none;border:none;width:5.0cqh;height:5.0cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.55">${AT.ICONS.prev}</button>
            <button data-act="play" class="pd-btn" style="background:none;border:none;width:5.6cqh;height:5.6cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.92">${AT.ICONS.pause}</button>
            <button data-act="next" class="pd-btn" style="background:none;border:none;width:5.0cqh;height:5.0cqh;padding:1.0cqh;cursor:pointer;display:grid;place-items:center;opacity:0.55">${AT.ICONS.next}</button>
          </div>
        </div>
      `;
      root.appendChild(ui);

      const elDate = ui.querySelector('.pd-date');
      const elBat = ui.querySelector('.pd-bat');
      const elTitle = ui.querySelector('.pd-title');
      const elArtist = ui.querySelector('.pd-artist');
      const btnPlay = ui.querySelector('[data-act="play"]');
      const btns = [...ui.querySelectorAll('.pd-btn')];

      ui.querySelector('[data-act="prev"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(-1); });
      ui.querySelector('[data-act="next"]').addEventListener('click', (e) => { e.stopPropagation(); AT.nextTrack(1); });
      btnPlay.addEventListener('click', (e) => { e.stopPropagation(); AT.togglePlay(); });

      // Default to Warm Japanese Washi Paper + Solid Obsidian Disc (unmistakable Swiss poster presence)
      let darkSumi = !!ctx.store.darkSumi;
      let darkBlend = darkSumi ? 1 : 0;

      if (ctx.interactive) {
        canvas.style.cursor = 'pointer';
        canvas.addEventListener('click', () => {
          darkSumi = !darkSumi;
          ctx.store.darkSumi = darkSumi;
        });
      }

      const g = canvas.getContext('2d');

      function lRGB(a, b, t) {
        return `rgb(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))})`;
      }
      function lRGBA(a, b, t, al) {
        return `rgba(${Math.round(AT.lerp(a[0], b[0], t))},${Math.round(AT.lerp(a[1], b[1], t))},${Math.round(AT.lerp(a[2], b[2], t))},${al})`;
      }

      function drawMonumentalTime(W, H, s, fillColor, colonColor) {
        const fs = Math.min(H * 0.56, W * 0.27);
        g.font = `600 ${fs}px "Inter","SF Pro Display","Helvetica Neue",sans-serif`;
        g.textAlign = 'center';
        g.textBaseline = 'middle';
        const cy = H * 0.48;
        const gap = fs * 0.285;
        g.fillStyle = fillColor;
        g.fillText(s.hh[0], W * 0.305 - gap, cy);
        g.fillText(s.hh[1], W * 0.305 + gap, cy);
        g.fillText(s.mm[0], W * 0.695 - gap, cy);
        g.fillText(s.mm[1], W * 0.695 + gap, cy);

        // Razor geometric colon
        g.fillStyle = colonColor;
        const cr = fs * 0.040;
        g.beginPath();
        g.arc(W * 0.50, cy - fs * 0.14, cr, 0, Math.PI * 2);
        g.arc(W * 0.50, cy + fs * 0.14, cr, 0, Math.PI * 2);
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

          darkBlend = AT.lerp(darkBlend, darkSumi ? 1 : 0, 1 - Math.exp(-s.dt * 7.5));
          const db = darkBlend;

          // Palette: Washi Paper / Obsidian Disc <-> Sumi Charcoal / Brushed Champagne Brass Disc
          const cWall = lRGB([240, 237, 230], [11, 12, 15], db);
          const cInk = lRGB([18, 19, 22], [242, 240, 234], db);
          const cBobA = lRGB([22, 23, 27], [228, 196, 134], db);
          const cBobB = lRGB([10, 11, 13], [176, 138, 76], db);
          const cInvInk = lRGB([245, 241, 232], [12, 13, 16], db);
          const cAccent = lRGB([220, 68, 28], [238, 196, 118], db);

          ui.style.color = cInk;
          btns.forEach((b) => { b.style.color = cInk; });

          elDate.textContent = `${s.weekEn} ${AT.pad(s.day)}`;
          const bolt = s.charging
            ? `<span style="width:2.5cqh;height:2.5cqh;display:inline-flex;color:${cAccent}">${AT.ICONS.bolt}</span>`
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

          // ---- Render Canvas ----
          g.save();
          g.scale(ctx.dpr, ctx.dpr);

          // Matte gallery wall with subtle architectural overhead skylight gradient
          const wGrad = g.createRadialGradient(W * 0.5, -H * 0.1, H * 0.1, W * 0.5, H * 0.5, W * 0.85);
          wGrad.addColorStop(0, lRGB([247, 245, 240], [22, 24, 30], db));
          wGrad.addColorStop(1, cWall);
          g.fillStyle = wGrad;
          g.fillRect(0, 0, W, H);

          // Real physical pendulum hinge anchored visibly near top-center bezel!
          const pivotX = W * 0.50;
          const pivotY = H * 0.055;
          const armLen = H * 0.445;
          const maxAngle = 0.68; // ~39 deg each side (sweeps dramatically across 15 : 42!)
          // Harmonic 1-second half-swing + real gravity equilibrium offset from phone tilt
          const theta = Math.sin(s.secF * Math.PI) * maxAngle + s.tiltX * 0.24;
          const bobX = pivotX + Math.sin(theta) * armLen;
          const bobY = pivotY + Math.cos(theta) * armLen;
          const bobR = H * 0.215;

          // ---- Curved Battery Trajectory Scale along Pendulum Arc ----
          const arcR = armLen + bobR + H * 0.068;
          const aStart = Math.PI * 0.5 + maxAngle * 0.90; // left end
          const aEnd = Math.PI * 0.5 - maxAngle * 0.90;   // right end
          // Unfilled hair-thin scale arc
          g.beginPath();
          g.arc(pivotX, pivotY, arcR, aEnd, aStart);
          g.strokeStyle = lRGBA([18, 19, 22], [242, 240, 234], db, 0.12);
          g.lineWidth = 1.4;
          g.stroke();

          // Filled battery progress arc (sweeps left -> right)
          const batEndAngle = AT.lerp(aStart, aEnd, s.bat);
          g.beginPath();
          g.arc(pivotX, pivotY, arcR, batEndAngle, aStart);
          g.strokeStyle = s.bat < 0.2 ? '#FF3B30' : (s.charging ? cAccent : cInk);
          g.lineWidth = 2.4;
          g.lineCap = 'round';
          g.stroke();

          // Subtle charging ember dot at battery arc tip
          if (s.charging) {
            const pA = 0.55 + 0.45 * Math.sin(s.t * 3.5);
            g.beginPath();
            g.arc(pivotX + Math.cos(batEndAngle) * arcR, pivotY + Math.sin(batEndAngle) * arcR, 3.2, 0, Math.PI * 2);
            g.fillStyle = cAccent;
            g.globalAlpha = pA;
            g.fill();
            g.globalAlpha = 1;
          }

          // ---- Layer 1: Base Monumental Typography on the Gallery Wall ----
          drawMonumentalTime(W, H, s, cInk, cAccent);

          // ---- Layer 2: Soft Architectural Directional Cast Shadow of Wire & Disc ----
          const shOffX = H * 0.045 - s.tiltX * H * 0.03;
          const shOffY = H * 0.065;
          g.save();
          // Shadow of tension wire (true hinge alignment!)
          g.beginPath();
          g.moveTo(pivotX + shOffX * 0.35, pivotY + shOffY * 0.35);
          g.lineTo(bobX + shOffX, bobY + shOffY);
          g.strokeStyle = lRGBA([0, 0, 0], [0, 0, 0], db, AT.lerp(0.08, 0.45, db));
          g.lineWidth = 2.0;
          g.stroke();

          // Soft penumbra shadow of solid circular pendulum disc
          g.beginPath();
          g.arc(bobX + shOffX, bobY + shOffY, bobR * 1.01, 0, Math.PI * 2);
          g.fillStyle = lRGBA([24, 22, 18], [0, 0, 0], db, AT.lerp(0.14, 0.58, db));
          g.filter = `blur(${Math.max(6, H * 0.025)}px)`;
          g.fill();
          g.filter = 'none';
          g.restore();

          // ---- Layer 3: Razor-Thin Tension Suspension Wire ----
          g.beginPath();
          g.moveTo(pivotX, pivotY);
          g.lineTo(bobX, bobY);
          g.strokeStyle = lRGBA([18, 19, 22], [235, 206, 146], db, AT.lerp(0.58, 0.58, db));
          g.lineWidth = 1.3;
          g.stroke();

          // Precision top pivot jewel pin (exactly at wire hinge!)
          g.beginPath();
          g.arc(pivotX, pivotY, 3.6, 0, Math.PI * 2);
          g.fillStyle = cAccent;
          g.fill();

          // ---- Layer 4: Solid Weighted Pendulum Disc + Optical Typographic Inversion ----
          g.save();
          g.beginPath();
          g.arc(bobX, bobY, bobR, 0, Math.PI * 2);
          g.clip();

          // Subtle directional metallic/anodized disc gradient
          const bobGrad = g.createLinearGradient(bobX - bobR, bobY - bobR, bobX + bobR, bobY + bobR);
          bobGrad.addColorStop(0, cBobA);
          bobGrad.addColorStop(1, cBobB);
          g.fillStyle = bobGrad;
          g.fill();

          // Acoustic pulse halo rings gently radiating inside the weighted disc when music plays
          if (s.music) {
            const pulseR = bobR * (0.28 + s.bass * 0.58);
            g.beginPath();
            g.arc(bobX, bobY, pulseR, 0, Math.PI * 2);
            g.strokeStyle = lRGBA([255, 240, 215], [18, 16, 12], db, 0.16 + s.energy * 0.16);
            g.lineWidth = 1.2;
            g.stroke();
          }

          // INVERTED MONUMENTAL NUMERALS CLIPPED PERFECTLY INSIDE THE SWINGING DISC!
          drawMonumentalTime(W, H, s, cInvInk, cAccent);

          // Subtle specular chamfer highlight along disc rim
          g.beginPath();
          g.arc(bobX, bobY, bobR - 0.8, 0, Math.PI * 2);
          g.strokeStyle = lRGBA([255, 255, 255], [255, 248, 225], db, AT.lerp(0.16, 0.45, db));
          g.lineWidth = 1.5;
          g.stroke();
          g.restore();

          // Tiny central balance rivet on disc
          g.beginPath();
          g.arc(bobX, bobY, 2.8, 0, Math.PI * 2);
          g.fillStyle = cAccent;
          g.fill();

          g.restore();
        },
        unmount() {},
      };
    },
  });
})();
