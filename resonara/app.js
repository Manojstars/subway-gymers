"use strict";
/* Resonara v2 — clean-room frequency studio. All audio is synthesised live
   with WebAudio; there are no audio files, no accounts and no paywall.

   Audio graph invariant (architecture.md, from v1 fix c650c80):
   every ambience layer owns exactly ONE GainNode (its "layer gain").
   Every source in the layer — noise buffer source (via its filter), drone
   oscillator, choir oscillators and scheduled event oscillators — connects
   INTO the layer gain. Only the layer gain connects to the ambience master
   bus. Nothing in a layer connects to the master bus or destination directly. */

const $ = (s) => document.querySelector(s);
const $$ = (s) => [...document.querySelectorAll(s)];
const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

/* ---------- Content tables (ported from our own v1 build) ---------- */
const FREQUENCIES = [
  { hz: 136.1, name: "OM", desc: "Deep grounding tone" },
  { hz: 174, name: "Foundation", desc: "Safety and ease" },
  { hz: 285, name: "Restoration", desc: "Repair and renewal" },
  { hz: 369, name: "Tesla", desc: "Pattern and spark" },
  { hz: 396, name: "Liberation", desc: "Letting go of fear and guilt" },
  { hz: 417, name: "Change", desc: "Clearing old patterns" },
  { hz: 432, name: "Natural Tuning", desc: "Soft, natural pitch" },
  { hz: 528, name: "Transformation", desc: "The miracle tone" },
  { hz: 639, name: "Connection", desc: "Heart and relationships" },
  { hz: 741, name: "Expression", desc: "Voice and clarity" },
  { hz: 852, name: "Intuition", desc: "Inner seeing" },
  { hz: 963, name: "Oneness", desc: "Crown and unity" },
  { hz: 111, name: "Angel 111", desc: "Angel number 111 — new beginnings" },
  { hz: 222, name: "Angel 222", desc: "Angel number 222 — balance" },
  { hz: 333, name: "Angel 333", desc: "Angel number 333 — support" },
  { hz: 444, name: "Angel 444", desc: "Angel number 444 — protection" },
  { hz: 555, name: "Angel 555", desc: "Angel number 555 — change" },
  { hz: 777, name: "Angel 777", desc: "Angel number 777 — luck" },
  { hz: 888, name: "Angel 888", desc: "Angel number 888 — abundance" },
  { hz: 999, name: "Angel 999", desc: "Angel number 999 — completion" },
  { hz: 1111, name: "Angel 1111", desc: "Angel number 1111 — portal" },
  { hz: 1212, name: "Angel 1212", desc: "Angel number 1212 — alignment" },
];
const FILTERS = {
  "All": null,
  "Sleep": [136.1, 174, 285, 396, 432],
  "Focus": [417, 528, 741, 852, 963],
  "Anxiety": [174, 396, 432, 528, 639],
  "Chakra": [396, 417, 528, 639, 741, 852, 963],
  "Manifestation": [369, 528, 777, 888, 1111, 1212],
  "Solfeggio": [174, 285, 396, 417, 528, 639, 741, 852, 963],
  "Angel numbers": [111, 222, 333, 444, 555, 777, 888, 999, 1111, 1212],
};
const CHAKRAS = [
  { hz: 396, en: "Root", sa: "Muladhara", token: "--chakra-root" },
  { hz: 417, en: "Sacral", sa: "Svadhisthana", token: "--chakra-sacral" },
  { hz: 528, en: "Solar Plexus", sa: "Manipura", token: "--chakra-solar" },
  { hz: 639, en: "Heart", sa: "Anahata", token: "--chakra-heart" },
  { hz: 741, en: "Throat", sa: "Vishuddha", token: "--chakra-throat" },
  { hz: 852, en: "Third Eye", sa: "Ajna", token: "--chakra-thirdeye" },
  { hz: 963, en: "Crown", sa: "Sahasrara", token: "--chakra-crown" },
];
const FEELINGS = [
  { label: "I can't switch off", hz: 174, mins: 20, result: "Deep Rest" },
  { label: "I'm worried", hz: 396, mins: 10, result: "Release" },
  { label: "I want to feel loved", hz: 528, mins: 10, result: "Warmth" },
  { label: "I miss someone", hz: 639, mins: 10, result: "Connection" },
  { label: "I want more", hz: 888, mins: 10, result: "Abundance" },
  { label: "I need to focus", hz: 963, mins: 10, result: "Focus" },
];
const TONES = ["Sine Tone", "Crystal Bowl", "Tibetan Bowl", "Ambient Drone", "Shamanic Drum", "Harmonic Chimes"];
const SHAPINGS = ["Soft", "Warm", "Bright", "Pure"];
/* Ambience recipes: filter type/freq/Q, LFO rate/depth, event flags */
const AMBIENCES = [
  { name: "Rain", type: "lowpass", freq: 1400, q: .5, lfo: .3, depth: 200 },
  { name: "Ocean", type: "lowpass", freq: 480, q: .7, lfo: .08, depth: 220 },
  { name: "Forest", type: "bandpass", freq: 700, q: .4, lfo: .15, depth: 150 },
  { name: "Stream", type: "bandpass", freq: 950, q: 1.2, lfo: .6, depth: 300 },
  { name: "Waterfall", type: "lowpass", freq: 2800, q: .3, lfo: .2, depth: 300 },
  { name: "Dawn chorus", type: "highpass", freq: 900, q: .5, lfo: .9, depth: 400, chirp: true },
  { name: "Night pond", type: "lowpass", freq: 600, q: 1, lfo: .25, depth: 120 },
  { name: "Summer night", type: "bandpass", freq: 1200, q: 2, lfo: 1.4, depth: 300 },
  { name: "Rainforest", type: "bandpass", freq: 850, q: .6, lfo: .4, depth: 250 },
  { name: "Thunderstorm", type: "lowpass", freq: 320, q: .4, lfo: .05, depth: 120, brown: true, rumble: true },
  { name: "Wind", type: "bandpass", freq: 420, q: 1.5, lfo: .11, depth: 260 },
  { name: "Fireplace", type: "lowpass", freq: 900, q: .4, lfo: .2, depth: 80, crackle: true },
  { name: "Cave drips", type: "lowpass", freq: 500, q: .5, lfo: .1, depth: 60, drips: true },
  { name: "Cosmic", type: "lowpass", freq: 240, q: .6, lfo: .07, depth: 60, drone: 55 },
  { name: "Angelic choir", type: "lowpass", freq: 1100, q: .4, lfo: .13, depth: 100, choir: true },
  { name: "White noise", type: "lowpass", freq: 12000, q: .2, lfo: 0, depth: 0, white: true },
  { name: "Pink noise", type: "lowpass", freq: 4000, q: .2, lfo: 0, depth: 0, pink: true },
  { name: "Brown noise", type: "lowpass", freq: 900, q: .2, lfo: 0, depth: 0, brown: true },
];
const BREATHING = {
  "Box 4-4-4-4": [["Breathe in", 4], ["Hold", 4], ["Breathe out", 4], ["Hold", 4]],
  "4-7-8": [["Breathe in", 4], ["Hold", 7], ["Breathe out", 8]],
  "Long exhale 4-6": [["Breathe in", 4], ["Breathe out", 6]],
  "Heart coherence 5-5": [["Breathe in", 5], ["Breathe out", 5]],
  "Alternate nostril": [["In — left", 4], ["Hold", 4], ["Out — right", 4], ["In — right", 4], ["Hold", 4], ["Out — left", 4]],
  "Humming bee": [["Breathe in", 4], ["Hum out", 6]],
};
const JOURNEYS = [
  { id: "kundalini", name: "Kundalini Rising", desc: "396→963", mins: 60, steps: [396, 417, 528, 639, 741, 852, 963] },
  { id: "sleep-chakras", name: "7 Chakras While You Sleep", desc: "396→963 · 7 steps, 1h each chakra", mins: 420, steps: [396, 417, 528, 639, 741, 852, 963] },
  { id: "god", name: "Frequency of God", desc: "963", mins: 180, steps: [963, 963, 963] },
  { id: "kundalini-sleep", name: "Kundalini Rising for Sleep", desc: "396→963, slowed for sleep", mins: 240, steps: [396, 417, 528, 639, 741, 852, 963] },
  { id: "nervous-reset", name: "Nervous System Reset", desc: "174→528", mins: 60, steps: [174, 285, 396, 432, 528] },
  { id: "regeneration", name: "Whole Body Regeneration", desc: "285→528", mins: 120, steps: [285, 396, 417, 528] },
  { id: "portal-1111", name: "11:11 Portal", desc: "1111", mins: 71, steps: [1111, 1111] },
  { id: "ancestral", name: "Ancestral Healing", desc: "396→417", mins: 60, steps: [396, 417, 396, 417] },
  { id: "morning", name: "Good Morning", desc: "528", mins: 60, steps: [528, 528] },
  { id: "abundance-888", name: "888 Abundance", desc: "888", mins: 60, steps: [888, 888] },
  { id: "let-go-year", name: "Let Go of the Year", desc: "396→528 · this month", mins: 30, steps: [396, 432, 528] },
];
const PRESETS = [
  { name: "Deep Sleep", tone: "Tibetan Bowl", hz: 174, pulse: 2, amb: { "Brown noise": 60, "Rain": 45 } },
  { name: "Calm Waters", tone: "Crystal Bowl", hz: 528, pulse: 0, amb: { "Ocean": 60 } },
  { name: "Morning Focus", tone: "Sine Tone", hz: 741, pulse: 14, amb: { "Pink noise": 30, "Forest": 45 } },
  { name: "Heart Drone", tone: "Ambient Drone", hz: 639, pulse: 0, amb: { "Forest": 50 } },
];
const SESSION_OPTIONS = [0, 10, 20, 30, 45, 60, 90];
const SLEEP_OPTIONS = [0, 1, 2, 4, 8];

