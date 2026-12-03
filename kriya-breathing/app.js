/* ============================================================
   Kriya Breathing — app logic
   Content & timings: ~/workspace/breathflow-build/KRIYA-RESEARCH.md
   Upgrade (U1–U7): rigged vector Kriyaba (rig.js) driven by ONE breath
   clock; scene-integrated instruments; canvas particles emitted from the
   body; Web Speech voice guidance; fading chrome; IndexedDB state.
   ============================================================ */
'use strict';
const $ = s => document.querySelector(s);
const fmt = s => { s = Math.max(0, Math.ceil(s)); return Math.floor(s/60) + ':' + String(s%60).padStart(2,'0'); };
const REDUCED = !!(window.matchMedia && matchMedia('(prefers-reduced-motion: reduce)').matches);

/* ---------------- Durable state: localStorage mirror + IndexedDB (U7) ----------------
   localStorage stays the synchronous read path (deep links, caution gates);
   every write also lands in IndexedDB ('kb-store'), and on boot IDB values
   are restored over the mirror. Session history lives only in IDB. */
const store = {
  get(k, d){ try{ const v = localStorage.getItem('kb-'+k); return v===null? d : JSON.parse(v); }catch(e){ return d; } },
  set(k, v){ try{ localStorage.setItem('kb-'+k, JSON.stringify(v)); }catch(e){} idbPut('kv', {k, v}).catch(()=>{}); }
};
let _idb = null;
function idbOpen(){
  if(_idb) return _idb;
  _idb = new Promise((res, rej)=>{
    if(!('indexedDB' in window)) return rej(new Error('no idb'));
    const rq = indexedDB.open('kriya-breathing', 1);
    rq.onupgradeneeded = ()=>{ const db = rq.result;
      if(!db.objectStoreNames.contains('kv')) db.createObjectStore('kv', {keyPath:'k'});
      if(!db.objectStoreNames.contains('history')) db.createObjectStore('history', {keyPath:'id', autoIncrement:true});
    };
    rq.onsuccess = ()=>res(rq.result); rq.onerror = ()=>rej(rq.error);
  });
  return _idb;
}
async function idbPut(storeName, val){
  const db = await idbOpen();
  return new Promise((res, rej)=>{ const tx = db.transaction(storeName,'readwrite');
    tx.objectStore(storeName).put(val); tx.oncomplete = res; tx.onerror = ()=>rej(tx.error); });
}
async function idbAll(storeName){
  const db = await idbOpen();
  return new Promise((res, rej)=>{ const rq = db.transaction(storeName,'readonly').objectStore(storeName).getAll();
    rq.onsuccess = ()=>res(rq.result||[]); rq.onerror = ()=>rej(rq.error); });
}
async function restoreFromIDB(){
  try{
    const rows = await idbAll('kv');
    for(const r of rows){ try{ localStorage.setItem('kb-'+r.k, JSON.stringify(r.v)); }catch(e){} }
  }catch(e){}
  renderJourney();
}
async function logHistory(entry){ try{ await idbPut('history', entry); }catch(e){} renderJourney(); }
async function renderJourney(){
  const el = $('#journey-line'); if(!el) return;
  try{
    const rows = await idbAll('history');
    if(!rows.length){ el.classList.add('hidden'); return; }
    const mins = Math.round(rows.reduce((a,r)=>a+(r.seconds||0),0)/60);
    el.textContent = `Your journey — ${rows.length} practice${rows.length===1?'':'s'} · ${mins} minutes with Kriyaba`;
    el.classList.remove('hidden');
  }catch(e){ el.classList.add('hidden'); }
}

/* ---------------- Technique data ---------------- */
const TECHNIQUES = [
 { id:'sitali', name:'Sitali Pranayama', section:'kundalini', icon:'sitali', difficulty:'Beginner',
   tag:'The cooling breath', meta:'26 breaths',
   purpose:'Tradition says this cooling breath calms heat and anger, and settles the mind. Practised slowly, sipping the air through a curled tongue.',
   pattern:'Curl your tongue into a tube and sip the air in (about 4 seconds). Close your mouth and breathe out through the nose (about 4 seconds). Counted in breaths, not minutes.',
   caution:'Keep the inhale gentle — never force a deep gasp through the curl. Avoid in very cold weather or with a irritated throat. Stop if dizzy.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'breaths', label:'Breaths', def:26, choices:[{v:26,t:'26 breaths'},{v:52,t:'52 breaths'},{v:108,t:'108 · deep practice'}]},
     {key:'form', label:'Form', def:'sitali', choices:[{v:'sitali',t:'Sitali · curled tongue'},{v:'sitkari',t:'Sitkari · through teeth'}]}
   ]},
 { id:'segmented', name:'Segmented Breath', section:'kundalini', icon:'segmented', difficulty:'Beginner',
   tag:'Measured breath, in equal strokes', meta:'3 min · 4:4',
   purpose:'Segmented breaths divide each breath into equal parts with a tiny pause between. The KRI manual links the 4:4 rhythm with clarity and alertness (traditional claim).',
   pattern:'Breathe in through the nose in 4 equal strokes, then out in 4 equal strokes — a gentle staircase, never gasping. Ratios change the character: 8:8 to calm, 4 in : 8 out to let go.',
   caution:'Keep the strokes soft. The pause between strokes is a slight suspension, not a held breath. Stop if dizzy.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'ratio', label:'Ratio', def:'4:4', choices:[{v:'4:4',t:'4 : 4 · Clarity'},{v:'8:8',t:'8 : 8 · Calm'},{v:'4:8',t:'4 in : 8 out · Let go'}]},
     {key:'minutes', label:'Session length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'eightstroke', name:'8 Stroke Breath', section:'kundalini', icon:'eightstroke', difficulty:'Beginner',
   tag:'Energy and stress release', meta:'3 min',
   purpose:'Taught for energy and stress release — the counting itself is said to force full breath awareness. Watch the gold fill you up with each stroke, and drain away as you exhale.',
   pattern:'Sit tall. Breathe in through the nose in 8 equal strokes, filling the lungs step by step. Breathe out in one deep, powerful stroke. Start with 3–7 minutes; the traditional practice is 11.',
   caution:'Ease off or stop if you feel dizzy. Keep the strokes comfortable, never forced. The short hold in the finish can be skipped if you are pregnant or have high blood pressure.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'minutes', label:'Session length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:7,t:'7 min'},{v:11,t:'11 min · traditional'}]}
   ]},
 { id:'antarnaad', name:'Antar Naad', section:'kundalini', icon:'antarnaad', difficulty:'Beginner',
   tag:'Mantra meditation · the full-moon practice', meta:'11 min',
   purpose:'“Antar Naad” means inner sound. A mantra-and-mudra meditation — honestly, no breath counting here: your breath stays natural while your hands journey from navel to brow. The academy that teaches it never skips it on a full moon.',
   pattern:'Palms together at the navel. On SA RE SA SA the hands rise slowly; on SA RANG they open like a lotus at the brow. On HAR RE HAR HAR the fingers turn down and the hands float back to the navel. 11 minutes for beginners, up to 31.',
   caution:'No breath cautions — the breath is natural. Rest your hands in your lap for a cycle whenever your shoulders tire.',
   art:'moon', heroPos:'center 30%',
   options:[
     {key:'minutes', label:'Session length', def:11, choices:[{v:11,t:'11 min'},{v:31,t:'31 min · traditional'}]},
     {key:'voice', label:'Mantra', def:'aloud', choices:[{v:'aloud',t:'Chant aloud'},{v:'whisper',t:'Whisper'},{v:'silent',t:'Silent · mental'}]}
   ]},
 { id:'satkriya', name:'Sat Kriya', section:'kundalini', icon:'satkriya', difficulty:'Beginner–Intermediate',
   tag:'The most fundamental Kundalini practice', meta:'3 min + rest',
   purpose:'3HO calls Sat Kriya the most essential single practice in Kundalini Yoga. Tradition claims it strengthens the nervous system and clears the mind — chanted from the navel, powered by the mantra Sat Naam.',
   pattern:'Kneel on your heels (Rock Pose), arms overhead hugging your ears, fingers interlaced with index fingers pointing up. Chant “Sat” pulling the navel in and up; “Naam” as you release. The breath takes care of itself. A deep rest follows — at least as long as the practice.',
   caution:'Strong navel pumping: avoid during pregnancy. Use a cushion under the ankles for knee comfort, and a gentler navel pull with high blood pressure. Build duration gradually over weeks — and never skip the rest afterwards.',
   cautionGate:{ title:'Before you begin Sat Kriya',
     text:'Sat Kriya uses strong navel pumping. Please avoid it during pregnancy, use a gentler pull if you have high blood pressure, and place a cushion under your ankles if your knees complain. Always rest afterwards for at least as long as you practised.' },
   art:'satkriya', heroPos:'center 30%',
   options:[
     {key:'minutes', label:'Practice length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'oneminute', name:'One-Minute Breath', section:'kundalini', icon:'oneminute', difficulty:'Intermediate–Advanced',
   tag:'One breath per minute, built step by step', meta:'Level 2 · 5 min',
   purpose:'The advanced Kundalini benchmark: one complete breath lasting a whole minute. Tradition claims profound calm and meditative depth. It is a goal to grow toward — the levels build you there gently.',
   pattern:'Breathe in, hold, and breathe out for equal counts of time — 5-5-5 at Level 1, growing to the full 20-20-20 at Level 4. The app suggests levelling up only after a week of comfortable practice.',
   caution:'Breath retention is involved: the hold must always feel soft — never strain, and release the hold early if you need to. Not for pregnancy or uncontrolled high blood pressure. Stop if dizzy.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'level', label:'Level', def:10, choices:[{v:5,t:'Level 1 · 5-5-5'},{v:10,t:'Level 2 · 10-10-10'},{v:15,t:'Level 3 · 15-15-15'},{v:20,t:'Level 4 · 20-20-20'}]},
     {key:'minutes', label:'Session length', def:5, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'breathoffire', name:'Breath of Fire', section:'kundalini', icon:'breathoffire', difficulty:'Intermediate',
   tag:'The foundational fire breath', meta:'3 rounds · gentle pace',
   purpose:'Agni Pran — the foundational Kundalini breath. Tradition claims it energises and oxygenates. Rapid, even breathing through the nose, powered from the navel, with no pauses.',
   pattern:'Exhale — navel pulls in and up. Inhale — navel releases and the breath flows in by itself. Equal in, equal out, no pauses. Beginners start at 1 breath per second, in 1-minute rounds with rests.',
   caution:'Avoid during pregnancy and menstruation. Stop at once if dizzy. If you have a medical condition, check with your healthcare provider first. When in doubt, 3HO itself recommends Long Deep Breathing instead — offered on the caution screen.',
   cautionGate:{ title:'Before you begin Breath of Fire',
     text:'Please do not practise Breath of Fire during pregnancy or menstruation, and stop at once if you feel dizzy. If you have a medical condition, check with your healthcare provider first. When in doubt, choose Long Deep Breathing instead — 3HO recommends it as the safe alternative.' },
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'pace', label:'Pace', def:1, choices:[{v:1,t:'Gentle · 1 / sec'},{v:2,t:'Classic · 2 / sec'},{v:3,t:'Strong · 3 / sec'}]}
   ]},
 { id:'hongsau', name:'Hong-Sau', section:'yogananda', icon:'hongsau', difficulty:'Beginner',
   tag:'Watch the breath — “I am Spirit”', meta:'10 min + stillness',
   purpose:'The concentration technique of the Yogananda path. Hong-Sau means “I am He — I am Spirit.” You do not control the breath at all: you simply watch it, and let the mind settle. Taught publicly by Ananda, in Yogananda’s lineage.',
   pattern:'Sit erect, eyes closed, gaze gently at the point between the eyebrows. Mentally chant “Hong” as the breath flows in, “Sau” as it flows out. The app first learns your natural pace from three taps — then it follows you, never the reverse. Ends with a deep breath and five minutes of stillness.',
   caution:'The gentlest practice in this app — no breath control, no retention in the core practice. The optional even-count preparation includes a short hold; skip it if retention is inadvisable for you (pregnancy, high blood pressure).',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'minutes', label:'Practice length', def:10, choices:[{v:10,t:'10 min'},{v:15,t:'15 min'},{v:20,t:'20 min'}]},
     {key:'prep', label:'Preparation', def:'yes', choices:[{v:'yes',t:'Even-count prep · 8-8-8'},{v:'no',t:'Skip prep'}]}
   ]}
];

