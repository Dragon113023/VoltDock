/* batch-2: styles n=8..14 (receipt, setlist, editorial, soft, matcha, paper, bluepage) */
(function () {
  const { h, pad, clamp, F } = VD;
  const NIGHT = 'sepia(1) hue-rotate(-50deg) saturate(2) brightness(.5)';
  const woy = (d) => { const t = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate())); const n = t.getUTCDay() || 7; t.setUTCDate(t.getUTCDate() + 4 - n); return Math.ceil(((t - Date.UTC(t.getUTCFullYear(), 0, 1)) / 864e5 + 1) / 7); };
  const tempHot = (t) => t >= 40 ? 2 : t >= 36 ? 1 : 0;
  const hhmm = (s, m) => (m ? pad(s.h12) : s.hh) + ':' + s.mi;
  const arcPath = (cx, cy, r, a0, a1) => { const p = (a) => [cx + r * Math.sin(a), cy - r * Math.cos(a)]; const [x0, y0] = p(a0), [x1, y1] = p(a1); return `M${x0.toFixed(2)} ${y0.toFixed(2)}A${r} ${r} 0 ${a1 - a0 > Math.PI ? 1 : 0} 1 ${x1.toFixed(2)} ${y1.toFixed(2)}`; };

  /* ---------- 8 receipt · 小票 ---------- */
  VD.register({
    id: 'receipt', name: '工业先锋 · 充电小票',
    mount(root, ctx) {
      VD.css('receipt', `
        .f-receipt{background:#ececec;color:#000;font-family:${F.mono}}
        .f-receipt .paper{position:absolute;left:6cqw;top:-2cqh;width:42cqw;height:98cqh;background:#fff;padding:8cqh 3cqw 0;box-shadow:0 1cqh 3cqh rgba(0,0,0,.12)}
        .f-receipt .tear{position:absolute;left:0;right:0;bottom:-2cqh;height:2cqh;background:linear-gradient(135deg,#fff 50%,transparent 50%) 0 0/2cqh 2cqh,linear-gradient(225deg,#fff 50%,transparent 50%) 0 0/2cqh 2cqh}
        .f-receipt .hd{font-size:2.6cqh;letter-spacing:.12em;display:flex;justify-content:space-between}
        .f-receipt .dash{border-top:1.5px dashed #000;margin:2.2cqh 0}
        .f-receipt .time{font-size:27cqh;font-weight:700;letter-spacing:-.06em;line-height:.9;white-space:nowrap}
        .f-receipt .row{display:flex;justify-content:space-between;font-size:3.4cqh;line-height:1.7}
        .f-receipt .bars{display:flex;align-items:flex-end;height:11cqh;gap:.28cqh;margin-top:2cqh}
        .f-receipt .bars i{display:block;background:#000;height:100%;transition:opacity .5s}
        .f-receipt .cap{position:absolute;left:55cqw;top:12cqh;width:38cqw;height:22cqh;border:1.5px dashed #000;border-radius:99cqh;overflow:hidden}
        .f-receipt .cap b{position:absolute;inset:0;right:auto;background:repeating-linear-gradient(135deg,#000 0 1.2cqh,#222 1.2cqh 2.4cqh);background-size:3.4cqh 100%;animation:rc-run var(--sp,2s) linear infinite;transition:width .8s}
        @keyframes rc-run{to{background-position:3.4cqh 0}}
        .f-receipt .cap span{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-size:9cqh;font-weight:700;color:#fff;mix-blend-mode:difference}
        .f-receipt .day{position:absolute;left:55cqw;bottom:6cqh;font-family:${F.display};font-size:44cqh;font-weight:800;letter-spacing:-.06em;line-height:.8}
        .f-receipt .dl{position:absolute;right:7cqw;bottom:8cqh;font-size:3.4cqh;text-align:right;line-height:1.6}`);
      const bars = Array.from({ length: 36 }, (_, i) => h('i', { style: `width:${[.5, 1, .5, 1.6, .8][i * 7 % 5]}cqh;margin-right:${i % 4 ? .2 : .6}cqh` }));
      const tm = h('div', { class: 'time' }), no = h('span'), r1 = h('span'), r2 = h('span'), r3 = h('span'), r4 = h('span'), bl = h('div', { class: 'row' }, [h('span', {}, 'BAR'), r4]);
      const paper = h('div', { class: 'paper' }, [h('div', { class: 'hd' }, [h('span', {}, 'VOLTDOCK RETAIL'), no]), h('div', { class: 'dash' }), tm, h('div', { class: 'dash' }),
        h('div', { class: 'row' }, [h('span', {}, '充电'), r1]), h('div', { class: 'row' }, [h('span', {}, '电池温度'), r2]), h('div', { class: 'row' }, [h('span', {}, '预计满电'), r3]),
        h('div', { class: 'bars' }, bars), bl, h('div', { class: 'tear' })]);
      const fill = h('b'), ct = h('span'), cap = h('div', { class: 'cap' }, [fill, ct]);
      const day = h('div', { class: 'day' }), dl = h('div', { class: 'dl' });
      root.append(paper, cap, day, dl);
      let m12 = ctx.store.m12 || 0, bm = ctx.store.bm || 0, dm = ctx.store.dm || 0;
      ctx.tap(tm, () => { ctx.store.m12 = m12 = 1 - m12; ctx.vib(); });
      ctx.tap(bars[0].parentNode, () => { ctx.store.bm = bm = (bm + 1) % 3; ctx.vib(); });
      ctx.tap(day, () => { ctx.store.dm = dm = (dm + 1) % 3; ctx.vib(); });
      return { tick(s) {
        tm.textContent = hhmm(s, m12); no.textContent = 'NO.' + pad(s.day) + pad(s.month) + pad(s.s % 60);
        r1.textContent = s.charging ? s.watts.toFixed(1) + ' W' : '未连接';
        r2.textContent = s.temp.toFixed(1) + '°C' + ['', ' 偏高', ' 过热!'][tempHot(s.temp)];
        r2.style.fontWeight = tempHot(s.temp) ? 700 : 400; r2.style.textDecoration = tempHot(s.temp) ? 'underline' : '';
        r3.textContent = s.charging ? (s.full ? '已满' : s.etaMin + ' MIN') : '--';
        const lit = Math.round(s.bat * bars.length); bars.forEach((b, i) => b.style.opacity = i < lit ? 1 : .12);
        r4.textContent = ['*' + s.batPct + '%*', '*' + s.watts.toFixed(1) + 'W*', '*ETA ' + (s.charging ? s.etaMin : '--') + '*'][bm];
        fill.style.width = s.batPct + '%'; fill.style.animationPlayState = s.charging ? 'running' : 'paused';
        root.style.setProperty('--sp', (2.4 - clamp(s.watts / 30, 0, 1) * 1.9).toFixed(2) + 's');
        ct.textContent = s.batPct + '%' + (s.lowBat ? ' LOW' : '');
        day.textContent = dm == 0 ? pad(s.day) : dm == 1 ? s.weekEn : 'W' + pad(woy(s.date));
        day.style.fontSize = dm == 1 ? '28cqh' : '44cqh';
        dl.textContent = ''; dl.innerHTML = s.year + '.' + pad(s.month) + '.' + pad(s.day) + '<br>' + s.weekEn + ' · ' + (s.music ? '♪ ' + s.track.title : '静音');
        root.style.filter = s.night ? NIGHT : '';
      } };
    },
  });

  /* ---------- 9 setlist · 组间计时环 ---------- */
  VD.register({
    id: 'setlist', name: '极简举铁 · 组间计时',
    mount(root, ctx) {
      VD.css('setlist', `
        .f-setlist{background:#F3F2EE;color:#141413;font-family:${F.display}}
        .f-setlist .ringw{position:absolute;left:4cqw;top:50%;width:84cqh;height:84cqh;margin-top:-42cqh}
        .f-setlist .ringw svg{width:100%;height:100%;transform:rotate(0deg)}
        .f-setlist .tm{position:absolute;left:0;right:0;top:50%;transform:translateY(-54%);text-align:center;font-size:23cqh;font-weight:800;letter-spacing:-.05em;line-height:1;font-variant-numeric:tabular-nums}
        .f-setlist .sub{position:absolute;left:0;right:0;top:67%;text-align:center;font-size:3.3cqh;letter-spacing:.2em;color:#6b6a64;font-family:${F.mono}}
        .f-setlist .dark{position:absolute;right:0;top:0;bottom:0;width:48cqw;background:#141413;color:#F3F2EE;padding:9cqh 4cqw 8cqh 4cqw;display:flex;flex-direction:column}
        .f-setlist .k{font-size:2.8cqh;letter-spacing:.22em;color:#8d8b82;font-family:${F.mono}}
        .f-setlist .big{font-size:21cqh;font-weight:800;letter-spacing:-.05em;line-height:.95;color:#EAB32B}
        .f-setlist .sets{display:flex;gap:1.2cqw;margin-top:auto}
        .f-setlist .sets i{flex:1;height:14cqh;border:1px solid #55544d;border-radius:.8cqh;position:relative;overflow:hidden}
        .f-setlist .sets i::after{content:"";position:absolute;left:0;right:0;bottom:0;height:var(--f,0%);background:#EAB32B;transition:height .6s cubic-bezier(.3,1.4,.5,1)}
        .f-setlist .ln{display:flex;justify-content:space-between;font-size:3.6cqh;border-top:1px solid #3a3935;padding-top:1.6cqh;margin-top:2.4cqh}`);
      const NS = 'http://www.w3.org/2000/svg', R = 38, C = 2 * Math.PI * R;
      const trk = h('circle', { cx: 50, cy: 50, r: R, fill: 'none', stroke: '#dcdad2', 'stroke-width': 3 });
      const arc = h('circle', { cx: 50, cy: 50, r: R, fill: 'none', stroke: '#141413', 'stroke-width': 3, 'stroke-linecap': 'butt', 'stroke-dasharray': C, transform: 'rotate(-90 50 50)' });
      const dot = h('circle', { r: 2.6, fill: '#EAB32B', stroke: '#141413', 'stroke-width': .6 });
      const ticks = h('g', { html: Array.from({ length: 60 }, (_, i) => { const a = i * 6 * Math.PI / 180, l = i % 5 ? 1.2 : 2.6; return `<line x1="${50 + 44 * Math.sin(a)}" y1="${50 - 44 * Math.cos(a)}" x2="${50 + (44 + l) * Math.sin(a)}" y2="${50 - (44 + l) * Math.cos(a)}" stroke="#141413" stroke-width=".35" opacity="${i % 5 ? .35 : .9}"/>`; }).join('') });
      const ringw = h('div', { class: 'ringw' }, [h('svg', { viewBox: '0 0 100 100' }, [ticks, trk, arc, dot])]);
      const tm = h('div', { class: 'tm' }), sub = h('div', { class: 'sub' }, '');
      ringw.append(tm, sub);
      const big = h('div', { class: 'big' }), ctl = h('div', { class: 'k' }), l1 = h('span'), l2 = h('span'), l3 = h('span'), l4 = h('span');
      const sets = Array.from({ length: 10 }, () => h('i'));
      const dark = h('div', { class: 'dark' }, [ctl, h('div', { style: 'height:2cqh' }), big, h('div', { class: 'ln' }, [h('span', {}, '功率'), l1]), h('div', { class: 'ln', style: 'margin-top:1.2cqh' }, [h('span', {}, '电池温度'), l2]),
        h('div', { class: 'ln', style: 'margin-top:1.2cqh' }, [h('span', {}, '日期'), l3]), h('div', { class: 'sets' }, sets)]);
      root.append(ringw, dark);
      let rest0 = ctx.store.rest0 || 0, mode = ctx.store.mode || 0;
      ctx.tap(ringw, () => { ctx.store.rest0 = rest0 = Date.now(); ctx.vib(); arc.style.transition = 'stroke .15s'; arc.setAttribute('stroke', '#EAB32B'); setTimeout(() => arc.setAttribute('stroke', '#141413'), 250); });
      ctx.tap(big, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      return { tick(s) {
        const sec = s.secF, rest = rest0 ? (Date.now() - rest0) / 1000 : -1;
        arc.setAttribute('stroke-dashoffset', (C * (1 - sec / 60)).toFixed(2));
        const a = sec / 60 * 2 * Math.PI; dot.setAttribute('cx', 50 + R * Math.sin(a)); dot.setAttribute('cy', 50 - R * Math.cos(a));
        tm.textContent = s.hh + ':' + s.mi;
        sub.textContent = rest >= 0 && rest < 90 ? '组间休息 ' + Math.floor(rest / 60) + ':' + pad(Math.floor(rest % 60)) : '点按开始组间休息 · ' + pad(s.s);
        ctl.textContent = ['BATTERY', 'CHARGE RATE', 'TIME TO FULL'][mode] + (s.charging ? ' · ON' : ' · OFF');
        big.textContent = [s.batPct + '%', s.watts.toFixed(1) + 'W', s.charging ? (s.full ? '满' : s.etaMin + "′") : '--'][mode];
        big.style.color = s.lowBat ? '#ff5a3c' : '#EAB32B';
        l1.textContent = s.charging ? s.watts.toFixed(1) + ' W' : '未充电';
        l2.textContent = s.temp.toFixed(1) + '°C'; l2.style.color = tempHot(s.temp) ? '#ff5a3c' : '';
        l3.textContent = s.month + '月' + s.day + '日 ' + s.weekZh;
        const lit = s.bat * 10, pulse = s.charging ? (.5 + .5 * Math.sin(s.t * (1 + s.watts / 8))) : 0;
        sets.forEach((e, i) => { const f = clamp(lit - i, 0, 1); e.style.setProperty('--f', (i === Math.floor(lit) && s.charging ? clamp(f * 100 * (.75 + .25 * pulse), 0, 100) : f * 100) + '%'); });
        root.style.filter = s.night ? NIGHT : '';
      } };
    },
  });

  /* ---------- 10 editorial · 暗黑刊物 ---------- */
  VD.register({
    id: 'editorial', name: '暗黑刊物 · 客房封面',
    mount(root, ctx) {
      VD.css('editorial', `
        .f-editorial{background:#14120f;color:#efe8dc;font-family:${F.serif}}
        .f-editorial .hl{position:absolute;background:#efe8dc;opacity:.22}
        .f-editorial .mast{position:absolute;left:5cqw;top:7cqh;font-size:2.8cqh;letter-spacing:.42em;color:#d9b98c;font-family:${F.sans}}
        .f-editorial .iss{position:absolute;right:5cqw;top:7cqh;font-size:2.8cqh;letter-spacing:.2em;font-family:${F.sans};color:#a89f90}
        .f-editorial .t{position:absolute;left:3cqw;top:13cqh;font-size:54cqh;font-style:italic;font-weight:400;letter-spacing:-.045em;line-height:1;white-space:nowrap}
        .f-editorial .t em{color:#d9b98c;font-style:italic;display:inline-block;transition:opacity .4s;width:.22em;text-align:center}
        .f-editorial .t small{font-size:.17em;letter-spacing:.05em;color:#a89f90;margin-left:.25em;font-family:${F.sans};font-style:normal;vertical-align:.6em}
        .f-editorial .col{position:absolute;left:5cqw;right:5cqw;bottom:5.5cqh;display:grid;grid-template-columns:1.1fr 1.6fr 1fr;gap:3cqw;font-family:${F.sans};font-size:2.8cqh;line-height:1.2;color:#a89f90}
        .f-editorial .col b{display:block;font-family:${F.serif};font-style:italic;font-weight:400;font-size:5.6cqh;line-height:1.15;color:#efe8dc;margin-top:.8cqh}
        .f-editorial .gold{position:absolute;left:5cqw;right:5cqw;bottom:23cqh;height:2px;background:#d9b98c;transform-origin:left;transition:transform .8s}`);
      const hl = (st) => h('div', { class: 'hl', style: st });
      const em = h('em', {}, ':'), hh = h('span'), mi = h('span'), sm = h('small');
      const t = h('div', { class: 't' }, [hh, em, mi, sm]);
      const iss = h('div', { class: 'iss' }), b1 = h('b'), b2 = h('b'), b3 = h('b'), d1 = h('div'), d2 = h('div'), d3 = h('div');
      d1.append('DATE', b1); d2.append('SUITE STATUS', b2); d3.append('NOW PLAYING', b3);
      const gold = h('div', { class: 'gold' });
      root.append(h('div', { class: 'mast' }, 'THE VOLTDOCK REVIEW'), iss, hl('left:5cqw;right:5cqw;top:13cqh;height:1px'), t, gold, h('div', { class: 'col' }, [d1, d2, d3]), hl('left:5cqw;right:5cqw;bottom:6cqh;height:1px;display:none'));
      let sec = ctx.store.sec || 0, dm = ctx.store.dm || 0, m12 = 0;
      ctx.tap(t, () => { ctx.store.sec = sec = 1 - sec; ctx.vib(); });
      ctx.tap(d1, () => { ctx.store.dm = dm = (dm + 1) % 3; ctx.vib(); });
      return { tick(s) {
        hh.textContent = s.hh; mi.textContent = s.mi;
        sm.textContent = sec ? ':' + s.ss : s.p;
        em.style.opacity = s.charging ? (s.s % 2 ? .35 : 1) : .6;
        em.style.color = s.lowBat ? '#e0705a' : '#d9b98c';
        iss.textContent = 'VOL.' + s.month + ' · NO.' + pad(s.day) + ' · ' + s.monthEn;
        b1.textContent = dm == 0 ? s.month + '月' + s.day + '日' : dm == 1 ? s.weekZh + ' · ' + s.weekEn : '第 ' + woy(s.date) + ' 周';
        b2.textContent = s.charging ? (s.full ? '电量已满' : '充电中 ' + s.watts.toFixed(1) + 'W · ' + s.etaMin + ' 分') : '电池 ' + s.batPct + '% · ' + s.temp.toFixed(1) + '°C';
        b3.textContent = s.music ? s.track.title + ' — ' + s.track.artist : '静音';
        gold.style.transform = 'scaleX(' + s.bat.toFixed(3) + ')';
        gold.style.opacity = s.charging ? .6 + .4 * Math.sin(s.t * (1 + s.watts / 10)) ** 2 : .9;
        const warm = Math.sin(s.dayFrac * Math.PI); root.style.background = `hsl(${30 - warm * 6} ${14 + warm * 6}% ${6 + warm * 2.5}%)`;
        root.style.filter = s.night ? NIGHT : '';
      } };
    },
  });

  /* ---------- 11 soft · 烘焙计时 ---------- */
  VD.register({
    id: 'soft', name: '暖调生活 · 面包出炉',
    mount(root, ctx) {
      VD.css('soft', `
        .f-soft{background:#f7f3ee;color:#2b211b;font-family:${F.sans}}
        .f-soft .bento{position:absolute;inset:7cqh 4cqw;display:grid;grid-template-columns:1.25fr .55fr .8fr;grid-template-rows:1.5fr 1fr;gap:2.4cqh 1.4cqw}
        .f-soft .card{background:#fff;border-radius:5cqh;box-shadow:0 1.2cqh 3cqh rgba(120,80,40,.09);position:relative;overflow:hidden}
        .f-soft .time{grid-row:1/3;padding:4cqh 3cqw;display:flex;flex-direction:column;justify-content:space-between}
        .f-soft .time b{font-size:33cqh;font-weight:800;letter-spacing:-.06em;line-height:.85;white-space:nowrap;transition:transform .3s}
        .f-soft .oven{grid-column:2/4;background:#ff6a3d;color:#fff;border-radius:5cqh 5cqh 5cqh 14cqh;padding:3.5cqh 2.4cqw}
        .f-soft .oven b{display:block;font-size:20cqh;font-weight:800;letter-spacing:-.04em;line-height:1}
        .f-soft .liq{position:absolute;left:-10%;width:120%;bottom:0;height:var(--h,50%);background:rgba(255,255,255,.16);transition:height 1s}
        .f-soft .liq i{position:absolute;top:-2cqh;left:0;width:200%;height:4cqh;background:radial-gradient(circle at 50% 100%,rgba(255,255,255,.16) 49%,transparent 51%) 0 0/6cqh 4cqh;animation:sf-w var(--sp,4s) linear infinite}
        @keyframes sf-w{to{transform:translateX(-6cqh)}}
        .f-soft .sm{padding:2.6cqh 1.6cqw;font-size:3.2cqh;color:#8b7a6c;line-height:1.5}
        .f-soft .sm b{display:block;font-size:6.6cqh;color:#2b211b;letter-spacing:-.02em}
        .f-soft .pop{animation:sf-pop .6s cubic-bezier(.3,1.6,.5,1)}@keyframes sf-pop{40%{transform:scale(1.06) rotate(-1.5deg)}}`);
      const tm = h('b'), lab = h('div', { style: 'font-size:3.4cqh;color:#8b7a6c;letter-spacing:.04em' }), ft = h('div', { style: 'font-size:3.6cqh;color:#ff6a3d;font-weight:600' });
      const time = h('div', { class: 'card time' }, [lab, tm, ft]);
      const liq = h('div', { class: 'liq' }, [h('i')]), ob = h('b'), ol = h('div', { style: 'font-size:3.4cqh;opacity:.9;position:relative' }), op = h('div', { style: 'position:relative;font-size:3.3cqh;margin-top:1.4cqh;opacity:.9' });
      const oven = h('div', { class: 'card oven' }, [liq, h('div', { style: 'position:relative' }, [ol, ob, op])]);
      const sa = h('b'), sb = h('b'), c1 = h('div', { class: 'card sm' }), c2 = h('div', { class: 'card sm' });
      c1.append('电池温度', sa); c2.append('今日', sb);
      root.append(h('div', { class: 'bento' }, [time, oven, c1, c2]));
      let m12 = ctx.store.m12 || 0, wm = ctx.store.wm || 0;
      ctx.tap(time, () => { ctx.store.m12 = m12 = 1 - m12; ctx.vib(); });
      ctx.tap(oven, () => { oven.classList.remove('pop'); void oven.offsetWidth; oven.classList.add('pop'); ctx.vib(); });
      ctx.tap(c2, () => { ctx.store.wm = wm = (wm + 1) % 3; ctx.vib(); });
      return { tick(s) {
        tm.textContent = hhmm(s, m12);
        lab.textContent = s.dayFrac < .5 ? '早安 · 今天也要吃好' : s.dayFrac < .75 ? '下午茶时间到了' : '晚安 · 面团在发酵';
        ft.textContent = (s.music ? '♪ ' + s.track.title : s.month + '月' + s.day + '日 ' + s.weekZh);
        ol.textContent = s.charging ? '充电中 · 发酵 ' + s.watts.toFixed(1) + 'W' : s.lowBat ? '快没电了，插上吧' : '待机保温中';
        ob.textContent = s.batPct + '%';
        op.textContent = s.charging ? (s.full ? '出炉啦，已充满' : '预计 ' + s.etaMin + ' 分钟出炉') : '电池未在充电';
        liq.style.setProperty('--h', s.batPct + '%'); liq.firstChild.style.animationPlayState = s.charging ? 'running' : 'paused';
        root.style.setProperty('--sp', (5 - clamp(s.watts / 30, 0, 1) * 4).toFixed(2) + 's');
        oven.style.background = s.lowBat ? '#d9432a' : s.temp >= 36 ? '#e0452d' : '#ff6a3d';
        sa.textContent = s.temp.toFixed(1) + '°'; sa.style.color = tempHot(s.temp) ? '#d9432a' : '';
        sb.textContent = wm == 0 ? s.weekZh : wm == 1 ? '第' + woy(s.date) + '周' : s.month + '/' + s.day;
        root.style.filter = s.night ? NIGHT : '';
      } };
    },
  });

  /* ---------- 12 matcha · 茶席圆盘 ---------- */
  VD.register({
    id: 'matcha', name: '自然森系 · 茶席圆盘',
    mount(root, ctx) {
      VD.css('matcha', `
        .f-matcha{background:#f4f6f4;color:#1b4d3e;font-family:${F.sans}}
        .f-matcha .dial{position:absolute;left:5cqw;top:50%;width:88cqh;height:88cqh;margin-top:-44cqh;border-radius:50%;background:#1b4d3e;box-shadow:0 2cqh 5cqh rgba(27,77,62,.28)}
        .f-matcha .dial svg{position:absolute;inset:0;width:100%;height:100%}
        .f-matcha .right{position:absolute;left:52cqw;right:5cqw;top:12cqh;bottom:12cqh;display:flex;flex-direction:column}
        .f-matcha .dg{font-size:30cqh;font-weight:300;letter-spacing:-.05em;line-height:.9;font-variant-numeric:tabular-nums}
        .f-matcha .dg b{font-weight:700}
        .f-matcha .cap{margin-top:3cqh;font-size:3.6cqh;color:#5c7a6e;letter-spacing:.06em}
        .f-matcha .glass{margin-top:auto;display:flex;gap:1.4cqw;align-items:stretch}
        .f-matcha .glass>div{background:rgba(255,255,255,.7);backdrop-filter:blur(2cqh);border:1px solid rgba(27,77,62,.12);border-radius:3cqh;padding:2.4cqh 1.6cqw;font-size:3cqh;color:#5c7a6e;line-height:1.5}
        .f-matcha .glass b{display:block;font-size:8cqh;color:#1b4d3e;font-weight:600;letter-spacing:-.03em;line-height:1.1}
        .f-matcha .lf{transition:transform .7s cubic-bezier(.3,1.5,.5,1);transform-origin:50% 50%}`);
      const ticks = Array.from({ length: 60 }, (_, i) => { const a = i * 6 * Math.PI / 180, l = i % 5 ? 1.2 : 3; return `<line x1="${50 + 46 * Math.sin(a)}" y1="${50 - 46 * Math.cos(a)}" x2="${50 + (46 - l) * Math.sin(a)}" y2="${50 - (46 - l) * Math.cos(a)}" stroke="#f4f6f4" stroke-width="${i % 5 ? .25 : .6}" opacity="${i % 5 ? .5 : .95}"/>`; }).join('');
      const track = h('circle', { cx: 50, cy: 50, r: 38, fill: 'none', stroke: 'rgba(244,246,244,.14)', 'stroke-width': 2.2 });
      const batArc = h('path', { fill: 'none', stroke: '#9bd8b0', 'stroke-width': 2.2, 'stroke-linecap': 'round' });
      const hand = (w, l, c) => h('line', { x1: 50, y1: 50 + 6, x2: 50, y2: 50 - l, stroke: c, 'stroke-width': w, 'stroke-linecap': 'round' });
      const hH = hand(1.8, 22, '#f4f6f4'), hM = hand(1.2, 33, '#f4f6f4'), hS = hand(.5, 36, '#e8c46a');
      const lf = h('g', { class: 'lf', html: '<path d="M50 62C41 58 41 48 50 40C59 48 59 58 50 62Z" fill="#2f7a5f" opacity=".85"/><path d="M50 62V47" stroke="#f4f6f4" stroke-width=".5"/>' });
      const svg = h('svg', { viewBox: '0 0 100 100' }, [h('g', { html: ticks }), track, batArc, lf, hH, hM, hS, h('circle', { cx: 50, cy: 50, r: 1.6, fill: '#e8c46a' })]);
      const dial = h('div', { class: 'dial' }, svg);
      const dg = h('div', { class: 'dg' }), cap = h('div', { class: 'cap' }), g1 = h('b'), g2 = h('b'), g3 = h('b'), a1 = h('div'), a2 = h('div'), a3 = h('div');
      a1.append('电量', g1); a2.append('功率', g2); a3.append('日期', g3);
      const glass = h('div', { class: 'glass' }, [a1, a2, a3]);
      root.append(dial, h('div', { class: 'right' }, [dg, cap, glass]));
      let spin = 0, gm = ctx.store.gm || 0, m12 = ctx.store.m12 || 0;
      ctx.tap(dial, () => { spin += 360; lf.style.transform = `rotate(${spin}deg)`; ctx.vib(); });
      ctx.tap(dg, () => { ctx.store.m12 = m12 = 1 - m12; ctx.vib(); });
      ctx.tap(a3, () => { ctx.store.gm = gm = (gm + 1) % 3; ctx.vib(); });
      return { tick(s) {
        const rot = (e, deg) => e.setAttribute('transform', `rotate(${deg.toFixed(2)} 50 50)`);
        rot(hH, s.hrF * 30); rot(hM, s.minF * 6); rot(hS, s.secF * 6);
        batArc.setAttribute('d', arcPath(50, 50, 38, 0, Math.max(.02, s.bat * 2 * Math.PI - .001)));
        batArc.setAttribute('stroke', s.lowBat ? '#ff8a70' : tempHot(s.temp) ? '#f2b25a' : '#9bd8b0');
        batArc.style.opacity = s.charging ? .65 + .35 * Math.sin(s.t * (1 + s.watts / 6)) : 1;
        dial.style.background = s.dayFrac > .75 || s.dayFrac < .25 ? '#143a2f' : '#1b4d3e';
        dg.innerHTML = '<b>' + (m12 ? pad(s.h12) : s.hh) + '</b>:' + s.mi;
        cap.textContent = s.charging ? (s.full ? '茶已备好 · 电量充满' : '正在冲泡 · 预计 ' + s.etaMin + ' 分钟') : '静置中 · 电池 ' + s.temp.toFixed(1) + '°C';
        g1.textContent = s.batPct + '%'; g2.textContent = s.watts.toFixed(1) + 'W';
        g3.textContent = gm == 0 ? s.month + '/' + s.day : gm == 1 ? s.weekZh : 'W' + woy(s.date);
        g2.style.color = tempHot(s.temp) ? '#c4662a' : '';
        root.style.filter = s.night ? NIGHT : '';
      } };
    },
  });

  /* ---------- 13 paper · 磨砂插袋 ---------- */
  VD.register({
    id: 'paper', name: '磨砂收纳 · 扇形插袋',
    mount(root, ctx) {
      VD.css('paper', `
        .f-paper{background:linear-gradient(120deg,#ffffff,#e9ecf2);color:#2a2f3a;font-family:${F.sans}}
        .f-paper .fan{position:absolute;left:8cqw;bottom:14cqh;width:46cqw;height:70cqh}
        .f-paper .cd{position:absolute;left:0;bottom:0;width:36cqw;height:58cqh;border-radius:3.5cqh;transform-origin:10% 100%;transition:transform .7s cubic-bezier(.3,1.4,.5,1);box-shadow:0 1cqh 2.4cqh rgba(40,50,80,.14);padding:2.6cqh 1.6cqw;font-size:3cqh;font-weight:600;color:rgba(30,35,50,.7)}
        .f-paper .pk{position:absolute;left:8cqw;bottom:14cqh;width:46cqw;height:36cqh;border-radius:4cqh;background:rgba(255,255,255,.55);backdrop-filter:blur(2.4cqh);border:1px solid rgba(255,255,255,.9);box-shadow:0 2cqh 5cqh rgba(40,50,80,.14),inset 0 1px 0 #fff;padding:4cqh 2.4cqw}
        .f-paper .tm{font-size:25cqh;font-weight:700;letter-spacing:-.05em;line-height:.9;white-space:nowrap}
        .f-paper .st{position:absolute;right:11cqw;top:12cqh;width:30cqh;height:30cqh;border-radius:50%;background:#f7d478;border:1.6cqh solid #fff;box-shadow:0 1.4cqh 3cqh rgba(40,50,80,.2);display:flex;flex-direction:column;align-items:center;justify-content:center;transition:transform .9s cubic-bezier(.3,1.3,.5,1)}
        .f-paper .st b{font-size:9.5cqh;letter-spacing:-.04em;line-height:1}
        .f-paper .st span{font-size:2.8cqh;letter-spacing:.14em;color:rgba(40,40,30,.65)}
        .f-paper .pill{position:absolute;right:6cqw;bottom:14cqh;display:flex;gap:1cqw;align-items:center;padding:1.8cqh 2cqw;border-radius:99cqh;background:rgba(255,255,255,.6);backdrop-filter:blur(2cqh);border:1px solid #fff;box-shadow:0 1cqh 2.4cqh rgba(40,50,80,.12);font-size:3.4cqh;font-weight:600}
        .f-paper .pill i{display:block;width:12cqw;height:1.4cqh;border-radius:9cqh;background:rgba(40,50,80,.12);overflow:hidden}
        .f-paper .pill i u{display:block;height:100%;background:#2a2f3a;border-radius:9cqh;transition:width .8s}`);
      const cols = ['#cfe3ff', '#ffd7e0', '#f7d478'];
      const cards = cols.map((c, i) => h('div', { class: 'cd', style: `background:${c};z-index:${i}` }, ['便签', '待办', '灵感'][i]));
      const fan = h('div', { class: 'fan' }, cards);
      const tm = h('div', { class: 'tm' }), sub = h('div', { style: 'font-size:3.2cqh;color:#6c7488;margin-top:2cqh' });
      const pk = h('div', { class: 'pk', style: 'z-index:5' }, [tm, sub]);
      const sb = h('b'), ss = h('span'), st = h('div', { class: 'st' }, [ss, sb]);
      const pb = h('u'), pt = h('span'), pill = h('div', { class: 'pill' }, [h('i', {}, pb), pt]);
      root.append(fan, pk, st, pill);
      let open = ctx.store.open || 0, rot = 0, m = ctx.store.m || 0;
      const apply = () => cards.forEach((c, i) => c.style.transform = open ? `translate(${i * 4}cqw,${-i * 9}cqh) rotate(${-4 + i * 7}deg)` : `translate(${i * 1.4}cqw,${-i * 3}cqh) rotate(${i * 2}deg)`);
      apply();
      ctx.tap(pk, () => { ctx.store.open = open = 1 - open; apply(); ctx.vib(); });
      ctx.tap(st, () => { rot += 360; st.style.transform = `rotate(${rot}deg) scale(${1 + (rot / 360 % 2 ? .06 : 0)})`; ctx.vib(); });
      ctx.tap(pill, () => { ctx.store.m = m = (m + 1) % 3; ctx.vib(); });
      return { tick(s) {
        tm.textContent = s.hh + ':' + s.mi;
        sub.textContent = s.charging ? '正在收纳电量 · ' + s.watts.toFixed(1) + 'W' : '未充电 · 电池 ' + s.temp.toFixed(1) + '°C';
        cards[0].textContent = '便签 · ' + s.month + '月' + s.day + '日'; cards[1].textContent = '待办 · ' + s.unread + ' 条消息'; cards[2].textContent = s.music ? '♪ ' + s.track.title : '灵感 · 静音';
        const bob = s.charging ? Math.sin(s.t * (1 + s.watts / 8)) * (.8 + s.watts / 30) : 0;
        fan.style.transform = `translateY(${bob.toFixed(2)}cqh) rotate(${(s.tilt * 3).toFixed(2)}deg)`;
        ss.textContent = s.weekEn; sb.textContent = pad(s.day);
        pb.style.width = s.batPct + '%'; pb.style.background = s.lowBat ? '#e0553a' : tempHot(s.temp) ? '#e08a2a' : '#2a2f3a';
        pt.textContent = [s.batPct + '%', s.watts.toFixed(1) + 'W', s.charging ? s.etaMin + '′' : '--'][m];
        const w = Math.sin(s.dayFrac * Math.PI); root.style.background = `linear-gradient(120deg,hsl(${215 - w * 10} 40% ${96 + w * 3}%),hsl(220 ${20 + w * 4}% ${90 - (1 - w) * 5}%))`;
        root.style.filter = s.night ? NIGHT : '';
      } };
    },
  });

  /* ---------- 14 bluepage · 听记转写 ---------- */
  VD.register({
    id: 'bluepage', name: '蓝页听记 · 实时转写',
    mount(root, ctx) {
      VD.css('bluepage', `
        .f-bluepage{background:linear-gradient(160deg,#327AB8,#0875D8 70%);color:#EBF3FA;font-family:${F.sans}}
        .f-bluepage .wave{position:absolute;left:5cqw;right:5cqw;top:8cqh;height:40cqh;display:flex;align-items:center;gap:.5cqw}
        .f-bluepage .wave i{flex:1;background:#EBF3FA;border-radius:9cqh;height:10%;opacity:.85;transform-origin:center}
        .f-bluepage .tm{position:absolute;left:4.4cqw;top:44cqh;font-size:42cqh;font-weight:700;letter-spacing:-.055em;line-height:.9;white-space:nowrap}
        .f-bluepage .card{position:absolute;right:4cqw;bottom:7cqh;width:34cqw;height:44cqh;background:rgba(235,243,250,.95);color:#212D39;border-radius:3.6cqh;padding:3cqh 2cqw;box-shadow:0 2cqh 5cqh rgba(10,40,80,.25);font-size:3.3cqh;line-height:1.55;overflow:hidden}
        .f-bluepage .card p{margin:0;display:flex;gap:1cqw;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
        .f-bluepage .card p span{color:#0875D8;font-family:${F.mono};font-size:2.8cqh;min-width:7.5cqw}
        .f-bluepage .rec{position:absolute;left:5cqw;bottom:7cqh;display:flex;align-items:center;gap:1cqw;font-size:3.4cqh;letter-spacing:.04em}
        .f-bluepage .dot{width:4.6cqh;height:4.6cqh;border-radius:50%;background:#fff;display:flex;align-items:center;justify-content:center;transition:transform .3s}
        .f-bluepage .dot::after{content:"";width:2.2cqh;height:2.2cqh;background:#e8483a;border-radius:50%;transition:all .3s}
        .f-bluepage .dot.p::after{border-radius:.4cqh}
        .f-bluepage .bt{position:absolute;right:4cqw;top:8cqh;height:40cqh;display:none}`);
      const N = 48, bars = Array.from({ length: N }, () => h('i'));
      const wave = h('div', { class: 'wave' }, bars);
      const tm = h('div', { class: 'tm' }), dot = h('div', { class: 'dot' }), rl = h('span'), rec = h('div', { class: 'rec' }, [dot, rl]);
      const ps = [h('p'), h('p'), h('p'), h('p')], card = h('div', { class: 'card' }, ps);
      root.append(wave, tm, rec, card);
      let paused = ctx.store.paused || 0, m = ctx.store.m || 0, m12 = ctx.store.m12 || 0;
      const rnd = VD.rng(14);
      const seeds = bars.map(() => rnd() * 6.28);
      const sync = () => dot.classList.toggle('p', !!paused);
      sync();
      ctx.tap(dot, () => { ctx.store.paused = paused = 1 - paused; sync(); ctx.vib(); });
      ctx.tap(tm, () => { ctx.store.m12 = m12 = 1 - m12; ctx.vib(); });
      ctx.tap(card, () => { ctx.store.m = m = (m + 1) % 2; ctx.vib(); });
      const stamp = (s, back) => { const t = new Date(s.date.getTime() - back * 1000); return pad(t.getHours()) + ':' + pad(t.getMinutes()); };
      return { tick(s) {
        const lit = Math.round(s.bat * N), amp = s.music ? 1 : .22, sp = 1.2 + s.watts / 10;
        bars.forEach((b, i) => {
          const v = paused ? .08 : (.2 + .8 * Math.abs(Math.sin(s.t * sp + seeds[i]) * Math.cos(s.t * .7 + i * .3))) * amp;
          b.style.height = (clamp(v, .05, 1) * 100).toFixed(1) + '%';
          b.style.opacity = i < lit ? .95 : .28;
          b.style.background = i < lit ? (s.lowBat ? '#ffb4a6' : '#EBF3FA') : '#EBF3FA';
        });
        tm.textContent = hhmm(s, m12);
        rl.textContent = paused ? '已暂停' : '录音中 · ' + (s.charging ? '充电 ' + s.watts.toFixed(1) + 'W' : '电池 ' + s.batPct + '%');
        const L = m == 0
          ? [['现在', s.month + '月' + s.day + '日 ' + s.weekZh], ['电量', s.batPct + '%' + (s.charging ? '，' + (s.full ? '已充满' : '约 ' + s.etaMin + ' 分钟充满') : '，未充电')], ['温度', '电池 ' + s.temp.toFixed(1) + '°C' + (tempHot(s.temp) ? ' 偏高' : ' 正常')], ['播放', s.music ? s.track.title + ' · ' + s.track.artist : '无']]
          : [['待办', s.unread + ' 条未读消息'], ['闹钟', s.alarm], ['步数', s.steps + ' 步'], ['天气', s.weather.c + ' ' + s.weather.t + '°C']];
        ps.forEach((p, i) => { const k = p.firstChild; const txt = (i < 3 ? stamp(s, (3 - i) * 7) : stamp(s, 0)) + ' ' + L[i][0] + '：' + L[i][1]; if (p.dataset.v !== txt) { p.dataset.v = txt; p.innerHTML = '<span>' + txt.slice(0, 5) + '</span>' + txt.slice(6).replace(/&/g, '&amp;').replace(/</g, '&lt;'); } });
        ps[3].style.fontWeight = 600;
        root.style.filter = s.night ? NIGHT : '';
      } };
    },
  });
})();
