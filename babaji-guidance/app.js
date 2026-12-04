// Babaji Guidance — app logic.
// Daily guidance is seeded by the IST calendar date: the same guidance shows
// all day and changes at midnight IST. Everything runs client-side.

(function () {
  'use strict';

  var DATA = window.GUIDANCE_DATA || [];
  var state = { current: null, typing: null, speaking: false, filter: 'All' };

  function $(id) { return document.getElementById(id); }

  // ---- IST date helpers -------------------------------------------------
  function istNow() {
    // Current instant expressed in Asia/Kolkata wall-clock terms.
    return new Date(new Date().toLocaleString('en-US', { timeZone: 'Asia/Kolkata' }));
  }
  function istDateString(d) {
    var m = String(d.getMonth() + 1).padStart(2, '0');
    var day = String(d.getDate()).padStart(2, '0');
    return d.getFullYear() + '-' + m + '-' + day;
  }
  function hashString(s) {
    var h = 2166136261;
    for (var i = 0; i < s.length; i++) {
      h ^= s.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return Math.abs(h);
  }
  function dailyGuidance() {
    if (!DATA.length) return null;
    var idx = hashString('babaji-guidance:' + istDateString(istNow())) % DATA.length;
    return DATA[idx];
  }

  // ---- Soft bell (Web Audio) --------------------------------------------
  var audioCtx = null;
  function bell() {
    try {
      if (!audioCtx) audioCtx = new (window.AudioContext || window.webkitAudioContext)();
      if (audioCtx.state === 'suspended') audioCtx.resume();
      var t = audioCtx.currentTime;
      [523.25, 783.99].forEach(function (freq, i) {
        var osc = audioCtx.createOscillator();
        var gain = audioCtx.createGain();
        osc.type = 'sine';
        osc.frequency.value = freq;
        var peak = i === 0 ? 0.12 : 0.05;
        gain.gain.setValueAtTime(0.0001, t);
        gain.gain.exponentialRampToValueAtTime(peak, t + 0.02);
        gain.gain.exponentialRampToValueAtTime(0.0001, t + 2.4);
        osc.connect(gain); gain.connect(audioCtx.destination);
        osc.start(t); osc.stop(t + 2.5);
      });
    } catch (e) { /* audio is a grace note, never a blocker */ }
  }

  // ---- Reveal (gentle typewriter) ----------------------------------------
  function stopTyping() {
    if (state.typing) { clearInterval(state.typing); state.typing = null; }
  }
  function showGuidance(entry, opts) {
    opts = opts || {};
    stopTyping();
    stopSpeaking();
    state.current = entry;
    $('guidance-card').classList.add('visible');
    $('guidance-eyebrow').textContent = opts.eyebrow || 'Babaji speaks';
    $('guidance-category').textContent = entry.category;
    var textEl = $('guidance-text');
    var full = entry.text;
    if (opts.instant) {
      textEl.textContent = full;
    } else {
      textEl.textContent = '';
      var i = 0;
      var step = Math.max(1, Math.round(full.length / 90)); // ~1.8s total
      state.typing = setInterval(function () {
        i += step;
        textEl.textContent = full.slice(0, i);
        if (i >= full.length) stopTyping();
      }, 20);
    }
    var card = $('guidance-card');
    if (card.scrollIntoView) card.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  // ---- Speech -------------------------------------------------------------
  function pickVoice() {
    var voices = window.speechSynthesis ? speechSynthesis.getVoices() : [];
    if (!voices.length) return null;
    var en = voices.filter(function (v) { return /^en/i.test(v.lang); });
    var pool = en.length ? en : voices;
    var calm = pool.filter(function (v) { return /male|david|daniel|ravi|india/i.test(v.name); });
    return calm[0] || pool[0];
  }
  function stopSpeaking() {
    if (window.speechSynthesis) speechSynthesis.cancel();
    state.speaking = false;
    var b = $('speak-btn');
    if (b) b.textContent = '🔊 Let Babaji Speak';
  }
  function speakCurrent() {
    if (!state.current || !window.speechSynthesis) return;
    if (state.speaking) { stopSpeaking(); return; }
    stopTyping();
    $('guidance-text').textContent = state.current.text;
    var u = new SpeechSynthesisUtterance(state.current.text);
    var v = pickVoice();
    if (v) u.voice = v;
    u.rate = 0.82;   // slow and calm
    u.pitch = 0.9;
    u.onend = u.onerror = function () { state.speaking = false; $('speak-btn').textContent = '🔊 Let Babaji Speak'; };
    state.speaking = true;
    $('speak-btn').textContent = '⏹ Stop';
    speechSynthesis.speak(u);
  }

  // ---- Random receive ------------------------------------------------------
  function receive() {
    if (!DATA.length) return;
    bell();
    var pool = DATA;
    if (state.current && DATA.length > 1) {
      pool = DATA.filter(function (g) { return g.id !== state.current.id; });
    }
    var entry = pool[Math.floor(Math.random() * pool.length)];
    showGuidance(entry, { eyebrow: 'Babaji speaks to you' });
  }

  // ---- Library ---------------------------------------------------------------
  function categories() {
    var seen = [];
    DATA.forEach(function (g) { if (seen.indexOf(g.category) === -1) seen.push(g.category); });
    return ['All'].concat(seen);
  }
  function renderFilters() {
    var wrap = $('filters');
    wrap.innerHTML = '';
    categories().forEach(function (cat) {
      var b = document.createElement('button');
      b.className = 'chip' + (state.filter === cat ? ' active' : '');
      b.textContent = cat;
      b.addEventListener('click', function () { state.filter = cat; renderFilters(); renderLibrary(); });
      wrap.appendChild(b);
    });
  }
  function renderLibrary() {
    var list = $('library-list');
    list.innerHTML = '';
    DATA.filter(function (g) { return state.filter === 'All' || g.category === state.filter; })
      .forEach(function (g) {
        var item = document.createElement('button');
        item.className = 'lib-item';
        var cat = document.createElement('span');
        cat.className = 'lib-cat';
        cat.textContent = g.category;
        var txt = document.createElement('span');
        txt.className = 'lib-text';
        txt.textContent = g.text;
        item.appendChild(cat); item.appendChild(txt);
        item.addEventListener('click', function () {
          bell();
          showGuidance(g, { eyebrow: 'From the library · ' + g.category });
        });
        list.appendChild(item);
      });
  }

  // ---- Init -------------------------------------------------------------------
  function init() {
    if (window.BABAJI_HERO_SRC) $('hero-img').src = window.BABAJI_HERO_SRC;
    var daily = dailyGuidance();
    if (daily) {
      $('daily-date').textContent = istNow().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
      showGuidance(daily, { eyebrow: 'Today\u2019s Guidance', instant: true });
    }
    $('receive-btn').addEventListener('click', receive);
    $('speak-btn').addEventListener('click', speakCurrent);
    $('daily-btn').addEventListener('click', function () {
      var d = dailyGuidance();
      if (d) { bell(); showGuidance(d, { eyebrow: 'Today\u2019s Guidance' }); }
    });
    if (window.speechSynthesis) speechSynthesis.onvoiceschanged = function () {};
    renderFilters();
    renderLibrary();
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