/* ---------- State ---------- */
const state = {
  hz: 528, tone: "Sine Tone", shaping: "Warm", pulse: 0, filter: "All",
  sessionMins: 0, sleepHours: 0, breath: "Box 4-4-4-4", breathOn: false, sweep: false,
  intention: "",
  playing: false, paused: false,
  endsAt: null, journey: null, journeyStep: -1, journeyStartedAt: null, journeyEndsAt: null,
  amb: {},        // name -> volume 0..100, only for layers that are ON
  layerVol: {},   // name -> last slider volume, remembered while off
};
AMBIENCES.forEach((a) => { state.layerVol[a.name] = 55; });

/* ---------- Storage (all access guarded; failure must never break playback) ---------- */
const LS_PRESETS = "resonara-presets-v2";
const LS_DAYS = "resonara-days-v2";
const LS_THEME = "resonara-theme";
let storageOK = true;
try {
  localStorage.setItem("__resonara_probe__", "1");
  localStorage.removeItem("__resonara_probe__");
} catch (e) { storageOK = false; }
function lsGet(key) {
  if (!storageOK) return null;
  try { return localStorage.getItem(key); } catch (e) { storageOK = false; return null; }
}
function lsSet(key, value) {
  if (!storageOK) return false;
  try { localStorage.setItem(key, value); return true; } catch (e) { storageOK = false; return false; }
}

/* One-time migration from v1 (the previous live build at this same URL):
   v1 kept presets under "resonara-presets-v1" and streak days under
   "resonara-days". If a v2 key is missing or an empty list and the v1 key
   holds data, copy it across so the swap-in loses nothing. The v1 keys are
   left untouched. Best-effort: any failure here must never break startup. */
(function migrateV1() {
  if (!storageOK) return;
  const pairs = [["resonara-presets-v1", LS_PRESETS], ["resonara-days", LS_DAYS]];
  for (const [oldKey, newKey] of pairs) {
    try {
      const cur = lsGet(newKey);
      let curEmpty = true;
      if (cur != null) {
        const parsed = JSON.parse(cur);
        curEmpty = !Array.isArray(parsed) || parsed.length === 0;
      }
      if (!curEmpty) continue;
      const old = lsGet(oldKey);
      if (old == null) continue;
      const oldParsed = JSON.parse(old);
      if (Array.isArray(oldParsed) && oldParsed.length) lsSet(newKey, old);
    } catch (e) { /* ignore: loaders validate whatever they read */ }
  }
})();

/* Validate a preset-shaped object coming from storage or a share hash.
   Unknown tone/ambience names are dropped; numbers are clamped. */
function cleanAmb(amb) {
  const out = {};
  if (amb && typeof amb === "object") {
    for (const [name, vol] of Object.entries(amb)) {
      if (AMBIENCES.some((a) => a.name === name)) {
        const v = Number(vol);
        if (Number.isFinite(v)) out[name] = clamp(Math.round(v), 0, 100);
      }
    }
  }
  return out;
}
function cleanPreset(p, fallbackName) {
  if (!p || typeof p !== "object") return null;
  const name = String(p.name != null ? p.name : fallbackName || "My mix").trim().slice(0, 60) || "My mix";
  return {
    name,
    tone: TONES.includes(p.tone) ? p.tone : "Sine Tone",
    hz: Number.isFinite(Number(p.hz)) ? clamp(Number(p.hz), 20, 9999) : 528,
    pulse: Number.isFinite(Number(p.pulse)) ? clamp(Number(p.pulse), 0, 40) : 0,
    amb: cleanAmb(p.amb),
  };
}
function loadMyPresets() {
  try {
    const raw = JSON.parse(lsGet(LS_PRESETS) || "[]");
    if (!Array.isArray(raw)) return [];
    return raw.map((p) => cleanPreset(p)).filter(Boolean);
  } catch (e) { return []; }
}
function saveMyPresets(list) { return lsSet(LS_PRESETS, JSON.stringify(list)); }

