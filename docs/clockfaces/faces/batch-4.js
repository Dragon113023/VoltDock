/* batch-4: styles n=22..28 (chengtu, fintech, daozher, pastelblock, sugarnotes, volt, wentang) */
(function () {
  const { h, pad, clamp, F } = VD;
  const NIGHT = 'sepia(1) hue-rotate(-40deg) saturate(1.4) brightness(.5)';
  const info = (s, m) => m === 0 ? (s.charging ? `充电中 ${s.watts.toFixed(1)}W` : '未充电 · 电池供电')
    : m === 1 ? `电池 ${s.temp.toFixed(1)}°C` : (s.charging ? `预计 ${s.etaMin} 分满` : `剩余 ${s.batPct}%`);
  const clock = (s, mode) => mode ? `${pad(s.h12)}:${s.mi}` : `${s.hh}:${s.mi}`;

  /* ---------- 22 橙途打车 · 行程进度 ---------- */
  VD.register({
    id: 'chengtu',
    name: '橙途打车 · 行程进度条',
    mount(root, ctx) {
      VD.css('chengtu', `
        .f-chengtu{background:#faf9f7;color:#1e2227;font-family:${F.sans};display:grid;grid-template-columns:55% 45%}
        .f-chengtu .l{padding:9cqh 4cqw 8cqh 5cqw;display:flex;flex-direction:column;justify-content:space-between}
        .f-chengtu .tag{font-size:5.2cqh;font-weight:600;color:#ec5a13;letter-spacing:.08em}
        .f-chengtu .big{font-size:50cqh;font-weight:800;letter-spacing:-.05em;line-height:.8;font-variant-numeric:tabular-nums;margin-left:-.5cqh}
        .f-chengtu .sub{font-size:5.4cqh;font-weight:500;opacity:.65}
        .f-chengtu .r{background:#fff0e5;padding:9cqh 4.5cqw 8cqh 3.5cqw;display:flex;flex-direction:column;justify-content:space-between;border-left:1px solid #ec5a1333}
        .f-chengtu .trk{position:relative;height:3.2cqh;border-radius:2cqh;background:#1e22271a;margin:14cqh 0 0}
        .f-chengtu .fill{position:absolute;left:0;top:0;bottom:0;border-radius:2cqh;background:repeating-linear-gradient(115deg,#ec5a13 0 1.6cqh,#f27a3d 1.6cqh 3.2cqh);background-size:6cqh 100%;transition:background-color .5s}
        .f-chengtu .car{position:absolute;top:-5.5cqh;width:12cqh;height:7cqh;margin-left:-6cqh;background:#1e2227;border-radius:3cqh 3cqh 1.4cqh 1.4cqh;transition:left .6s}
        .f-chengtu .car:after{content:'';position:absolute;left:2cqh;right:2cqh;top:1.2cqh;height:2.2cqh;background:#ec5a13;border-radius:1cqh}
        .f-chengtu .ends{display:flex;justify-content:space-between;font-size:4.4cqh;font-weight:600;margin-top:3cqh}
        .f-chengtu .fare{background:#1e2227;color:#faf9f7;border-radius:3cqh;padding:5cqh 3cqw;transition:transform .35s cubic-bezier(.3,1.6,.5,1)}
        .f-chengtu .fare b{display:block;font-size:11cqh;letter-spacing:-.03em;color:#ec5a13;line-height:1}
        .f-chengtu .fare i{font-style:normal;font-size:4.6cqh;opacity:.8}`);
      const big = h('div', { class: 'big' }, '00:00'), sub = h('div', { class: 'sub' });
      const fill = h('div', { class: 'fill' }), car = h('div', { class: 'car' });
      const eo = h('span', {}, '出发 0%'), ed = h('span', {}, '到站 100%');
      const fb = h('b', {}, '--'), fi = h('i', {}, '');
      const fare = h('div', { class: 'fare' }, [fi, fb]);
      root.append(h('div', { class: 'l' }, [h('div', { class: 'tag' }, '橙途 · 行程中'), big, sub]),
        h('div', { class: 'r' }, [h('div', {}, [h('div', { class: 'trk' }, [fill, car]), h('div', { class: 'ends' }, [eo, ed])]), fare]));
      let mode = ctx.store.mode || 0, m24 = ctx.store.m24 || 0;
      ctx.tap(big, () => { ctx.store.m24 = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(fare, () => { ctx.store.mode = mode = (mode + 1) % 3; fare.style.transform = 'scale(.94) rotate(-1.5deg)'; setTimeout(() => fare.style.transform = '', 160); ctx.vib(); });
      return {
        tick(s) {
          big.textContent = clock(s, m24);
          sub.textContent = `${s.weekZh} · ${s.month}月${s.day}日 · ${s.weather.c} ${s.weather.t}°`;
          fill.style.width = s.batPct + '%'; car.style.left = s.batPct + '%';
          fill.style.backgroundPositionX = s.charging ? (-(s.t * (6 + s.watts * 0.8) % 6)) + 'cqh' : '0';
          fill.style.backgroundColor = s.lowBat ? '#d93025' : '';
          fill.style.filter = s.lowBat ? 'hue-rotate(-30deg) saturate(2)' : s.temp > 40 ? 'hue-rotate(-20deg) saturate(2.5)' : '';
          eo.textContent = `出发 ${s.batPct}%`; ed.textContent = s.full ? '已到站' : '到站 100%';
          fb.textContent = mode === 0 ? s.batPct + '%' : mode === 1 ? s.temp.toFixed(1) + '°C' : (s.charging ? s.etaMin + ' min' : '--');
          fi.textContent = info(s, mode);
          root.style.filter = s.night ? NIGHT : '';
        },
      };
    },
  });

  /* ---------- 23 冰青数据 · 看板 ---------- */
  VD.register({
    id: 'fintech',
    name: '冰青数据 · 走势看板',
    mount(root, ctx) {
      VD.css('fintech', `
        .f-fintech{background:linear-gradient(120deg,#d6f4f8,#eefafb 60%);color:#172026;font-family:${F.display};padding:6cqh 3cqw;display:grid;grid-template-columns:1.7fr 1fr;grid-template-rows:1.55fr 1fr;gap:3cqh 1.4cqw}
        .f-fintech .main{grid-row:1/3;background:#172026;color:#e8fbfd;border-radius:3.5cqh;padding:6cqh 3cqw;position:relative;overflow:hidden;display:flex;flex-direction:column;justify-content:space-between}
        .f-fintech .big{font-size:38cqh;font-weight:700;letter-spacing:-.05em;line-height:.8;font-variant-numeric:tabular-nums}
        .f-fintech .big small{font-size:9cqh;color:#22b8cf;letter-spacing:0;margin-left:1cqw;font-weight:600}
        .f-fintech .lab{font-size:4.2cqh;letter-spacing:.14em;color:#22b8cf;font-weight:600}
        .f-fintech svg{position:absolute;left:0;right:0;bottom:0;width:100%;height:46%}
        .f-fintech .c1{background:#fff;border-radius:3cqh;padding:4.5cqh 1.8cqw;display:flex;flex-direction:column;justify-content:space-between;border:1px solid #22b8cf44}
        .f-fintech .c2{border-radius:3cqh;padding:4.5cqh 1.8cqw;background:#22b8cf;color:#06242a;display:flex;flex-direction:column;justify-content:space-between}
        .f-fintech b{font-size:13cqh;line-height:.9;letter-spacing:-.04em}
        .f-fintech .d{font-size:4.2cqh;font-weight:600}`);
      const big = h('div', { class: 'big' }), lab = h('div', { class: 'lab' }, '碳资产 · 电量走势');
      const dateEl = h('div', { class: 'lab', style: 'color:#9adbe6' });
      const chart = h('svg', { viewBox: '0 0 100 40', preserveAspectRatio: 'none', html: '<defs><linearGradient id="fta" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#22b8cf" stop-opacity=".5"/><stop offset="1" stop-color="#22b8cf" stop-opacity="0"/></linearGradient></defs>' });
      const area = h('polygon', { fill: 'url(#fta)' }), line = h('polyline', { fill: 'none', stroke: '#22b8cf', 'stroke-width': '.7', 'vector-effect': 'non-scaling-stroke', style: 'stroke-width:2px' });
      chart.append(area, line);
      const v1 = h('b', {}, ''), d1 = h('div', { class: 'd' }), v2 = h('b', {}, ''), d2 = h('div', { class: 'd' });
      const c1 = h('div', { class: 'c1' }, [d1, v1]), c2 = h('div', { class: 'c2' }, [d2, v2]);
      root.append(h('div', { class: 'main' }, [h('div', {}, [lab, h('div', { style: 'height:3cqh' }), big]), dateEl, chart]), c1, c2);
      let mode = ctx.store.mode || 0, wk = ctx.store.wk || 0, m24 = ctx.store.m24 || 0;
      ctx.tap(c1, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      ctx.tap(big, () => { ctx.store.m24 = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(dateEl, () => { ctx.store.wk = wk = (wk + 1) % 3; });
      const r = VD.rng(7), noise = Array.from({ length: 24 }, () => r() - .5);
      return {
        tick(s) {
          big.innerHTML = clock(s, m24) + '<small>' + s.ss + '</small>';
          const start = new Date(s.date.getFullYear(), 0, 1), wn = Math.ceil(((s.date - start) / 864e5 + start.getDay() + 1) / 7);
          dateEl.textContent = wk === 0 ? `${s.year}.${pad(s.month)}.${pad(s.day)}` : wk === 1 ? s.weekEn + ' · ' + s.weekZh : `W${wn} · 第${wn}周`;
          const sl = s.charging ? 1 : -1, ph = (s.t * (0.2 + s.watts / 30)) % 1; const pts = [];
          for (let i = 0; i < 24; i++) { const v = clamp(s.bat - (23 - i) * .012 * sl + noise[i] * .06 * (1 - i / 30) * (1 + Math.sin(s.t + i) * .1 * ph), .02, 1); pts.push((i * 100 / 23).toFixed(1) + ',' + (38 - v * 34).toFixed(1)); }
          line.setAttribute('points', pts.join(' ')); area.setAttribute('points', '0,40 ' + pts.join(' ') + ' 100,40');
          line.style.stroke = s.lowBat ? '#ff5a5f' : s.temp > 40 ? '#ffb020' : '#22b8cf';
          d1.textContent = ['电量', '功率', '预计满电'][mode];
          v1.textContent = mode === 0 ? s.batPct + '%' : mode === 1 ? s.watts.toFixed(1) + 'W' : (s.charging ? s.etaMin + 'm' : '—');
          d2.textContent = s.charging ? '▲ 充入中' : '▼ 放电中'; v2.textContent = s.temp.toFixed(1) + '°';
          c2.style.background = s.temp > 40 ? '#ffb020' : s.charging ? '#22b8cf' : '#9adbe6';
          root.style.filter = s.night ? NIGHT : '';
        },
      };
    },
  });

  /* ---------- 24 到这儿 · 夜行导航表盘 ---------- */
  VD.register({
    id: 'daozher',
    name: '到这儿 · 接驾雷达',
    mount(root, ctx) {
      VD.css('daozher', `
        .f-daozher{background:#101e2a;color:#f8f6f1;font-family:${F.sans};display:grid;grid-template-columns:100cqh 1fr;align-items:center}
        .f-daozher svg{width:92cqh;height:92cqh;margin:4cqh}
        .f-daozher .t{padding:0 4cqw 0 3cqw;display:flex;flex-direction:column;gap:3cqh}
        .f-daozher .k{font-size:4.6cqh;letter-spacing:.2em;color:#dbee4c}
        .f-daozher .eta{font-size:36cqh;font-weight:800;letter-spacing:-.05em;line-height:.85;color:#dbee4c;font-variant-numeric:tabular-nums}
        .f-daozher .eta small{font-size:8cqh;color:#f8f6f1;margin-left:1cqw;letter-spacing:0;font-weight:500}
        .f-daozher .row{display:flex;gap:2cqw;font-size:5cqh;opacity:.85;border-top:1px solid #f8f6f133;padding-top:3cqh}
        .f-daozher .chip{background:#dbee4c;color:#101e2a;font-weight:700;border-radius:5cqh;padding:1.5cqh 2cqw;font-size:4.6cqh}`);
      let tk = '';
      for (let i = 0; i < 60; i++) { const a = i * 6, m = i % 5 === 0; tk += `<line x1="100" y1="${m ? 8 : 11}" x2="100" y2="14.5" transform="rotate(${a} 100 100)" stroke="${m ? '#f8f6f1' : '#f8f6f155'}" stroke-width="${m ? 2.2 : 1}"/>`; }
      const arc = h('circle', { cx: 100, cy: 100, r: 78, fill: 'none', stroke: '#dbee4c', 'stroke-width': 5, 'stroke-linecap': 'round', transform: 'rotate(-90 100 100)' });
      const ring = h('circle', { cx: 100, cy: 100, r: 30, fill: 'none', stroke: '#dbee4c', 'stroke-width': 1, opacity: 0 });
      const hh = h('line', { x1: 100, y1: 108, x2: 100, y2: 58, stroke: '#f8f6f1', 'stroke-width': 6, 'stroke-linecap': 'round' });
      const mm = h('line', { x1: 100, y1: 112, x2: 100, y2: 34, stroke: '#f8f6f1', 'stroke-width': 3.5, 'stroke-linecap': 'round' });
      const ss = h('line', { x1: 100, y1: 118, x2: 100, y2: 28, stroke: '#dbee4c', 'stroke-width': 1.6 });
      const dial = h('svg', { viewBox: '0 0 200 200' });
      dial.append(h('circle', { cx: 100, cy: 100, r: 78, fill: 'none', stroke: '#f8f6f122', 'stroke-width': 5 }), arc, ring, h('g', { html: tk }), hh, mm, ss, h('circle', { cx: 100, cy: 100, r: 5, fill: '#dbee4c' }));
      const k = h('div', { class: 'k' }), eta = h('div', { class: 'eta' }), row = h('div', { class: 'row' }), chip = h('span', { class: 'chip' });
      root.append(dial, h('div', { class: 't' }, [k, eta, row, chip]));
      let mode = ctx.store.mode || 0, pulse = 0;
      ctx.tap(dial, () => { pulse = performance.now(); ctx.vib(); });
      ctx.tap(eta, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      const C = 2 * Math.PI * 78;
      return {
        tick(s) {
          hh.setAttribute('transform', `rotate(${s.hrF * 30} 100 100)`); mm.setAttribute('transform', `rotate(${s.minF * 6} 100 100)`);
          ss.setAttribute('transform', `rotate(${s.secF * 6} 100 100)`);
          arc.setAttribute('stroke-dasharray', `${C * s.bat} ${C}`);
          arc.setAttribute('stroke', s.lowBat ? '#ff6b57' : s.temp > 40 ? '#ffb020' : '#dbee4c');
          const p = (performance.now() - pulse) / 900; if (p >= 0 && p < 1) { ring.setAttribute('r', 30 + p * 60); ring.setAttribute('opacity', 1 - p); } else ring.setAttribute('opacity', 0);
          const sweep = s.charging ? (s.t * s.watts / 12) % 1 : 0; ss.setAttribute('opacity', s.charging ? .6 + .4 * Math.sin(sweep * 6.28) ** 2 : 1);
          k.textContent = s.charging ? '接驾中 · 实时' : '待命 · 电池供电';
          eta.innerHTML = mode === 0 ? `${s.charging ? s.etaMin : '--'}<small>分钟到满</small>` : mode === 1 ? `${s.batPct}<small>% 电量</small>` : `${s.watts.toFixed(1)}<small>W 功率</small>`;
          row.textContent = `${s.hh}:${s.mi} · ${s.weekZh} · 电池 ${s.temp.toFixed(1)}°C`;
          chip.textContent = s.full ? '已到达' : s.charging ? '车辆接近中' : s.lowBat ? '电量不足' : '等待接单';
          root.style.filter = s.night ? NIGHT : '';
        },
      };
    },
  });

  /* ---------- 25 马卡龙撞色 · 双色块 ---------- */
  VD.register({
    id: 'pastelblock',
    name: '马卡龙撞色 · 时分色卡',
    mount(root, ctx) {
      VD.css('pastelblock', `
        .f-pastelblock{background:#fff;font-family:${F.display};color:#161616;display:grid;grid-template-columns:1.25fr 1fr .52fr;grid-template-rows:1fr 1fr;gap:2.4cqh 1cqw;padding:5cqh 2cqw}
        .f-pastelblock .a{grid-row:1/3;background:#d8f3ea;border-radius:5cqh;position:relative;overflow:hidden}
        .f-pastelblock .b{grid-row:1/3;background:#ebe3fa;border-radius:5cqh;position:relative;overflow:hidden}
        .f-pastelblock .num{position:absolute;left:3cqw;bottom:4cqh;font-size:52cqh;font-weight:800;letter-spacing:-.06em;line-height:.78;z-index:2;font-variant-numeric:tabular-nums}
        .f-pastelblock .b .num{left:2.5cqw}
        .f-pastelblock .lq{position:absolute;left:-10%;width:120%;bottom:0;background:#a9e4cf;transition:height .8s;border-radius:40% 40% 0 0 / 8% 8% 0 0}
        .f-pastelblock .cap{position:absolute;left:3cqw;top:4cqh;font-size:4.4cqh;font-weight:600;z-index:2;opacity:.7}
        .f-pastelblock .pill{border-radius:6cqh;background:#161616;color:#fff;display:flex;align-items:center;justify-content:center;font-size:4.6cqh;font-weight:600;text-align:center;line-height:1.3;transition:transform .3s cubic-bezier(.3,1.6,.5,1),background .3s}
        .f-pastelblock .pill.o{background:#fff;color:#161616;border:1px solid #161616}
        .f-pastelblock .dot{position:absolute;right:1.2cqw;bottom:3cqh;width:17cqh;height:17cqh;border-radius:50%;background:#161616;display:flex;align-items:center;justify-content:center;color:#fff;font-weight:700;font-size:6cqh;z-index:3;box-shadow:0 1.2cqh 3cqh #0004}`);
      const hn = h('div', { class: 'num' }), mn = h('div', { class: 'num' });
      const lq = h('div', { class: 'lq' }), lbl = h('div', { class: 'cap' }, '时'), lb2 = h('div', { class: 'cap' }, '分');
      const a = h('div', { class: 'a' }, [lq, lbl, hn]), b = h('div', { class: 'b' }, [lb2, mn]);
      const p1 = h('div', { class: 'pill' }, ''), p2 = h('div', { class: 'pill o' }, '');
      const dot = h('div', { class: 'dot' });
      root.append(a, b, p1, p2, h('div', { style: 'position:relative;grid-column:3;grid-row:1/3;pointer-events:none' }, [dot]));
      root.lastChild.style.cssText += ';position:absolute;right:0;bottom:0;width:30cqh;height:30cqh;grid-column:auto;grid-row:auto';
      let m24 = ctx.store.m24 || 0, sec = ctx.store.sec || 0;
      const sq = (e) => { e.style.transform = 'scale(.9)'; setTimeout(() => e.style.transform = '', 150); };
      ctx.tap(p1, () => { ctx.store.m24 = m24 = 1 - m24; sq(p1); ctx.vib(); });
      ctx.tap(p2, () => { ctx.store.sec = sec = 1 - sec; sq(p2); ctx.vib(); });
      return {
        tick(s) {
          hn.textContent = m24 ? pad(s.h12) : s.hh; mn.textContent = sec ? s.ss : s.mi; lb2.textContent = sec ? '秒' : '分';
          lq.style.height = (s.batPct * .9 + 6) + '%'; lq.style.background = s.lowBat ? '#f5b1a8' : s.temp > 40 ? '#f7d28a' : '#a9e4cf';
          lq.style.transform = `translateX(${Math.sin(s.t * (1 + s.watts / 10)) * (s.charging ? 3 : 0.5)}cqw)`;
          p1.textContent = m24 ? '12 小时制' : '24 小时制'; p2.textContent = sec ? '显示分钟' : '显示秒钟';
          dot.textContent = s.batPct + '%'; dot.style.transform = `scale(${s.charging ? 1 + Math.sin(s.t * (2 + s.watts / 6)) * .05 : 1})`;
          dot.style.background = s.lowBat ? '#d9482b' : '#161616';
          root.style.filter = s.night ? NIGHT : '';
        },
      };
    },
  });

  /* ---------- 26 糖记墨绘 · 竖排海报 ---------- */
  VD.register({
    id: 'sugarnotes',
    name: '糖记墨绘 · 竖排手账',
    mount(root, ctx) {
      VD.css('sugarnotes', `
        .f-sugarnotes{background:#fed5d6;color:#171715;font-family:${F.display};display:grid;grid-template-columns:34% 30% 36%}
        .f-sugarnotes .c1{padding:5cqh 2cqw 14cqh 4cqw;display:flex;flex-direction:column;justify-content:center}
        .f-sugarnotes .tm{font-size:41cqh;font-weight:900;letter-spacing:-.07em;line-height:.76;font-variant-numeric:tabular-nums}
        .f-sugarnotes .c2{background:#edf6d6;position:relative;overflow:hidden;border-left:2px solid #171715;border-right:2px solid #171715;display:flex;align-items:center;justify-content:center}
        .f-sugarnotes .glass{position:relative;width:19cqh;height:56cqh;border:1cqh solid #171715;border-top-width:0;border-radius:0 0 7cqh 7cqh;overflow:hidden;background:#fff8;transition:transform .5s cubic-bezier(.3,1.8,.5,1)}
        .f-sugarnotes .liq{position:absolute;left:-30%;right:-30%;bottom:0;background:#171715;border-radius:45% 45% 0 0 / 6cqh 6cqh 0 0;transition:height .8s}
        .f-sugarnotes .pc{position:absolute;left:0;right:0;top:6cqh;text-align:center;font-size:7cqh;font-weight:900;mix-blend-mode:difference;color:#fff;z-index:2}
        .f-sugarnotes .c3{background:#fde9d1;padding:7cqh 2.5cqw 14cqh;display:flex;flex-direction:column;justify-content:space-between}
        .f-sugarnotes .dt{font-size:10cqh;font-weight:900;letter-spacing:-.03em;line-height:1}
        .f-sugarnotes .wk{display:flex;gap:.8cqw}
        .f-sugarnotes .wk i{flex:1;aspect-ratio:1;border:2px solid #171715;border-radius:50%;font-style:normal;font-size:4.4cqh;font-weight:800;display:flex;align-items:center;justify-content:center;transition:background .3s,color .3s,transform .3s cubic-bezier(.3,1.8,.5,1)}
        .f-sugarnotes .pill{position:absolute;left:50%;bottom:4cqh;transform:translateX(-50%);background:#171715;color:#fff;border-radius:6cqh;padding:2.4cqh 3cqw;font-size:5cqh;font-weight:700;white-space:nowrap;z-index:5;transition:transform .3s}`);
      const hh = h('div', { class: 'tm' }), mm = h('div', { class: 'tm', style: 'margin-top:1cqh;color:transparent;-webkit-text-stroke:.5cqh #171715' });
      const liq = h('div', { class: 'liq' }), pc = h('div', { class: 'pc' }), glass = h('div', { class: 'glass' }, [liq]);
      const dt = h('div', { class: 'dt' }), wkd = h('div', { class: 'wk' }), pill = h('div', { class: 'pill' });
      const days = ['日', '一', '二', '三', '四', '五', '六'].map((x, i) => h('i', {}, x));
      days.forEach((d, i) => { wkd.append(d); ctx.tap(d, () => { const st = ctx.store.done = ctx.store.done || {}; st[i] = !st[i]; ctx.vib(); }); });
      root.append(h('div', { class: 'c1' }, [hh, mm]), h('div', { class: 'c2' }, [glass, pc]),
        h('div', { class: 'c3' }, [h('div', {}, [h('div', { style: 'font-size:4.4cqh;font-weight:700;letter-spacing:.1em;margin-bottom:2cqh' }, '今日手账'), dt]), wkd]), pill);
      let m24 = ctx.store.m24 || 0, mode = ctx.store.mode || 0;
      ctx.tap(hh, () => { ctx.store.m24 = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(glass, () => { glass.style.transform = 'rotate(-8deg) scale(1.06)'; setTimeout(() => glass.style.transform = '', 260); ctx.vib(); });
      ctx.tap(pill, () => { ctx.store.mode = mode = (mode + 1) % 3; pill.style.transform = 'translateX(-50%) scale(.94)'; setTimeout(() => pill.style.transform = 'translateX(-50%)', 140); });
      return {
        tick(s) {
          hh.textContent = m24 ? pad(s.h12) : s.hh; mm.textContent = s.mi;
          liq.style.height = s.batPct + '%'; pc.textContent = s.batPct;
          liq.style.transform = `translateX(${Math.sin(s.t * (1 + s.watts / 8)) * (s.charging ? 14 : 3)}%) rotate(${s.tilt * 6}deg)`;
          liq.style.background = s.lowBat ? '#d9362b' : s.temp > 40 ? '#e07b00' : '#171715';
          dt.textContent = `${s.month}月${s.day}日 ${s.weekZh}`;
          days.forEach((d, i) => { const on = ctx.store.done && ctx.store.done[i], today = i === s.dow; d.style.background = on ? '#171715' : today ? '#fed5d6' : 'transparent'; d.style.color = on ? '#fff' : '#171715'; d.style.transform = on ? 'rotate(-8deg)' : ''; });
          pill.textContent = info(s, mode);
          root.style.filter = s.night ? NIGHT : '';
        },
      };
    },
  });

  /* ---------- 27 暗黑电光 · 秒条图 ---------- */
  VD.register({
    id: 'volt',
    name: '暗黑电光 · 秒数条形',
    mount(root, ctx) {
      VD.css('volt', `
        .f-volt{background:#0a0b0a;color:#f4f6ee;font-family:${F.display}}
        .f-volt .big{position:absolute;left:4cqw;top:6cqh;font-size:56cqh;font-weight:900;letter-spacing:-.06em;line-height:.8;font-variant-numeric:tabular-nums;font-style:italic}
        .f-volt .big em{color:#dff61c}
        .f-volt .bars{position:absolute;left:4cqw;right:4cqw;bottom:5cqh;height:30cqh;display:flex;align-items:flex-end;gap:.35cqw}
        .f-volt .bars i{flex:1;background:#2a2d28;border-radius:.4cqw;height:30%;transition:background .2s}
        .f-volt .blk{position:absolute;right:4cqw;top:6cqh;width:22cqw;height:48cqh;background:#181a18;border-radius:3cqh;padding:4cqh 1.6cqw;display:flex;flex-direction:column;justify-content:space-between;border:1px solid #dff61c33;overflow:hidden}
        .f-volt .blk b{font-size:20cqh;font-weight:900;color:#dff61c;line-height:.85;letter-spacing:-.05em;position:relative;font-style:italic}
        .f-volt .blk span{font-size:4.4cqh;font-weight:600;letter-spacing:.1em;opacity:.8;position:relative}
        .f-volt .blk u{position:absolute;left:0;bottom:0;width:100%;background:#dff61c22;transition:height .8s}
        .f-volt .dt{position:absolute;left:4.4cqw;top:62cqh;font-size:5cqh;letter-spacing:.14em;font-weight:600;opacity:.7}`);
      const big = h('div', { class: 'big' }), dt = h('div', { class: 'dt' });
      const bars = h('div', { class: 'bars' }); const bs = [];
      for (let i = 0; i < 60; i++) { const b = h('i'); bs.push(b); bars.append(b); }
      const u = h('u'), bb = h('b'), sp = h('span'), blk = h('div', { class: 'blk' }, [u, sp, bb]);
      root.append(big, dt, blk, bars);
      let m24 = ctx.store.m24 || 0, mode = ctx.store.mode || 0;
      ctx.tap(big, () => { ctx.store.m24 = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(blk, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      let last = -1;
      return {
        tick(s) {
          big.innerHTML = `${m24 ? pad(s.h12) : s.hh}<em>:</em>${s.mi}`; dt.textContent = `${s.weekEn} · ${s.monthEn} ${pad(s.day)} · 秒 ${s.ss}`;
          const cur = Math.floor(s.secF);
          for (let i = 0; i < 60; i++) {
            const on = i <= cur; let hgt = on ? 36 + (i / 59) * 24 : 20;
            if (s.music) hgt += Math.abs(Math.sin(s.t * 6 + i * .7)) * 28 * (on ? 1 : .6);
            if (i === cur) hgt = 100 - (s.secF - cur) * 14;
            bs[i].style.height = hgt + '%';
          }
          if (cur !== last) { last = cur; const hot = s.temp > 40 ? '#ff8a1c' : s.lowBat ? '#ff4d3a' : '#dff61c'; bs.forEach((b, i) => b.style.background = i <= cur ? hot : '#2a2d28'); }
          u.style.height = s.batPct + '%'; u.style.opacity = s.charging ? .6 + .4 * Math.sin(s.t * (2 + s.watts / 5)) : .4;
          sp.textContent = ['BATTERY', 'POWER', 'TO FULL'][mode] + (s.charging ? ' ⚡' : '');
          bb.textContent = mode === 0 ? s.batPct + '%' : mode === 1 ? s.watts.toFixed(1) + 'W' : (s.charging ? s.etaMin + "'" : '--');
          bb.style.color = s.lowBat ? '#ff4d3a' : s.temp > 40 ? '#ff8a1c' : '#dff61c';
          root.style.filter = s.night ? 'sepia(1) hue-rotate(-40deg) saturate(2) brightness(.55)' : '';
        },
      };
    },
  });

  /* ---------- 28 稳糖日记 · 平稳曲线 ---------- */
  VD.register({
    id: 'wentang',
    name: '稳糖日记 · 日内曲线',
    mount(root, ctx) {
      VD.css('wentang', `
        .f-wentang{background:linear-gradient(135deg,#f2efeb,#f3e9e1);color:#252525;font-family:${F.serif};padding:7cqh 4cqw 6cqh;display:grid;grid-template-columns:42% 58%}
        .f-wentang .l{display:flex;flex-direction:column;justify-content:space-between}
        .f-wentang .big{font-size:36cqh;font-weight:600;letter-spacing:-.04em;line-height:.85;font-variant-numeric:tabular-nums}
        .f-wentang .k{font-family:${F.sans};font-size:4.4cqh;color:#252525aa;letter-spacing:.1em}
        .f-wentang .tag{display:inline-block;align-self:flex-start;font-family:${F.sans};background:#dfe4d1;border-radius:5cqh;padding:1.8cqh 2cqw;font-size:4.6cqh;font-weight:700;transition:background .4s}
        .f-wentang .r{position:relative;background:#fffaf4aa;border-radius:4cqh;padding:3cqh 1.5cqw;box-shadow:0 1cqh 4cqh #f39d6422}
        .f-wentang .r svg{width:100%;height:100%;display:block}
        .f-wentang .dock{position:absolute;right:2cqw;top:4cqh;background:#252525;color:#f2efeb;font-family:${F.sans};border-radius:4cqh;padding:2cqh 2cqw;font-size:5cqh;font-weight:700}`);
      const fy = (x) => 50 - 22 * Math.exp(-((x - .3) ** 2) / .004) * .9 - 26 * Math.exp(-((x - .55) ** 2) / .005) * .8 - 22 * Math.exp(-((x - .8) ** 2) / .004) - 6 * Math.sin(x * 9);
      let d = ''; for (let i = 0; i <= 120; i++) { const x = i / 120; d += (i ? 'L' : 'M') + (x * 200).toFixed(1) + ' ' + fy(x).toFixed(1); }
      const svg = h('svg', { viewBox: '0 0 200 80', preserveAspectRatio: 'xMidYMid meet' });
      const mk = (a) => h('line', Object.assign({ stroke: '#25252522', 'stroke-width': .4 }, a));
      svg.append(h('rect', { x: 0, y: 36, width: 200, height: 24, fill: '#dfe4d1', opacity: .8, rx: 3 }),
        mk({ x1: 0, y1: 36, x2: 200, y2: 36 }), mk({ x1: 0, y1: 60, x2: 200, y2: 60 }));
      for (let i = 0; i <= 24; i += 6) svg.append(h('text', { x: i * 200 / 24, y: 77, 'font-size': 4.5, 'text-anchor': i === 24 ? 'end' : i ? 'middle' : 'start', fill: '#25252599', 'font-family': 'sans-serif' }, String(pad(i))));
      const path = h('path', { d, fill: 'none', stroke: '#f39d64', 'stroke-width': 2.2, 'stroke-linecap': 'round' });
      const halo = h('circle', { r: 7, fill: '#f39d64', opacity: .25 }), dot = h('circle', { r: 3.4, fill: '#252525' });
      svg.append(path, halo, dot);
      const big = h('div', { class: 'big' }), k = h('div', { class: 'k' }), tag = h('div', { class: 'tag' }), dock = h('div', { class: 'dock' });
      root.append(h('div', { class: 'l' }, [k, big, tag]), h('div', { class: 'r' }, [svg, dock]));
      let m24 = ctx.store.m24 || 0, mode = ctx.store.mode || 0, wk = ctx.store.wk || 0;
      ctx.tap(big, () => { ctx.store.m24 = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(dock, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      ctx.tap(k, () => { ctx.store.wk = wk = (wk + 1) % 3; });
      let pulse = 0; ctx.tap(svg, () => { pulse = performance.now(); ctx.vib(); });
      return {
        tick(s) {
          big.textContent = clock(s, m24);
          const start = new Date(s.year, 0, 1), wn = Math.ceil(((s.date - start) / 864e5 + start.getDay() + 1) / 7), doy = Math.floor((s.date - start) / 864e5) + 1;
          k.textContent = wk === 0 ? `${s.month}月${s.day}日 · ${s.weekZh}` : wk === 1 ? `第 ${wn} 周` : `今年第 ${doy} 天`;
          const x = s.dayFrac * 200, y = fy(s.dayFrac); dot.setAttribute('cx', x); dot.setAttribute('cy', y); halo.setAttribute('cx', x); halo.setAttribute('cy', y);
          const p = (performance.now() - pulse) / 800, beat = s.charging ? 1 + Math.sin(s.t * (2 + s.watts / 5)) * .3 : 1;
          halo.setAttribute('r', (p >= 0 && p < 1 ? 7 + p * 22 : 7 * beat)); halo.setAttribute('opacity', p >= 0 && p < 1 ? .4 * (1 - p) : .25);
          const hot = s.temp > 40, low = s.lowBat;
          path.setAttribute('stroke', low ? '#d9482b' : hot ? '#e07b00' : '#f39d64');
          tag.textContent = low ? '电量偏低 · 请充电' : hot ? `电池偏热 ${s.temp.toFixed(1)}°C` : s.full ? '已充满 · 状态平稳' : s.charging ? '平稳充电 · 达标' : '电量平稳 · 达标';
          tag.style.background = low ? '#f6c9bd' : hot ? '#f7d9a8' : '#dfe4d1';
          dock.textContent = mode === 0 ? `${s.batPct}%` : mode === 1 ? (s.charging ? s.watts.toFixed(1) + 'W' : '0W') : (s.charging ? `${s.etaMin} 分满` : `${s.temp.toFixed(1)}°C`);
          root.style.filter = s.night ? NIGHT : '';
        },
      };
    },
  });
})();
