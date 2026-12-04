// Babaji Guidance — app logic.
// Daily guidance is seeded by the IST calendar date: the same guidance shows
// all day and changes at midnight IST. Teachings are long-form talks from
// talks-data.js, spoken paragraph by paragraph. Everything runs client-side.

(function () {
  'use strict';

  var DATA = window.GUIDANCE_DATA || [];
  var TALKS = window.TALKS_DATA || [];
  var state = {
    current: null, typing: null, speaking: false, filter: 'All',
    view: 'home', lastListView: 'home'
  };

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

  // ---- Views --------------------------------------------------------------
  var VIEWS = ['home', 'teachings', 'library', 'talk'];
  function showView(name) {
    stopAllSpeech();
    state.view = name;
    VIEWS.forEach(function (v) {
      var el = $('view-' + v);
      if (el) el.hidden = (v !== name);
    });
    ['home', 'teachings', 'library'].forEach(function (v) {
      var tab = $('tab-' + v);
      if (tab) tab.classList.toggle('active', v === name || (name === 'talk' && v === state.lastListView));
    });
    window.scrollTo(0, 0);
  }

  function stopAllSpeech() {
    stopSpeaking();
    talkStop();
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

  // ---- Speech (shared voice) ---------------------------------------------
  function pickVoice(preferLocal) {
    var voices = window.speechSynthesis ? speechSynthesis.getVoices() : [];
    if (!voices.length) return null;
    var en = voices.filter(function (v) { return /^en/i.test(v.lang); });
    var pool = en.length ? en : voices;
    if (preferLocal) {
      var local = pool.filter(function (v) { return v.localService; });
      if (local.length) pool = local;
    }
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
    talkStop();
    stopTyping();
    $('guidance-text').textContent = state.current.text;
    var u = new SpeechSynthesisUtterance(state.current.text);
    var v = pickVoice(false);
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
          showView('home');
          bell();
          showGuidance(g, { eyebrow: 'From the library · ' + g.category });
        });
        list.appendChild(item);
      });
  }

  // ---- Teachings ---------------------------------------------------------------
  function seriesOrder() {
    var seen = [];
    TALKS.forEach(function (t) { if (seen.indexOf(t.series) === -1) seen.push(t.series); });
    return seen;
  }
  function renderTalksInto(container) {
    if (!container) return;
    container.innerHTML = '';
    seriesOrder().forEach(function (series) {
      var h = document.createElement('div');
      h.className = 'series-name';
      h.textContent = series;
      container.appendChild(h);
      TALKS.filter(function (t) { return t.series === series; }).forEach(function (t) {
        var row = document.createElement('button');
        row.className = 'talk-row';
        row.setAttribute('data-talk-id', t.id);
        var title = document.createElement('span');
        title.className = 'talk-row-title';
        title.textContent = t.title;
        var meta = document.createElement('span');
        meta.className = 'talk-row-meta';
        meta.innerHTML = '';
        var dur = document.createElement('span');
        dur.textContent = '≈ ' + t.minutes + ' min · ' + t.script.length + ' parts';
        var listen = document.createElement('span');
        listen.className = 'listen';
        listen.textContent = ' · 🔊 Listen or read';
        meta.appendChild(dur); meta.appendChild(listen);
        row.appendChild(title); row.appendChild(meta);
        row.addEventListener('click', function () { openTalk(t.id); });
        container.appendChild(row);
      });
    });
  }
  function renderTeachings() {
    renderTalksInto($('featured-talks'));
    renderTalksInto($('teachings-list'));
  }

  // ---- Talk screen + long-form listener -----------------------------------------
  var talk = { data: null, para: 0, mode: 'idle', keepAlive: null, session: 0 };

  function talkParas() { return talk.data ? talk.data.script : []; }

  function openTalk(id) {
    var t = null;
    TALKS.forEach(function (x) { if (x.id === id) t = x; });
    if (!t) return;
    if (state.view === 'home' || state.view === 'teachings') state.lastListView = state.view;
    showView('talk');
    talk.data = t;
    talk.para = 0;
    talk.mode = 'idle';
    $('talk-series').textContent = t.series;
    $('talk-title').textContent = t.title;
    $('talk-meta').textContent = 'A spoken teaching · ≈ ' + t.minutes + ' minutes · ' + t.script.length + ' parts';
    var body = $('talk-body');
    body.innerHTML = '';
    t.script.forEach(function (p, i) {
      var el = document.createElement('p');
      el.className = 'talk-para';
      el.id = 'talk-para-' + i;
      el.textContent = p;
      body.appendChild(el);
    });
    updateTalkUI();
  }

  function highlightPara() {
    var paras = document.querySelectorAll('.talk-para');
    for (var i = 0; i < paras.length; i++) {
      paras[i].classList.toggle('speaking', talk.mode !== 'idle' && i === talk.para);
    }
    var el = $('talk-para-' + talk.para);
    if (el && talk.mode === 'playing' && el.scrollIntoView) {
      try { el.scrollIntoView({ behavior: 'smooth', block: 'center' }); } catch (e) {}
    }
  }

  function updateTalkUI() {
    var total = talkParas().length;
    var btn = $('talk-play');
    if (!btn) return;
    btn.textContent = talk.mode === 'playing' ? '⏸ Pause'
      : talk.mode === 'paused' ? '▶ Resume' : '▶ Listen';
    var pct = total ? Math.round((talk.para / total) * 100) : 0;
    if (talk.mode === 'finished') pct = 100;
    $('talk-progress-fill').style.width = pct + '%';
    $('talk-progress-label').textContent = !total ? ''
      : talk.mode === 'finished' ? 'The teaching is complete. Sit a moment with it.'
      : talk.mode === 'idle' && talk.para === 0 ? 'Press Listen, and let the teaching be spoken, part by part.'
      : 'Part ' + Math.min(talk.para + 1, total) + ' of ' + total;
    highlightPara();
  }

  function clearKeepAlive() {
    if (talk.keepAlive) { clearInterval(talk.keepAlive); talk.keepAlive = null; }
  }
  function startKeepAlive() {
    // Chrome can stall long speech; a gentle resume keeps the voice flowing.
    clearKeepAlive();
    talk.keepAlive = setInterval(function () {
      try {
        if (talk.mode === 'playing' && window.speechSynthesis && speechSynthesis.speaking && !speechSynthesis.paused) {
          speechSynthesis.resume();
        }
      } catch (e) {}
    }, 10000);
  }

  function speakPara(i) {
    var paras = talkParas();
    if (i >= paras.length) {
      talk.mode = 'finished';
      talk.para = paras.length - 1;
      clearKeepAlive();
      updateTalkUI();
      return;
    }
    talk.para = i;
    talk.mode = 'playing';
    var session = talk.session;
    var u = new SpeechSynthesisUtterance(paras[i]);
    var v = pickVoice(true); // local voices are more reliable for long-form
    if (v) u.voice = v;
    u.rate = 0.82;   // the calm teaching rate
    u.pitch = 0.9;
    u.onend = function () {
      if (talk.mode !== 'playing' || session !== talk.session) return; // stopped/restarted meanwhile
      speakPara(i + 1);
    };
    u.onerror = function () {
      if (talk.mode !== 'playing' || session !== talk.session) return;
      talk.mode = 'idle';
      clearKeepAlive();
      updateTalkUI();
    };
    speechSynthesis.speak(u);
    startKeepAlive();
    updateTalkUI();
  }

  function talkPlayPause() {
    if (!talk.data || !window.speechSynthesis) return;
    if (talk.mode === 'playing') {
      try { speechSynthesis.pause(); } catch (e) {}
      talk.mode = 'paused';
      clearKeepAlive();
      updateTalkUI();
      return;
    }
    if (talk.mode === 'paused') {
      talk.mode = 'playing';
      try { speechSynthesis.resume(); } catch (e) {}
      startKeepAlive();
      updateTalkUI();
      return;
    }
    // idle or finished: begin (again) from the first paragraph
    stopSpeaking();
    if (window.speechSynthesis) speechSynthesis.cancel();
    talk.session += 1;
    talk.para = 0;
    bell();
    speakPara(0);
  }

  function talkStop() {
    if (!talk.data && talk.mode === 'idle') return;
    talk.session += 1; // invalidate any pending utterance callbacks
    if (window.speechSynthesis) { try { speechSynthesis.cancel(); } catch (e) {} }
    talk.mode = 'idle';
    talk.para = 0;
    clearKeepAlive();
    if ($('talk-play')) updateTalkUI();
    highlightPara();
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
    ['home', 'teachings', 'library'].forEach(function (v) {
      $('tab-' + v).addEventListener('click', function () { showView(v); });
    });
    $('talk-back').addEventListener('click', function () { showView(state.lastListView || 'teachings'); });
    $('talk-play').addEventListener('click', talkPlayPause);
    $('talk-stop').addEventListener('click', talkStop);
    if (window.speechSynthesis) speechSynthesis.onvoiceschanged = function () {};
    renderFilters();
    renderLibrary();
    renderTeachings();
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