/* ---------- Audio: context and buses ---------- */
const AudioCtor = window.AudioContext || window.webkitAudioContext;
let ctx = null, master = null, toneBus = null, ambMaster = null;
function ensureCtx() {
  if (!AudioCtor) return false;
  if (ctx) { if (ctx.state === "suspended" && !state.paused) ctx.resume(); return true; }
  ctx = new AudioCtor();
  master = ctx.createGain(); master.gain.value = .9; master.connect(ctx.destination);
  toneBus = ctx.createGain(); toneBus.gain.value = $("#toneVol").value / 100; toneBus.connect(master);
  ambMaster = ctx.createGain(); ambMaster.gain.value = $("#ambVol").value / 100; ambMaster.connect(master);
  return true;
}

/* ---------- Audio: tone engine ---------- */
let toneNodes = [];   // every node of the current tone graph, for teardown
let toneOscs = [];    // { osc, ratio } continuous oscillators, for the sweep
let drumTimer = null, chimeTimer = null;
function shapingFilter() {
  const f = ctx.createBiquadFilter(); f.type = "lowpass";
  f.frequency.value = { Soft: 750, Warm: 1600, Bright: 5200, Pure: 18000 }[state.shaping] || 1600;
  f.Q.value = .4; return f;
}
function stopToneNodes() {
  toneNodes.forEach((n) => { try { n.stop && n.stop(); } catch (e) {} try { n.disconnect(); } catch (e) {} });
  toneNodes = []; toneOscs = [];
  clearInterval(drumTimer); clearInterval(chimeTimer); drumTimer = chimeTimer = null;
}
function buildTone() {
  if (!ctx) return;
  stopToneNodes();
  const out = ctx.createGain(); out.gain.value = 1;
  const filt = shapingFilter();
  out.connect(filt); filt.connect(toneBus);
  toneNodes.push(out, filt);
  const addOsc = (type, freq, gain, pan, ratio) => {
    const o = ctx.createOscillator(), g = ctx.createGain();
    o.type = type; o.frequency.value = freq; g.gain.value = gain;
    o.connect(g);
    if (pan && ctx.createStereoPanner) {
      const p = ctx.createStereoPanner(); p.pan.value = pan;
      g.connect(p); p.connect(out); toneNodes.push(p);
    } else g.connect(out);
    o.start(); toneNodes.push(o, g);
    if (ratio) toneOscs.push({ osc: o, ratio });
    return o;
  };
  const hz = state.hz;
  if (state.tone === "Sine Tone") {
    addOsc("sine", hz, .6, state.pulse > 0 ? -0.6 : 0, 1);
    if (state.pulse > 0) addOsc("sine", hz + state.pulse, .6, 0.6, null); // right ear: hz + pulse
  } else if (state.tone === "Crystal Bowl") {
    addOsc("sine", hz, .5, 0, 1); addOsc("sine", hz * 2.76, .14, 0, 2.76); addOsc("sine", hz * 5.4, .05, 0, 5.4);
    const lfo = ctx.createOscillator(), lg = ctx.createGain();
    lfo.frequency.value = .18; lg.gain.value = .08;
    lfo.connect(lg); lg.connect(out.gain); lfo.start(); toneNodes.push(lfo, lg);
  } else if (state.tone === "Tibetan Bowl") {
    addOsc("sine", hz, .55, 0, 1); addOsc("sine", hz * 2, .18, 0, 2); addOsc("sine", hz * 2.99, .09, 0, 2.99); addOsc("sine", hz * .5, .12, 0, .5);
  } else if (state.tone === "Ambient Drone") {
    addOsc("sawtooth", hz, .07, 0, 1); addOsc("sawtooth", hz * 1.005, .07, 0, 1.005);
    addOsc("triangle", hz / 2, .22, 0, .5); addOsc("sine", hz * 1.5, .1, 0, 1.5);
  } else if (state.tone === "Shamanic Drum") {
    addOsc("sine", hz, .18, 0, 1);
    const hit = () => {
      if (!ctx) return;
      const o = ctx.createOscillator(), g = ctx.createGain(); o.type = "sine";
      o.frequency.setValueAtTime(150, ctx.currentTime);
      o.frequency.exponentialRampToValueAtTime(48, ctx.currentTime + .22);
      g.gain.setValueAtTime(.7, ctx.currentTime);
      g.gain.exponentialRampToValueAtTime(.001, ctx.currentTime + .3);
      o.connect(g); g.connect(out); o.start(); o.stop(ctx.currentTime + .32);
    };
    hit(); drumTimer = setInterval(hit, 857); /* ~70 bpm */
  } else if (state.tone === "Harmonic Chimes") {
    addOsc("sine", hz, .22, 0, 1);
    const scale = [1, 1.125, 1.25, 1.5, 2];
    const chime = () => {
      if (!ctx) return;
      const o = ctx.createOscillator(), g = ctx.createGain(); o.type = "sine";
      o.frequency.value = state.hz * scale[Math.floor(Math.random() * scale.length)];
      g.gain.setValueAtTime(.0001, ctx.currentTime);
      g.gain.exponentialRampToValueAtTime(.28, ctx.currentTime + .02);
      g.gain.exponentialRampToValueAtTime(.0001, ctx.currentTime + 2.4);
      o.connect(g); g.connect(out); o.start(); o.stop(ctx.currentTime + 2.5);
    };
    chime(); chimeTimer = setInterval(chime, 2600);
  }
  /* Binaural pulse for the non-sine tones: one offset tone, right channel. */
  if (state.pulse > 0 && state.tone !== "Sine Tone") {
    addOsc("sine", hz + state.pulse, .18, 1, null);
  }
}

