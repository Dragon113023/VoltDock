/* batch-5: styles 29..35 (pureai, doorline, crystal, stillwave, sunny, chenglan, limeclub) */
(function () {
  const { h, pad, clamp, F } = VD;
  const T = (el, v) => { if (el._v !== v) { el._v = v; el.textContent = v; } };
  const tm = (s, m) => (m ? `${pad(s.h12)}:${s.mi}` : `${s.hh}:${s.mi}`);
  const night = (root, s, f) => { const v = s.night ? f : ''; if (root._n !== v) { root._n = v; root.style.filter = v; } };
  const NF = 'sepia(1) hue-rotate(-40deg) saturate(1.4) brightness(.55)';
  const etaAt = (s) => { const d = new Date(s.date.getTime() + s.etaMin * 60000); return pad(d.getHours()) + ':' + pad(d.getMinutes()); };
  const once = (el, cls, ms) => { el.classList.remove(cls); void el.offsetWidth; el.classList.add(cls); setTimeout(() => el.classList.remove(cls), ms); };

  /* ---------- 29 pureai : hairline canvas + thinking stream ---------- */
  VD.register({
    id: 'pureai',
    name: '纯净轻灰 · 思考流',
    mount(root, ctx) {
      VD.css('pureai', `
        .f-pureai{background:#f6f6f5;color:#141414;font-family:${F.sans}}
        .f-pureai .t{position:absolute;left:5.5cqw;top:46cqh;transform:translateY(-55%);font-size:50cqh;font-weight:200;letter-spacing:-.06em;line-height:.8;font-variant-numeric:tabular-nums}
        .f-pureai .vl{position:absolute;left:61cqw;top:9cqh;bottom:9cqh;width:1px;background:#d9d9d6}
        .f-pureai .lab{position:absolute;left:64.5cqw;top:9cqh;font-size:3.2cqh;letter-spacing:.2em;color:#9a9a96}
        .f-pureai .ln{position:absolute;left:64.5cqw;right:4cqw;font-size:4.6cqh;color:#8d8d89;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;transition:opacity .6s,color .6s}
        .f-pureai .ln.on{color:#141414}
        .f-pureai .pill{position:absolute;left:5.5cqw;bottom:8cqh;width:49cqw;height:12cqh;border-radius:6cqh;background:#fff;box-shadow:0 .4cqh 2.4cqh rgba(20,20,20,.07),0 0 0 1px #e8e8e5;display:flex;align-items:center;padding:0 5cqh;gap:3cqh;font-size:4.6cqh;overflow:hidden}
        .f-pureai .dot{width:2.4cqh;height:2.4cqh;border-radius:50%;background:#bbb;flex:none}
        .f-pureai .pg{position:absolute;left:0;top:0;height:2px;background:#141414;transition:width .8s}
        .f-pureai .cur{display:inline-block;width:.5cqh;height:4.6cqh;background:#141414;vertical-align:middle;margin-left:.8cqh}
        .f-pureai .dd{position:absolute;left:5.5cqw;top:9cqh;font-size:3.4cqh;letter-spacing:.14em;color:#8d8d89}
      `);
      const t = h('div', { class: 't' }), pg = h('div', { class: 'pg' }), dd = h('div', { class: 'dd' });
      const lns = [0, 1, 2, 3, 4].map((i) => h('div', { class: 'ln', style: `top:${19 + i * 11}cqh` }));
      const dot = h('div', { class: 'dot' }), pt = h('span'), cur = h('i', { class: 'cur' });
      const pill = h('div', { class: 'pill' }, [dot, pt, cur]);
      root.append(pg, dd, t, h('div', { class: 'vl' }), h('div', { class: 'lab' }, 'AGENT · 状态推理'), ...lns, pill);
      let m24 = ctx.store.m ?? 1, pm = ctx.store.pm || 0;
      ctx.tap(t, () => { ctx.store.m = m24 = 1 - m24; ctx.vib(); t.style.opacity = .3; setTimeout(() => (t.style.opacity = 1), 160); });
      ctx.tap(pill, () => { ctx.store.pm = pm = (pm + 1) % 3; ctx.vib(); });
      t.style.transition = 'opacity .3s';
      return {
        tick(s) {
          T(t, tm(s, !m24)); T(dd, `${s.month}月${s.day}日 ${s.weekZh} · ${s.secF.toFixed(0).padStart(2, '0')}s`);
          pg.style.width = s.batPct + '%'; pg.style.background = s.lowBat ? '#d9422b' : '#141414';
          const L = [
            `读取电池 · ${s.batPct}% · ${s.charging ? '正在充电' : '未接电源'}`,
            `功率 ${s.watts.toFixed(1)}W · 电池 ${s.temp.toFixed(1)}°C${s.temp > 40 ? ' · 偏热' : ''}`,
            s.full ? '已充满，可以拔掉电源' : s.charging ? `预计 ${s.etaMin} 分钟充满 · ${etaAt(s)}` : s.lowBat ? '电量偏低，建议接入电源' : '电量充足，保持待机',
            s.music ? `正在播放 ${s.track.title} — ${s.track.artist}` : '没有媒体播放',
            `闹钟 ${s.alarm} · ${s.unread} 条未读`,
          ];
          const lit = Math.floor(s.t * (0.35 + s.watts / 25)) % 5;
          lns.forEach((e, i) => { T(e, (i === lit ? '› ' : '  ') + L[i]); e.className = 'ln' + (i === lit ? ' on' : ''); e.style.opacity = i === lit ? 1 : 0.55 - i * 0.05; });
          T(pt, pm === 0 ? `电量 ${s.batPct}%` : pm === 1 ? `功率 ${s.watts.toFixed(1)}W` : s.charging ? `预计 ${s.etaMin} 分满` : '未在充电');
          dot.style.background = s.lowBat ? '#d9422b' : s.charging ? '#141414' : '#bbb';
          dot.style.opacity = s.charging ? 0.4 + 0.6 * Math.abs(Math.sin(s.t * (1 + s.watts / 8))) : 1;
          cur.style.opacity = Math.floor(s.t * 2) % 2;
          night(root, s, 'sepia(1) hue-rotate(-40deg) saturate(1.2) brightness(.5)');
        },
      };
    },
  });

  /* ---------- 30 doorline : tear-off ticket ---------- */
  VD.register({
    id: 'doorline',
    name: '光门夜演 · 入场券',
    mount(root, ctx) {
      const r = VD.rng(30), hs = Array.from({ length: 18 }, () => 40 + r() * 60);
      const nt = 'radial-gradient(circle at 100% 0,#0000 2.6cqh,#000 calc(2.6cqh + .5px)),radial-gradient(circle at 100% 100%,#0000 2.6cqh,#000 calc(2.6cqh + .5px))';
      const nt2 = nt.replace(/100% 0/, '0 0').replace(/100% 100%/, '0 100%');
      VD.css('doorline', `
        .f-doorline{background:linear-gradient(180deg,#86d4f2 0%,#283fc0 48%,#050813 100%);font-family:${F.display};color:#fafafa}
        .f-doorline .door{position:absolute;left:84cqw;top:10cqh;width:11cqw;height:84cqh;border-radius:6cqw 6cqw 0 0;background:linear-gradient(180deg,#fff,rgba(255,255,255,.1) 85%);box-shadow:0 0 6cqh rgba(134,212,242,.6)}
        .f-doorline .tk{position:absolute;left:5cqw;top:12cqh;height:76cqh;display:flex;filter:drop-shadow(0 1.6cqh 2.4cqh rgba(0,0,0,.35))}
        .f-doorline .mn{width:53cqw;background:#283fc0;-webkit-mask:${nt};-webkit-mask-composite:source-in;mask:${nt};mask-composite:intersect;position:relative;padding:6cqh 3.4cqw}
        .f-doorline .st{width:19cqw;background:#fafafa;color:#07090d;-webkit-mask:${nt2};-webkit-mask-composite:source-in;mask:${nt2};mask-composite:intersect;position:relative;border-left:2px dashed #283fc0;transition:transform .9s cubic-bezier(.3,1.4,.4,1);transform-origin:0 100%;padding:6cqh 2cqw}
        .f-doorline .st.tear{transform:rotate(7deg) translate(2cqw,2cqh)}
        .f-doorline .tt{position:absolute;left:3.2cqw;top:15cqh;font-size:43cqh;font-weight:800;letter-spacing:-.05em;line-height:.85}
        .f-doorline .sm{font-size:3.2cqh;letter-spacing:.18em;opacity:.8;white-space:nowrap}
        .f-doorline .bt{position:absolute;left:3.4cqw;right:3cqw;bottom:5cqh;display:flex;justify-content:space-between;align-items:flex-end;font-size:4cqh}
        .f-doorline .bars{position:absolute;left:2cqw;right:2cqw;top:20cqh;height:30cqh;display:flex;gap:.35cqw;align-items:flex-end}
        .f-doorline .bars i{flex:1;background:#283fc0;border-radius:1px;transition:opacity .4s}
        .f-doorline .eq{display:inline-flex;gap:.4cqh;height:4cqh;align-items:flex-end;margin-right:1.4cqh}
        .f-doorline .eq b{width:.7cqh;background:#86d4f2;height:100%;transform-origin:bottom}
      `);
      const door = h('div', { class: 'door' }), tt = h('div', { class: 'tt' });
      const sm1 = h('div', { class: 'sm' }), dt = h('b'), trk = h('span');
      const eqs = [0, 1, 2, 3].map(() => h('b')), eq = h('span', { class: 'eq' }, eqs);
      const mn = h('div', { class: 'mn' }, [sm1, tt, h('div', { class: 'bt' }, [dt, h('span', {}, [eq, trk])])]);
      const bars = hs.map((v) => h('i', { style: `height:${v}%` }));
      const pct = h('b', { style: 'position:absolute;left:2cqw;bottom:5cqh;font-size:9cqh;letter-spacing:-.04em' });
      const sub = h('div', { class: 'sm', style: 'position:absolute;left:2cqw;top:6cqh;color:#283fc0' }, 'ADMIT ONE');
      const wl = h('div', { class: 'sm', style: 'position:absolute;left:2cqw;bottom:16cqh;color:#555' });
      const st = h('div', { class: 'st' }, [sub, h('div', { class: 'bars' }, bars), pct, wl]);
      root.append(door, h('div', { class: 'tk' }, [mn, st]));
      let m24 = ctx.store.m ?? 1;
      ctx.tap(tt, () => { ctx.store.m = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(st, () => { ctx.vib(); once(st, 'tear', 1100); });
      return {
        tick(s) {
          T(tt, tm(s, !m24)); T(sm1, `DOORLINE LIVE · 夜演 · 入场 ${s.alarm}`);
          T(dt, `${s.month}.${pad(s.day)} ${s.weekEn}`); T(trk, s.music ? `${s.track.title} · ${s.track.artist}` : '现场静音');
          eqs.forEach((e, i) => (e.style.transform = `scaleY(${s.music ? 0.25 + 0.75 * Math.abs(Math.sin(s.t * (3 + i * 1.3) + i)) : 0.15})`));
          const n = Math.round(s.bat * bars.length);
          bars.forEach((b, i) => { b.style.opacity = i < n ? 1 : 0.14; b.style.background = s.lowBat ? '#d9422b' : s.temp > 40 ? '#e8590c' : '#283fc0'; });
          T(pct, s.batPct + '%'); T(wl, s.charging ? `${s.watts.toFixed(1)}W · ${s.temp.toFixed(1)}°C` : `未充电 · ${s.temp.toFixed(1)}°C`);
          const g = s.charging ? 0.5 + 0.5 * Math.sin(s.t * (1 + s.watts / 6)) : 0.15;
          door.style.boxShadow = `0 0 ${3 + g * 9}cqh rgba(134,212,242,${0.3 + g * 0.5})`;
          door.style.opacity = 0.55 + s.dayFrac * 0 + g * 0.45;
          night(root, s, NF);
        },
      };
    },
  });

  /* ---------- 31 crystal : diamond member card + dock ---------- */
  VD.register({
    id: 'crystal',
    name: '晶蓝会员 · 晶钻卡',
    mount(root, ctx) {
      VD.css('crystal', `
        .f-crystal{background:linear-gradient(160deg,#dff0ff,#f6f7fb 70%);font-family:${F.sans};color:#10224a;perspective:140cqh}
        .f-crystal .card{position:absolute;left:5cqw;top:9cqh;width:57cqw;height:82cqh;transform-style:preserve-3d;transition:transform .9s cubic-bezier(.3,1.2,.4,1)}
        .f-crystal .fc{position:absolute;inset:0;border-radius:4cqh;backface-visibility:hidden;overflow:hidden;background:linear-gradient(135deg,#2b6eff,#6878ff);color:#fff;box-shadow:0 3cqh 5cqh rgba(43,110,255,.28)}
        .f-crystal .bk{transform:rotateY(180deg);background:linear-gradient(135deg,#1c3fa8,#2b6eff)}
        .f-crystal .sh{position:absolute;inset:-30%;mix-blend-mode:soft-light}
        .f-crystal .tt{position:absolute;left:4cqw;bottom:5cqh;font-size:46cqh;font-weight:700;letter-spacing:-.05em;line-height:.8}
        .f-crystal .sm{position:absolute;left:4cqw;top:6cqh;font-size:3.4cqh;letter-spacing:.2em;opacity:.85}
        .f-crystal .dock{position:absolute;left:65.5cqw;top:9cqh;width:29.5cqw;height:82cqh;display:grid;grid-template-columns:1.1fr 1fr;grid-template-rows:1.3fr 1fr .8fr;gap:1.6cqh}
        .f-crystal .dk{position:relative;overflow:hidden;border-radius:2.4cqh;background:#fff;box-shadow:0 .6cqh 2cqh rgba(43,110,255,.1);padding:2cqh 1.4cqw;display:flex;flex-direction:column;justify-content:space-between}
        .f-crystal .dk small{font-size:2.8cqh;color:#6878a0;letter-spacing:.1em;position:relative}
        .f-crystal .dk b{font-size:7.6cqh;letter-spacing:-.03em;position:relative;font-weight:700}
        .f-crystal .lq{position:absolute;left:0;right:0;bottom:0;background:linear-gradient(180deg,#8fb6ff,#2b6eff);transition:height .8s,background .6s}
      `);
      const sh = h('div', { class: 'sh' }), tt = h('div', { class: 'tt' }), sm = h('div', { class: 'sm' });
      const polys = h('svg', { viewBox: '0 0 100 45', preserveAspectRatio: 'none', style: 'position:absolute;inset:0;width:100%;height:100%;opacity:.22', html: '<polygon points="0,0 40,0 20,25" fill="#fff"/><polygon points="40,0 75,0 55,30" fill="#9ac"/><polygon points="75,0 100,0 100,28" fill="#fff"/><polygon points="0,45 30,45 20,25" fill="#fff"/><polygon points="100,45 60,45 80,25" fill="#9ac"/>' });
      const front = h('div', { class: 'fc' }, [polys, sh, sm, tt]);
      const bsec = h('div', { style: 'position:absolute;left:4cqw;top:12cqh;font-size:36cqh;font-weight:700;letter-spacing:-.04em;line-height:.9' });
      const bd = h('div', { style: 'position:absolute;left:4cqw;bottom:6cqh;font-size:5cqh;line-height:1.5;opacity:.9' });
      const back = h('div', { class: 'fc bk' }, [h('div', { class: 'sm' }, 'SECONDS · 日期'), bsec, bd]);
      const card = h('div', { class: 'card' }, [front, back]);
      const lq = h('div', { class: 'lq' }), l1 = h('small'), v1 = h('b');
      const d1 = h('div', { class: 'dk', style: 'grid-row:1/3' }, [lq, l1, v1]);
      const l2 = h('small'), v2 = h('b'), d2 = h('div', { class: 'dk' }, [l2, v2]);
      const l3 = h('small'), v3 = h('b'), d3 = h('div', { class: 'dk' }, [l3, v3]);
      const l4 = h('small'), v4 = h('b', { style: 'font-size:5.6cqh' }), d4 = h('div', { class: 'dk', style: 'grid-column:1/3;flex-direction:row;align-items:center' }, [l4, v4]);
      root.append(card, h('div', { class: 'dock' }, [d1, d2, d3, d4]));
      let flip = 0, m24 = ctx.store.m ?? 1, bm = ctx.store.bm || 0;
      ctx.tap(card, () => { flip = 1 - flip; card.style.transform = flip ? 'rotateY(180deg)' : ''; ctx.vib(); });
      ctx.tap(d1, () => { ctx.store.bm = bm = (bm + 1) % 3; ctx.vib(); });
      ctx.tap(tt, () => { ctx.store.m = m24 = 1 - m24; });
      return {
        tick(s) {
          T(tt, tm(s, !m24)); T(sm, `CRYSTAL MEMBER · ${s.month}/${s.day} ${s.weekZh}`);
          T(bsec, pad(s.s) + (m24 ? '' : ' ' + s.p)); T(bd, `${s.year}年${s.month}月${s.day}日\n${s.weekZh}`.replace('\n', ' · '));
          const dayHue = 215 + Math.sin(s.dayFrac * 6.283) * 14;
          card.style.filter = `hue-rotate(${dayHue - 215}deg)`;
          sh.style.background = `linear-gradient(${115 + s.tilt * 50 + s.secF * 2}deg,transparent 30%,rgba(255,255,255,.9) 50%,transparent 70%)`;
          sh.style.transform = `translateX(${s.tilt * 12 + Math.sin(s.t * (0.4 + s.watts / 40)) * 8}%)`;
          lq.style.height = s.batPct + '%'; lq.style.background = s.lowBat ? 'linear-gradient(180deg,#ffb0a0,#e5482e)' : '';
          T(l1, bm === 0 ? '电量' : bm === 1 ? '充满时刻' : '容量'); T(v1, bm === 0 ? s.batPct + '%' : bm === 1 ? (s.charging ? etaAt(s) : '--:--') : Math.round(s.bat * 5000) + 'mAh');
          v1.style.fontSize = bm === 2 ? '5cqh' : '';
          T(l2, '功率'); T(v2, s.watts.toFixed(1) + 'W');
          T(l3, '电池温度'); T(v3, s.temp.toFixed(1) + '°'); v3.style.color = s.temp > 40 ? '#e5482e' : '';
          T(l4, s.full ? '已充满 ' : s.charging ? `充电中 · 预计 ${s.etaMin} 分满` : '未接电源');
          v4.style.color = s.charging ? '#2b6eff' : '#6878a0';
          night(root, s, NF);
        },
      };
    },
  });

  /* ---------- 32 stillwave : brushed alu analog deck ---------- */
  VD.register({
    id: 'stillwave',
    name: '静波声记 · 铝壳录音机',
    mount(root, ctx) {
      const up = '0 .8cqh 1.6cqh #b5b8b8,0 -.8cqh 1.6cqh #fff', dn = 'inset .6cqh .6cqh 1.4cqh #b5b8b8,inset -.6cqh -.6cqh 1.4cqh #fff';
      VD.css('stillwave', `
        .f-stillwave{background:linear-gradient(145deg,#e4e5e5,#d7d9d9);font-family:${F.mono};color:#4f5252}
        .f-stillwave .dial{position:absolute;left:5cqw;top:9cqh;width:82cqh;height:82cqh;border-radius:50%;box-shadow:${up}}
        .f-stillwave .dial svg{position:absolute;inset:6%;width:88%;height:88%;border-radius:50%;box-shadow:${dn};background:#e0e2e2}
        .f-stillwave .lcd{position:absolute;left:53cqw;top:9cqh;width:42cqw;height:34cqh;border-radius:2.4cqh;box-shadow:${dn};background:#d9dbdb;display:flex;align-items:center;justify-content:center;font-size:25cqh;letter-spacing:-.04em;color:#202222;font-weight:700}
        .f-stillwave .vu{position:absolute;left:53cqw;top:50cqh;width:42cqw;height:12cqh;display:flex;gap:.4cqw;align-items:center;padding:0 1.4cqw;border-radius:2cqh;box-shadow:${dn}}
        .f-stillwave .vu i{flex:1;height:55%;border-radius:.3cqh;background:#c3c6c6;transition:background .2s}
        .f-stillwave .row{position:absolute;left:53cqw;top:68cqh;width:42cqw;height:23cqh;display:flex;gap:2cqw;align-items:center}
        .f-stillwave .reel{width:21cqh;height:21cqh;border-radius:50%;box-shadow:${up};position:relative;flex:none}
        .f-stillwave .reel svg{position:absolute;inset:12%;width:76%;height:76%}
        .f-stillwave .rec{margin-left:auto;width:19cqh;height:19cqh;border-radius:50%;box-shadow:${up};display:flex;align-items:center;justify-content:center;transition:box-shadow .2s}
        .f-stillwave .rec.on{box-shadow:${dn}}
        .f-stillwave .rec i{width:7cqh;height:7cqh;border-radius:50%;background:#8a8d8d}
        .f-stillwave .info{font-size:3.1cqh;line-height:1.5;letter-spacing:.06em;white-space:nowrap}
      `);
      let ticks = ''; for (let i = 0; i < 60; i++) { const a = i * 6, L = i % 5 ? 2 : 5; ticks += `<line x1="50" y1="3" x2="50" y2="${3 + L}" stroke="${i % 5 ? '#9a9d9d' : '#202222'}" stroke-width="${i % 5 ? .4 : .9}" transform="rotate(${a} 50 50)"/>`; }
      const hand = (w, l, c) => h('line', { x1: 50, y1: 52, x2: 50, y2: l, stroke: c, 'stroke-width': w, 'stroke-linecap': 'round' });
      const hh = hand(2.4, 26, '#202222'), mh = hand(1.5, 14, '#202222'), sh2 = hand(.6, 10, '#e5482e');
      const arc = h('path', { fill: 'none', stroke: '#4f5252', 'stroke-width': 1.2, 'stroke-linecap': 'round', pathLength: 100, 'stroke-dasharray': '0 100' });
      const dialSvg = h('svg', { viewBox: '0 0 100 100', html: ticks }); 
      arc.setAttribute('d', 'M50 22 A28 28 0 1 1 49.9 22'); dialSvg.append(arc, hh, mh, sh2, h('circle', { cx: 50, cy: 50, r: 1.6, fill: '#202222' }));
      const lcd = h('div', { class: 'lcd' }), vu = [];
      for (let i = 0; i < 24; i++) vu.push(h('i'));
      const mkReel = () => { const g = h('g'); g.innerHTML = '<circle cx="50" cy="50" r="14" fill="#cfd1d1"/><path d="M50 36v28M36 50h28M40 40l20 20M60 40L40 60" stroke="#8a8d8d" stroke-width="3"/>'; return h('svg', { viewBox: '0 0 100 100', html: '<g class="g"><circle cx="50" cy="50" r="46" fill="none" stroke="#9a9d9d" stroke-width="2" stroke-dasharray="3 5"/><path d="M50 8v22M50 70v22M8 50h22M70 50h22" stroke="#6b6e6e" stroke-width="5"/></g>' }); };
      const r1 = h('div', { class: 'reel' }, mkReel()), r2 = h('div', { class: 'reel' }, mkReel());
      const info = h('div', { class: 'info' }), ri = h('i'), rec = h('div', { class: 'rec' }, ri);
      root.append(h('div', { class: 'dial' }, dialSvg), lcd, h('div', { class: 'vu' }, vu), h('div', { class: 'row' }, [r1, r2, info, rec]));
      let m24 = ctx.store.m ?? 1, on = ctx.store.rec || 0, t0 = performance.now(), ang = 0;
      ctx.tap(lcd, () => { ctx.store.m = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(rec, () => { ctx.store.rec = on = 1 - on; t0 = performance.now(); rec.classList.toggle('on', !!on); ctx.vib(); });
      rec.classList.toggle('on', !!on);
      const gs = [r1.querySelector('.g'), r2.querySelector('.g')];
      return {
        tick(s) {
          hh.setAttribute('transform', `rotate(${s.hrF * 30} 50 50)`); mh.setAttribute('transform', `rotate(${s.minF * 6} 50 50)`); sh2.setAttribute('transform', `rotate(${s.secF * 6} 50 50)`);
          arc.setAttribute('stroke-dasharray', `${s.bat * 100} 100`); arc.setAttribute('stroke', s.lowBat ? '#e5482e' : '#4f5252');
          T(lcd, tm(s, !m24));
          const lvl = clamp(s.watts / 30, 0, 1) * 24 + (s.music ? Math.abs(Math.sin(s.t * 6)) * 4 : 0);
          vu.forEach((e, i) => { const lit = i < lvl; e.style.background = !lit ? '#c3c6c6' : i > 19 ? '#e5482e' : '#4f5252'; });
          ang += (s.music ? 3 : 0) + (s.charging ? s.watts / 12 : 0); gs.forEach((g, i) => g.setAttribute('transform', `rotate(${i ? ang * 0.8 : ang} 50 50)`));
          const el = Math.floor((performance.now() - t0) / 1000);
          T(info, on ? `● REC ${pad(Math.floor(el / 60))}:${pad(el % 60)}\n${s.track.title}` : `${s.charging ? 'CHG' : 'BAT'} ${s.batPct}%\n${s.temp.toFixed(1)}°C ${s.watts.toFixed(1)}W`);
          info.style.whiteSpace = 'pre'; ri.style.background = on ? (Math.floor(s.t * 2) % 2 ? '#e5482e' : '#a33') : '#8a8d8d';
          root.style.opacity = 1; night(root, s, 'sepia(1) hue-rotate(-40deg) saturate(1.3) brightness(.5)');
        },
      };
    },
  });

  /* ---------- 33 sunny : lemon poster, stacked time + ticker ---------- */
  VD.register({
    id: 'sunny',
    name: '柠黄市集 · 秒杀海报',
    mount(root, ctx) {
      VD.css('sunny', `
        .f-sunny{background:linear-gradient(160deg,#ffe436,#ffc42c 85%);font-family:${F.display};color:#1e1b18}
        .f-sunny .tk{position:absolute;left:0;right:0;top:0;height:11cqh;background:#1e1b18;color:#ffe436;overflow:hidden;display:flex;align-items:center;font-size:5.4cqh;font-weight:800;white-space:nowrap}
        .f-sunny .tk span{display:inline-block;will-change:transform}
        .f-sunny .hh,.f-sunny .mm{position:absolute;left:4.5cqw;font-size:43cqh;font-weight:900;letter-spacing:-.06em;line-height:.8}
        .f-sunny .hh{top:15cqh}.f-sunny .mm{top:55cqh;color:#ff6a26;-webkit-text-stroke:0}
        .f-sunny .st{position:absolute;left:61cqw;top:21cqh;width:34cqh;height:34cqh;border-radius:50%;background:#ff6a26;color:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;box-shadow:0 1.4cqh 0 #1e1b18;transform:rotate(-8deg);transition:transform .8s cubic-bezier(.3,1.4,.4,1)}
        .f-sunny .st b{font-size:13cqh;line-height:.9;letter-spacing:-.04em}.f-sunny .st small{font-size:3.6cqh;font-weight:700;letter-spacing:.1em}
        .f-sunny .tg{position:absolute;background:#fff;border-radius:1.6cqh;font-weight:800;padding:1.6cqh 1.6cqw;box-shadow:0 .7cqh 0 #1e1b18}
        .f-sunny .pb{position:absolute;left:61cqw;top:66cqh;width:33.5cqw;height:5cqh;border-radius:2.5cqh;background:#1e1b18;overflow:hidden}
        .f-sunny .pb i{display:block;height:100%;background:#ffe436;transition:width .8s}
      `);
      const msgs = (s) => [
        `⚡ 限时秒杀 · 充电中 ${s.watts.toFixed(1)}W · 预计 ${s.etaMin} 分满 · 电池 ${s.temp.toFixed(1)}°C · ${s.weekZh}好物拼团 ·  `,
        `🔥 电量 ${s.batPct}% · ${s.music ? '正在播放 ' + s.track.title : '静音中'} · 闹钟 ${s.alarm} · ${s.unread} 条未读 ·  `,
      ];
      const tkS = h('span'), tk = h('div', { class: 'tk' }, tkS);
      const hh = h('div', { class: 'hh' }), mm = h('div', { class: 'mm' });
      const pct = h('b'), sl = h('small'), st = h('div', { class: 'st' }, [sl, pct]);
      const bar = h('i'), pb = h('div', { class: 'pb' }, bar);
      const t1 = h('div', { class: 'tg', style: 'left:61cqw;top:76cqh;font-size:4.6cqh;transform:rotate(-1.5deg)' });
      const t2 = h('div', { class: 'tg', style: 'left:81cqw;top:76cqh;font-size:4.6cqh;background:#1e1b18;color:#ffe436;transform:rotate(2deg)' });
      root.append(tk, hh, mm, st, pb, t1, t2);
      let m24 = ctx.store.m ?? 1, mi = ctx.store.mi || 0, spin = 0;
      ctx.tap(hh, () => { ctx.store.m = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(mm, () => { ctx.store.m = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(tk, () => { ctx.store.mi = mi = 1 - mi; });
      ctx.tap(st, () => { spin += 360; st.style.transform = `rotate(${-8 + spin}deg)`; ctx.vib(); });
      let x = 0;
      return {
        tick(s) {
          const tx = tm(s, !m24).split(':'); T(hh, tx[0]); T(mm, tx[1]);
          T(tkS, msgs(s)[mi].repeat(3)); const w = tkS.offsetWidth / 3 || 1;
          x = (x + 0.4 + s.watts / 12) % w; tkS.style.transform = `translateX(${-x}px)`;
          T(sl, s.full ? '已满' : s.charging ? '已拼 · 充电' : s.lowBat ? '电量告急' : '已拼');
          T(pct, s.batPct + '%'); bar.style.width = s.batPct + '%'; bar.style.background = s.lowBat ? '#ff4d2e' : '#ffe436';
          st.style.background = s.temp > 40 ? '#d9301c' : '#ff6a26';
          T(t1, s.charging ? `${s.watts.toFixed(1)}W 快充` : '未接电源'); T(t2, `${s.temp.toFixed(1)}°C · ${s.month}/${s.day}`);
          const warm = s.dayFrac > 0.75 || s.dayFrac < 0.25 ? 0.9 : 1; root.style.opacity = warm;
          night(root, s, NF);
        },
      };
    },
  });

  /* ---------- 34 chenglan : ECG + battery ring ---------- */
  VD.register({
    id: 'chenglan',
    name: '澄蓝健康 · 体征环',
    mount(root, ctx) {
      VD.css('chenglan', `
        .f-chenglan{background:linear-gradient(170deg,#B9DFF7,#F8FCFF 72%);font-family:${F.sans};color:#101C35}
        .f-chenglan .tt{position:absolute;left:5cqw;top:10cqh;font-size:38cqh;font-weight:300;letter-spacing:-.05em;line-height:.9}
        .f-chenglan .ecg{position:absolute;left:5cqw;top:57cqh;width:52cqw;height:20cqh;transition:transform .4s}
        .f-chenglan .ecg.pulse{animation:cl-p .9s}
        @keyframes cl-p{40%{transform:scaleY(1.5)}}
        .f-chenglan .gl{position:absolute;left:5cqw;bottom:7cqh;display:flex;gap:1.4cqw;font-size:3.6cqh}
        .f-chenglan .gl span{padding:1.4cqh 1.6cqw;border-radius:99cqh;background:rgba(255,255,255,.55);box-shadow:0 0 0 1px rgba(19,85,247,.12)}
        .f-chenglan .ring{position:absolute;left:63cqw;top:8cqh;width:84cqh;height:84cqh}
        .f-chenglan .cn{position:absolute;left:63cqw;top:8cqh;width:84cqh;height:84cqh;display:flex;flex-direction:column;align-items:center;justify-content:center}
        .f-chenglan .cn b{font-size:17cqh;font-weight:600;letter-spacing:-.04em;line-height:1}.f-chenglan .cn small{font-size:3.4cqh;color:#4a5f8c;letter-spacing:.14em}
      `);
      const tt = h('div', { class: 'tt' });
      let tk = ''; for (let i = 0; i < 60; i++) tk += `<line x1="50" y1="2.5" x2="50" y2="${i % 5 ? 4 : 6}" stroke="#101C35" stroke-opacity="${i % 5 ? .25 : .7}" stroke-width=".5" transform="rotate(${i * 6} 50 50)"/>`;
      const bg = h('circle', { cx: 50, cy: 50, r: 40, fill: 'none', stroke: 'rgba(19,85,247,.12)', 'stroke-width': 5 });
      const arc = h('circle', { cx: 50, cy: 50, r: 40, fill: 'none', stroke: '#1355F7', 'stroke-width': 5, 'stroke-linecap': 'round', pathLength: 100, 'stroke-dasharray': '0 100', transform: 'rotate(-90 50 50)' });
      const dot = h('circle', { cx: 50, cy: 7, r: 1.8, fill: '#101C35' });
      const ring = h('svg', { class: 'ring', viewBox: '0 0 100 100', html: tk }); ring.append(bg, arc, dot);
      const cb = h('b'), cs = h('small'), cn = h('div', { class: 'cn' }, [cb, cs]);
      const ep = h('path', { d: 'M0 30 H60 L70 30 L78 8 L88 52 L96 30 H130 L140 30 L146 20 L154 38 L160 30 H240 L250 30 L258 6 L268 54 L276 30 H320 L330 30 L336 22 L344 36 L350 30 H400', fill: 'none', stroke: '#1355F7', 'stroke-width': 2.4, 'stroke-linecap': 'round', 'stroke-linejoin': 'round', pathLength: 200, 'stroke-dasharray': '70 130' });
      const ghost = h('path', { d: ep.getAttribute('d'), fill: 'none', stroke: 'rgba(19,85,247,.15)', 'stroke-width': 1 });
      const ecg = h('svg', { class: 'ecg', viewBox: '0 0 400 60', preserveAspectRatio: 'none' }); ecg.append(ghost, ep);
      const g1 = h('span'), g2 = h('span'), g3 = h('span');
      root.append(tt, ecg, h('div', { class: 'gl' }, [g1, g2, g3]), ring, cn);
      let m24 = ctx.store.m ?? 1, rm = ctx.store.rm || 0;
      ctx.tap(tt, () => { ctx.store.m = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(cn, () => { ctx.store.rm = rm = (rm + 1) % 3; ctx.vib(); });
      ctx.tap(ecg, () => { once(ecg, 'pulse', 950); ctx.vib(); });
      return {
        tick(s) {
          T(tt, tm(s, !m24));
          const a = s.secF * 6; dot.setAttribute('transform', `rotate(${a} 50 50)`);
          arc.setAttribute('stroke-dasharray', `${s.bat * 100} 100`);
          const c = s.lowBat ? '#e5482e' : s.temp > 40 ? '#f08a00' : '#1355F7'; arc.setAttribute('stroke', c); ep.setAttribute('stroke', c);
          ep.setAttribute('stroke-dashoffset', -(s.t * (20 + s.watts * 3)) % 200);
          T(cb, rm === 0 ? s.batPct + '%' : rm === 1 ? s.watts.toFixed(1) : s.temp.toFixed(1) + '°');
          T(cs, rm === 0 ? (s.charging ? '充电中' : s.lowBat ? '电量偏低' : '电量') : rm === 1 ? '瓦特 W' : '电池体温');
          T(g1, `${s.month}月${s.day}日 ${s.weekZh}`); T(g2, s.charging ? `预计 ${s.etaMin} 分满` : '未充电'); T(g3, `${s.weather.c} ${s.weather.t}°`);
          g3.style.display = s.night ? 'none' : '';
          root.style.backgroundSize = 'auto'; night(root, s, 'sepia(1) hue-rotate(-40deg) saturate(1.2) brightness(.55)');
        },
      };
    },
  });

  /* ---------- 35 limeclub : 24h bar chart time + lanyard pass ---------- */
  VD.register({
    id: 'limeclub',
    name: '酸柠露营社 · 挂绳通行证',
    mount(root, ctx) {
      const rg = VD.rng(35), hts = Array.from({ length: 24 }, (_, i) => 28 + 52 * Math.abs(Math.sin(i * 0.52 + 1)) * (0.6 + rg() * 0.4));
      VD.css('limeclub', `
        .f-limeclub{background:radial-gradient(120% 120% at 20% 0,#c8f36b 0,#e4f7b4 45%,#f5f7f2 85%);font-family:${F.display};color:#181a16}
        .f-limeclub .tt{position:absolute;left:4cqw;top:5cqh;font-size:50cqh;font-weight:800;letter-spacing:-.07em;line-height:.85}
        .f-limeclub .bars{position:absolute;left:4cqw;bottom:6cqh;width:56cqw;height:26cqh;display:flex;gap:.5cqw;align-items:flex-end}
        .f-limeclub .bars i{flex:1;border-radius:.6cqh .6cqh 0 0;background:#181a16;transition:background .4s}
        .f-limeclub .lb{position:absolute;left:4cqw;top:62cqh;font-size:3.4cqh;letter-spacing:.14em;color:#4a5040}
        .f-limeclub .lan{position:absolute;left:78cqw;top:-8cqh;width:1.2cqh;height:30cqh;background:#ff6b2c;transform-origin:50% 0}
        .f-limeclub .pass{position:absolute;left:67cqw;top:20cqh;width:26cqw;height:70cqh;border-radius:3cqh;background:#181a16;color:#f5f7f2;padding:4cqh 1.8cqw;transform-origin:50% -10cqh;transition:transform .4s;box-shadow:0 2.4cqh 4cqh rgba(24,26,22,.3)}
        .f-limeclub .pass:before{content:"";position:absolute;left:50%;top:2.4cqh;width:6cqh;height:1.2cqh;margin-left:-3cqh;border-radius:1cqh;background:#c8f36b}
        .f-limeclub .pass small{display:block;font-size:2.8cqh;letter-spacing:.16em;color:#9aa38a;margin-top:3cqh}
        .f-limeclub .pass b{display:block;font-size:12cqh;letter-spacing:-.05em;color:#c8f36b;line-height:1;margin-top:.8cqh;white-space:nowrap}
        .f-limeclub .go{position:absolute;left:4cqw;top:72cqh;display:none}
        .f-limeclub .gp{position:absolute;left:1.8cqw;bottom:3.6cqh;height:12cqh;padding:0 3.2cqh 0 1.6cqh;border-radius:6cqh;background:#c8f36b;color:#181a16;display:flex;align-items:center;gap:1.4cqh;font-weight:800;font-size:5cqh;overflow:hidden}
        .f-limeclub .gp i{width:8.8cqh;height:8.8cqh;border-radius:50%;background:#181a16;color:#c8f36b;display:flex;align-items:center;justify-content:center;font-style:normal;font-size:4cqh}
        .f-limeclub .gp.ok{animation:lc-g .8s}
        @keyframes lc-g{30%{transform:scale(1.12);background:#ff6b2c}}
      `);
      const tt = h('div', { class: 'tt' }), lb = h('div', { class: 'lb' });
      const bars = hts.map((v) => h('i', { style: `height:${v}%` }));
      const lan = h('div', { class: 'lan' }), l1 = h('small'), v1 = h('b'), l2 = h('small'), v2 = h('b', { style: 'font-size:6cqh;color:#f5f7f2' });
      const gi = h('i', { html: 'GO' }), gt = h('span'), gp = h('div', { class: 'gp' }, [gi, gt]);
      const pass = h('div', { class: 'pass' }, [l1, v1, l2, v2, gp]);
      root.append(tt, lb, h('div', { class: 'bars' }, bars), lan, pass);
      let m24 = ctx.store.m ?? 1, pm = ctx.store.pm || 0, ck = ctx.store.ck || 0;
      ctx.tap(tt, () => { ctx.store.m = m24 = 1 - m24; ctx.vib(); });
      ctx.tap(pass, () => { ctx.store.pm = pm = 1 - pm; ctx.vib(); });
      ctx.tap(gp, () => { ctx.store.ck = ++ck; once(gp, 'ok', 850); ctx.vib(); });
      return {
        tick(s) {
          T(tt, tm(s, !m24));
          T(lb, `今日 24 小时 · ${s.weekZh} ${s.month}/${s.day} · 第 ${s.h24} 时`);
          const cur = Math.floor(s.h24);
          bars.forEach((b, i) => { b.style.background = i < cur ? '#181a16' : i === cur ? '#ff6b2c' : 'rgba(24,26,22,.16)'; });
          bars[cur].style.transform = `scaleY(${1 + 0.07 * Math.sin(s.t * (2 + s.watts / 8))})`; bars[cur].style.transformOrigin = 'bottom';
          const sw = Math.sin(s.t * (0.8 + s.watts / 30)) * (s.charging ? 3 : 1) + s.tilt * 14;
          pass.style.transform = `rotate(${sw}deg)`; lan.style.transform = `rotate(${sw * 0.3}deg)`;
          if (pm === 0) { T(l1, '电量 · 营地能量'); T(v1, s.batPct + '%'); v1.style.color = s.lowBat ? '#ff6b2c' : '#c8f36b'; T(l2, s.charging ? `充电 ${s.watts.toFixed(1)}W · ${s.etaMin} 分满` : `未充电 · ${s.temp.toFixed(1)}°C`); }
          else { T(l1, s.music ? '正在播放' : '营地安静'); T(v1, s.music ? s.track.title : '--'); v1.style.fontSize = '6.4cqh'; T(l2, s.music ? s.track.artist : `闹钟 ${s.alarm}`); }
          if (pm === 0) v1.style.fontSize = '';
          T(gt, ck ? `已签到 ${ck}` : s.temp > 40 ? '电池偏热' : '签到');
          night(root, s, 'sepia(1) hue-rotate(-40deg) saturate(1.3) brightness(.5)');
        },
      };
    },
  });
})();