const INFO = [
 { id:'aum', name:'Aum Technique', section:'yogananda', icon:'lotus', art:'detail',
   what:'The third technique of the Yogananda path, practised after Energization Exercises and Hong-Sau are established: listening for the inner Aum sound — described publicly as heard first in the right ear, then in both ears, then throughout the body.',
   why:'Ananda — the most open publisher in this lineage — explicitly declines to publish the method, saying it is best learned from a qualified instructor in person. If the lineage’s own teachers won’t print the steps, this app won’t invent them.',
   learn:'Through the SRF/YSS Lessons path, or Ananda’s Kriya preparation courses, where the technique is given personally when a student is ready.' },
 { id:'kriyapranayama', name:'Kriya Pranayama', section:'yogananda', icon:'spine', art:'neutral',
   what:'The central technique of the path — an advanced Raja Yoga pranayama said to revolve the life current up and down around the spine. It was transmitted from Babaji to Lahiri Mahasaya, to Sri Yukteswar, to Paramahansa Yogananda.',
   why:'It is initiation-only by the tradition’s explicit, published rule: SRF gives Kriya to Lessons students who apply after a preliminary period of study and practice. Yogananda himself wrote that these techniques cannot be given in a book for the general public, “for they are sacred.” Leaked manuals exist online; they are deliberately not used here.',
   learn:'Study the SRF/YSS Lessons (about eight months), practise the preliminary techniques, then apply to receive Kriya initiation.' },
 { id:'mahamudra', name:'Mahamudra', section:'yogananda', icon:'mahamudra', art:'detail',
   what:'A posture-and-bandha practice taught inside the path — students learn the Aum Technique and Maha Mudra after discipleship, before Kriya initiation.',
   why:'It is a lineage-gated teaching, and third-party descriptions mix hatha-style versions that vary by school — there is no single public, authoritative pattern this app could honestly guide.',
   learn:'Within SRF or Ananda Kriya preparation, directly from a teacher.' },
 { id:'navikriya', name:'Navi Kriya', section:'yogananda', icon:'navikriya', art:'neutral',
   what:'A navel-centre practice of the Kriya path involving repeated Om chanting focused at the navel and then at the Manipura region — with the breath deliberately left natural and uncontrolled, never synchronised with the chanting.',
   why:'It is a pillar of initiation practice, and even the published repetition counts conflict between sources. Guiding it would mean teaching an initiation technique from contested secondary numbers.',
   learn:'Through the Kriya initiation path — SRF/YSS Lessons or Ananda’s Kriya preparation.' },
 { id:'jyotimudra', name:'Jyoti Mudra', section:'yogananda', icon:'jyotimudra', art:'detail',
   what:'“Jyoti” means inner light — Yogananda’s preferred name for Yoni Mudra: gently sealing the senses with the fingers, with an upward gaze, to perceive inner light and the Aum sound after Kriya practice.',
   why:'It is an initiation-context practice that involves pressure at the eyes and, in some forms, breath retention — never something to learn from a screen, independent of the access question.',
   learn:'Within the Kriya path, from a teacher, after Kriya initiation.' }
];

/* ---------------- Navigation ---------------- */
function show(view){
  document.querySelectorAll('.view').forEach(v=>v.classList.remove('active'));
  $('#view-'+view).classList.add('active');
  window.scrollTo(0,0);
}
document.querySelectorAll('[data-nav]').forEach(b=>b.addEventListener('click',()=>{ stopSession(false); show(b.dataset.nav); }));

/* ---------------- Home ---------------- */
function renderHome(){
  $('#hero-img').src = ART.hero;
  $('#emblem-img').src = ART.emblem;
  $('#complete-emblem').src = ART.emblem;
  $('#moon-banner-img').src = ART.banner;
  const host = $('#home-lists'); host.innerHTML='';
  const sections = [
    {key:'kundalini', title:'Kundalini Kriyas', sub:'3HO · Yogi Bhajan tradition'},
    {key:'yogananda', title:'The Yogananda Path', sub:'SRF · Ananda lineage'}
  ];
  for(const sec of sections){
    const h = document.createElement('div');
    h.innerHTML = `<div class="section-title"><h2>${sec.title}</h2><span class="sec-sub">${sec.sub}</span></div>`;
    host.appendChild(h);
    for(const t of TECHNIQUES.filter(x=>x.section===sec.key)){
      const row = document.createElement('button'); row.className='tech-row';
      row.innerHTML = `<span class="tech-medal">${icon(t.icon)}</span>
        <span class="tech-main"><span class="tech-name">${t.name}</span><br><span class="tech-tag">${t.tag}</span></span>
        <span class="tech-meta">${t.difficulty}<br>${t.meta}</span>`;
      row.addEventListener('click',()=>openDetail(t.id));
      host.appendChild(row);
    }
    if(sec.key==='yogananda'){
      for(const t of INFO){
        const row = document.createElement('button'); row.className='tech-row';
        row.innerHTML = `<span class="tech-medal info">${icon(t.icon)}</span>
          <span class="tech-main"><span class="tech-name">${t.name}</span><br><span class="tech-tag">About this technique</span></span>
          <span class="tech-meta"><span class="lock">${icon('lock')} Learn from<br>a teacher</span></span>`;
        row.addEventListener('click',()=>openInfo(t.id));
        host.appendChild(row);
      }
    }
  }
  // Full-moon banner (approx lunar age from a known new moon, 6 Jan 2000)
  const age = ((Date.now() - Date.UTC(2000,0,6,18,14)) / 864e5) % 29.53059;
  if (age > 13.7 && age < 15.9) $('#moon-banner').classList.remove('hidden');
  renderJourney();
}
$('#moon-banner').addEventListener('click',()=>openDetail('antarnaad'));

/* ---------------- Detail ---------------- */
let currentTech = null, currentOpts = {};
function openDetail(id){
  const t = TECHNIQUES.find(x=>x.id===id); currentTech = t;
  currentOpts = {}; t.options.forEach(o=>currentOpts[o.key]=o.def);
  $('#detail-name').textContent = t.name;
  $('#detail-title').textContent = t.name;
  $('#detail-eyebrow').textContent = t.section==='kundalini' ? 'KUNDALINI KRIYAS' : 'THE YOGANANDA PATH';
  const img = $('#detail-img'); img.src = ART[t.art] || ART.neutral; img.style.objectPosition = t.heroPos || 'center 20%';
  $('#detail-chips').innerHTML =
    `<span class="chip">${t.difficulty}</span><span class="chip">${t.meta}</span><span class="chip plain">${t.section==='kundalini'?'Kundalini Kriyas':'The Yogananda Path'}</span>`;
  $('#detail-purpose').textContent = t.purpose;
  $('#detail-pattern').textContent = t.pattern;
  $('#detail-caution').innerHTML = '<strong>Take care —</strong> ' + t.caution;
  const host = $('#detail-options'); host.innerHTML='';
  for(const o of t.options){
    const g = document.createElement('div'); g.className='opt-group';
    g.innerHTML = `<div class="opt-label">${o.label}</div>`;
    const row = document.createElement('div'); row.className='opt-row';
    for(const c of o.choices){
      const b = document.createElement('button'); b.className='opt-btn'+(c.v===o.def?' sel':''); b.textContent=c.t;
      b.addEventListener('click',()=>{ currentOpts[o.key]=c.v; row.querySelectorAll('.opt-btn').forEach(x=>x.classList.remove('sel')); b.classList.add('sel'); });
      row.appendChild(b);
    }
    g.appendChild(row); host.appendChild(g);
  }
  show('detail');
}
$('#detail-start').addEventListener('click',()=>{
  const t = currentTech; if(!t) return;
  if(t.cautionGate && !store.get('caution-'+t.id, false)){ openCaution(t); return; }
  startSession(t, {...currentOpts});
});