/* ---------- Audio: ambience layers (the layer-gain invariant lives here) ---------- */
const buffers = {};
function noiseBuffer(kind) {
  if (buffers[kind]) return buffers[kind];
  const len = ctx.sampleRate * 3, buf = ctx.createBuffer(1, len, ctx.sampleRate), d = buf.getChannelData(0);
  let last = 0, b0 = 0, b1 = 0, b2 = 0;
  for (let i = 0; i < len; i++) {
    const w = Math.random() * 2 - 1;
    if (kind === "brown") { last = (last + .02 * w) / 1.02; d[i] = last * 3.2; }
    else if (kind === "pink") { b0 = .997 * b0 + .029 * w; b1 = .985 * b1 + .032 * w; b2 = .95 * b2 + .048 * w; d[i] = (b0 + b1 + b2 + w * .05) * .6; }
    else d[i] = w;
  }
  buffers[kind] = buf; return buf;
}
const ambNodes = {}; // name -> { nodes, gain (the layer gain), timers }
function setLayerVolume(name, vol) {
  state.layerVol[name] = vol;
  if (state.amb[name] != null) state.amb[name] = vol;
  const layer = ambNodes[name];
  if (layer && ctx) layer.gain.gain.setTargetAtTime((vol / 100) * .5, ctx.currentTime, .05);
}
function setAmbience(def, on, vol) {
  const name = def.name;
  const existing = ambNodes[name];
  if (!on) {
    if (existing) {
      existing.timers.forEach(clearInterval);
      existing.nodes.forEach((n) => { try { n.stop && n.stop(); } catch (e) {} try { n.disconnect(); } catch (e) {} });
      delete ambNodes[name];
    }
    delete state.amb[name];
    return;
  }
  if (!ensureCtx()) return;
  if (vol == null) vol = state.layerVol[name] != null ? state.layerVol[name] : 55;
  if (existing) { setLayerVolume(name, vol); return; }

  /* Build the layer. `layerGain` is the ONLY node that leaves the layer. */
  const layerGain = ctx.createGain();
  layerGain.gain.value = (vol / 100) * .5;
  layerGain.connect(ambMaster);
  const nodes = [layerGain], timers = [];

  const kind = def.brown ? "brown" : def.pink ? "pink" : "white";
  const src = ctx.createBufferSource(); src.buffer = noiseBuffer(kind); src.loop = true;
  const filt = ctx.createBiquadFilter(); filt.type = def.type; filt.frequency.value = def.freq; filt.Q.value = def.q;
  src.connect(filt); filt.connect(layerGain); src.start();
  nodes.push(src, filt);

  if (def.lfo) {
    const lfo = ctx.createOscillator(), lg = ctx.createGain();
    lfo.frequency.value = def.lfo; lg.gain.value = def.depth;
    lfo.connect(lg); lg.connect(filt.frequency); lfo.start();
    nodes.push(lfo, lg);
  }
  if (def.drone) {
    const o = ctx.createOscillator(), og = ctx.createGain();
    o.type = "sine"; o.frequency.value = def.drone; og.gain.value = .3;
    o.connect(og); og.connect(layerGain); o.start();
    nodes.push(o, og);
  }
  if (def.choir) {
    [261.6, 329.6, 392].forEach((fr) => {
      const o = ctx.createOscillator(), og = ctx.createGain();
      o.type = "sine"; o.frequency.value = fr; og.gain.value = .12;
      o.connect(og); og.connect(layerGain); o.start();
      nodes.push(o, og);
    });
  }
  if (def.chirp || def.crackle || def.drips || def.rumble) {
    const every = def.drips ? 2100 : def.rumble ? 7000 : def.crackle ? 420 : 1600;
    timers.push(setInterval(() => {
      if (!ctx || !ambNodes[name]) return;
      const o = ctx.createOscillator(), og = ctx.createGain(); o.type = "sine";
      const t = ctx.currentTime;
      if (def.drips) {
        o.frequency.setValueAtTime(1400, t); o.frequency.exponentialRampToValueAtTime(500, t + .12);
        og.gain.setValueAtTime(.35, t); og.gain.exponentialRampToValueAtTime(.001, t + .15);
      } else if (def.rumble) {
        o.frequency.value = 42 + Math.random() * 20;
        og.gain.setValueAtTime(.6, t); og.gain.exponentialRampToValueAtTime(.001, t + 1.6);
      } else if (def.crackle) {
        o.frequency.value = 1800 + Math.random() * 1800;
        og.gain.setValueAtTime(.3, t); og.gain.exponentialRampToValueAtTime(.001, t + .05);
      } else { /* chirp */
        o.frequency.setValueAtTime(2400 + Math.random() * 1200, t);
        o.frequency.exponentialRampToValueAtTime(3200 + Math.random() * 800, t + .18);
        og.gain.setValueAtTime(.15, t); og.gain.exponentialRampToValueAtTime(.001, t + .2);
      }
      o.connect(og); og.connect(layerGain); /* events route through the layer gain too */
      o.start(); o.stop(t + 1.7);
    }, every));
  }
  ambNodes[name] = { nodes, gain: layerGain, timers };
  state.amb[name] = vol;
  state.layerVol[name] = vol;
}
function refreshPlayingClass() {
  document.body.classList.toggle("playing", (state.playing && !state.paused) || Object.keys(ambNodes).length > 0);
}

