/* batch-3: styles n=15..21 (aurora, stillbill, optics, grain, porcelain, keepwell, doodle) */
(function () {
  const { h, pad, clamp, F } = VD;
  const NS = 'http://www.w3.org/2000/svg';
  const night = (root, s, f) => { root.style.filter = s.night ? (f || 'sepia(1) hue-rotate(-45deg) saturate(1.6) brightness(.55)') : ''; };
  const info = (s, m) => m === 0 ? `${s.batPct}%` : m === 1 ? (s.charging ? s.watts.toFixed(1) + 'W' : '未充电') : (s.charging ? (s.full ? '已充满' : s.etaMin + ' 分满') : '剩余 ' + Math.round(s.bat * 9.5) + ' 小时');
  const infoLong = (s) => s.charging ? `充电中 ${s.watts.toFixed(1)}W · 预计 ${s.etaMin} 分满` : `未充电 · 电池 ${s.temp.toFixed(1)}°C`;
  const time = (s, m24) => m24 ? [s.hh, s.mi] : [pad(s.h12), s.mi];

  /* 15 · aurora — nested frosted cards + ring + voice-glow capsule */
  VD.register({
    id: 'aurora', name: '弥散冰玻 · 套娃光环',
    mount(root, ctx) {
      VD.css('aurora', `
        .f-aurora{background:radial-gradient(60cqh 60cqh at 85% 110%,#eef3fa 0,rgba(238,243,250,0) 70%),linear-gradient(115deg,#0d1424 0%,#16275a 60%,#2a3f86 100%);font-family:${F.sans};color:#eef3fa}
        .f-aurora .blob{position:absolute;border-radius:50%;filter:blur(6cqh);background:#4d74e8;opacity:.45}
        .f-aurora .o{position:absolute;left:4cqw;top:9cqh;width:63cqw;height:82cqh;border-radius:6cqh;background:rgba(255,255,255,.06);border:1px solid rgba(255,255,255,.14);box-shadow:0 3cqh 8cqh rgba(5,10,30,.4);padding:3cqh;box-sizing:border-box;display:flex;flex-direction:column;gap:2.4cqh}
        .f-aurora .i{flex:1;border-radius:4cqh;background:rgba(255,255,255,.09);border:1px solid rgba(255,255,255,.12);padding:3cqh 3.2cqw;display:flex;flex-direction:column;justify-content:space-between;box-sizing:border-box}
        .f-aurora .t{font-size:40cqh;font-weight:200;letter-spacing:-.04em;line-height:.9;display:flex;align-items:baseline}
        .f-aurora .t i{font-style:normal;opacity:.5;margin:0 .04em;transition:opacity .3s}
        .f-aurora .t small{font-size:7cqh;font-weight:500;letter-spacing:.05em;margin-left:2cqw;opacity:.7;transition:opacity .4s,max-width .4s;overflow:hidden;white-space:nowrap}
        .f-aurora .sub{font-size:4cqh;opacity:.7;letter-spacing:.04em}
        .f-aurora .cap{height:11cqh;border-radius:6cqh;background:linear-gradient(90deg,rgba(77,116,232,.55),rgba(238,243,250,.25));display:flex;align-items:center;gap:1.4cqw;padding:0 3cqw;box-shadow:0 0 5cqh rgba(77,116,232,.6);font-size:3.8cqh}
        .f-aurora .cap .bars{display:flex;align-items:center;gap:.5cqw;height:60%;flex:1}
        .f-aurora .cap .bars b{flex:1;background:#eef3fa;border-radius:1cqh;height:20%;opacity:.85}
        .f-aurora .ring{position:absolute;right:6cqw;top:50%;margin-top:-34cqh;width:68cqh;height:68cqh;cursor:pointer}
        .f-aurora .rc{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center}
        .f-aurora .rc b{font-size:15cqh;font-weight:300;letter-spacing:-.03em;line-height:1}
        .f-aurora .rc span{font-size:3.6cqh;opacity:.7;margin-top:1.2cqh}`);
      const blob = (l, t, w) => h('div', { class: 'blob', style: `left:${l}cqw;top:${t}cqh;width:${w}cqh;height:${w}cqh` });
      const hh = h('span'), mm = h('span'), col = h('i', {}, ':'), sec = h('small');
      const tEl = h('div', { class: 't' }, [hh, col, mm, sec]);
      const sub = h('div', { class: 'sub' });
      const bars = h('div', { class: 'bars' }, Array.from({ length: 28 }, () => h('b')));
      const capTx = h('span');
      const cap = h('div', { class: 'cap' }, [h('span', {}, '声景'), bars, capTx]);
      const svg = h('svg', { viewBox: '0 0 100 100', style: 'width:100%;height:100%;transform:rotate(-90deg)' });
      const bg = h('circle', { cx: 50, cy: 50, r: 45, fill: 'none', stroke: 'rgba(255,255,255,.14)', 'stroke-width': 5 });
      const arc = h('circle', { cx: 50, cy: 50, r: 45, fill: 'none', stroke: '#8fb0ff', 'stroke-width': 5, 'stroke-linecap': 'round', 'stroke-dasharray': '282.7', style: 'transition:stroke .6s' });
      const g = h('g', { style: 'transform-origin:50px 50px' }, h('circle', { cx: 95, cy: 50, r: 2.6, fill: '#eef3fa' }));
      svg.append(bg, arc, g);
      const rp = h('b'), rl = h('span');
      const ring = h('div', { class: 'ring' }, [svg, h('div', { class: 'rc' }, [rp, rl])]);
      root.append(blob(52, -10, 50), blob(-6, 70, 40), h('div', { class: 'o' }, [h('div', { class: 'i' }, [h('div', { class: 'sub', style: 'display:flex;justify-content:space-between' }, [h('span', { class: 'dt' }), h('span', {}, '今晚睡眠声景')]), tEl, sub]), cap]), ring);
      const dt = root.querySelector('.dt');
      let m24 = ctx.store.m24 ?? true, sh = ctx.store.sh || 0, im = ctx.store.im || 0;
      ctx.tap(tEl, () => { ctx.store.m24 = m24 = !m24; ctx.vib(); });
      ctx.tap(cap, () => { ctx.store.sh = sh = (sh + 1) % 2; ctx.vib(); });
      ctx.tap(ring, () => { ctx.store.im = im = (im + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          const [a, b] = time(s, m24); hh.textContent = a; mm.textContent = b;
          col.style.opacity = s.s % 2 ? .15 : .7;
          sec.textContent = sh ? s.ss : (m24 ? '' : s.p); sec.style.opacity = (sh || !m24) ? .7 : 0;
          dt.textContent = `${s.month}月${s.day}日 ${s.weekZh}`;
          sub.textContent = infoLong(s);
          arc.setAttribute('stroke-dashoffset', 282.7 * (1 - s.bat));
          arc.setAttribute('stroke', s.lowBat ? '#ff8a8a' : s.temp > 40 ? '#ffb86b' : '#8fb0ff');
          g.style.transform = `rotate(${s.charging ? (s.t * (20 + s.watts * 6)) % 360 : 0}deg)`; g.style.opacity = s.charging ? 1 : 0;
          rp.textContent = im === 0 ? s.batPct + '%' : info(s, im); rl.textContent = ['电量', '功率', '预计'][im];
          const sp = s.music ? 1 : 0;
          for (let i = 0; i < 28; i++) bars.children[i].style.height = (s.music ? 25 + 70 * Math.abs(Math.sin(s.t * 2.2 + i * .7) * Math.cos(s.t * .9 + i * .3)) : 12) + '%';
          capTx.textContent = s.music ? s.track.title + ' · ' + s.track.artist : '已暂停';
          night(root, s);
        },
      };
    },
  });

  /* 16 · stillbill — obsidian + champagne perforated receipt */
  VD.register({
    id: 'stillbill', name: '暗夜票据 · 撕孔账单',
    mount(root, ctx) {
      VD.css('stillbill', `
        .f-stillbill{background:#121211;color:#e5e3dc;font-family:${F.mono}}
        .f-stillbill .l{position:absolute;left:5cqw;top:9cqh;bottom:9cqh;width:30cqw;display:flex;flex-direction:column;justify-content:space-between}
        .f-stillbill .l .d{font-family:${F.serif};font-size:30cqh;line-height:.85;letter-spacing:-.04em}
        .f-stillbill .l .m{font-size:3.6cqh;letter-spacing:.2em;opacity:.55;margin-top:2cqh}
        .f-stillbill .wk{display:flex;gap:1.1cqw}
        .f-stillbill .wk b{flex:1;height:6cqh;border:1px solid #444;border-radius:1cqh;font-size:3cqh;display:flex;align-items:center;justify-content:center;color:#888;font-weight:400}
        .f-stillbill .wk b.on{background:#d4ec7a;color:#121211;border-color:#d4ec7a}
        .f-stillbill .nt{display:grid;grid-template-columns:repeat(10,1fr);gap:.5cqw;margin-top:1.6cqh}
        .f-stillbill .nt b{height:7cqh;background:#262624;border-radius:.6cqh;transition:background .4s}
        .f-stillbill .tk{position:absolute;right:5cqw;top:5cqh;bottom:5cqh;width:55cqw;transition:transform .5s cubic-bezier(.3,1.6,.5,1);transform-origin:0 100%;filter:drop-shadow(0 2cqh 3cqh rgba(0,0,0,.6))}
        .f-stillbill .tk .p{position:absolute;inset:0;background:linear-gradient(160deg,#eceae4,#c9c6be);color:#161614;padding:4cqh 4cqw 4cqh 5.5cqw;box-sizing:border-box;display:flex;flex-direction:column;justify-content:space-between;
          -webkit-mask:radial-gradient(circle at 0 50%,#0000 1cqh,#000 1.05cqh) 0 0/100% 4cqh;-webkit-mask:radial-gradient(circle 1cqh at 0 2cqh,#0000 98%,#000) left/1.6cqh 4cqh repeat-y,linear-gradient(#000,#000) right/calc(100% - 1.6cqh) 100% no-repeat;mask:radial-gradient(circle 1cqh at 0 2cqh,#0000 98%,#000) left/1.6cqh 4cqh repeat-y,linear-gradient(#000,#000) right/calc(100% - 1.6cqh) 100% no-repeat}
        .f-stillbill .hd{display:flex;justify-content:space-between;font-size:3.2cqh;letter-spacing:.14em;border-bottom:1px dashed #5a5a55;padding-bottom:1.6cqh}
        .f-stillbill .tm{font-family:${F.serif};font-size:36cqh;line-height:.9;letter-spacing:-.05em;font-weight:700;display:flex;align-items:baseline}
        .f-stillbill .tm small{font-size:6cqh;margin-left:1.5cqw;letter-spacing:0;font-weight:400}
        .f-stillbill .r{display:flex;align-items:baseline;font-size:3.6cqh;gap:1cqw}
        .f-stillbill .r i{flex:1;border-bottom:1px dotted #555;transform:translateY(-.5cqh)}
        .f-stillbill .tot{display:flex;justify-content:space-between;align-items:center;font-size:4.2cqh;font-weight:700;margin-top:1cqh}
        .f-stillbill .tot span{background:#d4ec7a;padding:.6cqh 1.4cqw;border-radius:.8cqh}`);
      const dnum = h('div', { class: 'd' }), mon = h('div', { class: 'm' });
      const wk = h('div', { class: 'wk' }, ['日', '一', '二', '三', '四', '五', '六'].map((c) => h('b', {}, c)));
      const nt = h('div', { class: 'nt' }, Array.from({ length: 10 }, () => h('b')));
      const no = h('span'), st = h('span');
      const tmT = document.createTextNode(''), su = h('small'), tm = h('div', { class: 'tm' }, [tmT, su]), rows = [0, 1, 2].map(() => ({ k: h('span'), v: h('b') }));
      const tot = h('span');
      const totL = h('div', { class: 'tot' }, [h('div', {}, '实时合计'), tot]);
      const p = h('div', { class: 'p' }, [h('div', { class: 'hd' }, [no, st]), tm, h('div', {}, [...rows.map((r) => h('div', { class: 'r' }, [r.k, h('i'), r.v])), totL])]);
      const tk = h('div', { class: 'tk' }, p);
      root.append(h('div', { class: 'l' }, [h('div', {}, [dnum, mon]), h('div', {}, [wk, nt])]), tk);
      let m24 = ctx.store.m24 ?? true, tearing = false;
      ctx.tap(tm, () => { ctx.store.m24 = m24 = !m24; ctx.vib(); });
      ctx.tap(p.querySelector('.hd'), () => { if (tearing) return; tearing = true; tk.style.transform = 'rotate(-2.2deg) translateY(-2.5cqh)'; setTimeout(() => { tk.style.transform = ''; tearing = false; }, 700); ctx.vib(); });
      return {
        tick(s) {
          dnum.textContent = pad(s.day); mon.textContent = `${s.monthEn || s.monthEn} ${s.year}`;
          [...wk.children].forEach((b, i) => b.className = i === s.dow ? 'on' : '');
          const lit = Math.round(s.bat * 10);
          [...nt.children].forEach((b, i) => b.style.background = i < lit ? (s.lowBat ? '#ff6a5a' : '#d4ec7a') : (s.charging && i === lit ? (Math.sin(s.t * (2 + s.watts / 6)) > 0 ? '#d4ec7a' : '#262624') : '#262624'));
          no.textContent = `NO.${pad(s.month)}${pad(s.day)}-VD`; st.textContent = s.charging ? '● 续费中' : '○ 待续费';
          const [a, b] = time(s, m24); tmT.nodeValue = a + (s.s % 2 ? ' ' : ':') + b; su.textContent = m24 ? s.ss : s.p;
          rows[0].k.textContent = '电池电量'; rows[0].v.textContent = s.batPct + '%';
          rows[1].k.textContent = '充电功率'; rows[1].v.textContent = s.watts.toFixed(1) + ' W';
          rows[2].k.textContent = '电池温度'; rows[2].v.textContent = s.temp.toFixed(1) + '°C' + (s.temp > 40 ? ' !' : '');
          rows[2].v.style.color = s.temp > 40 ? '#c0291a' : '';
          tot.textContent = s.full ? '已付清' : s.charging ? `${s.etaMin} 分满` : s.lowBat ? '电量不足' : '未充电';
          tot.style.background = s.lowBat ? '#ff6a5a' : '#d4ec7a';
          night(root, s);
        },
      };
    },
  });

  /* 17 · optics — orb sliced by frosted half-glass */
  VD.register({
    id: 'optics', name: '光学毛玻璃 · 光球切面',
    mount(root, ctx) {
      VD.css('optics', `
        .f-optics{background:#fff;color:#141414;font-family:${F.display}}
        .f-optics .orb{position:absolute;width:74cqh;height:74cqh;border-radius:50%;background:radial-gradient(circle at 35% 30%,#ffb27a,#ff6b1a 55%,#d94a00);box-shadow:0 4cqh 12cqh rgba(255,107,26,.45);top:13cqh}
        .f-optics .fg{position:absolute;left:52cqw;top:0;bottom:0;right:0;background:rgba(255,255,255,.28);backdrop-filter:blur(3.4cqh);-webkit-backdrop-filter:blur(3.4cqh);border-left:1px solid rgba(20,20,20,.15)}
        .f-optics .tm{position:absolute;left:5cqw;bottom:6cqh;font-size:46cqh;font-weight:300;letter-spacing:-.06em;line-height:.8;display:flex;align-items:flex-start;cursor:pointer}
        .f-optics .tm small{font-size:6cqh;letter-spacing:0;font-weight:600;margin:2cqh 0 0 1.2cqw;transition:opacity .4s,transform .4s}
        .f-optics .hd{position:absolute;left:5cqw;top:7cqh;font-size:3.6cqh;letter-spacing:.22em;font-weight:600}
        .f-optics .cd{position:absolute;right:5cqw;top:8cqh;width:30cqw;background:#141414;color:#fff;border-radius:3cqh;padding:3cqh 2.4cqw;box-sizing:border-box}
        .f-optics .cd b{display:block;font-size:13cqh;font-weight:300;letter-spacing:-.04em;line-height:1}
        .f-optics .cd span{font-size:3.4cqh;opacity:.65;letter-spacing:.06em}
        .f-optics .cd .tr{height:1.4cqh;background:#333;border-radius:1cqh;margin-top:2.4cqh;overflow:hidden}
        .f-optics .cd .tr i{display:block;height:100%;background:#ff6b1a;transition:width .8s,background .4s}
        .f-optics .pill{position:absolute;right:5cqw;bottom:8cqh;display:flex;gap:.6cqw;align-items:center}
        .f-optics .pill b{height:10cqh;border-radius:5cqh;background:#ff6b1a;color:#fff;display:flex;align-items:center;padding:0 2.2cqw;font-size:4cqh;letter-spacing:.04em;font-weight:600;transition:padding .3s}
        .f-optics .pill b+b{background:#141414;margin-left:-1.4cqh}`);
      const orb = h('div', { class: 'orb' });
      const hh = h('span'), mm = h('span'), sec = h('small');
      const tm = h('div', { class: 'tm' }, [hh, h('span', { class: 'c' }, ':'), mm, sec]);
      const big = h('b'), lab = h('span'), tr = h('i');
      const cd = h('div', { class: 'cd' }, [lab, big, h('div', { class: 'tr' }, tr)]);
      const p1 = h('b'), p2 = h('b');
      const pill = h('div', { class: 'pill' }, [p1, p2]);
      root.append(orb, h('div', { class: 'fg' }), h('div', { class: 'hd' }, 'EXHIBITION / 光学特展'), tm, cd, pill);
      let m24 = ctx.store.m24 ?? true, sh = ctx.store.sh || 0, im = ctx.store.im || 0, kick = 0;
      ctx.tap(tm, () => { ctx.store.sh = sh = (sh + 1) % 2; ctx.vib(); });
      ctx.tap(cd, () => { ctx.store.im = im = (im + 1) % 3; ctx.vib(); });
      ctx.tap(orb, () => { kick = performance.now(); ctx.store.m24 = m24 = !m24; ctx.vib(); });
      return {
        tick(s) {
          const [a, b] = time(s, m24); hh.textContent = a; mm.textContent = b;
          sec.textContent = sh ? s.ss : (m24 ? '' : s.p);
          const k = clamp(1 - (performance.now() - kick) / 700, 0, 1);
          const x = 18 + 26 * Math.sin((s.dayFrac - .25) * Math.PI * 2) * .5 + 8 * s.tilt + Math.sin(s.secF * .1) * 1.2;
          const sc = 1 + k * .12 + (s.charging ? Math.sin(s.t * (1 + s.watts / 8)) * .025 : 0);
          orb.style.left = x + 'cqw'; orb.style.transform = `scale(${sc})`;
          orb.style.filter = s.temp > 40 ? 'hue-rotate(-18deg) saturate(1.3)' : s.lowBat ? 'saturate(.35)' : '';
          lab.textContent = ['BATTERY 电量', 'INPUT 功率', 'ETA 预计满电'][im];
          big.textContent = im === 0 ? s.batPct + '%' : info(s, im);
          tr.style.width = s.batPct + '%'; tr.style.background = s.lowBat ? '#ff3b2a' : '#ff6b1a';
          p1.textContent = `${s.weekEn} ${pad(s.day)}`; p2.textContent = s.music ? '♪ ' + s.track.title : `${s.temp.toFixed(1)}°C`;
          night(root, s);
        },
      };
    },
  });

  /* 18 · grain — silver-gelatin analog dial + contact sheet */
  VD.register({
    id: 'grain', name: '银盐画册 · 印相盘',
    mount(root, ctx) {
      VD.css('grain', `
        .f-grain{background:#f1f1ef;color:#181817;font-family:${F.mono}}
        .f-grain .dial{position:absolute;left:4cqw;top:50%;margin-top:-41cqh;width:82cqh;height:82cqh;border-radius:50%;background:#181817;transition:background .6s,filter .6s;box-shadow:0 2cqh 5cqh rgba(0,0,0,.25)}
        .f-grain .dial.neg{background:#f1f1ef;filter:invert(1)}
        .f-grain .cs{position:absolute;left:51cqw;right:4cqw;top:8cqh;bottom:8cqh;background:#fff;box-shadow:0 1cqh 3cqh rgba(0,0,0,.15);padding:2.6cqh 2cqw;box-sizing:border-box;display:flex;flex-direction:column;gap:1.8cqh}
        .f-grain .cs .hd{display:flex;justify-content:space-between;font-size:3cqh;letter-spacing:.14em;border-bottom:1px solid #181817;padding-bottom:1.2cqh}
        .f-grain .gr{flex:1;display:grid;grid-template-columns:repeat(6,1fr);grid-template-rows:repeat(2,1fr);gap:.8cqw}
        .f-grain .gr b{background:#d8d8d5;position:relative;transition:background .5s;font-size:2.4cqh;font-weight:400;color:#8a8a86;padding:.6cqh .5cqw}
        .f-grain .gr b.on{background:#181817;color:#f1f1ef}
        .f-grain .gr b.nx{background:#8a8a86}
        .f-grain .dg{display:flex;justify-content:space-between;align-items:flex-end}
        .f-grain .dg .t{font-size:17cqh;letter-spacing:-.06em;line-height:.8;font-weight:700;font-family:${F.display}}
        .f-grain .dg .e{font-size:3cqh;text-align:right;line-height:1.5;color:#555}`);
      const marks = Array.from({ length: 60 }, (_, i) => { const a = i * 6 * Math.PI / 180, big = i % 5 === 0, r1 = big ? 40 : 44; return h('line', { x1: 50 + Math.sin(a) * r1, y1: 50 - Math.cos(a) * r1, x2: 50 + Math.sin(a) * 47, y2: 50 - Math.cos(a) * 47, stroke: '#f1f1ef', 'stroke-width': big ? 1.1 : .35 }); });
      const hand = (w, l, c) => h('line', { x1: 50, y1: 50 + (l > 30 ? 6 : 0), x2: 50, y2: 50 - l, stroke: c, 'stroke-width': w, 'stroke-linecap': 'butt' });
      const hr = hand(2.6, 24, '#f1f1ef'), mi = hand(1.6, 38, '#f1f1ef'), se = hand(.5, 42, '#8a8a86');
      const hub = h('circle', { cx: 50, cy: 50, r: 2, fill: '#f1f1ef' });
      const lb = h('text', { x: 50, y: 66, 'text-anchor': 'middle', fill: '#8a8a86', 'font-size': 3.2, 'font-family': 'monospace' }, 'VOLT-400');
      const svg = h('svg', { viewBox: '0 0 100 100', style: 'width:100%;height:100%' }, [...marks, lb, hr, mi, se, hub]);
      const dial = h('div', { class: 'dial' }, svg);
      const cells = Array.from({ length: 12 }, (_, i) => h('b', {}, pad(i + 1)));
      const gr = h('div', { class: 'gr' }, cells);
      const t = h('div', { class: 't' }), e = h('div', { class: 'e' }), hd2 = h('span');
      const cs = h('div', { class: 'cs' }, [h('div', { class: 'hd' }, [h('span', {}, 'CONTACT SHEET · ROLL 12'), hd2]), gr, h('div', { class: 'dg' }, [t, e])]);
      root.append(dial, cs);
      let m24 = ctx.store.m24 ?? true, im = ctx.store.im || 0, neg = ctx.store.neg || 0;
      dial.classList.toggle('neg', !!neg);
      ctx.tap(dial, () => { ctx.store.neg = neg = neg ? 0 : 1; dial.classList.toggle('neg', !!neg); ctx.vib(); });
      ctx.tap(gr, () => { ctx.store.im = im = (im + 1) % 3; ctx.vib(); });
      ctx.tap(t, () => { ctx.store.m24 = m24 = !m24; ctx.vib(); });
      return {
        tick(s) {
          hr.setAttribute('transform', `rotate(${s.hrF * 30} 50 50)`); mi.setAttribute('transform', `rotate(${s.minF * 6} 50 50)`);
          se.setAttribute('transform', `rotate(${s.secF * 6} 50 50)`);
          const lit = Math.floor(s.bat * 12 + .0001);
          cells.forEach((c, i) => { c.className = i < lit ? 'on' : (s.charging && i === lit && Math.sin(s.t * (2 + s.watts / 5)) > 0 ? 'nx' : ''); });
          const [a, b] = time(s, m24); t.textContent = a + ':' + b;
          hd2.textContent = `${s.year}.${pad(s.month)}.${pad(s.day)} ${s.weekEn}`;
          const f = s.temp > 40 ? '热斑 ' : '';
          e.innerHTML = '';
          e.textContent = `${f}曝光 ${info(s, im)} · ${['电量', '功率', '预计'][im]}\n${s.charging ? `显影中 ${s.watts.toFixed(1)}W` : '待显影'} · ${s.temp.toFixed(1)}°C`;
          e.style.whiteSpace = 'pre';
          cs.style.outline = s.lowBat ? '.5cqh solid #181817' : 'none';
          root.style.filter = s.night ? 'sepia(1) hue-rotate(-50deg) saturate(3) brightness(.45)' : '';
        },
      };
    },
  });

  /* 19 · porcelain — frame-breaking circle, black corner tag, floating pill */
  VD.register({
    id: 'porcelain', name: '柔雾浮雕 · 破框圆',
    mount(root, ctx) {
      VD.css('porcelain', `
        .f-porcelain{background:linear-gradient(100deg,#f8ebe3 0%,#fdf7f3 60%,#fff 100%);color:#111;font-family:${F.serif}}
        .f-porcelain .ci{position:absolute;left:7cqw;top:-8cqh;width:104cqh;height:104cqh;border-radius:50%;overflow:hidden;background:radial-gradient(circle at 40% 30%,#fff 0,#f6dcce 60%,#eec4b0);box-shadow:0 4cqh 10cqh rgba(190,120,90,.3),inset 0 0 0 1cqh rgba(255,255,255,.7);transition:transform .8s cubic-bezier(.3,1.5,.5,1)}
        .f-porcelain .lq{position:absolute;left:-10%;right:-10%;bottom:0;background:linear-gradient(#ecb59d,#e09b7f);opacity:.55;height:50%;transition:height 1s;border-radius:40% 40% 0 0}
        .f-porcelain .dg{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;padding-top:6cqh;font-weight:500;letter-spacing:-.05em;line-height:.82;font-size:37cqh;cursor:pointer}
        .f-porcelain .dg i{font-style:normal;font-size:3.6cqh;letter-spacing:.3em;font-family:${F.sans};font-weight:600;margin:1.6cqh 0 1.6cqh .3em;color:#111}
        .f-porcelain .tag{position:absolute;right:0;top:0;background:#111;color:#fff;border-radius:0 0 0 5cqh;padding:5cqh 4cqw 5cqh 4cqw;font-family:${F.sans};text-align:right}
        .f-porcelain .tag b{display:block;font-size:12cqh;font-weight:300;letter-spacing:-.04em;line-height:1}
        .f-porcelain .tag span{font-size:3.4cqh;opacity:.7;letter-spacing:.1em}
        .f-porcelain .tx{position:absolute;left:62cqw;top:46cqh;font-family:${F.sans};font-size:3.8cqh;line-height:1.7;color:#6b5a52;letter-spacing:.04em}
        .f-porcelain .tx b{font-family:${F.serif};font-size:6.2cqh;color:#111;font-weight:500;display:block;letter-spacing:0}
        .f-porcelain .pl{position:absolute;right:4cqw;bottom:7cqh;height:12cqh;border-radius:6cqh;background:#111;color:#fff;font-family:${F.sans};display:flex;align-items:center;gap:1.6cqw;padding:0 3cqw 0 1.6cqh;box-shadow:0 2cqh 5cqh rgba(0,0,0,.3);font-size:4cqh}
        .f-porcelain .pl .dot{width:8.4cqh;height:8.4cqh;border-radius:50%;background:#f8ebe3;color:#111;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:3.6cqh}`);
      const d1 = h('span'), d2 = h('span'), ap = h('i');
      const lq = h('div', { class: 'lq' });
      const dg = h('div', { class: 'dg' }, [d1, ap, d2]);
      const ci = h('div', { class: 'ci' }, [lq, dg]);
      const tg1 = h('b'), tg2 = h('span');
      const tag = h('div', { class: 'tag' }, [tg1, tg2]);
      const tx = h('div', { class: 'tx' });
      const dot = h('div', { class: 'dot' }), pt = h('span');
      const pl = h('div', { class: 'pl' }, [dot, pt]);
      root.append(ci, tag, tx, pl);
      let m24 = ctx.store.m24 ?? true, im = ctx.store.im || 0, spin = 0, dm = ctx.store.dm || 0;
      ctx.tap(dg, () => { ctx.store.m24 = m24 = !m24; ctx.vib(); });
      ctx.tap(pl, () => { ctx.store.im = im = (im + 1) % 3; ctx.vib(); });
      ctx.tap(tx, () => { ctx.store.dm = dm = (dm + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          const [a, b] = time(s, m24); d1.textContent = a; d2.textContent = b; ap.textContent = m24 ? 'VOLT' : s.p;
          lq.style.height = (s.bat * 100) + '%';
          lq.style.transform = `translateY(${Math.sin(s.t * (1 + s.watts / 10)) * (s.charging ? 1.2 : .2)}cqh) rotate(${Math.sin(s.t * .8) * 1.2}deg)`;
          ci.style.transform = `translate(${s.tilt * 2.5}cqw,${Math.sin(s.t * .6) * .8}cqh)`;
          tg1.textContent = `${Math.round(s.weather.t)}°`; tg2.textContent = s.weather.c + ' · ' + s.weekZh;
          const dv = dm === 0 ? `${s.month}月${s.day}日` : dm === 1 ? `第 ${Math.ceil((s.date - new Date(s.year, 0, 1)) / 864e5 / 7)} 周` : `闹钟 ${s.alarm}`;
          tx.innerHTML = ''; const bb = document.createElement('b'); bb.textContent = dv; tx.append(bb, document.createTextNode(s.temp > 40 ? `电池 ${s.temp.toFixed(1)}°C 偏热` : `电池 ${s.temp.toFixed(1)}°C 状态良好`));
          dot.textContent = s.charging ? '⚡' : s.lowBat ? '!' : '●';
          pt.textContent = s.music ? `♪ ${s.track.title}  ${info(s, im)}` : (s.charging ? `充电中 ${info(s, im)}` : `${info(s, im)} 未充电`);
          night(root, s);
        },
      };
    },
  });

  /* 20 · keepwell — grey-clay bento, hour bar chart, care plan */
  VD.register({
    id: 'keepwell', name: '物养日记 · 养护格',
    mount(root, ctx) {
      VD.css('keepwell', `
        .f-keepwell{background:#eeedeb;color:#363634;font-family:${F.sans};display:grid;grid-template-columns:1.65fr 1fr .7fr;grid-template-rows:1.25fr 1fr;gap:1.8cqh 1.2cqw;padding:7cqh 3.4cqw;box-sizing:border-box}
        .f-keepwell .m{background:linear-gradient(#fafaf9,#f2f2f1);border-radius:3cqh;box-shadow:0 .6cqh 2cqh rgba(54,54,52,.08);padding:2.6cqh 1.8cqw;box-sizing:border-box;position:relative;overflow:hidden}
        .f-keepwell .k{font-size:2.9cqh;letter-spacing:.16em;color:#8a8a86;font-weight:600}
        .f-keepwell .a{grid-row:1/3;display:flex;flex-direction:column;justify-content:space-between}
        .f-keepwell .tm{font-size:46cqh;font-weight:800;letter-spacing:-.07em;line-height:.8;margin-left:-.5cqw;cursor:pointer}
        .f-keepwell .tm span{display:inline-block;transition:transform .3s}
        .f-keepwell .ln{font-size:3.8cqh;display:flex;justify-content:space-between;border-top:1px solid #d6d5d2;padding-top:1.6cqh}
        .f-keepwell .b{grid-column:2/4;display:flex;flex-direction:column;justify-content:space-between}
        .f-keepwell .bars{display:flex;align-items:flex-end;gap:.35cqw;height:13cqh}
        .f-keepwell .bars i{flex:1;background:#d6d5d2;border-radius:.5cqh;transition:background .4s}
        .f-keepwell .c{background:#363634;color:#fafaf9;cursor:pointer}
        .f-keepwell .c .k{color:#aaa}
        .f-keepwell .c b{font-size:15cqh;font-weight:300;letter-spacing:-.05em;line-height:1;display:block;margin-top:1.4cqh}
        .f-keepwell .c .pg{position:absolute;left:1.8cqw;right:1.8cqw;bottom:2.6cqh;height:1cqh;background:#555;border-radius:1cqh}
        .f-keepwell .c .pg i{display:block;height:100%;background:#fafaf9;border-radius:1cqh;transition:width .8s,background .4s}
        .f-keepwell .d b{font-size:8.4cqh;font-weight:500;display:block;margin-top:1.4cqh;letter-spacing:-.03em}
        .f-keepwell .d span{font-size:3cqh;color:#8a8a86;display:block;margin-top:.8cqh}`);
      const tmH = h('span'), tmC = h('span', {}, ':'), tmM = h('span'), tm = h('div', { class: 'tm' }, [tmH, tmC, tmM]);
      const dl = h('span'), dr = h('span');
      const a = h('div', { class: 'm a' }, [h('div', { class: 'k' }, 'TODAY · 今日养护'), tm, h('div', { class: 'ln' }, [dl, dr])]);
      const bars = Array.from({ length: 24 }, () => h('i'));
      const bh = h('span');
      const b = h('div', { class: 'm b' }, [h('div', { class: 'k', style: 'display:flex;justify-content:space-between' }, [h('span', {}, '24H 周期'), bh]), h('div', { class: 'bars' }, bars)]);
      const ck = h('div', { class: 'k' }), cv = h('b'), pgi = h('i');
      const c = h('div', { class: 'm c' }, [ck, cv, h('div', { class: 'pg' }, pgi)]);
      const dk = h('div', { class: 'k' }), dv = h('b'), ds = h('span');
      const d = h('div', { class: 'm d' }, [dk, dv, ds]);
      root.append(a, b, c, d);
      let m24 = ctx.store.m24 ?? true, im = ctx.store.im || 0, pop = 0;
      ctx.tap(tm, () => { ctx.store.m24 = m24 = !m24; ctx.vib(); [tmH, tmM].forEach((e) => e.style.transform = 'translateY(-1.5cqh)'); setTimeout(() => [tmH, tmM].forEach((e) => e.style.transform = ''), 220); });
      ctx.tap(c, () => { ctx.store.im = im = (im + 1) % 3; ctx.vib(); });
      ctx.tap(d, () => { pop = performance.now(); ctx.vib(); });
      return {
        tick(s) {
          const [x, y] = time(s, m24); tmH.textContent = x; tmM.textContent = y; tmC.style.opacity = s.s % 2 ? .25 : 1;
          dl.textContent = `${s.month}月${s.day}日 ${s.weekZh}`; dr.textContent = m24 ? `${s.ss} 秒` : s.p;
          bh.textContent = `${pad(s.h24)}:00 起`;
          bars.forEach((e, i) => {
            const base = 28 + 55 * Math.abs(Math.sin(i * .5 + 1)), cur = i === s.h24;
            e.style.height = (cur ? 100 : base) + '%';
            e.style.background = cur ? '#e07a47' : i < s.h24 ? '#363634' : '#d6d5d2';
          });
          ck.textContent = ['电量养护', '充电功率', '预计周期'][im];
          cv.textContent = im === 0 ? s.batPct + '%' : info(s, im);
          pgi.style.width = (im === 0 ? s.batPct : im === 1 ? clamp(s.watts / 30 * 100, 0, 100) : s.charging ? clamp(100 - s.etaMin / 2, 5, 100) : 0) + '%';
          pgi.style.background = s.lowBat ? '#e07a47' : '#fafaf9';
          const hot = s.temp > 38, p = clamp(1 - (performance.now() - pop) / 600, 0, 1);
          dk.textContent = hot ? '养护提示' : '电池温度'; dv.textContent = s.temp.toFixed(1) + '°C';
          dv.style.color = hot ? '#e07a47' : ''; dv.style.transform = `scale(${1 + p * .15})`; dv.style.transformOrigin = '0 50%';
          ds.textContent = hot ? '建议暂停快充降温' : s.charging ? `${s.watts.toFixed(1)}W 平稳` : s.music ? '♪ ' + s.track.title : '状态良好';
          night(root, s);
        },
      };
    },
  });

  /* 21 · doodle — smiling pet, speech bubble, habit pill */
  VD.register({
    id: 'doodle', name: '萌趣插画 · 电量萌宠',
    mount(root, ctx) {
      VD.css('doodle', `
        .f-doodle{background:#f8f7f1;color:#1e1f1e;font-family:${F.sans}}
        .f-doodle .pet{position:absolute;left:4cqw;bottom:14cqh;width:46cqh;height:46cqh;cursor:pointer;transform-origin:50% 100%}
        .f-doodle .bub{position:absolute;left:12cqw;top:9cqh;max-width:25cqw;background:#fff;border:.5cqh solid #1e1f1e;border-radius:3cqh;padding:2.2cqh 1.6cqw;font-size:4.2cqh;font-weight:600;line-height:1.35}
        .f-doodle .bub::after{content:"";position:absolute;left:3cqw;bottom:-2.4cqh;width:3cqh;height:3cqh;background:#fff;border-right:.5cqh solid #1e1f1e;border-bottom:.5cqh solid #1e1f1e;transform:rotate(45deg) skew(10deg,10deg)}
        .f-doodle .tm{position:absolute;right:5cqw;top:6cqh;text-align:right;cursor:pointer}
        .f-doodle .tm b{font-size:56cqh;font-weight:800;letter-spacing:-.07em;line-height:.85;display:block}
        .f-doodle .tm span{font-size:4.4cqh;font-weight:600;color:#45a659;letter-spacing:.04em}
        .f-doodle .pill{position:absolute;right:5cqw;bottom:7cqh;height:12cqh;border-radius:6cqh;background:#1e1f1e;color:#f8f7f1;display:flex;align-items:center;gap:1.2cqw;padding:0 2.4cqw;font-size:3.8cqh;font-weight:600;box-shadow:0 1.6cqh 4cqh rgba(0,0,0,.25)}
        .f-doodle .pill i{width:5cqh;height:5cqh;border-radius:50%;border:.5cqh solid #666;box-sizing:border-box;display:block}
        .f-doodle .pill i.on{background:#45a659;border-color:#45a659}
        .f-doodle .pill em{font-style:normal;margin-left:1cqw;padding-left:1.6cqw;border-left:1px solid #555}
        @keyframes dj{0%{transform:translateY(0) scale(1.1,.9)}35%{transform:translateY(-12cqh) scale(.92,1.1)}70%{transform:translateY(0) scale(1.12,.88)}100%{transform:none}}`);
      const eye = (x) => [h('circle', { cx: x, cy: 46, r: 8, fill: '#fff' }), h('circle', { class: 'pu', cx: x, cy: 46, r: 4, fill: '#1e1f1e' })];
      const body = h('path', { d: 'M12 94 Q8 30 50 22 Q92 30 88 94 Z', fill: '#45a659', stroke: '#1e1f1e', 'stroke-width': 2.2, 'stroke-linejoin': 'round' });
      const belly = h('rect', { x: 28, y: 94, width: 44, height: 0, fill: '#8fd69f', rx: 4 });
      const mouth = h('path', { d: 'M38 64 Q50 74 62 64', fill: 'none', stroke: '#1e1f1e', 'stroke-width': 2.4, 'stroke-linecap': 'round' });
      const cheekL = h('circle', { cx: 24, cy: 60, r: 4, fill: '#ff9f8a', opacity: .7 }), cheekR = h('circle', { cx: 76, cy: 60, r: 4, fill: '#ff9f8a', opacity: .7 });
      const ant = h('path', { d: 'M50 22 Q50 10 58 8', fill: 'none', stroke: '#1e1f1e', 'stroke-width': 2.2, 'stroke-linecap': 'round' });
      const bulb = h('circle', { cx: 58, cy: 8, r: 3.6, fill: '#f6d34a', stroke: '#1e1f1e', 'stroke-width': 1.6 });
      const eyes = h('g', {}, [...eye(36), ...eye(64)]);
      const pet = h('div', { class: 'pet' }, h('svg', { viewBox: '0 0 100 100', style: 'width:100%;height:100%;overflow:visible' }, [body, ant, bulb, eyes, cheekL, cheekR, mouth]));
      const bub = h('div', { class: 'bub' });
      const t = h('b'), ts = h('span'), tm = h('div', { class: 'tm' }, [t, ts]);
      const days = Array.from({ length: 7 }, () => h('i'));
      const pt = h('em');
      const pill = h('div', { class: 'pill' }, [...days, pt]);
      root.append(pet, bub, tm, pill);
      const pus = pet.querySelectorAll('.pu');
      let m24 = ctx.store.m24 ?? true, im = ctx.store.im || 0, msg = ctx.store.msg || 0;
      ctx.tap(pet, () => { pet.style.animation = 'none'; void pet.offsetWidth; pet.style.animation = 'dj .7s cubic-bezier(.3,1.4,.5,1)'; ctx.store.msg = msg = (msg + 1) % 3; ctx.vib(); });
      ctx.tap(tm, () => { ctx.store.m24 = m24 = !m24; ctx.vib(); });
      ctx.tap(pill, () => { ctx.store.im = im = (im + 1) % 3; ctx.vib(); });
      return {
        tick(s) {
          const [a, b] = time(s, m24); t.textContent = a + ':' + b;
          ts.textContent = `${s.month}月${s.day}日 ${s.weekZh} · ${m24 ? s.ss + ' 秒' : s.p}`;
          const k = s.lowBat ? -1 : s.full ? 1 : clamp(s.bat * 1.6 - .4, -.6, 1);
          mouth.setAttribute('d', `M38 66 Q50 ${66 + k * 10} 62 66`);
          cheekL.setAttribute('opacity', s.charging ? .95 : .4); cheekR.setAttribute('opacity', s.charging ? .95 : .4);
          const bl = (s.s % 5 === 0 && s.ms < 160) || s.night;
          eyes.style.transform = `scaleY(${bl ? .12 : 1})`; eyes.style.transformOrigin = '50px 46px';
          pus.forEach((p) => p.style.transform = `translate(${s.tilt * 3}px,${s.lowBat ? 2 : 0}px)`);
          const sp = s.charging ? 1.2 + s.watts / 6 : .8;
          if (!pet.style.animation || pet.style.animation === 'none' || !/dj/.test(pet.style.animation) || true) {
            if (!pet.dataset.j || performance.now() - +pet.dataset.j > 800) pet.style.transform = `translateY(${-Math.abs(Math.sin(s.t * sp * (s.music ? 2 : 1))) * (s.charging || s.music ? 2.4 : .5)}cqh) rotate(${s.tilt * 6 + (s.lowBat ? -4 : 0)}deg)`;
          }
          ant.style.transform = `rotate(${Math.sin(s.t * sp * 2) * 8}deg)`; ant.style.transformOrigin = '50px 22px';
          bulb.style.transform = `rotate(${Math.sin(s.t * sp * 2) * 8}deg)`; bulb.style.transformOrigin = '50px 22px';
          bulb.setAttribute('fill', s.charging ? (Math.sin(s.t * sp * 3) > 0 ? '#f6d34a' : '#fff1a8') : '#d8d6c8');
          const msgs = [s.lowBat ? `好饿呀…只剩 ${s.batPct}% 了` : s.full ? '吃饱啦！100% 满格' : s.charging ? `咕嘟咕嘟~ ${s.watts.toFixed(1)}W` : `我还有 ${s.batPct}% 的力气`,
            s.charging ? `预计 ${s.etaMin} 分钟吃饱` : '快给我插上电吧', `体温 ${s.temp.toFixed(1)}°C${s.temp > 40 ? '，有点烫！' : '，很舒服'}`];
          bub.textContent = s.night ? 'Zzz… 晚安' : msgs[msg];
          days.forEach((d, i) => d.className = i <= (s.dow + 6) % 7 ? 'on' : '');
          pt.textContent = `${['电量', '功率', '预计'][im]} ${info(s, im)}`;
          body.setAttribute('fill', s.temp > 40 ? '#e0803f' : s.lowBat ? '#8aa68f' : '#45a659');
          night(root, s);
        },
      };
    },
  });
})();
