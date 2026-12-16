/* VoltDock Atelier — Shared Runtime, Telemetry State & Subtle Web Audio Engine
 * Zero external dependencies. Works identically on file:// and http://localhost.
 */
(function () {
  const AT = (window.ATELIER = {
    faces: [],
    byId: {},
    stores: {},
  });

  AT.register = function (face) {
    AT.faces.push(face);
    AT.byId[face.id] = face;
  };

  AT.pad = (n, l = 2) => String(Math.floor(n)).padStart(l, '0');
  AT.clamp = (v, a, b) => Math.min(b, Math.max(a, v));
  AT.lerp = (a, b, t) => a + (b - a) * t;
  AT.smoothstep = (a, b, x) => {
    const t = AT.clamp((x - a) / (b - a), 0, 1);
    return t * t * (3 - 2 * t);
  };

  AT.WEEK_EN = ['SUN', 'MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT'];
  AT.MONTH_EN = ['JAN', 'FEB', 'MAR', 'APR', 'MAY', 'JUN', 'JUL', 'AUG', 'SEP', 'OCT', 'NOV', 'DEC'];

  // Curated minimal real-world tracks (clean, iconic, zero gimmicks)
  AT.TRACKS = [
    { title: 'Clair de Lune', artist: 'Debussy', bpm: 68, dur: 298, accent: '#7CA8FF', chord: [261.63, 329.63, 392.00, 493.88] },
    { title: 'Merry Christmas', artist: 'Sakamoto', bpm: 86, dur: 282, accent: '#F2B872', chord: [293.66, 349.23, 440.00, 523.25] },
    { title: 'Veridis Quo', artist: 'Daft Punk', bpm: 108, dur: 345, accent: '#A688FF', chord: [220.00, 261.63, 329.63, 392.00] },
    { title: 'Midnight City', artist: 'M83', bpm: 105, dur: 243, accent: '#FF6B4A', chord: [246.94, 311.13, 369.99, 493.88] },
  ];

  AT.state = {
    battery: 0.84,       // 0..1
    charging: true,
    watts: 33.0,         // 5..120 W
    use24h: true,
    showSeconds: true,
    nightRed: false,
    tiltX: 0,            // -1..1
    tiltY: 0,            // -1..1
    dayOverride: -1,     // -1 = real clock hour, 0..24 = scrubbed time-of-day for sun/corona preview
    musicPlaying: true,
    trackIndex: 0,
    trackPos: 64.0,      // seconds into current track
    soundEnabled: false, // real Web Audio ambient synth (opt-in so never startles user)
  };

  // ---- Subtle Web Audio Ambient Synth (opt-in, syncs with playing track) ----
  let audioCtx = null;
  let masterGain = null;
  let nextBeatTime = 0;
  let stepCount = 0;

  function ensureAudio() {
    if (audioCtx) return audioCtx;
    const AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return null;
    audioCtx = new AC();
    masterGain = audioCtx.createGain();
    masterGain.gain.value = 0.0;
    masterGain.connect(audioCtx.destination);
    return audioCtx;
  }

  function triggerAmbientNote(ctx, freq, time, dur, vol) {
    const osc = ctx.createOscillator();
    const osc2 = ctx.createOscillator();
    const g = ctx.createGain();
    const flt = ctx.createBiquadFilter();
    osc.type = 'sine';
    osc2.type = 'triangle';
    osc.frequency.setValueAtTime(freq, time);
    osc2.frequency.setValueAtTime(freq * 2.0, time);
    flt.type = 'lowpass';
    flt.frequency.setValueAtTime(950, time);
    flt.frequency.exponentialRampToValueAtTime(260, time + dur);
    g.gain.setValueAtTime(0.0001, time);
    g.gain.exponentialRampToValueAtTime(vol, time + 0.04);
    g.gain.exponentialRampToValueAtTime(0.0001, time + dur);
    osc.connect(flt);
    osc2.connect(flt);
    flt.connect(g);
    g.connect(masterGain);
    osc.start(time);
    osc2.start(time);
    osc.stop(time + dur + 0.05);
    osc2.stop(time + dur + 0.05);
  }

  AT.setSound = function (on) {
    AT.state.soundEnabled = !!on;
    const ctx = ensureAudio();
    if (!ctx) return;
    if (on && ctx.state === 'suspended') ctx.resume();
    if (masterGain) {
      const now = ctx.currentTime;
      masterGain.gain.cancelScheduledValues(now);
      masterGain.gain.setTargetAtTime(on ? 0.16 : 0.0, now, 0.08);
    }
    nextBeatTime = ctx.currentTime + 0.05;
  };

  AT.togglePlay = function () {
    AT.state.musicPlaying = !AT.state.musicPlaying;
    AT.emit();
  };

  AT.nextTrack = function (dir = 1) {
    const n = AT.TRACKS.length;
    AT.state.trackIndex = (AT.state.trackIndex + dir + n) % n;
    AT.state.trackPos = 0;
    AT.state.musicPlaying = true;
    AT.emit();
  };

  const listeners = new Set();
  AT.onState = (fn) => { listeners.add(fn); return () => listeners.delete(fn); };
  AT.emit = () => listeners.forEach((fn) => fn(AT.state));

  // ---- Smooth procedural FFT / beat envelope (always smooth, synced to track BPM) ----
  const bands = new Float32Array(16);
  let smoothEnergy = 0;
  let smoothBass = 0;
  let lastWall = performance.now();

  function updateAudioFrame(nowMs) {
    const dt = Math.min(0.05, Math.max(0.001, (nowMs - lastWall) / 1000));
    lastWall = nowMs;
    const st = AT.state;
    const tr = AT.TRACKS[st.trackIndex];

    if (st.musicPlaying) {
      st.trackPos += dt;
      if (st.trackPos >= tr.dur) {
        st.trackIndex = (st.trackIndex + 1) % AT.TRACKS.length;
        st.trackPos = 0;
        AT.emit();
      }
      // Schedule gentle real audio notes if user enabled sound
      if (st.soundEnabled && audioCtx && audioCtx.state === 'running') {
        const beatSec = 60 / tr.bpm / 2;
        while (nextBeatTime < audioCtx.currentTime + 0.15) {
          const chord = tr.chord;
          const idx = (stepCount * 3 + Math.floor(stepCount / 4)) % chord.length;
          const oct = (stepCount % 8 === 0) ? 0.5 : (stepCount % 5 === 0 ? 2.0 : 1.0);
          triggerAmbientNote(audioCtx, chord[idx] * oct, nextBeatTime, beatSec * 3.2, oct === 0.5 ? 0.34 : 0.18);
          nextBeatTime += beatSec;
          stepCount++;
        }
      }
    }

    const t = st.trackPos;
    const bpmFreq = tr.bpm / 60;
    const beatPhase = (t * bpmFreq) % 1;
    const kick = st.musicPlaying ? Math.pow(Math.max(0, 1 - beatPhase * 2.4), 2.6) : 0;
    const subPulse = st.musicPlaying ? (0.5 + 0.5 * Math.sin(t * bpmFreq * Math.PI)) * 0.45 : 0;
    const targetBass = st.musicPlaying ? AT.clamp(kick * 0.85 + subPulse * 0.45, 0, 1) : 0;
    smoothBass = AT.lerp(smoothBass, targetBass, 1 - Math.exp(-dt * 14));

    let sum = 0;
    for (let i = 0; i < 16; i++) {
      let target = 0;
      if (st.musicPlaying) {
        const k = i / 15;
        const w1 = Math.sin(t * (2.1 + i * 0.67) + i * 1.13 + st.trackIndex * 2.1);
        const w2 = Math.cos(t * (3.7 + i * 0.41) - i * 0.77);
        const w3 = Math.sin(t * bpmFreq * Math.PI * (i < 4 ? 2 : 1) - i * 0.35);
        const harmonic = 0.42 + 0.32 * w1 + 0.16 * w2 + 0.25 * w3;
        const lowBoost = (1 - k) * kick * 0.55;
        const midShape = Math.sin(k * Math.PI * 0.85 + 0.25);
        target = AT.clamp((harmonic * midShape + lowBoost) * 0.88, 0.04, 1.0);
      }
      bands[i] = AT.lerp(bands[i], target, 1 - Math.exp(-dt * (target > bands[i] ? 18 : 7)));
      sum += bands[i];
    }
    const avg = sum / 16;
    smoothEnergy = AT.lerp(smoothEnergy, avg, 1 - Math.exp(-dt * 10));
    return dt;
  }

  AT.snapshot = function (nowMs) {
    const dt = updateAudioFrame(nowMs);
    const d = new Date();
    const st = AT.state;
    const ms = d.getMilliseconds();
    const sec = d.getSeconds() + ms / 1000;
    const min = d.getMinutes() + sec / 60;
    let h24 = d.getHours();
    let dayHour = h24 + min / 60;
    if (st.dayOverride >= 0) {
      dayHour = st.dayOverride % 24;
      h24 = Math.floor(dayHour);
    }
    const h12 = h24 % 12 || 12;
    const dispH = st.use24h ? h24 : h12;
    const track = AT.TRACKS[st.trackIndex];
    return {
      t: nowMs / 1000,
      dt,
      h24,
      h12,
      dispH,
      hh: AT.pad(dispH),
      mm: AT.pad(d.getMinutes()),
      ss: AT.pad(d.getSeconds()),
      m: d.getMinutes(),
      s: d.getSeconds(),
      secF: sec,
      minF: min,
      hrF: (h24 % 12) + min / 60,
      dayHour,
      dayFrac: dayHour / 24,
      isAm: h24 < 12,
      day: d.getDate(),
      month: d.getMonth() + 1,
      weekEn: AT.WEEK_EN[d.getDay()],
      monthEn: AT.MONTH_EN[d.getMonth()],
      bat: st.battery,
      batPct: Math.round(st.battery * 100),
      charging: st.charging,
      watts: st.charging ? st.watts : 0,
      use24h: st.use24h,
      showSeconds: st.showSeconds,
      nightRed: st.nightRed,
      tiltX: st.tiltX,
      tiltY: st.tiltY,
      music: st.musicPlaying,
      track,
      trackPos: st.trackPos,
      trackFrac: AT.clamp(st.trackPos / track.dur, 0, 1),
      bands,
      energy: smoothEnergy,
      bass: smoothBass,
    };
  };

  // ---- WebGL2 Helper ----
  AT.createGLProgram = function (gl, vertSrc, fragSrc) {
    function compile(type, src) {
      const sh = gl.createShader(type);
      gl.shaderSource(sh, src);
      gl.compileShader(sh);
      if (!gl.getShaderParameter(sh, gl.COMPILE_STATUS)) {
        const log = gl.getShaderInfoLog(sh);
        gl.deleteShader(sh);
        throw new Error('Shader compile error: ' + log);
      }
      return sh;
    }
    const vs = compile(gl.VERTEX_SHADER, vertSrc);
    const fs = compile(gl.FRAGMENT_SHADER, fragSrc);
    const prog = gl.createProgram();
    gl.attachShader(prog, vs);
    gl.attachShader(prog, fs);
    gl.linkProgram(prog);
    if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) {
      throw new Error('Program link error: ' + gl.getProgramInfoLog(prog));
    }
    gl.deleteShader(vs);
    gl.deleteShader(fs);
    return prog;
  };

  AT.FULLSCREEN_VERT = `#version 300 es
  in vec2 aPos;
  out vec2 vUv;
  void main() {
    vUv = aPos * 0.5 + 0.5;
    gl_Position = vec4(aPos, 0.0, 1.0);
  }`;

  AT.createQuadVAO = function (gl, prog) {
    const vao = gl.createVertexArray();
    gl.bindVertexArray(vao);
    const buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, -1, 1, 1, -1, 1, 1]), gl.STATIC_DRAW);
    const loc = gl.getAttribLocation(prog, 'aPos');
    gl.enableVertexAttribArray(loc);
    gl.vertexAttribPointer(loc, 2, gl.FLOAT, false, 0, 0);
    gl.bindVertexArray(null);
    return { vao, buf };
  };

  // ---- Clean SVG Icons for minimal tactile music controls ----
  AT.ICONS = {
    prev: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M6 6h2v12H6V6zm3.5 6l8.5 6V6l-8.5 6z"/></svg>',
    next: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M16 6h2v12h-2V6zM6 18l8.5-6L6 6v12z"/></svg>',
    play: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M8 5.14v13.72L19 12 8 5.14z"/></svg>',
    pause: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M6.5 5h3.8v14H6.5V5zm7.2 0h3.8v14h-3.8V5z"/></svg>',
    bolt: '<svg viewBox="0 0 16 16" fill="currentColor"><path d="M9.4 1.2L3.2 9.1h4.1l-.7 5.7 6.2-7.9H8.7l.7-5.7z"/></svg>',
  };

  // ---- Mount manager ----
  AT.mount = function (face, stage, opts) {
    opts = opts || {};
    stage.innerHTML = '';
    const root = document.createElement('div');
    root.className = 'at-face at-' + face.id;
    stage.appendChild(root);

    const store = (AT.stores[face.id] = AT.stores[face.id] || {});
    const ctx = {
      root,
      stage,
      store,
      interactive: !!opts.interactive,
      dpr: Math.min(window.devicePixelRatio || 1, opts.maxDpr || 2),
      pointer: { x: 0.5, y: 0.5, down: false, active: false },
    };

    if (ctx.interactive) {
      const updatePtr = (e) => {
        const r = root.getBoundingClientRect();
        if (r.width > 0 && r.height > 0) {
          ctx.pointer.x = AT.clamp((e.clientX - r.left) / r.width, 0, 1);
          ctx.pointer.y = AT.clamp((e.clientY - r.top) / r.height, 0, 1);
          ctx.pointer.active = true;
        }
      };
      root.addEventListener('pointermove', updatePtr);
      root.addEventListener('pointerdown', (e) => { ctx.pointer.down = true; updatePtr(e); });
      window.addEventListener('pointerup', () => { ctx.pointer.down = false; });
      root.addEventListener('pointerleave', () => { ctx.pointer.active = false; });
    }

    const inst = face.mount(root, ctx) || {};
    let active = opts.active !== false;
    let dead = false;
    let raf = 0;
    let lastDraw = 0;
    const minInterval = opts.fps ? 1000 / opts.fps : 0;

    function loop(now) {
      if (dead) return;
      raf = requestAnimationFrame(loop);
      if (!active) return;
      if (minInterval && now - lastDraw < minInterval) return;
      lastDraw = now;
      try {
        const snap = AT.snapshot(now);
        inst.tick && inst.tick(snap);
      } catch (err) {
        console.error('Face tick error:', face.id, err);
      }
    }

    // Immediate first frame
    try { inst.tick && inst.tick(AT.snapshot(performance.now())); } catch (e) { console.error(face.id, e); }
    raf = requestAnimationFrame(loop);

    return {
      setActive(v) { active = v; },
      destroy() {
        dead = true;
        cancelAnimationFrame(raf);
        try { inst.unmount && inst.unmount(); } catch (e) {}
        stage.innerHTML = '';
      },
    };
  };
})();