/* ---------- Playback, timers, journeys ---------- */
let tick = null, sweepTimer = null;
function fmt(ms) {
  const s = Math.max(0, Math.ceil(ms / 1000));
  const h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60), ss = s % 60;
  return h ? `${h}:${String(m).padStart(2, "0")}:${String(ss).padStart(2, "0")}` : `${m}:${String(ss).padStart(2, "0")}`;
}
function computeEndsAt() {
  const now = Date.now(), ends = [];
  if (state.sessionMins) ends.push(now + state.sessionMins * 60000);
  if (state.sleepHours) ends.push(now + state.sleepHours * 3600000);
  state.endsAt = ends.length ? Math.min(...ends) : null; /* earliest wins */
}
function timerSummary() {
  const parts = [];
  if (state.sessionMins) parts.push(`${state.sessionMins} min session`);
  if (state.sleepHours) parts.push(`${state.sleepHours} h sleep`);
  return parts.length ? `Timer set — ${parts.join(" · ")}` : "No timer set — plays until you stop it";
}
function updateCountdown() {
  let text;
  if (state.playing && !state.paused) {
    const now = Date.now(), parts = [];
    if (state.endsAt) parts.push("Session ends in " + fmt(state.endsAt - now));
    if (state.journey && state.journeyEndsAt) parts.push(state.journey.name + " · " + fmt(state.journeyEndsAt - now) + " left");
    text = parts.length ? parts.join(" · ") : timerSummary();
  } else if (state.journey) {
    text = state.journey.name + " — press play to begin";
  } else {
    text = timerSummary();
  }
  $("#countdown").textContent = text;
  $("#ovTimer").textContent = text;
}
function applyJourneyStep() {
  const j = state.journey;
  if (!j || !state.journeyStartedAt) return;
  const totalMs = j.mins * 60000, stepDur = totalMs / j.steps.length;
  const elapsed = Date.now() - state.journeyStartedAt;
  const idx = clamp(Math.floor(elapsed / stepDur), 0, j.steps.length - 1);
  if (idx !== state.journeyStep) {
    state.journeyStep = idx;
    setHz(j.steps[idx]);
    renderJourneys();
  }
  const el = $("#journeyStatus");
  el.hidden = false;
  el.textContent = `${j.name} — step ${state.journeyStep + 1} of ${j.steps.length} · ${j.steps[state.journeyStep]} Hz`;
}
function startTick() {
  clearInterval(tick);
  tick = setInterval(() => {
    if (!state.playing || state.paused) return;
    const now = Date.now();
    if (state.journey) {
      if (now >= state.journeyEndsAt) { stopAll("Journey finished."); return; }
      applyJourneyStep();
    }
    if (state.endsAt && now >= state.endsAt) { stopAll("Session finished."); return; }
    updateCountdown();
  }, 500);
}
function recordDay() {
  try {
    const days = JSON.parse(lsGet(LS_DAYS) || "[]");
    const today = new Date().toDateString();
    if (Array.isArray(days) && !days.includes(today)) {
      days.push(today);
      lsSet(LS_DAYS, JSON.stringify(days.slice(-60)));
    }
    renderStreak();
  } catch (e) { /* streak is best-effort */ }
}
function renderStreak() {
  let days = [];
  try { days = JSON.parse(lsGet(LS_DAYS) || "[]"); if (!Array.isArray(days)) days = []; } catch (e) {}
  const n = Math.max(1, days.length);
  $("#streak").textContent = days.length
    ? `Day ${n} of listening — your streak grows each day you press play.`
    : "Day 1 of listening — press play today to start your streak.";
}
function setPlayUI() {
  const active = state.playing && !state.paused;
  $("#playBtn").classList.toggle("is-playing", active);
  $("#ovPlay").classList.toggle("is-playing", active);
  const label = state.playing && state.paused ? "Play" : active ? "Pause" : "Play";
  $("#playLabel").textContent = label;
  $("#ovPlayLabel").textContent = label;
  $("#playBtn").setAttribute("aria-label", `${label === "Pause" ? "Pause" : "Play"} ${state.hz} hertz tone`);
  refreshPlayingClass();
}
function play() {
  if (!ensureCtx()) { $("#audioWarn").hidden = false; return; }
  $("#audioWarn").hidden = !AudioCtor;
  state.playing = true; state.paused = false;
  $("#playLabel").textContent = "Starting…";
  const started = () => {
    if (!state.playing) return;
    buildTone();
    /* start any layers the state says are on (e.g. restored from a hash) */
    Object.entries(state.amb).forEach(([n, v]) => {
      const d = AMBIENCES.find((a) => a.name === n);
      if (d && !ambNodes[n]) setAmbience(d, true, v);
    });
    syncAmbUI();
    if (state.journey && !state.journeyStartedAt) {
      state.journeyStartedAt = Date.now();
      state.journeyEndsAt = state.journeyStartedAt + state.journey.mins * 60000;
      state.journeyStep = -1;
      applyJourneyStep();
    }
    if (!state.endsAt && (state.sessionMins || state.sleepHours)) computeEndsAt();
    startTick(); startSweep(); recordDay();
    setPlayUI(); updateCountdown();
  };
  if (ctx.state === "running") started();
  else ctx.resume().then(started).catch(started);
}
function pause() {
  if (!state.playing) return;
  state.paused = true;
  if (ctx) ctx.suspend();
  setPlayUI(); updateCountdown();
}
function resume() {
  if (!ensureCtx()) return;
  state.paused = false;
  ctx.resume().then(() => { setPlayUI(); updateCountdown(); }).catch(() => setPlayUI());
}
function stopAll(finishedMsg) {
  if (ctx) ctx.suspend();
  stopToneNodes();
  Object.keys(ambNodes).forEach((n) => {
    const d = AMBIENCES.find((a) => a.name === n);
    if (d) setAmbience(d, false);
  });
  state.playing = false; state.paused = false;
  state.endsAt = null; state.journey = null; state.journeyStep = -1;
  state.journeyStartedAt = null; state.journeyEndsAt = null;
  clearInterval(tick); tick = null;
  clearInterval(sweepTimer); sweepTimer = null;
  $("#journeyStatus").hidden = true;
  syncAmbUI(); renderJourneys(); setPlayUI();
  $("#countdown").textContent = finishedMsg || timerSummary();
  $("#ovTimer").textContent = $("#countdown").textContent;
}
function startJourney(j) {
  state.journey = j;
  state.journeyStartedAt = null; state.journeyEndsAt = null; state.journeyStep = -1;
  renderJourneys();
  play();
}

/* ---------- Sweep ---------- */
function startSweep() {
  clearInterval(sweepTimer); sweepTimer = null;
  if (!state.sweep) return;
  let t = 0;
  sweepTimer = setInterval(() => {
    t += .1;
    if (!ctx || !state.playing || state.paused) return;
    const factor = 1 + .04 * Math.sin(t);
    toneOscs.forEach(({ osc, ratio }) => {
      try { osc.frequency.setTargetAtTime(state.hz * ratio * factor, ctx.currentTime, .2); } catch (e) {}
    });
  }, 300);
}

/* ---------- Breathing ---------- */
let breathTimer = null, breathTick = null;
function phaseKind(label) {
  if (label.startsWith("Breathe in") || label.startsWith("In")) return "inhale";
  if (label === "Hold") return "hold";
  return "exhale";
}
function runBreathing() {
  clearTimeout(breathTimer); clearInterval(breathTick);
  breathTimer = breathTick = null;
  const orb = $("#breathOrb");
  if (!state.breathOn) { orb.hidden = true; $("#ovBreath").textContent = ""; return; }
  orb.hidden = false;
  const phases = BREATHING[state.breath] || BREATHING["Box 4-4-4-4"];
  let i = 0;
  const step = () => {
    if (!state.breathOn) return;
    const [label, secs] = phases[i % phases.length]; i++;
    orb.dataset.phase = phaseKind(label);
    $("#breathPhase").textContent = label;
    let left = secs;
    $("#breathCount").textContent = left;
    $("#ovBreath").textContent = `${label} · ${left}`;
    clearInterval(breathTick);
    breathTick = setInterval(() => {
      left--;
      if (left >= 0) { $("#breathCount").textContent = left; $("#ovBreath").textContent = `${label} · ${left}`; }
    }, 1000);
    breathTimer = setTimeout(step, secs * 1000);
  };
  step();
}

