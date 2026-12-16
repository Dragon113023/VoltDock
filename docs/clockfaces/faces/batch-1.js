/* batch-1: qingke, calm, orbit, waylight, hera, bento, studio */
(function () {
  const { h, pad, clamp, F } = VD;
  const NIGHT = 'sepia(1) hue-rotate(-45deg) saturate(2.2) brightness(.5)';
  const night = (root, s) => { root.style.filter = s.night ? NIGHT : ''; };
  const warn = (t) => (t >= 40 ? '#e5484d' : t >= 36 ? '#e8a13a' : '');
  const etaTxt = (s) => (!s.charging ? '未充电' : s.full ? '已充满' : `预计 ${s.etaMin} 分满`);
  const status = (s) => (s.charging ? `充电中 ${s.watts.toFixed(1)}W · ${etaTxt(s)}` : s.lowBat ? `电量低 ${s.batPct}% · 请接入电源` : `未充电 · 电池 ${s.temp.toFixed(1)}°C`);
  const cyc = (s, m) => (m === 0 ? s.batPct + '%' : m === 1 ? (s.charging ? s.watts.toFixed(1) + 'W' : '0W') : s.charging ? (s.full ? '满' : s.etaMin + '′') : '--');
  const CYCN = ['电量', '功率', '剩余'];
  const clock = (s, m) => (m ? `${pad(s.h12)}:${s.mi}` : `${s.hh}:${s.mi}`);
  const svg = (tag, a, k) => h(tag, a, k);

  /* 1 ─ qingke: pearl timetable + mint→lemon ring */
  VD.register({
    id: 'qingke', name: '轻课排课 · 今日课表',
    mount(root, ctx) {
      VD.css('qingke', `
        .f-qingke{background:radial-gradient(120% 90% at 8% 0%,#fff 0,#f7f7f8 55%,#eef1ee 100%);color:#1c1e22;font-family:${F.sans};display:grid;grid-template-columns:47% 53%}
        .f-qingke .l{position:relative;padding:9cqh 0 0 5cqw}
        .f-qingke .tm{font-size:38cqh;font-weight:300;letter-spacing:-.05em;line-height:.85;font-variant-numeric:tabular-nums}
        .f-qingke .dt{margin-top:5cqh;font-size:5.4cqh;letter-spacing:.04em;color:#6b6f76}
        .f-qingke .st{position:absolute;left:5cqw;bottom:7cqh;font-size:4.6cqh;color:#1c1e22;background:rgba(255,255,255,.7);border:1px solid rgba(28,30,34,.08);padding:1.6cqh 2.2cqh;border-radius:9cqh;backdrop-filter:blur(8px);transition:color .4s}
        .f-qingke .r{padding:8cqh 4cqw 8cqh 0;display:grid;grid-template-columns:auto 1fr;gap:0 3cqw;align-items:center}
        .f-qingke .ring{width:36cqh;height:36cqh;position:relative;align-self:start}
        .f-qingke .ring b{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;font-size:9cqh;font-weight:600}
        .f-qingke .ring i{font-style:normal;font-size:3.2cqh;color:#8a8e95;letter-spacing:.2em}
        .f-qingke .rows{display:flex;flex-direction:column;gap:1.4cqh;align-self:stretch;justify-content:center}
        .f-qingke .row{display:grid;grid-template-columns:11cqh 1fr auto;align-items:center;padding:2.2cqh 2.4cqh;border-radius:3cqh;font-size:4.6cqh;color:#8a8e95;border-bottom:1px solid rgba(28,30,34,.07);transition:all .6s}
        .f-qingke .row.on{background:linear-gradient(100deg,#A8D5BE,#F2DF8A);color:#1c1e22;box-shadow:0 2cqh 5cqh rgba(168,213,190,.5);transform:translateX(-2cqw) scale(1.04);font-weight:600}
        .f-qingke .row.done{opacity:.45;text-decoration:line-through}
        .f-qingke .row small{font-size:3.2cqh;opacity:.7}`);
      const T = [['09:00', '垫上普拉提', '8/10'], ['11:00', '核心力量', '6/8'], ['14:30', '私教 · 林悦', '1/1'], ['17:00', '器械进阶', '7/8'], ['19:30', '拉伸放松', '9/12']];
      const tm = h('div', { class: 'tm' }), dt = h('div', { class: 'dt' }), st = h('div', { class: 'st' });
      const num = h('b'), lab = h('i');
      const arc = svg('circle', { cx: 50, cy: 50, r: 42, fill: 'none', stroke: 'url(#qg)', 'stroke-width': 7, 'stroke-linecap': 'round', transform: 'rotate(-90 50 50)' });
      const dot = svg('g', {}, svg('circle', { cx: 50, cy: 8, r: 3, fill: '#1c1e22' }));
      const ring = h('div', { class: 'ring' }, [svg('svg', { viewBox: '0 0 100 100', style: 'width:100%;height:100%', html: '<defs><linearGradient id="qg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#A8D5BE"/><stop offset="1" stop-color="#F2DF8A"/></linearGradient></defs><circle cx="50" cy="50" r="42" fill="none" stroke="rgba(28,30,34,.07)" stroke-width="7"/>' }), num, lab]);
      ring.firstChild.append(arc, dot);
      const rows = T.map((r) => h('div', { class: 'row' }, [h('span', {}, r[0]), h('span', {}, r[1]), h('small', {}, r[2] + ' 人')]));
      root.append(h('div', { class: 'l' }, [tm, dt, st]), h('div', { class: 'r' }, [ring, h('div', { class: 'rows' }, rows)]));
      let m24 = ctx.store.m24 || 0, mode = ctx.store.mode || 0;
      ctx.tap(tm, () => { ctx.store.m24 = m24 ^= 1; ctx.vib(); });
      ctx.tap(ring, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); ring.animate([{ transform: 'scale(.94)' }, { transform: 'scale(1)' }], { duration: 300, easing: 'ease-out' }); });
      return { tick(s) {
        tm.textContent = clock(s, m24); dt.textContent = `${s.month}月${s.day}日 ${s.weekZh} · 今日 ${T.length} 节课`;
        st.textContent = status(s); st.style.color = warn(s.temp) || (s.lowBat ? '#e5484d' : '');
        const L = 2 * Math.PI * 42; arc.setAttribute('stroke-dasharray', `${L * s.bat} ${L}`);
        arc.setAttribute('stroke', s.lowBat ? '#e5484d' : 'url(#qg)');
        dot.setAttribute('transform', `rotate(${s.charging ? (s.t * (20 + s.watts * 4)) % 360 : 0} 50 50)`);
        dot.style.opacity = s.charging ? 1 : 0;
        num.textContent = cyc(s, mode); lab.textContent = CYCN[mode];
        const cur = clamp(Math.floor(s.dayFrac * T.length * 1.0 + 0.0), 0, T.length - 1);
        rows.forEach((r, i) => { r.className = 'row' + (i === cur ? ' on' : i < cur ? ' done' : ''); });
        night(root, s);
      } };
    },
  });

  /* 2 ─ calm: soft aurora, serif, floating soundscape card */
  VD.register({
    id: 'calm', name: '柔光治愈 · 睡前声景',
    mount(root, ctx) {
      VD.css('calm', `
        .f-calm{background:linear-gradient(135deg,#9fe6d0 0%,#bfe8f8 100%);color:#18211e;font-family:${F.serif};transition:background 1s}
        .f-calm .orb{position:absolute;border-radius:50%;filter:blur(5cqh);will-change:transform}
        .f-calm .tm{position:absolute;left:5cqw;bottom:6cqh;font-size:44cqh;font-weight:400;letter-spacing:-.03em;line-height:.8}
        .f-calm .tm span{font-size:9cqh;margin-left:1cqw;opacity:.6;letter-spacing:0}
        .f-calm .gr{position:absolute;left:5.4cqw;top:8cqh;font-size:6cqh;letter-spacing:.2em;opacity:.7}
        .f-calm .card{position:absolute;right:4cqw;top:9cqh;width:34cqw;height:70cqh;border-radius:6cqh;background:rgba(255,255,255,.38);border:1px solid rgba(255,255,255,.7);backdrop-filter:blur(14px);box-shadow:0 4cqh 12cqh rgba(24,33,30,.14);padding:5cqh 2.4cqw;display:flex;flex-direction:column;justify-content:space-between;transition:transform .5s cubic-bezier(.2,.8,.2,1)}
        .f-calm .card h3{margin:0;font-size:7.5cqh;font-weight:500}
        .f-calm .card p{margin:.6cqh 0 0;font-size:4cqh;opacity:.65;font-family:${F.sans}}
        .f-calm .wv{display:flex;align-items:center;gap:.5cqw;height:20cqh}
        .f-calm .wv i{flex:1;background:#18211e;border-radius:1cqh;opacity:.75;transform-origin:center}
        .f-calm .ft{font-size:3.8cqh;font-family:${F.sans};display:flex;justify-content:space-between;opacity:.8}
        .f-calm .bar{height:1.2cqh;border-radius:1cqh;background:rgba(24,33,30,.12);overflow:hidden}
        .f-calm .bar b{display:block;height:100%;background:#18211e}`);
      const o1 = h('div', { class: 'orb', style: 'left:22cqw;top:-10cqh;width:46cqh;height:46cqh;background:#e8fff5' });
      const o2 = h('div', { class: 'orb', style: 'left:44cqw;top:40cqh;width:36cqh;height:36cqh;background:#fff4d6;opacity:.8' });
      const gr = h('div', { class: 'gr' }), tm = h('div', { class: 'tm' });
      const bars = Array.from({ length: 22 }, () => h('i'));
      const title = h('h3'), art = h('p'), bar = h('b'), f1 = h('span'), f2 = h('span');
      const card = h('div', { class: 'card' }, [h('div', {}, [title, art]), h('div', { class: 'wv' }, bars), h('div', {}, [h('div', { class: 'bar' }, bar), h('div', { class: 'ft', style: 'margin-top:2cqh' }, [f1, f2])])]);
      root.append(o1, o2, gr, tm, card);
      let sec = ctx.store.sec || 0, paused = ctx.store.paused || 0;
      ctx.tap(tm, () => { ctx.store.sec = sec ^= 1; ctx.vib(); });
      ctx.tap(card, () => { ctx.store.paused = paused ^= 1; ctx.vib(); card.style.transform = 'scale(.97)'; setTimeout(() => (card.style.transform = ''), 160); });
      return { tick(s) {
        const hr = s.h24; gr.textContent = hr < 5 ? '夜深了' : hr < 11 ? '早安' : hr < 14 ? '午安' : hr < 18 ? '下午好' : hr < 22 ? '晚上好' : '该入睡了';
        tm.innerHTML = `${s.hh}:${s.mi}` + (sec ? `<span>${s.ss}</span>` : '');
        const bp = 0.5 + 0.5 * Math.sin(s.t * (0.4 + s.watts / 30));
        o1.style.transform = `translate(${Math.sin(s.t * .2) * 4}cqw,${bp * 4}cqh) scale(${1 + bp * .15})`; o2.style.transform = `translate(${Math.cos(s.t * .15) * 5}cqw,0)`;
        const dim = s.dayFrac; root.style.background = `linear-gradient(135deg,hsl(${160 + dim * 40},70%,${s.lowBat ? 80 : 78 - Math.abs(dim - .5) * 20}%),hsl(${195 + dim * 20},75%,86%))`;
        const play = s.music && !paused; title.textContent = s.track.title; art.textContent = play ? `${s.track.artist} · 声景播放中` : `${s.track.artist} · 已暂停`;
        bars.forEach((b, i) => { const a = play ? 0.2 + 0.8 * Math.abs(Math.sin(s.t * 2.2 + i * .7) * Math.cos(s.t * .9 + i * .3)) : .1; b.style.height = a * 100 + '%'; });
        const p = ((s.t % s.track.dur) / s.track.dur); bar.style.width = p * 100 + '%';
        const e = Math.floor(s.t % s.track.dur); f1.textContent = `${Math.floor(e / 60)}:${pad(e % 60)}`; f2.textContent = `电池 ${s.batPct}% · ${s.temp.toFixed(1)}°C`;
        f2.style.color = warn(s.temp); card.style.boxShadow = s.charging ? `0 4cqh ${12 + bp * 8}cqh rgba(24,33,30,${.14 + bp * .06})` : '';
        night(root, s);
      } };
    },
  });

  /* 3 ─ orbit: midnight analog dial with indigo horizon */
  VD.register({
    id: 'orbit', name: '夜轨助手 · 暮色表盘',
    mount(root, ctx) {
      VD.css('orbit', `
        .f-orbit{background:radial-gradient(70% 60% at 30% 118%,#263386 0,rgba(38,51,134,.35) 45%,transparent 75%),#040506;color:#EFEFF3;font-family:${F.sans}}
        .f-orbit .dial{position:absolute;left:6cqw;top:7cqh;width:86cqh;height:86cqh}
        .f-orbit .pill{position:absolute;right:5cqw;padding:2.6cqh 3cqh;border-radius:8cqh;background:rgba(200,203,230,.09);border:1px solid rgba(200,203,230,.16);backdrop-filter:blur(10px);font-size:4.4cqh;color:#C8CBE6;transition:all .5s;white-space:nowrap}
        .f-orbit .big{position:absolute;right:5cqw;top:12cqh;font-size:30cqh;font-weight:200;letter-spacing:-.04em;line-height:.9;color:#EFEFF3}
        .f-orbit .big small{font-size:6cqh;color:#C8CBE6;letter-spacing:.1em;margin-left:1cqw;font-weight:400}`);
      const NS = 'http://www.w3.org/2000/svg';
      let ticks = ''; for (let i = 0; i < 60; i++) { const a = i * 6 * Math.PI / 180, r1 = i % 5 ? 44 : 41, x = Math.sin(a), y = -Math.cos(a); ticks += `<line x1="${50 + x * r1}" y1="${50 + y * r1}" x2="${50 + x * 46}" y2="${50 + y * 46}" stroke="${i % 5 ? 'rgba(200,203,230,.3)' : '#C8CBE6'}" stroke-width="${i % 5 ? .3 : .6}"/>`; }
      const hand = (w, len, c) => svg('line', { x1: 50, y1: 50 + 6, x2: 50, y2: 50 - len, stroke: c, 'stroke-width': w, 'stroke-linecap': 'round' });
      const hh = hand(1.8, 24, '#EFEFF3'), mh = hand(1.1, 35, '#EFEFF3'), sh = hand(.4, 40, '#8f9bff');
      const arc = svg('circle', { cx: 50, cy: 50, r: 36, fill: 'none', stroke: '#8f9bff', 'stroke-width': 1.2, 'stroke-linecap': 'round', transform: 'rotate(-90 50 50)' });
      const pulse = svg('circle', { cx: 50, cy: 50, r: 36, fill: 'none', stroke: '#8f9bff', 'stroke-width': .3 });
      const dial = svg('svg', { class: 'dial', viewBox: '0 0 100 100', html: ticks + '<circle cx="50" cy="50" r="36" fill="none" stroke="rgba(200,203,230,.12)" stroke-width="1.2"/>' });
      dial.append(arc, pulse, hh, mh, sh, svg('circle', { cx: 50, cy: 50, r: 1.6, fill: '#040506', stroke: '#8f9bff', 'stroke-width': .6 }));
      const big = h('div', { class: 'big' }), p1 = h('div', { class: 'pill', style: 'top:56cqh' }), p2 = h('div', { class: 'pill', style: 'top:70cqh' });
      root.append(dial, big, p1, p2);
      let show = ctx.store.show ?? 1, mode = ctx.store.mode || 0;
      ctx.tap(dial, () => { ctx.store.show = show ^= 1; ctx.vib(); });
      ctx.tap(p1, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      return { tick(s) {
        hh.setAttribute('transform', `rotate(${s.hrF * 30} 50 50)`); mh.setAttribute('transform', `rotate(${s.minF * 6} 50 50)`); sh.setAttribute('transform', `rotate(${s.secF * 6} 50 50)`);
        const L = 2 * Math.PI * 36; arc.setAttribute('stroke-dasharray', `${L * s.bat * .98} ${L}`); arc.setAttribute('stroke', s.lowBat ? '#ff6b6b' : warn(s.temp) || '#8f9bff');
        const ph = (s.t * (.3 + s.watts / 12)) % 1; pulse.setAttribute('r', s.charging ? 36 + ph * 8 : 36); pulse.setAttribute('opacity', s.charging ? 1 - ph : 0);
        big.style.opacity = show ? 1 : 0; big.innerHTML = `${s.hh}:${s.mi}<small>${s.weekEn}</small>`;
        p1.textContent = `${CYCN[mode]} ${cyc(s, mode)} · ${s.charging ? '充电中' : '未充电'}`;
        p2.textContent = s.music ? `♪ ${s.track.title} — ${s.track.artist}` : `明日 07:30 起 · 闹钟 ${s.alarm}`;
        p2.style.borderColor = s.music ? 'rgba(143,155,255,' + (.3 + .3 * Math.sin(s.t * 3)) + ')' : '';
        root.style.backgroundPosition = ''; root.style.opacity = 1; night(root, s);
      } };
    },
  });

  /* 4 ─ waylight: fog blue, vertical stacked numerals, route drawer */
  VD.register({
    id: 'waylight', name: '雾蓝寻光 · 行程纵轴',
    mount(root, ctx) {
      VD.css('waylight', `
        .f-waylight{background:radial-gradient(60% 80% at 100% 100%,rgba(255,214,170,.7),transparent 60%),radial-gradient(50% 70% at 0 0,rgba(205,190,240,.55),transparent 65%),#b6c0ce;color:#536ca3;font-family:${F.display}}
        .f-waylight .v{position:absolute;left:4cqw;top:3cqh;font-size:48cqh;font-weight:700;line-height:.82;letter-spacing:-.06em;color:#3f5486}
        .f-waylight .v div:last-child{color:rgba(83,108,163,.5);font-weight:300}
        .f-waylight .dr{position:absolute;left:30cqw;right:4cqw;bottom:6cqh;top:14cqh;border-radius:5cqh;background:rgba(219,227,238,.55);border:1px solid rgba(255,255,255,.6);backdrop-filter:blur(12px);padding:5cqh 3cqw;box-shadow:0 3cqh 9cqh rgba(60,80,120,.18)}
        .f-waylight .hd{display:flex;justify-content:space-between;font-size:4.4cqh;letter-spacing:.12em;color:#536ca3}
        .f-waylight .rt{position:absolute;left:3cqw;right:3cqw;top:30cqh;height:22cqh}
        .f-waylight .stop{position:absolute;top:0;transform:translateX(-50%);font-size:3.6cqh;text-align:center;white-space:nowrap}
        .f-waylight .stop i{display:block;width:3cqh;height:3cqh;border-radius:50%;margin:0 auto 1.4cqh;background:#dbe3ee;border:.5cqh solid #536ca3;transition:background .6s}
        .f-waylight .ln{position:absolute;left:0;right:0;top:1.5cqh;height:.5cqh;background:rgba(83,108,163,.25)}
        .f-waylight .ln b{display:block;height:100%;background:#536ca3}
        .f-waylight .knob{position:absolute;right:3cqw;bottom:5cqh;width:19cqh;height:19cqh;border-radius:50%;background:#536ca3;color:#dbe3ee;display:flex;flex-direction:column;align-items:center;justify-content:center;font-size:6cqh;font-weight:600;box-shadow:inset 0 .8cqh 1.6cqh rgba(255,255,255,.25),0 2cqh 4cqh rgba(60,80,120,.35);transition:transform .4s}
        .f-waylight .knob small{font-size:2.8cqh;font-weight:400;opacity:.8;letter-spacing:.15em}
        .f-waylight .msg{position:absolute;left:3cqw;bottom:6cqh;font-size:4.2cqh;color:#3f5486;max-width:50%}`);
      const hv = h('div'), mv = h('div'), v = h('div', { class: 'v' }, [hv, mv]);
      const S = [['08:00', '雾港咖啡'], ['11:30', '旧城步道'], ['15:00', '钟楼观景'], ['19:00', '河岸晚餐'], ['22:00', '返程']];
      const hd1 = h('span'), hd2 = h('span');
      const ln = h('b'), stops = S.map((x, i) => h('div', { class: 'stop', style: `left:${i * 25}%` }, [h('i'), h('b', {}, x[0]), h('div', { style: 'opacity:.7;margin-top:.6cqh' }, x[1])]));
      const rt = h('div', { class: 'rt' }, [h('div', { class: 'ln' }, ln), ...stops]);
      const kn = h('div', { class: 'knob' }, [h('span'), h('small')]), msg = h('div', { class: 'msg' });
      const dr = h('div', { class: 'dr' }, [h('div', { class: 'hd' }, [hd1, hd2]), rt, msg, kn]);
      root.append(v, dr);
      let mode = ctx.store.mode || 0, dm = ctx.store.dm || 0;
      ctx.tap(kn, () => { ctx.store.mode = mode = (mode + 1) % 3; kn.style.transform = 'rotate(120deg) scale(.92)'; setTimeout(() => (kn.style.transform = ''), 350); ctx.vib(); });
      ctx.tap(hd1, () => { ctx.store.dm = dm = (dm + 1) % 3; ctx.vib(); });
      return { tick(s) {
        hv.textContent = s.hh; mv.textContent = s.mi;
        const woy = Math.ceil(((s.date - new Date(s.year, 0, 1)) / 864e5 + new Date(s.year, 0, 1).getDay() + 1) / 7);
        hd1.textContent = dm === 0 ? `${s.monthEn} ${s.day} · ${s.weekEn}` : dm === 1 ? `第 ${woy} 周 · ${s.weekZh}` : `${s.year} 年 ${s.month} 月 ${s.day} 日`; hd2.textContent = `${s.weather.t}° ${s.weather.c}`;
        const f = clamp((s.h24 + s.mi / 60 - 8) / 14, 0, 1); ln.style.width = f * 100 + '%';
        stops.forEach((st, i) => { st.firstChild.style.background = i / 4 <= f ? '#536ca3' : ''; });
        kn.firstChild.textContent = cyc(s, mode); kn.lastChild.textContent = CYCN[mode];
        kn.style.background = s.lowBat ? '#c4505a' : warn(s.temp) || '';
        const a = s.charging ? 0.5 + 0.5 * Math.sin(s.t * (1 + s.watts / 6)) : 0; kn.style.boxShadow = `inset 0 .8cqh 1.6cqh rgba(255,255,255,.25),0 2cqh ${4 + a * 6}cqh rgba(${s.charging ? '255,190,130' : '60,80,120'},.4)`;
        msg.textContent = status(s); night(root, s);
      } };
    },
  });

  /* 5 ─ hera: white gallery, ceramic vase as battery */
  VD.register({
    id: 'hera', name: '纯净画廊 · 器物陈列',
    mount(root, ctx) {
      VD.css('hera', `
        .f-hera{background:#fff;color:#121212;font-family:${F.sans}}
        .f-hera .tm{position:absolute;left:5cqw;top:6cqh;font-size:34cqh;font-weight:200;letter-spacing:-.05em;line-height:.9}
        .f-hera .cap{position:absolute;left:5.3cqw;top:50cqh;font-size:3.8cqh;letter-spacing:.3em;color:#8a8a8a}
        .f-hera .tile{position:absolute;border-radius:2cqh;overflow:hidden}
        .f-hera .vs{right:27cqw;top:8cqh;width:23cqw;height:84cqh;background:#f5e6e4}
        .f-hera .t2{right:4cqw;top:8cqh;width:20cqw;height:38cqh;background:#e4e6df;font-size:4cqh;padding:4cqh 1.6cqw}
        .f-hera .t3{right:4cqw;top:50cqh;width:20cqw;height:42cqh;background:#e7e1d8;padding:4cqh 1.6cqw}
        .f-hera .nm{position:absolute;left:1.4cqw;bottom:3cqh;font-size:3.6cqh;letter-spacing:.06em}
        .f-hera .pillb{position:absolute;left:5cqw;bottom:7cqh;display:flex;align-items:center;gap:1.6cqh;background:#121212;color:#fff;border-radius:9cqh;padding:1.4cqh 1.4cqh 1.4cqh 3.2cqh;font-size:4.2cqh}
        .f-hera .pillb i{width:7cqh;height:7cqh;border-radius:50%;background:#f5e6e4;color:#121212;display:flex;align-items:center;justify-content:center;font-style:normal;font-size:4.4cqh;transition:transform .5s}
        .f-hera .rp{position:absolute;border:1px solid #121212;border-radius:50%;opacity:0}`);
      const tm = h('div', { class: 'tm' }), cap = h('div', { class: 'cap' });
      const vase = svg('svg', { viewBox: '0 0 100 160', style: 'position:absolute;inset:6cqh 2.6cqw 10cqh', preserveAspectRatio: 'xMidYMid meet', html: '<defs><clipPath id="hv"><path d="M38 10h24v22c0 12 22 20 22 50 0 34-14 62-34 62S16 116 16 82c0-30 22-38 22-50z"/></clipPath></defs>' });
      const liq = svg('rect', { x: 0, y: 160, width: 100, height: 160, fill: '#121212', 'clip-path': 'url(#hv)' });
      const wave = svg('rect', { x: -50, y: 0, width: 200, height: 3, fill: '#121212', 'clip-path': 'url(#hv)', opacity: .6 });
      vase.append(liq, wave, svg('path', { d: 'M38 10h24v22c0 12 22 20 22 50 0 34-14 62-34 62S16 116 16 82c0-30 22-38 22-50z', fill: 'none', stroke: '#121212', 'stroke-width': .8 }));
      const vl = h('div', { class: 'tile vs' }, [vase, h('div', { class: 'nm' }, '№01 手作花器')]);
      const pct = h('b', { style: 'font-size:15cqh;font-weight:300;letter-spacing:-.04em;display:block;margin-top:6cqh' });
      const t2 = h('div', { class: 'tile t2' }, [h('span', { style: 'letter-spacing:.2em;color:#777' }, '日期'), h('div', { style: 'font-size:9cqh;margin-top:3cqh;font-weight:300' })]);
      const t3 = h('div', { class: 'tile t3' }, [h('span', { style: 'letter-spacing:.2em;color:#777;font-size:3.8cqh' }, '电量'), pct, h('div', { class: 'nm', style: 'left:1.6cqw' })]);
      const pb = h('div', { class: 'pillb' }, [h('span'), h('i', {}, '＋')]);
      const rp = h('div', { class: 'rp' }); vl.append(rp);
      root.append(tm, cap, vl, t2, t3, pb);
      let m24 = ctx.store.m24 || 0, mode = ctx.store.mode || 0;
      ctx.tap(tm, () => { ctx.store.m24 = m24 ^= 1; ctx.vib(); });
      ctx.tap(vl, () => { rp.style.cssText = 'left:50%;top:60%;width:2cqh;height:2cqh;opacity:.8;transition:none;transform:translate(-50%,-50%)'; requestAnimationFrame(() => requestAnimationFrame(() => { rp.style.cssText = 'left:50%;top:60%;width:60cqh;height:60cqh;opacity:0;transition:all 1.1s ease-out;transform:translate(-50%,-50%)'; })); });
      ctx.tap(t3, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      return { tick(s) {
        tm.textContent = clock(s, m24); cap.textContent = `${s.weekEn} · ${s.p}`;
        const y = 160 - 150 * s.bat; liq.setAttribute('y', y); const wv = s.charging ? Math.sin(s.t * (2 + s.watts / 5)) * 2.2 : 0;
        wave.setAttribute('y', y - 1.5 + wv); wave.setAttribute('opacity', s.charging ? .6 : 0);
        liq.setAttribute('fill', s.lowBat ? '#d9423e' : warn(s.temp) || '#121212');
        t2.lastChild.textContent = `${s.month}.${pad(s.day)}`; pct.textContent = cyc(s, mode);
        t3.lastChild.textContent = status(s).replace('充电中 ', '');
        pb.firstChild.textContent = s.charging ? `补给中 ${s.watts.toFixed(1)}W` : `${s.batPct}% 待补给`;
        pb.lastChild.style.transform = s.charging ? `rotate(${(s.t * 90) % 360}deg)` : ''; night(root, s);
      } };
    },
  });

  /* 6 ─ bento: coloured modular mosaic + hourglass */
  VD.register({
    id: 'bento', name: '彩色便当盒 · 色块拼盘',
    mount(root, ctx) {
      VD.css('bento', `
        .f-bento{background:#faf7f2;font-family:${F.display};color:#121214;display:grid;gap:1.8cqh;padding:4cqh 2.2cqw;grid-template-columns:2.3fr 1fr 1.1fr;grid-template-rows:1.25fr 1fr;grid-template-areas:"t g b" "t d m"}
        .f-bento>div{border-radius:5cqh;position:relative;overflow:hidden;padding:3cqh 1.4cqw}
        .f-bento .t{grid-area:t;background:#b4a7f8;display:flex;flex-direction:column;justify-content:flex-end}
        .f-bento .t b{font-size:44cqh;font-weight:800;letter-spacing:-.06em;line-height:.78}
        .f-bento .t small{font-size:4.6cqh;margin-top:3cqh;font-weight:500;opacity:.7}
        .f-bento .g{grid-area:g;background:#f0be63}
        .f-bento .g .lv{position:absolute;left:0;right:0;bottom:0;background:rgba(18,18,20,.14);transition:height .8s}
        .f-bento .g b{position:relative;font-size:15cqh;font-weight:800;letter-spacing:-.05em;line-height:1}
        .f-bento .g small,.f-bento .d small,.f-bento .m small{position:relative;display:block;font-size:3.4cqh;font-weight:600;opacity:.7;margin-top:1cqh}
        .f-bento .d{grid-area:d;background:#a8ccf8}
        .f-bento .d b{font-size:12cqh;font-weight:800;letter-spacing:-.04em;line-height:1}
        .f-bento .b{grid-area:b;background:#121214;color:#faf7f2;display:flex;align-items:center;justify-content:center;padding:1cqh}
        .f-bento .b svg{height:100%;transition:transform .9s cubic-bezier(.6,0,.2,1)}
        .f-bento .m{grid-area:m;background:#fff;border:1px solid rgba(18,18,20,.08)}
        .f-bento .m .bars{display:flex;align-items:flex-end;gap:.4cqw;height:12cqh;margin-top:1cqh}
        .f-bento .m .bars i{flex:1;background:#121214;border-radius:.6cqh}`);
      const tb = h('b'), tsm = h('small');
      const T = h('div', { class: 't' }, [tb, tsm]);
      const lv = h('div', { class: 'lv' }), gb = h('b'), gs = h('small');
      const G = h('div', { class: 'g' }, [lv, gb, gs]);
      const db = h('b'), ds = h('small'); const D = h('div', { class: 'd' }, [db, ds]);
      const topS = svg('rect', { x: 36, y: 42, width: 28, height: 0, fill: '#f0be63' }), botS = svg('rect', { x: 36, y: 118, width: 28, height: 0, fill: '#f0be63' });
      const glass = svg('svg', { viewBox: '0 0 100 160', html: '<defs><clipPath id="bhg"><path d="M30 40h40c0 28-16 34-16 40s16 12 16 40H30c0-28 16-34 16-40S30 68 30 40z"/></clipPath></defs>' });
      glass.append(svg('g', { 'clip-path': 'url(#bhg)' }, [topS, botS]));
      glass.append(svg('path', { d: 'M30 40h40c0 28-16 34-16 40s16 12 16 40H30c0-28 16-34 16-40S30 68 30 40z', fill: 'none', stroke: '#b4a7f8', 'stroke-width': 2 }), svg('line', { x1: 24, y1: 38, x2: 76, y2: 38, stroke: '#a8ccf8', 'stroke-width': 4, 'stroke-linecap': 'round' }), svg('line', { x1: 24, y1: 122, x2: 76, y2: 122, stroke: '#a8ccf8', 'stroke-width': 4, 'stroke-linecap': 'round' }));
      const B = h('div', { class: 'b' }, glass);
      const bars = Array.from({ length: 12 }, () => h('i')); const ms = h('small');
      const M = h('div', { class: 'm' }, [h('div', { class: 'bars' }, bars), ms]);
      root.append(T, G, D, B, M);
      let m24 = ctx.store.m24 || 0, flip = ctx.store.flip || 0, mode = ctx.store.mode || 0;
      ctx.tap(T, () => { ctx.store.m24 = m24 ^= 1; ctx.vib(); });
      ctx.tap(B, () => { ctx.store.flip = flip += 180; glass.style.transform = `rotate(${flip}deg)`; ctx.vib(); });
      ctx.tap(G, () => { ctx.store.mode = mode = (mode + 1) % 3; ctx.vib(); });
      glass.style.transform = `rotate(${flip}deg)`;
      return { tick(s) {
        tb.textContent = clock(s, m24); tsm.textContent = `${s.p} · 第 ${s.s} 秒 · ${s.weather.c} ${s.weather.t}°`;
        lv.style.height = s.batPct + '%'; gb.textContent = cyc(s, mode); gs.textContent = (s.charging ? '⚡ ' : '') + CYCN[mode] + (s.lowBat ? ' · 低电量' : '');
        G.style.background = s.lowBat ? '#f08a63' : s.full ? '#9fd8a8' : '#f0be63'; gs.style.color = warn(s.temp);
        db.textContent = `${s.month}/${pad(s.day)}`; ds.textContent = s.weekZh + ' · 创作日程';
        const f = (s.secF % 60) / 60; topS.setAttribute('y', 42 + 38 * f); topS.setAttribute('height', 38 * (1 - f)); botS.setAttribute('y', 120 - 38 * f); botS.setAttribute('height', 38 * f);
        const sp = 1 + s.watts / 10; bars.forEach((b, i) => { b.style.height = (s.charging ? 30 + 70 * Math.abs(Math.sin(s.t * sp * .8 + i * .6)) : 20 + (i / 11) * 30) + '%'; b.style.opacity = i / 11 <= s.bat ? 1 : .2; });
        ms.textContent = s.music ? `♪ ${s.track.title}` : `电池 ${s.temp.toFixed(1)}°C`; night(root, s);
      } };
    },
  });

  /* 7 ─ studio: architectural schedule; bars-as-time */
  VD.register({
    id: 'studio', name: '极简工作室 · 排期条形',
    mount(root, ctx) {
      VD.css('studio', `
        .f-studio{background:#f5f5f7;color:#111113;font-family:${F.sans}}
        .f-studio .tm{position:absolute;left:4cqw;top:5cqh;font-size:30cqh;font-weight:300;letter-spacing:-.05em;line-height:.9}
        .f-studio .tm em{font-style:normal;font-size:7cqh;color:#9a9aa2;margin-left:1cqw;letter-spacing:0}
        .f-studio .meta{position:absolute;left:4.3cqw;top:40cqh;font-size:4cqh;letter-spacing:.14em;color:#6e6e76;line-height:1.7}
        .f-studio .box{position:absolute;left:4cqw;bottom:7cqh;width:27cqw;height:26cqh;border:1px dashed #111113;border-radius:2cqh;padding:3cqh 1.4cqw;display:flex;flex-direction:column;justify-content:space-between;font-size:4cqh;transition:background .4s}
        .f-studio .box b{font-size:11cqh;font-weight:400;letter-spacing:-.04em;line-height:1}
        .f-studio .card{position:absolute;left:36cqw;right:4cqw;top:7cqh;bottom:7cqh;background:#fff;border-radius:3cqh;box-shadow:0 .6cqh 3cqh rgba(17,17,19,.06);padding:5cqh 2cqw}
        .f-studio .hd{display:flex;justify-content:space-between;font-size:3.6cqh;letter-spacing:.14em;color:#6e6e76}
        .f-studio .ch{position:absolute;left:2cqw;right:2cqw;top:20cqh;bottom:15cqh;display:flex;align-items:flex-end;gap:.55cqw;border-bottom:1px solid #111113}
        .f-studio .ch i{flex:1;background:#d9d9de;border-radius:.4cqh .4cqh 0 0;transition:background .4s,height .8s}
        .f-studio .ch i.p{background:#111113}
        .f-studio .nw{position:absolute;top:16cqh;bottom:15cqh;width:1px;background:#e5484d}
        .f-studio .nw::before{content:"";position:absolute;top:-1cqh;left:-.5cqh;width:1.1cqh;height:1.1cqh;border-radius:50%;background:#e5484d}
        .f-studio .ax{position:absolute;left:2cqw;right:2cqw;bottom:6cqh;display:flex;justify-content:space-between;font-size:3.2cqh;color:#9a9aa2}
        .f-studio .bt{position:absolute;right:2cqw;bottom:-1cqh;font-size:3.6cqh;color:#111113}`);
      const rnd = VD.rng(7);
      const tm = h('div', { class: 'tm' }), meta = h('div', { class: 'meta' });
      const bx1 = h('span'), bxb = h('b'), bx2 = h('span');
      const box = h('div', { class: 'box' }, [bx1, bxb, bx2]);
      const load = Array.from({ length: 24 }, (_, i) => (i >= 8 && i <= 19 ? 25 + rnd() * 60 : 6 + rnd() * 10));
      const ch = h('div', { class: 'ch' }), bars = load.map((v) => { const b = h('i', { style: `height:${v}%` }); ch.append(b); return b; });
      const nw = h('div', { class: 'nw' }), hd2 = h('span'), bt = h('div', { class: 'bt' });
      const card = h('div', { class: 'card' }, [h('div', { class: 'hd' }, [h('span', {}, 'ATELIER · 项目排期 24H'), hd2]), ch, nw, h('div', { class: 'ax', style: 'bottom:5cqh' }, ['00', '06', '12', '18', '24'].map((x) => h('span', {}, x))), bt]);
      root.append(tm, meta, box, card);
      let sec = ctx.store.sec || 0, mode = ctx.store.mode || 0;
      ctx.tap(tm, () => { ctx.store.sec = sec ^= 1; ctx.vib(); });
      ctx.tap(box, () => { ctx.store.mode = mode = (mode + 1) % 3; box.style.background = '#fff'; setTimeout(() => (box.style.background = ''), 260); ctx.vib(); });
      return { tick(s) {
        tm.innerHTML = `${s.hh}:${s.mi}<em>${sec ? s.ss : s.p}</em>`;
        meta.innerHTML = `${s.year}.${pad(s.month)}.${pad(s.day)}<br>${s.weekEn} · ${s.weather.c} ${s.weather.t}°C`;
        bx1.textContent = CYCN[mode]; bxb.textContent = cyc(s, mode); bx2.textContent = status(s); bx2.style.color = warn(s.temp) || (s.lowBat ? '#e5484d' : '');
        box.style.borderColor = s.lowBat ? '#e5484d' : '#111113'; box.style.borderStyle = s.charging ? 'dashed' : 'solid';
        box.style.borderWidth = '1px'; box.style.backgroundImage = s.charging ? `linear-gradient(90deg,rgba(17,17,19,.06) ${(s.t * (10 + s.watts * 3)) % 100}%,transparent 0)` : '';
        const cur = s.h24 + s.mi / 60; nw.style.left = `calc(2cqw + (100% - 4cqw) * ${cur / 24})`;
        bars.forEach((b, i) => { const on = i <= s.h24; b.classList.toggle('p', on); b.style.background = i === s.h24 ? '#e5484d' : ''; });
        hd2.textContent = `电量 ${s.batPct}%`; bt.textContent = ''; night(root, s);
      } };
    },
  });
})();
