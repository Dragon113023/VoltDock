/* batch 6: styles 36..42 */
(function () {
  const { h, pad, clamp, F } = VD;
  const night = (root, s) => { root.style.filter = s.night ? 'sepia(1) hue-rotate(-45deg) saturate(2) brightness(.5)' : ''; };
  const tcol = (t, base) => (t >= 40 ? '#e5391f' : t >= 35 ? '#f08a1c' : base);
  const eta = (s) => (s.full ? '已充满' : s.charging ? `预计 ${s.etaMin} 分满` : '未充电');
  const line = (s) => (s.charging ? `充电中 ${s.watts.toFixed(1)}W · ${eta(s)}` : s.lowBat ? `电量低 ${s.batPct}% · 请充电` : `未充电 · 电池 ${s.temp.toFixed(1)}°C`);
  const readout = (s, m) => (m === 0 ? s.batPct + '%' : m === 1 ? (s.charging ? s.watts.toFixed(1) + 'W' : '0W') : s.charging ? (s.full ? '满' : s.etaMin + '分') : '--');
  const readLbl = ['电量', '功率', '剩余'];
  const t12 = (s, m) => (m ? `${pad(s.h12)}:${s.mi}` : `${s.hh}:${s.mi}`);

  /* ---------- 36 shelfdrop ---------- */
  VD.register({
    id: 'shelfdrop',
    name: '潮玩藏柜 · 限量展示柜',
    mount(root, ctx) {
      VD.css('shelfdrop', `
        .f-shelfdrop{background:radial-gradient(70cqh 50cqh at 28% -8%,#e6dcf5 0,transparent 70%),radial-gradient(60cqh 45cqh at 60% -5%,#d6f1e0 0,transparent 70%),#f4f5f2;color:#151918;font-family:${F.display};padding:6cqh 3.4cqw;display:grid;grid-template-columns:1.75fr 1fr;gap:3cqw}
        .f-shelfdrop .l{display:flex;flex-direction:column;justify-content:space-between;min-width:0}
        .f-shelfdrop .cap{align-self:flex-start;background:#151918;color:#f4f5f2;border-radius:99cqh;padding:1.8cqh 3cqh;font-size:5.2cqh;letter-spacing:.06em;display:flex;gap:2cqh;align-items:center}
        .f-shelfdrop .cap i{width:3cqh;height:3cqh;border-radius:50%;background:#a8ed33;display:block}
        .f-shelfdrop .big{font-size:56cqh;font-weight:800;letter-spacing:-.055em;line-height:.8;white-space:nowrap}
        .f-shelfdrop .bar{height:2.2cqh;background:#151918;width:0;margin-top:2.5cqh;border-radius:2cqh;position:relative}
        .f-shelfdrop .bar:after{content:'';position:absolute;right:-1.6cqh;top:-.6cqh;width:3.4cqh;height:3.4cqh;border-radius:50%;background:#a8ed33;border:.4cqh solid #151918}
        .f-shelfdrop .shelf{display:grid;grid-template-columns:repeat(10,1fr);gap:1.4cqh;align-items:end;height:13cqh;border-bottom:1px solid #151918}
        .f-shelfdrop .sl{border-radius:1.2cqh 1.2cqh 0 0;background:#e1e4de;position:relative;overflow:hidden;height:100%}
        .f-shelfdrop .sl b{position:absolute;left:0;right:0;bottom:0;background:#151918;height:0}
        .f-shelfdrop .sl.on b{background:#a8ed33}
        .f-shelfdrop .sl.pu b{animation:sd-p var(--sp,1.2s) ease-in-out infinite}
        @keyframes sd-p{50%{filter:brightness(.8) saturate(1.4);transform:scaleY(.82)}}
        .f-shelfdrop .r{background:#d6f1e0;border-radius:4cqh;padding:4.5cqh 3cqh;display:flex;flex-direction:column;justify-content:space-between;position:relative;overflow:hidden;box-shadow:0 2cqh 5cqh rgba(21,25,24,.08)}
        .f-shelfdrop .r small{font-size:4.4cqh;letter-spacing:.14em;opacity:.65}
        .f-shelfdrop .v{font-size:27cqh;font-weight:800;letter-spacing:-.05em;line-height:.85}
        .f-shelfdrop .sp{font-size:4.4cqh;line-height:1.55;border-top:1px solid rgba(21,25,24,.3);padding-top:2cqh;font-family:${F.mono}}
        .f-shelfdrop .tag{position:absolute;right:0;top:0;background:#a8ed33;padding:1.6cqh 3cqh;border-radius:0 0 0 3cqh;font-size:4.2cqh;font-weight:700}`);
      const cap = h('div', { class: 'cap' }, [h('i'), h('span', {}, '')]);
      const big = h('div', { class: 'big' }, '00:00');
      const bar = h('div', { class: 'bar' });
      const slots = Array.from({ length: 10 }, () => h('div', { class: 'sl' }, h('b')));
      const lab = h('small', {}, '电量'), val = h('div', { class: 'v' }, ''), sp = h('div', { class: 'sp' }, '');
      const tag = h('div', { class: 'tag' }, 'DROP');
      const r = h('div', { class: 'r' }, [tag, lab, val, sp]);
      root.append(h('div', { class: 'l' }, [cap, h('div', {}, [big, bar]), h('div', { class: 'shelf' }, slots)]), r);
      let m24 = ctx.store.m24 || 0, rm = ctx.store.rm || 0, dm = ctx.store.dm || 0;
      ctx.tap(big, () => { ctx.store.m24 = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(r, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); r.animate([{ transform: 'scale(.96)' }, { transform: 'scale(1)' }], { duration: 280, easing: 'cubic-bezier(.3,1.6,.5,1)' }); });
      ctx.tap(cap, () => { ctx.store.dm = dm = (dm + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          big.textContent = t12(s, m24);
          bar.style.width = (s.secF / 60 * 92) + '%';
          const d = dm === 0 ? `${s.weekZh} ${pad(s.month)}.${pad(s.day)}` : dm === 1 ? `${s.year} · ${s.monthEn}` : `第 ${Math.ceil((s.date - new Date(s.year, 0, 1)) / 864e5 + 1)} 天`;
          cap.lastChild.textContent = '藏柜 · ' + d;
          const lv = s.bat * 10;
          slots.forEach((e, i) => {
            const f = clamp(lv - i, 0, 1);
            e.firstChild.style.height = f * 100 + '%';
            e.className = 'sl' + (f > 0 ? ' on' : '') + (s.charging && f > 0 && f < 1 || (s.charging && i === Math.min(9, Math.floor(lv)) && !s.full) ? ' pu' : '');
            e.firstChild.style.background = s.lowBat ? '#e5391f' : s.charging ? '' : '#151918';
          });
          root.style.setProperty('--sp', (2.4 - clamp(s.watts / 20, 0, 1) * 1.8).toFixed(2) + 's');
          lab.textContent = readLbl[rm]; val.textContent = readout(s, rm);
          sp.innerHTML = `${s.charging ? '▲ 充电中' : '▽ 放电'}<br>电池 ${s.temp.toFixed(1)}°C<br>${s.music ? '♪ ' + s.track.title : '静音'}`;
          sp.style.color = tcol(s.temp, ''); tag.textContent = s.full ? 'FULL' : s.lowBat ? 'LOW' : s.charging ? 'CHARGING' : 'IDLE';
          r.style.background = s.lowBat ? '#f6cfc8' : `hsl(${150 + (s.dayFrac - .5) * 16} 55% ${s.charging ? 87 : 91}%)`;
          night(root, s);
        },
      };
    },
  });

  /* ---------- 37 neumorph ---------- */
  VD.register({
    id: 'neumorph',
    name: '新拟物 · 中控旋钮盘',
    mount(root, ctx) {
      VD.css('neumorph', `
        .f-neumorph{background:#e5e7eb;color:#4a5260;font-family:${F.display};display:grid;grid-template-columns:42% 58%;align-items:center}
        .f-neumorph .dial{justify-self:center;width:80cqh;height:80cqh;border-radius:50%;background:linear-gradient(145deg,#f1f3f6,#dadde3);box-shadow:-3cqh -3cqh 7cqh #fff,3cqh 3cqh 7cqh #aeb6c2;position:relative}
        .f-neumorph .dial svg{position:absolute;inset:0;width:100%;height:100%}
        .f-neumorph .col{display:flex;flex-direction:column;gap:5cqh;padding-right:6cqw}
        .f-neumorph .t{font-size:34cqh;font-weight:300;letter-spacing:-.03em;line-height:.85;color:#3b4250;text-shadow:-.5cqh -.5cqh 1cqh #fff,.5cqh .5cqh 1cqh #aeb6c2}
        .f-neumorph .t sup{font-size:7cqh;letter-spacing:.1em;vertical-align:top;margin-left:1cqh;font-weight:600;color:#8892a2}
        .f-neumorph .trk{height:9cqh;border-radius:9cqh;background:#e5e7eb;box-shadow:inset .8cqh .8cqh 1.8cqh #aeb6c2,inset -.8cqh -.8cqh 1.8cqh #fff;position:relative}
        .f-neumorph .kn{position:absolute;top:50%;width:12cqh;height:12cqh;margin:-6cqh 0 0 -6cqh;border-radius:50%;background:linear-gradient(145deg,#fff,#d3d7de);box-shadow:.8cqh .8cqh 1.6cqh #aeb6c2,-.6cqh -.6cqh 1.4cqh #fff;transition:left .6s cubic-bezier(.3,1.4,.5,1)}
        .f-neumorph .row{display:flex;justify-content:space-between;align-items:center;font-size:5cqh;letter-spacing:.08em}
        .f-neumorph .led{display:flex;gap:2cqh}
        .f-neumorph .led i{width:3cqh;height:3cqh;border-radius:50%;background:#e5e7eb;box-shadow:inset .4cqh .4cqh .8cqh #aeb6c2,inset -.4cqh -.4cqh .8cqh #fff}
        .f-neumorph .eq{display:flex;gap:.8cqh;align-items:flex-end;height:6cqh}.f-neumorph .eq i{width:1.2cqh;background:#8892a2;border-radius:1cqh;height:30%}`);
      let ticks = '';
      for (let i = 0; i < 60; i++) { const a = i * 6, M = i % 5 === 0; ticks += `<line x1="50" y1="${M ? 7.5 : 8.5}" x2="50" y2="${M ? 11.5 : 10}" stroke="${M ? '#5b6474' : '#a1a9b6'}" stroke-width="${M ? .6 : .3}" transform="rotate(${a} 50 50)"/>`; }
      const svg = h('svg', { viewBox: '0 0 100 100', html: ticks });
      const arcBg = h('circle', { cx: 50, cy: 50, r: 37, fill: 'none', stroke: '#d3d7de', 'stroke-width': 3 });
      const arc = h('circle', { cx: 50, cy: 50, r: 37, fill: 'none', stroke: '#7c8cff', 'stroke-width': 3, 'stroke-linecap': 'round', transform: 'rotate(-90 50 50)', 'stroke-dasharray': '232 232' });
      const hh = h('line', { x1: 50, y1: 54, x2: 50, y2: 26, stroke: '#3b4250', 'stroke-width': 2.2, 'stroke-linecap': 'round' });
      const mh = h('line', { x1: 50, y1: 56, x2: 50, y2: 16, stroke: '#3b4250', 'stroke-width': 1.4, 'stroke-linecap': 'round' });
      const sh = h('line', { x1: 50, y1: 60, x2: 50, y2: 13, stroke: '#ff6a4d', 'stroke-width': .6 });
      const hub = h('circle', { cx: 50, cy: 50, r: 2, fill: '#e5e7eb', stroke: '#ff6a4d', 'stroke-width': .8 });
      svg.append(arcBg, arc, hh, mh, sh, hub);
      const dial = h('div', { class: 'dial' }, svg);
      const t = h('div', { class: 't' }, ['00:00']), pm = h('sup', {}, 'AM'); t.append(pm);
      const kn = h('div', { class: 'kn' }), trk = h('div', { class: 'trk' }, kn);
      const lbl = h('span', {}, ''), info = h('span', {}, '');
      const leds = Array.from({ length: 5 }, () => h('i')), eqs = [0, 1, 2, 3].map(() => h('i'));
      root.append(dial, h('div', { class: 'col' }, [t, trk, h('div', { class: 'row' }, [lbl, h('div', { class: 'led' }, leds), h('div', { class: 'eq' }, eqs)]), h('div', { class: 'row', style: 'font-size:4.4cqh;opacity:.8' }, info)]));
      let sec = ctx.store.sec ?? 1, rm = ctx.store.rm || 0;
      ctx.tap(dial, () => { ctx.store.sec = sec = 1 - sec; ctx.vib(); sh.style.display = sec ? '' : 'none'; });
      ctx.tap(trk, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          hh.setAttribute('transform', `rotate(${s.hrF * 30} 50 50)`); mh.setAttribute('transform', `rotate(${s.minF * 6} 50 50)`); sh.setAttribute('transform', `rotate(${s.secF * 6} 50 50)`);
          const col = s.lowBat ? '#e5391f' : tcol(s.temp, s.charging ? '#7c8cff' : '#8892a2');
          arc.setAttribute('stroke', col); arc.setAttribute('stroke-dasharray', `${232 * s.bat} 232`);
          t.firstChild.textContent = `${s.hh}:${s.mi}`; pm.textContent = s.p;
          kn.style.left = (6 + s.bat * 88) + '%'; kn.style.boxShadow = `.8cqh .8cqh 1.6cqh #aeb6c2,-.6cqh -.6cqh 1.4cqh #fff,0 0 ${s.charging ? 3 : 0}cqh ${col}`;
          lbl.textContent = `${readLbl[rm]} ${readout(s, rm)}`;
          info.textContent = line(s);
          const sp = 1.6 - clamp(s.watts / 20, 0, 1) * 1.1, ph = (s.t / sp) % 5;
          leds.forEach((e, i) => { const on = s.charging ? Math.abs(i - ph) < 1 || Math.abs(i - ph + 5) < 1 : s.full && true; e.style.background = on ? col : ''; e.style.boxShadow = on ? `0 0 1.6cqh ${col}` : ''; });
          eqs.forEach((e, i) => { e.style.height = s.music ? 20 + 80 * Math.abs(Math.sin(s.t * (2 + i * .9) + i)) + '%' : '20%'; });
          dial.style.transform = `translate(${s.tilt * 1.2}cqh,0)`;
          night(root, s);
        },
      };
    },
  });

  /* ---------- 38 sproutswap ---------- */
  VD.register({
    id: 'sproutswap',
    name: '绿芽交换 · 插穗生长钟',
    mount(root, ctx) {
      VD.css('sproutswap', `
        .f-sproutswap{background:#fbf8f0;color:#12273a;font-family:${F.display};display:grid;grid-template-columns:1.1fr 1fr}
        .f-sproutswap .l{padding:7cqh 0 6cqh 5cqw;display:flex;flex-direction:column;justify-content:space-between}
        .f-sproutswap .n{font-size:47cqh;font-weight:800;line-height:.78;letter-spacing:-.06em}
        .f-sproutswap .n span{display:block}.f-sproutswap .n span+span{color:#59c1e7;margin-left:7cqh}
        .f-sproutswap .meta{font-size:4.6cqh;line-height:1.6;letter-spacing:.04em}
        .f-sproutswap .meta b{background:#eaf6b0;padding:.3cqh 1.4cqh;border-radius:1cqh}
        .f-sproutswap .r{background:#59c1e7;position:relative;border-radius:8cqh 0 0 8cqh;margin:3cqh 0;overflow:hidden}
        .f-sproutswap .r svg{position:absolute;inset:0;width:100%;height:100%}
        .f-sproutswap .pill{position:absolute;left:3cqw;top:4cqh;background:#12273a;color:#eaf6b0;border-radius:9cqh;padding:1.6cqh 2.6cqh;font-size:4.4cqh}
        .f-sproutswap .drop{opacity:0}`);
      const hrs = h('span', {}, '00'), mins = h('span', {}, '00');
      const meta = h('div', { class: 'meta' }, ''), pill = h('div', { class: 'pill' }, '');
      const leaves = [0, 1, 2, 3, 4].map(i => h('ellipse', { cx: 0, cy: -5, rx: 3.2, ry: 8.5, fill: i % 2 ? '#eaf6b0' : '#b7e36b' }));
      const stem = h('line', { x1: 50, y1: 78, x2: 50, y2: 40, stroke: '#12273a', 'stroke-width': 1.6, 'stroke-linecap': 'round' });
      const gs = leaves.map(e => h('g', {}, e));
      const drops = [0, 1, 2].map(i => h('circle', { class: 'drop', cx: 42 + i * 8, cy: 6, r: 1.6, fill: '#fff' }));
      const fill = h('rect', { x: 0, y: 100, width: 100, height: 0, fill: '#12273a', opacity: .1 });
      const pot = h('path', { d: 'M38 78h24l-3 16H41z', fill: '#12273a' });
      const sun = h('circle', { cx: 82, cy: 18, r: 7, fill: '#eaf6b0' });
      const svg = h('svg', { viewBox: '0 0 100 100', preserveAspectRatio: 'xMidYMid meet' }, [fill, sun, stem, ...gs, pot, ...drops]);
      const r = h('div', { class: 'r' }, [svg, pill]);
      root.append(h('div', { class: 'l' }, [h('div', { class: 'n' }, [hrs, mins]), meta]), r);
      let mode = ctx.store.mode || 0, water = ctx.store.water || 0, boost = 0;
      ctx.tap(r, () => { ctx.store.water = ++water; boost = performance.now(); ctx.vib(); drops.forEach((d, i) => d.animate([{ opacity: 1, transform: 'translateY(0)' }, { opacity: 1, transform: 'translateY(60px)' }, { opacity: 0, transform: 'translateY(70px)' }], { duration: 900, delay: i * 140, easing: 'ease-in' })); });
      ctx.tap(meta, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          hrs.textContent = mode === 1 ? pad(s.h12) : s.hh; mins.textContent = s.mi;
          const k = 1 + .08 * Math.max(0, 1 - (performance.now() - boost) / 700);
          const top = 78 - (10 + s.bat * 42) * k; stem.setAttribute('y2', top);
          const sway = Math.sin(s.t * (s.charging ? 1 + s.watts / 8 : .6)) * (s.charging ? 7 : 2) + s.tilt * 14;
          gs.forEach((g, i) => {
            const f = clamp((s.bat - i * .18) * 5, 0, 1), y = 76 - (i + 1) * (top < 70 ? (78 - top) / 5.4 : 0), side = i % 2 ? 1 : -1;
            g.setAttribute('transform', `translate(50 ${y}) rotate(${side * (55 - f * 10) + sway}) scale(${.2 + f * .9})`);
            g.setAttribute('opacity', f > 0 ? 1 : 0);
          });
          fill.setAttribute('y', 100 - s.bat * 100); fill.setAttribute('height', s.bat * 100);
          const wilt = s.lowBat; leaves.forEach((e, i) => e.setAttribute('fill', wilt ? '#a89a6b' : tcol(s.temp, i % 2 ? '#eaf6b0' : '#b7e36b') === '#e5391f' ? '#e5391f' : i % 2 ? '#eaf6b0' : '#b7e36b'));
          sun.setAttribute('fill', s.dayFrac > .75 || s.dayFrac < .25 ? '#fbf8f0' : '#eaf6b0');
          sun.setAttribute('r', 6 + (s.music ? Math.abs(Math.sin(s.t * 3)) : 0));
          pill.textContent = s.full ? '已长成 · 100%' : `${s.charging ? '光合中' : '休眠'} ${s.batPct}%`;
          meta.innerHTML = mode === 2 ? `${s.charging ? '<b>' + s.watts.toFixed(1) + 'W</b> 养分' : '无养分'}<br>电池 ${s.temp.toFixed(1)}°C` : `${s.monthEn} ${pad(s.day)} · ${s.weekZh}<br>${line(s)}<br>已浇水 ${water} 次 · 点按浇水`;
          night(root, s);
        },
      };
    },
  });

  /* ---------- 39 wulan ---------- */
  VD.register({
    id: 'wulan',
    name: '午篮拼饭 · 取餐小票带',
    mount(root, ctx) {
      VD.css('wulan', `
        .f-wulan{background:#fffbf4;color:#261a14;font-family:${F.display};display:grid;grid-template-rows:17% 1fr 15%}
        .f-wulan .top{background:#ff6e40;color:#fffbf4;display:flex;justify-content:space-between;align-items:center;padding:0 4cqw;font-size:5.4cqh;font-weight:700;letter-spacing:.05em}
        .f-wulan .mid{display:grid;grid-template-columns:1fr 38cqh;align-items:center;padding:0 4cqw;gap:3cqw}
        .f-wulan .big{font-size:58cqh;font-weight:800;letter-spacing:-.06em;line-height:.8;white-space:nowrap}
        .f-wulan .big small{font-size:6cqh;letter-spacing:.1em;margin-left:1cqh;color:#ff6e40}
        .f-wulan .egg{width:36cqh;height:36cqh;border-radius:50%;background:#fff;border:.6cqh solid #261a14;position:relative;overflow:hidden;display:flex;align-items:center;justify-content:center;flex-direction:column}
        .f-wulan .egg .y{position:absolute;left:0;right:0;bottom:0;background:#ffe799;transition:height .8s;height:0}
        .f-wulan .egg .y:before{content:'';position:absolute;left:-10%;top:-2cqh;width:120%;height:4cqh;background:#ffe799;border-radius:50%;animation:wl-w var(--sp,2s) ease-in-out infinite alternate}
        @keyframes wl-w{from{transform:translateX(-3%) scaleY(1)}to{transform:translateX(3%) scaleY(1.6)}}
        .f-wulan .egg b{position:relative;font-size:12cqh;letter-spacing:-.04em;line-height:1}.f-wulan .egg i{position:relative;font-style:normal;font-size:4.2cqh;letter-spacing:.14em}
        .f-wulan .tk{background:#261a14;color:#ffe799;overflow:hidden;display:flex;align-items:center;font-size:5.4cqh;white-space:nowrap}
        .f-wulan .tk div{display:flex;animation:wl-m var(--ms,22s) linear infinite}.f-wulan .tk span{padding-right:6cqw}
        @keyframes wl-m{to{transform:translateX(-50%)}}`);
      const od = h('span', {}, ''), cd = h('span', {}, '');
      const bigT = h('div', { class: 'big' }, ['00:00', h('small', {}, '')]);
      const yolk = h('div', { class: 'y' }), eb = h('b', {}, ''), el = h('i', {}, '电量');
      const egg = h('div', { class: 'egg' }, [yolk, eb, el]);
      const tspan = [h('span', {}, ''), h('span', {}, '')], tkd = h('div', {}, tspan);
      root.append(h('div', { class: 'top' }, [od, cd]), h('div', { class: 'mid' }, [bigT, egg]), h('div', { class: 'tk' }, tkd));
      let m24 = ctx.store.m24 || 0, rm = ctx.store.rm || 0, paused = ctx.store.paused || 0, last = '';
      ctx.tap(bigT, () => { ctx.store.m24 = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(egg, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); egg.animate([{ transform: 'scale(1.08) rotate(-4deg)' }, { transform: 'scale(1)' }], { duration: 420, easing: 'cubic-bezier(.3,1.7,.5,1)' }); });
      ctx.tap(tkd.parentNode, () => { ctx.store.paused = paused = 1 - paused; tkd.style.animationPlayState = paused ? 'paused' : 'running'; });
      tkd.style.animationPlayState = paused ? 'paused' : 'running';
      return {
        tick(s) {
          bigT.firstChild.textContent = t12(s, m24); bigT.lastChild.textContent = m24 ? s.p : '';
          const nowM = s.h24 * 60 + s.m, tg = nowM < 720 ? 720 : nowM < 1080 ? 1080 : 2160, dm = tg - nowM;
          od.textContent = `ORDER Nº${pad(s.day)}${pad(s.month)} · ${tg % 1440 === 720 ? '午' : '晚'}篮自提`;
          cd.textContent = `距取餐 ${Math.floor(dm / 60)}h${pad(dm % 60)}m`;
          yolk.style.height = s.batPct + '%'; yolk.style.background = s.lowBat ? '#ff9b80' : tcol(s.temp, '#ffe799');
          root.style.setProperty('--sp', (2.2 - clamp(s.watts / 20, 0, 1) * 1.7) + 's');
          root.style.setProperty('--ms', (s.charging ? 30 - clamp(s.watts, 0, 30) * .6 : 36) + 's');
          eb.textContent = readout(s, rm); el.textContent = readLbl[rm];
          const txt = `${line(s)}　✦　${s.music ? '♪ ' + s.track.title + ' · ' + s.track.artist : '安静用餐中'}　✦　${s.weekZh} ${s.month}/${s.day}　✦　${s.weather.c} ${s.weather.t}°C　✦　未读 ${s.unread}`;
          if (txt !== last) { last = txt; tspan[0].textContent = tspan[1].textContent = txt; }
          night(root, s);
        },
      };
    },
  });

  /* ---------- 40 zhuaban ---------- */
  VD.register({
    id: 'zhuaban',
    name: '爪伴宠护 · 粉色档案夹',
    mount(root, ctx) {
      VD.css('zhuaban', `
        .f-zhuaban{background:radial-gradient(80cqh 60cqh at 100% 0,#f68fb933,transparent 70%),linear-gradient(120deg,#d3f6ee,#fcfafb 60%);color:#5a2e43;font-family:${F.display};display:grid;grid-template-columns:34cqh 1fr;gap:4cqw;padding:7cqh 4cqw 7cqh 4cqw}
        .f-zhuaban .life{background:#d3f6ee;border-radius:9cqh;position:relative;overflow:hidden;box-shadow:0 2cqh 5cqh #5a2e4312;display:flex;flex-direction:column;justify-content:flex-end;padding:5cqh;align-items:center}
        .f-zhuaban .lv{position:absolute;left:0;right:0;bottom:0;background:linear-gradient(#f9b3cf,#f68fb9);transition:height .8s;height:0}
        .f-zhuaban .b{position:absolute;bottom:0;border-radius:50%;background:#fff8;animation:zb-r var(--sp,3s) linear infinite}
        @keyframes zb-r{from{transform:translateY(0);opacity:.9}to{transform:translateY(-60cqh);opacity:0}}
        .f-zhuaban .life b{position:relative;font-size:16cqh;color:#fff;letter-spacing:-.04em;line-height:1}.f-zhuaban .life i{position:relative;font-style:normal;font-size:4.4cqh;color:#5a2e43;margin-bottom:2cqh;letter-spacing:.12em;background:#fff9;padding:.6cqh 2cqh;border-radius:9cqh}
        .f-zhuaban .fd{position:relative;margin-top:7cqh}
        .f-zhuaban .tab{position:absolute;top:-7cqh;left:0;background:#f68fb9;color:#fff;font-size:4.6cqh;padding:2cqh 5cqh 1.2cqh;border-radius:3cqh 3cqh 0 0;letter-spacing:.06em}
        .f-zhuaban .card{height:100%;background:#fff3dd;border-radius:0 6cqh 6cqh 6cqh;padding:4cqh 5cqh;display:flex;flex-direction:column;justify-content:space-between;box-shadow:0 3cqh 6cqh #f68fb940;border:.5cqh solid #f68fb9}
        .f-zhuaban .t{font-size:44cqh;font-weight:800;letter-spacing:-.05em;line-height:.8;color:#f0679d;white-space:nowrap}
        .f-zhuaban .t small{font-size:12cqh;color:#5a2e43;opacity:.5;letter-spacing:0;margin-left:1cqh}
        .f-zhuaban .ft{font-size:4.8cqh;line-height:1.5;max-width:70%}
        .f-zhuaban .st{position:absolute;right:5cqh;bottom:5cqh;width:19cqh;height:19cqh;border-radius:50%;border:.7cqh dashed #f0679d;color:#f0679d;display:flex;flex-direction:column;align-items:center;justify-content:center;font-size:4cqh;transform:rotate(-12deg);background:#fff3dd}
        .f-zhuaban .st svg{width:9cqh;height:9cqh}`);
      const lv = h('div', { class: 'lv' }), pv = h('b', {}, ''), pl = h('i', {}, '活力');
      const bs = Array.from({ length: 6 }, (_, i) => h('div', { class: 'b', style: `left:${10 + i * 14}%;width:${3 + (i % 3) * 1.4}cqh;height:${3 + (i % 3) * 1.4}cqh;animation-delay:${-i * .7}s` }));
      const life = h('div', { class: 'life' }, [lv, ...bs, pv, pl]);
      const t = h('div', { class: 't' }, ['00:00', h('small', {}, '')]);
      const ft = h('div', { class: 'ft' }, ''), tab = h('div', { class: 'tab' }, '');
      const paw = h('svg', { viewBox: '0 0 24 24', html: '<ellipse cx="12" cy="16" rx="5" ry="4" fill="currentColor"/><circle cx="5.5" cy="11" r="2.2" fill="currentColor"/><circle cx="9.5" cy="6.5" r="2.2" fill="currentColor"/><circle cx="14.5" cy="6.5" r="2.2" fill="currentColor"/><circle cx="18.5" cy="11" r="2.2" fill="currentColor"/>' });
      const cnt = h('span', {}, ''), st = h('div', { class: 'st' }, [paw, cnt]);
      root.append(life, h('div', { class: 'fd' }, [tab, h('div', { class: 'card' }, [t, ft]), st]));
      let sc = ctx.store.sc ?? 0, stamps = ctx.store.stamps || 0, rm = ctx.store.rm || 0;
      ctx.tap(t, () => { ctx.store.sc = sc = 1 - sc; ctx.vib(); });
      ctx.tap(st, () => { ctx.store.stamps = ++stamps; ctx.vib(); st.animate([{ transform: 'rotate(-12deg) scale(2)', opacity: 0 }, { transform: 'rotate(-12deg) scale(.9)', opacity: 1 }, { transform: 'rotate(-12deg) scale(1)' }], { duration: 480, easing: 'ease-out' }); });
      ctx.tap(life, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          t.firstChild.textContent = `${s.hh}:${s.mi}`; t.lastChild.textContent = sc ? s.ss : '';
          lv.style.height = s.batPct + '%'; lv.style.background = s.lowBat ? 'linear-gradient(#ffb199,#e5391f)' : tcol(s.temp, '') === '#e5391f' ? 'linear-gradient(#ffb199,#e5391f)' : '';
          life.style.setProperty('--sp', (4.2 - clamp(s.watts / 20, 0, 1) * 3) + 's'); bs.forEach(b => b.style.display = s.charging ? '' : 'none');
          pv.textContent = readout(s, rm); pl.textContent = readLbl[rm];
          tab.textContent = `档案 Nº${pad(s.month)}${pad(s.day)} · 豆包`;
          const mood = s.lowBat ? '豆包没电啦，想趴下睡觉' : s.night ? '豆包睡着了，轻声一点' : s.charging ? '补给中，豆包在摇尾巴' : s.dayFrac < .5 ? '早安，带豆包去遛弯吧' : '午后散步时间';
          ft.innerHTML = `${mood}<br>${line(s)}${s.music ? ' · ♪' : ''}`;
          cnt.textContent = `打卡 ${stamps}`;
          paw.style.transform = s.music ? `translateY(${-Math.abs(Math.sin(s.t * 6)) * .8}cqh)` : '';
          night(root, s);
        },
      };
    },
  });

  /* ---------- 41 bingjian ---------- */
  VD.register({
    id: 'bingjian',
    name: '并肩开黑 · 像素阶梯匹配',
    mount(root, ctx) {
      VD.css('bingjian', `
        .f-bingjian{background:#f3f6f7;color:#181a17;font-family:${F.mono};display:grid;grid-template-columns:62% 1fr;grid-template-rows:1fr 30%;gap:3cqh 2.5cqw;padding:5cqh 3cqw}
        .f-bingjian .tm{background:#181a17;color:#c9fc2b;clip-path:polygon(0 4cqh,4cqh 0,100% 0,100% calc(100% - 4cqh),calc(100% - 4cqh) 100%,0 100%);display:flex;flex-direction:column;justify-content:center;padding:0 3cqw;position:relative}
        .f-bingjian .tm b{font-size:44cqh;font-weight:800;letter-spacing:-.07em;line-height:.85;white-space:nowrap}
        .f-bingjian .tm b i{font-style:normal;font-size:14cqh;letter-spacing:0;color:#f67b21}
        .f-bingjian .tm span{font-size:4.4cqh;letter-spacing:.2em;color:#f3f6f7;opacity:.8}
        .f-bingjian .sd{display:flex;flex-direction:column;justify-content:space-between;border:.5cqh solid #181a17;padding:3.5cqh 2cqw;background:#fff;position:relative}
        .f-bingjian .sd:after{content:'';position:absolute;right:-.5cqh;top:-.5cqh;border:2.4cqh solid #f3f6f7;border-left-color:#181a17;border-bottom-color:#181a17;transform:rotate(0)}
        .f-bingjian .hp{display:grid;grid-template-columns:repeat(10,1fr);gap:.8cqh;height:9cqh}
        .f-bingjian .hp i{background:#dde3e5}
        .f-bingjian .sd p{margin:0;font-size:4.2cqh;line-height:1.5}.f-bingjian .sd strong{font-size:14cqh;letter-spacing:-.06em;line-height:.9}
        .f-bingjian .st{grid-column:1/3;display:grid;grid-template-columns:repeat(24,1fr);gap:.5cqw;align-items:end;position:relative}
        .f-bingjian .st i{background:#d9dfe1;height:20%}
        .f-bingjian .st u{position:absolute;right:0;top:-1cqh;font-size:4cqh;text-decoration:none;background:#181a17;color:#c9fc2b;padding:.6cqh 2cqh}`);
      const tb = h('b', {}, ['00:00', h('i', {}, '')]), sub = h('span', {}, '');
      const tm = h('div', { class: 'tm' }, [tb, sub]);
      const hps = Array.from({ length: 10 }, () => h('i'));
      const val = h('strong', {}, ''), p = h('p', {}, '');
      const eqs = Array.from({ length: 8 }, () => h('i', { style: 'display:block;width:1.2cqw;background:#181a17;height:20%' }));
      const eq = h('div', { style: 'display:flex;gap:.5cqw;align-items:flex-end;height:6cqh' }, eqs);
      const sd = h('div', { class: 'sd' }, [h('div', { style: 'display:flex;justify-content:space-between;align-items:flex-end' }, [val, eq]), h('div', { class: 'hp' }, hps), p]);
      const bars = Array.from({ length: 24 }, () => h('i')), badge = h('u', {}, '');
      const st = h('div', { class: 'st' }, [...bars, badge]);
      root.append(tm, sd, st);
      let sec = ctx.store.sec || 0, rm = ctx.store.rm || 0, ready = ctx.store.ready || 0;
      ctx.tap(tm, () => { ctx.store.sec = sec = 1 - sec; ctx.vib(); });
      ctx.tap(sd, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); });
      ctx.tap(st, () => { ctx.store.ready = ready = 1 - ready; ctx.vib(); st.animate([{ transform: 'translateY(1cqh)' }, { transform: 'none' }], { duration: 260, easing: 'ease-out' }); });
      return {
        tick(s) {
          tb.firstChild.textContent = `${s.hh}:${s.mi}`; tb.lastChild.textContent = sec ? ':' + s.ss : '';
          sub.textContent = `${s.weekEn} ${pad(s.month)}/${pad(s.day)} · ${s.charging ? 'LINK ' + s.watts.toFixed(1) + 'W' : 'OFFLINE'}`;
          const lv = s.bat * 10, blink = Math.floor(s.t * (1 + s.watts / 8)) % 2;
          hps.forEach((e, i) => { const on = i < Math.ceil(lv - .001); e.style.background = on ? (s.lowBat ? '#e5391f' : i === Math.ceil(lv) - 1 && s.charging && blink ? '#f67b21' : tcol(s.temp, '#181a17')) : ''; if (on && s.charging && !s.lowBat && tcol(s.temp, '') === '') e.style.background = i === Math.ceil(lv) - 1 && blink ? '#c9fc2b' : '#181a17'; });
          val.textContent = readout(s, rm);
          p.innerHTML = `${readLbl[rm]} · ${s.charging ? '补给中 ' + eta(s) : s.lowBat ? '血量告急' : '待机'}<br>${s.temp.toFixed(1)}°C · ${s.music ? '♪ ' + s.track.title : '语音静默'}`;
          eqs.forEach((e, i) => { e.style.height = s.music ? 15 + 85 * Math.abs(Math.sin(s.t * 3 + i * 1.3)) + '%' : '15%'; });
          bars.forEach((e, i) => {
            const cur = i === s.h24;
            e.style.height = (20 + 80 * (i + 1) / 24) + '%';
            e.style.background = cur ? (ready ? '#f67b21' : '#c9fc2b') : i < s.h24 ? '#181a17' : '';
            e.style.opacity = cur && Math.floor(s.secF * 2) % 2 ? .55 : 1;
          });
          badge.textContent = ready ? '开局准备 ▶ READY' : `第 ${s.h24 + 1}/24 格 · ${Math.round(s.dayFrac * 100)}%`;
          night(root, s);
        },
      };
    },
  });

  /* ---------- 42 dieda ---------- */
  VD.register({
    id: 'dieda',
    name: '叠搭衣橱 · 撕纸拼贴Lookbook',
    mount(root, ctx) {
      VD.css('dieda', `
        .f-dieda{background:#f6f4f2;color:#171716;font-family:${F.display}}
        .f-dieda>*{position:absolute;transition:transform .7s cubic-bezier(.3,1.5,.5,1)}
        .f-dieda .hl{left:3cqw;top:19cqh;width:56cqw;height:46cqh;background:#d6fe29;clip-path:polygon(0 4%,12% 0,30% 5%,55% 1%,80% 5%,100% 0,98% 50%,100% 96%,70% 100%,45% 95%,20% 100%,0 96%,2% 50%)}
        .f-dieda .t{left:5cqw;top:14cqh;font-size:62cqh;font-weight:800;letter-spacing:-.07em;line-height:.8;white-space:nowrap;mix-blend-mode:multiply}
        .f-dieda .t small{font-size:12cqh;letter-spacing:0;color:#4142f4;margin-left:1cqh}
        .f-dieda .bl{right:3.5cqw;top:6cqh;width:34cqw;height:50cqh;background:#4142f4;color:#f6f4f2;padding:3cqh 2cqw;clip-path:polygon(0 0,100% 3%,97% 40%,100% 100%,3% 97%,0 55%);display:flex;flex-direction:column;justify-content:space-between}
        .f-dieda .bl small{font-size:4cqh;letter-spacing:.14em;opacity:.85}.f-dieda .bl b{font-size:19cqh;line-height:.85;letter-spacing:-.05em}
        .f-dieda .gr{display:grid;grid-template-columns:repeat(5,1fr);gap:.8cqh}.f-dieda .gr i{height:4.4cqh;background:#f6f4f233;border:1px solid #f6f4f2aa}
        .f-dieda .tp{left:36cqw;top:8cqh;width:20cqw;height:6.5cqh;background:#d6fe29cc;border:1px solid #17171633;transform:rotate(-4deg);overflow:hidden;display:flex;align-items:center;justify-content:center;font-size:3.6cqh;letter-spacing:.2em}
        .f-dieda .cp{left:5cqw;bottom:6cqh;font-size:5cqh;line-height:1.5;max-width:50cqw}
        .f-dieda .cp b{background:#171716;color:#d6fe29;padding:.3cqh 1.5cqh}
        .f-dieda .no{right:5cqw;bottom:6cqh;width:30cqw;height:26cqh;background:#fff;box-shadow:0 1cqh 3cqh #17171626;padding:3cqh 2cqw;font-size:4.2cqh;line-height:1.55;transform:rotate(2.5deg);clip-path:polygon(0 3%,100% 0,100% 100%,0 97%)}
        .f-dieda .no u{display:block;height:1.2cqh;background:#171716;margin-top:1.4cqh;text-decoration:none;width:0;transition:width .6s}`);
      const hl = h('div', { class: 'hl' }), t = h('div', { class: 't' }, ['00:00', h('small', {}, '')]);
      const tiles = Array.from({ length: 10 }, () => h('i'));
      const bt = h('b', {}, ''), bs = h('small', {}, ''), bl = h('div', { class: 'bl' }, [bs, bt, h('div', { class: 'gr' }, tiles)]);
      const tp = h('div', { class: 'tp' }, '');
      const cp = h('div', { class: 'cp' }, ''), bar = h('u', {}, ''), no = h('div', { class: 'no' }, ['', bar]);
      root.append(hl, bl, t, tp, cp, no);
      const rots = [[-2, 1.5, 0, -4], [1, -3, 3, 5], [-4, 2.5, -2, 8]];
      let sec = ctx.store.sec || 0, rm = ctx.store.rm || 0, sh = ctx.store.sh || 0;
      const lay = () => { const r = rots[sh]; t.style.transform = `rotate(${r[0]}deg)`; bl.style.transform = `rotate(${r[1]}deg)`; hl.style.transform = `rotate(${r[2]}deg)`; tp.style.transform = `rotate(${r[3]}deg)`; };
      ctx.tap(t, () => { ctx.store.sec = sec = 1 - sec; ctx.vib(); });
      ctx.tap(bl, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); });
      ctx.tap(tp, () => { ctx.store.sh = sh = (sh + 1) % 3; ctx.vib(); lay(); });
      lay();
      return {
        tick(s) {
          t.firstChild.textContent = `${s.hh}:${s.mi}`; t.lastChild.textContent = sec ? s.ss : '';
          const lv = s.bat * 10;
          tiles.forEach((e, i) => { const f = clamp(lv - i, 0, 1); const pulse = s.charging && f > 0 && f < 1 ? .5 + .5 * Math.sin(s.t * (2 + s.watts / 4)) : 1; e.style.background = f > 0 ? (s.lowBat ? '#ff6a4d' : tcol(s.temp, '#d6fe29')) : ''; e.style.opacity = f > 0 ? (f < 1 ? .35 + .65 * pulse * f : 1) : 1; });
          bt.textContent = readout(s, rm); bs.textContent = `衣橱 ${readLbl[rm]} · ${s.charging ? '充电' : '放电'}`;
          tp.textContent = s.charging ? `CHARGING ${s.watts.toFixed(0)}W` : 'ON HOLD';
          tp.style.backgroundPosition = ''; tp.style.opacity = s.charging ? .75 + .25 * Math.sin(s.t * (2 + s.watts / 5)) : .6;
          const tod = s.dayFrac < .3 ? '晨间通勤 · 轻薄叠搭' : s.dayFrac < .7 ? '日间出街 · 撞色单品' : '夜晚局 · 深色打底';
          cp.innerHTML = `<b>LOOKBOOK Nº${pad(s.day)}</b> ${s.monthEn} ${s.weekEn}<br>${tod}<br><span style="font-size:4cqh;opacity:.7">${s.weather.c} ${s.weather.t}°C · ${s.music ? '♪ ' + s.track.title : '静音'}</span>`;
          no.firstChild.textContent = line(s) + ` · 电池 ${s.temp.toFixed(1)}°C`; bar.style.width = s.batPct + '%';
          bl.style.translate = `${-s.tilt * 1.5}cqh 0`; hl.style.translate = `${s.tilt * 2}cqh 0`;
          night(root, s);
        },
      };
    },
  });
})();