/* ---------- Frequency selection ---------- */
function setHz(hz) {
  state.hz = Math.round(clamp(Number(hz) || 528, 20, 9999) * 10) / 10;
  const label = Number.isInteger(state.hz) ? String(state.hz) : state.hz.toFixed(1);
  const f = FREQUENCIES.find((x) => x.hz === state.hz);
  $("#freqValue").textContent = label;
  $("#freqLabel").textContent = f ? f.name : "Custom frequency";
  $("#freqDesc").textContent = f ? f.desc : "Set with the custom slider";
  $("#customFreq").value = state.hz;
  $("#customFreqOut").textContent = label + " Hz";
  $("#ovFreq").textContent = label + " Hz";
  $("#ovLabel").textContent = f ? f.name : "Custom frequency";
  $$(".freq-card").forEach((c) => {
    const on = +c.dataset.hz === state.hz;
    c.classList.toggle("selected", on);
    c.setAttribute("aria-pressed", on);
  });
  if (ctx && state.playing && !state.paused) buildTone();
}
function stepFreq(dir) {
  const list = FREQUENCIES.map((f) => f.hz);
  let i = list.indexOf(state.hz);
  if (i === -1) { /* custom hz: step to the nearest catalogue tone in that direction, wrapping at the ends */
    if (dir > 0) { const j = list.findIndex((h) => h > state.hz); setHz(list[j === -1 ? 0 : j]); }
    else { const below = list.filter((h) => h < state.hz); setHz(below.length ? below[below.length - 1] : list[list.length - 1]); }
    return;
  }
  setHz(list[(i + dir + list.length) % list.length]);
}

/* ---------- Rendering ---------- */
function renderChakras() {
  $("#chakraRow").innerHTML = CHAKRAS.map((c) =>
    `<button class="chakra" type="button" data-hz="${c.hz}" aria-label="${c.en} chakra, ${c.hz} hertz">
       <span class="orb-dot" style="background:var(${c.token})"></span>${esc(c.en)}<small>${esc(c.sa)} · ${c.hz} Hz</small>
     </button>`).join("");
}
function renderFeelings() {
  $("#feelGrid").innerHTML = FEELINGS.map((f, i) =>
    `<button class="feel" type="button" data-feel="${i}"><strong>${esc(f.label)}</strong><span>${f.hz} Hz · ${f.mins} min · ${esc(f.result)}</span></button>`).join("");
}
function renderFilters() {
  $("#freqFilters").innerHTML = Object.keys(FILTERS).map((f) =>
    `<button class="chip ${f === state.filter ? "active" : ""}" type="button" data-filter="${esc(f)}" aria-pressed="${f === state.filter}">${esc(f)}</button>`).join("");
}
function renderFreqs() {
  const allow = FILTERS[state.filter];
  $("#freqGrid").innerHTML = FREQUENCIES.filter((f) => !allow || allow.includes(f.hz)).map((f) =>
    `<button class="freq-card ${f.hz === state.hz ? "selected" : ""}" type="button" data-hz="${f.hz}" aria-pressed="${f.hz === state.hz}">
       <strong>${f.hz} Hz</strong><span class="fc-name">${esc(f.name)}</span><span class="fc-desc">${esc(f.desc)}</span>
     </button>`).join("");
}
function renderTones() {
  $("#toneGrid").innerHTML = TONES.map((t) =>
    `<button class="choice ${t === state.tone ? "selected" : ""}" type="button" data-tone="${esc(t)}" aria-pressed="${t === state.tone}"><span class="choice-title">${esc(t)}</span></button>`).join("");
  $("#toneName").textContent = state.tone;
  $("#shapeGrid").innerHTML = SHAPINGS.map((s) =>
    `<button class="chip ${s === state.shaping ? "active" : ""}" type="button" data-shape="${s}" aria-pressed="${s === state.shaping}">${s}</button>`).join("");
  $("#angelChips").innerHTML = FILTERS["Angel numbers"].map((h) =>
    `<button class="chip" type="button" data-hz="${h}">${h} Hz</button>`).join("");
}
function renderAmb() {
  $("#ambGrid").innerHTML = AMBIENCES.map((a) => {
    const on = state.amb[a.name] != null;
    const vol = on ? state.amb[a.name] : state.layerVol[a.name];
    return `<div class="amb ${on ? "on" : ""}" data-name="${esc(a.name)}">
      <div class="amb-head">
        <span class="amb-name">${esc(a.name)}</span>
        <input class="switch" type="checkbox" data-amb="${esc(a.name)}" ${on ? "checked" : ""} aria-label="Turn ${esc(a.name)} on or off">
      </div>
      <div class="slider-row">
        <input type="range" min="0" max="100" value="${vol}" data-ambvol="${esc(a.name)}" aria-label="${esc(a.name)} volume">
        <output>${vol}</output>
      </div>
    </div>`;
  }).join("");
}
function syncAmbUI() { renderAmb(); refreshPlayingClass(); }
function renderJourneys() {
  $("#journeyList").innerHTML = JOURNEYS.map((j) => {
    const active = state.journey && state.journey.id === j.id;
    const dur = j.mins >= 60 ? (j.mins / 60) + "h" : j.mins + " min";
    const note = active ? `<p class="active-note">Playing — step ${Math.max(1, state.journeyStep + 1)} of ${j.steps.length}</p>` : "";
    return `<div class="row">
      <div class="row-main"><strong>${esc(j.name)}</strong><p>${esc(j.desc)} · ${dur} · ${j.steps.length} steps</p>${note}</div>
      <div class="row-actions"><button class="btn btn-primary" type="button" data-journey="${j.id}">Start</button></div>
    </div>`;
  }).join("");
}
function renderPresets() {
  $("#presetGrid").innerHTML = PRESETS.map((p, i) =>
    `<button class="choice" type="button" data-preset="${i}"><span class="choice-title">${esc(p.name)}</span><small>${esc(p.tone)} · ${p.hz} Hz</small></button>`).join("");
}
function renderMyPresets() {
  const mine = loadMyPresets();
  window._mine = mine;
  $("#presetNote").hidden = storageOK;
  $("#myPresets").innerHTML = mine.length ? mine.map((p, i) =>
    `<div class="row">
       <div class="row-main"><strong title="${esc(p.name)}">${esc(p.name)}</strong><p>${esc(p.tone)} · ${p.hz} Hz · ${Object.keys(p.amb).length} ambience layer${Object.keys(p.amb).length === 1 ? "" : "s"}</p></div>
       <div class="row-actions">
         <button class="btn btn-primary" type="button" data-mypreset="${i}">Load</button>
         <button class="btn btn-danger-ghost" type="button" data-delpreset="${i}">Delete</button>
       </div>
     </div>`).join("")
    : `<p class="empty-note">No saved mixes yet — build one in Tone and save it.</p>`;
}
function renderTimers() {
  $("#sessionChips").innerHTML = SESSION_OPTIONS.map((m) =>
    `<button class="chip ${m === state.sessionMins ? "active" : ""}" type="button" data-session="${m}" aria-pressed="${m === state.sessionMins}">${m === 0 ? "Off" : m + " min"}</button>`).join("");
  $("#sleepChips").innerHTML = SLEEP_OPTIONS.map((h) =>
    `<button class="chip ${h === state.sleepHours ? "active" : ""}" type="button" data-sleep="${h}" aria-pressed="${h === state.sleepHours}">${h === 0 ? "Off" : h + "h"}</button>`).join("");
  $("#breathGrid").innerHTML = Object.keys(BREATHING).map((b) =>
    `<button class="choice ${b === state.breath ? "selected" : ""}" type="button" data-breath="${esc(b)}" aria-pressed="${b === state.breath}"><span class="choice-title">${esc(b)}</span><small>${BREATHING[b].map((p) => p[0] + " " + p[1]).join(" · ")}</small></button>`).join("");
}
function renderAll() {
  renderChakras(); renderFeelings(); renderFilters(); renderFreqs();
  renderTones(); renderAmb(); renderJourneys(); renderPresets();
  renderMyPresets(); renderTimers(); renderStreak();
}