/* ---------------- Info pages ---------------- */
function openInfo(id){
  const t = INFO.find(x=>x.id===id);
  $('#info-name').textContent = t.name;
  $('#info-art').innerHTML = `<img src="${ART[t.art]||ART.detail}" alt="">`;
  $('#info-what').textContent = t.what;
  $('#info-why').textContent = t.why;
  $('#info-learn').textContent = t.learn;
  show('info');
}

/* ---------------- Caution gate ---------------- */
let cautionTech = null;
function openCaution(t){
  cautionTech = t;
  $('#caution-title').textContent = t.cautionGate.title;
  $('#caution-text').textContent = t.cautionGate.text;
  $('#caution-alt').classList.toggle('hidden', t.id!=='breathoffire');
  $('#caution-modal').classList.remove('hidden');
}
$('#caution-ok').addEventListener('click',()=>{
  if(cautionTech) store.set('caution-'+cautionTech.id, true);
  $('#caution-modal').classList.add('hidden');
  if(cautionTech) startSession(cautionTech, {...currentOpts});
});
$('#caution-cancel').addEventListener('click',()=>$('#caution-modal').classList.add('hidden'));
$('#caution-alt').addEventListener('click',()=>{
  if(cautionTech) store.set('caution-'+cautionTech.id, true);
  $('#caution-modal').classList.add('hidden');
  startSession(LDB_TECH, {});
});
const LDB_TECH = { id:'ldb', name:'Long Deep Breathing', art:'neutral' };

/* ---------------- Audio (soft Web Audio bells) ---------------- */
let AC = null, soundOn = store.get('sound', true);
function audio(){ if(!AC){ try{ AC = new (window.AudioContext||window.webkitAudioContext)(); }catch(e){} } if(AC && AC.state==='suspended') AC.resume(); return AC; }
function bell(freq, dur, gain){
  if(!soundOn) return; const ac = audio(); if(!ac) return;
  freq = freq||528; dur = dur||1.1; gain = gain||0.055;
  const t0 = ac.currentTime;
  [[1,1],[2.76,0.32],[5.4,0.1]].forEach(([m,g])=>{
    const o = ac.createOscillator(), gn = ac.createGain();
    o.type='sine'; o.frequency.value = freq*m;
    gn.gain.setValueAtTime(0, t0);
    gn.gain.linearRampToValueAtTime(gain*g, t0+0.015);
    gn.gain.exponentialRampToValueAtTime(0.0001, t0+dur);
    o.connect(gn).connect(ac.destination); o.start(t0); o.stop(t0+dur+0.05);
  });
}
function chime(){ bell(396, 0.8, 0.04); }
function paintSoundToggle(){ $('#sound-toggle').innerHTML = icon(soundOn? 'bell':'belloff'); $('#sound-toggle').classList.toggle('off', !soundOn); }
$('#sound-toggle').addEventListener('click',()=>{
  soundOn = !soundOn; store.set('sound', soundOn); paintSoundToggle();
  pokeChrome();
  if(soundOn) chime();
});

/* ---------------- Voice guidance (U4) — Web Speech API ----------------
   Spoken phase cues for eyes-closed practice. Gracefully silent where
   speechSynthesis is unavailable. A recorded voice track is a later step. */
let voiceOn = store.get('voice', true);
const Voice = {
  ok: ('speechSynthesis' in window),
  voice: null,
  pick(){
    if(!this.ok || this.voice) return;
    const vs = speechSynthesis.getVoices();
    this.voice = vs.find(v=>/^en[-_]IN/i.test(v.lang)) || vs.find(v=>/^en[-_]GB/i.test(v.lang)) || vs.find(v=>/^en/i.test(v.lang)) || vs[0] || null;
  },
  say(text, opts){
    if(!voiceOn || !this.ok || !text) return;
    try{
      this.pick();
      const u = new SpeechSynthesisUtterance(text);
      if(this.voice) u.voice = this.voice;
      u.rate = (opts && opts.rate) || 0.92; u.pitch = 1.0;
      u.volume = (opts && opts.volume != null) ? opts.volume : 1;
      if(opts && opts.interrupt) speechSynthesis.cancel();
      speechSynthesis.speak(u);
    }catch(e){}
  },
  stop(){ if(this.ok){ try{ speechSynthesis.cancel(); }catch(e){} } }
};
if(Voice.ok){ try{ speechSynthesis.getVoices(); speechSynthesis.onvoiceschanged = ()=>Voice.pick(); }catch(e){} }
function paintVoiceToggle(){ $('#voice-toggle').innerHTML = icon(voiceOn? 'mic':'micoff'); $('#voice-toggle').classList.toggle('off', !voiceOn); }
$('#voice-toggle').addEventListener('click',()=>{
  voiceOn = !voiceOn; store.set('voice', voiceOn); paintVoiceToggle(); pokeChrome();
  if(voiceOn) Voice.say('Voice guidance on'); else Voice.stop();
});

/* ---------------- Session engine — ONE breath clock (U2) ----------------
   Factories declare a target level via api.setFigure(raw). The engine eases
   SE.level toward it every RAF frame (exponential damping) and drives the
   rig fill, aura, warmth and particle emission from that single value and
   its derivative. No per-technique visual clocks. */
const SE = {
  active:false, plan:null, tech:null, raf:0, t0:0, paused:false, pauseStart:0, pausedTotal:0,
  lastPhase:'', wakeLock:null, level:0, target:0, dLevel:0, auraBoost:0,
  lastFrame:0, sessionSec:0, autoPaused:false, glowOverride:{}
};
function setPill(text, gold){ const p=$('#phase-pill'); if(p.textContent!==text) p.textContent=text; p.classList.toggle('gold', !!gold); }
function setCue(main, sub){
  const m = $('#cue-main'), s = $('#cue-sub');
  if(m.innerHTML !== (main||'')) m.innerHTML = main||'';
  if(s.innerHTML !== (sub||'')) s.innerHTML = sub||'';
}
function setProgress(f){ const v=(Math.max(0,Math.min(1,f))*100).toFixed(1)+'%';
  $('#hairline-fill').style.width = v; }
function setRoundLabel(t){ const el=$('#round-label'); if(el.textContent!==(t||'')) el.textContent=t||''; }
function phaseChanged(name){ if(SE.lastPhase!==name){ SE.lastPhase=name; } }

/* The rig is mounted once; per-technique poses are set in startSession. */
let rigReady = false;
function mountRig(){
  if(rigReady || !window.Rig) return;
  Rig.mount($('#rig-host')); rigReady = true;
}
function setFigureArt(tech){
  mountRig(); if(!rigReady) return;
  Rig.reset();
  Rig.setPose(tech.id==='satkriya' ? 'rock' : 'lotus');
  FX.anchors = Rig.anchors();
}

/* ---------------- Particles with a source (U3) ----------------
   One canvas pool. Emitters sit ON the body (anchors from the rig):
   inhale draws gold motes up from the navel to the heart; at high fill the
   crown sheds light; exhale releases a soft burst that drifts down/out.
   No random-position DOM bubbles. */
const FX = {
  cv:null, ctx:null, W:0, H:0, parts:[], rings:[], anchors:null, emitAcc:0, moteAcc:0, rgb:'240,190,70',
  setTint(t){ this.rgb = t==='aqua' ? '110,175,155' : '240,190,70'; },
  setAnchors(a){ this.anchors = a; },
  ring(anchorName){
    const A = this.anchors; if(!A || !A[anchorName] || !this.W) return;
    this.rings.push({x: A[anchorName].x*this.W, y: A[anchorName].y*this.H, r: 9, a: .65});
  },
  emitAt(frac, n, dirY){
    if(!this.W) return;
    for(let i=0;i<n;i++)
      this.spawn(frac.x*this.W + (Math.random()-.5)*16, frac.y*this.H + (Math.random()-.5)*6,
        (Math.random()-.5)*6, (dirY||-1)*(9+Math.random()*11), 1.1+Math.random()*.8, 1.2+Math.random()*1.6, .5);
  },
  init(){
    this.cv = $('#fx-canvas'); if(!this.cv) return;
    this.ctx = this.cv.getContext('2d');
    const fit = ()=>{ const r = this.cv.getBoundingClientRect(); const d = Math.min(2, window.devicePixelRatio||1);
      this.W = r.width; this.H = r.height; this.cv.width = r.width*d; this.cv.height = r.height*d;
      if(this.ctx) this.ctx.setTransform(d,0,0,d,0,0); };
    fit(); window.addEventListener('resize', fit);
  },
  spawn(x, y, vx, vy, life, size, alpha){
    if(this.parts.length > 170) return;
    this.parts.push({x,y,vx,vy,life,max:life,size,alpha});
  },
  step(dt, level, dLevel){
    if(!this.ctx || REDUCED) return;
    const ctx = this.ctx, W = this.W, H = this.H; if(!W) return;
    ctx.clearRect(0,0,W,H);
    const A = this.anchors || {navel:{x:.5,y:.68}, heart:{x:.5,y:.47}, crown:{x:.5,y:.08}};
    const P = f => ({x: f.x*W, y: f.y*H});
    // ambient motes — sparse, slow, scene-baked feel
    this.moteAcc += dt*1.4;
    while(this.moteAcc > 1){ this.moteAcc -= 1;
      this.spawn(Math.random()*W, H*(0.25+Math.random()*0.7), (Math.random()-.5)*3, -4-Math.random()*5, 3.5+Math.random()*2.5, 1+Math.random()*1.4, .16); }
    // breath-driven emission from the body
    if(dLevel > 0.003){ // inhaling — motes rise navel -> heart -> crown
      this.emitAcc += dt * 46 * Math.min(1, dLevel*3.2);
      const from = level < .55 ? P(A.navel) : P(A.heart);
      while(this.emitAcc > 1){ this.emitAcc -= 1;
        this.spawn(from.x + (Math.random()-.5)*26, from.y + (Math.random()-.5)*10,
          (Math.random()-.5)*7, -14-Math.random()*16, 1.6+Math.random()*1.2, 1.4+Math.random()*2, .5); }
    } else if(dLevel < -0.01){ // exhaling — a soft burst off the heart, dispersing
      this.emitAcc += dt * 60 * Math.min(1, -dLevel*2.6);
      const from = P(A.heart);
      while(this.emitAcc > 1){ this.emitAcc -= 1;
        const a = Math.random()*Math.PI*2, sp = 8+Math.random()*20;
        this.spawn(from.x, from.y, Math.cos(a)*sp, Math.abs(Math.sin(a))*sp*.5 + 6, 1.1+Math.random()*.9, 1.2+Math.random()*1.8, .42); }
    }
    if(level > .86){ // crown light at near-full fill
      const c = P(A.crown);
      if(Math.random() < dt*9) this.spawn(c.x + (Math.random()-.5)*10, c.y, (Math.random()-.5)*5, -18-Math.random()*12, 1.4+Math.random(), 1.3+Math.random()*1.6, .55);
    }
    // expanding rings (e.g. Breath of Fire navel ripples, emitted by the body)
    this.rings = this.rings.filter(r => (r.a -= dt*.8) > 0);
    for(const r of this.rings){ r.r += 52*dt;
      ctx.beginPath(); ctx.arc(r.x, r.y, r.r, 0, 6.2832);
      ctx.strokeStyle = `rgba(${this.rgb},${(r.a*.8).toFixed(3)})`; ctx.lineWidth = 2; ctx.stroke(); }
    // integrate + draw
    this.parts = this.parts.filter(p => (p.life -= dt) > 0);
    for(const p of this.parts){
      p.x += p.vx*dt; p.y += p.vy*dt; p.vy -= 2.2*dt;
      const f = p.life/p.max, a = p.alpha * Math.min(1, f*2.4);
      ctx.beginPath(); ctx.arc(p.x, p.y, p.size, 0, 6.2832);
      ctx.fillStyle = `rgba(${this.rgb},${a.toFixed(3)})`; ctx.fill();
    }
  },
  clear(){ if(this.ctx) this.ctx.clearRect(0,0,this.W,this.H); this.parts = []; this.rings = []; }
};

