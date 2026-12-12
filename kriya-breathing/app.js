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
async function logHistory(entry){ try{ await idbPut('history', entry); }catch(e){} renderJourney(); renderWeekly(); }

/* ---------------- Panel helpers (2026-12-12) ---------------- */
const KB = ()=> (window.KB_LEARN && typeof window.KB_LEARN==='object') ? window.KB_LEARN : null;
const esc = s => String(s==null?'':s).replace(/[&<>"']/g, c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function dayOfYear(d){ const s = new Date(d.getFullYear(),0,0); return Math.floor((d - s)/864e5); }
function parasOf(x){
  if(!x) return [];
  if(Array.isArray(x)) return x.map(p=>String(p)).filter(p=>p.trim());
  return String(x).split(/\n\s*\n/).map(p=>p.trim()).filter(Boolean);
}
function techById(id){ return TECHNIQUES.find(t=>t.id===id) || null; }
function techName(id){ const t = techById(id); if(t) return t.name; if(id==='silence') return 'Sit in Silence'; if(id==='together') return 'Sit Together'; const i = INFO.find(x=>x.id===id); return i? i.name : id; }
function defaultOptsFor(t){ const o={}; (t.options||[]).forEach(x=>o[x.key]=x.def); return o; }
function saveDiary(entry){
  const d = store.get('diary', []);
  d.unshift({ at: entry.at||Date.now(), techName: entry.techName||'Practice', seconds: entry.seconds||0, note: String(entry.note||'').trim() });
  store.set('diary', d.slice(0,200));
}
/* chunked TTS for Learn Listen (explicit user action — speaks even if session voice is off) */
let ttsChunks = [], ttsIdx = 0;
function chunkText(text){
  const clean = String(text||'').replace(/\s+/g,' ').trim(); if(!clean) return [];
  const parts = clean.match(/[^.!?]+[.!?]+["')\]]*\s*|[^.!?]+$/g) || [clean];
  const out=[]; let cur='';
  for(const p of parts){ if((cur+p).length > 180 && cur){ out.push(cur.trim()); cur=p; } else cur+=p; }
  if(cur.trim()) out.push(cur.trim());
  return out;
}
function speakChunks(text){
  stopChunks();
  if(!('speechSynthesis' in window)) return false;
  ttsChunks = chunkText(text); ttsIdx = 0;
  if(!ttsChunks.length) return false;
  Voice.pick();
  const next = ()=>{
    if(ttsIdx >= ttsChunks.length) return;
    const u = new SpeechSynthesisUtterance(ttsChunks[ttsIdx++]);
    if(Voice.voice) u.voice = Voice.voice;
    u.rate = 0.95; u.pitch = 1.0;
    u.onend = next; u.onerror = next;
    try{ speechSynthesis.speak(u); }catch(e){}
  };
  next();
  return true;
}
function stopChunks(){ ttsChunks=[]; ttsIdx=0; if('speechSynthesis' in window){ try{ speechSynthesis.cancel(); }catch(e){} } }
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
  if(view==='home') renderHomeExtras();
  if(view==='diary'){ renderDiary(); renderPresenceSettings(); }
  if(view==='routines') renderRoutines();
  if(view==='learn') renderLearn();
  if(view==='library') renderLibrary();
  if(view==='together'){ renderTogether(); startTogetherTick(); }
  else stopTogetherTick();
}
document.querySelectorAll('[data-nav]').forEach(b=>b.addEventListener('click',()=>{ stopSession(false); stopSilence(false); cancelRoutine(); cancelGathering(); stopChunks(); show(b.dataset.nav); }));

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
  renderHomeExtras();
}
$('#moon-banner').addEventListener('click',()=>openDetail('antarnaad'));

/* ---------------- Home additions: quote, cards, weekly practice ---------------- */
function renderHomeExtras(){
  const host = $('#home-extras'); if(!host) return;
  host.innerHTML = '';
  // Daily Kriyaba quote (changes at midnight)
  const kb = KB();
  if(kb && Array.isArray(kb.quotes) && kb.quotes.length){
    const q = kb.quotes[dayOfYear(new Date()) % kb.quotes.length];
    if(q && (q.text || q.quote)){
      const card = document.createElement('div'); card.className='card quote-card';
      card.innerHTML = `<div class="quote-cat">${esc(q.category||'Daily guidance')}</div>
        <p class="quote-text">“${esc(q.text||q.quote)}”</p>
        <p class="quote-by">— Kriyaba</p>`;
      host.appendChild(card);
    }
  }
  const cards = [
    { icon:'sparkle', name:'Satsang Library', tag:'Every practice, talk & quiet sit in one place', go:()=>show('library') },
    { icon:'moon', name:'Sit Together', tag:nextSitHomeTag(), go:()=>show('together') },
    { icon:'lotus', name:'Sit in Silence', tag:'Silent sitting with Babaji · 5–60 min', go:()=>openSilence() },
    { icon:'spine', name:'Sadhana routines', tag:'Morning & evening sequences, one tap', go:()=>show('routines') },
    { icon:'jyotimudra', name:'Learn', tag:'A gentle path, lesson by lesson', go:()=>show('learn') },
    { icon:'mahamudra', name:'Your diary', tag:'Reflections from your sittings', go:()=>show('diary') }
  ];
  for(const c of cards){
    const b = document.createElement('button'); b.className='home-card-row';
    b.innerHTML = `<span class="tech-medal">${icon(c.icon)}</span>
      <span class="tech-main"><span class="tech-name">${c.name}</span><br><span class="tech-tag">${c.tag}</span></span>
      <span class="tech-meta">Open →</span>`;
    b.addEventListener('click', c.go);
    host.appendChild(b);
  }
  const wk = document.createElement('div'); wk.id='weekly-host'; host.appendChild(wk);
  renderWeekly();
}
async function renderWeekly(){
  const host = $('#weekly-host'); if(!host) return;
  let rows = [];
  try{ rows = await idbAll('history'); }catch(e){}
  const card = document.createElement('div'); card.className='card weekly-card';
  if(!rows.length){
    card.innerHTML = `<h2 class="card-title">Your week of practice</h2>
      <p class="empty-note">Whenever you are ready, the cushion is waiting.<br>One sitting is enough to begin again.</p>`;
    host.innerHTML=''; host.appendChild(card); return;
  }
  const dayKey = ts => { const d=new Date(ts); return d.getFullYear()+'-'+d.getMonth()+'-'+d.getDate(); };
  const today = new Date(); today.setHours(0,0,0,0);
  const buckets = [];
  for(let i=6;i>=0;i--){ const d=new Date(today); d.setDate(d.getDate()-i); buckets.push({key:dayKey(d.getTime()), lab:'SMTWTFS'[d.getDay()], mins:0, count:0}); }
  const prevKeys = new Set();
  for(let i=13;i>=7;i--){ const d=new Date(today); d.setDate(d.getDate()-i); prevKeys.add(dayKey(d.getTime())); }
  let prevMins=0;
  for(const r of rows){
    const k = dayKey(r.at||0), m = (r.seconds||0)/60;
    const b = buckets.find(x=>x.key===k);
    if(b){ b.mins+=m; b.count++; }
    else if(prevKeys.has(k)) prevMins+=m;
  }
  const lastMins = buckets.reduce((a,b)=>a+b.mins,0);
  const sittings = buckets.reduce((a,b)=>a+b.count,0);
  const avg = lastMins/7;
  let trend;
  if(lastMins===0) trend = 'Whenever you are ready, the cushion is waiting. One sitting is enough to begin again.';
  else if(prevMins===0 || lastMins > prevMins*1.15) trend = `Your practice is deepening — ${sittings} sitting${sittings===1?'':'s'} this week.`;
  else if(lastMins >= prevMins*0.7) trend = `Steady and sincere — ${sittings} sitting${sittings===1?'':'s'} this week.`;
  else trend = 'Whenever you are ready, the cushion is waiting. One sitting is enough to begin again.';
  const max = Math.max(1, ...buckets.map(b=>b.mins));
  card.innerHTML = `<h2 class="card-title">Your week of practice</h2>
    <div class="week-chart">${buckets.map(b=>`<div class="week-col">
      <span class="week-min">${b.mins? Math.round(b.mins):''}</span>
      <div class="week-bar${b.mins?'':' zero'}" style="height:${Math.max(3, Math.round(b.mins/max*62))}px"></div>
      <span class="week-lab">${b.lab}</span></div>`).join('')}</div>
    <p class="weekly-avg">7-day average · ${avg<1? avg.toFixed(1) : Math.round(avg)} min a day</p>
    <p class="trend-line">${esc(trend)}</p>`;
  host.innerHTML=''; host.appendChild(card);
}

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
  $('#detail-posture').innerHTML = postureHTML(t.id);
  const host = $('#detail-options'); host.innerHTML='';
  // Flexible scaling (minute-based techniques)
  if(t.options.some(o=>o.key==='minutes')){
    currentOpts.scale = 'standard';
    const g = document.createElement('div'); g.className='opt-group';
    g.innerHTML = `<div class="opt-label">Length</div>`;
    const row = document.createElement('div'); row.className='opt-row';
    const hint = document.createElement('p'); hint.className='scale-hint';
    const paintHint = ()=>{ hint.textContent = 'This sitting: ' + effectiveMinutes(t, currentOpts) + ' minutes'; };
    for(const c of [{v:'short',t:'Short'},{v:'standard',t:'Standard'},{v:'long',t:'Long'}]){
      const b = document.createElement('button'); b.className='opt-btn'+(c.v==='standard'?' sel':''); b.textContent=c.t;
      b.addEventListener('click',()=>{ currentOpts.scale=c.v; row.querySelectorAll('.opt-btn').forEach(x=>x.classList.remove('sel')); b.classList.add('sel'); paintHint(); });
      row.appendChild(b);
    }
    g.appendChild(row); g.appendChild(hint); host.appendChild(g);
    paintHint();
    g._paintHint = paintHint;
    host._scalePaint = paintHint;
  } else {
    const n = document.createElement('p'); n.className='scale-hint';
    n.textContent = 'Length scaling applies to minute-based practices — choose your count above.';
    host.appendChild(n);
  }
  for(const o of t.options){
    const g = document.createElement('div'); g.className='opt-group';
    g.innerHTML = `<div class="opt-label">${o.label}</div>`;
    const row = document.createElement('div'); row.className='opt-row';
    for(const c of o.choices){
      const b = document.createElement('button'); b.className='opt-btn'+(c.v===o.def?' sel':''); b.textContent=c.t;
      b.addEventListener('click',()=>{ currentOpts[o.key]=c.v; row.querySelectorAll('.opt-btn').forEach(x=>x.classList.remove('sel')); b.classList.add('sel'); if(o.key==='minutes' && host._scalePaint) host._scalePaint(); });
      row.appendChild(b);
    }
    g.appendChild(row); host.appendChild(g);
  }
  show('detail');
}
/* Posture & preparation (panel J3) */
const POSTURE = {
  sitali:'Curl the tongue gently into a tube (or rest it behind the teeth for Sitkari). Keep the jaw and shoulders soft; the sip should feel cool, never forced.',
  segmented:'Rest the hands in the lap, palms up or in a comfortable mudra. Let the strokes be even and unhurried — the tiny pause between strokes is a suspension, not a hold.',
  eightstroke:'Sit tall with the chest open. Count the eight strokes quietly to yourself; keep the final exhale deep but never strained.',
  antarnaad:'Sit tall with the palms together at the navel to begin. Let the shoulders stay soft as the hands rise; rest them in the lap for a cycle whenever they tire.',
  satkriya:'Rock Pose: kneel and sit on your heels, with a cushion under the ankles if the knees complain. Arms overhead hugging the ears, fingers interlaced, index fingers pointing up. Eyes closed, focus at the brow point.',
  oneminute:'Sit very tall and still. The hold must always feel soft — release it early the moment it strains. Stillness matters more than the count.',
  breathoffire:'Sit tall, chest slightly lifted. The navel does the work — practise the gentle rehearsal first and keep the face and shoulders relaxed.',
  hongsau:'Sit erect with the spine straight, eyes closed, gaze gently lifted to the point between the eyebrows. Hands rest in the lap, palms upturned. Do not control the breath — only watch it.'
};
function postureHTML(id){
  return `<p>Sit tall, spine straight but not rigid. Hands rest in the lap or in a comfortable mudra, chin slightly tucked, shoulders soft. Take a moment to settle before you begin.</p>
    <p>${esc(POSTURE[id]||'Sit comfortably tall, breathe naturally, and let the body be at ease.')}</p>
    <p>Kindness first: skip any breath hold if you are pregnant, have high blood pressure, or feel dizzy — and stop any practice that does not feel right.</p>`;
}
/* Flexible scaling */
function effectiveMinutes(t, opts){
  const m = (opts && opts.minutes) || 0;
  if(!m) return m;
  const s = (opts && opts.scale) || 'standard';
  if(s==='short') return Math.max(2, Math.round(m*0.5));
  if(s==='long') return Math.min(45, Math.round(m*1.5));
  return m;
}
function effectiveOpts(t, opts){
  const o = {...opts};
  if(t && t.options && t.options.some(x=>x.key==='minutes') && o.minutes) o.minutes = effectiveMinutes(t, o);
  return o;
}
$('#detail-start').addEventListener('click',()=>{
  const t = currentTech; if(!t) return;
  if(t.cautionGate && !store.get('caution-'+t.id, false)){ openCaution(t); return; }
  startSession(t, effectiveOpts(t, currentOpts));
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
  if(ROUTINE.pendingCaution){ ROUTINE.pendingCaution=false; startRoutineSegment(); return; }
  if(cautionTech) startSession(cautionTech, effectiveOpts(cautionTech, currentOpts));
});
$('#caution-cancel').addEventListener('click',()=>{ $('#caution-modal').classList.add('hidden'); if(ROUTINE.pendingCaution){ ROUTINE.pendingCaution=false; cancelRoutine(); show('routines'); } });
$('#caution-alt').addEventListener('click',()=>{
  if(cautionTech) store.set('caution-'+cautionTech.id, true);
  $('#caution-modal').classList.add('hidden');
  ROUTINE.pendingCaution=false; cancelRoutine();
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
  SE.sessionSec = 0; SE.glowOverride = {}; SE.clockStarted = false;
  clearTimeout(SE.darshanTimer); $('#darshan-overlay').classList.add('hidden');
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
  if(navigator.wakeLock){ navigator.wakeLock.request('screen').then(w=>SE.wakeLock=w).catch(()=>{}); }
  // Presence ritual: darshan before the plan clock starts (skipped for later routine segments)
  if(opts && opts._skipDarshan){ beginSessionClock(); return; }
  $('#darshan-emblem').src = ART.emblem;
  $('#darshan-overlay').classList.remove('hidden');
  bell(396, 1.4, 0.05);
  Voice.say('Babaji, be with me in this practice. Let this sitting be an offering.');
  SE.darshanTimer = setTimeout(dismissDarshan, 5000);
}
function dismissDarshan(){
  if(!SE.active) return;
  clearTimeout(SE.darshanTimer);
  $('#darshan-overlay').classList.add('hidden');
  beginSessionClock();
}
$('#darshan-overlay').addEventListener('click', dismissDarshan);
function beginSessionClock(){
  if(!SE.active || SE.clockStarted) return;
  SE.clockStarted = true;
  SE.t0 = performance.now(); SE.lastFrame = SE.t0;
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
  SE.active=false; SE.clockStarted=false; cancelAnimationFrame(SE.raf);
  clearTimeout(SE.darshanTimer);
  const d = $('#darshan-overlay'); if(d) d.classList.add('hidden');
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
  if(tech && tech.id !== 'ldb') logHistory({tech: tech.id, name: tech.name, seconds: secs, at: Date.now()});
  // Routine chain: transition to the next segment instead of completing
  if(ROUTINE.active){
    ROUTINE.elapsedSec += secs;
    if(ROUTINE.idx < ROUTINE.segments.length-1){
      bell(528, 1.4, 0.055);
      ROUTINE.idx++;
      const next = ROUTINE.segments[ROUTINE.idx];
      $('#transition-title').textContent = 'Next: ' + segmentName(next);
      $('#transition-text').textContent = `Segment ${ROUTINE.idx+1} of ${ROUTINE.segments.length} in ${ROUTINE.name}. Rest a moment — it begins shortly.`;
      show('session');
      $('#routine-transition').classList.remove('hidden');
      ROUTINE.timer = setTimeout(()=>{ $('#routine-transition').classList.add('hidden'); startRoutineSegment(); }, 3000);
      return;
    }
    const rName = ROUTINE.name, rSecs = ROUTINE.elapsedSec;
    ROUTINE.active = false;
    showComplete({ techName: rName, seconds: rSecs, stats: `${rName} · ${Math.round(rSecs/60)} minutes · ${ROUTINE.segments.length} segments` });
    return;
  }
  showComplete({ techName: tech? tech.name : 'Practice', seconds: secs, stats });
}
let pendingReflect = null;
function showComplete(o){
  bell(528, 1.6, 0.06);
  Voice.say('May the fruits of this practice bless all beings. Namaste.');
  Voice.say('Thank you for this beautiful experience.');
  $('#complete-dedication').textContent = 'May the fruits of this practice bless all beings. Namaste.';
  $('#complete-stats').textContent = o.stats||'';
  pendingReflect = { techName: o.techName||'Practice', seconds: o.seconds||0 };
  $('#reflect-text').value=''; $('#reflect-saved').classList.add('hidden');
  show('session');
  $('#complete-overlay').classList.remove('hidden');
}
$('#reflect-save').addEventListener('click',()=>{
  const note = $('#reflect-text').value.trim();
  if(!note){ $('#reflect-text').focus(); return; }
  saveDiary({ techName: pendingReflect? pendingReflect.techName : 'Practice', seconds: pendingReflect? pendingReflect.seconds : 0, note });
  $('#reflect-saved').classList.remove('hidden');
});
function setPaused(paused){
  if(!SE.active) return;
  if(paused && !SE.paused){ SE.paused = true; SE.pauseStart = performance.now(); Voice.stop(); }
  else if(!paused && SE.paused){ SE.pausedTotal += performance.now()-SE.pauseStart; SE.paused=false; SE.autoPaused=false; }
  $('#pause-glyph').innerHTML = icon(SE.paused? 'play':'pause');
  pokeChrome();
}
$('#pause-btn').addEventListener('click',()=>setPaused(!SE.paused));
$('#end-btn').addEventListener('click',()=>{ cancelRoutine(); stopSession(true); });
$('#session-back').addEventListener('click',()=>{ cancelRoutine(); stopSession(true); });
$('#complete-done').addEventListener('click',()=>{ $('#complete-overlay').classList.add('hidden'); show('home'); });
$('#transition-end').addEventListener('click',()=>{ cancelRoutine(); $('#routine-transition').classList.add('hidden'); show('routines'); });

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

/* ================= Sit in Silence ================= */
const SIL = { active:false, durSec:600, t0:0, paused:false, pauseStart:0, pausedTotal:0, timer:0, wakeLock:null, segmentMode:false, autoPaused:false,
  theme:null, presetMin:null, together:false, endAtMs:0, joinedAtMs:0, sitLabel:'' };
function silenceMinutes(){ return store.get('silence-min', 10); }
function openSilence(theme){
  SIL.segmentMode = false; SIL.together = false;
  SIL.theme = theme || null;
  SIL.presetMin = theme ? theme.minutes : null;
  $('#silence-emblem').src = ART.emblem;
  const themeBox = $('#silence-theme-box');
  if(theme){
    $('#silence-theme-name').textContent = 'Silent sit · ' + theme.name;
    $('#silence-theme-text').textContent = theme.line;
    themeBox.classList.remove('hidden');
  } else themeBox.classList.add('hidden');
  const host = $('#silence-chips'); host.innerHTML='';
  const chosen = SIL.presetMin || silenceMinutes();
  for(const m of [5,10,15,20,30,45,60]){
    const b = document.createElement('button'); b.className='opt-btn'+(m===chosen?' sel':''); b.textContent = m+' min';
    b.addEventListener('click',()=>{ store.set('silence-min', m); SIL.presetMin = m; host.querySelectorAll('.opt-btn').forEach(x=>x.classList.remove('sel')); b.classList.add('sel'); });
    host.appendChild(b);
  }
  $('#silence-setup').classList.remove('hidden');
  $('#silence-timer').classList.add('hidden');
  show('silence');
  if(theme) Voice.say(theme.line);
}
function startSilence(mins, segmentMode, opts){
  audio();
  opts = opts || {};
  SIL.active = true; SIL.segmentMode = !!segmentMode;
  SIL.theme = opts.theme || SIL.theme || null;
  SIL.together = !!opts.together;
  SIL.endAtMs = opts.endAtMs || 0;
  SIL.joinedAtMs = Date.now();
  SIL.sitLabel = opts.sitLabel || '';
  SIL.durSec = SIL.together && SIL.endAtMs ? Math.max(1, Math.round((SIL.endAtMs - Date.now())/1000)) : mins*60;
  SIL.paused=false; SIL.autoPaused=false; SIL.pausedTotal=0;
  SIL.t0 = performance.now();
  $('#silence-stage-img').src = ART.emblem;
  $('#silence-setup').classList.add('hidden');
  $('#silence-timer').classList.remove('hidden');
  $('#silence-pause-glyph').innerHTML = icon('pause');
  $('#silence-pause').style.display = SIL.together ? 'none' : '';
  const themeLine = $('#silence-theme-line');
  if(SIL.together){
    $('#silence-cue').textContent = 'We sit together — one silence, many hearts.';
    themeLine.textContent = 'Shared silence · ' + (SIL.sitLabel ? SIL.sitLabel + ' IST · ' : '') + 'the bell will close our sitting together.';
    themeLine.classList.remove('hidden');
  } else if(SIL.theme){
    $('#silence-cue').textContent = 'Attention gently between the eyebrows.';
    themeLine.textContent = SIL.theme.name + ' — ' + SIL.theme.line;
    themeLine.classList.remove('hidden');
  } else {
    $('#silence-cue').textContent = 'Attention gently between the eyebrows.';
    themeLine.classList.add('hidden');
  }
  show('silence');
  bell(396, 1.6, 0.055);
  if(SIL.together) Voice.say('We sit together. One silence, many hearts. Sit tall. Let the breath flow naturally. Rest your attention gently between the eyebrows.');
  else if(SIL.theme) Voice.say(SIL.theme.line + ' Sit tall. Let the breath flow naturally. Rest your attention gently between the eyebrows.');
  else Voice.say('Sit tall. Let the breath flow naturally. Rest your attention gently between the eyebrows.');
  if(navigator.wakeLock){ navigator.wakeLock.request('screen').then(w=>SIL.wakeLock=w).catch(()=>{}); }
  clearInterval(SIL.timer);
  SIL.timer = setInterval(silenceTick, 250);
  silenceTick();
}
function silenceElapsed(){ return SIL.paused? (SIL.pauseStart - SIL.t0 - SIL.pausedTotal)/1000 : (performance.now() - SIL.t0 - SIL.pausedTotal)/1000; }
function silenceTick(){
  if(!SIL.active) return;
  let left;
  if(SIL.together && SIL.endAtMs){
    left = (SIL.endAtMs - Date.now())/1000; // wall-clock aligned: late join sits the remaining time
  } else {
    left = SIL.durSec - silenceElapsed();
  }
  $('#silence-clock').textContent = fmt(Math.max(0,left));
  if(left <= 0) finishSilence();
}
function setSilencePaused(p){
  if(!SIL.active || SIL.together) return; // a shared sit stays in step with the clock
  if(p && !SIL.paused){ SIL.paused=true; SIL.pauseStart=performance.now(); Voice.stop(); }
  else if(!p && SIL.paused){ SIL.pausedTotal += performance.now()-SIL.pauseStart; SIL.paused=false; SIL.autoPaused=false; }
  $('#silence-pause-glyph').innerHTML = icon(SIL.paused? 'play':'pause');
}
function stopSilence(resetView=true){
  SIL.active=false; clearInterval(SIL.timer);
  SIL.together=false; SIL.endAtMs=0; SIL.theme=null; SIL.presetMin=null;
  if(SIL.wakeLock){ try{ SIL.wakeLock.release(); }catch(e){} SIL.wakeLock=null; }
  if(resetView) show('home');
}
function finishSilence(){
  const seg = SIL.segmentMode, together = SIL.together;
  const secs = together ? Math.max(0, Math.min(1800, Math.round((Date.now() - SIL.joinedAtMs)/1000))) : SIL.durSec;
  const sitLabel = SIL.sitLabel;
  stopSilence(false);
  if(together){
    bell(528, 1.8, 0.06);
    logHistory({tech:'together', name:'Sit Together', seconds: secs, at: Date.now()});
    Voice.say('Slowly open your eyes. Carry this stillness with you.');
    showComplete({ techName:'Sit Together', seconds: secs, stats: `${Math.max(1, Math.round(secs/60))} minutes together${sitLabel? ' · ' + sitLabel + ' IST' : ''}` });
    return;
  }
  bell(528, 1.8, 0.06);
  logHistory({tech:'silence', name:'Sit in Silence', seconds: secs, at: Date.now()});
  if(seg && ROUTINE.active){
    ROUTINE.elapsedSec += secs;
    if(ROUTINE.idx < ROUTINE.segments.length-1){
      ROUTINE.idx++;
      const next = ROUTINE.segments[ROUTINE.idx];
      $('#transition-title').textContent = 'Next: ' + segmentName(next);
      $('#transition-text').textContent = `Segment ${ROUTINE.idx+1} of ${ROUTINE.segments.length} in ${ROUTINE.name}. Rest a moment — it begins shortly.`;
      show('session');
      $('#routine-transition').classList.remove('hidden');
      ROUTINE.timer = setTimeout(()=>{ $('#routine-transition').classList.add('hidden'); startRoutineSegment(); }, 3000);
      return;
    }
    const rName = ROUTINE.name, rSecs = ROUTINE.elapsedSec;
    ROUTINE.active=false;
    Voice.say('Slowly open your eyes. Carry this stillness with you.');
    showComplete({ techName: rName, seconds: rSecs, stats: `${rName} · ${Math.round(rSecs/60)} minutes · ${ROUTINE.segments.length} segments` });
    return;
  }
  Voice.say('Slowly open your eyes. Carry this stillness with you.');
  showComplete({ techName:'Sit in Silence', seconds: secs, stats: `${Math.round(secs/60)} minutes of silence` });
}
$('#silence-begin').addEventListener('click',()=>startSilence(SIL.presetMin || silenceMinutes(), false));
$('#silence-pause').addEventListener('click',()=>setSilencePaused(!SIL.paused));
$('#silence-end').addEventListener('click',()=>{
  const together = SIL.together;
  cancelRoutine(); stopSilence(false);
  if(together) show('together'); else show('home');
});
$('#silence-back').addEventListener('click',()=>{
  const together = SIL.together;
  cancelRoutine(); stopSilence(false);
  if(together) show('together'); else show('home');
});
document.addEventListener('visibilitychange', ()=>{
  if(document.hidden && SIL.active && !SIL.paused && !SIL.together){ SIL.autoPaused=true; setSilencePaused(true); }
});

/* ================= Sadhana routines ================= */
const ROUTINE = { active:false, name:'', segments:[], idx:0, elapsedSec:0, timer:0, pendingCaution:false };
function cancelRoutine(){ ROUTINE.active=false; ROUTINE.pendingCaution=false; clearTimeout(ROUTINE.timer); const t=$('#routine-transition'); if(t) t.classList.add('hidden'); }
function segmentName(s){ return s.type==='silence' ? 'Sit in Silence' : techName(s.id); }
function segmentMinutes(s){ return s.minutes; }
const CURATED = [
  { id:'morning', name:'Morning Sadhana', segments:[
    {type:'tech', id:'eightstroke', minutes:3, choices:[3,5,7,11]},
    {type:'tech', id:'hongsau', minutes:10, choices:[10,15,20]},
    {type:'silence', minutes:10, choices:[5,10,15,20,30]} ]},
  { id:'evening', name:'Evening Sadhana', segments:[
    {type:'tech', id:'segmented', minutes:5, choices:[3,5,11]},
    {type:'silence', minutes:15, choices:[5,10,15,20,30]} ]}
];
function curatedState(){
  const saved = store.get('curated-routines', null);
  return CURATED.map(c=>{
    const s = saved && saved.find(x=>x.id===c.id);
    return { id:c.id, name:c.name, segments: c.segments.map((seg,i)=>({ ...seg, minutes: (s && s.segments[i] && s.segments[i].minutes) || seg.minutes })) };
  });
}
function saveCurated(state){ store.set('curated-routines', state.map(c=>({id:c.id, segments:c.segments.map(s=>({minutes:s.minutes}))}))); }
let builderSegments = [];
function renderRoutines(){
  const host = $('#routines-body'); if(!host) return;
  host.innerHTML='';
  const state = curatedState();
  for(const c of state){
    const card = document.createElement('div'); card.className='card routine-card';
    const total = c.segments.reduce((a,s)=>a+s.minutes,0);
    card.innerHTML = `<h2 class="card-title">${esc(c.name)}</h2><p class="routine-total">${c.segments.length} segments · about ${total} minutes · order kept as taught</p>`;
    c.segments.forEach((seg,i)=>{
      const row = document.createElement('div'); row.className='seg-row';
      row.innerHTML = `<div class="seg-name">${i+1}. ${esc(segmentName(seg))}<span class="seg-kind">${seg.type==='silence'?'silence':'guided'}</span></div>`;
      const chips = document.createElement('div'); chips.className='opt-row';
      for(const m of seg.choices){
        const b = document.createElement('button'); b.className='opt-btn small'+(m===seg.minutes?' sel':''); b.textContent=m+' min';
        b.addEventListener('click',()=>{ seg.minutes=m; saveCurated(state); renderRoutines(); });
        chips.appendChild(b);
      }
      row.appendChild(chips); card.appendChild(row);
    });
    const run = document.createElement('button'); run.className='btn-gold'; run.textContent='Begin '+c.name;
    run.addEventListener('click',()=>runRoutine(c.segments.map(s=>({...s})), c.name));
    card.appendChild(run);
    host.appendChild(card);
  }
  // Saved routines
  const saved = store.get('routines', []);
  const sc = document.createElement('div'); sc.className='card';
  sc.innerHTML = `<h2 class="card-title">Your routines</h2>`;
  if(!saved.length) sc.innerHTML += `<p class="empty-note">No saved routines yet. Build one below — a few practices in a row, in your own order.</p>`;
  for(const r of saved){
    const row = document.createElement('div'); row.className='saved-routine';
    row.innerHTML = `<div class="grow"><div class="seg-name" style="margin:0">${esc(r.name)}</div>
      <div class="tech-tag">${r.segments.map(s=>esc(segmentName(s))+' '+s.minutes+'m').join(' · ')}</div></div>`;
    const run = document.createElement('button'); run.className='btn-gold small'; run.textContent='Begin';
    run.addEventListener('click',()=>runRoutine(r.segments.map(s=>({...s})), r.name));
    const del = document.createElement('button'); del.className='mini-btn'; del.textContent='Delete';
    del.addEventListener('click',()=>{ store.set('routines', store.get('routines',[]).filter(x=>x.id!==r.id)); renderRoutines(); });
    row.appendChild(run); row.appendChild(del); sc.appendChild(row);
  }
  host.appendChild(sc);
  // Builder
  const bc = document.createElement('div'); bc.className='card';
  bc.innerHTML = `<h2 class="card-title">Build a routine</h2><p>Choose practices in order, set each length, name it, and save. Silence can sit anywhere in the sequence.</p>`;
  const list = document.createElement('div');
  builderSegments.forEach((seg,i)=>{
    const row = document.createElement('div'); row.className='builder-seg';
    row.innerHTML = `<span class="grow">${i+1}. ${esc(segmentName(seg))} · ${seg.minutes} min</span>`;
    const rm = document.createElement('button'); rm.className='mini-btn'; rm.textContent='Remove';
    rm.addEventListener('click',()=>{ builderSegments.splice(i,1); renderRoutines(); });
    row.appendChild(rm); list.appendChild(row);
  });
  bc.appendChild(list);
  const addRow = document.createElement('div'); addRow.className='builder-row';
  const sel = document.createElement('select'); sel.setAttribute('aria-label','Practice to add');
  sel.innerHTML = `<option value="silence">Sit in Silence</option>` + TECHNIQUES.map(t=>`<option value="${t.id}">${esc(t.name)}</option>`).join('');
  const mins = document.createElement('input'); mins.type='number'; mins.min='2'; mins.max='45'; mins.value='5'; mins.setAttribute('aria-label','Minutes');
  const add = document.createElement('button'); add.className='btn-gold small'; add.textContent='Add segment';
  add.addEventListener('click',()=>{
    const v = sel.value; let m = Math.max(2, Math.min(45, parseInt(mins.value,10)||5));
    if(v==='silence'){ m = Math.max(5, Math.min(30, m)); builderSegments.push({type:'silence', minutes:m}); }
    else builderSegments.push({type:'tech', id:v, minutes:m});
    renderRoutines();
  });
  addRow.appendChild(sel); addRow.appendChild(mins); addRow.appendChild(add); bc.appendChild(addRow);
  const saveRow = document.createElement('div'); saveRow.className='builder-row';
  const nameIn = document.createElement('input'); nameIn.type='text'; nameIn.placeholder='Routine name, e.g. Before work'; nameIn.setAttribute('aria-label','Routine name');
  const save = document.createElement('button'); save.className='btn-gold small'; save.textContent='Save routine';
  const status = document.createElement('p'); status.className='presence-status';
  save.addEventListener('click',()=>{
    const name = nameIn.value.trim();
    if(!name){ status.textContent='Give your routine a name first.'; return; }
    if(!builderSegments.length){ status.textContent='Add at least one segment first.'; return; }
    const all = store.get('routines', []);
    all.unshift({ id:'r'+Date.now(), name, segments: builderSegments.map(s=>({...s})) });
    store.set('routines', all); builderSegments=[]; renderRoutines();
  });
  saveRow.appendChild(nameIn); saveRow.appendChild(save); bc.appendChild(saveRow); bc.appendChild(status);
  host.appendChild(bc);
}
function runRoutine(segments, name){
  if(!segments || !segments.length) return;
  cancelRoutine();
  ROUTINE.active=true; ROUTINE.name=name||'Sadhana routine'; ROUTINE.segments=segments; ROUTINE.idx=0; ROUTINE.elapsedSec=0;
  startRoutineSegment();
}
function startRoutineSegment(){
  if(!ROUTINE.active) return;
  const seg = ROUTINE.segments[ROUTINE.idx];
  if(!seg){ ROUTINE.active=false; return; }
  if(seg.type==='silence'){ startSilence(seg.minutes, true); return; }
  const t = techById(seg.id);
  if(!t){ ROUTINE.idx++; if(ROUTINE.idx<ROUTINE.segments.length) startRoutineSegment(); else ROUTINE.active=false; return; }
  const opts = defaultOptsFor(t);
  if(t.options.some(o=>o.key==='minutes')) opts.minutes = seg.minutes;
  if(seg.id==='sitali'){ opts.breaths = seg.minutes<=5? 26 : seg.minutes<=10? 52 : 108; }
  if(ROUTINE.idx>0) opts._skipDarshan = true;
  if(t.cautionGate && !store.get('caution-'+t.id, false)){
    ROUTINE.pendingCaution = true; currentTech = t; currentOpts = {...opts};
    show('routines'); openCaution(t); return;
  }
  startSession(t, opts);
}

/* ================= Diary ================= */
function renderDiary(){
  const host = $('#diary-list'); if(!host) return;
  const entries = store.get('diary', []);
  host.innerHTML = `<h2 class="card-title" style="margin:6px 2px 10px">Reflections</h2>`;
  if(!entries.length){
    const c = document.createElement('div'); c.className='card';
    c.innerHTML = `<p class="empty-note">Your diary is quiet for now.<br>After a sitting, a few honest words here become a gentle record of your path.</p>`;
    host.appendChild(c); return;
  }
  for(const e of entries){
    const d = new Date(e.at||Date.now());
    const when = d.toLocaleDateString(undefined,{day:'numeric',month:'short',year:'numeric'}) + ' · ' + d.toLocaleTimeString(undefined,{hour:'numeric',minute:'2-digit'});
    const card = document.createElement('div'); card.className='diary-entry';
    card.innerHTML = `<div class="diary-meta">${esc(when)}${e.seconds? ' · '+Math.max(1,Math.round(e.seconds/60))+' min':''}</div>
      <div class="diary-tech">${esc(e.techName||'Practice')}</div>
      <p class="diary-note">${esc(e.note||'')}</p>`;
    host.appendChild(card);
  }
}

/* ================= Presence reminders ================= */
function presenceCfg(){ const p = store.get('presence', {on:false, times:[]}); return { on: !!p.on, times: Array.isArray(p.times)? p.times.slice(0,3):[] }; }
function renderPresenceSettings(){
  const p = presenceCfg();
  $('#presence-on').checked = p.on;
  $('#presence-t1').value = p.times[0]||''; $('#presence-t2').value = p.times[1]||''; $('#presence-t3').value = p.times[2]||'';
}
$('#presence-save').addEventListener('click',()=>{
  const on = $('#presence-on').checked;
  const times = [$('#presence-t1').value, $('#presence-t2').value, $('#presence-t3').value].filter(Boolean);
  store.set('presence', {on, times});
  const st = $('#presence-status');
  if(on && 'Notification' in window && Notification.permission==='default'){
    Notification.requestPermission().then(perm=>{
      st.textContent = perm==='granted' ? 'Reminders on. A gentle bell will find you.' : 'Reminders on in the app. Notifications are off, so the bell rings here while the app is open.';
    }).catch(()=>{ st.textContent='Reminders on. A gentle bell will find you while the app is open.'; });
  } else {
    st.textContent = on ? (times.length? 'Reminders on. A gentle bell will find you.' : 'Reminders on — add a time above so the bell knows when to ring.') : 'Reminders off. The quiet is yours.';
  }
});
let toastMode = 'presence';
function firePresence(){
  chime();
  if('Notification' in window && Notification.permission==='granted'){
    try{ new Notification('Kriya Breathing', { body:'Pause. Breathe. Remember Babaji.' }); }catch(e){}
  }
  toastMode = 'presence';
  $('#presence-toast-title').textContent = 'Pause. Breathe. Remember Babaji.';
  $('#presence-toast-sub').textContent = 'Rest your attention between the eyebrows for 30 seconds.';
  $('#presence-pause-btn').textContent = 'Pause 30 seconds';
  $('#presence-toast').classList.remove('hidden');
}
let presencePauseTimer = 0;
$('#presence-dismiss').addEventListener('click',()=>{ clearInterval(presencePauseTimer); toastMode='presence'; $('#presence-toast').classList.add('hidden'); });
$('#presence-pause-btn').addEventListener('click',()=>{
  if(toastMode==='together'){
    toastMode='presence';
    $('#presence-toast').classList.add('hidden');
    show('together');
    return;
  }
  let left = 30;
  const btn = $('#presence-pause-btn');
  btn.textContent = 'Stillness · '+left+'s';
  clearInterval(presencePauseTimer);
  presencePauseTimer = setInterval(()=>{
    left--;
    if(left<=0){ clearInterval(presencePauseTimer); chime(); $('#presence-toast-sub').textContent='Carry this stillness with you.'; btn.textContent='Namaste'; }
    else btn.textContent = 'Stillness · '+left+'s';
  },1000);
});
function presenceCheck(){
  const p = presenceCfg(); if(!p.on || !p.times.length) return;
  const now = new Date();
  const hhmm = String(now.getHours()).padStart(2,'0')+':'+String(now.getMinutes()).padStart(2,'0');
  if(!p.times.includes(hhmm)) return;
  const todayKey = now.getFullYear()+'-'+now.getMonth()+'-'+now.getDate();
  const fired = store.get('presence-fired', {date:'', times:[]});
  if(fired.date !== todayKey){ fired.date = todayKey; fired.times = []; }
  if(fired.times.includes(hhmm)) return;
  fired.times.push(hhmm); store.set('presence-fired', fired);
  firePresence();
}
setInterval(presenceCheck, 30000);

/* ================= Learn ================= */
function stageIsPremium(stage, idx){ if(stage && stage.free===true) return false; if(stage && stage.premium===true) return true; return idx>0; }
function lessonReadText(l){ return parasOf(l.read || l.body || l.content || l.text).join('\n\n'); }
function renderLearn(){
  const host = $('#learn-body'); if(!host) return;
  host.innerHTML='';
  const kb = KB();
  if(!kb || !Array.isArray(kb.stages) || !kb.stages.length){
    host.innerHTML = `<div class="card"><h2 class="card-title">Learn</h2><p class="empty-note">Lessons are being prepared with care.<br>Please check back soon — your practices are here in the meantime.</p></div>`;
    return;
  }
  kb.stages.forEach((stage, si)=>{
    const wrap = document.createElement('div'); wrap.className='learn-stage';
    const premium = stageIsPremium(stage, si);
    wrap.innerHTML = `<div class="learn-stage-head"><h2>${esc(stage.title||('Stage '+(si+1)))}</h2></div>${stage.subtitle? `<p style="font-size:13px;line-height:1.6;color:var(--brown-soft);margin-bottom:6px">${esc(stage.subtitle)}</p>`:''}`;
    if(premium){
      const n = document.createElement('p'); n.className='premium-note';
      n.textContent = 'Premium in the Android app — these lessons open there. Titles are shown here so you can see the path ahead.';
      wrap.appendChild(n);
    }
    for(const l of (stage.lessons||[])){
      const row = document.createElement('button'); row.className='tech-row';
      row.innerHTML = `<span class="tech-medal${premium?' info':''}">${icon(premium?'lock':'lotus')}</span>
        <span class="tech-main"><span class="tech-name">${esc(l.title||'Lesson')}</span><br><span class="tech-tag">${esc(l.subtitle||l.tag||'Read · Listen · Practise · Reflect')}</span></span>
        <span class="tech-meta">${premium?'Premium':'Open →'}</span>`;
      if(!premium) row.addEventListener('click',()=>openLesson(l));
      else row.addEventListener('click',()=>{ /* locked: titles only on web */ });
      wrap.appendChild(row);
    }
    host.appendChild(wrap);
  });
  if(Array.isArray(kb.talks) && kb.talks.length){
    const wrap = document.createElement('div'); wrap.className='learn-stage';
    wrap.innerHTML = `<div class="learn-stage-head"><h2>Talks</h2><span class="sec-sub" style="font-size:11px;letter-spacing:.12em;text-transform:uppercase;color:var(--brown-soft)">Listen &amp; read</span></div>`;
    for(const t of kb.talks){
      const row = document.createElement('button'); row.className='tech-row';
      row.innerHTML = `<span class="tech-medal">${icon('mic')}</span>
        <span class="tech-main"><span class="tech-name">${esc(t.title||'Talk')}</span><br><span class="tech-tag">${esc(t.subtitle||t.tag||((t.series? t.series+' · ':'')+(t.minutes? t.minutes+' min · ':'')+'Transcript with listening'))}</span></span>
        <span class="tech-meta">Open →</span>`;
      row.addEventListener('click',()=>openTalk(t));
      wrap.appendChild(row);
    }
    host.appendChild(wrap);
  }
}
function openLesson(l){
  stopChunks();
  $('#lesson-topbar').textContent = l.title||'Lesson';
  const host = $('#lesson-body');
  const readText = lessonReadText(l);
  const paras = parasOf(readText);
  host.innerHTML = `<h2 class="lesson-title">${esc(l.title||'Lesson')}</h2>
    ${l.minutes? `<p style="color:var(--ochre);font-size:12.5px;font-weight:600">About ${l.minutes} minutes · Read · Listen · Practise · Reflect</p>`:''}
    ${l.subtitle? `<p style="color:var(--brown-soft);font-size:13.5px">${esc(l.subtitle)}</p>`:''}
    <h3>Read</h3>
    <div class="lesson-body">${paras.length? paras.map(p=>`<p>${esc(p)}</p>`).join('') : '<p>Reading text is being prepared.</p>'}</div>
    <div class="lesson-actions">
      <button class="btn-gold small" id="lesson-listen">Listen</button>
      <button class="btn-ghost small" id="lesson-stop">Stop</button>
    </div>
    <h3>Practise</h3>
    <div id="lesson-practise"></div>
    <h3>Reflect</h3>
    <p style="font-size:13.5px;line-height:1.6;margin-bottom:8px">${esc(l.reflectPrompt || l.reflect || 'What stayed with you from this lesson?')}</p>
    <textarea id="lesson-reflect" class="reflect-text" rows="3" placeholder="Write a few honest words…"></textarea>
    <button class="btn-gold" id="lesson-reflect-save" style="margin-top:10px">Save to diary</button>
    <p class="reflect-saved hidden" id="lesson-reflect-saved">Saved to your diary.</p>`;
  const pz = host.querySelector('#lesson-practise');
  const pid = l.practiseTechniqueId || l.practiseId || l.practiceId || l.practise || null;
  if(pid && techById(pid)){
    const b = document.createElement('button'); b.className='btn-gold'; b.textContent='Practise: '+techName(pid);
    b.addEventListener('click',()=>{ stopChunks(); openDetail(pid); });
    pz.appendChild(b);
    if(l.practiseNote){ const n=document.createElement('p'); n.className='practise-note'; n.style.marginTop='10px'; n.textContent=l.practiseNote; pz.appendChild(n); }
  } else if(pid && INFO.some(x=>x.id===pid)){
    const b = document.createElement('button'); b.className='btn-gold'; b.textContent='About: '+techName(pid);
    b.addEventListener('click',()=>{ stopChunks(); openInfo(pid); });
    pz.appendChild(b);
    if(l.practiseNote){ const n=document.createElement('p'); n.className='practise-note'; n.style.marginTop='10px'; n.textContent=l.practiseNote; pz.appendChild(n); }
  } else {
    const n = document.createElement('p'); n.className='practise-note';
    n.textContent = l.practiseNote || 'Sit quietly for a few minutes and let this lesson settle. The practices on the home screen are your companions.';
    pz.appendChild(n);
    // Lesson points to the info-only techniques (e.g. Stage 1 final lesson): link them directly
    if(l.practiseNote && /info entries|info-only|learn from a teacher/i.test(l.practiseNote)){
      const wrap = document.createElement('div'); wrap.style.marginTop='10px';
      for(const info of INFO){
        const b = document.createElement('button'); b.className='btn-ghost'; b.textContent='About: '+info.name;
        b.addEventListener('click',()=>{ stopChunks(); openInfo(info.id); });
        wrap.appendChild(b);
      }
      pz.appendChild(wrap);
    }
  }
  // Linked talk (talks live inside Learn)
  const kb = KB();
  if(l.talkId && kb && Array.isArray(kb.talks)){
    const talk = kb.talks.find(t=>t.id===l.talkId);
    if(talk){
      const tb = document.createElement('button'); tb.className='btn-ghost'; tb.style.marginTop='12px';
      tb.textContent = 'Open the talk: ' + (talk.title||'Talk');
      tb.addEventListener('click',()=>openTalk(talk));
      pz.appendChild(tb);
    }
  }
  host.querySelector('#lesson-listen').addEventListener('click',()=>{ speakChunks(readText); });
  host.querySelector('#lesson-stop').addEventListener('click',()=>stopChunks());
  host.querySelector('#lesson-reflect-save').addEventListener('click',()=>{
    const note = host.querySelector('#lesson-reflect').value.trim();
    if(!note){ host.querySelector('#lesson-reflect').focus(); return; }
    saveDiary({ techName: l.title||'Lesson', seconds:0, note });
    host.querySelector('#lesson-reflect-saved').classList.remove('hidden');
  });
  show('lesson');
}
$('#lesson-back').addEventListener('click',()=>{ stopChunks(); show('learn'); });
function openTalk(t){
  stopChunks();
  $('#talk-topbar').textContent = t.title||'Talk';
  const host = $('#talk-body');
  const transcript = parasOf(t.transcript || t.paragraphs || t.read || t.body || t.text);
  const text = transcript.join('\n\n');
  host.innerHTML = `<h2 class="lesson-title">${esc(t.title||'Talk')}</h2>
    ${t.subtitle? `<p style="color:var(--brown-soft);font-size:13.5px">${esc(t.subtitle)}</p>`:''}
    <div class="lesson-actions">
      <button class="btn-gold small" id="talk-listen">Listen</button>
      <button class="btn-ghost small" id="talk-stop">Stop</button>
    </div>
    <h3>Transcript</h3>
    <div class="lesson-body">${transcript.length? transcript.map(p=>`<p>${esc(p)}</p>`).join('') : '<p>Transcript is being prepared.</p>'}</div>`;
  host.querySelector('#talk-listen').addEventListener('click',()=>speakChunks(text));
  host.querySelector('#talk-stop').addEventListener('click',()=>stopChunks());
  show('talk');
}
$('#talk-back').addEventListener('click',()=>{ stopChunks(); show('learn'); });

/* ============================================================
   Satsang Library + Sit Together (2026-12-12, Manu's override:
   "Mega class library / live group sits to be included.")
   ============================================================ */

/* ---------- CONFIG: live room ----------
   Manu to supply the live room link (e.g. a meeting URL).
   While this is null, Join shows honest copy and the shared
   silence on this page carries the sit. Never invent a link. */
const SIT_ROOM_URL = null; // Manu to supply the live room link

/* ================= Satsang Library =================
   One data-driven catalogue built from the app's own content:
   TECHNIQUES, INFO, KB_LEARN.talks (guarded), curated + saved
   routines, and the silence themes below. Adding a class later
   is one entry: {id, title, category, minutes, desc, action}. */
const LIB_CATEGORIES = [
  { id:'guided',  label:'Guided Kriyas',            sub:'Guided sessions' },
  { id:'silent',  label:'Silent Sits',              sub:'Sit with Babaji' },
  { id:'talks',   label:'Talks & Satsang',          sub:'Listen & read' },
  { id:'posture', label:'Posture & Preparation',    sub:'Step by step' },
  { id:'routines',label:'Morning & Evening Routines', sub:'Sequences' }
];
const SILENCE_THEMES = [
  { id:'peace',     name:'Peace',     minutes:5,  line:'Rest in peace. Let every breath soften you, like still water settling.', desc:'A short sit to settle the mind and soften the heart.' },
  { id:'light',     name:'Light',     minutes:10, line:'Rest attention between the eyebrows, and imagine a gentle golden light gathering there.', desc:'Sit with inner light at the brow point.' },
  { id:'expansion', name:'Expansion', minutes:20, line:'Let awareness widen, as if the sky itself were breathing with you.', desc:'A longer sit — awareness widening beyond the body.' },
  { id:'healing',   name:'Healing',   minutes:30, line:'Breathe gently. Let kindness flow to every part of you that needs it.', desc:'A deep, kind sit — rest and restoration.' }
];
const FREE_TECH_IDS = ['eightstroke','sitali','hongsau']; // free in the Android app; everything is playable here on the web
const libState = { cat:'all', dur:'all', q:'' };
const LIB_DURATIONS = [
  { id:'all',   label:'All durations' },
  { id:'short', label:'≤5 min' },
  { id:'mid',   label:'10–20 min' },
  { id:'long',  label:'30+ min' }
];
function libCategoryLabel(id){ const c = LIB_CATEGORIES.find(x=>x.id===id); return c? c.label : id; }
function libDurationMatch(minutes, dur){
  if(dur==='short') return minutes <= 5;
  if(dur==='mid') return minutes >= 10 && minutes <= 20;
  if(dur==='long') return minutes >= 30;
  return true;
}
function firstSentence(text){
  const s = String(text||'').replace(/\s+/g,' ').trim();
  const m = s.match(/^[^.!?]+[.!?]/);
  return m ? m[0] : s;
}
function techLibraryMinutes(t){
  if(t.id==='sitali') return 4;        // 26 breaths at ~8 seconds
  if(t.id==='breathoffire') return 5;  // rehearsal + 3 rounds + rests + finish ≈ 5 min
  if(t.id==='satkriya') return 3;      // practice length; an equal rest follows (shown in the meta)
  if(t.id==='hongsau') return 15;      // 10 min practice + 5 min stillness
  const o = (t.options||[]).find(x=>x.key==='minutes');
  return o ? o.def : 5;
}
function techLibraryMeta(t){
  if(t.id==='satkriya') return '3 min + rest';
  if(t.id==='hongsau') return '10 min + stillness';
  if(t.id==='sitali') return '26 breaths · about 4 min';
  if(t.id==='breathoffire') return '3 rounds · about 5 min';
  return techLibraryMinutes(t) + ' min';
}
function buildLibrary(){
  const entries = [];
  // Guided Kriyas — every technique, playable here (no paywall on the web)
  for(const t of TECHNIQUES){
    entries.push({
      id:'tech-'+t.id, title:t.name, category:'guided', minutes:techLibraryMinutes(t),
      desc: t.tag + '. ' + firstSentence(t.purpose),
      icon:t.icon, meta: techLibraryMeta(t) + ' · ' + t.difficulty,
      premium: !FREE_TECH_IDS.includes(t.id),
      actionLabel:'Open practice',
      action:()=>openDetail(t.id)
    });
  }
  // Silent Sits — themed silence with Kriyaba
  for(const th of SILENCE_THEMES){
    entries.push({
      id:'silent-'+th.id, title:'Silent Sit — ' + th.name, category:'silent', minutes:th.minutes,
      desc: th.desc + ' “' + th.line + '”',
      icon:'lotus', meta: th.minutes + ' min · silence',
      actionLabel:'Open sit',
      action:()=>openSilence(th)
    });
  }
  // Talks & Satsang — KB_LEARN talks (guarded) + teacher-only technique notes
  const kb = KB();
  if(kb && Array.isArray(kb.talks)){
    for(const t of kb.talks){
      entries.push({
        id:'talk-'+(t.id || String(t.title||'talk').toLowerCase().replace(/[^a-z0-9]+/g,'-')),
        title: t.title || 'Talk', category:'talks', minutes: t.minutes || 10,
        desc: t.subtitle || t.series || 'A talk with Kriyaba — listen and read.',
        icon:'mic', meta: (t.minutes? t.minutes + ' min · ' : '') + 'listen & read',
        actionLabel:'Listen & read',
        action:()=>openTalk(t)
      });
    }
  }
  for(const info of INFO){
    entries.push({
      id:'info-'+info.id, title:info.name, category:'talks', minutes:3,
      desc:'About this technique — taught by a teacher, not guided here. ' + firstSentence(info.what),
      icon:info.icon, meta:'3 min read · taught by a teacher', tag:'Taught by a teacher',
      actionLabel:'About this technique',
      action:()=>openInfo(info.id)
    });
  }
  // Posture & Preparation — step-by-step card per technique
  for(const t of TECHNIQUES){
    entries.push({
      id:'posture-'+t.id, title:t.name + ' — posture', category:'posture', minutes:2,
      desc:'Step-by-step seat, hands and preparation for ' + t.name + ', so the body can be still and the breath can lead.',
      icon:'spine', meta:'2 min · step by step',
      actionLabel:'View steps',
      action:()=>openPosture(t.id)
    });
  }
  // Morning & Evening Routines — curated (with the user's saved lengths) + saved routines
  for(const c of curatedState()){
    const total = c.segments.reduce((a,s)=>a+s.minutes,0);
    entries.push({
      id:'routine-'+c.id, title:c.name, category:'routines', minutes:total,
      desc: c.segments.map(s=>segmentName(s) + ' ' + s.minutes + 'm').join(' → ') + '. About ' + total + ' minutes, in the order taught.',
      icon:'spine', meta:'about ' + total + ' min · ' + c.segments.length + ' segments',
      actionLabel:'Begin routine',
      action:()=>runRoutine(c.segments.map(s=>({...s})), c.name),
      secondaryLabel:'Customise',
      secondary:()=>show('routines')
    });
  }
  for(const r of store.get('routines', [])){
    if(!r || !Array.isArray(r.segments) || !r.segments.length) continue;
    const total = r.segments.reduce((a,s)=>a+(s.minutes||0),0);
    entries.push({
      id:'routine-saved-'+r.id, title:r.name, category:'routines', minutes:total,
      desc: r.segments.map(s=>segmentName(s) + ' ' + s.minutes + 'm').join(' → ') + '. Your own sequence.',
      icon:'spine', meta:'about ' + total + ' min · your routine',
      actionLabel:'Begin routine',
      action:()=>runRoutine(r.segments.map(s=>({...s})), r.name),
      secondaryLabel:'Customise',
      secondary:()=>show('routines')
    });
  }
  return entries;
}
function libFiltered(entries){
  const q = libState.q.trim().toLowerCase();
  return entries.filter(e=>{
    if(libState.cat!=='all' && e.category!==libState.cat) return false;
    if(!libDurationMatch(e.minutes, libState.dur)) return false;
    if(q && !e.title.toLowerCase().includes(q)) return false; // search by title
    return true;
  });
}
function libCard(e){
  const card = document.createElement('div'); card.className='lib-card';
  const chips = [`<span class="chip">${esc(e.meta || (e.minutes + ' min'))}</span>`,
    `<span class="chip plain">${esc(libCategoryLabel(e.category))}</span>`];
  if(e.premium) chips.push('<span class="chip">Premium in the Android app</span>');
  if(e.tag) chips.push(`<span class="chip plain">${esc(e.tag)}</span>`);
  card.innerHTML = `<div class="lib-head">
      <span class="tech-medal">${icon(e.icon || 'lotus')}</span>
      <div class="tech-main">
        <div class="lib-title">${esc(e.title)}</div>
        <p class="lib-desc">${esc(e.desc)}</p>
      </div>
    </div>
    <div class="lib-meta">${chips.join('')}</div>
    <div class="lib-actions"></div>`;
  const actions = card.querySelector('.lib-actions');
  const primary = document.createElement('button'); primary.className='btn-gold small'; primary.textContent = e.actionLabel || 'Open';
  primary.addEventListener('click', e.action);
  actions.appendChild(primary);
  if(e.secondary){
    const sec = document.createElement('button'); sec.className='btn-ghost small'; sec.textContent = e.secondaryLabel || 'More';
    sec.addEventListener('click', e.secondary);
    actions.appendChild(sec);
  }
  return card;
}
function renderLibraryList(){
  const host = $('#library-list'); if(!host) return;
  const all = buildLibrary();
  const shown = libFiltered(all);
  $('#library-total').textContent = all.length + ' classes · guided kriyas, silent sits, talks, posture cards and routines';
  $('#library-count').textContent = shown.length === all.length
    ? 'Showing all ' + all.length + ' classes'
    : 'Showing ' + shown.length + ' of ' + all.length + ' classes';
  host.innerHTML = '';
  if(!shown.length){
    const empty = document.createElement('div'); empty.className='card lib-empty';
    empty.innerHTML = `<h2 class="card-title">Nothing matches — yet</h2>
      <p class="empty-note">No classes match that search and filters.<br>Try a shorter search, or browse everything.</p>`;
    const reset = document.createElement('button'); reset.className='btn-gold small'; reset.textContent='Show everything';
    reset.addEventListener('click',()=>{
      libState.cat='all'; libState.dur='all'; libState.q='';
      $('#library-search').value='';
      renderLibrary();
    });
    empty.appendChild(reset);
    host.appendChild(empty);
    return;
  }
  if(libState.cat==='all' && !libState.q.trim()){
    for(const cat of LIB_CATEGORIES){
      const group = shown.filter(e=>e.category===cat.id);
      if(!group.length) continue;
      const head = document.createElement('div'); head.className='lib-group-title';
      head.innerHTML = `<h2>${esc(cat.label)}</h2><span class="sec-sub">${esc(cat.sub)} · ${group.length}</span>`;
      host.appendChild(head);
      for(const e of group) host.appendChild(libCard(e));
    }
  } else {
    for(const e of shown) host.appendChild(libCard(e));
  }
}
function renderLibrary(){
  const cats = $('#library-cats'), durs = $('#library-durs');
  if(!cats || !durs) return;
  const all = buildLibrary();
  cats.innerHTML = '';
  const catDefs = [{id:'all', label:'All classes'}].concat(LIB_CATEGORIES.map(c=>({id:c.id, label:c.label})));
  for(const c of catDefs){
    const n = c.id==='all' ? all.length : all.filter(e=>e.category===c.id).length;
    const b = document.createElement('button');
    b.className = 'opt-btn' + (libState.cat===c.id ? ' sel' : '');
    b.textContent = c.label + ' · ' + n;
    b.addEventListener('click',()=>{ libState.cat = c.id; renderLibrary(); });
    cats.appendChild(b);
  }
  durs.innerHTML = '';
  for(const d of LIB_DURATIONS){
    const b = document.createElement('button');
    b.className = 'opt-btn' + (libState.dur===d.id ? ' sel' : '');
    b.textContent = d.label;
    b.addEventListener('click',()=>{ libState.dur = d.id; renderLibrary(); });
    durs.appendChild(b);
  }
  renderLibraryList();
}
$('#library-search').addEventListener('input', e=>{ libState.q = e.target.value; renderLibraryList(); });

/* ---------- Posture cards (step by step, reusing the detail posture content) ---------- */
function postureSteps(t){
  return [
    'Choose your seat — a cushion or a chair where you can sit tall for the whole practice, feet or legs comfortable and still.',
    'Sit tall, spine straight but not rigid. Chin slightly tucked, shoulders soft, hands resting in the lap or in a comfortable mudra.',
    POSTURE[t.id] || 'Sit comfortably tall, breathe naturally, and let the body be at ease.',
    'Settle — take three natural breaths. Let the breath flow by itself; do not force it, and let the shoulders drop a little more with each exhale.',
    'Kindness first — skip any breath hold if you are pregnant, have high blood pressure, or feel dizzy. Stop any practice that does not feel right.',
    'Begin — when the body feels steady, start the practice and let the guidance carry you.'
  ];
}
function openPosture(id){
  const t = techById(id); if(!t) return;
  $('#posture-topbar').textContent = t.name;
  const host = $('#posture-body');
  const steps = postureSteps(t);
  host.innerHTML = `<div class="posture-hero"><img src="${ART[t.art] || ART.neutral}" alt=""></div>
    <div class="eyebrow">POSTURE &amp; PREPARATION</div>
    <h2 class="lesson-title">${esc(t.name)}</h2>
    <p style="color:var(--brown-soft);font-size:13.5px;margin-bottom:6px">${esc(t.tag)} · ${esc(t.difficulty)} · ${esc(techLibraryMeta(t))}</p>
    <ol class="posture-steps">${steps.map((s,i)=>`<li><span class="step-num">${i+1}</span><span>${esc(s)}</span></li>`).join('')}</ol>
    <div class="caution-box"><strong>Take care —</strong> ${esc(t.caution)}</div>
    <button class="btn-gold big" id="posture-begin">Open practice</button>
    <button class="btn-ghost" id="posture-library">Back to the library</button>`;
  host.querySelector('#posture-begin').addEventListener('click',()=>openDetail(t.id));
  host.querySelector('#posture-library').addEventListener('click',()=>show('library'));
  show('posture');
}
$('#posture-back').addEventListener('click',()=>show('library'));

/* ================= Sit Together =================
   Sunday 6:30 AM IST + Wednesday 7:30 PM IST (Asia/Kolkata, UTC+5:30,
   no daylight saving). 30-minute sits. The shared silence runs on the
   wall clock, so everyone who joins — early or late — ends together. */
const IST_OFFSET_MIN = 330;
const SIT_MINUTES = 30;
const SIT_SCHEDULE = [
  { dow:0, h:6,  mi:30, label:'Sunday 6:30 AM' },
  { dow:3, h:19, mi:30, label:'Wednesday 7:30 PM' }
];
const TOG = { gathering:false, sit:null, tick:0 };
function istParts(ms){
  const d = new Date(ms + IST_OFFSET_MIN*60000);
  return { y:d.getUTCFullYear(), mo:d.getUTCMonth(), d:d.getUTCDate(), dow:d.getUTCDay() };
}
function istToMs(y, mo, d, h, mi){ return Date.UTC(y, mo, d, h, mi) - IST_OFFSET_MIN*60000; }
function sitCandidates(nowMs){
  const p = istParts(nowMs), out = [];
  for(let add=-1; add<10; add++){
    const base = new Date(Date.UTC(p.y, p.mo, p.d + add));
    for(const s of SIT_SCHEDULE){
      if(s.dow !== base.getUTCDay()) continue;
      const start = istToMs(base.getUTCFullYear(), base.getUTCMonth(), base.getUTCDate(), s.h, s.mi);
      out.push({ start, end:start + SIT_MINUTES*60000, label:s.label, dow:s.dow });
    }
  }
  return out.sort((a,b)=>a.start-b.start);
}
function sitState(nowMs){
  const cands = sitCandidates(nowMs);
  const current = cands.find(c=> nowMs >= c.start - 5*60000 && nowMs < c.end) || null;
  const upcoming = cands.find(c=> c.start > nowMs) || null;
  const phase = current ? (nowMs < current.start ? 'gathering' : 'live') : 'waiting';
  return { current, upcoming, next: current || upcoming, phase };
}
function nextOccurrence(dow, nowMs){
  return sitCandidates(nowMs).find(c=> c.dow===dow && c.end > nowMs) || null;
}
function fmtIST(ms){
  return new Intl.DateTimeFormat('en-IN', { timeZone:'Asia/Kolkata', weekday:'long', day:'numeric', month:'short', hour:'numeric', minute:'2-digit', hour12:true }).format(new Date(ms)) + ' IST';
}
function fmtLocal(ms){
  return new Intl.DateTimeFormat(undefined, { weekday:'long', day:'numeric', month:'short', hour:'numeric', minute:'2-digit', hour12:true, timeZoneName:'short' }).format(new Date(ms));
}
function fmtLocalTime(ms){
  return new Intl.DateTimeFormat(undefined, { hour:'numeric', minute:'2-digit', hour12:true }).format(new Date(ms));
}
function fmtCountdown(ms){
  const s = Math.max(0, Math.floor(ms/1000));
  const d = Math.floor(s/86400), h = Math.floor((s%86400)/3600), m = Math.floor((s%3600)/60), sec = s%60;
  const p = n=>String(n).padStart(2,'0');
  return d > 0 ? d + 'd ' + p(h) + ':' + p(m) + ':' + p(sec) : p(h) + ':' + p(m) + ':' + p(sec);
}
function fmtGathering(ms){
  const s = Math.max(0, Math.ceil(ms/1000));
  return Math.floor(s/60) + ':' + String(s%60).padStart(2,'0');
}
function nextSitHomeTag(){
  const st = sitState(Date.now());
  if(st.phase==='live') return 'Sitting now — join the shared silence';
  if(st.phase==='gathering') return 'Gathering now — the bell rings soon';
  if(!st.next) return 'Sun 6:30 AM · Wed 7:30 PM IST';
  return 'Next: ' + st.next.label + ' IST · your ' + fmtLocalTime(st.next.start);
}
function renderTogetherSchedule(){
  const host = $('#together-schedule'); if(!host) return;
  host.innerHTML = '';
  const now = Date.now();
  for(const s of SIT_SCHEDULE){
    const occ = nextOccurrence(s.dow, now);
    const row = document.createElement('div'); row.className='schedule-row';
    row.innerHTML = `<span class="tech-medal">${icon(s.dow===0 ? 'sparkle' : 'moon')}</span>
      <div class="grow">
        <div class="schedule-ist">${esc(s.label)} IST</div>
        <div class="schedule-local">${occ ? esc(fmtLocal(occ.start)) + ' your time' : ''} · 30 minutes</div>
      </div>
      <span class="schedule-next">${occ ? 'in ' + fmtCountdown(occ.start - now) : ''}</span>`;
    host.appendChild(row);
  }
}
function renderTogether(){
  $('#together-emblem').src = ART.emblem;
  $('#gathering-emblem').src = ART.emblem;
  const note = $('#together-room-note');
  if(SIT_ROOM_URL){
    note.textContent = 'Our live room opens 5 minutes before each sit, and stays open until the closing bell.';
  } else {
    note.textContent = 'Our live room opens with our first hosted sit. Until then, we sit together in shared silence at the same hour.';
  }
  $('#together-room-status').textContent = '';
  const on = !!store.get('together-reminder', false);
  $('#together-reminder-on').checked = on;
  $('#together-reminder-status').textContent = on
    ? 'Reminders on. A gentle bell will find you 10 minutes before each sit, while the app is open.'
    : 'Reminders off. The quiet is yours.';
  renderTogetherSchedule();
  tickTogether();
}
function tickTogether(){
  const now = Date.now();
  const st = sitState(now);
  const sit = st.next;
  const sitBtn = $('#together-sit-now'), joinBtn = $('#together-join');
  if(!sit) return;
  if(st.phase==='live'){
    $('#together-next-title').textContent = 'Sitting now';
    $('#together-next-ist').textContent = fmtIST(sit.start);
    $('#together-next-local').textContent = fmtLocal(sit.start) + ' your time';
    $('#together-countdown').textContent = fmtCountdown(sit.end - now);
    $('#together-state').textContent = 'We are sitting together now. Join and sit the remaining time — the bell closes us together.';
    sitBtn.disabled = false;
    sitBtn.textContent = 'Sit together now';
    $('#together-sit-hint').textContent = 'Late joining is welcome — you will sit the time that remains.';
  } else if(st.phase==='gathering'){
    $('#together-next-title').textContent = 'Gathering now';
    $('#together-next-ist').textContent = fmtIST(sit.start);
    $('#together-next-local').textContent = fmtLocal(sit.start) + ' your time';
    $('#together-countdown').textContent = fmtCountdown(sit.start - now);
    $('#together-state').textContent = 'We are gathering. Tap “Sit together now” and settle in — the bell opens our sitting at the hour.';
    sitBtn.disabled = false;
    sitBtn.textContent = 'Sit together now';
    $('#together-sit-hint').textContent = 'The sitting begins at ' + fmtLocalTime(sit.start) + ' your time.';
  } else {
    $('#together-next-title').textContent = 'Next sit';
    $('#together-next-ist').textContent = fmtIST(sit.start);
    $('#together-next-local').textContent = fmtLocal(sit.start) + ' your time';
    $('#together-countdown').textContent = fmtCountdown(sit.start - now);
    $('#together-state').textContent = 'Our next shared silence. The gathering opens 5 minutes before the hour.';
    sitBtn.disabled = true;
    sitBtn.textContent = 'Sit together now';
    $('#together-sit-hint').textContent = 'Opens 5 minutes before — ' + fmtLocalTime(sit.start - 5*60000) + ' your time.';
  }
  if(SIT_ROOM_URL){
    joinBtn.disabled = !st.current;
    joinBtn.textContent = st.current ? 'Join live room' : 'Join live room — opens 5 minutes before';
  } else {
    joinBtn.disabled = false;
    joinBtn.textContent = 'Join live room';
  }
  if(TOG.gathering && TOG.sit){
    if(now >= TOG.sit.start){ beginTogetherSit(TOG.sit); return; }
    $('#gathering-count').textContent = fmtGathering(TOG.sit.start - now);
  }
}
function startTogetherTick(){
  stopTogetherTick();
  TOG.tick = setInterval(()=>{ tickTogether(); renderTogetherSchedule(); }, 1000);
}
function stopTogetherTick(){ clearInterval(TOG.tick); TOG.tick = 0; }
function cancelGathering(){
  TOG.gathering = false; TOG.sit = null;
  const g = $('#together-gathering'); if(g) g.classList.add('hidden');
}
function startGathering(sit){
  TOG.gathering = true; TOG.sit = sit;
  $('#together-gathering').classList.remove('hidden');
  $('#gathering-count').textContent = fmtGathering(sit.start - Date.now());
  $('#together-gathering').scrollIntoView({ behavior: REDUCED ? 'auto' : 'smooth', block:'center' });
  bell(396, 1.2, 0.045);
  Voice.say('We gather in shared silence. Sit tall, and breathe naturally. The bell will open our sitting at the hour.');
  tickTogether();
}
function beginTogetherSit(sit){
  cancelGathering();
  stopTogetherTick();
  startSilence(SIT_MINUTES, false, { together:true, endAtMs:sit.end, sitLabel:sit.label });
}
$('#together-sit-now').addEventListener('click',()=>{
  const st = sitState(Date.now());
  if(!st.current) return;
  audio();
  if(Date.now() < st.current.start) startGathering(st.current);
  else beginTogetherSit(st.current);
});
$('#gathering-leave').addEventListener('click',()=>{ cancelGathering(); Voice.stop(); tickTogether(); });
$('#together-join').addEventListener('click',()=>{
  const status = $('#together-room-status');
  if(SIT_ROOM_URL){
    const st = sitState(Date.now());
    if(st.current){ window.open(SIT_ROOM_URL, '_blank', 'noopener'); status.textContent = 'The live room is opening in a new tab. Namaste.'; }
    else status.textContent = 'The live room opens 5 minutes before each sit. Until then, rest here — the gathering is near.';
    return;
  }
  status.textContent = 'Our live room opens with our first hosted sit. Until then, we sit together in shared silence at the same hour — the shared silence above works today, with the same bell for everyone.';
  chime();
});
$('#together-reminder-on').addEventListener('change', e=>{
  const on = e.target.checked;
  store.set('together-reminder', on);
  const st = $('#together-reminder-status');
  if(on && 'Notification' in window && Notification.permission==='default'){
    Notification.requestPermission().then(perm=>{
      st.textContent = perm==='granted'
        ? 'Reminders on. A gentle bell will find you 10 minutes before each sit.'
        : 'Reminders on in the app. Notifications are off, so the bell rings here while the app is open.';
    }).catch(()=>{ st.textContent = 'Reminders on. A gentle bell will find you while the app is open.'; });
  } else {
    st.textContent = on ? 'Reminders on. A gentle bell will find you 10 minutes before each sit, while the app is open.' : 'Reminders off. The quiet is yours.';
  }
});
function fireTogetherReminder(sit){
  chime();
  if('Notification' in window && Notification.permission==='granted'){
    try{ new Notification('Kriya Breathing', { body:'We sit together in 10 minutes.' }); }catch(e){}
  }
  toastMode = 'together';
  $('#presence-toast-title').textContent = 'We sit together in 10 minutes.';
  $('#presence-toast-sub').textContent = sit.label + ' IST · ' + fmtLocalTime(sit.start) + ' your time. Find your cushion — the gathering opens 5 minutes before.';
  $('#presence-pause-btn').textContent = 'Open Sit Together';
  $('#presence-toast').classList.remove('hidden');
}
function togetherReminderCheck(){
  if(!store.get('together-reminder', false)) return;
  const now = Date.now();
  const st = sitState(now);
  const sit = st.upcoming;
  if(!sit) return;
  if(now < sit.start - 10*60000 || now >= sit.start) return;
  const key = String(sit.start);
  if(store.get('together-reminder-fired', '') === key) return;
  store.set('together-reminder-fired', key);
  fireTogetherReminder(sit);
}
setInterval(togetherReminderCheck, 20000);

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