/* ---------- Presets ---------- */
function applyPreset(p) {
  const clean = cleanPreset(p);
  if (!clean) return;
  /* turn off layers that are not in the preset */
  AMBIENCES.forEach((d) => {
    if (clean.amb[d.name] == null && ambNodes[d.name]) setAmbience(d, false);
    if (clean.amb[d.name] == null) delete state.amb[d.name];
  });
  state.tone = clean.tone;
  state.pulse = clean.pulse;
  $("#pulse").value = clean.pulse;
  $("#pulseOut").textContent = clean.pulse + " Hz";
  Object.entries(clean.amb).forEach(([n, v]) => {
    state.amb[n] = v; state.layerVol[n] = v;
    if (state.playing || ambNodes[n]) { const d = AMBIENCES.find((a) => a.name === n); if (d) setAmbience(d, true, v); }
  });
  setHz(clean.hz);
  renderTones(); syncAmbUI();
  if (ctx && state.playing && !state.paused) buildTone();
}

/* ---------- Share mix (#mix= hash) ---------- */
function encodeMix() {
  const data = {
    hz: state.hz, tone: state.tone, shaping: state.shaping, pulse: state.pulse,
    amb: cleanAmb(state.amb), sessionMins: state.sessionMins, sleepHours: state.sleepHours,
    breath: state.breath, intention: state.intention,
  };
  return btoa(unescape(encodeURIComponent(JSON.stringify(data))))
    .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}
function decodeMix(str) {
  let b64 = str.replace(/-/g, "+").replace(/_/g, "/");
  while (b64.length % 4) b64 += "="; /* v2 links strip padding; v1 links are standard base64 with it — accept both */
  return JSON.parse(decodeURIComponent(escape(atob(b64))));
}
function loadHash() {
  const m = location.hash.match(/mix=([A-Za-z0-9+/=_-]+)/);
  if (!m) return;
  let d;
  try { d = decodeMix(m[1]); } catch (e) { return; } /* malformed hash: ignore silently */
  if (!d || typeof d !== "object") return;
  if (Number.isFinite(Number(d.hz))) state.hz = clamp(Number(d.hz), 20, 9999);
  if (TONES.includes(d.tone)) state.tone = d.tone;
  if (SHAPINGS.includes(d.shaping)) state.shaping = d.shaping;
  if (Number.isFinite(Number(d.pulse))) state.pulse = clamp(Number(d.pulse), 0, 40);
  state.amb = cleanAmb(d.amb);
  Object.entries(state.amb).forEach(([n, v]) => { state.layerVol[n] = v; });
  if (SESSION_OPTIONS.includes(d.sessionMins)) state.sessionMins = d.sessionMins;
  if (SLEEP_OPTIONS.includes(d.sleepHours)) state.sleepHours = d.sleepHours;
  if (Object.prototype.hasOwnProperty.call(BREATHING, d.breath)) state.breath = d.breath;
  if (typeof d.intention === "string") {
    state.intention = d.intention.slice(0, 60);
    $("#intention").value = state.intention;
  }
  $("#pulse").value = state.pulse;
  $("#pulseOut").textContent = state.pulse + " Hz";
}

/* ---------- Fullscreen visuals overlay ---------- */
function toggleVisuals(force) {
  const ov = $("#visualOverlay");
  const show = force != null ? force : ov.hidden;
  ov.hidden = !show;
  if (show) {
    $("#ovFreq").textContent = $("#freqValue").textContent + " Hz";
    $("#ovLabel").textContent = $("#freqLabel").textContent;
    updateCountdown();
    if (document.documentElement.requestFullscreen) document.documentElement.requestFullscreen().catch(() => {});
  } else if (document.fullscreenElement) {
    document.exitFullscreen().catch(() => {});
  }
}
document.addEventListener("fullscreenchange", () => {
  if (!document.fullscreenElement) $("#visualOverlay").hidden = true;
});

/* ---------- Theme ---------- */
function applyTheme(t) {
  document.documentElement.setAttribute("data-theme", t);
  $("#themeToggle").setAttribute("aria-label", t === "dark" ? "Switch to light theme" : "Switch to dark theme");
}
$("#themeToggle").addEventListener("click", () => {
  const next = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
  applyTheme(next);
  lsSet(LS_THEME, next);
});
applyTheme(document.documentElement.getAttribute("data-theme") || "dark");

/* ---------- Events ---------- */
document.addEventListener("click", (e) => {
  const guideBtn = e.target.closest("[data-open-guide]");
  if (guideBtn) { $("#guideDlg").showModal(); return; }
  const t = e.target.closest("[data-hz],[data-filter],[data-tone],[data-shape],[data-session],[data-sleep],[data-breath],[data-journey],[data-preset],[data-feel],[data-mypreset],[data-delpreset],.tab");
  if (!t) return;
  if (t.classList.contains("tab")) {
    $$(".tab").forEach((x) => { x.classList.toggle("active", x === t); x.setAttribute("aria-selected", x === t); });
    $$(".tabpage").forEach((p) => p.classList.toggle("active", p.id === "tab-" + t.dataset.tab));
    return;
  }
  if (t.dataset.journey) { const j = JOURNEYS.find((x) => x.id === t.dataset.journey); if (j) startJourney(j); return; }
  if (t.dataset.feel != null) {
    const f = FEELINGS[+t.dataset.feel];
    setHz(f.hz); state.sessionMins = f.mins; state.endsAt = null;
    renderTimers(); play(); return;
  }
  if (t.dataset.preset != null) { applyPreset(PRESETS[+t.dataset.preset]); return; }
  if (t.dataset.mypreset != null) { applyPreset((window._mine || [])[+t.dataset.mypreset]); return; }
  if (t.dataset.delpreset != null) {
    const mine = loadMyPresets();
    mine.splice(+t.dataset.delpreset, 1);
    saveMyPresets(mine); renderMyPresets(); return;
  }
  if (t.dataset.hz) setHz(+t.dataset.hz);
  if (t.dataset.filter) { state.filter = t.dataset.filter; renderFilters(); renderFreqs(); }
  if (t.dataset.tone) { state.tone = t.dataset.tone; renderTones(); if (ctx && state.playing && !state.paused) buildTone(); }
  if (t.dataset.shape) { state.shaping = t.dataset.shape; renderTones(); if (ctx && state.playing && !state.paused) buildTone(); }
  if (t.dataset.session != null) {
    state.sessionMins = +t.dataset.session;
    renderTimers();
    if (state.playing) computeEndsAt();
    updateCountdown();
  }
  if (t.dataset.sleep != null) {
    state.sleepHours = +t.dataset.sleep;
    renderTimers();
    if (state.playing) computeEndsAt();
    updateCountdown();
  }
  if (t.dataset.breath) { state.breath = t.dataset.breath; renderTimers(); runBreathing(); }
});