/* aura + warmth from the same clock */
function updateAura(prog){
  const e = Math.max(SE.level||0, SE.auraBoost||0);
  if(rigReady){ Rig.setAura(Math.max(e, prog*.35)); }
  const warm = $('#warmth');
  if(warm) warm.style.opacity = Math.min(.5, prog*.34 + e*.12).toFixed(3);
  SE.auraBoost = (SE.auraBoost||0) * .94;
}
function resetAura(){
  const warm = $('#warmth'); if(warm) warm.style.opacity = 0;
  const rh = $('#rig-host'); if(rh) rh.style.transform = '';
  if(rigReady){ Rig.reset(); }
  FX.clear(); FX.setTint('gold');
  SE.level = 0; SE.target = 0; SE.dLevel = 0; SE.auraBoost = 0;
}

/* ---------------- Immersive chrome (U5) ---------------- */
let chromeTimer = 0;
function pokeChrome(){
  const v = $('#view-session'); if(!v) return;
  v.classList.remove('chrome-hidden');
  clearTimeout(chromeTimer);
  chromeTimer = setTimeout(()=>{ if(SE.active && !SE.paused) v.classList.add('chrome-hidden'); }, 3200);
}
$('#view-session').addEventListener('pointerdown', pokeChrome);

/* ---------------- Visibility pause (U7) ----------------
   Locking the screen or switching apps pauses the practice instead of
   letting wall-clock time silently complete it in a pocket. */
document.addEventListener('visibilitychange', ()=>{
  if(document.hidden && SE.active && !SE.paused){
    SE.paused = true; SE.autoPaused = true; SE.pauseStart = performance.now();
    $('#pause-glyph').innerHTML = icon('play');
    Voice.stop();
  }
});

function startSession(tech, opts){
  stopSession(false);
  audio(); // unlock on user gesture
  SE.tech = tech; SE.active = true; SE.paused=false; SE.autoPaused=false; SE.pausedTotal=0; SE.lastPhase='';
  SE.sessionSec = 0; SE.glowOverride = {};
  $('#session-name').textContent = tech.name;
  $('#complete-overlay').classList.add('hidden');
  $('#pause-glyph').innerHTML = icon('pause');
  paintSoundToggle(); paintVoiceToggle();
  setFigureArt(tech);
  $('#scene-ui').innerHTML=''; $('#scene-back').innerHTML='';
  const factory = FACTORIES[tech.id];
  SE.plan = factory(opts, api);
  SE.plan.setup && SE.plan.setup();
  show('session');
  pokeChrome();
  SE.t0 = performance.now(); SE.lastFrame = SE.t0;
  if(navigator.wakeLock){ navigator.wakeLock.request('screen').then(w=>SE.wakeLock=w).catch(()=>{}); }
  const loop = (now)=>{
    if(!SE.active) return;
    const dt = Math.min(0.05, (now - SE.lastFrame)/1000 || 0.016); SE.lastFrame = now;
    if(!SE.paused){
      const el = (now - SE.t0 - SE.pausedTotal)/1000;
      SE.sessionSec = el;
      const p = SE.plan;
      const total = p.total();
      $('#session-clock').textContent = total===Infinity ? fmt(el) : fmt(Math.max(0, total-el));
      p.tick(el);
      // one breath clock: ease the level, drive rig + aura + particles from it
      const prev = SE.level;
      const lambda = REDUCED ? 14 : 6.5;
      SE.level += (SE.target - SE.level) * Math.min(1, dt*lambda);
      if(Math.abs(SE.target - SE.level) < 0.0015) SE.level = SE.target;
      SE.dLevel = dt > 0 ? (SE.level - prev)/dt : 0;
      if(rigReady){
        Rig.setFill(SE.level);
        const nowMs = performance.now();
        if(nowMs - (SE.glowOverride.heart||0) > 150) Rig.setGlow('heart', Math.max(0, SE.level*.85));
        if(nowMs - (SE.glowOverride.crown||0) > 150) Rig.setGlow('crown', Math.max(0, (SE.level-.55)*1.6));
      }
      const prog = p.progress(el);
      setProgress(prog);
      updateAura(prog);
      FX.step(dt, SE.level, SE.dLevel);
      if(p.isDone(el)){ finishSession(); return; }
    }
    SE.raf = requestAnimationFrame(loop);
  };
  SE.raf = requestAnimationFrame(loop);
}
function stopSession(resetView=true){
  SE.active=false; cancelAnimationFrame(SE.raf);
  Voice.stop();
  resetAura();
  clearTimeout(chromeTimer);
  $('#view-session').classList.remove('chrome-hidden');
  if(SE.wakeLock){ try{ SE.wakeLock.release(); }catch(e){} SE.wakeLock=null; }
  if(resetView) show('home');
}
function finishSession(){
  const stats = SE.plan.stats ? SE.plan.stats() : '';
  const tech = SE.tech, secs = Math.round(SE.sessionSec);
  stopSession(false);
  bell(528, 1.6, 0.06);
  Voice.say('Namaste. Thank you for this beautiful experience.');
  if(tech && tech.id !== 'ldb') logHistory({tech: tech.id, name: tech.name, seconds: secs, at: Date.now()});
  $('#complete-stats').textContent = stats;
  $('#complete-overlay').classList.remove('hidden');
  show('session');
}
function setPaused(paused){
  if(!SE.active) return;
  if(paused && !SE.paused){ SE.paused = true; SE.pauseStart = performance.now(); Voice.stop(); }
  else if(!paused && SE.paused){ SE.pausedTotal += performance.now()-SE.pauseStart; SE.paused=false; SE.autoPaused=false; }
  $('#pause-glyph').innerHTML = icon(SE.paused? 'play':'pause');
  pokeChrome();
}
$('#pause-btn').addEventListener('click',()=>setPaused(!SE.paused));
$('#end-btn').addEventListener('click',()=>stopSession(true));
$('#session-back').addEventListener('click',()=>stopSession(true));
$('#complete-done').addEventListener('click',()=>{ $('#complete-overlay').classList.add('hidden'); show('home'); });

/* shared helpers for factories */
const api = {
  setPill, setCue, setRoundLabel, bell, chime,
  speak(text, opts){ Voice.say(text, opts); },
  setFigure(v){ SE.target = Math.max(0, Math.min(1, v)); },
  setAura(v){ SE.auraBoost = Math.max(SE.auraBoost||0, v); },
  rig: { // null-safe rig controls for factories; a glow point a factory drives
         // every frame is marked fresh so the engine's defaults don't fight it
    setGlow(n,v){ SE.glowOverride[n] = performance.now(); if(rigReady) Rig.setGlow(n,v); },
    setHands(t,o){ if(rigReady) Rig.setHands(t,o); },
    setTilt(d){ if(rigReady) Rig.setTilt(d); },
    setPulse(s){ if(rigReady) Rig.setPulse(s); },
    setPose(p){ if(rigReady){ Rig.setPose(p); FX.anchors = Rig.anchors(); } }
  },
  setRigScale(s, tyPct){ const h = $('#rig-host'); if(!h) return;
    h.style.transformOrigin = '50% 100%';
    h.style.transform = `translateY(${tyPct||0}%) scale(${s})`; },
  fx: {
    setTint(t){ FX.setTint(t); },
    setAnchors(a){ FX.setAnchors(a); },
    emitAt(f, n, d){ FX.emitAt(f, n, d); },
    ring(a){ FX.ring(a); }
  },
  el(html){ const d=document.createElement('div'); d.innerHTML=html; return d.firstElementChild; },
  scene(html){ const z=$('#scene-ui'); z.innerHTML=html; return z; },
  sceneBack(html){ const z=$('#scene-back'); z.innerHTML=html; return z; }
};
/* A plan: { setup(), tick(el), total(), progress(el), isDone(el), stats() } */
function timedPlan(totalSec, tickFn, statsFn){
  return { total:()=>totalSec, progress:el=>el/totalSec, isDone:el=>el>=totalSec, tick:tickFn, stats:statsFn||(()=> '') };
}

