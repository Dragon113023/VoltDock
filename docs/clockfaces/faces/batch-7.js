/* batch-7: styles n=43..49 */
(function () {
  const { h, pad, clamp, F } = VD;
  const woy = (d) => { const t = new Date(d.getFullYear(), 0, 1); return Math.ceil(((d - t) / 864e5 + t.getDay() + 1) / 7); };
  const bt = (m, s) => (m === 0 ? s.batPct + '%' : m === 1 ? (s.charging ? s.watts.toFixed(1) + 'W' : '0W') : s.charging ? s.etaMin + '分' : '--');
  const btLab = ['电量', '功率', '满电'];
  const info = (s) => (s.charging ? `充电中 ${s.watts.toFixed(1)}W · 预计 ${s.etaMin} 分满` : s.lowBat ? `电量低 ${s.batPct}% · 请接入充电` : `未充电 · 电池 ${s.temp.toFixed(1)}°C`);
  const nightF = (root, s, f) => { root.style.filter = s.night ? f || 'sepia(1) hue-rotate(-40deg) saturate(1.4) brightness(.5)' : ''; };
  const T = (s, m) => (m ? `${pad(s.h12)}:${s.mi}` : `${s.hh}:${s.mi}`);
  const hot = (s) => s.temp >= 40;

  /* 43 街游记 — postcard / route */
  VD.register({
    id: 'jieyouji', name: '街游记 · 邮戳路线',
    mount(root, ctx) {
      VD.css('jieyouji', `
        .f-jieyouji{background:#f7f1e7;color:#361e15;font-family:${F.serif};
          background-image:linear-gradient(#361e1514 1px,transparent 1px),linear-gradient(90deg,#361e1514 1px,transparent 1px);background-size:5cqw 5cqw}
        .f-jieyouji .l{position:absolute;left:5cqw;top:9cqh;width:60cqw;height:82cqh}
        .f-jieyouji .dt{font:600 4.6cqh ${F.serif};letter-spacing:.2em;color:#d37517}
        .f-jieyouji .tm{position:absolute;top:10cqh;left:-.6cqw;font-size:56cqh;font-weight:900;letter-spacing:-.04em;line-height:1;white-space:nowrap}
        .f-jieyouji .tm i{color:#d37517;font-style:normal}
        .f-jieyouji .rt{position:absolute;left:0;bottom:3cqh;width:58cqw;height:4cqh}
        .f-jieyouji .rl{position:absolute;left:0;right:0;top:50%;height:0;border-top:.8cqh dashed #361e1555}
        .f-jieyouji .rf{position:absolute;left:0;top:50%;height:.8cqh;margin-top:-.4cqh;background:repeating-linear-gradient(90deg,#d37517 0 1.4cqh,transparent 1.4cqh 2.4cqh);background-size:2.4cqh 100%;animation:jyj 1s linear infinite;animation-duration:var(--sp,1s)}
        @keyframes jyj{to{background-position:2.4cqh 0}}
        .f-jieyouji .mk{position:absolute;top:50%;width:4cqh;height:4cqh;margin:-2cqh 0 0 -2cqh;border-radius:50%;background:#d37517;border:.7cqh solid #f7f1e7;box-shadow:0 0 0 .3cqh #d37517;transition:left .8s}
        .f-jieyouji .st{position:absolute;bottom:9.5cqh;left:0;font:500 3.3cqh ${F.sans}}
        .f-jieyouji .r{position:absolute;right:4cqw;top:7cqh;width:26cqw;height:86cqh}
        .f-jieyouji .pm{position:absolute;left:0;top:0;width:100%;height:60%;transition:transform .5s cubic-bezier(.3,1.6,.5,1)}
        .f-jieyouji .bg{position:absolute;bottom:0;left:0;right:0;border-top:1px solid #361e15;padding-top:2cqh}
        .f-jieyouji .bg b{font-size:15cqh;font-weight:800;line-height:1;color:#361e15}
        .f-jieyouji .bg span{font:500 3cqh ${F.sans};letter-spacing:.2em;color:#8a6a4f;margin-left:1cqw}`);
      const dt = h('div', { class: 'dt' }), tm = h('div', { class: 'tm' });
      const rf = h('div', { class: 'rf' }), mk = h('div', { class: 'mk' }), st = h('div', { class: 'st' });
      const rt = h('div', { class: 'rt' }, [h('div', { class: 'rl' }), rf, mk]);
      const svg = h('svg', { viewBox: '0 0 100 100', class: 'pm', style: 'overflow:visible' });
      svg.innerHTML = `<g transform="rotate(-9 50 50)" fill="none" stroke="#d37517"><circle cx="50" cy="50" r="44" stroke-width="1.6"/><circle cx="50" cy="50" r="37" stroke-width=".6"/><path d="M-30 40q8-5 16 0t16 0t16 0M-30 52q8-5 16 0t16 0t16 0M-30 64q8-5 16 0t16 0t16 0" transform="translate(70 -4)" stroke-width="1.2"/></g>`;
      const pt = h('text', { x: 50, y: 40, 'text-anchor': 'middle', 'font-size': 7, fill: '#d37517', 'font-family': F.sans, 'letter-spacing': 1.5, transform: 'rotate(-9 50 50)' }, 'CITY WALK');
      const pd = h('text', { x: 50, y: 56, 'text-anchor': 'middle', 'font-size': 13, 'font-weight': 800, fill: '#d37517', 'font-family': F.serif, transform: 'rotate(-9 50 50)' });
      const pw = h('text', { x: 50, y: 68, 'text-anchor': 'middle', 'font-size': 6, fill: '#d37517', 'font-family': F.sans, transform: 'rotate(-9 50 50)' });
      svg.append(pt, pd, pw);
      const bv = h('b'), bl = h('span');
      const bg = h('div', { class: 'bg' }, [bv, bl]);
      root.append(h('div', { class: 'l' }, [dt, tm, st, rt]), h('div', { class: 'r' }, [svg, bg]));
      let f12 = ctx.store.f12 || 0, dm = ctx.store.dm || 0, bm = ctx.store.bm || 0;
      ctx.tap(tm, () => { ctx.store.f12 = f12 = 1 - f12; ctx.vib(); });
      ctx.tap(dt, () => { ctx.store.dm = dm = (dm + 1) % 3; });
      ctx.tap(bg, () => { ctx.store.bm = bm = (bm + 1) % 3; });
      ctx.tap(svg, () => { svg.style.transform = 'scale(1.25) rotate(14deg)'; setTimeout(() => (svg.style.transform = ''), 160); });
      return {
        tick(s) {
          dt.textContent = dm === 0 ? `${s.month}月${s.day}日 ${s.weekZh}` : dm === 1 ? `${s.year} · 第 ${woy(s.date)} 周` : `${s.monthEn} ${pad(s.day)} · ${s.weekEn}`;
          tm.innerHTML = T(s, f12).replace(':', '<i>:</i>');
          mk.style.left = s.batPct + '%'; rf.style.width = s.batPct + '%';
          rf.style.animationPlayState = s.charging ? 'running' : 'paused';
          rf.style.setProperty('--sp', (1.6 - clamp(s.watts / 30, 0, 1) * 1.2).toFixed(2) + 's');
          mk.style.background = s.lowBat || hot(s) ? '#c0392b' : '#d37517';
          st.textContent = info(s);
          pd.textContent = `${s.hh}:${s.mi}`; pw.textContent = `${s.monthEn} ${pad(s.day)}`;
          bv.textContent = bt(bm, s); bl.textContent = btLab[bm] + ' · ' + s.temp.toFixed(1) + '°C';
          root.style.background = `hsl(${36 - s.dayFrac * 0 + (s.dayFrac > .75 || s.dayFrac < .25 ? -4 : 0)},${s.dayFrac > .75 || s.dayFrac < .25 ? 38 : 50}%,${s.dayFrac > .75 || s.dayFrac < .25 ? 90 : 94}%)`;
          nightF(root, s);
        },
      };
    },
  });

  /* 44 返场现场 — gig ticket */
  VD.register({
    id: 'fanchang', name: '返场现场 · 演出票根',
    mount(root, ctx) {
      VD.css('fanchang', `
        .f-fanchang{background:linear-gradient(170deg,#dfff4c 0%,#eef9a8 55%,#e8defe 100%);font-family:${F.display};color:#f4f5f2}
        .f-fanchang .tk{position:absolute;left:4cqw;top:9cqh;width:92cqw;height:82cqh;background:#2728f8;border-radius:2cqh;box-shadow:0 2cqh 5cqh #2728f855;
          -webkit-mask:radial-gradient(circle at 76% 0,#0000 2.4cqh,#000 2.5cqh),radial-gradient(circle at 76% 100%,#0000 2.4cqh,#000 2.5cqh);-webkit-mask-composite:source-in;mask:radial-gradient(circle at 76% 0,#0000 2.4cqh,#000 2.5cqh),radial-gradient(circle at 76% 100%,#0000 2.4cqh,#000 2.5cqh);mask-composite:intersect}
        .f-fanchang .mn{position:absolute;left:0;top:0;width:76%;height:100%;padding:5cqh 3cqw}
        .f-fanchang .tg{font:700 3.3cqh ${F.sans};letter-spacing:.25em;color:#dfff4c}
        .f-fanchang .tm{position:absolute;left:2.6cqw;top:12cqh;font-size:50cqh;font-weight:800;letter-spacing:-.05em;line-height:1;white-space:nowrap}
        .f-fanchang .ul{position:absolute;left:3cqw;top:63cqh;width:34cqw;height:5cqh}
        .f-fanchang .inf{position:absolute;left:3cqw;bottom:5cqh;right:2cqw;font:600 3.6cqh ${F.sans};display:flex;justify-content:space-between;align-items:flex-end;color:#e8defe}
        .f-fanchang .eq{display:flex;gap:.5cqh;align-items:flex-end;height:5cqh}
        .f-fanchang .eq i{width:.9cqh;background:#dfff4c;height:20%;transition:height .12s}
        .f-fanchang .perf{position:absolute;left:76%;top:3cqh;bottom:3cqh;border-left:.5cqh dotted #e8defe99}
        .f-fanchang .sb{position:absolute;left:76%;top:0;width:24%;height:100%;padding:5cqh 1.6cqw 5cqh 2.2cqw;display:flex;flex-direction:column;transition:transform .7s cubic-bezier(.3,1.4,.5,1);transform-origin:50% 100%}
        .f-fanchang .bars{flex:1;display:flex;gap:.45cqw;align-items:flex-end;margin:2cqh 0}
        .f-fanchang .bars i{flex:1;background:#f4f5f2;opacity:.25;border-radius:.2cqh;transition:opacity .4s}
        .f-fanchang .sn{font:800 11cqh ${F.display};line-height:1;color:#dfff4c}`);
      const tg = h('div', { class: 'tg' }), tm = h('div', { class: 'tm' });
      const ul = h('svg', { class: 'ul', viewBox: '0 0 100 14', preserveAspectRatio: 'none' });
      ul.innerHTML = '<path d="M2 9C20 2 30 13 50 7S80 3 98 8" fill="none" stroke="#dfff4c" stroke-width="3.5" stroke-linecap="round"/>';
      const inf = h('span'), eq = h('div', { class: 'eq' }, [0, 1, 2, 3, 4].map(() => h('i')));
      const mn = h('div', { class: 'mn' }, [tg, tm, ul, h('div', { class: 'inf' }, [inf, eq])]);
      const bars = h('div', { class: 'bars' }); const N = 16, bs = [];
      for (let i = 0; i < N; i++) { const b = h('i', { style: `height:${35 + ((i * 37) % 60)}%` }); bs.push(b); bars.append(b); }
      const sn = h('div', { class: 'sn' }), sl = h('div', { style: `font:600 2.8cqh ${F.sans};letter-spacing:.2em;color:#e8defe` });
      const sb = h('div', { class: 'sb' }, [sl, bars, sn]);
      root.append(h('div', { class: 'tk' }, [mn, h('div', { class: 'perf' }), sb]));
      let f12 = ctx.store.f12 || 0, bm = ctx.store.bm || 0, torn = ctx.store.torn || 0;
      ctx.tap(tm, () => { ctx.store.f12 = f12 = 1 - f12; ctx.vib(); });
      ctx.tap(sb, () => { ctx.store.torn = torn = 1 - torn; bm = ctx.store.bm = (bm + 1) % 3; });
      return {
        tick(s) {
          tg.textContent = `LIVE · ${s.monthEn} ${pad(s.day)} ${s.weekEn} · ADMIT ONE`;
          tm.textContent = T(s, f12);
          inf.textContent = info(s) + (s.music ? ' · ♪ ' + s.track.title : '');
          eq.childNodes.forEach((b, i) => { b.style.height = s.music ? 20 + 80 * Math.abs(Math.sin(s.t * 4 + i * 1.7)) + '%' : '20%'; });
          const lit = Math.round(s.bat * N), sp = s.charging ? 3 + s.watts / 6 : 0, scan = s.charging ? Math.floor(s.t * sp) % N : -1;
          bs.forEach((b, i) => { b.style.opacity = i === scan ? 1 : i < lit ? .95 : .22; b.style.background = i < lit && (s.lowBat || hot(s)) ? '#ff6b3d' : ''; });
          sl.textContent = btLab[bm] + ' · ' + s.temp.toFixed(1) + '°C'; sn.textContent = bt(bm, s);
          sb.style.transform = torn ? 'rotate(7deg) translate(1.2cqw,2cqh)' : '';
          nightF(root, s);
        },
      };
    },
  });

  /* 45 有戏派对 — stacked blocks + lives */
  VD.register({
    id: 'youxi', name: '有戏派对 · 血条对局',
    mount(root, ctx) {
      VD.css('youxi', `
        .f-youxi{background:#333427;color:#f7eedb;font-family:${F.display}}
        .f-youxi .hh,.f-youxi .mm{position:absolute;left:4cqw;height:41cqh;border-radius:5cqh;display:flex;align-items:center;font-size:40cqh;font-weight:900;letter-spacing:-.05em;line-height:1;padding:0 3cqw;transition:transform .45s cubic-bezier(.3,1.7,.5,1)}
        .f-youxi .hh{top:6cqh;background:#d7ff4f;color:#333427;width:34cqw}
        .f-youxi .mm{top:53cqh;background:#cdacfc;color:#333427;width:34cqw;margin-left:5cqw}
        .f-youxi .sec{position:absolute;left:43cqw;top:84cqh;height:1.2cqh;width:26cqw;background:#f7eedb22;border-radius:1cqh;overflow:hidden}
        .f-youxi .sec i{display:block;height:100%;background:#f7eedb}
        .f-youxi .bd{position:absolute;right:3cqw;top:6cqh;width:23cqw;height:88cqh;background:#42443300;border-radius:5cqh;background:#3f4132;padding:4cqh 2cqw}
        .f-youxi .pips{display:grid;grid-template-columns:1fr 1fr;gap:1.6cqh;margin-top:2cqh}
        .f-youxi .pips i{height:6.2cqh;border-radius:2.4cqh;background:#f7eedb18;transition:background .3s,transform .3s}
        .f-youxi .big{font-size:12cqh;font-weight:900;line-height:1;color:#d7ff4f}
        .f-youxi .sm{font:600 2.8cqh ${F.sans};letter-spacing:.12em;color:#f7eedbaa}
        .f-youxi .tx{position:absolute;left:43cqw;top:10cqh;width:26cqw;font:600 3.5cqh/1.5 ${F.sans}}`);
      const hh = h('div', { class: 'hh' }), mm = h('div', { class: 'mm' });
      const sc = h('i'), sec = h('div', { class: 'sec' }, sc);
      const pips = h('div', { class: 'pips' }), ps = [];
      for (let i = 0; i < 10; i++) { const p = h('i'); ps.push(p); pips.append(p); }
      const big = h('div', { class: 'big' }), sm = h('div', { class: 'sm' });
      const tx = h('div', { class: 'tx' });
      root.append(hh, mm, tx, sec, h('div', { class: 'bd' }, [sm, big, pips]));
      let f12 = ctx.store.f12 || 0, bm = ctx.store.bm || 0;
      const bounce = (el) => { el.style.transform = 'scale(1.06) rotate(-2deg)'; setTimeout(() => (el.style.transform = ''), 180); };
      ctx.tap(hh, () => { ctx.store.f12 = f12 = 1 - f12; bounce(hh); ctx.vib(); });
      ctx.tap(mm, () => { bounce(mm); });
      ctx.tap(root.querySelector('.bd'), () => { ctx.store.bm = bm = (bm + 1) % 3; });
      return {
        tick(s) {
          hh.textContent = f12 ? pad(s.h12) : s.hh; mm.textContent = s.mi;
          sc.style.width = (s.secF / 60 * 100) + '%';
          tx.innerHTML = `${s.month}月${s.day}日 ${s.weekZh}<br><span style="color:#d7ff4f">${s.charging ? '补血中 ' + s.watts.toFixed(1) + 'W' : s.lowBat ? '血量告急' : '待机'}</span><br>${s.music ? '♪ ' + s.track.title : '静音'}`;
          sm.textContent = btLab[bm] + ' · ' + s.temp.toFixed(1) + '°C'; big.textContent = bt(bm, s);
          const live = s.bat * 10, sp = 2 + s.watts / 8;
          ps.forEach((p, i) => {
            const on = i < Math.ceil(live - 1e-6), wave = s.charging ? Math.sin(s.t * sp - i * .7) : 0;
            const c = s.lowBat ? (Math.floor(s.t * 3) % 2 ? '#ff6b4a' : '#7a3a2f') : hot(s) ? '#ff9d3d' : '#d7ff4f';
            p.style.background = on ? c : (s.charging && i === Math.ceil(live - 1e-6) ? '#d7ff4f66' : '');
            p.style.transform = on && s.charging ? `scaleY(${1 + wave * .12})` : '';
          });
          nightF(root, s, 'sepia(1) hue-rotate(-50deg) saturate(1.3) brightness(.55)');
        },
      };
    },
  });

  /* 46 出走户外 — slanted poster + marquee capsule */
  VD.register({
    id: 'chuzou', name: '出走户外 · 斜切海报',
    mount(root, ctx) {
      VD.css('chuzou', `
        .f-chuzou{background:#e7e8ea;color:#11120f;font-family:${F.display}}
        .f-chuzou .y{position:absolute;inset:0;background:#ffc700;clip-path:polygon(60% 0,100% 0,100% 100%,40% 100%)}
        .f-chuzou .g{position:absolute;inset:0;background:#dfff00;clip-path:polygon(57% 0,60% 0,40% 100%,37% 100%)}
        .f-chuzou .tm{position:absolute;left:3cqw;top:5cqh;font-size:56cqh;font-weight:900;font-style:italic;letter-spacing:-.06em;line-height:1;white-space:nowrap;transform:skewX(-6deg);transform-origin:0 100%}
        .f-chuzou .tm small{font-size:14cqh;letter-spacing:-.02em;margin-left:1cqw;opacity:.85}
        .f-chuzou .dd{position:absolute;right:4cqw;top:8cqh;text-align:right}
        .f-chuzou .dd b{display:block;font-size:30cqh;font-weight:900;font-style:italic;line-height:.9;letter-spacing:-.04em}
        .f-chuzou .dd span{font:700 4cqh ${F.sans};letter-spacing:.12em}
        .f-chuzou .cap{position:absolute;left:5cqw;right:5cqw;bottom:6cqh;height:15cqh;background:#fff;border-radius:8cqh;box-shadow:0 1.5cqh 4cqh #11120f30;display:flex;align-items:center;overflow:hidden}
        .f-chuzou .pc{flex:none;height:100%;width:22cqw;position:relative;background:#11120f;color:#dfff00;border-radius:8cqh;display:flex;align-items:center;justify-content:center;font-size:7.5cqh;font-weight:900;overflow:hidden}
        .f-chuzou .pc i{position:absolute;left:0;bottom:0;width:100%;background:#dfff0033;transition:height .8s}
        .f-chuzou .pc b{position:relative}
        .f-chuzou .mq{flex:1;overflow:hidden;white-space:nowrap;margin-left:2cqw;font:700 4.8cqh ${F.sans}}
        .f-chuzou .mq div{display:inline-block;animation:czm linear infinite;animation-duration:var(--sp,14s)}
        .f-chuzou .mq span{padding-right:5cqw}
        @keyframes czm{to{transform:translateX(-50%)}}`);
      const tm = h('div', { class: 'tm' }), bn = h('b'), bd = h('b');
      const fill = h('i'), pc = h('div', { class: 'pc' }, [fill, bn]);
      const a = h('span'), b = h('span'), mqd = h('div', {}, [a, b]);
      const mq = h('div', { class: 'mq' }, mqd);
      const dd = h('div', { class: 'dd' }, [bd, h('span')]);
      root.append(h('div', { class: 'y' }), h('div', { class: 'g' }), tm, dd, h('div', { class: 'cap' }, [pc, mq]));
      let sec = ctx.store.sec || 0, msg = ctx.store.msg || 0, bm = ctx.store.bm || 0;
      ctx.tap(tm, () => { ctx.store.sec = sec = 1 - sec; ctx.vib(); });
      ctx.tap(mq, () => { ctx.store.msg = msg = (msg + 1) % 3; });
      ctx.tap(pc, () => { ctx.store.bm = bm = (bm + 1) % 3; });
      return {
        tick(s) {
          tm.innerHTML = `${s.hh}:${s.mi}` + (sec ? `<small>${s.ss}</small>` : '');
          bd.textContent = pad(s.day); dd.lastChild.textContent = `${s.month}月 ${s.weekZh} · ${s.weather.c} ${s.weather.t}°`;
          const txt = msg === 0 ? info(s) : msg === 1 ? `明日出走 · ${s.weather.c} ${s.weather.t}°C · 闹钟 ${s.alarm} · 步数 ${s.steps}` : `电池 ${s.temp.toFixed(1)}°C${hot(s) ? ' 偏热' : ' 正常'} · ${s.music ? '♪ ' + s.track.title + ' – ' + s.track.artist : '音乐已暂停'}`;
          const t2 = txt + '   ///   '; if (a.textContent !== t2) { a.textContent = t2; b.textContent = t2; }
          mqd.style.setProperty('--sp', (22 - clamp(s.watts / 30, 0, 1) * 12) + 's');
          mqd.style.animationPlayState = 'running';
          bn.textContent = bt(bm, s); fill.style.height = s.batPct + '%';
          pc.style.color = s.lowBat || hot(s) ? '#ff6b4a' : '#dfff00';
          nightF(root, s);
        },
      };
    },
  });

  /* 47 手账印章 — paper stamp dial + sticker calendar */
  VD.register({
    id: 'pawday', name: '手账印章 · 印章表盘',
    mount(root, ctx) {
      VD.css('pawday', `
        .f-pawday{background:#f8f5ee;color:#3b2922;font-family:${F.serif};
          background-image:radial-gradient(#3b292208 1px,transparent 1.5px),radial-gradient(#c4934e0d 1px,transparent 2px);background-size:1.4cqw 1.4cqw,2.3cqw 2.3cqw}
        .f-pawday .cal{position:absolute;left:5cqw;top:8cqh;width:50cqw;height:84cqh}
        .f-pawday .hd{font:700 4cqh ${F.sans};letter-spacing:.2em;color:#c4934e;display:flex;justify-content:space-between}
        .f-pawday .dg{font-size:21cqh;font-weight:800;letter-spacing:-.03em;line-height:1.1;margin:1cqh 0 2cqh -.4cqw}
        .f-pawday .gr{display:grid;grid-template-columns:repeat(7,1fr);gap:1cqh 0;font:600 3.2cqh ${F.sans};text-align:center}
        .f-pawday .gr i{font-style:normal;height:5cqh;line-height:5cqh;border-radius:50%;width:5cqh;margin:auto;color:#3b2922aa}
        .f-pawday .gr i.t{background:#c4934e;color:#f8f5ee;transform:rotate(-8deg);box-shadow:0 .5cqh 1cqh #3b292240}
        .f-pawday .gr i.p{color:#3b292240}
        .f-pawday .sv{position:absolute;right:3cqw;top:5cqh;height:90cqh;width:90cqh;transition:transform .25s cubic-bezier(.3,1.8,.5,1)}
        .f-pawday .rp{position:absolute;right:3cqw;top:5cqh;height:90cqh;width:90cqh;border-radius:50%;border:.8cqh solid #c4934e;opacity:0;pointer-events:none}`);
      const now = new Date(), dim = new Date(now.getFullYear(), now.getMonth() + 1, 0).getDate(), first = new Date(now.getFullYear(), now.getMonth(), 1).getDay();
      const gr = h('div', { class: 'gr' }); const cells = [];
      '日一二三四五六'.split('').forEach((c) => gr.append(h('i', { class: 'p' }, c)));
      for (let i = 0; i < first; i++) gr.append(h('i'));
      for (let d = 1; d <= dim; d++) { const c = h('i', { class: d === now.getDate() ? 't' : '' }, String(d)); gr.append(c); }
      const hd = h('div', { class: 'hd' }), dg = h('div', { class: 'dg' });
      const cal = h('div', { class: 'cal' }, [hd, dg, gr]);
      const svg = h('svg', { class: 'sv', viewBox: '0 0 200 200' });
      let ticks = ''; for (let i = 0; i < 60; i++) { const a = i * 6 * Math.PI / 180, r1 = i % 5 ? 84 : 78; ticks += `<line x1="${100 + 90 * Math.sin(a)}" y1="${100 - 90 * Math.cos(a)}" x2="${100 + r1 * Math.sin(a)}" y2="${100 - r1 * Math.cos(a)}" stroke="#c4934e" stroke-width="${i % 5 ? .6 : 1.8}"/>`; }
      svg.innerHTML = `<circle cx="100" cy="100" r="96" fill="#c4934e10" stroke="#c4934e" stroke-width="2"/><circle cx="100" cy="100" r="93" fill="none" stroke="#c4934e" stroke-width=".5"/>${ticks}
        <circle id="pw-arc" cx="100" cy="100" r="68" fill="none" stroke="#c4934e" stroke-width="5" stroke-linecap="round" transform="rotate(-90 100 100)" opacity=".85"/>
        <text x="100" y="42" text-anchor="middle" font-size="9" fill="#3b2922" font-family="${F.sans}" letter-spacing="3">PET DIARY</text>
        <text x="100" y="152" text-anchor="middle" font-size="9" fill="#3b2922" font-family="${F.sans}" id="pw-t">--</text>`;
      const el = (t, a) => h(t, a);
      const hr = el('line', { x1: 100, y1: 108, x2: 100, y2: 62, stroke: '#3b2922', 'stroke-width': 5, 'stroke-linecap': 'round' });
      const mn = el('line', { x1: 100, y1: 110, x2: 100, y2: 38, stroke: '#3b2922', 'stroke-width': 3, 'stroke-linecap': 'round' });
      const sc = el('line', { x1: 100, y1: 116, x2: 100, y2: 30, stroke: '#c4934e', 'stroke-width': 1.4 });
      const orb = el('circle', { cx: 100, cy: 32, r: 3.6, fill: '#3b2922' }), orbg = el('g', {}, orb);
      svg.append(orbg, hr, mn, sc, el('circle', { cx: 100, cy: 100, r: 4.5, fill: '#c4934e' }));
      const arc = svg.querySelector('#pw-arc'), pwt = svg.querySelector('#pw-t'); const C = 2 * Math.PI * 68;
      arc.setAttribute('stroke-dasharray', C);
      const rp = h('div', { class: 'rp' });
      root.append(cal, svg, rp);
      let dm = ctx.store.dm || 0;
      ctx.tap(svg, () => {
        svg.style.transform = 'scale(.9) rotate(-5deg)'; setTimeout(() => (svg.style.transform = ''), 180);
        rp.animate([{ transform: 'scale(1)', opacity: .8 }, { transform: 'scale(1.18)', opacity: 0 }], { duration: 700, easing: 'ease-out' });
        ctx.vib();
      });
      ctx.tap(hd, () => { ctx.store.dm = dm = (dm + 1) % 3; });
      return {
        tick(s) {
          hd.innerHTML = `<span>${dm === 0 ? s.month + '月' : dm === 1 ? '第 ' + woy(s.date) + ' 周' : s.monthEn}</span><span>${dm === 0 ? s.weekZh : dm === 1 ? s.year : s.weekEn}</span>`;
          dg.textContent = `${s.hh}:${s.mi}`;
          const rot = (v) => `rotate(${v} 100 100)`;
          hr.setAttribute('transform', rot(s.hrF * 30)); mn.setAttribute('transform', rot(s.minF * 6)); sc.setAttribute('transform', rot(s.secF * 6));
          arc.setAttribute('stroke-dashoffset', C * (1 - s.bat));
          arc.setAttribute('stroke', s.lowBat || hot(s) ? '#c0452f' : '#c4934e');
          orb.setAttribute('opacity', s.charging ? 1 : 0); orbg.setAttribute('transform', rot((s.t * (40 + s.watts * 8)) % 360));
          pwt.textContent = s.charging ? `${s.batPct}% · ${s.watts.toFixed(1)}W` : `${s.batPct}% · ${s.temp.toFixed(1)}°C`;
          root.style.background = s.dayFrac > .78 || s.dayFrac < .24 ? '#efe8da' : '';
          nightF(root, s);
        },
      };
    },
  });

  /* 48 钛灰密匣 — vault dial */
  VD.register({
    id: 'slatevault', name: '钛灰密匣 · 保险旋钮',
    mount(root, ctx) {
      VD.css('slatevault', `
        .f-slatevault{background:radial-gradient(ellipse 70% 60% at 50% -10%,#3a3a3c 0%,#1a1a1b 45%,#111 100%);color:#f2f2f2;font-family:${F.mono};
          background-color:#111}
        .f-slatevault:before{content:'';position:absolute;inset:0;background-image:linear-gradient(#ffffff0a 1px,transparent 1px),linear-gradient(90deg,#ffffff0a 1px,transparent 1px);background-size:4cqh 4cqh}
        .f-slatevault .dl{position:absolute;left:6cqw;top:7cqh;width:86cqh;height:86cqh;transition:transform 1s cubic-bezier(.3,1.3,.4,1)}
        .f-slatevault .tm{position:absolute;left:46cqw;top:20cqh;font:200 36cqh ${F.sans};letter-spacing:-.04em;line-height:1;transition:filter .5s,opacity .5s;white-space:nowrap}
        .f-slatevault .lb{position:absolute;left:47cqw;top:12cqh;font-size:3.2cqh;letter-spacing:.3em;color:#8f8f90}
        .f-slatevault .sg{position:absolute;left:47cqw;bottom:20cqh;width:46cqw;display:flex;gap:.5cqw}
        .f-slatevault .sg i{flex:1;height:5cqh;background:#303031;border-radius:.3cqh;transition:background .3s}
        .f-slatevault .ft{position:absolute;left:47cqw;bottom:10cqh;width:46cqw;display:flex;justify-content:space-between;font-size:3.3cqh;color:#8f8f90}
        .f-slatevault .ft b{color:#f2f2f2;font-weight:500}`);
      const svg = h('svg', { class: 'dl', viewBox: '0 0 200 200' });
      let tk = ''; for (let i = 0; i < 60; i++) { const a = i * 6 * Math.PI / 180, r = i % 5 ? 88 : 83; tk += `<line x1="${100 + 94 * Math.sin(a)}" y1="${100 - 94 * Math.cos(a)}" x2="${100 + r * Math.sin(a)}" y2="${100 - r * Math.cos(a)}" stroke="${i % 5 ? '#8f8f9088' : '#f2f2f2'}" stroke-width="${i % 5 ? .5 : 1.2}"/>`; }
      svg.innerHTML = `<defs><linearGradient id="svg1" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4a4a4c"/><stop offset="1" stop-color="#1b1b1c"/></linearGradient></defs>
        <circle cx="100" cy="100" r="98" fill="url(#svg1)" stroke="#8f8f90" stroke-width=".6"/>${tk}<circle cx="100" cy="100" r="70" fill="#161617" stroke="#303031" stroke-width="2"/>
        <circle id="sv-arc" cx="100" cy="100" r="76" fill="none" stroke="#f2f2f2" stroke-width="2.4" transform="rotate(-90 100 100)"/>`;
      const rot = h('g', {}, [h('line', { x1: 100, y1: 100, x2: 100, y2: 40, stroke: '#8f8f90', 'stroke-width': 1 }), h('circle', { cx: 100, cy: 36, r: 3, fill: '#f2f2f2' })]);
      const hr = h('line', { x1: 100, y1: 106, x2: 100, y2: 62, stroke: '#f2f2f2', 'stroke-width': 4, 'stroke-linecap': 'round' });
      const mn = h('line', { x1: 100, y1: 108, x2: 100, y2: 36, stroke: '#f2f2f2', 'stroke-width': 2.4, 'stroke-linecap': 'round' });
      const sc = h('line', { x1: 100, y1: 118, x2: 100, y2: 28, stroke: '#9fe6ff', 'stroke-width': 1 });
      svg.append(rot, hr, mn, sc, h('circle', { cx: 100, cy: 100, r: 4, fill: '#111', stroke: '#f2f2f2' }));
      const arc = svg.querySelector('#sv-arc'), C = 2 * Math.PI * 76; arc.setAttribute('stroke-dasharray', C);
      const lb = h('div', { class: 'lb' }), tm = h('div', { class: 'tm' });
      const sg = h('div', { class: 'sg' }), sgs = []; for (let i = 0; i < 20; i++) { const b = h('i'); sgs.push(b); sg.append(b); }
      const f1 = h('span'), f2 = h('b'), ft = h('div', { class: 'ft' }, [f1, f2]);
      root.append(svg, lb, tm, sg, ft);
      let lock = ctx.store.lock || 0, bm = ctx.store.bm || 0, f12 = ctx.store.f12 || 0, ang = 0;
      ctx.tap(svg, () => { ctx.store.lock = lock = 1 - lock; ang += 140; svg.style.transform = `rotate(${ang}deg)`; ctx.vib(); });
      ctx.tap(tm, () => { ctx.store.f12 = f12 = 1 - f12; });
      ctx.tap(ft, () => { ctx.store.bm = bm = (bm + 1) % 3; });
      return {
        tick(s) {
          lb.textContent = lock ? 'SEALED · 已加密' : `VAULT 07 · ${s.monthEn} ${pad(s.day)} ${s.weekEn}`;
          tm.textContent = lock ? '••:••' : T(s, f12); tm.style.opacity = lock ? .45 : 1;
          const rt = (v) => `rotate(${v} 100 100)`;
          hr.setAttribute('transform', rt(s.hrF * 30)); mn.setAttribute('transform', rt(s.minF * 6)); sc.setAttribute('transform', rt(s.secF * 6));
          rot.setAttribute('transform', rt(s.tilt * 25));
          arc.setAttribute('stroke-dashoffset', C * (1 - s.bat)); arc.setAttribute('stroke', s.lowBat || hot(s) ? '#ff7a5c' : '#f2f2f2');
          const lit = Math.round(s.bat * 20), scan = s.charging ? Math.floor(s.t * (4 + s.watts / 5)) % 20 : -1;
          sgs.forEach((b, i) => { b.style.background = i === scan ? '#9fe6ff' : i < lit ? (s.lowBat || hot(s) ? '#ff7a5c' : '#c9c9ca') : ''; });
          f1.textContent = s.charging ? `CHARGING · ${s.watts.toFixed(1)}W` : `DISCHARGE · ${s.temp.toFixed(1)}°C`; f2.textContent = btLab[bm] + ' ' + bt(bm, s);
          root.style.transform = ''; svg.style.filter = `drop-shadow(${-s.tilt * 1.5}cqh 1.5cqh 2cqh #000a)`;
          nightF(root, s, 'sepia(1) hue-rotate(-45deg) saturate(1.5) brightness(.6)');
        },
      };
    },
  });

  /* 49 脉息表盘 — concentric vital rings */
  VD.register({
    id: 'watch-pulse', name: '脉息表盘 · 体征圆环',
    mount(root, ctx) {
      VD.css('watch-pulse', `
        .f-watch-pulse{background:#081512;color:#d9f970;font-family:${F.sans}}
        .f-watch-pulse .rg{position:absolute;left:50%;top:50%;height:92cqh;width:92cqh;margin:-46cqh 0 0 -46cqh;transition:transform .6s cubic-bezier(.3,1.5,.5,1)}
        .f-watch-pulse .tm{position:absolute;left:50%;top:50%;transform:translate(-50%,-56%);font:300 21cqh ${F.sans};letter-spacing:-.05em;color:#fff;line-height:1;white-space:nowrap;text-align:center}
        .f-watch-pulse .sb{position:absolute;left:50%;top:60%;transform:translateX(-50%);font:600 3.3cqh ${F.sans};letter-spacing:.14em;color:#22E5B8;white-space:nowrap}
        .f-watch-pulse .sd{position:absolute;top:50%;transform:translateY(-50%);width:23cqw;line-height:1.15}
        .f-watch-pulse .sd small{display:block;font-size:2.8cqh;letter-spacing:.2em;color:#22E5B899}
        .f-watch-pulse .sd b{font-size:12cqh;font-weight:700;color:#d9f970;letter-spacing:-.04em}
        .f-watch-pulse .sd span{font-size:3.4cqh;color:#ffffffaa}
        .f-watch-pulse .ec{position:absolute;left:50%;bottom:11cqh;width:30cqh;height:8cqh;margin-left:-15cqh}`);
      const svg = h('svg', { class: 'rg', viewBox: '0 0 200 200' });
      const mk = (r, w, col) => `<circle cx="100" cy="100" r="${r}" fill="none" stroke="#0E2924" stroke-width="${w}"/><circle id="r${r}" cx="100" cy="100" r="${r}" fill="none" stroke="${col}" stroke-width="${w}" stroke-linecap="round" transform="rotate(-90 100 100)" stroke-dasharray="${2 * Math.PI * r}"/>`;
      svg.innerHTML = mk(94, 5, '#D9F970') + mk(82, 7, '#22E5B8') + mk(68, 4, '#22E5B8aa') + '<circle id="br" cx="100" cy="100" r="50" fill="#22E5B80d" stroke="#22E5B833" stroke-width=".6"/>';
      const q = (r) => svg.querySelector('#r' + r), r94 = q(94), r82 = q(82), r68 = q(68), br = svg.querySelector('#br');
      const tm = h('div', { class: 'tm' }), sb = h('div', { class: 'sb' });
      const mkSide = (side) => h('div', { class: 'sd', style: `${side}:4cqw;text-align:${side === 'left' ? 'left' : 'right'}` }, [h('small'), h('b'), h('span')]);
      const L = mkSide('left'), R = mkSide('right');
      const ec = h('svg', { class: 'ec', viewBox: '0 0 100 26' });
      const ecp = h('polyline', { points: '0,13 18,13 24,13 28,3 33,23 38,13 56,13 62,13 66,7 70,13 100,13', fill: 'none', stroke: '#22E5B8', 'stroke-width': 1.6, 'stroke-linejoin': 'round', 'stroke-dasharray': '100', 'stroke-dashoffset': '100', pathLength: 100 });
      ec.append(ecp);
      root.append(svg, tm, sb, L, R, ec);
      let f12 = ctx.store.f12 || 0, view = ctx.store.view || 0, breathe = 0;
      ctx.tap(tm, () => { ctx.store.f12 = f12 = 1 - f12; ctx.vib(); });
      ctx.tap(svg, () => { breathe = performance.now(); svg.style.transform = 'scale(1.05)'; setTimeout(() => (svg.style.transform = ''), 700); });
      ctx.tap(R, () => { ctx.store.view = view = (view + 1) % 2; });
      return {
        tick(s) {
          tm.textContent = T(s, f12);
          const hr = Math.round(64 + 6 * Math.sin(s.t / 5) + (s.charging ? s.watts / 10 : 0));
          const sc = (el, f) => el.setAttribute('stroke-dashoffset', 2 * Math.PI * parseFloat(el.getAttribute('r')) * (1 - f));
          sc(r94, s.secF / 60); sc(r82, s.bat); sc(r68, clamp(s.watts / 30, 0, 1));
          const warn = s.lowBat || hot(s); r82.setAttribute('stroke', warn ? '#ff7a5c' : '#22E5B8');
          const beat = 1 + .04 * Math.pow(Math.max(0, Math.sin(s.t * (1.2 + s.watts / 20) * Math.PI)), 4);
          br.setAttribute('transform', `translate(100 100) scale(${beat}) translate(-100 -100)`);
          const bs = (performance.now() - breathe) / 4000; if (bs < 1) br.setAttribute('transform', `translate(100 100) scale(${1 + .25 * Math.sin(bs * Math.PI)}) translate(-100 -100)`);
          sb.textContent = `${s.weekEn} ${pad(s.day)} ${s.monthEn}${s.charging ? ' · ⚡' + s.watts.toFixed(1) + 'W' : ''}`;
          L.childNodes[0].textContent = '电池 BATTERY'; L.childNodes[1].textContent = s.batPct + '%';
          L.childNodes[2].textContent = s.charging ? `预计 ${s.etaMin} 分满` : s.lowBat ? '电量低' : `${s.temp.toFixed(1)}°C`;
          R.childNodes[0].textContent = view ? '闹钟 ALARM' : '心率 BPM';
          R.childNodes[1].textContent = view ? s.alarm : String(hr);
          R.childNodes[2].textContent = view ? `步数 ${s.steps}` : s.full ? '已充满' : '静息';
          ecp.setAttribute('stroke-dashoffset', String(100 - ((s.t * (30 + s.watts)) % 140)));
          nightF(root, s, 'sepia(1) hue-rotate(-60deg) saturate(2) brightness(.5)');
        },
      };
    },
  });
})();
