/* ============================================================
   World chanting (v0.9.0) — "the world itself is chanting
   Babaji's breathing." Web parity with Android WorldChanting.

   Environment (temple silhouettes, hills, cave arch, mist,
   light rays, motes) and a procedural Om-like chant swell are
   driven by the same session breath clock (SE.level/dLevel):
   inhale swells, exhale softens, holds freeze (subtle glow
   only), reduced motion is one still scene with a steady chant.

   Audio is licence-safe by construction: WebAudio oscillators
   + a generated noise buffer only. No files, no recordings,
   no voices. Provenance: kriya-breathing-android/
   WORLD-CHANTING-AUDIO-PROVENANCE.md.
   ============================================================ */
'use strict';

const WorldChant = (() => {
  const MAX_GAIN = 0.20;          // gentle ceiling, mirrors Android
  const DUCK = 0.25;              // under voice cues
  const MAX_MOTES_SESSION = 48;   // battery/perf caps
  const MAX_MOTES_HOME = 24;
  const clamp01 = v => Math.max(0, Math.min(1, v));

  /* Pure phase -> environment mapping (mirrors Android
     WorldChanting.params; dLevel is level/second). */
  function envParams(level, dLevel, reduced, holdPulse) {
    const f = clamp01(level || 0);
    if (reduced) {
      return { glow:.42, mistAlpha:.30, mistLift:.35, rayAlpha:.26,
               rayReach:1.05, horizonLift:.35, moteRate:0, moteDrift:0, frozen:true };
    }
    const flow = Math.max(-1, Math.min(1, (dLevel || 0) * 4));
    if (Math.abs(dLevel || 0) <= 0.01) {
      // Hold / pause: frozen world, subtle glow pulse only.
      return { glow: clamp01(.34 + .44*f + .04*clamp01(holdPulse||0)),
               mistAlpha:.26+.14*f, mistLift:.30+.45*f,
               rayAlpha:.24+.30*f, rayReach:1.02+.22*f,
               horizonLift:.30+.45*f, moteRate:0, moteDrift:0, frozen:true };
    }
    if (dLevel > 0) {
      const swell = .35 + .65*f, live = Math.abs(flow);
      return { glow: clamp01(.30+.52*swell+.10*live),
               mistAlpha: clamp01(.24+.20*swell), mistLift: clamp01(.28+.55*f),
               rayAlpha: clamp01(.22+.42*swell+.12*live), rayReach:1+.28*swell,
               horizonLift: clamp01(.28+.52*f),
               moteRate: clamp01(.25+.75*live), moteDrift:-1, frozen:false };
    }
    const soften = 1 - f;
    return { glow: clamp01(.30+.40*f), mistAlpha: clamp01(.26+.16*f),
             mistLift: clamp01(.28+.50*f), rayAlpha: clamp01(.20+.34*f),
             rayReach:1.10+.35*soften, horizonLift: clamp01(.28+.50*f),
             moteRate: clamp01(.20+.65*Math.abs(flow)), moteDrift:1, frozen:false };
  }

  function chantSwell(level, dLevel, reduced) {
    if (reduced) return .45;
    const f = clamp01(level || 0);
    if (Math.abs(dLevel || 0) <= 0.01) return f > .5 ? .80 : .40 + .35*f;
    return dLevel > 0 ? clamp01(.35+.60*f) : clamp01(.30+.45*f);
  }

  function effectiveGain(settings, level, dLevel, ducked, reduced, soundOn) {
    if (!settings.on || settings.muted || soundOn === false) return 0;
    const lvl = clamp01(settings.level);
    return Math.min(MAX_GAIN,
      MAX_GAIN * lvl * (.35 + .65*chantSwell(level, dLevel, reduced)) * (ducked ? DUCK : 1));
  }

  /* Deterministic mote seeds, allocated once. */
  const seeds = [];
  (() => { let s = 20261224;
    const rnd = () => { s = (s * 1103515245 + 12345) % 2147483648; return s / 2147483648; };
    for (let i = 0; i < MAX_MOTES_SESSION; i++) seeds.push([rnd(), rnd(), rnd()]);
  })();

  function drawEnv(ctx, W, H, params, fullness, dark, home) {
    if (!ctx || !W || !H) return;
    ctx.clearRect(0, 0, W, H);
    const cx = W*.5, cy = H*(home ? .42 : .34);
    const sceneA = dark ? 1 : .55;
    const gold = a => `rgba(232,185,62,${(a*sceneA).toFixed(3)})`;
    const pale = a => `rgba(255,233,168,${(a*sceneA).toFixed(3)})`;

    // Temple/cave glow
    const glowR = W*(.52+.30*params.glow);
    let g = ctx.createRadialGradient(cx, cy, 0, cx, cy, glowR);
    g.addColorStop(0, gold(.30*params.glow));
    g.addColorStop(.55, gold(.10*params.glow));
    g.addColorStop(1, 'rgba(232,185,62,0)');
    ctx.fillStyle = g;
    ctx.beginPath(); ctx.arc(cx, cy, glowR, 0, 6.2832); ctx.fill();

    // Light rays
    ctx.lineCap = 'round';
    for (let i = 0; i < 12; i++) {
      const frac = i/11, ang = Math.PI*(.08+.84*frac);
      const len = W*.62*params.rayReach*(.55+.45*Math.sin(Math.PI*frac));
      const inner = W*.16;
      ctx.strokeStyle = pale(params.rayAlpha*.20*(.45+.55*Math.sin(Math.PI*frac)));
      ctx.lineWidth = Math.max(1, W*.012);
      ctx.beginPath();
      ctx.moveTo(cx+Math.cos(ang)*inner, cy-Math.sin(ang)*inner);
      ctx.lineTo(cx+Math.cos(ang)*(inner+len), cy-Math.sin(ang)*(inner+len));
      ctx.stroke();
    }

    // Cave arch
    ctx.strokeStyle = gold(.10*(.5+.5*params.glow));
    ctx.lineWidth = Math.max(1, W*.02);
    ctx.beginPath();
    ctx.ellipse(cx, cy, W*.78, W*.72, 0, Math.PI, 2*Math.PI);
    ctx.stroke();

    // Hills + temple silhouettes (landscape lifts with the breath)
    const horizonY = H*(.96-.10*params.horizonLift);
    const hill = (baseY, amp, phase, color) => {
      ctx.fillStyle = color;
      ctx.beginPath(); ctx.moveTo(0, H);
      for (let x = 0; x <= W; x += W/24) {
        ctx.lineTo(x, baseY - amp*(.5+.5*Math.sin(phase + x/W*Math.PI*2.2)));
      }
      ctx.lineTo(W, H); ctx.closePath(); ctx.fill();
    };
    hill(horizonY+H*.05, H*.07, .6,
      dark ? 'rgba(58,44,24,.75)' : 'rgba(239,223,194,.85)');
    hill(horizonY+H*.10, H*.05, 2.4,
      dark ? 'rgba(36,27,18,.90)' : 'rgba(216,203,187,.90)');
    for (const [fx, sc] of [[.14,1],[.86,.8]]) {
      const tx = W*fx, ty = horizonY+H*.045, tw = W*.055*sc, th = H*.11*sc;
      ctx.fillStyle = dark ? 'rgba(24,17,11,.95)' : 'rgba(143,129,104,.90)';
      ctx.beginPath();
      ctx.moveTo(tx-tw, ty); ctx.lineTo(tx-tw*.72, ty-th*.45);
      ctx.lineTo(tx-tw*.42, ty-th*.72); ctx.lineTo(tx, ty-th);
      ctx.lineTo(tx+tw*.42, ty-th*.72); ctx.lineTo(tx+tw*.72, ty-th*.45);
      ctx.lineTo(tx+tw, ty); ctx.closePath(); ctx.fill();
      ctx.fillStyle = pale(.25+.55*params.glow);
      ctx.beginPath();
      ctx.arc(tx, ty-th*.38, W*.006+W*.004*params.glow, 0, 6.2832); ctx.fill();
    }

    // Mist bands: lift on inhale, settle on exhale, freeze on hold
    for (let i = 0; i < 3; i++) {
      const bandY = H*(.88-.16*params.mistLift-i*.09);
      const bandW = W*(.85-i*.14), bandH = H*.055;
      const driftX = (fullness-.5)*W*.05*(i%2===0 ? 1 : -1);
      g = ctx.createRadialGradient(cx+driftX, bandY, 0, cx+driftX, bandY, bandW*.5);
      const a = params.mistAlpha*(dark ? .16 : .30)*(1-i*.22);
      g.addColorStop(0, `rgba(255,255,255,${a.toFixed(3)})`);
      g.addColorStop(1, 'rgba(255,255,255,0)');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.ellipse(cx+driftX, bandY, bandW*.5, bandH*.5, 0, 0, 6.2832);
      ctx.fill();
    }

    // Motes: nearer the heart when full — position is a function
    // of fullness, so holds freeze them exactly. Capped.
    const cap = home ? MAX_MOTES_HOME : MAX_MOTES_SESSION;
    const count = params.frozen ? 0 : Math.floor(cap * params.moteRate);
    for (let i = 0; i < count; i++) {
      const s = seeds[i];
      const ang = s[0]*6.2832 + params.moteDrift*(fullness-.5)*.35;
      const r = W*(.20+.34*s[1])*(1.12-.38*fullness);
      const mx = cx+Math.cos(ang)*r;
      const my = cy+Math.sin(ang)*r*.82-H*.04*params.mistLift;
      const a = (.18+.42*params.moteRate)*(.5+.5*s[2]);
      ctx.fillStyle = gold(a*.35);
      ctx.beginPath(); ctx.arc(mx, my, Math.max(1,W*.008), 0, 6.2832); ctx.fill();
      ctx.fillStyle = pale(a);
      ctx.beginPath(); ctx.arc(mx, my, Math.max(.6,W*.0032), 0, 6.2832); ctx.fill();
    }
  }

  /* ---------------- runtime state ---------------- */
  let deps = null;             // {store, getLang, reduced, audio, soundOn}
  let settings = { on:true, level:.55, muted:false, haptics:false };
  let graph = null;            // WebAudio nodes
  let duckUntil = 0;
  let prevDir = 'still';       // inhale | hold | exhale | still
  let lastBellAt = 0, lastHapticAt = 0, lastAudioAt = 0;
  let sessionCanvas = null, sessionCtx = null;
  let homeCanvas = null, homeCtx = null, homeRaf = 0;

  function loadSettings() {
    if (!deps) return;
    settings = {
      on: deps.store.get('world-on', true) !== false,
      level: clamp01(deps.store.get('world-level', .55)),
      muted: deps.store.get('world-muted', false) === true,
      haptics: deps.store.get('world-haptics', false) === true
    };
  }
  function saveSettings() {
    if (!deps) return;
    deps.store.set('world-on', settings.on);
    deps.store.set('world-level', settings.level);
    deps.store.set('world-muted', settings.muted);
    deps.store.set('world-haptics', settings.haptics);
  }

  function fitCanvas(cv) {
    if (!cv) return null;
    const r = cv.getBoundingClientRect();
    if (!r.width || !r.height) return null;
    const d = Math.min(1.5, window.devicePixelRatio || 1); // perf cap
    const w = Math.round(r.width*d), h = Math.round(r.height*d);
    if (cv.width !== w || cv.height !== h) { cv.width = w; cv.height = h; }
    const ctx = cv.getContext('2d');
    ctx.setTransform(d, 0, 0, d, 0, 0);
    return { ctx, W: r.width, H: r.height };
  }

  /* Procedural chant graph: partials + chorus + nature bed. */
  function ensureGraph() {
    if (graph || !deps) return graph;
    const ac = deps.audio();
    if (!ac) return null;
    const master = ac.createGain(); master.gain.value = 0;
    master.connect(ac.destination);
    const chantGain = ac.createGain(); chantGain.gain.value = .85;
    chantGain.connect(master);
    const partials = [[1,1],[2,.42],[3,.20],[4,.09]];
    for (const [mult, gain] of partials) {
      for (const detune of [-2.6, 2.6]) { // ~±0.15% chorus at 136.1Hz
        const o = ac.createOscillator(), gn = ac.createGain();
        o.type = 'sine';
        o.frequency.value = 136.1 * mult;
        o.detune.value = detune * mult;
        gn.gain.value = gain * .5 / 1.71;
        o.connect(gn); gn.connect(chantGain); o.start();
      }
    }
    // Nature bed: generated noise -> low-pass, slow swell LFO.
    const len = ac.sampleRate * 2;
    const buffer = ac.createBuffer(1, len, ac.sampleRate);
    const data = buffer.getChannelData(0);
    let s = 987654321;
    for (let i = 0; i < len; i++) {
      s = (s * 1103515245 + 12345) % 2147483648;
      data[i] = (s / 1073741824) - 1;
    }
    const noise = ac.createBufferSource();
    noise.buffer = buffer; noise.loop = true;
    const lp = ac.createBiquadFilter();
    lp.type = 'lowpass'; lp.frequency.value = 420;
    const natureGain = ac.createGain(); natureGain.gain.value = .10;
    const lfo = ac.createOscillator(), lfoGain = ac.createGain();
    lfo.frequency.value = .05; lfoGain.gain.value = .035;
    lfo.connect(lfoGain); lfoGain.connect(natureGain.gain);
    noise.connect(lp); lp.connect(natureGain); natureGain.connect(master);
    noise.start(); lfo.start();
    graph = { ac, master };
    return graph;
  }

  function setMasterGain(value, seconds) {
    const g = ensureGraph();
    if (!g) return;
    const t = g.ac.currentTime;
    g.master.gain.cancelScheduledValues(t);
    g.master.gain.setTargetAtTime(value, t, Math.max(.05, seconds || .4));
  }

  function bell() {
    if (!settings.on || settings.muted || (deps && deps.soundOn() === false)) return;
    const now = performance.now();
    if (now - lastBellAt < 5000) return;
    lastBellAt = now;
    const g = ensureGraph();
    if (!g) return;
    const t0 = g.ac.currentTime;
    const level = .10 * clamp01(settings.level);
    for (const [mult, gain] of [[1,1],[2.76,.32],[5.4,.10]]) {
      const o = g.ac.createOscillator(), gn = g.ac.createGain();
      o.type = 'sine'; o.frequency.value = 660 * mult;
      gn.gain.setValueAtTime(0, t0);
      gn.gain.linearRampToValueAtTime(level * gain / 1.42, t0 + .015);
      gn.gain.exponentialRampToValueAtTime(.0001, t0 + 2.5);
      o.connect(gn); gn.connect(g.ac.destination);
      o.start(t0); o.stop(t0 + 2.6);
    }
  }

  function directionOf(dLevel) {
    if (dLevel > 0.01) return 'inhale';
    if (dLevel < -0.01) return 'exhale';
    return 'hold';
  }

  /* Called every session frame with the one breath clock. */
  function sessionUpdate(level, dLevel, active, paused) {
    if (!sessionCanvas) {
      sessionCanvas = document.querySelector('#world-canvas');
      if (sessionCanvas) sessionCtx = sessionCanvas.getContext('2d');
    }
    const reduced = deps ? deps.reduced : false;
    const holdPulse = .5 - .5*Math.cos(2*Math.PI*(performance.now()/1000)/6);
    if (sessionCanvas && active) {
      const fit = fitCanvas(sessionCanvas);
      if (fit) {
        drawEnv(fit.ctx, fit.W, fit.H,
          envParams(level, paused ? 0 : dLevel, reduced, holdPulse),
          clamp01(level), true, false);
      }
    }
    const now = performance.now();
    if (now - lastAudioAt < 90) return; // throttle automation events
    lastAudioAt = now;
    if (!active || paused) { setMasterGain(0, .25); return; }
    const ducked = now < duckUntil;
    setMasterGain(
      effectiveGain(settings, level, dLevel, ducked, reduced,
        deps ? deps.soundOn() : true), .45);
    // Bell + optional haptic only where the breath turns through a hold.
    const dir = directionOf(dLevel);
    if (dir !== prevDir) {
      const throughHold =
        (dir === 'hold' && (level > .8 || level < .2)) ||
        (prevDir === 'hold' && (dir === 'inhale' || dir === 'exhale'));
      if (throughHold && prevDir !== 'still') bell();
      if (settings.haptics && navigator.vibrate && now - lastHapticAt > 1200) {
        lastHapticAt = now;
        try { navigator.vibrate(18); } catch (e) {}
      }
      prevDir = dir;
    }
  }

  function sessionStart() {
    prevDir = 'still';
    if (settings.on && !settings.muted) ensureGraph(); // on Begin gesture
    paintControls();
  }
  function sessionStop() {
    setMasterGain(0, .2);
    prevDir = 'still';
    if (sessionCanvas && sessionCtx) {
      sessionCtx.clearRect(0, 0, sessionCanvas.width, sessionCanvas.height);
    }
  }
  function duck(ms) { duckUntil = performance.now() + (ms || 1600); }

  /* Breathe-home environment: visual only (no audio without a
     gesture), 12 s idle cycle matching v0.8.2 tempo. Pauses
     itself when home is not the active view or tab is hidden. */
  function homeStart() {
    if (!homeCanvas) {
      homeCanvas = document.querySelector('#world-home-canvas');
      if (homeCanvas) homeCtx = homeCanvas.getContext('2d');
    }
    if (!homeCanvas || homeRaf) return;
    const reduced = deps ? deps.reduced : false;
    const frame = now => {
      homeRaf = 0;
      const home = document.querySelector('#view-home');
      if (!home || !home.classList.contains('active') || document.hidden) return;
      const cycle = 12000, t = now % cycle, inhale = t < 6000;
      const p = inhale ? t/6000 : (t-6000)/6000;
      const eased = p*p*(3-2*p);
      const curve = inhale ? eased : 1-eased;
      const level = .22 + curve*.26;
      const dLevel = (inhale ? 1 : -1) * Math.sin(Math.PI*p) * .05;
      const fit = fitCanvas(homeCanvas);
      if (fit) drawEnv(fit.ctx, fit.W, fit.H,
        envParams(level, dLevel, reduced, 0), level, false, true);
      if (!reduced) homeRaf = requestAnimationFrame(frame);
    };
    homeRaf = requestAnimationFrame(frame);
  }

  /* ---------------- controls (EN/HI, 48px targets) ---------------- */
  const COPY = {
    en: { title:'World chanting', on:'World chanting on', off:'World chanting off',
          level:'World chanting level', mute:'Mute ambience', unmute:'Ambience muted',
          haptics:'Breath haptics',
          note:'The temple, mist and a distant chant breathe with Babaji, beneath the voice.' },
    hi: { title:'संसार का जप', on:'संसार का जप चालू', off:'संसार का जप बंद',
          level:'संसार के जप का स्तर', mute:'परिवेश ध्वनि बंद करें', unmute:'परिवेश ध्वनि बंद है',
          haptics:'साँस कंपन',
          note:'मंदिर, धुंध और दूर का जप बाबाजी के साथ साँस लेते हैं, आवाज़ के नीचे रहते हैं।' }
  };
  function copy() { return COPY[deps && deps.getLang() === 'hi' ? 'hi' : 'en']; }

  function paintControls() {
    const c = copy();
    const toggle = document.querySelector('#world-toggle');
    if (toggle) {
      toggle.textContent = c.title;
      toggle.setAttribute('aria-label', c.title);
    }
    const setBtn = (id, pressed, label) => {
      const el = document.querySelector(id);
      if (!el) return;
      el.setAttribute('aria-pressed', pressed ? 'true' : 'false');
      el.classList.toggle('on', !!pressed);
      const lab = el.querySelector('.world-lab');
      if (lab) lab.textContent = label;
      el.setAttribute('aria-label', label);
    };
    setBtn('#world-on', settings.on, settings.on ? c.on : c.off);
    setBtn('#world-mute', settings.muted, settings.muted ? c.unmute : c.mute);
    setBtn('#world-haptics', settings.haptics, c.haptics);
    const range = document.querySelector('#world-level');
    if (range) {
      range.value = String(Math.round(settings.level * 100));
      range.disabled = !settings.on || settings.muted;
      range.setAttribute('aria-label', c.level);
    }
    const lab = document.querySelector('#world-level-label');
    if (lab) lab.textContent = c.level;
    const note = document.querySelector('#world-note');
    if (note) note.textContent = c.note;
  }

  function wireControls() {
    const toggle = document.querySelector('#world-toggle');
    const panel = document.querySelector('#world-panel');
    if (toggle && panel) {
      toggle.addEventListener('click', () => {
        const open = panel.classList.toggle('hidden') === false;
        toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        paintControls();
      });
    }
    const bind = (id, fn) => {
      const el = document.querySelector(id);
      if (el) el.addEventListener('click', () => { fn(); saveSettings(); paintControls(); });
    };
    bind('#world-on', () => {
      settings.on = !settings.on;
      if (settings.on) ensureGraph(); else setMasterGain(0, .2);
    });
    bind('#world-mute', () => {
      settings.muted = !settings.muted;
      if (settings.muted) setMasterGain(0, .1);
    });
    bind('#world-haptics', () => { settings.haptics = !settings.haptics; });
    const range = document.querySelector('#world-level');
    if (range) {
      range.addEventListener('input', () => {
        settings.level = clamp01(Number(range.value) / 100);
        saveSettings();
      });
    }
    paintControls();
  }

  function init(d) {
    deps = d;
    loadSettings();
    wireControls();
    document.addEventListener('visibilitychange', () => {
      if (document.hidden) setMasterGain(0, .15);
    });
  }

  return { init, sessionStart, sessionStop, sessionUpdate, homeStart,
           duck, paintControls, envParams, chantSwell, effectiveGain,
           MAX_GAIN, MAX_MOTES_SESSION, MAX_MOTES_HOME,
           _settings: () => ({ ...settings }) };
})();

if (typeof window !== 'undefined') window.WorldChant = WorldChant;
if (typeof module !== 'undefined' && module.exports) module.exports = WorldChant;