/* Transport */
$("#playBtn").addEventListener("click", () => {
  if (state.playing && !state.paused) pause();
  else if (state.paused) resume();
  else play();
});
$("#ovPlay").addEventListener("click", () => $("#playBtn").click());
$("#pauseBtn").addEventListener("click", pause);
$("#stopBtn").addEventListener("click", () => stopAll());
$("#prevFreq").addEventListener("click", () => stepFreq(-1));
$("#nextFreq").addEventListener("click", () => stepFreq(1));

/* Master sliders: live on `input`, via setTargetAtTime */
$("#toneVol").addEventListener("input", (e) => {
  $("#toneVolOut").textContent = e.target.value;
  if (toneBus && ctx) toneBus.gain.setTargetAtTime(e.target.value / 100, ctx.currentTime, .05);
});
$("#ambVol").addEventListener("input", (e) => {
  $("#ambVolOut").textContent = e.target.value;
  if (ambMaster && ctx) ambMaster.gain.setTargetAtTime(e.target.value / 100, ctx.currentTime, .05);
});

/* Tone tab sliders */
$("#pulse").addEventListener("input", (e) => {
  state.pulse = +e.target.value;
  $("#pulseOut").textContent = state.pulse + " Hz";
  if (ctx && state.playing && !state.paused) buildTone();
});
$("#customFreq").addEventListener("input", (e) => setHz(+e.target.value));

/* Ambience: toggles on `change`, per-layer volume live on `input` */
document.addEventListener("change", (e) => {
  if (e.target.dataset && e.target.dataset.amb) {
    const d = AMBIENCES.find((a) => a.name === e.target.dataset.amb);
    if (!d) return;
    const card = e.target.closest(".amb");
    if (e.target.checked) {
      if (!ensureCtx()) { e.target.checked = false; $("#audioWarn").hidden = false; return; }
      if (ctx.state === "suspended" && !state.paused) ctx.resume();
      setAmbience(d, true, state.layerVol[d.name]);
    } else {
      setAmbience(d, false);
    }
    if (card) card.classList.toggle("on", e.target.checked);
    refreshPlayingClass();
  }
});
document.addEventListener("input", (e) => {
  if (e.target.dataset && e.target.dataset.ambvol) {
    const name = e.target.dataset.ambvol;
    const out = e.target.closest(".amb") && e.target.closest(".amb").querySelector("output");
    if (out) out.textContent = e.target.value;
    setLayerVolume(name, +e.target.value); /* updates the layer gain while dragging */
  }
});
$("#ambOff").addEventListener("click", () => {
  AMBIENCES.forEach((d) => { if (ambNodes[d.name]) setAmbience(d, false); delete state.amb[d.name]; });
  syncAmbUI();
});

/* Player extras */
$("#breathToggle").addEventListener("change", (e) => { state.breathOn = e.target.checked; runBreathing(); });
$("#sweepToggle").addEventListener("change", (e) => {
  state.sweep = e.target.checked;
  if (state.playing) startSweep();
  if (!state.sweep && ctx) { /* settle oscillators back on pitch */
    toneOscs.forEach(({ osc, ratio }) => { try { osc.frequency.setTargetAtTime(state.hz * ratio, ctx.currentTime, .2); } catch (err) {} });
  }
});
$("#intention").addEventListener("input", (e) => { state.intention = e.target.value.slice(0, 60); });

/* Save own preset */
$("#savePreset").addEventListener("click", () => {
  const name = $("#presetName").value.trim().slice(0, 60) || "My mix";
  const mine = loadMyPresets();
  mine.push(cleanPreset({ name, tone: state.tone, hz: state.hz, pulse: state.pulse, amb: cleanAmb(state.amb) }));
  saveMyPresets(mine);
  $("#saveMsg").textContent = storageOK ? `Saved “${name}”. Find it under My presets on the Start tab.` : "Local storage is blocked in this browser, so the mix cannot persist.";
  $("#presetName").value = "";
  renderMyPresets();
});

/* Share */
$("#shareBtn").addEventListener("click", async () => {
  const url = location.href.split("#")[0] + "#mix=" + encodeMix();
  history.replaceState(null, "", url);
  $("#shareLabel").textContent = "Copying…";
  try {
    await navigator.clipboard.writeText(url);
    $("#shareMsg").textContent = "Link copied — it restores this exact mix.";
    $("#shareLabel").textContent = "Link copied";
  } catch (err) {
    $("#shareMsg").textContent = "Link is in the address bar — copy it from there.";
    $("#shareLabel").textContent = "Share current mix";
  }
  setTimeout(() => { $("#shareLabel").textContent = "Share current mix"; }, 2500);
});

/* Dialogs */
$("#unlockBtn").addEventListener("click", () => $("#premiumDlg").showModal());
$("#premiumBtn").addEventListener("click", () => $("#premiumDlg").showModal());
$("#guideBtn").addEventListener("click", () => $("#guideDlg").showModal());
$$("[data-close-guide]").forEach((b) => b.addEventListener("click", () => $("#guideDlg").close()));
$$("[data-close-premium]").forEach((b) => b.addEventListener("click", () => $("#premiumDlg").close()));
[$("#guideDlg"), $("#premiumDlg")].forEach((d) => {
  d.addEventListener("click", (e) => { if (e.target === d) d.close(); }); /* backdrop click closes */
});

/* Fullscreen + keyboard */
$("#fsBtn").addEventListener("click", () => toggleVisuals());
$("#ovExit").addEventListener("click", () => toggleVisuals(false));
document.addEventListener("keydown", (e) => {
  const tag = (document.activeElement && document.activeElement.tagName) || "";
  if (/INPUT|TEXTAREA|SELECT/.test(tag)) return; /* shortcuts ignored while typing */
  if (e.code === "Space" && tag !== "BUTTON") { e.preventDefault(); $("#playBtn").click(); }
  else if (e.key && e.key.toLowerCase() === "f" && tag !== "BUTTON") toggleVisuals();
  else if (e.key === "Escape") toggleVisuals(false);
});

/* ---------- Init: render, then restore the share hash, then sync ---------- */
if (!AudioCtor) $("#audioWarn").hidden = false;
renderAll();
loadHash();
renderAll();
setHz(state.hz);
$("#toneName").textContent = state.tone;
updateCountdown();
setPlayUI();
