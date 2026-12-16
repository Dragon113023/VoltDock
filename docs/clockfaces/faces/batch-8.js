/* Batch 8: styles n=50..57 */
(function () {
  const { h, pad, clamp, F } = VD;
  const NIGHT = (s) => (s.night ? 'brightness(.6) sepia(.9) hue-rotate(-38deg) saturate(1.3)' : '');
  const ETA = (s) => (s.charging ? (s.full ? '已充满' : `预计 ${s.etaMin} 分满`) : '未充电');
  const TC = (t, ok) => (t >= 40 ? '#e0392b' : t >= 36 ? '#f08a1c' : ok);
  const T12 = (s, m) => (m ? `${pad(s.h12)}:${s.mi}` : `${s.hh}:${s.mi}`);
  const sv = (tag, a, k) => h(tag, a, k);

  /* ===== 50 watch-transit : analog dial + boarding pass ===== */
  VD.register({
    id: 'watch-transit',
    name: '腕上通勤 · 登机牌表盘',
    mount(root, ctx) {
      VD.css('watch-transit', `
        .f-watch-transit{background:radial-gradient(120% 140% at 18% 30%,#2a4380,#1C2E5C 55%,#111b38);color:#D9EDF7;font-family:${F.display}}
        .f-watch-transit .dial{position:absolute;left:4cqw;top:8cqh;width:84cqh;height:84cqh}
        .f-watch-transit .dial svg{width:100%;height:100%}
        .f-watch-transit .pass{position:absolute;left:46cqw;top:11cqh;width:50cqw;height:78cqh;background:#D9EDF7;color:#231B12;border-radius:2.4cqh;overflow:hidden;box-shadow:0 2cqh 5cqh rgba(0,0,0,.35);transition:transform .5s cubic-bezier(.3,1.4,.5,1)}
        .f-watch-transit .hd{display:flex;justify-content:space-between;background:#1C2E5C;color:#F4B942;font-size:3.6cqh;letter-spacing:.2em;padding:2cqh 2.4cqw;font-weight:700}
        .f-watch-transit .tm{font-size:33cqh;font-weight:800;letter-spacing:-.05em;line-height:1;padding:3cqh 2.4cqw 0}
        .f-watch-transit .tk{position:relative;margin:2.4cqh 2.4cqw 0;height:.5cqh;background:#231B12;opacity:.9}
        .f-watch-transit .pl{position:absolute;top:-1.6cqh;width:3.6cqh;height:3.6cqh;margin-left:-1.8cqh;background:#F4B942;border:.5cqh solid #231B12;border-radius:50%;transition:left .8s}
        .f-watch-transit .rw{position:absolute;left:0;right:0;bottom:0;display:flex;border-top:.4cqh dashed #231B12;padding:2cqh 2.4cqw}
        .f-watch-transit .rw div{flex:1;font-size:5.4cqh;font-weight:700}.f-watch-transit .rw small{display:block;font-size:2.8cqh;letter-spacing:.2em;opacity:.55}
      `);
      const C = 2 * Math.PI * 46.5;
      const ticks = []; for (let i = 0; i < 60; i++) { const a = i * 6 * Math.PI / 180, r1 = i % 5 ? 40 : 37; ticks.push(`<line x1="${50 + Math.sin(a) * r1}" y1="${50 - Math.cos(a) * r1}" x2="${50 + Math.sin(a) * 42}" y2="${50 - Math.cos(a) * 42}" stroke="#D9EDF7" stroke-width="${i % 5 ? .3 : .8}" opacity="${i % 5 ? .5 : 1}"/>`); }
      const arc = h('circle', { cx: 50, cy: 50, r: 46.5, fill: 'none', stroke: '#F4B942', 'stroke-width': 2.4, transform: 'rotate(-90 50 50)', 'stroke-linecap': 'round' });
      const hh = h('line', { x1: 50, y1: 54, x2: 50, y2: 28, stroke: '#D9EDF7', 'stroke-width': 2.6, 'stroke-linecap': 'round' });
      const mm = h('line', { x1: 50, y1: 56, x2: 50, y2: 14, stroke: '#D9EDF7', 'stroke-width': 1.6, 'stroke-linecap': 'round' });
      const ss = h('line', { x1: 50, y1: 60, x2: 50, y2: 10, stroke: '#F4B942', 'stroke-width': .8 });
      const dial = h('div', { class: 'dial' }, h('svg', { viewBox: '0 0 100 100', html: `<circle cx="50" cy="50" r="48" fill="#16234a"/><circle cx="50" cy="50" r="46.5" fill="none" stroke="#fff" opacity=".1" stroke-width="2.4"/>${ticks.join('')}<text x="50" y="68" fill="#D9EDF7" opacity=".55" font-size="4.5" text-anchor="middle" letter-spacing="1.2">TRANSIT · VD</text>` }));
      const svg = dial.firstChild; svg.insertBefore(arc, svg.children[2]); [hh, mm, ss].forEach((e) => svg.append(e)); svg.append(h('circle', { cx: 50, cy: 50, r: 2.2, fill: '#F4B942' }));
      const tag = h('span', {}, 'VD-68 · 充电航班'), gate = h('span', {}, '');
      const tm = h('div', { class: 'tm' }, '00:00'), pl = h('div', { class: 'pl' }), tk = h('div', { class: 'tk' }, pl);
      const f = [0, 1, 2].map(() => h('div', {}, [h('small', {}, ''), h('b', {}, '')]));
      const pass = h('div', { class: 'pass' }, [h('div', { class: 'hd' }, [tag, gate]), tm, tk, h('div', { class: 'rw' }, f)]);
      root.append(dial, pass);
      let mode = ctx.store.mode || 0, sec = ctx.store.sec !== false;
      ctx.tap(pass, () => { ctx.store.mode = mode = (mode + 1) % 2; pass.style.transform = 'translateY(-1.2cqh) rotate(-.6deg)'; setTimeout(() => (pass.style.transform = ''), 220); ctx.vib(); });
      ctx.tap(dial, () => { ctx.store.sec = sec = !sec; ss.style.display = sec ? '' : 'none'; ctx.vib(); });
      ss.style.display = sec ? '' : 'none';
      return {
        tick(s) {
          hh.setAttribute('transform', `rotate(${s.hrF * 30} 50 50)`); mm.setAttribute('transform', `rotate(${s.minF * 6} 50 50)`); ss.setAttribute('transform', `rotate(${s.secF * 6} 50 50)`);
          arc.setAttribute('stroke-dasharray', `${s.bat * C} ${C}`);
          arc.setAttribute('stroke', s.lowBat ? '#ff5a4a' : s.full ? '#7be0a5' : '#F4B942');
          arc.style.opacity = s.charging ? .6 + .4 * Math.sin(s.t * (2 + s.watts / 6)) : .9;
          tm.textContent = `${s.hh}:${s.mi}`;
          tag.textContent = s.charging ? `VD-68 · 充电中 ${s.watts.toFixed(1)}W` : s.lowBat ? 'VD-68 · 低电量返航' : 'VD-68 · 已落地';
          gate.textContent = `GATE ${s.batPct}`;
          pl.style.left = s.batPct + '%';
          const v = mode ? [['电池温度', s.temp.toFixed(1) + '°C'], ['电量', s.batPct + '%'], ['周', `第${Math.ceil((s.date - new Date(s.year, 0, 1)) / 6048e5)}周`]]
            : [['日期', `${s.month}/${s.day} ${s.weekZh}`], ['功率', s.watts.toFixed(1) + 'W'], ['预计', ETA(s).replace('预计 ', '')]];
          f.forEach((e, i) => { e.firstChild.textContent = v[i][0]; e.lastChild.textContent = v[i][1]; });
          f[0].lastChild.style.color = mode ? TC(s.temp, '#231B12') : '';
          root.style.filter = NIGHT(s);
        },
      };
    },
  });

  /* ===== 51 watch-focus : pomodoro ring ===== */
  VD.register({
    id: 'watch-focus',
    name: '轻刻番茄 · 专注环',
    mount(root, ctx) {
      VD.css('watch-focus', `
        .f-watch-focus{background:#F7EFE4;color:#16171A;font-family:${F.display}}
        .f-watch-focus .ring{position:absolute;left:5cqw;top:6cqh;width:88cqh;height:88cqh}
        .f-watch-focus .ring svg{width:100%;height:100%}
        .f-watch-focus .cd{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;pointer-events:none}
        .f-watch-focus .cd b{font-size:17cqh;font-weight:300;letter-spacing:-.03em;font-family:${F.mono}}
        .f-watch-focus .cd i{font-style:normal;font-size:3.4cqh;letter-spacing:.3em;color:#E86C2C;margin-top:1cqh}
        .f-watch-focus .tm{position:absolute;left:49cqw;top:5cqh;font-size:40cqh;font-weight:800;letter-spacing:-.05em;line-height:1}
        .f-watch-focus .rl{position:absolute;left:49cqw;right:5cqw;height:0;border-top:1px solid #16171A}
        .f-watch-focus .tx{position:absolute;left:49cqw;font-size:4.6cqh}
        .f-watch-focus .bar{position:absolute;left:49cqw;right:5cqw;top:80cqh;height:2.2cqh;background:#e6dac7;border-radius:2cqh;overflow:hidden}
        .f-watch-focus .bar div{height:100%;background:#8B5CF6;transition:width .8s;background-image:repeating-linear-gradient(115deg,transparent 0 1.2cqh,rgba(255,255,255,.28) 1.2cqh 2.4cqh);background-size:200% 100%}
      `);
      const R = 42, C = 2 * Math.PI * R;
      const tk = []; for (let i = 0; i < 60; i++) { const a = i * 6 * Math.PI / 180; tk.push(`<line x1="${50 + Math.sin(a) * 47}" y1="${50 - Math.cos(a) * 47}" x2="${50 + Math.sin(a) * (i % 5 ? 48.2 : 49.5)}" y2="${50 - Math.cos(a) * (i % 5 ? 48.2 : 49.5)}" stroke="#16171A" stroke-width=".35"/>`); }
      const arc = h('circle', { cx: 50, cy: 50, r: R, fill: 'none', stroke: '#E86C2C', 'stroke-width': 5, 'stroke-linecap': 'round', transform: 'rotate(-90 50 50)' });
      const knob = h('circle', { cx: 50, cy: 8, r: 3.2, fill: '#16171A' });
      const svg = h('svg', { viewBox: '0 0 100 100', html: `${tk.join('')}<circle cx="50" cy="50" r="${R}" fill="none" stroke="#e6dac7" stroke-width="5"/>` }); svg.append(arc, knob);
      const cd = h('b', {}, '25:00'), ph = h('i', {}, '专注');
      const ring = h('div', { class: 'ring' }, [svg, h('div', { class: 'cd' }, [cd, ph])]);
      const tm = h('div', { class: 'tm' }, '00:00');
      const l1 = h('div', { class: 'rl', style: 'top:58cqh' }), l2 = h('div', { class: 'rl', style: 'top:74cqh' });
      const dt = h('div', { class: 'tx', style: 'top:62cqh' }), mu = h('div', { class: 'tx', style: 'top:90cqh;font-size:3.4cqh;opacity:.6' });
      const bf = h('div', {}), bar = h('div', { class: 'bar' }, bf), bt = h('div', { class: 'tx', style: 'top:84cqh;font-size:3.4cqh;color:#8B5CF6' });
      root.append(ring, tm, l1, l2, dt, bar, bt, mu);
      let m12 = ctx.store.m12 || 0, start = ctx.store.start;
      ctx.tap(tm, () => { ctx.store.m12 = m12 ^= 1; ctx.vib(); });
      ctx.tap(ring, () => { ctx.store.start = start = Date.now() / 1000; ring.style.transform = 'scale(.96) rotate(-6deg)'; setTimeout(() => (ring.style.transform = ''), 260); ctx.vib(); });
      ring.style.transition = 'transform .45s cubic-bezier(.3,1.5,.5,1)';
      return {
        tick(s) {
          if (start == null) start = ctx.store.start = Math.floor(s.t / 1800) * 1800;
          const e = ((s.t - start) % 1800 + 1800) % 1800, foc = e < 1500, tot = foc ? 1500 : 300, left = foc ? 1500 - e : 1800 - e;
          const fr = left / tot; arc.setAttribute('stroke-dasharray', `${fr * C} ${C}`);
          arc.setAttribute('stroke', foc ? '#E86C2C' : '#8B5CF6');
          const a = (1 - fr) * 2 * Math.PI; knob.setAttribute('cx', 50 + Math.sin(a) * R); knob.setAttribute('cy', 50 - Math.cos(a) * R);
          cd.textContent = `${pad(Math.floor(left / 60))}:${pad(Math.floor(left % 60))}`; ph.textContent = foc ? '专注' : '休息';
          tm.textContent = T12(s, m12);
          dt.textContent = `${s.month}月${s.day}日 ${s.weekZh} · 第 ${Math.floor(e / 1800 * 1 + 1)} 轮`;
          bf.style.width = s.batPct + '%'; bf.style.backgroundPositionX = (s.charging ? -(s.t * s.watts * 2) % 100 : 0) + '%';
          bf.style.background = s.lowBat ? '#e0392b' : TC(s.temp, '#8B5CF6');
          bt.textContent = `${s.batPct}% · ${s.charging ? `充电 ${s.watts.toFixed(1)}W` : '未充电'} · ${s.temp.toFixed(1)}°C`;
          mu.textContent = s.music ? `♪ ${s.track.title} — ${s.track.artist}` : '音乐已暂停';
          root.style.filter = NIGHT(s);
        },
      };
    },
  });

  /* ===== 52 watch-summit : altitude bars as hours ===== */
  VD.register({
    id: 'watch-summit',
    name: '峰度仪 · 海拔时刻',
    mount(root, ctx) {
      VD.css('watch-summit', `
        .f-watch-summit{background:#F3F4F6;color:#15171A;font-family:${F.display}}
        .f-watch-summit .tm{position:absolute;left:4cqw;top:3cqh;font-size:46cqh;font-weight:800;letter-spacing:-.05em;line-height:1}
        .f-watch-summit .bars{position:absolute;left:4cqw;width:64cqw;bottom:6cqh;height:32cqh;display:flex;align-items:flex-end;gap:.5cqw;border-bottom:.6cqh solid #15171A}
        .f-watch-summit .bars i{flex:1;transition:background .5s}
        .f-watch-summit .lb{position:absolute;left:4cqw;width:64cqw;bottom:1.2cqh;display:flex;justify-content:space-between;font-size:2.8cqh;letter-spacing:.15em;opacity:.55}
        .f-watch-summit .cp{position:absolute;left:76cqw;top:7cqh;width:25cqh;height:25cqh}
        .f-watch-summit .cp>div,.f-watch-summit .cp svg{position:absolute;inset:0;width:100%;height:100%}
        .f-watch-summit .col{position:absolute;left:76cqw;width:20cqw}
        .f-watch-summit .seg{display:grid;grid-template-columns:repeat(20,1fr);gap:.25cqw;height:7cqh;margin:1.4cqh 0}
        .f-watch-summit .seg i{background:#d7d9de;transform-origin:bottom;transition:background .3s}
      `);
      const bars = h('div', { class: 'bars' }), bi = [];
      for (let i = 0; i < 24; i++) { const v = .22 + .78 * Math.max(0, Math.sin(Math.PI * (i - 4) / 15)); const b = h('i', { style: `height:${v * 100}%;background:#d4d6da` }); bars.append(b); bi.push(b); }
      const lb = h('div', { class: 'lb', html: '<span>00</span><span>06</span><span>12</span><span>18</span><span>24</span>' });
      const tm = h('div', { class: 'tm' }, '00:00');
      const needle = h('g', {}), nsv = h('svg', { viewBox: '0 0 100 100', html: '<circle cx="50" cy="50" r="48" fill="#fff" stroke="#15171A" stroke-width="1.6"/><text x="50" y="14" font-size="9" font-weight="800" text-anchor="middle" fill="#15171A">N</text><text x="88" y="53" font-size="6" text-anchor="middle" fill="#15171A">E</text><text x="50" y="94" font-size="6" text-anchor="middle" fill="#15171A">S</text><text x="12" y="53" font-size="6" text-anchor="middle" fill="#15171A">W</text>' });
      const inner = h('div', {}, h('svg', { viewBox: '0 0 100 100', html: '<polygon points="50,20 56,50 44,50" fill="#F96B14"/><polygon points="50,80 56,50 44,50" fill="#15171A"/><circle cx="50" cy="50" r="3" fill="#fff" stroke="#15171A"/>' }));
      const outer = h('div', { style: 'transition:transform 1.4s cubic-bezier(.2,.9,.2,1)' }, inner);
      const cp = h('div', { class: 'cp' }, [nsv, outer]);
      const col = h('div', { class: 'col', style: 'top:42cqh' });
      const seg = h('div', { class: 'seg' }), sg = []; for (let i = 0; i < 20; i++) { const e = h('i'); seg.append(e); sg.push(e); }
      const t1 = h('div', { style: 'font-size:5.4cqh;font-weight:800' }), t2 = h('div', { style: 'font-size:3.2cqh;opacity:.65;margin-top:.8cqh' }), t3 = h('div', { style: 'font-size:3.2cqh;color:#A45349;margin-top:.8cqh' });
      col.append(t1, seg, t2, t3);
      root.append(tm, bars, lb, cp, col);
      let m12 = ctx.store.m12 || 0, um = ctx.store.um || 0, spin = ctx.store.spin || 0;
      ctx.tap(tm, () => { ctx.store.m12 = m12 ^= 1; ctx.vib(); });
      ctx.tap(col, () => { ctx.store.um = um = (um + 1) % 3; ctx.vib(); });
      ctx.tap(cp, () => { ctx.store.spin = spin += 360; outer.style.transform = `rotate(${spin}deg)`; ctx.vib(); });
      outer.style.transform = `rotate(${spin}deg)`;
      return {
        tick(s) {
          tm.textContent = T12(s, m12);
          bi.forEach((b, i) => { const c = i < s.h24 ? '#15171A' : i === s.h24 ? '#F96B14' : '#d4d6da'; if (b._c !== c) { b._c = c; b.style.background = c; } });
          inner.style.transform = `rotate(${s.tilt * 35 + Math.sin(s.t * .7) * 4}deg)`;
          const on = Math.round(s.bat * 20), hot = TC(s.temp, '#F96B14');
          sg.forEach((e, i) => { e.style.background = i < on ? (s.lowBat ? '#e0392b' : hot) : '#d7d9de'; e.style.transform = s.charging && i === on ? `scaleY(${.5 + .5 * Math.abs(Math.sin(s.t * s.watts / 5))})` : ''; });
          t1.textContent = um === 0 ? `海拔 ${s.batPct}%` : um === 1 ? `功率 ${s.watts.toFixed(1)}W` : ETA(s);
          t2.textContent = `${s.month}/${s.day} ${s.weekZh} · 电池 ${s.temp.toFixed(1)}°C`;
          const sm = 17 * 60 + 42 - (s.h24 * 60 + s.m); t3.textContent = sm > 0 ? `日落 17:42 · 还有 ${Math.floor(sm / 60)}小时${sm % 60}分` : '日落已过 · 记得补水 250ml';
          root.style.filter = NIGHT(s);
        },
      };
    },
  });

  /* ===== 53 fold-fridge-duo : fridge door + interior ===== */
  VD.register({
    id: 'fold-fridge-duo',
    name: '复古冰箱 · 双屏冰门',
    mount(root, ctx) {
      VD.css('fold-fridge-duo', `
        .f-fold-fridge-duo{background:#3B3E31;color:#3B3E31;font-family:${F.display};perspective:200cqw}
        .f-fold-fridge-duo .pn{position:absolute;top:3cqh;height:94cqh;width:47cqw;border-radius:3cqh;overflow:hidden}
        .f-fold-fridge-duo .dr{left:2cqw;background:linear-gradient(160deg,#F1EFE8,#E3E0D6);transform-origin:left center;transition:transform .6s cubic-bezier(.3,1.3,.5,1);box-shadow:0 1cqh 3cqh rgba(0,0,0,.4)}
        .f-fold-fridge-duo .in{left:51cqw;background:#F8F7F3}
        .f-fold-fridge-duo .hdl{position:absolute;right:3.2cqw;top:14cqh;width:2cqw;height:46cqh;border-radius:2cqh;background:linear-gradient(90deg,#9a9c92,#f2f2ee 45%,#8d8f85)}
        .f-fold-fridge-duo .tm{position:absolute;left:3.6cqw;top:12cqh;font-size:30cqh;font-weight:800;letter-spacing:-.05em;color:#6D7B3B;line-height:1}
        .f-fold-fridge-duo .bd{position:absolute;left:3.6cqw;top:6cqh;font-size:3cqh;letter-spacing:.3em;font-weight:700}
        .f-fold-fridge-duo .sh{position:absolute;left:0;right:0;height:1.2cqh;background:#d9d6cb}
        .f-fold-fridge-duo .bt{position:absolute;left:4cqw;top:12cqh;width:9cqh;height:36cqh;border:.7cqh solid #6D7B3B;border-radius:2.4cqh 2.4cqh 1.4cqh 1.4cqh;overflow:hidden;background:#fff}
        .f-fold-fridge-duo .bt div{position:absolute;left:0;right:0;bottom:0;background:#6D7B3B;transition:height .8s}
        .f-fold-fridge-duo .nt{position:absolute;right:3cqw;top:9cqh;width:19cqw;padding:2cqh 1.2cqw;background:#F5E7A8;transform:rotate(2.5deg);font-size:4cqh;box-shadow:0 .6cqh 1.2cqh rgba(0,0,0,.15)}
        .f-fold-fridge-duo .nt:before{content:"";position:absolute;left:50%;top:-1.4cqh;width:3cqh;height:3cqh;margin-left:-1.5cqh;border-radius:50%;background:#6D7B3B}
        .f-fold-fridge-duo .lt{position:absolute;inset:0;background:radial-gradient(60% 50% at 50% 0,rgba(255,250,220,.9),transparent)}
      `);
      const tm = h('div', { class: 'tm' }, '00:00'), dt = h('div', { style: 'position:absolute;left:3.8cqw;top:50cqh;font-size:4.6cqh;font-weight:600' });
      const st = h('div', { style: 'position:absolute;left:3.8cqw;bottom:6cqh;font-size:3.6cqh;opacity:.7' });
      const dr = h('div', { class: 'pn dr' }, [h('div', { class: 'bd' }, 'VOLT · DOCK'), tm, dt, st, h('div', { class: 'hdl' })]);
      const lt = h('div', { class: 'lt' }), fill = h('div', {}), bt = h('div', { class: 'bt' }, fill);
      const rd = h('div', { style: 'position:absolute;left:16cqw;top:14cqh;font-size:12cqh;font-weight:800;color:#6D7B3B;line-height:1' }), rs = h('div', { style: 'position:absolute;left:16cqw;top:30cqh;font-size:3.6cqh;line-height:1.5' });
      const nt = h('div', { class: 'nt' }), th = h('div', { style: 'position:absolute;left:4cqw;top:68cqh;font-size:3.6cqh;font-weight:700' }), mu = h('div', { style: 'position:absolute;left:4cqw;top:80cqh;font-size:3.6cqh;opacity:.7' });
      const inn = h('div', { class: 'pn in' }, [lt, h('div', { class: 'sh', style: 'top:52cqh' }), h('div', { class: 'sh', style: 'top:62cqh;display:none' }), bt, rd, rs, nt, th, mu]);
      root.append(dr, inn);
      let m12 = ctx.store.m12 || 0, rm = ctx.store.rm || 0, dm = ctx.store.dm || 0;
      ctx.tap(dr, () => { ctx.store.m12 = m12 ^= 1; dr.style.transform = 'rotateY(-24deg)'; setTimeout(() => (dr.style.transform = ''), 650); ctx.vib(); });
      ctx.tap(bt, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); });
      ctx.tap(nt, () => { ctx.store.dm = dm = (dm + 1) % 3; nt.style.transform = 'rotate(-3deg) scale(1.05)'; setTimeout(() => (nt.style.transform = ''), 250); ctx.vib(); });
      nt.style.transition = 'transform .3s';
      return {
        tick(s) {
          tm.textContent = T12(s, m12);
          dt.textContent = `${s.month}月${s.day}日 ${s.weekZh}`;
          st.textContent = s.charging ? `冷链运行 · ${s.watts.toFixed(1)}W` : s.lowBat ? '库存告急 · 请接电' : '断电保鲜中';
          fill.style.height = s.batPct + '%'; fill.style.background = s.lowBat ? '#e0392b' : TC(s.temp, '#6D7B3B');
          lt.style.opacity = s.charging ? .55 + .35 * Math.sin(s.t * (1.5 + s.watts / 10)) : .15;
          rd.textContent = rm === 0 ? s.batPct + '%' : rm === 1 ? s.watts.toFixed(1) + 'W' : (s.charging ? s.etaMin + '分' : '--');
          rs.innerHTML = '';
          rs.textContent = (rm === 0 ? '库存 · 电量' : rm === 1 ? '制冷功率' : '补货时间') + '\n' + ETA(s);
          rs.style.whiteSpace = 'pre';
          nt.textContent = dm === 0 ? `闹钟 ${s.alarm}` : dm === 1 ? `${s.weather.c} ${s.weather.t}°C` : `第 ${s.dow || 7} 天 · ${s.unread} 条未读`;
          th.textContent = `冷藏 ${s.temp.toFixed(1)}°C`; th.style.color = TC(s.temp, '#3B3E31');
          mu.textContent = s.music ? `♪ ${s.track.title}` : '— 无声 —';
          root.style.filter = NIGHT(s);
        },
      };
    },
  });

  /* ===== 54 fold-kaxia-duo : quilted leather + card stack ===== */
  VD.register({
    id: 'fold-kaxia-duo',
    name: '卡匣 · 菱格卡包',
    mount(root, ctx) {
      VD.css('fold-kaxia-duo', `
        .f-fold-kaxia-duo{background:#191512;color:#191512;font-family:${F.serif}}
        .f-fold-kaxia-duo .pn{position:absolute;top:3cqh;height:94cqh;width:47cqw;border-radius:3cqh;overflow:hidden;background-color:#1d1815;background-image:repeating-linear-gradient(45deg,transparent 0 3.2cqh,rgba(200,168,116,.16) 3.2cqh 3.3cqh),repeating-linear-gradient(-45deg,transparent 0 3.2cqh,rgba(200,168,116,.16) 3.2cqh 3.3cqh);box-shadow:inset 0 0 6cqh #000}
        .f-fold-kaxia-duo .cd{position:absolute;border-radius:2cqh;box-shadow:0 1.4cqh 3cqh rgba(0,0,0,.55);transition:transform .7s cubic-bezier(.3,1.2,.4,1),z-index 0s .25s;overflow:hidden}
        .f-fold-kaxia-duo .cd:after{content:"";position:absolute;inset:1.2cqh;border:1px dashed rgba(200,168,116,.8);border-radius:1.2cqh;pointer-events:none}
        .f-fold-kaxia-duo .sh{position:absolute;top:0;bottom:0;width:30%;left:-40%;background:linear-gradient(100deg,transparent,rgba(255,255,255,.35),transparent);pointer-events:none}
      `);
      const par = h('div', { class: 'cd', style: 'left:3.5cqw;top:14cqh;width:40cqw;height:66cqh;background:#F5EFE4;transform:rotate(-2.5deg)' });
      const tm = h('div', { style: 'position:absolute;left:3cqw;top:11cqh;font-size:32cqh;letter-spacing:-.04em;font-weight:600;line-height:1' }, '00:00');
      const pd = h('div', { style: 'position:absolute;left:3.4cqw;top:6cqh;font-size:2.8cqh;letter-spacing:.35em;color:#8a6f3c' }, 'KAXIA · 随手亮码');
      const pt = h('div', { style: 'position:absolute;left:3.4cqw;bottom:6cqh;font-size:4cqh' });
      par.append(tm, pd, pt);
      const mk = (bg, fg, st) => h('div', { class: 'cd', style: `left:6cqw;top:12cqh;width:35cqw;height:44cqh;background:${bg};color:${fg};${st || ''}` });
      const c0 = mk('#425A55', '#F5EFE4'), c1 = mk('#C8A874', '#191512'), c2 = mk('#F5EFE4', '#191512');
      const cards = [c0, c1, c2];
      const mkT = (c, a, b) => { const x = h('div', { style: 'position:absolute;left:2.4cqw;top:4cqh;font-size:2.8cqh;letter-spacing:.3em;opacity:.75' }, a), y = h('div', { style: 'position:absolute;left:2.4cqw;top:12cqh;font-size:12cqh;font-weight:600;line-height:1' }), z = h('div', { style: 'position:absolute;left:2.4cqw;bottom:5cqh;font-size:3.4cqh' }); c.append(x, y, z); return [y, z]; };
      const [y0, z0] = mkT(c0, '储值卡 · 电量'), [y1, z1] = mkT(c1, '日程卡'), [y2, z2] = mkT(c2, '音乐卡');
      const sh = h('div', { class: 'sh' }); c0.append(sh);
      const chip = h('div', { style: 'position:absolute;right:2.4cqw;top:4cqh;width:6cqh;height:4.6cqh;border-radius:.8cqh;background:linear-gradient(135deg,#e6cf9d,#a8854a)' }); c0.append(chip);
      const L = h('div', { class: 'pn', style: 'left:2cqw' }, par), R = h('div', { class: 'pn', style: 'left:51cqw' }, [c2, c1, c0]);
      root.append(L, R);
      let top = ctx.store.top || 0, m12 = ctx.store.m12 || 0;
      const place = () => cards.forEach((c, i) => { const p = (i - top + 3) % 3; c.style.transform = `translate(${p * 2.6}cqw,${p * 7}cqh) rotate(${p * 2.5 - 2}deg)`; c.style.zIndex = 3 - p; });
      place();
      ctx.tap(R, () => { ctx.store.top = top = (top + 1) % 3; place(); ctx.vib(); });
      ctx.tap(par, () => { ctx.store.m12 = m12 ^= 1; par.style.transform = 'rotate(.5deg) translateY(-1.5cqh)'; setTimeout(() => (par.style.transform = 'rotate(-2.5deg)'), 260); ctx.vib(); });
      return {
        tick(s) {
          tm.textContent = T12(s, m12); pt.textContent = `${s.month}月${s.day}日 ${s.weekZh} · ${s.weather.c} ${s.weather.t}°`;
          y0.textContent = s.batPct + '%'; z0.textContent = s.charging ? `${s.watts.toFixed(1)}W · ${ETA(s)}` : s.lowBat ? '余额不足' : '未充电';
          c0.style.background = s.lowBat ? '#7a2b24' : TC(s.temp, '#425A55') === '#425A55' ? '#425A55' : TC(s.temp, '#425A55');
          y1.textContent = s.alarm; z1.textContent = `闹钟 · ${s.unread} 条待办`;
          y2.textContent = s.music ? '♪' : '‖'; z2.textContent = s.music ? `${s.track.title} · ${s.track.artist}` : '已暂停';
          const sp = s.charging ? 3 + s.watts / 4 : 0.3;
          sh.style.left = ((s.t * sp * 12) % 220 - 60) + '%'; sh.style.opacity = s.charging ? 1 : 0;
          chip.style.opacity = .5 + .5 * s.bat;
          root.style.filter = NIGHT(s);
        },
      };
    },
  });

  /* ===== 55 web-krono : sandwich type + vinyl ===== */
  VD.register({
    id: 'web-krono',
    name: '声学黑胶 · KRONO 唱盘',
    mount(root, ctx) {
      VD.css('web-krono', `
        .f-web-krono{--bg:#0E0E10;--fg:#F4F1EA;--ac:#DFB958;background:var(--bg);color:var(--fg);font-family:${F.display};transition:background 1.2s,color 1.2s}
        .f-web-krono.day{--bg:#F4F1EA;--fg:#0E0E10;--ac:#a67f1f}
        .f-web-krono .tm{position:absolute;left:3cqw;top:20cqh;font-size:56cqh;font-weight:800;letter-spacing:-.06em;line-height:1;white-space:nowrap}
        .f-web-krono .ol{color:transparent;-webkit-text-stroke:.35cqh var(--ac);z-index:3;pointer-events:none}
        .f-web-krono .rc{position:absolute;right:-16cqh;top:-4cqh;width:112cqh;height:112cqh;z-index:2}
        .f-web-krono .rc svg{width:100%;height:100%}
        .f-web-krono .lb{position:absolute;left:4cqw;font-size:3cqh;letter-spacing:.35em;z-index:4}
        .f-web-krono .wv{position:absolute;left:0;bottom:0;width:100%;height:20cqh;z-index:1}
        .f-web-krono .arm{position:absolute;right:3cqw;top:4cqh;width:20cqh;height:62cqh;z-index:4;transform-origin:50% 8%;transition:transform 1s}
      `);
      let g = '<defs><radialGradient id="kv" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#26262a"/><stop offset="1" stop-color="#050506"/></radialGradient></defs><circle cx="100" cy="100" r="98" fill="url(#kv)"/>';
      for (let r = 40; r < 96; r += 3.2) g += `<circle cx="100" cy="100" r="${r}" fill="none" stroke="#fff" stroke-opacity="${.04 + (r % 9) * .006}" stroke-width=".4"/>`;
      g += '<path d="M100 2 A98 98 0 0 1 198 100" stroke="#fff" stroke-opacity=".12" fill="none" stroke-width="3"/><circle cx="100" cy="100" r="34" fill="#DFB958"/><circle cx="100" cy="100" r="2.5" fill="#0E0E10"/>';
      const gs = h('svg', { viewBox: '0 0 200 200', html: g });
      const lab = h('text', { x: 100, y: 96, 'text-anchor': 'middle', 'font-size': 6, 'font-weight': 800, fill: '#0E0E10', 'letter-spacing': 1.5 }, 'KRONO'); const lab2 = h('text', { x: 100, y: 118, 'text-anchor': 'middle', 'font-size': 5, fill: '#0E0E10' }, ''); gs.append(lab, lab2);
      const disc = h('div', { style: 'position:absolute;inset:0' }, gs);
      const rc = h('div', { class: 'rc' }, disc);
      const arm = h('div', { class: 'arm', html: '<svg viewBox="0 0 20 62" style="width:100%;height:100%"><line x1="10" y1="5" x2="10" y2="48" stroke="#DFB958" stroke-width="1.6" stroke-linecap="round"/><rect x="6" y="46" width="8" height="12" rx="1.5" fill="#DFB958"/><circle cx="10" cy="5" r="4" fill="#F4F1EA" stroke="#DFB958"/></svg>' });
      const tm = h('div', { class: 'tm' }, '00:00'), ol = h('div', { class: 'tm ol' }, '00:00');
      const lb1 = h('div', { class: 'lb', style: 'top:6cqh' }), lb2 = h('div', { class: 'lb', style: 'bottom:24cqh;opacity:.7' });
      const wp = h('path', { fill: 'none', stroke: '#DFB958', 'stroke-width': .8 }), wp2 = h('path', { fill: '#DFB958', 'fill-opacity': .12 });
      const wv = h('svg', { class: 'wv', viewBox: '0 0 200 20', preserveAspectRatio: 'none' }, [wp2, wp]);
      root.append(tm, rc, ol, arm, wv, lb1, lb2);
      let spin = ctx.store.spin !== false, sec = !!ctx.store.sec, ang = 0, last = 0;
      ctx.tap(rc, () => { ctx.store.spin = spin = !spin; ctx.vib(); });
      ctx.tap(tm, () => { ctx.store.sec = sec = !sec; ctx.vib(); });
      return {
        tick(s) {
          const dt = last ? Math.min(.1, s.t - last) : 0; last = s.t;
          const v = !spin ? 0 : s.music ? 33 * 2.4 : s.charging ? 20 : 6; ang = (ang + v * dt) % 360; disc.style.transform = `rotate(${ang}deg)`;
          const txt = sec ? `${s.hh}:${s.mi}.${s.ss}` : `${s.hh}:${s.mi}`; tm.textContent = txt; ol.textContent = txt; tm.style.fontSize = ol.style.fontSize = sec ? '46cqh' : '56cqh';
          const day = s.dayFrac > .3 && s.dayFrac < .75 && !s.night; root.classList.toggle('day', day);
          arm.style.transform = `rotate(${spin ? 8 + s.bat * 26 : -8}deg)`;
          lab2.textContent = `${s.batPct}% SIDE A`;
          lb1.textContent = `KRONO · ${s.weekEn} ${pad(s.month)}.${pad(s.day)}`;
          lb2.textContent = s.music ? `NOW SPINNING — ${s.track.title} / ${s.track.artist}` : `${s.charging ? `CHARGING ${s.watts.toFixed(1)}W` : 'STANDBY'} · ${s.temp.toFixed(1)}°C`;
          lb2.style.color = TC(s.temp, '');
          const amp = s.music ? 6 : s.charging ? 2 + s.watts / 8 : .8, sp = s.music ? 3 : 1 + s.watts / 12; let d = '';
          for (let i = 0; i <= 80; i++) { const x = i * 2.5, y = 12 - s.bat * 2 + Math.sin(i * .3 + s.t * sp) * amp * .5 + Math.sin(i * .11 - s.t * sp * .6) * amp * .5; d += (i ? 'L' : 'M') + x.toFixed(1) + ' ' + y.toFixed(2); }
          wp.setAttribute('d', d); wp2.setAttribute('d', d + 'L200 20L0 20Z');
          root.style.filter = NIGHT(s);
        },
      };
    },
  });

  /* ===== 56 saas-meridian : organic bento ===== */
  VD.register({
    id: 'saas-meridian',
    name: '温室农艺台 · Meridian 面板',
    mount(root, ctx) {
      VD.css('saas-meridian', `
        .f-saas-meridian{background:#E9E6DD;color:#2B3022;font-family:${F.sans};display:grid;grid-template-columns:7fr 5fr 3.4fr;grid-template-rows:19cqh 1fr .6fr;gap:1.6cqh 1cqw;padding:2.4cqh 1.6cqw}
        .f-saas-meridian>div{position:relative;overflow:hidden}
        .f-saas-meridian .top{grid-column:1/-1;background:#2F3426;color:#EDEBE2;border-radius:2cqh 2cqh 11cqh 2cqh;display:flex;align-items:center;padding:0 3cqw;gap:2cqw;font-size:3.6cqh}
        .f-saas-meridian .top b{font-size:6.4cqh;letter-spacing:-.02em}.f-saas-meridian .top .lm{margin-left:auto;margin-right:6cqw;color:#E4F222;font-family:${F.mono}}
        .f-saas-meridian .tmb{grid-row:2/4;background:#F7F5EF;border-radius:2cqh;padding:2cqh 1.6cqw}
        .f-saas-meridian .tm{font-size:30cqh;font-weight:700;letter-spacing:-.06em;line-height:1;margin-top:5cqh;color:#2F3426}
        .f-saas-meridian .wvb{background:#F7F5EF repeating-linear-gradient(135deg,transparent 0 1.2cqh,rgba(47,52,38,.09) 1.2cqh 1.3cqh);border-radius:2cqh}
        .f-saas-meridian .wvb svg{position:absolute;inset:0;width:100%;height:100%}
        .f-saas-meridian .tp{background:#2F3426;color:#EDEBE2;border-radius:2cqh;padding:1.6cqh 1cqw}
        .f-saas-meridian .tl{grid-column:2/4;background:#F7F5EF;border-radius:2cqh 5cqh 2cqh 2cqh;padding:1.4cqh 1.4cqw}
        .f-saas-meridian small{font-size:2.8cqh;letter-spacing:.14em;opacity:.6;display:block}
        .f-saas-meridian .seg{position:absolute;left:1.4cqw;right:1.4cqw;bottom:2cqh;height:5cqh;display:flex;gap:.3cqw}
        .f-saas-meridian .seg i{display:block;border-radius:1cqh;background:#d9d6c9;font-style:normal;font-size:2.6cqh;padding:1.2cqh .5cqw;white-space:nowrap}
      `);
      const top = h('div', { class: 'top' }, [h('b', {}, 'Meridian'), h('span', { style: 'opacity:.7' }, '温室 03 号 · 番茄 B 区')]);
      const lm = h('span', { class: 'lm' }), top2 = h('span', { style: 'font-size:3.4cqh;opacity:.8' }); top.append(lm, top2);
      const tm = h('div', { class: 'tm' }, '00:00'), dsm = h('small', {}, ''), tmb = h('div', { class: 'tmb' }, [dsm, tm]);
      const stat = h('div', { style: 'position:absolute;left:1.6cqw;bottom:2.4cqh;font-size:4.2cqh;font-weight:600' }); tmb.append(stat);
      const line = h('polyline', { fill: 'none', stroke: '#2F3426', 'stroke-width': .6 }), area = h('polygon', { fill: '#E4F222', 'fill-opacity': .75 });
      const wl = h('small', { style: 'position:absolute;left:1.2cqw;top:1.6cqh;z-index:2' });
      const wvb = h('div', { class: 'wvb' }, [h('svg', { viewBox: '0 0 100 60', preserveAspectRatio: 'none' }, [area, line]), wl]);
      const tpv = h('b', { style: 'font-size:11cqh;color:#E4F222;font-weight:600;letter-spacing:-.04em;display:block;margin-top:2cqh' }), tpl = h('small', {});
      const tp = h('div', { class: 'tp' }, [tpl, tpv]);
      const tl = h('div', { class: 'tl' }, h('small', {}, '农艺时间轴 · 今日'));
      const names = [['育苗', 25], ['生长', 35], ['开花', 20], ['采收', 20]], segs = h('div', { class: 'seg' }), sg = [];
      names.forEach(([n, w]) => { const e = h('i', { style: `width:${w}%` }, n); segs.append(e); sg.push(e); });
      const mk = h('div', { style: 'position:absolute;top:6.5cqh;bottom:1.4cqh;width:.5cqw;background:#E4F222;border:1px solid #2F3426;border-radius:1cqh;transition:left .5s' });
      tl.append(segs, mk);
      root.append(top, tmb, wvb, tp, tl);
      let m12 = ctx.store.m12 || 0, wm = ctx.store.wm || 0, dm = ctx.store.dm || 0;
      ctx.tap(tm, () => { ctx.store.m12 = m12 ^= 1; ctx.vib(); });
      ctx.tap(wvb, () => { ctx.store.wm = wm = (wm + 1) % 3; ctx.vib(); });
      ctx.tap(dsm, () => { ctx.store.dm = dm = (dm + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          lm.textContent = `${s.batPct}% · ${s.charging ? s.watts.toFixed(1) + 'W' : 'OFF'}`; top2.textContent = `${s.weather.c} ${s.weather.t}°C · ${s.unread} 条告警`;
          const wk = Math.ceil((s.date - new Date(s.year, 0, 1)) / 6048e5);
          dsm.textContent = dm === 0 ? `${s.year}.${pad(s.month)}.${pad(s.day)} ${s.weekZh}` : dm === 1 ? `第 ${wk} 周 · 生长第 ${40 + wk} 天` : `${s.weekEn} · ${s.monthEn} ${s.day}`;
          tm.textContent = T12(s, m12); stat.textContent = ETA(s) === '未充电' ? '电源离线 · 低功耗' : ETA(s);
          const amp = s.charging ? 4 + s.watts / 3 : 1.5, sp = 1 + s.watts / 6, base = 52 - s.bat * 36; let p = '';
          for (let i = 0; i <= 40; i++) { const x = i * 2.5; p += `${x},${(base + Math.sin(i * .35 + s.t * sp) * amp + (s.music ? Math.sin(i * 1.3 + s.t * 5) * 1.5 : 0)).toFixed(2)} `; }
          line.setAttribute('points', p); area.setAttribute('points', p + '100,60 0,60');
          wl.textContent = wm === 0 ? `电量曲线 ${s.batPct}%` : wm === 1 ? `功率波形 ${s.watts.toFixed(1)}W` : `棚温 ${s.temp.toFixed(1)}°C`;
          tpl.textContent = '棚温'; tpv.textContent = s.temp.toFixed(1) + '°'; tpv.style.color = s.temp >= 40 ? '#ff6a55' : s.temp >= 36 ? '#ffb347' : '#E4F222';
          mk.style.left = `calc(1.4cqw + ${s.dayFrac} * (100% - 2.8cqw))`;
          sg.forEach((e, i) => { const a = names.slice(0, i).reduce((x, y) => x + y[1], 0) / 100, b = a + names[i][1] / 100, on = s.dayFrac >= a && s.dayFrac < b; e.style.background = on ? '#2F3426' : '#d9d6c9'; e.style.color = on ? '#E4F222' : ''; });
          root.style.filter = NIGHT(s);
        },
      };
    },
  });

  /* ===== 57 saas-relay : sankey power flow ===== */
  VD.register({
    id: 'saas-relay',
    name: '循环材料分析 · RELAY 流向',
    mount(root, ctx) {
      VD.css('saas-relay', `
        .f-saas-relay{background:#DDE6E3;color:#343135;font-family:${F.sans}}
        .f-saas-relay .pl{position:absolute;left:0;top:0;bottom:0;width:36cqw;background:#1E5F58;color:#DFEE58;clip-path:polygon(0 0,100% 0,88% 100%,0 100%)}
        .f-saas-relay .t{position:absolute;left:3.6cqw;font-size:40cqh;font-weight:800;letter-spacing:-.06em;line-height:.86}
        .f-saas-relay .mt{position:absolute;left:3.6cqw;font-size:3.2cqh;letter-spacing:.14em;color:#DDE6E3}
        .f-saas-relay svg.sk{position:absolute;left:36cqw;top:0;width:64cqw;height:100cqh}
      `);
      const mkp = (a) => h('path', a);
      const defs = h('defs', { html: '<linearGradient id="rl-g" x1="0" x2="1"><stop offset="0" stop-color="#1E5F58" stop-opacity=".85"/><stop offset="1" stop-color="#1E5F58" stop-opacity=".35"/></linearGradient>' });
      const bands = [mkp({ fill: 'url(#rl-g)' }), mkp({ fill: '#DFEE58', 'fill-opacity': .9 }), mkp({ fill: '#c9aa8a', 'fill-opacity': .7 }), mkp({ fill: '#343135', 'fill-opacity': .55 })];
      const lines = [0, 1, 2].map((i) => mkp({ fill: 'none', stroke: i === 0 ? '#DFEE58' : '#343135', 'stroke-width': .5, 'stroke-dasharray': '2 3' }));
      const nodes = [[6, 6], [46, 6], [84, 6]].map(() => h('rect', { width: 3.5, rx: .8, fill: '#343135' }));
      const mkT = (x, a) => h('text', Object.assign({ x, 'font-size': 3.4, fill: '#343135', 'font-weight': 700 }, a));
      const tIn = mkT(4, {}), tMid = mkT(40, {}), tR = [0, 1, 2].map(() => mkT(90, { 'text-anchor': 'start' }));
      const tS = mkT(4, { 'font-size': 2.7, opacity: .6 });
      const sk = h('svg', { class: 'sk', viewBox: '0 0 132 90', preserveAspectRatio: 'none' }, [defs, ...bands, ...lines, ...nodes, tIn, tMid, ...tR, tS]);
      const tH = h('div', { class: 't', style: 'top:6cqh' }, '00'), tM = h('div', { class: 't', style: 'top:44cqh;color:#DDE6E3' }, '00');
      const m1 = h('div', { class: 'mt', style: 'top:92cqh' });
      const pl = h('div', { class: 'pl' }, [tH, tM, m1]);
      root.append(pl, sk);
      let m12 = ctx.store.m12 || 0, vm = ctx.store.vm || 0;
      ctx.tap(pl, () => { ctx.store.m12 = m12 ^= 1; ctx.vib(); });
      ctx.tap(sk, () => { ctx.store.vm = vm = (vm + 1) % 3; ctx.vib(); });
      const band = (x0, a0, b0, x1, a1, b1) => { const xm = (x0 + x1) / 2; return `M${x0} ${a0}C${xm} ${a0},${xm} ${a1},${x1} ${a1}L${x1} ${b1}C${xm} ${b1},${xm} ${b0},${x0} ${b0}Z`; };
      const mid = (a, b, x0, x1) => { const m0 = (a[0] + a[1]) / 2, m1_ = (b[0] + b[1]) / 2, xm = (x0 + x1) / 2; return `M${x0} ${m0}C${xm} ${m0},${xm} ${m1_},${x1} ${m1_}`; };
      return {
        tick(s) {
          const hr = m12 ? pad(s.h12) : s.hh; tH.textContent = hr; tM.textContent = s.mi;
          m1.textContent = `RELAY · ${s.weekEn} ${pad(s.month)}.${pad(s.day)} · ${m12 ? s.p : '24H'}`;
          const W = s.watts, on = s.charging;
          const T = on ? clamp(W * 1.4, 14, 44) : 8;          // inbound thickness
          const sh = on ? [.8, .06 + Math.max(0, s.temp - 30) * .01, 0] : [0, 0, 1]; if (on) sh[2] = Math.max(.04, 1 - sh[0] - sh[1]);
          const th = sh.map((f) => Math.max(4.5, T * f)); const gap = 4.5, tot = th.reduce((x, y) => x + y, 0) + 2 * gap;
          const cy = 43, inA = cy - T / 2, inB = cy + T / 2;
          const mA0 = cy - T / 2, mB0 = cy + T / 2; // middle node span
          const ys = []; let y = cy - tot / 2; th.forEach((t) => { ys.push([y, y + t]); y += t + gap; });
          bands[0].setAttribute('d', band(9.5, inA, inB, 46, mA0, mB0)); bands[0].style.opacity = on ? 1 : .35;
          // middle -> right bands, split the mid span proportionally
          let cur = mA0; const spanT = mB0 - mA0;
          th.forEach((t, i) => { const part = on ? spanT * sh[i] : spanT; const a = cur, b = cur + part; cur = b; bands[i + 1].setAttribute('d', band(49.5, a, b, 84, ys[i][0], ys[i][1])); lines[Math.min(i, 2)].setAttribute('d', mid([a, b], ys[i], 49.5, 84)); lines[i].setAttribute('stroke-dashoffset', -(s.t * (4 + W)) % 5); lines[i].style.opacity = on || i === 2 ? .7 : 0; });
          nodes[0].setAttribute('x', 6); nodes[0].setAttribute('y', inA); nodes[0].setAttribute('height', T);
          nodes[1].setAttribute('x', 46); nodes[1].setAttribute('y', mA0); nodes[1].setAttribute('height', spanT);
          nodes[2].setAttribute('x', 84); nodes[2].setAttribute('y', ys[0][0]); nodes[2].setAttribute('height', ys[2][1] - ys[0][0]);
          const val = (f) => vm === 0 ? (W * f).toFixed(1) + ' W' : vm === 1 ? Math.round(f * 100) + '%' : (W * f * 24 / 1000).toFixed(2) + ' kWh';
          tIn.setAttribute('y', Math.max(9, inA - 3)); tIn.textContent = on ? `输入 ${val(1)}` : '未接入电源';
          tMid.setAttribute('y', Math.max(9, mA0 - 3)); tMid.textContent = on ? `转换 · ${s.temp.toFixed(1)}°C` : `电池供电 ${s.batPct}%`; tMid.setAttribute('fill', TC(s.temp, '#343135'));
          const lab = [`储能 ${on ? val(sh[0]) : '—'}`, `热损 ${on ? val(sh[1]) : '—'}`, `负载 ${on ? val(sh[2]) : (s.lowBat ? '低电量' : '待机')}`];
          tR.forEach((t, i) => { t.setAttribute('x', 90); t.setAttribute('y', ys[i][0] + (ys[i][1] - ys[i][0]) / 2 + 1.2); t.textContent = lab[i]; });
          tS.setAttribute('y', 86); tS.textContent = `${ETA(s)} · ${s.music ? '♪ ' + s.track.title : '无媒体'} · 点击切换 W / % / kWh`;
          bands[1].style.opacity = on && s.full ? .4 : .9;
          root.style.filter = NIGHT(s);
        },
      };
    },
  });
})();
