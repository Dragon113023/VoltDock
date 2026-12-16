/* VoltDock ClockFace design-prototype runtime.
 * A face = VD.register({ id, name, mount(root, ctx) { ...; return { tick(s), unmount() } } })
 * Stage is a landscape 20:9 box (container-type:size). Faces MUST size with cqw/cqh/cqmin units.
 */
(function () {
  const VD = (window.VD = { faces: [], byId: {}, fmt: {} });

  VD.register = function (f) { VD.faces.push(f); VD.byId[f.id] = f; };

  // ---- helpers for faces -------------------------------------------------
  const pad = (n, l = 2) => String(n).padStart(l, '0');
  VD.pad = pad;
  VD.clamp = (v, a, b) => Math.min(b, Math.max(a, v));
  VD.lerp = (a, b, t) => a + (b - a) * t;
  VD.WEEK_ZH = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
  VD.WEEK_EN = ['SUN', 'MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT'];
  VD.MONTH_EN = ['JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC'];
  /** html element builder: VD.h('div', {class:'x', style:'..'}, 'text' | [children]) ; innerHTML via {html:'..'} */
  VD.h = function (tag, attrs, kids) {
    const ns = ['svg', 'g', 'path', 'circle', 'rect', 'line', 'text', 'polyline', 'polygon', 'defs', 'linearGradient', 'radialGradient', 'stop', 'clipPath', 'ellipse', 'filter', 'feGaussianBlur'].includes(tag) && (tag !== 'a');
    const el = ns ? document.createElementNS('http://www.w3.org/2000/svg', tag) : document.createElement(tag);
    for (const k in attrs || {}) {
      const v = attrs[k];
      if (k === 'html') el.innerHTML = v;
      else if (k === 'class') el.setAttribute('class', v);
      else if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
      else el.setAttribute(k, v);
    }
    if (kids != null) (Array.isArray(kids) ? kids : [kids]).forEach((c) => el.append(c instanceof Node ? c : document.createTextNode(c)));
    return el;
  };
  /** set CSS vars quickly */
  VD.vars = (el, o) => { for (const k in o) el.style.setProperty('--' + k, o[k]); };
  /** inject a <style> scoped to a face (use `.f-<id>` as the root selector) */
  VD.css = function (id, css) {
    if (document.getElementById('css-' + id)) return;
    const s = document.createElement('style'); s.id = 'css-' + id; s.textContent = css; document.head.append(s);
  };
  /** seeded rng */
  VD.rng = (seed) => () => ((seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296);
  /** fonts */
  VD.F = {
    sans: `"Inter","SF Pro Display","Segoe UI","PingFang SC","Microsoft YaHei",system-ui,sans-serif`,
    serif: `"Noto Serif SC","Songti SC","Source Han Serif SC","Georgia","Times New Roman",serif`,
    mono: `"JetBrains Mono","SF Mono","Cascadia Mono","Consolas",ui-monospace,monospace`,
    display: `"Helvetica Neue","Arial Narrow","Inter","Segoe UI","PingFang SC",sans-serif`,
  };

  // ---- shared device state (simulated, optionally real battery) ----------
  VD.device = {
    battery: 0.68,      // 0..1
    charging: true,
    watts: 18.4,        // charging power W (0 when unplugged)
    temp: 31.5,         // battery °C
    light: 0.55,        // ambient 0..1 (<0.2 = night)
    timeScale: 1,       // 1 = real time; >1 fast-forward for demo
    offsetMs: 0,
    music: true,        // media playing
    track: { title: 'Night Drive', artist: 'Kora', dur: 214 },
    steps: 6420,
    tilt: 0,            // -1..1 simulated gyro
    alarm: '07:30',
    weather: { t: 22, c: '多云', code: 'cloud' },
    unreadMsgs: 3,
    tapGlobal: 0,
  };

  function snapshot(dev, tNow) {
    const d = new Date(tNow + dev.offsetMs);
    const ms = d.getMilliseconds();
    const sec = d.getSeconds() + ms / 1000;
    const min = d.getMinutes() + sec / 60;
    const hr = (d.getHours() % 12) + min / 60;
    const mm = d.getMinutes();
    return {
      date: d, h24: d.getHours(), h12: d.getHours() % 12 || 12, m: mm, s: d.getSeconds(), ms,
      secF: sec, minF: min, hrF: hr, p: d.getHours() < 12 ? 'AM' : 'PM',
      hh: pad(d.getHours()), mi: pad(mm), ss: pad(d.getSeconds()),
      day: d.getDate(), month: d.getMonth() + 1, year: d.getFullYear(), dow: d.getDay(),
      weekZh: VD.WEEK_ZH[d.getDay()], weekEn: VD.WEEK_EN[d.getDay()], monthEn: VD.MONTH_EN[d.getMonth()],
      dayFrac: (d.getHours() * 3600 + d.getMinutes() * 60 + sec) / 86400,
      bat: dev.battery, batPct: Math.round(dev.battery * 100), charging: dev.charging,
      watts: dev.charging ? dev.watts : 0, temp: dev.temp, light: dev.light, night: dev.light < 0.2,
      music: dev.music, track: dev.track, steps: dev.steps, tilt: dev.tilt, alarm: dev.alarm,
      weather: dev.weather, unread: dev.unreadMsgs,
      // minutes to full at current watts (rough)
      etaMin: dev.charging ? Math.max(1, Math.round((1 - dev.battery) * 4500 / Math.max(5, dev.watts) * 60 / 60 * 1)) : 0,
      t: tNow / 1000, // monotonic seconds for animations
      lowBat: dev.battery <= 0.2 && !dev.charging,
      full: dev.battery >= 0.995,
    };
  }
  VD.snapshot = (t) => snapshot(VD.device, t || performance.now() + Date.now());

  // ---- mount manager -----------------------------------------------------
  /** Mount a face into a stage element. Returns handle {destroy, setActive(bool)}. */
  VD.mount = function (face, stage, opts) {
    opts = opts || {};
    stage.innerHTML = '';
    const root = document.createElement('div');
    root.className = 'face-root f-' + face.id;
    stage.append(root);
    const ctx = {
      stage, root, face, interactive: !!opts.interactive, device: VD.device,
      /** add a tap handler (works w/ pointer events; adds feedback class) */
      tap(el, fn) {
        el.style.cursor = 'pointer'; el.style.touchAction = 'manipulation';
        el.addEventListener('click', (e) => { e.stopPropagation(); fn(e); });
      },
      /** state that survives re-mounts of this face in this session */
      store: (VD.stores[face.id] = VD.stores[face.id] || {}),
      vib() { if (opts.interactive && navigator.vibrate) try { navigator.vibrate(8); } catch (e) {} },
      toast(msg) { VD.toast && VD.toast(msg); },
    };
    const inst = face.mount(root, ctx) || {};
    try { inst.tick && inst.tick(snapshot(VD.device, Date.now())); } catch (e) { console.error(face.id, e); }
    let active = opts.active !== false, raf = 0, lastTick = 0, dead = false;
    const interval = opts.fps ? 1000 / opts.fps : 0;
    function loop(now) {
      if (dead) return;
      raf = requestAnimationFrame(loop);
      if (!active) return;
      if (interval && now - lastTick < interval) return;
      lastTick = now;
      try { inst.tick && inst.tick(snapshot(VD.device, Date.now())); } catch (e) { console.error(face.id, e); }
    }
    raf = requestAnimationFrame(loop);
    return {
      inst, root,
      setActive(a) { active = a; },
      destroy() { dead = true; cancelAnimationFrame(raf); try { inst.unmount && inst.unmount(); } catch (e) {} stage.innerHTML = ''; },
    };
  };
  VD.stores = {};
})();