/* ================= FACTORIES ================= */
const FACTORIES = {};
const polar = (cx, cy, r, deg)=>{ const a = deg*Math.PI/180; return [cx + r*Math.cos(a), cy + r*Math.sin(a)]; };

/* ---------- 8 Stroke Breath — staircase INSIDE the scene (U2) ---------- */
FACTORIES.eightstroke = function(opts, api){
  const total = opts.minutes*60, SETTLE = 15, FIN = 11, CYCLE = 11.2, IN = 7.2;
  let bars = [], orb=null, line=null, swoosh=null, lastStroke = -1, lastPhase = '', rounds = 0;
  const spoken = new Set();
  const speakOnce = (k, t)=>{ if(!spoken.has(k)){ spoken.add(k); api.speak(t); } };
  const BX = i => 34 + i*42.5, BH = i => 16 + i*6.6, BASE = 104, CROWN = {x:200, y:128};
  return {
    setup(){
      api.setRigScale(0.86, 4);
      // particle anchors corrected for the scaled rig (origin: bottom centre)
      api.fx.setAnchors({ navel:{x:.5,y:.766}, heart:{x:.5,y:.583}, crown:{x:.5,y:.231} });
      let barsSVG = '';
      for(let i=0;i<8;i++){
        barsSVG += `<g class="sc-bar" data-i="${i}">
          <rect x="${BX(i)}" y="${BASE-BH(i)}" width="30" height="${BH(i)}" rx="6" fill="#D8CBBB"/>
          <rect class="bar-fill" x="${BX(i)}" y="${BASE}" width="30" height="0" rx="6" fill="url(#barGold)"/>
          <text x="${BX(i)+15}" y="${BASE-BH(i)-7}" text-anchor="middle" font-size="12.5" font-weight="600" fill="#8A7D68">${i+1}</text></g>`;
      }
      const z = api.scene(`<svg viewBox="0 0 400 440" style="position:absolute;inset:0;width:100%;height:100%">
        <defs><linearGradient id="barGold" x1="0" y1="1" x2="0" y2="0">
          <stop offset="0" stop-color="#DEAD2D"/><stop offset="1" stop-color="#F0C75E"/></linearGradient>
          <radialGradient id="orbG"><stop offset="0" stop-color="#FFF3B0"/><stop offset=".55" stop-color="#F5B921"/><stop offset="1" stop-color="#DEAD2D"/></radialGradient></defs>
        ${barsSVG}
        <path id="sc-swoosh" d="M14 118 Q 200 84 386 112" fill="none" stroke="#DEAD2D" stroke-width="5" stroke-linecap="round" pathLength="100" stroke-dasharray="0 100" opacity=".85"/>
        <line id="sc-line" x1="200" y1="40" x2="${CROWN.x}" y2="${CROWN.y}" stroke="#B8860B" stroke-width="1.4" stroke-dasharray="3 4" opacity=".8"/>
        <circle id="sc-orb" r="9.5" fill="url(#orbG)" stroke="#FFF7DD" stroke-width="2" cx="49" cy="${BASE-BH(0)-8}"/>
      </svg>`);
      bars = [...z.querySelectorAll('.sc-bar')].map(g=>({ fill: g.querySelector('.bar-fill'), num: g.querySelector('text'), h: +g.querySelector('rect').getAttribute('height') }));
      orb = z.querySelector('#sc-orb'); line = z.querySelector('#sc-line'); swoosh = z.querySelector('#sc-swoosh');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${opts.minutes} minutes · ${rounds} rounds`,
    tick(el){
      const setBars = f => bars.forEach((b,i)=>{
        const v = Math.max(0, Math.min(1, f*8 - i));
        const h = v * b.h;
        b.fill.setAttribute('y', BASE - h); b.fill.setAttribute('height', h);
        b.num.setAttribute('fill', v>0 ? '#B8860B' : '#8A7D68');
      });
      const setOrb = f => { // ride the staircase tops with the fill
        const pos = Math.max(0, Math.min(7.999, f*8)), i = Math.floor(pos), fr = pos - i;
        const top = idx => BASE - BH(idx);
        const x = BX(i)+15 + (i<7 ? fr*42.5 : 0), y = top(i) + (i<7 ? (top(i+1)-top(i))*fr : 0) - 8;
        orb.setAttribute('cx', x); orb.setAttribute('cy', y);
        line.setAttribute('x1', x); line.setAttribute('y1', y);
        orb.style.opacity = f<=0 ? .35 : 1;
      };
      if(el < SETTLE){
        const ph = (el % 5)/5, lvl = ph<0.5 ? ph*2 : 2-ph*2;
        api.setPill('Settle', false); api.setFigure(lvl*0.85); setBars(0); setOrb(0);
        swoosh.setAttribute('stroke-dasharray','0 100');
        api.setCue('Long, deep breaths — <span class="gold-word">settle in</span>', 'Through the nose · sit tall');
        speakOnce('settle','Settle in. Long, deep breaths.');
        api.setRoundLabel(''); return;
      }
      if(el > total - FIN){
        const f = el-(total-FIN);
        setBars(0); setOrb(0);
        if(f < 2){ api.setPill('Finish', true); api.setFigure(f/2); api.setCue('One last <span class="gold-word">deep breath in</span>',''); speakOnce('fin1','One last deep breath in.'); }
        else if(f < 7){ api.setPill('Hold', true); api.setFigure(1); api.setCue('Hold — <span class="gold-word">roll your shoulders</span> slowly','Skip the hold if it strains — just breathe out'); speakOnce('fin2','Hold. Roll your shoulders slowly.'); }
        else { api.setPill('Release', false); api.setFigure(Math.max(0,1-(f-7)/3)); api.setCue('Let it <span class="gold-word">go</span>','Relax — let the breath be natural'); speakOnce('fin3','Let it go.'); }
        return;
      }
      const ct = (el-SETTLE) % CYCLE; rounds = Math.floor((el-SETTLE)/CYCLE)+1;
      api.setRoundLabel('Round '+rounds);
      if(ct < IN){
        const idx = Math.floor(ct/0.9), frac = (ct - idx*0.9)/0.9;
        const lvl = (idx + Math.min(1, frac*1.4))/8;
        api.setPill('Breathe in', true); api.setFigure(lvl); setBars(lvl); setOrb(lvl);
        swoosh.setAttribute('stroke-dasharray','0 100');
        api.setCue(`Breathe in — <span class="gold-word">stroke ${idx+1}</span>`, 'Through the nose · sit tall');
        if(idx!==lastStroke){ lastStroke=idx; bell(740, .3, .010); }
        if(idx===0 && rounds<=2) api.speak('Breathe in — eight strokes');
        lastPhase='in';
      } else {
        const f = (ct-IN)/4, lvl = 1-f;
        api.setPill('Breathe out', false); api.setFigure(lvl); setBars(lvl); setOrb(lvl);
        swoosh.setAttribute('stroke-dasharray', `${Math.round(f*100)} 100`);
        api.setCue('One <span class="gold-word">long</span> breath out', 'Deep and powerful · through the nose');
        if(lastPhase!=='out'){ lastPhase='out'; chime(); if(rounds<=2) api.speak('One long breath out'); }
        lastStroke=-1;
      }
    }
  };
};

/* ---------- Segmented Breath ---------- */
FACTORIES.segmented = function(opts, api){
  const [inn, out] = opts.ratio.split(':').map(Number);
  const total = opts.minutes*60, SEG = 0.9, SETTLE = 10, CYCLE = (inn+out)*SEG;
  let inSegs=[], outSegs=[], cycles=0, lastDir='';
  const numsHTML = n => Array.from({length:n},(_,i)=>`<span data-n="${i}">${i+1}</span>`).join(' · ');
  function paintNums(node, active){ if(!node) return; node.querySelectorAll('span').forEach(s=>{ s.style.color = (+s.dataset.n===active)? 'var(--gold-deep)' : ''; s.style.fontWeight = (+s.dataset.n===active)? '700':''; }); }
  return {
    setup(){
      const z = api.scene(`<div class="sc-tracks"><div class="tracks">
        <div class="track-row"><span class="track-lab">IN</span><div class="segs" id="segs-in"></div></div>
        <div class="track-row"><span class="track-lab">OUT</span><div class="segs" id="segs-out"></div></div></div></div>`);
      const mk = (host,n,arr)=>{ for(let i=0;i<n;i++){ const s=api.el('<div class="seg"></div>'); host.appendChild(s); arr.push(s);} };
      mk(z.querySelector('#segs-in'), inn, inSegs); mk(z.querySelector('#segs-out'), out, outSegs);
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${opts.minutes} minutes · ${cycles} cycles · ${opts.ratio}`,
    tick(el){
      const paint = (segs, idx, frac) => segs.forEach((s,i)=>{
        s.className = 'seg' + (i<idx ? ' done' : i===idx ? ' on' : '');
        s.style.opacity = i===idx ? (0.45+0.55*Math.min(1,frac/0.72)) : 1;
      });
      if(el < SETTLE){
        const ph=(el%5)/5, lvl = ph<0.5? ph*2 : 2-ph*2;
        api.setPill('Settle', false); api.setFigure(lvl*0.85);
        paint(inSegs,-1,0); paint(outSegs,-1,0);
        api.setCue('Breathe <span class="gold-word">smoothly</span> — settle in','Equal strokes · tiny pause between each');
        if(!lastDir){ lastDir='settle'; api.speak('Settle in. Breathe smoothly.'); }
        return;
      }
      const ct = (el-SETTLE) % CYCLE; cycles = Math.floor((el-SETTLE)/CYCLE)+1;
      api.setRoundLabel('Cycle '+cycles);
      const cueEl = $('#cue-main');
      if(ct < inn*SEG){
        const idx = Math.floor(ct/SEG), frac = (ct-idx*SEG)/SEG;
        api.setPill('Breathe in', true);
        api.setFigure((idx + Math.min(1,frac/0.72))/inn);
        paint(inSegs, idx, frac); paint(outSegs,-1,0);
        if(lastDir!=='in'){ lastDir='in'; cueEl.innerHTML = `<span class="gold-word">In</span> — ${numsHTML(inn)}`; if(cycles<=3) api.speak('In'); }
        paintNums(cueEl, idx);
        $('#cue-sub').textContent = 'Equal strokes · tiny pause between each';
      } else {
        const ct2 = ct - inn*SEG, idx = Math.floor(ct2/SEG), frac = (ct2-idx*SEG)/SEG;
        api.setPill('Breathe out', false);
        api.setFigure(1 - (idx + Math.min(1,frac/0.72))/out);
        paint(inSegs,-1,0); inSegs.forEach(s=>s.className='seg');
        paint(outSegs, idx, frac);
        if(lastDir!=='out'){ lastDir='out'; cueEl.innerHTML = `<span class="gold-word">Out</span> — ${numsHTML(out)}`; if(cycles<=3) api.speak('Out'); }
        paintNums(cueEl, idx);
        $('#cue-sub').textContent = 'Equal strokes · tiny pause between each';
      }
    }
  };
};

/* ---------- Sitali — count ring AROUND the figure (U2) ---------- */
FACTORIES.sitali = function(opts, api){
  const N = opts.breaths, CYCLE = 8, QUIET = 60, total = N*CYCLE + QUIET;
  const R = 158, C = 2*Math.PI*R; let arc=null, numEl=null, lastPhase='', lastEmit=0;
  return {
    setup(){
      api.fx.setTint('aqua');
      const zb = api.sceneBack(`<div class="sc-ringback"><svg viewBox="0 0 400 440" style="width:100%;height:100%">
        <circle cx="200" cy="216" r="${R}" fill="none" stroke="#D8CBBB" stroke-width="7" opacity=".65"/>
        <circle id="sitali-arc" cx="200" cy="216" r="${R}" fill="none" stroke="#7FB8A6" stroke-width="7" stroke-linecap="round"
          stroke-dasharray="0 ${C}" transform="rotate(-90 200 216)"/></svg></div>`);
      arc = zb.querySelector('#sitali-arc');
      const z = api.scene(`<div class="sc-center-num"><div class="ring-num" id="sitali-num">1</div><div class="ring-word">OF ${N} BREATHS</div></div>`);
      numEl = z.querySelector('#sitali-num');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${N} breaths · one quiet minute`,
    tick(el){
      if(el >= N*CYCLE){
        api.setPill('Rest', false); api.setFigure(0.12);
        arc.setAttribute('stroke-dasharray', `${C} 0`);
        numEl.textContent = N;
        api.setCue('Sit <span class="gold-word">quietly</span>', 'Feel the coolness · nothing to do');
        if(lastPhase!=='rest'){ lastPhase='rest'; api.speak('Rest now. Sit quietly.'); }
        api.setRoundLabel(''); return;
      }
      const idx = Math.floor(el/CYCLE), ct = el - idx*CYCLE, inhale = ct < 4;
      const done = idx + ct/CYCLE;
      arc.setAttribute('stroke-dasharray', `${(done/N)*C} ${C}`);
      numEl.textContent = idx+1;
      api.setRoundLabel('');
      if(inhale){
        const f = ct/4; api.setPill('Breathe in', true); api.setFigure(f*0.7);
        api.rig.setTilt(-4*Math.sin(f*Math.PI));
        if(el - lastEmit > 0.14){ lastEmit = el; api.fx.emitAt({x:.5,y:.295}, 2, -1); }
        api.setCue(opts.form==='sitkari' ? '<span class="gold-word">Sip</span> the air in through your teeth'
                                        : '<span class="gold-word">Sip</span> the air in through your curled tongue', 'Feel the coolness · go slowly');
        if(lastPhase!=='in'){ lastPhase='in'; bell(660,.5,.02); if(idx<3) api.speak('Sip the air in'); }
      } else {
        const f = (ct-4)/4; api.setPill('Breathe out', false); api.setFigure((1-f)*0.7);
        api.rig.setTilt(0);
        api.setCue('Close your mouth — <span class="gold-word">out</span> through the nose', 'Feel the coolness · go slowly');
        if(lastPhase!=='out'){ lastPhase='out'; chime(); if(idx<3) api.speak('Out through the nose'); }
      }
    }
  };
};

/* ---------- One-Minute Breath — triple arc AROUND the figure (U2) ---------- */
FACTORIES.oneminute = function(opts, api){
  const L = opts.level, CYCLE = 3*L, total = opts.minutes*60;
  const R = 163, C = 2*Math.PI*R, ARC = C*(112/360), CX = 200, CY = 216;
  let arcs=[], dot=null, numEl=null, wordEl=null, breaths=0, lastPhase='';
  const arcStart = i => -90 + i*120;
  return {
    setup(){
      const zb = api.sceneBack(`<div class="sc-ringback"><svg viewBox="0 0 400 440" style="width:100%;height:100%">
        <defs><linearGradient id="gg2" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#F0C75E"/><stop offset="1" stop-color="#DEAD2D"/></linearGradient></defs>
        ${[0,1,2].map(i=>`<circle class="om-arc" data-i="${i}" cx="${CX}" cy="${CY}" r="${R}" fill="none"
           stroke="${i===1?'#977D28':'url(#gg2)'}" stroke-width="${i===1?8:9}" stroke-linecap="round"
           stroke-dasharray="0 ${C}" transform="rotate(${arcStart(i)+4} ${CX} ${CY})" opacity="${i===2?0.45:1}"/>`).join('')}
        <circle id="om-dot" r="7.5" fill="#DEAD2D" stroke="#fff" stroke-width="2"/>
      </svg></div>`);
      arcs = [...zb.querySelectorAll('.om-arc')]; dot = zb.querySelector('#om-dot');
      const z = api.scene(`<div class="sc-center-num"><div class="ring-num" id="om-num">1</div><div class="ring-word" id="om-word">INHALE</div></div>`);
      numEl = z.querySelector('#om-num'); wordEl = z.querySelector('#om-word');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${opts.minutes} minutes · ${breaths} full breaths · ${L}-${L}-${L}`,
    tick(el){
      const ct = el % CYCLE; breaths = Math.floor(el/CYCLE)+1;
      const phase = ct < L ? 0 : ct < 2*L ? 1 : 2;
      const pt = ct - phase*L, frac = pt/L;
      arcs.forEach((a,i)=>{
        const f = i<phase ? 1 : i===phase ? frac : 0;
        a.setAttribute('stroke-dasharray', `${ARC*f} ${C}`);
      });
      const [dx, dy] = polar(CX, CY, R, arcStart(phase)+4 + frac*112);
      dot.setAttribute('cx', dx); dot.setAttribute('cy', dy);
      numEl.textContent = Math.min(L, Math.floor(pt)+1);
      api.setRoundLabel('Breath '+breaths);
      if(phase===0){
        wordEl.textContent='INHALE'; api.setPill('Breathe in', true); api.setFigure(frac);
        api.setCue('<span class="gold-word">In</span> — smooth and full','Through the nose · seated tall');
      } else if(phase===1){
        wordEl.textContent='HOLD'; api.setPill('Hold', true); api.setFigure(1);
        api.setCue('<span class="gold-word">Hold</span> — soft, no strain', L>=15 ? 'Release the hold any time' : 'Keep the body still and easy');
      } else {
        wordEl.textContent='EXHALE'; api.setPill('Breathe out', false); api.setFigure(1-frac);
        api.setCue('<span class="gold-word">Out</span> — slow and complete','Through the nose · seated tall');
      }
      const pn = ['in','hold','out'][phase];
      if(pn!==lastPhase){ lastPhase=pn; chime(); api.speak(['Inhale','Hold — soft, no strain','Exhale'][phase]); }
    }
  };
};

/* ---------- Breath of Fire (+ Long Deep Breathing fallback) ---------- */
FACTORIES.breathoffire = function(opts, api){
  const pace = opts.pace, REH = 30, WORK = 60, REST = 30, FIN = 24;
  const total = REH + 3*WORK + 2*REST + FIN;
  let counterEl=null, lastCycle=-1, cycles=0, lastSeg='';
  const seg = el => {
    if(el < REH) return ['reh', el, 0];
    let t = el - REH;
    for(let r=1;r<=3;r++){
      if(t < WORK) return ['work', t, r];
      t -= WORK;
      if(r<3){ if(t < REST) return ['rest', t, r]; t -= REST; }
    }
    return ['fin', t, 3];
  };
  return {
    setup(){
      const z = api.scene(`<div class="sc-counter">
        <div class="big-counter" id="bof-count">0</div>
        <div class="counter-sub">breath cycles</div>
        <div class="pace-dots">${[1,2,3].map(p=>`<span class="${p===pace?'on':''}"><i></i>${p} / sec</span>`).join('')}</div></div>`);
      counterEl = z.querySelector('#bof-count');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${cycles} cycles · 3 rounds at ${pace} / sec`,
    tick(el){
      const [name, lt, round] = seg(el);
      const segKey = name+round;
      if(name==='reh'){
        api.setPill('Rehearse — slow', false);
        api.setFigure(0.15 + 0.1*Math.sin(lt*Math.PI));
        api.rig.setGlow('navel', .45 + .3*Math.sin(lt*Math.PI*2));
        api.rig.setPulse(Math.max(0, Math.sin(lt*Math.PI)));
        api.setCue('Rehearsal — <span class="gold-word">feel the navel</span> move','Slow and easy · half a breath per second');
        api.setRoundLabel('Rehearsal'); counterEl.textContent = Math.floor(lt*0.5);
        if(lastSeg!==segKey){ lastSeg=segKey; api.speak('Rehearsal. Feel the navel move — slow and easy.'); }
      } else if(name==='work'){
        const cyc = Math.floor(lt*pace); cycles = (round-1)*WORK*pace + cyc;
        const c = (lt*pace)%1;
        api.setPill('Breath of Fire', true);
        api.setFigure(0.15 + 0.05*Math.sin(el*7));
        api.rig.setGlow('navel', .95);
        api.rig.setPulse(c<0.5? 1-c*2 : (c-0.5)*2);
        if(cyc!==lastCycle){ lastCycle=cyc; api.fx.ring('navel'); }
        counterEl.textContent = cycles;
        api.setCue('<span class="gold-word">Equal in · equal out</span> — powered from the navel','Through the nose · no pauses');
        api.setRoundLabel(`Round ${round} of 3`);
        if(lastSeg!==segKey){ lastSeg=segKey; api.speak(`Round ${round} — Breath of Fire. Equal in, equal out.`); }
      } else if(name==='rest'){
        const ph=(lt%8)/8, lvl = ph<0.5? ph*2 : 2-ph*2;
        api.setPill('Rest — breathe normally', false);
        api.setFigure(lvl*0.8);
        api.rig.setGlow('navel', .2); api.rig.setPulse(0);
        counterEl.textContent = cycles;
        api.setCue('Rest — <span class="gold-word">breathe normally</span>','Let the fire settle');
        api.setRoundLabel(`Rest after round ${round}`);
        if(lastSeg!==segKey){ lastSeg=segKey; api.speak('Rest. Breathe normally.'); }
      } else {
        const b = Math.floor(lt/8)+1, ph=(lt%8)/8, lvl = ph<0.5? ph*2 : 2-ph*2;
        api.setPill('Finish', true); api.setFigure(lvl);
        api.rig.setGlow('navel', .3); api.rig.setPulse(0);
        counterEl.textContent = cycles;
        api.setCue('Three <span class="gold-word">long, deep</span> breaths',`Breath ${Math.min(3,b)} of 3`);
        api.setRoundLabel('');
        if(lastSeg!==segKey){ lastSeg=segKey; api.speak('Finish with three long, deep breaths.'); }
      }
    }
  };
};
FACTORIES.ldb = function(opts, api){
  const total = 180; let n=0, lastPhase='';
  return {
    setup(){ api.scene('<div class="sc-counter"><div class="big-counter" id="ldb-n">0</div><div class="counter-sub">slow breaths</div></div>'); },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>'3 minutes of Long Deep Breathing',
    tick(el){
      const ct = el % 8; n = Math.floor(el/8)+1;
      const e = $('#ldb-n'); if(e) e.textContent = Math.min(n, 22);
      if(ct<4){ api.setPill('Breathe in', true); api.setFigure(ct/4); api.setCue('Breathe in — <span class="gold-word">long and deep</span>','Fill the belly, then the chest');
        if(lastPhase!=='in'){ lastPhase='in'; if(n<=4) api.speak('Breathe in — long and deep'); } }
      else { api.setPill('Breathe out', false); api.setFigure(1-(ct-4)/4); api.setCue('Breathe out — <span class="gold-word">slow and complete</span>','Let everything soften');
        if(lastPhase!=='out'){ lastPhase='out'; if(n<=4) api.speak('Breathe out — slow and complete'); } }
    }
  };
};

/* ---------- Sat Kriya — Rock Pose rig, glow ON the body (U1) ---------- */
FACTORIES.satkriya = function(opts, api){
  const PRAC = opts.minutes*60, FIN = 6, REST = PRAC, total = PRAC + FIN + REST;
  let chips=null, skipRest=false, restBtnShown=false, flips=0, lastSat=null, started=false;
  return {
    setup(){
      const z = api.scene(`<div class="sc-chips"><div class="chips-words"><div class="word-chip" id="chip-sat">SAT</div><div class="word-chip" id="chip-naam">NAAM</div></div></div>`);
      chips = { sat: z.querySelector('#chip-sat'), naam: z.querySelector('#chip-naam') };
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total || skipRest,
    stats:()=>`${opts.minutes} min practice · ${opts.minutes} min rest`,
    tick(el){
      if(el < PRAC){
        if(!started){ started=true; api.speak('Rock Pose. Sit on your heels. Arms overhead, fingers interlaced, index fingers pointing up. Eyes closed, focus at the brow point.'); }
        const c = el % 1.25, sat = c < 0.6;
        chips.sat.classList.toggle('on', sat); chips.naam.classList.toggle('on', !sat);
        // the body carries the teaching: navel flares on SAT, fingertip/crown on NAAM
        api.rig.setGlow('navel', sat? 1 : .3);
        api.rig.setGlow('fingertip', sat? .35 : 1);
        api.rig.setGlow('crown', sat? .3 : .95);
        api.rig.setPulse(sat? 1 : 0.15);
        api.setFigure(sat? .88 : .4);
        if(lastSat !== sat){ lastSat = sat; flips++;
          if(flips <= 6) api.speak(sat? 'Sat' : 'Naam', {interrupt:true, rate:1.05});
          else if(flips % 16 === 1) api.speak('Sat — Naam', {rate:1.0});
        }
        if(!sat) api.setAura(.85);
        api.setPill('Sat Kriya', true);
        api.setCue(sat ? '<span class="gold-word">SAT</span> — pull the navel in and up' : '<span class="gold-word">NAAM</span> — let the belly go',
                   'Eyes closed · focus at the brow point');
        api.setRoundLabel(fmt(PRAC-el)+' of practice left');
      } else if(el < PRAC+FIN){
        chips.sat.classList.remove('on'); chips.naam.classList.remove('on');
        api.rig.setPulse(0.4); api.rig.setGlow('navel', .6);
        api.setPill('Finish', true); api.setFigure(1);
        api.setCue('Breathe in — <span class="gold-word">squeeze</span> from the base of the spine upward','Hold briefly, then let go');
        if(lastSat !== 'fin'){ lastSat='fin'; api.speak('Breathe in. Squeeze from the base of the spine upward. Hold briefly — then let go.'); }
        api.setRoundLabel('');
      } else {
        const rt = el - PRAC - FIN;
        api.setPill('Rest', false);
        api.setFigure(0.1); // rest restores the figure fully (the old 0.82 dimming bug is gone with the photo)
        api.rig.setGlow('navel', 0); api.rig.setGlow('fingertip', .15); api.rig.setGlow('crown', .2); api.rig.setPulse(0);
        chips.sat.style.opacity=.35; chips.naam.style.opacity=.35;
        api.setCue('Rest — <span class="gold-word">at least</span> as long as you practised','Lie on your back · let everything integrate');
        if(lastSat !== 'rest'){ lastSat='rest'; api.speak('Rest now — at least as long as you practised.'); }
        api.setRoundLabel('Rest · '+fmt(REST-rt)+' left');
        if(rt > REST/2 && !restBtnShown){
          restBtnShown = true;
          const z = $('#scene-ui');
          const wrap = api.el('<div style="position:absolute;bottom:3%;left:0;right:0;display:flex;justify-content:center"></div>');
          const b = api.el('<button class="btn-ghost sc-btn">End rest now</button>');
          b.addEventListener('click',()=>{ skipRest=true; });
          wrap.appendChild(b); z.appendChild(wrap);
        }
      }
    }
  };
};

/* ---------- Antar Naad — Kriyaba's hands travel navel -> brow (U1) ---------- */
FACTORIES.antarnaad = function(opts, api){
  const total = opts.minutes*60, CYCLE = 30;
  let mantraEl=null, dotsEl=null, lastSeg='';
  const SYL = { rise:['SA','RE','SA','SA'], ret:['HAR','RE','HAR','HAR'] };
  function mantraHTML(words, active){
    return words.map((w,i)=>`<span class="syl${i===active?' on':''}">${w}</span>`).join(' ');
  }
  const chant = text => { // honours the detail-page mantra option
    if(opts.voice==='silent') return;
    api.speak(text, { interrupt:true, rate:0.8, volume: opts.voice==='whisper' ? 0.35 : 1 });
  };
  return {
    setup(){
      api.sceneBack(`<svg viewBox="0 0 400 440" style="width:100%;height:100%">
        <defs><radialGradient id="moonG"><stop offset="0" stop-color="#F8EBC2"/><stop offset=".62" stop-color="#F3E3BC"/><stop offset="1" stop-color="#F3E3BC" stop-opacity="0"/></radialGradient></defs>
        <circle cx="200" cy="150" r="128" fill="url(#moonG)"/></svg>`);
      const z = api.scene(`<div class="sc-mantra">
        <div class="mantra-line" id="mantra-line"></div>
        <div class="mantra-dots" id="mantra-dots"><i></i><i></i><i></i></div></div>`);
      mantraEl = z.querySelector('#mantra-line'); dotsEl = z.querySelector('#mantra-dots');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${opts.minutes} minutes · ${Math.floor(total/CYCLE)} mantra cycles`,
    tick(el){
      const ct = el % CYCLE, cyc = Math.floor(el/CYCLE)+1;
      api.setRoundLabel('Cycle '+cyc);
      const voiceSub = opts.voice==='silent' ? 'Repeat mentally, in silence' : opts.voice==='whisper' ? 'Whisper the mantra' : 'Chant aloud with the words';
      const dots = rep => [...dotsEl.children].forEach((d,i)=>d.classList.toggle('on', i<rep));
      if(ct < 12){ // rising — SA RE SA SA ×3, hands travel navel -> brow
        const rep = Math.floor(ct/4), syl = Math.floor(ct%4);
        api.rig.setHands(ct/12, 0);
        mantraEl.innerHTML = mantraHTML(SYL.rise, syl); dots(rep + (ct%4>3.6?1:0));
        api.setPill('Rising', true);
        api.setFigure(0.3 + 0.45*(ct/12));
        api.setCue('Palms together — <span class="gold-word">rise</span> slowly', voiceSub+' · your breath stays natural');
        if(lastSeg!=='rise'+cyc){ lastSeg='rise'+cyc; chant('Sa Re Sa Sa'); }
      } else if(ct < 15){ // SA RANG — lotus opens at the brow
        const f = (ct-12)/3;
        api.rig.setHands(1, Math.sin(Math.min(1,f)*Math.PI*0.5));
        api.rig.setGlow('crown', .5 + .5*Math.sin(f*Math.PI));
        mantraEl.innerHTML = '<span class="syl on">SA RANG</span>'; dots(3);
        api.setPill('Lotus', true); api.setFigure(0.85);
        api.setCue('Open like a <span class="gold-word">lotus</span> at your brow', voiceSub);
        if(lastSeg!=='lotus'+cyc){ lastSeg='lotus'+cyc; chant('Sa Rang'); }
      } else if(ct < 27){ // returning — HAR RE HAR HAR ×3
        const lt = ct-15, rep = Math.floor(lt/4), syl = Math.floor(lt%4);
        api.rig.setHands(1 - lt/12, 0.35*(1 - lt/12));
        mantraEl.innerHTML = mantraHTML(SYL.ret, syl); dots(rep);
        api.setPill('Returning', false);
        api.setFigure(0.75 - 0.45*(lt/12));
        api.setCue('Fingers turn down — <span class="gold-word">float</span> back to your navel', voiceSub+' · your breath stays natural');
        if(lastSeg!=='ret'+cyc){ lastSeg='ret'+cyc; chant('Har Re Har Har'); }
      } else { // HAR RANG — settle at the navel
        api.rig.setHands(0, 0);
        api.rig.setGlow('navel', .7);
        mantraEl.innerHTML = '<span class="syl on">HAR RANG</span>'; dots(0);
        api.setPill('Settle', false); api.setFigure(0.3);
        api.setCue('Settle at the <span class="gold-word">navel</span>', 'Your breath stays natural — nothing to count');
        if(lastSeg!=='settle'+cyc){ lastSeg='settle'+cyc; chant('Har Rang'); }
      }
    }
  };
};

/* ---------- Hong-Sau ---------- */
FACTORIES.hongsau = function(opts, api){
  const PREP = opts.prep==='yes' ? 144 : 0, PRAC = opts.minutes*60, END = 18, STILL = 300;
  let phase = PREP? 'prep':'calibrate', phaseStart = 0, taps = [], cycleLen = 5.2;
  let wavePath=null, hongEl=null, sauEl=null, host=null, finished=false, lastSeg='', hsCycles=0;
  function setPhase(p, el){ phase=p; phaseStart=el; SE.lastPhase=''; chime(); }
  return {
    setup(){
      api.scene('<div class="sc-mid" id="hs-host"></div><div class="sc-wave" id="hs-wave-host"></div>');
      host = $('#hs-host');
    },
    total:()=>Infinity,
    progress(el){
      if(phase==='prep') return (el/PREP)*0.12;
      if(phase==='calibrate') return 0.12;
      if(phase==='practice') return 0.12 + 0.68*((el-phaseStart)/PRAC);
      if(phase==='ending') return 0.82;
      return 0.82 + 0.18*((el-phaseStart)/STILL);
    },
    isDone:()=>finished,
    stats:()=>`${opts.minutes} min practice · 5 min stillness`,
    tick(el){
      if(!host) return;
      const lt = el - phaseStart;
      if(phase==='prep'){
        if(host.dataset.m!=='prep'){ host.dataset.m='prep';
          host.innerHTML = `<div><div class="big-counter" id="hs-prep-n">8</div>
            <div class="counter-sub" id="hs-prep-w">INHALE · even-count preparation</div>
            <button class="btn-ghost sc-btn" id="hs-prep-skip">Skip preparation</button></div>`;
          host.querySelector('#hs-prep-skip').addEventListener('click',()=>setPhase('calibrate', el));
          api.speak('Even-count preparation. In for eight, hold for eight, out for eight.');
        }
        const rt = lt % 24, ph = rt<8?0: rt<16?1:2, pt = rt - ph*8;
        const n = host.querySelector('#hs-prep-n'), w = host.querySelector('#hs-prep-w');
        if(n) n.textContent = Math.min(8, Math.floor(pt)+1);
        if(w) w.textContent = ['INHALE','HOLD','EXHALE'][ph]+' · round '+(Math.floor(lt/24)+1)+' of 6';
        api.setFigure(ph===0? pt/8 : ph===1? 1 : 1-pt/8);
        api.setPill('Preparation', ph!==2);
        api.setCue(ph===0? '<span class="gold-word">In</span> — count of eight' : ph===1? '<span class="gold-word">Hold</span> — count of eight' : '<span class="gold-word">Out</span> — count of eight',
                   'Optional preparation · skip it if holds are not for you');
        if(lt >= PREP) setPhase('calibrate', el);
      }
      else if(phase==='calibrate'){
        if(host.dataset.m!=='cal'){ host.dataset.m='cal';
          host.innerHTML = `<div><button class="tap-btn" id="hs-tap">Tap when a breath <b>begins</b></button>
            <div class="counter-sub" id="hs-tap-n" style="margin-top:10px">The app learns your natural pace · 0 of 3 taps</div></div>`;
          host.querySelector('#hs-tap').addEventListener('click',()=>{
            taps.push(el); bell(740,.4,.02);
            const n = host.querySelector('#hs-tap-n');
            if(n) n.textContent = `The app learns your natural pace · ${taps.length} of 3 taps`;
            if(taps.length===3){
              cycleLen = Math.max(2.8, Math.min(9, ((taps[2]-taps[0])/2)));
              setPhase('practice', el);
            }
          });
          api.speak('Breathe naturally — do not control it. Tap the circle as each new breath begins.');
        }
        api.setFigure(0.15 + 0.1*Math.sin(el*1.2));
        api.setPill('Calibration', false);
        api.setCue('Breathe <span class="gold-word">naturally</span> — do not control it','Tap the circle as each new breath begins');
        api.setRoundLabel('');
      }
      else if(phase==='practice'){
        if(host.dataset.m!=='prac'){ host.dataset.m='prac'; host.innerHTML='';
          $('#hs-wave-host').innerHTML = `<div class="wave-wrap"><svg viewBox="0 0 400 110" style="width:100%;height:auto;display:block">
            <path id="hs-wave" fill="none" stroke="#DEAD2D" stroke-width="2.5" stroke-linecap="round"/></svg>
            <div style="display:flex;justify-content:space-between;font-weight:600;font-size:16px;color:var(--brown);padding:0 26px">
              <span id="hs-hong">Hong</span><span id="hs-sau">Sau</span></div></div>`;
          wavePath = $('#hs-wave'); hongEl = $('#hs-hong'); sauEl = $('#hs-sau');
        }
        const IN = cycleLen*0.42, ct = lt % cycleLen, inhale = ct < IN;
        const lvl = inhale ? ct/IN : 1-(ct-IN)/(cycleLen-IN);
        const smooth = lvl*lvl*(3-2*lvl);
        api.setFigure(smooth*0.9);
        if(wavePath){
          let d='';
          for(let x=0;x<=400;x+=10){ const y = 62 - smooth*30 + 5*Math.sin(x/21 + el*1.6); d += (x===0?'M':'L')+x+' '+y.toFixed(1)+' '; }
          wavePath.setAttribute('d', d);
        }
        if(hongEl){ hongEl.style.color = inhale? 'var(--gold-deep)':'var(--taupe)'; sauEl.style.color = inhale? 'var(--taupe)':'var(--gold-deep)'; }
        api.setPill(inhale? 'Hong' : 'Sau', inhale);
        api.setCue(inhale? '<span class="gold-word">Hong</span> — the breath flows in' : '<span class="gold-word">Sau</span> — the breath flows out',
                   'Gaze gently at the point between the eyebrows');
        const cycKey = Math.floor(lt/cycleLen)+':'+(inhale?'i':'o');
        if(cycKey!==lastSeg){ lastSeg=cycKey; if(inhale) hsCycles++;
          if(hsCycles<=4) api.speak(inhale? 'Hong':'Sau'); }
        api.setRoundLabel(fmt(PRAC-lt)+' of practice left');
        if(lt >= PRAC) setPhase('ending', el);
      }
      else if(phase==='ending'){
        if(host.dataset.m!=='end'){ host.dataset.m='end'; host.innerHTML='<div class="counter-sub">One deep breath in — and let it go, three times</div>';
          api.speak('One deep breath in — and let it go. Three times.'); }
        const b = Math.floor(lt/6), ct = lt%6, lvl = ct<3? ct/3 : 1-(ct-3)/3;
        api.setFigure(lvl);
        api.setPill('Ending', true);
        api.setCue('One deep breath in — and <span class="gold-word">let it go</span>', `Breath ${Math.min(3,b+1)} of 3`);
        if(lt >= END) setPhase('stillness', el);
      }
      else if(phase==='stillness'){
        if(host.dataset.m!=='still'){ host.dataset.m='still';
          host.innerHTML = `<div><div class="still-dot"></div>
            <div class="big-counter" id="hs-still-n">${fmt(STILL)}</div>
            <button class="btn-ghost sc-btn" id="hs-still-end">End stillness</button></div>`;
          host.querySelector('#hs-still-end').addEventListener('click',()=>{ finished=true; });
          api.speak('Sit in the stillness.');
        }
        const n = host.querySelector('#hs-still-n'); if(n) n.textContent = fmt(STILL-lt);
        api.setFigure(0.1);
        api.setAura(.5 + .28*Math.sin(el*0.8));
        api.setPill('Stillness', false);
        api.setCue('Sit in the <span class="gold-word">stillness</span>','The after-peace is part of the practice');
        api.setRoundLabel('');
        if(lt >= STILL) finished = true;
      }
    }
  };
};

/* ---------------- Init ---------------- */
FX.init();
paintSoundToggle(); paintVoiceToggle();
renderHome();
restoreFromIDB();
/* Deep links: #/practice/<id> opens a technique, #/go/<id> starts it */
(function(){
  const m = location.hash.match(/^#\/(go|practice)\/(\w+)/);
  if(!m) return;
  const t = TECHNIQUES.find(x=>x.id===m[2]); if(!t) return;
  if(m[1]==='practice'){ openDetail(t.id); return; }
  currentOpts = {}; t.options.forEach(o=>currentOpts[o.key]=o.def);
  if(t.cautionGate && !store.get('caution-'+t.id, false)){ openDetail(t.id); return; }
  startSession(t, {...currentOpts});
})();
