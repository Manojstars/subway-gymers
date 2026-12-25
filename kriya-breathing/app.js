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
/* Production-32: debounce helper for search inputs — filtering runs
   once after typing pauses, not on every keystroke. */
function kbDebounce(fn, ms){ let t = null; return function(...args){ clearTimeout(t); t = setTimeout(()=>fn.apply(this, args), ms); }; }
function kbIdempotencyKey(){ return (window.crypto && crypto.randomUUID) ? crypto.randomUUID() : 'web-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 12); }
/* v0.9.1: live reduced-motion check — OS preference (tracked if it changes
   mid-session) or an in-app 'reduced-motion' setting if one is ever added
   (none exists today; checked so the gate is already honoured). */
let kbReducedMedia = REDUCED;
function kbReduced(){
  if(kbReducedMedia) return true;
  try{ return store.get('reduced-motion', false) === true; }catch(e){ return false; }
}
function kbPaintReduced(){ document.documentElement.classList.toggle('kb-reduced', kbReduced()); }

/* ---------------- Durable state: localStorage mirror + IndexedDB (U7) ----------------
   localStorage stays the synchronous read path (deep links, caution gates);
   every write also lands in IndexedDB ('kb-store'), and on boot IDB values
   are restored over the mirror. Session history lives only in IDB. */
const store = {
  get(k, d){ try{ const v = localStorage.getItem('kb-'+k); return v===null? d : JSON.parse(v); }catch(e){ return d; } },
  set(k, v){ try{ localStorage.setItem('kb-'+k, JSON.stringify(v)); }catch(e){} idbPut('kv', {k, v}).catch(()=>{}); }
};
/* ---------------- v0.2.0: local funnel, language, theme ----------------
   Funnel counters are local-only (this device), shown in Your Journey.
   Nothing leaves the device. */
function funnel(ev){
  try{
    const f = store.get('funnel', {});
    f[ev] = (f[ev]||0)+1;
    f._last = ev; f._at = Date.now();
    store.set('funnel', f);
  }catch(e){}
}
/* ---------------- Optional Google account (v0.3.0) ----------------
   The account is optional forever: the full practice works without
   one. Sign-in gives Premium a cross-device restore identity and
   prepares optional sync later. The diary is never uploaded.
   Fill GOOGLE_WEB_CLIENT_ID with the Google Cloud web client ID to
   activate; empty = the account card explains honestly. The ID token
   is decoded locally for display only (no backend yet). */
const GOOGLE_WEB_CLIENT_ID = '631250408398-9lek27c3dl4p9no506d4k7btn5geel62.apps.googleusercontent.com';
function accountProfile(){ return store.get('account-profile', null); }
function parseIdTokenPayload(jwt){
  try{
    const part = String(jwt||'').split('.')[1]; if(!part) return null;
    const b64 = part.replace(/-/g,'+').replace(/_/g,'/');
    const json = decodeURIComponent(atob(b64).split('').map(c=>'%'+('00'+c.charCodeAt(0).toString(16)).slice(-2)).join(''));
    const p = JSON.parse(json);
    // Anti-slop gate 2026-12-20: validate claims like Android does.
    // Signature cannot be checked client-side; display-only identity.
    if(!p.sub || !p.email) return null;
    if(p.aud !== GOOGLE_WEB_CLIENT_ID) return null;
    if(p.iss !== 'https://accounts.google.com' && p.iss !== 'accounts.google.com') return null;
    if(!p.exp || p.exp*1000 < Date.now()) return null;
    if(p.email_verified !== true && p.email_verified !== 'true') return null;
    const pic = (typeof p.picture==='string' && /^https:\/\/[a-z0-9.-]*googleusercontent\.com\//i.test(p.picture)) ? p.picture : null;
    return { sub:p.sub, email:p.email, name:p.name || String(p.email).split('@')[0],
             avatarUrl:pic, signedInAt:Date.now() };
  }catch(e){ return null; }
}
function onGoogleCredential(resp){
  const prof = parseIdTokenPayload(resp && resp.credential);
  if(!prof) return;
  store.set('account-profile', prof);
  funnel('account_signed_in');
  if(typeof WF !== 'undefined' && WF.active){
    WF.googleSub = prof.sub;
    if(!WF.name) WF.name = prof.name || '';
    WF.step = 1;
    renderWelcome();
    return;
  }
  const p = getProfile();
  if(p){ p.googleSub = prof.sub; saveProfile(p); }
  paintProfileChip();
  renderJourneyView();
}
function initGoogleSignIn(host){
  if(!GOOGLE_WEB_CLIENT_ID || !window.google || !google.accounts || !google.accounts.id) return false;
  google.accounts.id.initialize({ client_id: GOOGLE_WEB_CLIENT_ID, callback: onGoogleCredential });
  google.accounts.id.renderButton(host, { theme:'outline', size:'large', text:'signin_with', shape:'pill' });
  return true;
}
function signOutAccount(){
  store.set('account-profile', null);
  try{ if(window.google && google.accounts) google.accounts.id.disableAutoSelect(); }catch(e){}
  const p = getProfile();
  if(p && p.googleSub){ delete p.googleSub; saveProfile(p); }
  paintProfileChip();
  renderJourneyView();
}
async function deleteAccountAndData(){
  // Go-Live A3: erase the account and every local trace on this device,
  // including the v0.5.0 welcome profile (kb-profile-v050).
  store.set('account-profile', null);
  try{ localStorage.removeItem('kb-profile-v050'); }catch(e){}
  try{ Object.keys(localStorage).filter(k=>k.startsWith('kb-')).forEach(k=>localStorage.removeItem(k)); }catch(e){}
  try{ await new Promise(res=>{ const r = indexedDB.deleteDatabase('kriya-breathing'); r.onsuccess=r.onerror=r.onblocked=()=>res(); }); }catch(e){}
  try{ if(window.google && google.accounts) google.accounts.id.disableAutoSelect(); }catch(e){}
  location.reload();
}
/* ---------------- v0.5.0 profile (welcome flow) ----------------
   Stored in localStorage 'kb-profile-v050' as {name, ageBand, intention,
   googleSub?}. Local-only: nothing here leaves the device. Age is a band,
   never a birth date. Under-18 (DPDP): no account, no Premium purchase —
   free practice only, with local preferences. */
const AGE_BANDS = [
  {v:'under18', t:'Under 18'}, {v:'18-24', t:'18–24'}, {v:'25-34', t:'25–34'},
  {v:'35-44', t:'35–44'}, {v:'45-54', t:'45–54'}, {v:'55-64', t:'55–64'},
  {v:'65+', t:'65+'}, {v:'unspecified', t:'Prefer not to say'}
];
const INTENTIONS = [
  {v:'calm', t:'Calm mind', d:'A quieter, steadier mind'},
  {v:'deeper', t:'Deeper meditation', d:'Go further within — Hong-Sau and the deepening practices first'},
  {v:'learn', t:'Learn the path', d:'Understand Kriya, step by step — foundations first'},
  {v:'daily', t:'Daily discipline', d:'A steady daily sitting — short daily sits first'}
];
function getProfile(){ const p = store.get('profile-v050', null); return (p && typeof p==='object' && 'ageBand' in p) ? p : null; }
function saveProfile(p){ store.set('profile-v050', p); }
function isUnder18(){ const p = getProfile(); return !!p && p.ageBand==='under18'; }
function isSenior(){ const p = getProfile(); return !!p && (p.ageBand==='55-64' || p.ageBand==='65+'); }
function profileName(){ const p = getProfile(); return p && p.name ? String(p.name).trim() : ''; }
function firstNameOf(name){ const n = String(name||'').trim(); return n ? n.split(/\s+/)[0] : ''; }
function greetingText(){
  const h = new Date().getHours();
  const part = h < 12 ? 'Good morning' : (h < 17 ? 'Good afternoon' : 'Good evening');
  const fn = firstNameOf(profileName());
  return fn ? part + ', ' + fn : part;
}
function ageBandLabel(v){ const b = AGE_BANDS.find(x=>x.v===v); return b ? b.t : 'Prefer not to say'; }
function intentionLabel(v){ const i = INTENTIONS.find(x=>x.v===v); return i ? i.t : 'Not set'; }
const GUARDIAN_COPY = 'Under India’s DPDP Act, an account and Premium need a parent or guardian’s consent, so those stay off for now. Your free practice is fully available with no account — we store only your local preferences on this device.';
function paintProfileChip(){
  document.querySelectorAll('[data-profile-chip]').forEach(chip=>{
    const acct = accountProfile();
    const name = profileName() || (acct && acct.name) || '';
    const fn = firstNameOf(name);
    const face = acct && acct.avatarUrl
      ? `<span class="pc-face"><img src="${esc(acct.avatarUrl)}" alt=""></span>`
      : `<span class="pc-face">${fn ? esc(fn[0].toUpperCase()) : icon('user')}</span>`;
    chip.innerHTML = face + `<span class="pc-name">${esc(fn || 'Profile')}</span>`;
    chip.setAttribute('aria-label', fn ? ('Profile and settings for ' + fn) : 'Your profile and settings');
  });
  const g = $('#breathe-greeting');
  if(g){
    if(getProfile()){ g.textContent = greetingText(); g.classList.remove('hidden'); }
    else g.classList.add('hidden');
  }
  const fp = $('#foot-premium');
  if(fp) fp.classList.add('hidden'); // Premium hidden (not on sale): no upsell surface; #/premium stays an honest free-state page for deep links
}
function openProfileSettings(){
  show('journey');
  setTimeout(()=>{ const el = $('#profile-card'); if(el) el.scrollIntoView({behavior:'smooth', block:'start'}); }, 380);
}
function mountGoogleButton(host){
  if(!host) return;
  if(isUnder18()){ host.innerHTML = ''; return; }
  let tries = 0;
  const attempt = ()=>{
    if(!host.isConnected) return;
    if(initGoogleSignIn(host)) return;
    if(++tries < 9){ setTimeout(attempt, 400); return; }
    host.innerHTML = '<p class="wf-note" style="text-align:center">Google sign-in isn’t available right now — you can continue without an account. Your practice is fully free either way.</p>';
  };
  attempt();
}
/* Gentler defaults for 55+: shortest offered length/count, gentlest level. */
function gentleDefault(t, o){
  if(!isSenior() || !o) return o ? o.def : undefined;
  if(o.key==='minutes' || o.key==='breaths' || o.key==='level'){
    const nums = (o.choices||[]).map(c=>c.v).filter(v=>typeof v==='number');
    if(nums.length) return Math.min(...nums);
  }
  return o.def;
}
function getLang(){ return store.get('lang','en')==='hi' ? 'hi' : 'en'; }
function setLang(l){
  store.set('lang', l==='hi'?'hi':'en');
  document.documentElement.lang = l==='hi'?'hi':'en';
  if(window.Voice) Voice.voice = null;
  renderHome(); renderHomeExtras(); paintLangToggle();
  const v = document.querySelector('.view.active');
  if(v && v.id==='view-learn') renderLearn();
  if(v && v.id==='view-journey') renderJourneyView();
  if(v && v.id==='view-kriyaba'){ kriyabaState.hindi = getLang()==='hi'; renderKriyaba(); }
}
const HI_CUES = [
  [/Breathe in/g,'साँस अंदर'],[/Breathe out/g,'साँस बाहर'],[/Breathe in —/g,'साँस अंदर —'],
  [/Hold/g,'रोकें'],[/Release/g,'छोड़ें'],[/Settle in/g,'स्थिर हो जाएँ'],[/Settle/g,'स्थिर'],
  [/stroke/g,'चरण'],[/Round/g,'चक्र'],[/Cycle/g,'चक्र'],[/Begin/g,'शुरू करें'],
  [/Let it/g,'छोड़ दें'],[/Rest/g,'विश्राम'],[/Finish/g,'समापन'],[/deep breath/gi,'गहरी साँस'],
  [/Through the nose/g,'नाक से'],[/sit tall/gi,'रीढ़ सीधी रखें'],[/Watch the breath/g,'साँस को देखें'],
  [/Attention gently between the eyebrows/g,'ध्यान कोमलता से भौंहों के बीच'],
  [/Sit tall/g,'रीढ़ सीधी रखें'],[/Let the breath flow naturally/g,'साँस को स्वाभाविक बहने दें'],
  [/Slowly open your eyes/g,'धीरे-धीरे आँखें खोलें'],[/Carry this stillness with you/g,'यह शांति अपने साथ ले जाएँ'],
  [/May the fruits of this practice bless all beings/g,'इस साधना का फल सभी प्राणियों के लिए मंगल हो'],
  [/Thank you for this beautiful experience/g,'इस सुंदर अनुभव के लिए धन्यवाद'],
  [/Babaji, be with me in this practice/g,'बाबाजी, इस साधना में मेरे साथ रहें'],
  [/Let this sitting be an offering/g,'यह बैठक एक अर्पण हो'],[/Namaste/g,'नमस्ते'],
  [/One long breath out/g,'एक लंबी साँस बाहर'],[/Breathe smoothly/g,'सहज साँस लें'],
  [/Inhale/g,'साँस अंदर'],[/Exhale/g,'साँस बाहर'],[/Hum/g,'गुनगुनाएँ'],[/Gaze/g,'दृष्टि'],
  [/Left/g,'बाएँ'],[/Right/g,'दाएँ'],[/nostril/gi,'नासिका']
];
function hiText(t){
  if(getLang()!=='hi' || !t) return t;
  let out = String(t);
  for(const [re,rep] of HI_CUES) out = out.replace(re, rep);
  return out;
}
function applyTheme(){
  const t = store.get('theme','auto');
  if(t==='dark'||t==='light') document.documentElement.dataset.theme = t;
  else delete document.documentElement.dataset.theme;
  paintThemeToggle();
}
function isDarkNow(){
  const t = store.get('theme','auto');
  if(t==='dark') return true; if(t==='light') return false;
  return !!(window.matchMedia && matchMedia('(prefers-color-scheme: dark)').matches);
}
function paintThemeToggle(){
  const b = $('#theme-toggle'); if(!b) return;
  b.innerHTML = icon(isDarkNow()?'sun':'moon') + '<span>' + (isDarkNow()?'Light':'Dark') + '</span>';
}
function paintLangToggle(){
  const b = $('#lang-toggle'); if(!b) return;
  b.textContent = getLang()==='hi' ? 'हिन्दी · EN' : 'EN · हिन्दी';
}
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
async function logHistory(entry){ try{ await idbPut('history', entry); }catch(e){} store.set('last-practice-at', entry.at||Date.now()); renderJourney(); renderWeekly(); }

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
function defaultOptsFor(t){ const o={}; (t.options||[]).forEach(x=>o[x.key]=gentleDefault(t, x)); return o; }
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
    u.lang = getLang()==='hi' ? 'hi-IN' : 'en-IN';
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
   tag:'The cooling-sensation breath', meta:'26 breaths',
   purpose:'Tradition calls this a cooling breath — a cooling sensation, not a measured drop in body temperature. Practised slowly, sipping the air through a curled tongue.',
   pattern:'Curl your tongue into a tube and sip the air in slowly (about 5 seconds). Close your mouth and breathe out through the nose (about 5 seconds) — about six breaths a minute. Counted in breaths, not minutes.',
   caution:'Keep the inhale gentle — never force a deep gasp through the curl. Avoid in very cold weather or with a irritated throat. Stop if dizzy.',
   art:'neutral', heroPos:'center 15%',
   options:[
     {key:'breaths', label:'Breaths', def:26, choices:[{v:26,t:'26 breaths'},{v:52,t:'52 breaths'},{v:108,t:'108 · deep practice'}]},
     {key:'form', label:'Form', def:'sitali', choices:[{v:'sitali',t:'Sitali · curled tongue'},{v:'sitkari',t:'Sitkari · through teeth'}]}
   ]},
 { id:'segmented', name:'Segmented Breath', section:'kundalini', icon:'segmented', difficulty:'Beginner',
   tag:'Measured breath, in equal strokes', meta:'3 min · 4:4',
   purpose:'Segmented breaths divide each breath into equal parts with a tiny pause between. The KRI manual links the 4:4 rhythm with clarity and alertness (traditional claim).',
   pattern:'Breathe in through the nose in 4 equal strokes, then out in 4 equal strokes — a gentle staircase, each stroke a slow second or so, never gasping. Ratios change the character: 8:8 to calm, 4 in : 8 out to let go.',
   caution:'Keep the strokes soft. The pause between strokes is a slight suspension, not a held breath. Stop if dizzy.',
   art:'neutral', heroPos:'center 15%',
   options:[
     {key:'ratio', label:'Ratio', def:'4:4', choices:[{v:'4:4',t:'4 : 4 · Clarity'},{v:'8:8',t:'8 : 8 · Calm'},{v:'4:8',t:'4 in : 8 out · Let go'}]},
     {key:'minutes', label:'Session length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'eightstroke', name:'8 Stroke Breath', section:'kundalini', icon:'eightstroke', difficulty:'Beginner',
   tag:'Energy and stress release', meta:'3 min',
   purpose:'Taught for energy and stress release — the counting itself is said to force full breath awareness. Breathe with Babaji — his chest rises with each stroke, and softens as you exhale.',
   pattern:'Sit tall. Breathe in through the nose in 8 equal strokes, filling the lungs step by step. Breathe out in one deep, powerful stroke. Start with 3–7 minutes; the traditional practice is 11.',
   caution:'Ease off or stop if you feel dizzy. Keep the strokes comfortable, never forced. The book finish (Praana, Praanee, Praanayam, KRI) holds the breath 15–20 seconds with shoulder rolls — skip the holds if you are pregnant or have high blood pressure.',
   cautionGate:{ title:'Before you begin 8 Stroke Breath',
     text:'The finishing sequence holds the breath for 15–20 seconds with shoulder rolls. Skip the holds if you are pregnant or have high blood pressure or a heart condition, keep every stroke comfortable, and stop if dizzy. This breath is energising, never calming.' },
   art:'neutral', heroPos:'center 15%',
   options:[
     {key:'minutes', label:'Session length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:7,t:'7 min'},{v:11,t:'11 min · traditional'}]}
   ]},
 { id:'antarnaad', name:'Antar Naad', section:'kundalini', icon:'antarnaad', difficulty:'Beginner',
   tag:'Mantra meditation · full-moon form; everyday form is still', meta:'11 min',
   purpose:'“Antar Naad” means inner sound. A mantra-and-mudra meditation — no breath counting: your breath stays natural. The hand journey from navel to brow is the full-moon form, as taught by Imagine Yoga Academy; the everyday form is still, hands resting, mantra alone.',
   pattern:'Palms together at the navel. On SA RE SA SA the hands rise slowly; on SA RANG they open like a lotus at the brow. On HAR RE HAR HAR the fingers turn down and the hands float back to the navel. 11 minutes for beginners, up to 31.',
   caution:'No breath cautions — the breath is natural. Rest your hands in your lap for a cycle whenever your shoulders tire.',
   art:'moon', heroPos:'center 15%',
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
   art:'satkriya', heroPos:'center 15%',
   options:[
     {key:'minutes', label:'Practice length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'oneminute', name:'One-Minute Breath', section:'kundalini', icon:'oneminute', difficulty:'Intermediate–Advanced',
   tag:'One breath per minute, built step by step', meta:'Level 2 · 5 min',
   purpose:'The advanced Kundalini benchmark: one complete breath lasting a whole minute. Tradition claims profound calm and meditative depth. It is a goal to grow toward — the levels build you there gently.',
   pattern:'Breathe in, hold, and breathe out for equal counts of time — 5-5-5 at Level 1, growing to the full 20-20-20 at Level 4. The app suggests levelling up only after a week of comfortable practice.',
   caution:'Breath retention is involved: the hold must always feel soft — never strain, and release the hold early if you need to. Not for pregnancy or uncontrolled high blood pressure. Stop if dizzy.',
   cautionGate:{ title:'Before you begin One-Minute Breath',
     text:'This is a retention practice — up to 20 seconds held at the full level. Build up level by level, keep the hold soft, and release it early whenever it strains. Not for pregnancy or uncontrolled high blood pressure. Stop if dizzy.' },
   art:'neutral', heroPos:'center 15%',
   options:[
     {key:'level', label:'Level', def:10, choices:[{v:5,t:'Level 1 · 5-5-5'},{v:10,t:'Level 2 · 10-10-10'},{v:15,t:'Level 3 · 15-15-15'},{v:20,t:'Level 4 · 20-20-20'}]},
     {key:'minutes', label:'Session length', def:5, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'breathoffire', name:'Breath of Fire', section:'kundalini', icon:'breathoffire', difficulty:'Intermediate',
   tag:'The foundational fire breath', meta:'3 rounds · gentle pace',
   purpose:'Agni Pran — the foundational Kundalini breath. Tradition claims it energises. It does not oxygenate the brain — fast breathing lowers carbon dioxide, which is why lightheadedness can occur. Energising and arousing, never calming. Rapid, even breathing through the nose, powered from the navel, with no pauses.',
   pattern:'Exhale — navel pulls in and up. Inhale — navel releases and the breath flows in by itself. Equal in, equal out, no pauses. Beginners build gently toward 1 breath per second — each round eases in over its first seconds — in 1-minute rounds with rests.',
   caution:'Avoid during pregnancy and menstruation. Stop at once if dizzy. If you have a medical condition, check with your healthcare provider first. When in doubt, 3HO itself recommends Long Deep Breathing instead — offered on the caution screen.',
   cautionGate:{ title:'Before you begin Breath of Fire',
     text:'Please do not practise Breath of Fire during pregnancy or menstruation, and stop at once if you feel dizzy. If you have a medical condition, check with your healthcare provider first. When in doubt, choose Long Deep Breathing instead — 3HO recommends it as the safe alternative.' },
   art:'neutral', heroPos:'center 15%',
   options:[
     {key:'pace', label:'Pace', def:1, choices:[{v:1,t:'Gentle · builds to 1 / sec'},{v:2,t:'Classic · builds to 2 / sec'},{v:3,t:'Strong · builds to 3 / sec'}]}
   ]},
 { id:'hongsau', name:'Hong-Sau', section:'yogananda', icon:'hongsau', difficulty:'Beginner',
   tag:'Watch the breath — “I am Spirit”', meta:'10 min + stillness',
   purpose:'The concentration technique of the Yogananda path. Hong-Sau means “I am He — I am Spirit.” You do not control the breath at all: you simply watch it, and let the mind settle. Taught publicly by Ananda, in Yogananda’s lineage.',
   pattern:'Sit erect, eyes closed, gaze gently at the point between the eyebrows. Mentally chant “Hong” as the breath flows in, “Sau” as it flows out. The app first learns your natural pace from three taps — then it follows you, never the reverse. Ends with a deep breath and five minutes of stillness.',
   caution:'The gentlest practice in this app — no breath control, no retention in the core practice. The optional even-count preparation includes a short hold; skip it if retention is inadvisable for you (pregnancy, high blood pressure).',
   art:'neutral', heroPos:'center 15%',
   options:[
     {key:'minutes', label:'Practice length', def:10, choices:[{v:10,t:'10 min'},{v:15,t:'15 min'},{v:20,t:'20 min'}]},
     {key:'prep', label:'Preparation', def:'yes', choices:[{v:'yes',t:'Even-count prep · 8-8-8'},{v:'no',t:'Skip prep'}]}
   ]},
 { id:'longdeep', name:'Long Deep Breathing', section:'kundalini', icon:'wave', difficulty:'Beginner',
   tag:'The breath beneath all breaths', meta:'3 min', free:true,
   purpose:'A slow, full inhale filling belly, ribs and chest in one wave, and a complete exhale. The tradition\'s own safe alternative whenever a stronger practice is in doubt. Slow, deliberate breathing settling stress is the part modern research supports.',
   pattern:'Inhale slowly: belly rises, ribs widen, chest lifts — one continuous wave, about six seconds in and eight out, near four breaths a minute. Exhale slowly and completely, letting the wave recede. No count to keep; the slowness itself is the teacher.',
   caution:'Keep the breath comfortable, never forced to maximum. Return to natural breathing if dizzy.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'ratio', phases:[{n:'Breathe in',s:6,from:0,to:1,cue:'Breathe in — <span class="gold-word">belly, ribs, chest</span>',sub:'One slow wave',say:'Breathe in. Belly, ribs, chest.'},{n:'Breathe out',s:8,from:1,to:0,cue:'Breathe out — <span class="gold-word">slowly, completely</span>',sub:'Let the wave recede',say:'Breathe out, slowly and completely.'}]},
   options:[{key:'minutes',label:'Session length',def:3,choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}]},
 { id:'comeback', name:'Come Back to Yourself', section:'kundalini', icon:'heart', difficulty:'Beginner',
   tag:'5-5-5 heart-mudra recentering', meta:'3 min',
   purpose:'As taught by Imagine Yoga Academy — an in-the-moment recentering for the moments life knocks you off centre: hands resting at the heart, four slow breaths a minute. Start with a few rounds and add more day by day.',
   pattern:'Sit tall, hands at the heart. Inhale 5 seconds, hold 5, exhale 5. If you are pregnant or have a heart or blood-pressure condition, use the no-hold version: 5 in, 5 out.',
   caution:'Skip the hold if pregnant, or with a heart or blood-pressure condition. Return to natural breath if dizzy.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'ratio', phases:[{n:'Breathe in',s:5,from:0,to:1,cue:'Breathe in — <span class="gold-word">5</span>',sub:'Hands at the heart',say:'Breathe in, five.'},{n:'Hold',s:5,from:1,to:1,cue:'Hold — <span class="gold-word">5</span>',sub:'Skip the hold if it strains',say:'Hold, five.'},{n:'Breathe out',s:5,from:1,to:0,cue:'Breathe out — <span class="gold-word">5</span>',sub:'Come back to yourself',say:'Breathe out, five.'}]},
   options:[{key:'minutes',label:'Session length',def:3,choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]},{key:'hold',label:'Hold',def:'yes',choices:[{v:'yes',t:'With hold · 5-5-5'},{v:'no',t:'No-hold · 5-5'}]}]},
 { id:'kirtankriya', name:'Kirtan Kriya', section:'kundalini', icon:'sound', difficulty:'Beginner',
   tag:'Saa Taa Naa Maa · fingertip mudras', meta:'11 min',
   purpose:'The five primal sounds with moving fingertip mudras — Yogi Bhajan is quoted in the tradition calling it the most important meditation in Kundalini Yoga. Saa: infinity, Taa: life, Naa: death/change, Maa: rebirth. Research claims about memory are reported as claims, not promises.',
   pattern:'Sit tall, wrists on knees. On Saa touch thumb to index finger, Taa to middle, Naa to ring, Maa to little finger, cycling. Chant aloud, then whisper, then silently (twice as long), then whisper, then aloud. Imagine energy entering the crown and projecting through the brow point.',
   caution:'Follow the sequence and ratios rather than improvising. No breath retention is involved. Stop if dizzy or unwell.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'mantra', syllables:['Saa','Taa','Naa','Maa'], sylSec:1.25, fingerCues:['thumb to index finger','thumb to middle finger','thumb to ring finger','thumb to little finger'], phases:[{n:'Chant aloud',f:1/6,say:'Chant aloud. Saa, Taa, Naa, Maa.'},{n:'Whisper',f:1/6,say:'Now whisper the mantra.'},{n:'Silent',f:2/6,say:'Now vibrate silently, within.'},{n:'Whisper',f:1/6,say:'Whisper again.'},{n:'Chant aloud',f:1/6,say:'Chant aloud to close.'}]},
   options:[{key:'minutes',label:'Session length',def:11,choices:[{v:11,t:'11 min'},{v:12,t:'12 min'},{v:31,t:'31 min'}]}]},
 { id:'egoeradicator', name:'Ego Eradicator', section:'kundalini', icon:'flame2', difficulty:'Intermediate',
   tag:'Arms at 60° · fire breath', meta:'3 min',
   purpose:'A Kundalini meditation taught to clear the mind and build radiant strength: arms raised at 60 degrees, thumbs extended up, with Breath of Fire. Tradition claims it opens the lungs and heart centre; receive that as the tradition\'s claim.',
   pattern:'Sit tall, raise the arms to 60 degrees, curl the fingertips into the pads at the base of the fingers, thumbs extended up toward the sky (the current KRI form). Breathe Breath of Fire for the round, then inhale deep, hold briefly, and lower the arms slowly. Rest between rounds.',
   caution:'All Breath of Fire cautions apply: avoid during pregnancy and menstruation, stop if dizzy, check with a healthcare provider if you have a medical condition. Lower the arms and rest whenever shoulders tire.',
   cautionGate:{title:'Before you begin Ego Eradicator',text:'This practice uses Breath of Fire with arms raised. Please do not practise during pregnancy or menstruation, and stop at once if dizzy. If you have a medical condition, check with your healthcare provider first. Lower your arms and rest whenever your shoulders tire.'},
   art:'neutral', heroPos:'center 15%',
   engine:{type:'rapid', pace:1, roundSec:60, restSec:30, cue:'Arms at <span class="gold-word">60 degrees</span> — fire breath', sub:'Thumbs up · navel pumps', say:'Raise the arms to sixty degrees. Breath of Fire.'},
   options:[{key:'minutes',label:'Session length',def:3,choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:7,t:'7 min'}]}]},
 { id:'layayoga', name:'Laya Yoga Kriya', section:'kundalini', icon:'wave', difficulty:'Intermediate',
   tag:'Rhythmic chant with the breath', meta:'11 min',
   purpose:'A Kundalini kriya of rhythmic chanting locked to the breath, taught to dissolve the ego\'s resistance and awaken the dormant energy. The mantra and breath move as one rhythm until the rhythm carries you.',
   pattern:'Sit tall. Chant the mantra in rhythm with a steady breath — inhale with the first phrase, exhale with the second — keeping an even, unhurried pace. Let the sound ride the breath rather than pushing it.',
   caution:'Keep the pace comfortable and the voice soft. Rest in silence for a minute afterwards. Stop if dizzy.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'mantra', syllables:['Ek','Ong','Kar','Sat Nam'], sylSec:1.75, phases:[{n:'Chant with breath',f:1,say:'Chant with the breath. Ek Ong Kar, Sat Nam.'}]},
   options:[{key:'minutes',label:'Session length',def:11,choices:[{v:5,t:'5 min'},{v:11,t:'11 min'},{v:31,t:'31 min'}]}]},
 { id:'chakra-anusandhana', name:'Chakra Anusandhana', section:'satyananda', icon:'spine', difficulty:'Beginner',
   tag:'Exploring the spinal centres · Bihar School', meta:'9 rounds',
   purpose:'Kriya No. 2 of the Bihar School series: locating each chakra and its frontal contact point, ascending and descending, to familiarise you with the two psychic passages used throughout the series. Preparatory — and quietly profound. Kundalini Tantra states it is not a practice book and not for self-teaching — learn the series with a Bihar School teacher.',
   pattern:'Fix awareness at mooladhara (perineum). Ascend the frontal passage, naming each point: mooladhara, swadhisthana, manipura, anahata, vishuddhi, ajna, bindu. Descend the spinal passage back down. Ascent plus descent is one round; nine rounds. Awareness keeps moving — never force concentration.',
   caution:'Do not strain physically or mentally. If you feel nothing at a centre, nothing is wrong — maps reward patient travellers.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'awareness', points:['Mooladhara — perineum','Swadhisthana — pubic bone','Manipura — navel','Anahata — sternum','Vishuddhi — throat pit','Ajna — eyebrow centre','Bindu — top-back of head'], pointSec:6, rounds:9, say:'Chakra Anusandhana. Let awareness travel from centre to centre.'},
   options:[{key:'minutes',label:'Session length',def:5,choices:[{v:5,t:'5 min · 9 rounds'},{v:11,t:'11 min · slower'}]}]},
 { id:'trataka', name:'Trataka', section:'classical', icon:'eye', difficulty:'Beginner',
   tag:'Steady gazing · classical shat-kriya', meta:'5 min',
   purpose:'Steady gazing at a fixed point — traditionally a candle flame — until the eyes water slightly, then closing the eyes and holding the after-image. Taught to steady attention and rest the wandering eyes. Here a soft point of light replaces the flame.',
   pattern:'Gaze softly at the point of light without blinking, for as long as is comfortable. When the eyes ask, close them and watch the after-image at the brow. Rest, then gaze again. Never stare hard — the gaze is steady, not strained.',
   caution:'Skip with eye conditions, recent eye surgery, or if gazing brings headache. Blink whenever you need to — comfort over duration, always.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'gaze', gazeSec:45, restSec:30, point:'light', say:'Trataka. Gaze softly at the point of light. Blink whenever you need to.'},
   options:[{key:'minutes',label:'Session length',def:5,choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}]},
 { id:'shambhavi', name:'Shambhavi Practice', section:'satyananda', icon:'eye', difficulty:'Intermediate',
   tag:'Brow-point gazing · Bihar School', meta:'7 min',
   purpose:'Shambhavi, Kriya No. 12 of the Bihar School series, turns the gaze toward the eyebrow centre — the seat of attention — holding awareness at ajna while the breath flows naturally. The gaze is gentle, never crossed or strained.',
   pattern:'Close the eyes and let the gaze rest upward toward the point between the eyebrows, without crossing the eyes or straining them. Rest attention there while the breath flows naturally. Release the gaze whenever it tires, then return.',
   caution:'Never strain or cross the eyes. Release at once if there is eye pain or headache. Skip with eye conditions.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'gaze', gazeSec:60, restSec:20, point:'brow', say:'Shambhavi. Let the gaze rest gently toward the brow point. Never strain.'},
   options:[{key:'minutes',label:'Session length',def:7,choices:[{v:5,t:'5 min'},{v:7,t:'7 min'},{v:11,t:'11 min'}]}]},
 { id:'sushumna-darshan', name:'Sushumna Darshan', section:'satyananda', icon:'spine', difficulty:'Intermediate',
   tag:'Drawing the centres — the spine seen from within', meta:'15 min',
   purpose:'Breath and awareness are unrelated in this kriya: breathe normally while you build each centre as if drawing with a pencil, then see all the centres at one glance. Kundalini Tantra states it is not a practice book and not for self-teaching — learn the series with a Bihar School teacher.',
   pattern:'Build mooladhara as a square with triangle and four petals, swadhisthana as a crescent circle of six petals, manipura as a fiery triangle of ten, anahata as two interlaced triangles of twelve, vishuddhi as a nectar drop of sixteen, ajna as an Om of two petals, bindu as a crescent with a tiny circle, and sahasrara as a thousand-petalled circle. Finally, rest with the whole spine in view.',
   caution:'Do not link the breath to the drawing. If a centre will not form, rest awareness at its place and move on — the drawing is an offering, not a test.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'awareness', points:['Mooladhara — square, triangle, four petals','Swadhisthana — crescent circle, six petals','Manipura — fiery triangle, ten petals','Anahata — two interlaced triangles, twelve petals','Vishuddhi — nectar drop, sixteen petals','Ajna — Om in a circle, two petals','Bindu — crescent with a tiny circle','Sahasrara — a thousand petals','All the centres at one glance'], pointSec:20, rounds:1, say:'Sushumna Darshan. Build each centre as if drawing with a pencil. Breathe normally.'},
   options:[{key:'minutes',label:'Session length',def:15,choices:[{v:11,t:'11 min'},{v:15,t:'15 min'},{v:21,t:'21 min'}]}]},
 { id:'prana-ahuti', name:'Prana Ahuti', section:'satyananda', icon:'sparkle', difficulty:'Beginner',
   tag:'The offering — prana received at the crown', meta:'11 min',
   purpose:'Feel the soft touch of a divine hand resting on your head, infusing subtle prana into body and mind; the prana travels down from sahasrara through the spinal passage to mooladhara. Receive whatever comes — coolness, warmth, light, or quiet — without grasping. Kundalini Tantra states it is not a practice book and not for self-teaching — learn the series with a Bihar School teacher.',
   pattern:'Sit with eyes closed, breathing normally. Feel a hand resting on your head. Let the current flow down the spine to mooladhara, then rest. The offering is received once; do not wait to experience it a second time.',
   caution:'Whatever you feel — or do not feel — is received without grasping. Sensations are the tradition’s description, not a requirement.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'awareness', points:['Feel a hand resting on your head','Let the current flow down the spine','Down to mooladhara — then rest'], pointSec:35, rounds:1, say:'Prana Ahuti. Feel a hand resting on your head. Let the current flow down the spine.'},
   options:[{key:'minutes',label:'Session length',def:11,choices:[{v:5,t:'5 min'},{v:11,t:'11 min'},{v:15,t:'15 min'}]}]},
 { id:'swaroopa-darshan', name:'Swaroopa Darshan', section:'satyananda', icon:'lotus', difficulty:'Beginner',
   tag:'Steady as a rock — the body stills, the breath remains', meta:'11 min',
   purpose:'Become aware of the physical body, completely motionless, steady like a rock. Then watch the natural breath while the body stays steady. Stillness itself becomes the object. Kundalini Tantra states it is not a practice book and not for self-teaching — learn the series with a Bihar School teacher.',
   pattern:'Sit so still that stillness itself becomes the object. Adjust once at the start, then let the body be. Watch the breath flow while the body remains steady.',
   caution:'If discomfort becomes pain, move gently and re-settle — steadiness is never punishment.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'awareness', points:['The body is steady, like a rock','Watch the breath flow'], pointSec:45, rounds:1, say:'Swaroopa Darshan. The body is steady, like a rock. Watch the breath flow.'},
   options:[{key:'minutes',label:'Session length',def:11,choices:[{v:5,t:'5 min'},{v:11,t:'11 min'},{v:15,t:'15 min'}]}]},
 { id:'golden-egg', name:'Dhyana — The Golden Egg', section:'satyananda', icon:'sparkle', difficulty:'Intermediate',
   tag:'Light taking form — the closing meditation', meta:'15 min',
   purpose:'The final kriya of the Satyananda series: your astral body as a single point of light becomes a golden egg, luminous yet giving off no rays, then expands into your own shape made of glowing light. Rest in this meditation. Kundalini Tantra states it is not a practice book and not for self-teaching — learn the series with a Bihar School teacher.',
   pattern:'See a point of light. The light becomes a golden egg. The egg expands into light, taking your own shape. Rest in this meditation; the series ends here.',
   caution:'Let the image arise rather than forcing it — a point of light is enough to begin.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'awareness', points:['See a point of light','The light becomes a golden egg','The egg expands into light'], pointSec:45, rounds:1, say:'See a point of light. The light becomes a golden egg.'},
   options:[{key:'minutes',label:'Session length',def:15,choices:[{v:11,t:'11 min'},{v:15,t:'15 min'},{v:21,t:'21 min'}]}]},
 { id:'utthan', name:'Utthan', section:'satyananda', icon:'spine', difficulty:'Intermediate',
   tag:'The rising — the coiled energy stirs at the base', meta:'11 min',
   purpose:'Awareness rests at mooladhara: visualise a dark shivalingam circled by a red baby snake. The snake tries to uncoil upward through sushumna, tail fixed at the base while head and body rise and fall back. Breathe normally throughout; this is visualisation, not force. Kundalini Tantra states it is not a practice book and not for self-teaching — learn the series with a Bihar School teacher.',
   pattern:'See the coiled snake at the base. The snake tries to rise, and falls back. Rest at the base. The tradition teaches that after some time the body may contract, followed by bliss — receive that as the tradition’s description.',
   caution:'If the imagery feels intense, open the eyes, breathe slowly, and rest — return another day.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'awareness', points:['See the coiled snake at the base','The snake tries to rise'], pointSec:50, rounds:1, say:'Utthan. See the coiled snake at the base. Breathe normally.'},
   options:[{key:'minutes',label:'Session length',def:11,choices:[{v:5,t:'5 min'},{v:11,t:'11 min'},{v:15,t:'15 min'}]}]},
 { id:'om-japa', name:'Om Japa in the Chakras', section:'lahiri', icon:'sound', difficulty:'Intermediate',
   tag:'Om at each centre — as described by Nimis', meta:'15 min',
   purpose:'As described by Ennio Nimis in his freely published account of Lahiri-tradition practice: rest awareness at each centre in turn — mooladhara to sahasrara — repeating Om mentally at each, with attention finally steady at the brow centre. The breath is left natural; this is mental japa, not breath control.',
   pattern:'Repeat Om mentally at mooladhara, swadhisthana, manipura, anahata, vishuddhi, ajna, bindu and sahasrara. Then rest in the stillness after practice — the sources suggest ten to twenty minutes of Paravastha.',
   caution:'The caution in the sources is about correctness of focus, never force. If you notice yourself controlling the breath, simply return to the Om.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'awareness', points:['Om — Mooladhara','Om — Swadhisthana','Om — Manipura','Om — Anahata','Om — Vishuddhi','Om — Ajna','Om — Bindu','Om — Sahasrara'], pointSec:12, rounds:3, say:'Om Japa in the Chakras. Repeat Om mentally at each centre. Let the breath stay natural.'},
   options:[{key:'minutes',label:'Session length',def:15,choices:[{v:11,t:'11 min'},{v:15,t:'15 min'},{v:21,t:'21 min'}]}]},
 { id:'vipareeta-karani', name:'Vipareeta Karani', section:'satyananda', icon:'wave', difficulty:'Intermediate',
   tag:'Legs raised, breath flowing upward — supported', meta:'5 min',
   purpose:'The first kriya of the Satyananda series, in its supported modern form: lie on your back with legs raised and supported, trunk inclined, chin free of the chest. On the inhalation, feel the current flowing up from manipura to vishuddhi; exhale as comfortably as you wish. No breath hold. Kundalini Tantra states it is not a practice book and not for self-teaching — learn the series with a Bihar School teacher.',
   pattern:'Lie back with legs raised and supported by a wall or cushions. Breathe in and feel the current rise to the throat. Breathe out slowly and completely. Come down slowly and rest on your back.',
   caution:'Avoid inversions with uncontrolled blood pressure, glaucoma, neck problems, or pregnancy. The neck stays free and the chin never presses the chest.',
   cautionGate:{title:'Before you begin Vipareeta Karani',text:'This supported inversion is not for uncontrolled blood pressure, glaucoma, neck problems, or pregnancy. Keep the chin free of the chest, breathe without holding, and come down slowly. Stop if dizzy.'},
   art:'neutral', heroPos:'center 15%',
   engine:{type:'ratio', phases:[{n:'Breathe in',s:6,from:0,to:1,cue:'Breathe in — <span class="gold-word">current rises to the throat</span>',sub:'From manipura to vishuddhi · no hold',say:'Breathe in. Feel the current rise to the throat.'},{n:'Breathe out',s:7,from:1,to:0,cue:'Breathe out — <span class="gold-word">slowly, completely</span>',sub:'No fixed passage on the exhale',say:'Breathe out, slowly and completely.'}]},
   options:[{key:'minutes',label:'Session length',def:5,choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}]},
 { id:'sitkari', name:'Sitkari Pranayama', section:'kundalini', icon:'sitali', difficulty:'Beginner',
   tag:'The cooling-sensation breath through the teeth', meta:'26 breaths',
   purpose:'Sitkari is Sitali’s companion for those who cannot curl the tongue: sip the air in through gently clenched teeth, feeling its coolness, then close the mouth and breathe out through the nose. Counted breaths — 26 to begin.',
   pattern:'Teeth gently clenched, lips parted just enough to sip. Sip the air in slowly, close the mouth, and breathe out through the nose. Counted in breaths, exactly as the published Kundalini sources dose them — a cooling sensation, not a measured temperature drop.',
   caution:'Keep every sip slow; never gasp. Avoid these breaths in very cold weather or with respiratory irritation. Stop if dizzy.',
   art:'neutral', heroPos:'center 15%',
   options:[
     {key:'breaths', label:'Breaths', def:26, choices:[{v:13,t:'13 breaths · short'},{v:26,t:'26 breaths'},{v:52,t:'52 breaths · long'}]},
     {key:'form', label:'Form', def:'sitkari', choices:[{v:'sitkari',t:'Sitkari · through teeth'}]}
   ]},
 { id:'meditation-basics', name:'Meditation Basics', section:'yogananda', icon:'lotus', difficulty:'Beginner',
   tag:'SRF’s public foundation — pray, release tension, watch the breath', meta:'10 min',
   purpose:'The public beginner sequence of the Yogananda path: settle into the meditation posture, offer a prayer from the heart, cast off tension by tensing and releasing the whole body, then simply watch the natural breath with attention between the eyebrows.',
   pattern:'Offer a prayer from the heart. Inhale while tensing the whole body and clenching the fists; relax everything at once. Repeat three times. Then watch the natural breath — do not control it — and rest in stillness.',
   caution:'Tense only as much as is comfortable; with injuries, tense gently or simply breathe and release. Sit on a straight, armless chair with feet flat, or cross-legged on a cushion.',
   art:'neutral', heroPos:'center 15%',
   engine:{type:'ratio', phases:[{n:'Tense',s:5,from:0,to:1,cue:'Inhale — <span class="gold-word">tense the whole body</span>',sub:'Tense only as much as is comfortable',say:'Tense the whole body.'},{n:'Relax',s:7,from:1,to:0,cue:'Relax — <span class="gold-word">everything at once</span>',sub:'Let the breath go',say:'Relax everything at once.'},{n:'Watch',s:12,from:0,to:0.35,cue:'Watch the <span class="gold-word">natural breath</span>',sub:'Attention between the eyebrows · do not control it',say:'Watch the natural breath.'}]},
   options:[{key:'minutes',label:'Session length',def:10,choices:[{v:5,t:'5 min'},{v:10,t:'10 min'},{v:15,t:'15 min'}]}]}

];


// Authenticity ledger (v0.7.5): lineage + source shown on every detail screen.
const TECH_SOURCE = {
 sitali:'Lineage: Kundalini Yoga (3HO/KRI) · Evidence tier B · Source: 3HO Pranayam guide; Praana, Praanee, Praanayam (KRI, 2006).',
 segmented:'Lineage: Kundalini Yoga (KRI) · Evidence tier B · Source: Praana, Praanee, Praanayam (KRI, 2006) ratio table; advanced ratios 8:4 and 4:1 withheld.',
 eightstroke:'Lineage: Kundalini Yoga (KRI) · Evidence tier B · Source: Praana, Praanee, Praanayam (KRI, 2006); Eight-Stroke lineage sheet.',
 antarnaad:'Lineage: Kundalini Yoga, as taught by Imagine Yoga Academy · Evidence tier C · Weakest provenance in the app — no KRI manual source found.',
 satkriya:'Lineage: Kundalini Yoga (3HO/KRI) · Evidence tier B · Source: 3HO / KRI Sadhana Guidelines.',
 oneminute:'Lineage: Kundalini Yoga (3HO) · Evidence tier B · Source: 3HO One-Minute Breath guide.',
 breathoffire:'Lineage: Kundalini Yoga (3HO) · Evidence tier B · Source: 3HO Breath of Fire guidance.',
 hongsau:'Lineage: Babaji–Yogananda (SRF/Ananda public teaching) · Evidence tier B · The optional forefinger aid is taught in Learn; the session voice does not cue it, so hands stay still.',
 longdeep:'Lineage: Kundalini Yoga (3HO/KRI) · Evidence tier B · Source: 3HO/KRI yogic-breathing guidance.',
 comeback:'Lineage: Kundalini Yoga, as taught by Imagine Yoga Academy · Evidence tier C · No KRI/3HO original found; credited to the academy by name.',
 kirtankriya:'Lineage: Kundalini Yoga (KRI) · Evidence tier B · Source: Library of Teachings; The Aquarian Teacher.',
 egoeradicator:'Lineage: Kundalini Yoga (KRI) · Evidence tier B · Source: The Aquarian Teacher p.337; Sadhana Guidelines.',
 layayoga:'Lineage: Kundalini Yoga (KRI) · Evidence tier B · Source: KRI-licensed teaching sheet (© 2008).',
 'chakra-anusandhana':'Lineage: Satyananda / Bihar School · Evidence tier B · Source: Kundalini Tantra ch.13–14.',
 trataka:'Lineage: Classical Hatha · Evidence tier A · Source: Hatha Yoga Pradipika 2.31; Gheranda Samhita 1.53.',
 shambhavi:'Lineage: Satyananda / Bihar School (classical Shambhavi: HYP 4.36 states the no-blink rule; this practice softens it — blink whenever you need) · Evidence tier B.',
 'sushumna-darshan':'Lineage: Satyananda / Bihar School · Evidence tier B · Source: Kundalini Tantra ch.13–14.',
 'prana-ahuti':'Lineage: Satyananda / Bihar School · Evidence tier B · Source: Kundalini Tantra ch.13–14.',
 'swaroopa-darshan':'Lineage: Satyananda / Bihar School · Evidence tier B · Source: Kundalini Tantra ch.13–14.',
 'golden-egg':'Lineage: Satyananda / Bihar School · Evidence tier B · Source: Kundalini Tantra ch.13–14.',
 utthan:'Lineage: Satyananda / Bihar School · Evidence tier B · Source: Kundalini Tantra ch.13–14.',
 'om-japa':'Lineage: Lahiri tradition, as described by Ennio Nimis · Evidence tier D · Source: Nimis, Kriya Yoga: Synthesis of a Personal Experience (freely published).',
 'vipareeta-karani':'Lineage: Satyananda / Bihar School · Classical Hatha · Evidence tier A+B · Source: Kundalini Tantra; HYP 3.79–81.',
 sitkari:'Lineage: Kundalini Yoga (3HO/KRI) · Evidence tier B · Source: 3HO Pranayam guide; Praana, Praanee, Praanayam (KRI, 2006).',
 'meditation-basics':'Lineage: Babaji–Yogananda (SRF public teaching) · Evidence tier B · Source: SRF public beginner instruction.',
};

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

/* ---------------- Navigation: Breathe / Learn / Connect (v0.5.0) ----------------
   Exactly three primary tabs. Every pre-v0.5.0 view maps into one section:
   Breathe: home (today's sitting + techniques + silence/routines/sankalpa
     entries), detail, session, silence, routines, info (teacher-only notes
     listed under Deepening).
   Learn: learn (path + talks), lesson, talk, ask, calendar, posture.
   Connect: connect, together, library, diary, journey (stats, plan,
     settings & profile), paywall (reached from profile/settings & gates).
   Settings/Profile opens from the header name/avatar chip — not a tab. */
const SECTION_OF = {
  home:'breathe', detail:'breathe', session:'breathe', silence:'breathe', routines:'breathe', info:'breathe',
  learn:'learn', lesson:'learn', talk:'learn', ask:'learn', kriyaba:'learn', calendar:'learn', posture:'learn',
  connect:'connect', together:'connect', library:'connect', diary:'connect', journey:'connect', paywall:'connect'
};
const VIEW_HASH = {
  home:'#/breathe', detail:'#/breathe', session:'#/breathe', silence:'#/breathe/silence', routines:'#/breathe/routines', info:'#/breathe',
  learn:'#/learn', lesson:'#/learn', talk:'#/learn', ask:'#/learn/ask', kriyaba:'#/learn/kriyaba', calendar:'#/learn/calendar', posture:'#/learn/posture',
  connect:'#/connect', together:'#/connect/together', library:'#/connect/library', diary:'#/connect/diary', journey:'#/connect/journey', paywall:'#/premium'
};
let currentView = 'home';
/* v0.9.1 motion layer: direction-aware view transitions (View Transitions
   API when available, class fallback otherwise), interruptible on rapid
   nav. Initiation-only info view never animates, in or out (no VT snapshot
   of it either). Session gets a ceremony fade, never a slide/VT snapshot
   of its live canvas. Transform/opacity only. */
const KB_TAB_ORDER = { breathe:0, learn:1, connect:2 };
const kbNavStack = ['home'];
let kbEnterTimer = 0;
let kbBooted = false; // no enter animation for the initial deep-link route
function kbStaggerIn(view){
  if(kbReduced() || view==='info' || view==='session') return;
  const root = $('#view-'+view); if(!root) return;
  root.querySelectorAll('#home-lists,#learn-body,#library-list,#connect-body,#diary-list,#routines-body,#calendar-body,#journey-body,#ask-results').forEach(host=>{
    [...host.children].slice(0,8).forEach((c,i)=>c.style.setProperty('--i', i));
    host.classList.remove('kb-stagger'); void host.offsetWidth; host.classList.add('kb-stagger');
  });
}
function kbEnterAnim(view, dir, opts){
  const el = $('#view-'+view); if(!el) return;
  clearTimeout(kbEnterTimer);
  document.querySelectorAll('.view.kb-enter,.view.kb-enter-fade,.view.kb-enter-ceremony')
    .forEach(v=>v.classList.remove('kb-enter','kb-enter-fade','kb-enter-ceremony'));
  el.style.setProperty('--kb-dx', (dir*24)+'px');
  void el.offsetWidth; // restart cleanly if nav interrupts a running enter
  el.classList.add(opts.enter==='fade' ? 'kb-enter-fade' : view==='session' ? 'kb-enter-ceremony' : 'kb-enter');
  kbEnterTimer = setTimeout(()=>el.classList.remove('kb-enter','kb-enter-fade','kb-enter-ceremony'), 420);
}
function show(view, opts){
  opts = opts || {};
  if(view==='breathe') view = 'home';
  const el = $('#view-'+view);
  if(!el) view = 'home';
  const prev = currentView;
  const doShow = () => { showNow(view); kbAfterShow(view); };
  const animate = kbBooted && !kbReduced() && opts.enter!=='none' && view!=='info' &&
    (prev!==view || opts.enter==='fade') && document.visibilityState!=='hidden';
  if(!animate){ doShow(); return; }
  let dir = 0;
  const ps = SECTION_OF[prev], ns = SECTION_OF[view];
  if(ps && ns && ps!==ns) dir = KB_TAB_ORDER[ns] > KB_TAB_ORDER[ps] ? 1 : -1;      // tab slide
  else if(kbNavStack.length>1 && kbNavStack[kbNavStack.length-2]===view) dir = -1; // back
  else if(prev!==view) dir = 1;                                                    // push
  if(document.startViewTransition && view!=='session' && prev!=='session' && prev!=='info' && opts.enter!=='fade'){
    document.documentElement.style.setProperty('--kb-vt-dx', (dir*24)+'px');
    try{
      const vt = document.startViewTransition(doShow);
      if(vt && vt.finished) vt.finished.catch(()=>{}); // rapid nav skips cleanly
      return;
    }catch(e){ /* fall through to class animation */ }
  }
  doShow();
  kbEnterAnim(view, dir, opts);
}
function kbAfterShow(view){
  if(kbNavStack[kbNavStack.length-1]!==view){ kbNavStack.push(view); if(kbNavStack.length>24) kbNavStack.shift(); }
  const nav = $('#bottom-nav');
  if(nav) nav.style.setProperty('--nav-i', KB_TAB_ORDER[SECTION_OF[view] || 'breathe']);
  kbStaggerIn(view);
}
function showNow(view){
  currentView = view;
  document.querySelectorAll('.view').forEach(v=>v.classList.remove('active'));
  $('#view-'+view).classList.add('active');
  window.scrollTo(0,0);
  document.body.classList.toggle('in-session', view==='session');
  const section = SECTION_OF[view] || 'breathe';
  document.querySelectorAll('#bottom-nav button').forEach(b=>{
    b.classList.toggle('on', b.dataset.bnav===section);
  });
  try{ if(VIEW_HASH[view] && location.hash!==VIEW_HASH[view]) history.replaceState(null, '', VIEW_HASH[view]); }catch(e){}
  paintProfileChip();
  if(view==='home'){ renderTodaySitting(); renderSacredStrip(); renderWinback(); renderSunday(); renderHomeExtras(); renderBreatheSankalpa(); }
  if(view==='connect') renderConnect();
  if(view==='journey') renderJourneyView();
  if(view==='ask') renderAsk();
  if(view==='kriyaba') renderKriyaba();
  if(view==='calendar') renderCalendar();
  if(view==='diary'){ renderDiary(); renderPresenceSettings(); }
  if(view==='routines') renderRoutines();
  if(view==='learn') renderLearn();
  if(view==='library') renderLibrary();
  if(view==='together'){ renderTogether(); startTogetherTick(); }
  else stopTogetherTick();
}
/* Hash routes — new section routes, with every old hash landing sensibly:
   #/home #/library #/diary (pre-v0.5.0 tab names) and #/practice/<id>,
   #/go/<id> keep working. */
let pendingDeepGo = null;
function routeFromHash(){
  const raw = String(location.hash||'').replace(/^#\/?/, '');
  if(!raw) return false;
  const parts = raw.split('/').filter(Boolean);
  const head = parts[0] || '';
  if(head==='practice' && parts[1]){ const t = techById(parts[1]); if(t){ openDetail(t.id); return true; } return false; }
  if(head==='go' && parts[1]){
    const t = techById(parts[1]); if(!t) return false;
    if(!getProfile()){ pendingDeepGo = t.id; return true; } // welcome first; practice starts on finish
    currentOpts = defaultOptsFor(t);
    if(t.cautionGate && !store.get('caution-'+t.id, false)){ openDetail(t.id); return true; }
    startSession(t, {...currentOpts});
    return true;
  }
  const joined = parts.join('/');
  const routes = {
    'breathe':'home', 'home':'home', 'breathe/routines':'routines', 'routines':'routines',
    'learn':'learn', 'learn/ask':'ask', 'ask':'ask', 'learn/kriyaba':'kriyaba', 'kriyaba':'kriyaba', 'learn/calendar':'calendar', 'calendar':'calendar', 'learn/posture':'library',
    'connect':'connect', 'connect/together':'together', 'together':'together',
    'connect/library':'library', 'library':'library', 'connect/diary':'diary', 'diary':'diary',
    'connect/journey':'journey', 'journey':'journey', 'settings':'journey', 'profile':'journey'
  };
  if(joined==='breathe/silence' || joined==='silence'){ openSilence(); return true; }
  if(joined==='premium'){ openPaywall('home', null); return true; }
  if(joined==='learn/posture'){ libState.cat = 'posture'; }
  if(routes[joined]){ show(routes[joined]); return true; }
  if(routes[head]){ show(routes[head]); return true; }
  return false;
}
window.addEventListener('hashchange', ()=>{ routeFromHash(); });
document.querySelectorAll('[data-nav]').forEach(b=>b.addEventListener('click',()=>{ stopSession(false); stopSilence(false); cancelRoutine(); cancelGathering(); stopChunks(); show(b.dataset.nav); }));

/* ---------------- Breathe categories (v0.5.0) ---------------- */
const TECH_CATS = [
  {id:'foundations', title:'Foundations', sub:'Begin here · settle & breathe'},
  {id:'energizing', title:'Energizing', sub:'Fire & vitality'},
  {id:'deepening', title:'Deepening', sub:'Concentration & inner sound'},
  {id:'stillness', title:'Stillness', sub:'Cooling & quiet rest'}
];
const TECH_CAT = {
  'longdeep':'foundations', 'meditation-basics':'foundations', 'segmented':'foundations', 'chakra-anusandhana':'foundations',
  'eightstroke':'energizing', 'satkriya':'energizing', 'breathoffire':'energizing', 'egoeradicator':'energizing', 'vipareeta-karani':'energizing',
  'hongsau':'deepening', 'oneminute':'deepening', 'antarnaad':'deepening', 'kirtankriya':'deepening', 'layayoga':'deepening',
  'trataka':'deepening', 'shambhavi':'deepening', 'sushumna-darshan':'deepening', 'utthan':'deepening', 'om-japa':'deepening',
  'sitali':'stillness', 'sitkari':'stillness', 'comeback':'stillness', 'prana-ahuti':'stillness', 'swaroopa-darshan':'stillness', 'golden-egg':'stillness'
};
function techCategory(t){ return TECH_CAT[t.id] || 'foundations'; }
function techCategoryLabel(t){ const c = TECH_CATS.find(x=>x.id===techCategory(t)); return c ? c.title : ''; }
const CAT_ORDER_BY_INTENTION = {
  calm:['stillness','foundations','deepening','energizing'],
  deeper:['deepening','stillness','foundations','energizing'],
  learn:['foundations','deepening','stillness','energizing'],
  daily:['foundations','stillness','energizing','deepening']
};
const TECH_PRIORITY_BY_INTENTION = {
  calm:['sitali','sitkari','longdeep','comeback','swaroopa-darshan','prana-ahuti','hongsau','meditation-basics','segmented','golden-egg'],
  deeper:['hongsau','om-japa','shambhavi','oneminute','antarnaad','kirtankriya','trataka','sushumna-darshan','golden-egg','layayoga'],
  learn:['meditation-basics','longdeep','segmented','chakra-anusandhana','hongsau','trataka','sitali','eightstroke']
};
function orderedTechCategories(){
  const p = getProfile();
  const order = (p && CAT_ORDER_BY_INTENTION[p.intention]) || TECH_CATS.map(c=>c.id);
  return order.map(id=>TECH_CATS.find(c=>c.id===id)).filter(Boolean);
}
function orderedTechsInCategory(catId){
  const list = TECHNIQUES.filter(t=>techCategory(t)===catId);
  const p = getProfile();
  const intention = p ? p.intention : null;
  if(intention==='daily'){
    return list.slice().sort((a,b)=>techLibraryMinutes(a)-techLibraryMinutes(b));
  }
  const prio = TECH_PRIORITY_BY_INTENTION[intention] || [];
  if(!prio.length) return list;
  const rank = id=>{ const i = prio.indexOf(id); return i===-1 ? 999 : i; };
  return list.slice().sort((a,b)=>rank(a.id)-rank(b.id));
}
function intentionCategoryNote(){
  const p = getProfile();
  if(!p || !p.intention) return '';
  return {
    calm:'Stillness and the cooling-sensation breaths come first, for a calm mind.',
    deeper:'Hong-Sau and the deepening practices come first, for deeper meditation.',
    learn:'Foundations come first — the path, step by step.',
    daily:'Short daily sits come first, for a steady discipline.'
  }[p.intention] || '';
}

/* ---------------- v0.8.0 artwork mapping ----------------
   Detail/posture art for every technique; SESSION_POSE is the subset with a
   dedicated pose photograph shown in-session — every other technique uses
   the inhale/exhale breathing-figure crossfade. Bhramari / Nadi Shodhana
   poses are embedded (ART.poseBhramari / ART.poseNadiShodhana) but have no
   web technique yet, so nothing maps to them. */
const TECH_ART = {
  satkriya:'poseSatKriya', antarnaad:'poseAntarNaad', kirtankriya:'poseKirtan',
  egoeradicator:'poseEnergization', 'meditation-basics':'poseEnergization',
  'vipareeta-karani':'poseVipareeta', sitali:'poseSitali', sitkari:'poseSitkari',
  shambhavi:'poseShambhavi', trataka:'poseTrataka', hongsau:'posePalmsUp',
  segmented:'posePalmsUp', eightstroke:'posePalmsUp', oneminute:'posePalmsUp',
  breathoffire:'posePalmsUp', longdeep:'posePalmsUp', comeback:'posePalmsUp',
  layayoga:'posePalmsUp', 'swaroopa-darshan':'posePalmsUp', 'prana-ahuti':'posePalmsUp',
  'chakra-anusandhana':'spine', 'sushumna-darshan':'spine', utthan:'spine',
  'om-japa':'spine', 'golden-egg':'closeup'
};
const SESSION_POSE = {
  satkriya:'poseSatKriya', antarnaad:'poseAntarNaad', kirtankriya:'poseKirtan',
  egoeradicator:'poseEnergization', 'meditation-basics':'poseEnergization',
  'vipareeta-karani':'poseVipareeta', sitali:'poseSitali', sitkari:'poseSitkari',
  shambhavi:'poseShambhavi', trataka:'poseTrataka'
};
const INFO_ART = { aum:'poseBhramari', kriyapranayama:'spine', mahamudra:'posePalmsUp',
  navikriya:'poseEnergization', jyotimudra:'poseShambhavi' };
function techArtSrc(t){ return (t && ART[TECH_ART[t.id]]) || (t && ART[t.art]) || ART.neutral; }

/* ---------------- Home ---------------- */
function renderHome(){
  const hi=$('#hero-img'); if(hi) hi.src = ART.inhale || ART.neutral;
  const he=$('#hero-img-exhale'); if(he) he.src = ART.exhale || ART.neutral;
  $('#emblem-img').src = ART.emblem;
  $('#complete-emblem').src = ART.closeup || ART.emblem;
  $('#moon-banner-img').src = ART.banner;
  const host = $('#home-lists'); host.innerHTML='';
  paintProfileChip();
  // v0.5.0 Breathe categories, ordered by the welcome-flow intention.
  const cats = orderedTechCategories();
  cats.forEach((cat, ci)=>{
    const h = document.createElement('div');
    h.innerHTML = `<div class="section-title"><h2>${cat.title}</h2><span class="sec-sub">${cat.sub}</span></div>`;
    host.appendChild(h);
    if(ci===0){
      const note = intentionCategoryNote();
      if(note){ const n = document.createElement('p'); n.className='cat-note'; n.textContent = note; host.appendChild(n); }
    }
    for(const t of orderedTechsInCategory(cat.id)){
      const row = document.createElement('button'); row.className='tech-row';
      row.innerHTML = `<span class="tech-medal">${icon(t.icon)}</span>
        <span class="tech-main"><span class="tech-name">${t.name}</span><br><span class="tech-tag">${t.tag}</span></span>
        <span class="tech-meta">${t.difficulty}<br>${t.meta}</span>`;
      row.addEventListener('click',()=>openDetail(t.id));
      host.appendChild(row);
    }
    if(cat.id==='deepening'){
      for(const t of INFO){
        const row = document.createElement('button'); row.className='tech-row';
        row.innerHTML = `<span class="tech-medal info">${icon(t.icon)}</span>
          <span class="tech-main"><span class="tech-name">${t.name}</span><br><span class="tech-tag">About this technique</span></span>
          <span class="tech-meta"><span class="lock">${icon('lock')} Learn from<br>a teacher</span></span>`;
        row.addEventListener('click',()=>openInfo(t.id));
        host.appendChild(row);
      }
    }
  });
  // Full-moon banner (approx lunar age from a known new moon, 6 Jan 2000)
  const age = ((Date.now() - Date.UTC(2000,0,6,18,14)) / 864e5) % 29.53059;
  if (age > 13.7 && age < 15.9) $('#moon-banner').classList.remove('hidden');
  renderJourney();
  renderTodaySitting(); renderSacredStrip(); renderWinback(); renderSunday();
  renderHomeExtras();
  // v0.9.0: the world breathes around the home hero (visual only).
  if(window.WorldChant){ WorldChant.homeStart(); WorldChant.paintControls(); }
}
$('#moon-banner').addEventListener('click',()=>openDetail('antarnaad'));

/* ---------------- Home additions: quote, cards, weekly practice ---------------- */
function renderHomeExtras(){
  const host = $('#home-extras'); if(!host) return;
  host.innerHTML = '';
  // Daily Kriyaba quote (changes at midnight)
  const kb = KB();
  if(kb && Array.isArray(kb.quotes) && kb.quotes.length){
    const qi = dayOfYear(new Date()) % kb.quotes.length;
    const q = kb.quotes[qi];
    if(q && (q.text || q.quote)){
      const hiQ = (getLang()==='hi' && Array.isArray(kb.quotesHi) && kb.quotesHi[qi]) ? kb.quotesHi[qi] : null;
      const card = document.createElement('div'); card.className='card quote-card';
      card.innerHTML = `<div class="quote-cat">${esc(q.category||'Daily guidance')}</div>
        <p class="quote-text">“${esc(hiQ || q.text || q.quote)}”</p>
        <p class="quote-by">— Kriyaba</p>
        <button class="btn-ghost small" id="quote-share" style="margin-top:10px">${icon('share')} Share blessing</button>`;
      host.appendChild(card);
      const sb = card.querySelector('#quote-share');
      if(sb) sb.addEventListener('click',()=>shareBlessing({quote: hiQ || q.text || q.quote}));
    }
  }
  // Breathe shortcuts only — Learn and Connect carry their own entries now.
  const cards = [
    { icon:'lotus', name:'Sit in Silence', tag:'Silent sitting with Babaji · 1–60 min', go:()=>openSilence() },
    { icon:'spine', name:'Sadhana routines', tag:'Morning & evening sequences, one tap', go:()=>show('routines') }
  ];
  if(!isUnder18()) cards.push({ icon:'sparkle', name:'Premium', tag:'Depth, never dignity · daily sitting stays free', go:()=>openPaywall('home', null) });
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
/* ---------- Breathe: Sankalpa entry (full management lives in Journey) ---------- */
function renderBreatheSankalpa(){
  const host = $('#breathe-sankalpa'); if(!host) return;
  host.style.padding = '14px 16px 0';
  const sk = sankalpa();
  const card = document.createElement('div'); card.className='card sankalpa-mini';
  if(sk){
    card.innerHTML = `<div class="eyebrow">40-DAY SANKALPA</div>
      <p class="sk-line">“${esc(sk.intention)}”</p>
      <div class="sankalpa-bar"><div class="sankalpa-fill" style="width:${Math.min(100, sk.offeredDays.length/40*100)}%"></div></div>
      <p><strong>${sk.offeredDays.length} of 40 offerings given.</strong> Offerings are counted, never broken.</p>
      <button class="btn-ghost small" id="breathe-sk-open" style="margin-top:10px">Open in your journey</button>`;
  } else {
    card.innerHTML = `<div class="eyebrow">40-DAY SANKALPA</div>
      <h2 class="card-title">Offer your sitting</h2>
      <p>Forty days of offering your sitting to an intention — counted as offerings given, never as a chain that can break.</p>
      <div class="notify-row"><input type="text" id="breathe-sk-intention" placeholder="My intention…" aria-label="Sankalpa intention"><button class="btn-gold small" id="breathe-sk-begin" style="flex:0 0 auto">Begin</button></div>`;
  }
  host.innerHTML=''; host.appendChild(card);
  const begin = card.querySelector('#breathe-sk-begin');
  if(begin) begin.addEventListener('click',()=>{
    const intention = card.querySelector('#breathe-sk-intention').value.trim() || 'For the blessing of all beings';
    store.set('sankalpa', {intention, startedAt:Date.now(), offeredDays:[]});
    funnel('sankalpa_started');
    renderBreatheSankalpa();
  });
  const open = card.querySelector('#breathe-sk-open');
  if(open) open.addEventListener('click',()=>show('journey'));
}

/* ---------- Connect section ---------- */
function renderConnect(){
  const host = $('#connect-body'); if(!host) return;
  host.innerHTML='';
  paintProfileChip();
  const cards = [
    { icon:'moon', name:'Sit Together', tag:nextSitHomeTag(), go:()=>show('together') },
    { icon:'sparkle', name:'Satsang Library', tag:'Every practice, talk & quiet sit in one place', go:()=>show('library') },
    { icon:'diary', name:'Diary & Reflect', tag:'Reflections from your sittings, kept on this device', go:()=>show('diary') },
    { icon:'heart', name:'Your journey', tag:'Stats, weekly plan, Sankalpa, profile & settings', go:()=>show('journey') },
    { icon:'share', name:'Share a blessing', tag:'Send today’s darshan card to someone you love', go:()=>{
        const kb=KB(); let quote=null;
        if(kb && kb.quotes && kb.quotes.length){
          const qi=dayOfYear(new Date())%kb.quotes.length;
          quote = (getLang()==='hi' && kb.quotesHi && kb.quotesHi[qi]) ? kb.quotesHi[qi] : kb.quotes[qi].text;
        }
        shareBlessing({quote});
      } },
    { icon:'bell', name:'Presence reminders', tag:'A gentle bell at times you choose', go:()=>{
        show('diary');
        setTimeout(()=>{ const el = $('#presence-card'); if(el) el.scrollIntoView({behavior:'smooth', block:'start'}); }, 120);
      } }
  ];
  for(const c of cards){
    const b = document.createElement('button'); b.className='home-card-row';
    b.innerHTML = `<span class="tech-medal">${icon(c.icon)}</span>
      <span class="tech-main"><span class="tech-name">${c.name}</span><br><span class="tech-tag">${esc(c.tag)}</span></span>
      <span class="tech-meta">Open →</span>`;
    b.addEventListener('click', c.go);
    host.appendChild(b);
  }
  const wk = document.createElement('div'); wk.id='connect-weekly-host'; host.appendChild(wk);
  renderWeeklyInto(wk);
}
async function renderWeeklyInto(host){
  if(!host) return;
  let rows = [];
  try{ rows = await idbAll('history'); }catch(e){}
  const card = document.createElement('div'); card.className='card weekly-card';
  if(!rows.length){
    card.innerHTML = `<h2 class="card-title">Your week of practice</h2>
      <p class="empty-note">Whenever you are ready, the cushion is waiting.<br>One sitting is enough to begin again.</p>`;
    host.innerHTML=''; host.appendChild(card); return;
  }
  const mins = Math.round(rows.reduce((a,r)=>a+(r.seconds||0),0)/60);
  card.innerHTML = `<h2 class="card-title">Your week of practice</h2>
    <p><strong>${rows.length} sitting${rows.length===1?'':'s'}</strong> · ${mins} minutes with Kriyaba, all time.</p>
    <button class="btn-ghost small" id="connect-journey-open" style="margin-top:10px">See your full journey</button>`;
  host.innerHTML=''; host.appendChild(card);
  const b = card.querySelector('#connect-journey-open');
  if(b) b.addEventListener('click',()=>show('journey'));
}

/* ---------- Learn hub (Ask KB, Sacred Calendar, Posture, Talks) ---------- */
function renderLearnHub(){
  const ls = $('#learn-scene'); if(ls && ART.sceneLearn) ls.src = ART.sceneLearn;
  const host = $('#learn-hub'); if(!host) return;
  host.innerHTML='';
  const kb = KB();
  const cards = [
    { icon:'mic', name:'Talk with Kriyaba', tag:'Ask by voice or text — AI companion, grounded in our library', go:()=>show('kriyaba') },
    { icon:'search', name:'Ask the Knowledge Base', tag:'Cited answers from the bundled KB', go:()=>show('ask') },
    { icon:'calendar', name:'Sacred Calendar', tag:'Ekadashi · full moon · guru days', go:()=>show('calendar') },
    { icon:'spine', name:'Posture & preparation', tag:'Step-by-step seat, hands & preparation for every practice', go:()=>{ libState.cat='posture'; show('library'); } }
  ];
  if(kb && Array.isArray(kb.talks) && kb.talks.length){
    cards.push({ icon:'mic', name:'Talks', tag:'Listen & read — transcripts with listening', go:()=>{
      const el = $('#learn-talks'); if(el) el.scrollIntoView({behavior:'smooth', block:'start'});
    } });
  }
  for(const c of cards){
    const b = document.createElement('button'); b.className='home-card-row';
    b.innerHTML = `<span class="tech-medal">${icon(c.icon)}</span>
      <span class="tech-main"><span class="tech-name">${c.name}</span><br><span class="tech-tag">${c.tag}</span></span>
      <span class="tech-meta">Open →</span>`;
    b.addEventListener('click', c.go);
    host.appendChild(b);
  }
  const head = document.createElement('div'); head.className='hub-head';
  head.innerHTML = `<h2>The Learn path</h2>`;
  host.appendChild(head);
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
  currentOpts = {}; t.options.forEach(o=>currentOpts[o.key]=gentleDefault(t, o));
  $('#detail-name').textContent = t.name;
  $('#detail-title').textContent = t.name;
  $('#detail-eyebrow').textContent = ({kundalini:'KUNDALINI KRIYAS',yogananda:'THE YOGANANDA PATH',satyananda:'BIHAR SCHOOL KRIYAS',classical:'CLASSICAL BREATHS'})[t.section] || 'KRIYA BREATHING';
  const img = $('#detail-img'); img.src = techArtSrc(t); img.style.objectPosition = t.heroPos || 'center 20%';
  $('#detail-chips').innerHTML =
    `<span class="chip">${t.difficulty}</span><span class="chip">${t.meta}</span><span class="chip plain">${esc(techCategoryLabel(t))}</span><span class="chip plain">${({kundalini:'Kundalini Kriyas',yogananda:'The Yogananda Path',satyananda:'Bihar School',classical:'Classical',lahiri:'Lahiri Tradition'})[t.section]||''}</span>`;
  // Access copy sits AFTER the caution box in the DOM (safety first, always).
  $('#detail-access').textContent = isPremiumTech(t)
    ? 'Free right now — Premium is not on sale yet, so this practice is open to everyone, with nothing to pay.'
    : 'Free — this is one of the core free practices, and everything here is free right now.';
  $('#detail-purpose').textContent = t.purpose + (TECH_SOURCE[t.id] ? ' ' + TECH_SOURCE[t.id] : '');
  $('#detail-pattern').textContent = t.pattern;
  $('#detail-caution').innerHTML = '<strong>Take care —</strong> ' + t.caution;
  $('#detail-posture').innerHTML = postureHTML(t.id);
  const host = $('#detail-options'); host.innerHTML='';
  if(isSenior()){
    const n = document.createElement('p'); n.className='scale-hint';
    n.textContent = 'Gentler defaults are on for your age band — the shortest lengths are pre-selected. Change any length freely.';
    host.appendChild(n);
  }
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
      const b = document.createElement('button'); b.className='opt-btn'+(c.v===currentOpts[o.key]?' sel':''); b.textContent=c.t;
      b.addEventListener('click',()=>{ currentOpts[o.key]=c.v; row.querySelectorAll('.opt-btn').forEach(x=>x.classList.remove('sel')); b.classList.add('sel'); if(o.key==='minutes' && host._scalePaint) host._scalePaint(); });
      row.appendChild(b);
    }
    g.appendChild(row); host.appendChild(g);
  }
  // Guidance fade (guided → fading → silent as the practitioner matures)
  {
    const g = document.createElement('div'); g.className='opt-group';
    g.innerHTML = `<div class="opt-label">Guidance</div>`;
    const row = document.createElement('div'); row.className='opt-row';
    const cur = store.get('guidance-'+t.id, 'guided');
    currentOpts.guidance = cur;
    for(const c of [{v:'guided',t:'Guided'},{v:'fading',t:'Fading'},{v:'silent',t:'Silent'}]){
      const b = document.createElement('button'); b.className='opt-btn'+(c.v===cur?' sel':''); b.textContent=c.t;
      b.addEventListener('click',()=>{ currentOpts.guidance=c.v; store.set('guidance-'+t.id, c.v); row.querySelectorAll('.opt-btn').forEach(x=>x.classList.remove('sel')); b.classList.add('sel'); });
      row.appendChild(b);
    }
    const hint = document.createElement('p'); hint.className='scale-hint';
    hint.textContent = guidanceSuggestion(t.id);
    g.appendChild(row); g.appendChild(hint); host.appendChild(g);
  }
  show('detail');
}
function guidanceSuggestion(id){
  const n = store.get('tech-count-'+id, 0);
  if(n>=8) return 'You have sat with this practice '+n+' times — Silent guidance may suit you now. The choice is always yours.';
  if(n>=4) return 'You have sat with this practice '+n+' times — Fading guidance lets the voice rest a little.';
  return 'Guided speaks every phase for eyes-closed practice. As sittings accumulate, Fading and Silent let the voice rest.';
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
  hongsau:'Sit erect with the spine straight, eyes closed, gaze gently lifted to the point between the eyebrows. Hands rest in the lap, palms upturned. Do not control the breath — only watch it.',
  longdeep:'Place one hand on the belly and one on the chest at first, so you can feel the wave: belly, ribs, chest. Then rest the hands in the lap and let the wave continue on its own.',
  comeback:'Hands resting at the heart, palms together or one over the other. Sit tall and let the heart be the anchor of attention for the whole practice.',
  kirtankriya:'Easy Pose, straight spine, light neck lock. Wrists rest on the knees, arms straight, hands in Gyan Mudra to begin. Eyes closed, attention at the brow point. Touch each fingertip with firm, gentle pressure.',
  egoeradicator:'Sit tall. Raise the arms to 60 degrees, fingertips curled into the pads at the base of the fingers, thumbs extended up toward the sky (the current KRI form). Lower the arms and rest whenever the shoulders tire.',
  layayoga:'Sit tall with the hands in the lap. Let the chant be soft enough that the breath leads and the voice follows.',
  'chakra-anusandhana':'Sit in a meditative posture, eyes open or softly closed, body relaxed. Awareness keeps moving from centre to centre — concentration is not forced.',
  trataka:'Sit at a comfortable distance from the point of light, spine tall, eyes level with the point. Blink whenever you need to — comfort over duration.',
  shambhavi:'Sit tall, eyes closed. Let the gaze rest upward toward the brow point without crossing or straining the eyes. Release the gaze whenever it tires.',
  'sushumna-darshan':'Sit tall, eyes closed, breathing completely normal. Build each centre as if drawing with a pencil; if a centre will not form, rest awareness at its place and move on.',
  'prana-ahuti':'Sit tall and soft, eyes closed, breath completely natural. Receive whatever comes — coolness, warmth, light, or quiet — without grasping.',
  'swaroopa-darshan':'Sit so still that stillness itself becomes the object. Adjust once at the start, then let the body be; move gently if discomfort becomes pain.',
  'golden-egg':'Sit tall, eyes closed. Let the image arise rather than forcing it — a point of light is enough to begin.',
  'utthan':'Sit tall, eyes closed, breathing normal and unrelated to the image. If the imagery feels intense, open the eyes, breathe slowly, and rest.',
  'om-japa':'Sit tall with attention held gently at each centre in turn. The breath stays natural throughout — correctness of focus, never force.',
  'vipareeta-karani':'Lie on your back with legs supported by a wall or cushions. The neck stays free and the chin never presses the chest. Come down slowly and rest.',
  sitkari:'Teeth gently clenched, lips parted just enough to sip. Keep the jaw and shoulders soft; the sip should feel cool, never forced.',
  'meditation-basics':'Sit on a straight, armless chair with feet flat, or cross-legged on a cushion. Spine erect, hands palms-up where thighs meet abdomen. Tense only as much as is comfortable.' 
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
  const go = ()=>premiumGate(t, ()=>startSession(t, effectiveOpts(t, currentOpts)));
  // Safety caution first — before any free/premium gating message.
  if(t.cautionGate && !store.get('caution-'+t.id, false)){ openCaution(t, go); return; }
  go();
});

/* ---------------- Info pages ---------------- */
function openInfo(id){
  const t = INFO.find(x=>x.id===id);
  $('#info-name').textContent = t.name;
  $('#info-art').innerHTML = `<img src="${ART[INFO_ART[t.id]]||ART[t.art]||ART.detail}" alt="">`;
  $('#info-what').textContent = t.what;
  $('#info-why').textContent = t.why;
  $('#info-learn').textContent = t.learn;
  show('info');
}

/* ---------------- Caution gate ---------------- */
let cautionTech = null, cautionThen = null;
function openCaution(t, then){
  cautionTech = t; cautionThen = then || null;
  $('#caution-title').textContent = t.cautionGate.title;
  $('#caution-text').textContent = t.cautionGate.text;
  $('#caution-alt').classList.toggle('hidden', t.id!=='breathoffire');
  $('#caution-modal').classList.remove('hidden');
}
$('#caution-ok').addEventListener('click',()=>{
  if(cautionTech) store.set('caution-'+cautionTech.id, true);
  $('#caution-modal').classList.add('hidden');
  if(ROUTINE.pendingCaution){ ROUTINE.pendingCaution=false; cautionThen=null; startRoutineSegment(); return; }
  const then = cautionThen; cautionThen = null;
  if(then){ then(); return; }
  if(cautionTech) startSession(cautionTech, effectiveOpts(cautionTech, currentOpts));
});
$('#caution-cancel').addEventListener('click',()=>{ cautionThen=null; $('#caution-modal').classList.add('hidden'); if(ROUTINE.pendingCaution){ ROUTINE.pendingCaution=false; cancelRoutine(); show('routines'); } });
$('#caution-alt').addEventListener('click',()=>{
  cautionThen = null;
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
    if(getLang()==='hi'){
      this.voice = vs.find(v=>/^hi[-_]IN/i.test(v.lang)) || vs.find(v=>/^hi/i.test(v.lang)) || vs.find(v=>/^en[-_]IN/i.test(v.lang)) || vs[0] || null;
    } else {
      this.voice = vs.find(v=>/^en[-_]IN/i.test(v.lang)) || vs.find(v=>/^en[-_]GB/i.test(v.lang)) || vs.find(v=>/^en/i.test(v.lang)) || vs[0] || null;
    }
  },
  say(text, opts){
    if(!voiceOn || !this.ok || !text) return;
    try{
      this.pick();
      const u = new SpeechSynthesisUtterance(hiText(text));
      u.lang = getLang()==='hi' ? 'hi-IN' : 'en-IN';
      if(this.voice) u.voice = this.voice;
      u.rate = (opts && opts.rate) || 0.92; u.pitch = 1.0;
      u.volume = (opts && opts.volume != null) ? opts.volume : 1;
      if(opts && opts.interrupt) speechSynthesis.cancel();
      speechSynthesis.speak(u);
      // World chanting ducks beneath every voice cue.
      if(window.WorldChant) WorldChant.duck(1600);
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

/* v0.9.0 world chanting: environment + procedural chant on the
   same breath clock (world-chanting.js). Licence-safe synthesis
   only; see WORLD-CHANTING-AUDIO-PROVENANCE.md in the Android repo. */
if(window.WorldChant){
  WorldChant.init({
    store, getLang, reduced: REDUCED,
    audio: () => audio(),
    soundOn: () => soundOn
  });
}

/* ---------------- Session engine — ONE breath clock (U2) ----------------
   Factories declare a target level via api.setFigure(raw). The engine eases
   SE.level toward it every RAF frame (exponential damping) and drives the
   rig fill, aura, warmth and particle emission from that single value and
   its derivative. No per-technique visual clocks. */
const SE = {
  active:false, plan:null, tech:null, raf:0, t0:0, paused:false, pauseStart:0, pausedTotal:0,
  lastPhase:'', wakeLock:null, level:0, target:0, dLevel:0, auraBoost:0,
  lastFrame:0, sessionSec:0, autoPaused:false, glowOverride:{},
  natural:false, naturalBase:0.45 // v0.3.0: Babaji breathes naturally (stillness/mantra/gaze)
};
function setPill(text, gold){ const p=$('#phase-pill'); const t=hiText(text); if(p.textContent!==t) p.textContent=t; p.classList.toggle('gold', !!gold); }
function setCue(main, sub){
  const m = $('#cue-main'), s = $('#cue-sub');
  const mm = hiText(main||''), ss = hiText(sub||'');
  if(m.innerHTML !== mm) m.innerHTML = mm;
  if(s.innerHTML !== ss) s.innerHTML = ss;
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
let bfHost=null, bfIn=null, bfPose=null;
function paintBreathFigure(){
  // Driven by the one breath clock: SE.level is eased toward each phase's
  // target every frame, so inhale fades in as the breath fills, exhale
  // returns as it empties, and holds/pauses freeze (level does not move).
  const l = Math.max(0, Math.min(1, SE.level || 0));
  if(bfIn) bfIn.style.opacity = l.toFixed(3);
  if(bfPose && !bfPose.classList.contains('hidden')) bfPose.style.opacity = (0.94 + l*0.06).toFixed(3);
  if(bfHost) bfHost.style.transform = REDUCED ? '' : 'scale(' + (1 + l*0.035).toFixed(4) + ')';
}
function setFigureArt(tech){
  mountRig();
  if(rigReady){
    Rig.reset();
    Rig.setPose(tech.id==='satkriya' ? 'rock' : 'lotus');
    FX.anchors = Rig.anchors();
  }
  bfHost = $('#breath-figure'); bfIn = $('#bf-inhale'); bfPose = $('#bf-pose');
  const ex = $('#bf-exhale');
  const poseKey = SESSION_POSE[tech.id];
  if(poseKey && ART[poseKey]){
    bfPose.src = ART[poseKey]; bfPose.classList.remove('hidden');
    if(ex) ex.classList.add('hidden'); if(bfIn) bfIn.classList.add('hidden');
  } else {
    bfPose.classList.add('hidden');
    if(ex){ ex.src = ART.exhale || ART.neutral; ex.classList.remove('hidden'); }
    if(bfIn){ bfIn.src = ART.inhale || ART.neutral; bfIn.classList.remove('hidden'); }
  }
  SE.level = 0; paintBreathFigure();
}

/* ---------------- The air itself (v0.3.0) ----------------
   One canvas pool. Babaji breathes: on the inhale fine golden motes
   stream in toward his face; on the exhale they drift out and settle
   down. At a completely full breath the crown sheds a little light.
   Anchors come from the rig (nose / heart / crown). */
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
  spawn(x, y, vx, vy, life, size, alpha, inward){
    if(this.parts.length > 170) return;
    this.parts.push({x,y,vx,vy,life,max:life,size,alpha,inward:!!inward});
  },
  step(dt, level, dLevel){
    if(!this.ctx || REDUCED) return;
    const ctx = this.ctx, W = this.W, H = this.H; if(!W) return;
    ctx.clearRect(0,0,W,H);
    const A = this.anchors || {navel:{x:.5,y:.68}, heart:{x:.5,y:.47}, crown:{x:.5,y:.08}, nose:{x:.5,y:.22}};
    const P = f => ({x: f.x*W, y: f.y*H});
    const nose = P(A.nose || {x:.5,y:.22});
    // ambient motes — sparse, slow, scene-baked feel
    this.moteAcc += dt*1.4;
    while(this.moteAcc > 1){ this.moteAcc -= 1;
      this.spawn(Math.random()*W, H*(0.25+Math.random()*0.7), (Math.random()-.5)*3, -4-Math.random()*5, 3.5+Math.random()*2.5, 1+Math.random()*1.4, .16); }
    // the air moves with Babaji's breath
    if(dLevel > 0.003){ // inhaling — motes stream in toward his face
      this.emitAcc += dt * 40 * Math.min(1, dLevel*3.2);
      while(this.emitAcc > 1){ this.emitAcc -= 1;
        const ang = Math.random()*Math.PI*2, r = W*(0.30+Math.random()*0.20);
        const sx = nose.x + Math.cos(ang)*r, sy = nose.y + Math.sin(ang)*r*0.8 - H*0.02;
        const dx = nose.x-sx, dy = nose.y-sy, len = Math.max(1, Math.hypot(dx,dy));
        const sp = W*(0.10+Math.random()*0.07), sw = W*0.015;
        this.spawn(sx, sy, dx/len*sp - dy/len*sw, dy/len*sp + dx/len*sw,
          2.4, 1.2+Math.random()*1.6, .5, true); }
    } else if(dLevel < -0.01){ // exhaling — air drifts out and settles down
      this.emitAcc += dt * 34 * Math.min(1, -dLevel*2.6);
      while(this.emitAcc > 1){ this.emitAcc -= 1;
        const a = (Math.random()-.5)*2.2, sp = W*(0.05+Math.random()*0.06);
        this.spawn(nose.x + (Math.random()-.5)*W*0.03, nose.y + (Math.random()-.5)*H*0.02,
          Math.sin(a)*sp, Math.cos(a)*sp*.7 + W*0.008,
          1.6+Math.random(), 1.2+Math.random()*1.6, .42); }
    }
    if(level > .86){ // crown light at a completely full breath
      const c = P(A.crown);
      if(Math.random() < dt*9) this.spawn(c.x + (Math.random()-.5)*10, c.y, (Math.random()-.5)*5, -18-Math.random()*12, 1.4+Math.random(), 1.3+Math.random()*1.6, .55);
    }
    // expanding rings (e.g. Breath of Fire navel ripples, emitted by the body)
    this.rings = this.rings.filter(r => (r.a -= dt*.8) > 0);
    for(const r of this.rings){ r.r += 52*dt;
      ctx.beginPath(); ctx.arc(r.x, r.y, r.r, 0, 6.2832);
      ctx.strokeStyle = `rgba(${this.rgb},${(r.a*.8).toFixed(3)})`; ctx.lineWidth = 2; ctx.stroke(); }
    // integrate + draw
    this.parts = this.parts.filter(p => {
      p.life -= dt;
      if(p.life <= 0) return false;
      if(p.inward){
        const dx = nose.x-p.x, dy = nose.y-p.y, dist = Math.hypot(dx,dy);
        if(dist < W*0.025) return false; // the breath arrives
        p.vx += dx/dist * W*0.05*dt; p.vy += dy/dist * W*0.05*dt;
      } else {
        p.vy += W*0.012*dt; p.vx *= (1-0.4*dt); // exhaled air settles
      }
      p.x += p.vx*dt; p.y += p.vy*dt;
      return true;
    });
    for(const p of this.parts){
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
  SE.level = 0; SE.target = 0; SE.dLevel = 0; SE.auraBoost = 0; SE.natural = false;
  paintBreathFigure();
}

/* ---------------- Immersive chrome (U5) ---------------- */
let chromeTimer = 0;
function pokeChrome(){
  const v = $('#view-session'); if(!v) return;
  v.classList.remove('chrome-hidden');
  clearTimeout(chromeTimer);
  chromeTimer = setTimeout(()=>{ if(SE.active && !SE.paused) v.classList.add('chrome-hidden'); }, 4000);
}
$('#view-session').addEventListener('pointerdown', pokeChrome);

/* ---------------- Visibility pause (U7) ----------------
   Locking the screen or switching apps pauses the practice instead of
   letting wall-clock time silently complete it in a pocket. */
document.addEventListener('visibilitychange', ()=>{
  if(document.hidden && window.WorldChant) WorldChant.sessionUpdate(SE.level, 0, SE.active, true);
  if(document.hidden && SE.active && !SE.paused){
    SE.paused = true; SE.autoPaused = true; SE.pauseStart = performance.now();
    $('#pause-glyph').innerHTML = icon('play');
    Voice.stop();
  }
});

function startSession(tech, opts){
  stopSession(false);
  audio(); // unlock on user gesture
  if(window.WorldChant) WorldChant.sessionStart();
  SE.tech = tech; SE.active = true; SE.paused=false; SE.autoPaused=false; SE.pausedTotal=0; SE.lastPhase='';
  SE.sessionSec = 0; SE.glowOverride = {}; SE.clockStarted = false;
  SE.guidance = (opts && opts.guidance) || store.get('guidance-'+tech.id, 'guided');
  SE.speakCount = 0;
  funnel('session_started');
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
  $('#darshan-emblem').src = ART.closeup || ART.emblem;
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
      // natural breathing: 5.5 s in, 5.5 s out around the base (stillness & co.)
      if(SE.natural){
        const tt = el % 11, sm = x => x*x*(3-2*x);
        const curve = tt < 5.5 ? sm(tt/5.5) : 1 - sm((tt-5.5)/5.5);
        SE.target = Math.max(0.03, Math.min(0.97, SE.naturalBase + (curve-0.5)*0.36));
      }
      // one breath clock: ease the level, drive rig + aura + particles from it
      const prev = SE.level;
      const lambda = REDUCED ? 14 : 4.5; // v0.8.2: slower, smoother figure crossfade
      SE.level += (SE.target - SE.level) * Math.min(1, dt*lambda);
      if(Math.abs(SE.target - SE.level) < 0.0015) SE.level = SE.target;
      SE.dLevel = dt > 0 ? (SE.level - prev)/dt : 0;
      paintBreathFigure();
      if(rigReady){
        Rig.setFill(SE.level);
        Rig.setBreath(SE.level, Math.max(-1, Math.min(1, SE.dLevel*2.2)));
        const nowMs = performance.now();
        if(nowMs - (SE.glowOverride.heart||0) > 150) Rig.setGlow('heart', 0.18 + 0.72*SE.level);
        if(nowMs - (SE.glowOverride.crown||0) > 150) Rig.setGlow('crown', Math.max(0, (SE.level-.82)*2.2));
      }
      const prog = p.progress(el);
      setProgress(prog);
      updateAura(prog);
      FX.step(dt, SE.level, SE.dLevel);
      if(window.WorldChant) WorldChant.sessionUpdate(SE.level, SE.dLevel, SE.active, false);
      if(p.isDone(el)){ finishSession(); return; }
    } else if(window.WorldChant){
      // Paused: world freezes, chant hushes.
      WorldChant.sessionUpdate(SE.level, 0, SE.active, true);
    }
    SE.raf = requestAnimationFrame(loop);
  };
  SE.raf = requestAnimationFrame(loop);
}
function stopSession(resetView=true){
  SE.active=false; SE.clockStarted=false; cancelAnimationFrame(SE.raf);
  if(window.WorldChant) WorldChant.sessionStop();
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
  if(tech && tech.id !== 'ldb'){ logHistory({tech: tech.id, name: tech.name, seconds: secs, at: Date.now()}); store.set('tech-count-'+tech.id, store.get('tech-count-'+tech.id,0)+1); store.set('last-practice-at', Date.now()); funnel('session_completed'); }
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
  const mqEl=$('#mirror-q'); if(mqEl){ mqEl.classList.add('hidden'); mqEl.textContent=''; }
  const armSt=$('#chain-arm-status'); if(armSt) armSt.textContent = store.get('tomorrow-arm',null) ? 'Tomorrow is armed. Rest now.' : '';
  const shSt=$('#chain-share-status'); if(shSt) shSt.textContent='';
  checkSankalpaOffering();
  show('session');
  $('#complete-overlay').classList.remove('hidden');
}
$('#reflect-save').addEventListener('click',()=>{
  const note = $('#reflect-text').value.trim();
  if(!note){ $('#reflect-text').focus(); return; }
  saveDiary({ techName: pendingReflect? pendingReflect.techName : 'Practice', seconds: pendingReflect? pendingReflect.seconds : 0, note });
  funnel('diary_saved');
  $('#reflect-saved').classList.remove('hidden');
  const mq = mirrorQuestion(note, null);
  const mqEl = $('#mirror-q');
  if(mqEl){ mqEl.textContent = mq; mqEl.classList.remove('hidden'); }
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
$('#complete-done').addEventListener('click',()=>{
  $('#complete-overlay').classList.add('hidden');
  const done = store.get('sessions-completed-total',0)+1;
  store.set('sessions-completed-total', done);
  if(done===3 && !store.get('paywall-after-3rd-shown', false)){
    store.set('paywall-after-3rd-shown', true);
    openPaywall('after3', ()=>show('home'));
    return;
  }
  show('home');
});
$('#transition-end').addEventListener('click',()=>{ cancelRoutine(); $('#routine-transition').classList.add('hidden'); show('routines'); });

/* shared helpers for factories */
const api = {
  setPill, setCue, setRoundLabel, bell, chime,
  speak(text, opts){
    const g = SE.guidance || 'guided';
    if(g==='silent') return;
    if(g==='fading'){ SE.speakCount = (SE.speakCount||0)+1; if(SE.speakCount > 6) return; }
    Voice.say(text, opts);
  },
  setFigure(v){ SE.natural = false; SE.target = Math.max(0, Math.min(1, v)); },
  setNatural(base){ SE.natural = true; SE.naturalBase = (base==null? 0.45 : Math.max(0.1, Math.min(0.8, base))); },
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
  const total = opts.minutes*60, SETTLE = 15, FIN = 11, CYCLE = 13.8, IN = 8.8, STROKE = 1.1; // v0.8.2 slower staircase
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
        const ph = (el % 10)/10, lvl = ph<0.5 ? ph*2 : 2-ph*2;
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
        const idx = Math.floor(ct/STROKE), frac = (ct - idx*STROKE)/STROKE;
        const rise = Math.min(1, frac/0.85), lvl = (idx + rise*rise*(3-2*rise))/8;
        api.setPill('Breathe in', true); api.setFigure(lvl); setBars(lvl); setOrb(lvl);
        swoosh.setAttribute('stroke-dasharray','0 100');
        api.setCue(`Breathe in — <span class="gold-word">stroke ${idx+1}</span>`, 'Through the nose · sit tall');
        if(idx!==lastStroke){ lastStroke=idx; bell(740, .3, .010); }
        if(idx===0 && rounds<=2) api.speak('Breathe in — eight strokes');
        lastPhase='in';
      } else {
        const f = (ct-IN)/5, lvl = 1-f;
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
  const total = opts.minutes*60, SEG = 1.15, SETTLE = 10, CYCLE = (inn+out)*SEG; // v0.8.2 slower steps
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
        s.style.opacity = i===idx ? (0.45+0.55*Math.min(1,frac/0.85)) : 1;
      });
      if(el < SETTLE){
        const ph=(el%10)/10, lvl = ph<0.5? ph*2 : 2-ph*2;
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
        api.setFigure((idx + (r=>r*r*(3-2*r))(Math.min(1,frac/0.85)))/inn);
        paint(inSegs, idx, frac); paint(outSegs,-1,0);
        if(lastDir!=='in'){ lastDir='in'; cueEl.innerHTML = `<span class="gold-word">In</span> — ${numsHTML(inn)}`; if(cycles<=3) api.speak('In'); }
        paintNums(cueEl, idx);
        $('#cue-sub').textContent = 'Equal strokes · tiny pause between each';
      } else {
        const ct2 = ct - inn*SEG, idx = Math.floor(ct2/SEG), frac = (ct2-idx*SEG)/SEG;
        api.setPill('Breathe out', false);
        api.setFigure(1 - (idx + (r=>r*r*(3-2*r))(Math.min(1,frac/0.85)))/out);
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
  const N = opts.breaths, CYCLE = 10, QUIET = 60, total = N*CYCLE + QUIET; // v0.8.2: 5s in / 5s out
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
        api.setPill('Rest', false); api.setNatural(0.3);
        arc.setAttribute('stroke-dasharray', `${C} 0`);
        numEl.textContent = N;
        api.setCue('Sit <span class="gold-word">quietly</span>', 'Feel the coolness · nothing to do');
        if(lastPhase!=='rest'){ lastPhase='rest'; api.speak('Rest now. Sit quietly.'); }
        api.setRoundLabel(''); return;
      }
      const idx = Math.floor(el/CYCLE), ct = el - idx*CYCLE, inhale = ct < 5;
      const done = idx + ct/CYCLE;
      arc.setAttribute('stroke-dasharray', `${(done/N)*C} ${C}`);
      numEl.textContent = idx+1;
      api.setRoundLabel('');
      if(inhale){
        const f = ct/5; api.setPill('Breathe in', true); api.setFigure(f*0.7);
        api.rig.setTilt(-4*Math.sin(f*Math.PI));
        if(el - lastEmit > 0.14){ lastEmit = el; api.fx.emitAt({x:.5,y:.295}, 2, -1); }
        api.setCue(opts.form==='sitkari' ? '<span class="gold-word">Sip</span> the air in through your teeth'
                                        : '<span class="gold-word">Sip</span> the air in through your curled tongue', 'Feel the coolness · go slowly');
        if(lastPhase!=='in'){ lastPhase='in'; bell(660,.5,.02); if(idx<3) api.speak('Sip the air in'); }
      } else {
        const f = (ct-5)/5; api.setPill('Breathe out', false); api.setFigure((1-f)*0.7);
        api.rig.setTilt(0);
        api.setCue('Close your mouth — <span class="gold-word">out</span> through the nose', 'Feel the coolness · go slowly');
        if(lastPhase!=='out'){ lastPhase='out'; chime(); if(idx<3) api.speak('Out through the nose'); }
      }
    }
  };
};

FACTORIES.sitkari = FACTORIES.sitali;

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
  const pace = opts.pace, REH = 30, WORK = 60, REST = 30, FIN = 30;
  // v0.8.2 gentler start: each round eases from 60% to full pace over 15s.
  // phaseAt integrates that ramp so the counter never jumps.
  const phaseAt = lt => pace * (lt < 15 ? 0.6*lt + 0.4*lt*lt/30 : lt - 3);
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
        api.setFigure((lt*0.5)%1<0.5? 0.42-0.12*((lt*0.5)%1*2) : 0.30+0.12*(((lt*0.5)%1-0.5)*2));
        api.rig.setGlow('navel', .45 + .3*Math.sin(lt*Math.PI*2));
        api.rig.setPulse(Math.max(0, Math.sin(lt*Math.PI)));
        api.setCue('Rehearsal — <span class="gold-word">feel the navel</span> move','Slow and easy · half a breath per second');
        api.setRoundLabel('Rehearsal'); counterEl.textContent = Math.floor(lt*0.5);
        if(lastSeg!==segKey){ lastSeg=segKey; api.speak('Rehearsal. Feel the navel move — slow and easy.'); }
      } else if(name==='work'){
        const ph = phaseAt(lt), cyc = Math.floor(ph);
        cycles = Math.round((round-1)*phaseAt(WORK)) + cyc;
        const c = ph%1;
        api.setPill('Breath of Fire', true);
        api.setFigure(c<0.5? 0.44-0.14*(c*2) : 0.30+0.14*((c-0.5)*2)); // exhale first, then inhale
        api.rig.setGlow('navel', .95);
        api.rig.setPulse(c<0.5? 1-c*2 : (c-0.5)*2);
        if(cyc!==lastCycle){ lastCycle=cyc; api.fx.ring('navel'); }
        counterEl.textContent = cycles;
        api.setCue('<span class="gold-word">Equal in · equal out</span> — powered from the navel', lt<15 ? 'Easing in — the pace builds gently' : 'Through the nose · no pauses');
        api.setRoundLabel(`Round ${round} of 3`);
        if(lastSeg!==segKey){ lastSeg=segKey; api.speak(`Round ${round} — Breath of Fire. Equal in, equal out.`); }
      } else if(name==='rest'){
        const ph=(lt%10)/10, lvl = ph<0.5? ph*2 : 2-ph*2;
        api.setPill('Rest — breathe normally', false);
        api.setFigure(lvl*0.8);
        api.rig.setGlow('navel', .2); api.rig.setPulse(0);
        counterEl.textContent = cycles;
        api.setCue('Rest — <span class="gold-word">breathe normally</span>','Let the fire settle');
        api.setRoundLabel(`Rest after round ${round}`);
        if(lastSeg!==segKey){ lastSeg=segKey; api.speak('Rest. Breathe normally.'); }
      } else {
        const b = Math.floor(lt/10)+1, ph=(lt%10)/10, lvl = ph<0.5? ph*2 : 2-ph*2;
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
      const ct = el % 11; n = Math.floor(el/11)+1; // v0.8.2: 5s in / 6s out
      const e = $('#ldb-n'); if(e) e.textContent = Math.min(n, 17);
      if(ct<5){ api.setPill('Breathe in', true); api.setFigure(ct/5); api.setCue('Breathe in — <span class="gold-word">long and deep</span>','Fill the belly, then the chest');
        if(lastPhase!=='in'){ lastPhase='in'; if(n<=4) api.speak('Breathe in — long and deep'); } }
      else { api.setPill('Breathe out', false); api.setFigure(1-(ct-5)/6); api.setCue('Breathe out — <span class="gold-word">slow and complete</span>','Let everything soften');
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
        // v0.8.2 gentler start: cycle eases 1.7s -> 1.25s over 45s (phase integral)
        const cycLen = el < 45 ? 1.7 - 0.45*(el/45) : 1.25;
        const phase = el < 45 ? (45/0.45)*Math.log(1.7/cycLen) : (45/0.45)*Math.log(1.7/1.25) + (el-45)/1.25;
        const c = (phase % 1) * cycLen, sat = c < cycLen*0.48;
        chips.sat.classList.toggle('on', sat); chips.naam.classList.toggle('on', !sat);
        // the body carries the teaching: navel flares on SAT, fingertip/crown on NAAM
        api.rig.setGlow('navel', sat? 1 : .3);
        api.rig.setGlow('fingertip', sat? .35 : 1);
        api.rig.setGlow('crown', sat? .3 : .95);
        api.rig.setPulse(sat? 1 : 0.15);
        const q = sat? c/(cycLen*0.48) : (c-cycLen*0.48)/(cycLen*0.52);
        api.setFigure(sat? 0.52-0.22*q : 0.30+0.22*q); // SAT exhales (navel in), NAAM inhales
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
        api.setNatural(0.3); // rest: Babaji breathes naturally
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
  const total = opts.minutes*60, CYCLE = 36; // v0.8.2 slower mantra cycle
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
      if(ct < 14){ // rising — SA RE SA SA ×3, hands travel navel -> brow
        const rep = Math.min(2, Math.floor(ct/(14/3))), syl = Math.floor((ct%(14/3))/(14/12));
        api.rig.setHands(ct/14, 0);
        mantraEl.innerHTML = mantraHTML(SYL.rise, syl); dots(rep + ((ct%(14/3))>4.2?1:0));
        api.setPill('Rising', true);
        api.setNatural(0.35 + 0.2*(ct/14));
        api.setCue('Palms together — <span class="gold-word">rise</span> slowly', voiceSub+' · your breath stays natural');
        if(lastSeg!=='rise'+cyc){ lastSeg='rise'+cyc; chant('Sa Re Sa Sa'); }
      } else if(ct < 18){ // SA RANG — lotus opens at the brow
        const f = (ct-14)/4;
        api.rig.setHands(1, Math.sin(Math.min(1,f)*Math.PI*0.5));
        api.rig.setGlow('crown', .5 + .5*Math.sin(f*Math.PI));
        mantraEl.innerHTML = '<span class="syl on">SA RANG</span>'; dots(3);
        api.setPill('Lotus', true); api.setNatural(0.5);
        api.setCue('Open like a <span class="gold-word">lotus</span> at your brow', voiceSub);
        if(lastSeg!=='lotus'+cyc){ lastSeg='lotus'+cyc; chant('Sa Rang'); }
      } else if(ct < 32){ // returning — HAR RE HAR HAR ×3
        const lt = ct-18, rep = Math.min(2, Math.floor(lt/(14/3))), syl = Math.floor((lt%(14/3))/(14/12));
        api.rig.setHands(1 - lt/14, 0.35*(1 - lt/14));
        mantraEl.innerHTML = mantraHTML(SYL.ret, syl); dots(rep);
        api.setPill('Returning', false);
        api.setNatural(0.5 - 0.15*(lt/14));
        api.setCue('Fingers turn down — <span class="gold-word">float</span> back to your navel', voiceSub+' · your breath stays natural');
        if(lastSeg!=='ret'+cyc){ lastSeg='ret'+cyc; chant('Har Re Har Har'); }
      } else { // HAR RANG — settle at the navel
        api.rig.setHands(0, 0);
        api.rig.setGlow('navel', .7);
        mantraEl.innerHTML = '<span class="syl on">HAR RANG</span>'; dots(0);
        api.setPill('Settle', false); api.setNatural(0.35);
        api.setCue('Settle at the <span class="gold-word">navel</span>', 'Your breath stays natural — nothing to count');
        if(lastSeg!=='settle'+cyc){ lastSeg='settle'+cyc; chant('Har Rang'); }
      }
    }
  };
};

/* ---------- Hong-Sau ---------- */
FACTORIES.hongsau = function(opts, api){
  const PREP = opts.prep==='yes' ? 144 : 0, PRAC = opts.minutes*60, END = 24, STILL = (opts.stillSec!=null? opts.stillSec : 300);
  let phase = PREP? 'prep':'calibrate', phaseStart = 0, taps = [], cycleLen = 8; // v0.8.2 calm natural default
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
              cycleLen = Math.max(4, Math.min(12, ((taps[2]-taps[0])/2))); // follow the practitioner, never frantic
              setPhase('practice', el);
            }
          });
          api.speak('Breathe naturally — do not control it. Tap the circle as each new breath begins.');
        }
        api.setNatural(0.3);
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
        const b = Math.floor(lt/8), ct = lt%8, lvl = ct<4? ct/4 : 1-(ct-4)/4;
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
        api.setNatural(0.3);
        api.setAura(.5 + .28*Math.sin(el*0.8));
        api.setPill('Stillness', false);
        api.setCue('Sit in the <span class="gold-word">stillness</span>','The after-peace is part of the practice');
        api.setRoundLabel('');
        if(lt >= STILL) finished = true;
      }
    }
  };
};


/* ================= Generic engine for the v0.2.0 technique wave =================
   One factory drives ratio / mantra / awareness / rapid / gaze
   practices from each technique's `engine` config, on the same breath
   clock (api.setFigure) as the hand-built factories. */
function genericFactory(tech){
  return function(opts, api){
    const E = tech.engine || {type:'ratio', phases:[{n:'Breathe in',s:4,from:0,to:1,cue:'Breathe in',say:'Breathe in.'},{n:'Breathe out',s:4,from:1,to:0,cue:'Breathe out',say:'Breathe out.'}]};
    const total = (opts.minutes||5)*60;
    const SETTLE = 10, FIN = 8;
    let lastKey='', cycles=0, counterEl=null, subEl=null, chipsEl=null, pointEl=null;
    const spoken = new Set();
    const speakOnce=(k,t)=>{ if(!spoken.has(k)){ spoken.add(k); api.speak(t); } };
    function phases(){
      let ph = (E.phases||[]).slice();
      if(opts.hold==='no') ph = ph.filter(x=>!/^Hold/i.test(x.n));
      return ph;
    }
    function phaseAt(el){
      const ph = phases();
      const cyc = ph.reduce((a,x)=>a+x.s,0) || 8;
      const ct = el % cyc;
      let acc=0;
      for(let i=0;i<ph.length;i++){
        if(ct < acc+ph[i].s) return {p:ph[i], idx:i, f:(ct-acc)/ph[i].s, cyc, ct};
        acc += ph[i].s;
      }
      return {p:ph[0], idx:0, f:0, cyc, ct:0};
    }
    function mantraPhaseAt(frac){
      const ph = E.phases||[{n:'Chant',f:1}];
      let acc=0;
      for(let i=0;i<ph.length;i++){ if(frac < acc+ph[i].f) return {p:ph[i], idx:i}; acc+=ph[i].f; }
      return {p:ph[ph.length-1], idx:ph.length-1};
    }
    return {
      setup(){
        const z = api.scene(`<div class="sc-mid">
          <div class="still-dot" id="gen-point" style="display:none"></div>
          <div class="ring-num" id="gen-counter"></div>
          <div class="ring-word" id="gen-sub"></div>
          <div class="chips-words" id="gen-chips" style="margin-top:14px"></div>
        </div>`);
        counterEl = z.querySelector('#gen-counter'); subEl = z.querySelector('#gen-sub');
        chipsEl = z.querySelector('#gen-chips'); pointEl = z.querySelector('#gen-point');
        if(E.type==='gaze' && E.point==='light' && pointEl) pointEl.style.display='';
        if(E.type==='mantra' && chipsEl){
          chipsEl.innerHTML = (E.syllables||[]).map((w,i)=>`<span class="word-chip" data-i="${i}">${esc(w)}</span>`).join('');
        }
      },
      total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
      stats:()=>`${opts.minutes} minutes · ${cycles} cycles`,
      tick(el){
        if(el < SETTLE){
          const ph=(el%10)/10, lvl=ph<0.5?ph*2:2-ph*2;
          api.setPill('Settle', false); api.setFigure(lvl*0.85);
          api.setCue('Breathe <span class="gold-word">smoothly</span> — settle in','Sit tall · spine straight, not rigid');
          speakOnce('settle','Settle in. Breathe smoothly.');
          if(counterEl) counterEl.textContent='';
          return;
        }
        if(el > total-FIN){
          const f=el-(total-FIN);
          api.setPill('Finish', true); api.setNatural(0.3);
          api.setCue('Let the breath be <span class="gold-word">natural</span>','Rest in the stillness you have gathered');
          speakOnce('fin','Let the breath be natural. Rest.');
          if(counterEl) counterEl.textContent='';
          return;
        }
        const t = el-SETTLE, span = total-SETTLE-FIN;
        if(E.type==='ratio'){
          const r = phaseAt(t); cycles = Math.floor(t/r.cyc)+1;
          const lvl = r.p.from + (r.p.to-r.p.from)*(r.f*r.f*(3-2*r.f)); // v0.8.2 smooth crossfade
          api.setPill(r.p.n, r.p.to>r.p.from); api.setFigure(lvl);
          api.setCue(r.p.cue||r.p.n, r.p.sub||'');
          api.setRoundLabel('Cycle '+cycles);
          const key='r'+r.idx+'-'+cycles;
          if(lastKey!==key){ lastKey=key; if(cycles<=3 && r.p.say) api.speak(r.p.say); if(r.p.to>r.p.from) chime(); }
          if(counterEl) counterEl.textContent = String(Math.max(1, Math.ceil(r.p.s*(1-r.f))));
          if(subEl) subEl.textContent = r.p.n.toUpperCase();
        } else if(E.type==='mantra'){
          const frac = t/span, mp = mantraPhaseAt(frac);
          const syl = E.syllables||['Om'], sylSec = E.sylSec||1;
          const si = Math.floor(t/sylSec)%syl.length; cycles = Math.floor(t/(sylSec*syl.length))+1;
          api.setPill(mp.p.n, true); api.setNatural(0.5);
          const finger = E.fingerCues? ' · '+E.fingerCues[si] : '';
          api.setCue(`<span class="gold-word">${esc(syl[si])}</span>`, esc(mp.p.n+ (finger? ' — '+E.fingerCues[si]:'')));
          api.setRoundLabel('Cycle '+cycles);
          if(chipsEl) chipsEl.querySelectorAll('.word-chip').forEach((c,i)=>c.classList.toggle('on', i===si));
          const key='m'+mp.idx; if(lastKey!==key){ lastKey=key; if(mp.p.say) api.speak(mp.p.say); }
          if(counterEl) counterEl.textContent='';
          if(subEl) subEl.textContent='';
        } else if(E.type==='awareness'){
          const pts = E.points||['Awareness'], ps = E.pointSec||15;
          const totalPts = pts.length*(E.rounds||1);
          const idx = Math.min(totalPts-1, Math.floor(t/ps));
          const pi = idx%pts.length; cycles = Math.floor(idx/pts.length)+1;
          const f = (t-idx*ps)/ps;
          api.setPill('Awareness', true); api.setNatural(0.35+0.3*(pi/Math.max(1,pts.length-1)));
          api.setCue(`<span class="gold-word">${esc(pts[pi])}</span>`, 'Let awareness rest here · breathe naturally');
          api.setRoundLabel('Round '+cycles+' of '+(E.rounds||1));
          const key='a'+idx; if(lastKey!==key){ lastKey=key; if(idx===0 && E.say) api.speak(E.say); else if(cycles===1) api.speak(pts[pi]); chime(); }
          if(counterEl) counterEl.textContent = String(Math.max(1, Math.ceil(ps*(1-f))));
          if(subEl) subEl.textContent = 'POINT '+(pi+1)+' / '+pts.length;
        } else if(E.type==='rapid'){
          const rs=E.roundSec||60, rest=E.restSec||30, CYC=rs+rest, ct=t%CYC; cycles=Math.floor(t/CYC)+1;
          api.setRoundLabel('Round '+cycles);
          if(ct<rs){
            // v0.8.2 gentler start: ramp 60% -> full pace over 15s (phase integral)
            const pace = E.pace||1;
            const ph = (pace * (ct < 15 ? 0.6*ct + 0.4*ct*ct/30 : ct - 3))%1;
            api.setPill('Breathe', true); api.setFigure(ph<0.5? 0.52-0.22*(ph*2) : 0.30+0.22*((ph-0.5)*2)); // exhale first, then inhale
            api.setCue(E.cue||'Breathe', E.sub||'');
            if(lastKey!=='rp'+cycles){ lastKey='rp'+cycles; if(E.say) api.speak(E.say); }
            if(counterEl) counterEl.textContent=String(Math.ceil(rs-ct));
            if(subEl) subEl.textContent='ROUND '+cycles;
          } else {
            api.setPill('Rest', false); api.setNatural(0.35);
            api.setCue('Rest — <span class="gold-word">breathe naturally</span>','Let the body settle before the next round');
            if(lastKey!=='rr'+cycles){ lastKey='rr'+cycles; api.speak('Rest. Breathe naturally.'); chime(); }
            if(counterEl) counterEl.textContent=String(Math.ceil(CYC-ct));
            if(subEl) subEl.textContent='REST';
          }
        } else if(E.type==='gaze'){
          const gs=E.gazeSec||45, rest=E.restSec||30, CYC=gs+rest, ct=t%CYC; cycles=Math.floor(t/CYC)+1;
          api.setRoundLabel('Cycle '+cycles);
          if(ct<gs){
            api.setPill(E.point==='brow'?'Brow gaze':'Gaze', true); api.setNatural(0.5);
            api.setCue(E.point==='brow'?'Gaze rests at the <span class="gold-word">brow point</span>':'Gaze at the <span class="gold-word">point of light</span>', E.point==='brow'?'Eyes closed · never strain or cross the eyes':'Steady, soft gaze · blink whenever you need to');
            if(lastKey!=='gz'+cycles){ lastKey='gz'+cycles; if(E.say) api.speak(E.say); }
            if(counterEl) counterEl.textContent=String(Math.ceil(gs-ct));
          } else {
            api.setPill('Rest eyes', false); api.setNatural(0.4);
            api.setCue('Close the eyes — <span class="gold-word">watch the after-image</span>','Rest at the brow point');
            if(lastKey!=='gr'+cycles){ lastKey='gr'+cycles; api.speak('Close the eyes. Watch the after-image.'); }
            if(counterEl) counterEl.textContent=String(Math.ceil(CYC-ct));
          }
          if(subEl) subEl.textContent=E.point==='brow'?'SHAMBHAVI':'TRATAKA';
        }
      }
    };
  };
}
for(const t of TECHNIQUES){ if(t.engine && !FACTORIES[t.id]) FACTORIES[t.id] = genericFactory(t); }

/* ================= Premium (hidden: everything is free right now) =================
   ONE free list everywhere (matches Android PremiumGate.freeIds:
   8 Stroke, Sitali, Hong-Sau). Premium is not on sale yet, so no gate
   interrupts practice — the paywall page only explains that honestly. */
const FREE_TECH_IDS = ['eightstroke','sitali','hongsau'];
const FREE_TECHS = new Set(FREE_TECH_IDS);
function isPremiumTech(t){ return !!t && !FREE_TECHS.has(t.id) && t.id!=='ldb'; }
let paywallReturn = null;
let paywallFrom = 'home';
function openPaywall(reason, onContinue){
  funnel('paywall_viewed');
  paywallReturn = onContinue || null;
  paywallFrom = currentView || 'home';
  renderPaywall(reason);
  show('paywall');
}
function premiumGate(t, proceed){
  // Premium hidden / not on sale: every practice is free right now.
  // No paywall theatre between the caution and the sitting.
  proceed();
}

/* ================= Sit in Silence ================= */
const SIL = { active:false, durSec:600, t0:0, paused:false, pauseStart:0, pausedTotal:0, timer:0, wakeLock:null, segmentMode:false, autoPaused:false,
  theme:null, presetMin:null, together:false, endAtMs:0, joinedAtMs:0, sitLabel:'' };
function silenceMinutes(){ return store.get('silence-min', isSenior() ? 5 : 10); }
function openSilence(theme){
  SIL.segmentMode = false; SIL.together = false;
  SIL.theme = theme || null;
  SIL.presetMin = theme ? theme.minutes : null;
  $('#silence-emblem').src = ART.hero || ART.emblem;
  const themeBox = $('#silence-theme-box');
  if(theme){
    $('#silence-theme-name').textContent = 'Silent sit · ' + theme.name;
    $('#silence-theme-text').textContent = theme.line;
    themeBox.classList.remove('hidden');
  } else themeBox.classList.add('hidden');
  const host = $('#silence-chips'); host.innerHTML='';
  const chosen = SIL.presetMin || silenceMinutes();
  for(const m of [1,2,5,10,15,20,30,45,60]){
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
  $('#silence-stage-img').src = ART.hero || ART.emblem;
  $('#silence-stage-img').classList.add('breathing'); // Babaji breathes with you (12 s slow cycle, v0.8.2)
  $('#silence-stage-img').classList.remove('paused');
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
  $('#silence-stage-img').classList.toggle('paused', SIL.paused);
  $('#silence-pause-glyph').innerHTML = icon(SIL.paused? 'play':'pause');
}
function stopSilence(resetView=true){
  SIL.active=false; clearInterval(SIL.timer);
  const simg = $('#silence-stage-img'); if(simg){ simg.classList.remove('breathing'); simg.classList.remove('paused'); }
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
    return { id:c.id, name:c.name, segments: c.segments.map((seg,i)=>{
      const savedMin = s && s.segments[i] && s.segments[i].minutes;
      const gentleMin = isSenior() && seg.choices ? Math.min(...seg.choices) : seg.minutes;
      return { ...seg, minutes: savedMin || gentleMin };
    }) };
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
  const ds = $('#diary-scene'); if(ds && ART.sceneDiary) ds.src = ART.sceneDiary;
  renderWeeklySummary();
  const host = $('#diary-list'); if(!host) return;
  const entries = store.get('diary', []);
  host.innerHTML = `<h2 class="card-title" style="margin:6px 2px 10px">Reflections</h2>`;
  if(!entries.length){
    const c = document.createElement('div'); c.className='card';
    c.innerHTML = `<p class="empty-note">Your diary is quiet for now.<br>After a sitting, a few honest words here become a gentle record of your path.</p>`;
    host.appendChild(c); return;
  }
  // Render cap: a years-long diary must not build thousands of DOM
  // cards at once. Latest 100 shown; the full diary stays stored.
  const visible = entries.slice(-100);
  if(entries.length > visible.length){
    const note = document.createElement('p'); note.className='empty-note';
    note.textContent = 'Showing your latest ' + visible.length + ' of ' + entries.length + ' reflections.';
    host.appendChild(note);
  }
  for(const e of visible){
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
function lessonIsPremium(l){ if(l && l.closedDoor) return false; const kb=KB(); if(!kb||!l) return false; for(let i=0;i<(kb.stages||[]).length;i++){ if((kb.stages[i].lessons||[]).some(x=>x.id===l.id)) return stageIsPremium(kb.stages[i], i); } return false; }
function stageIsPremium(stage, idx){ if(stage && stage.free===true) return false; if(stage && stage.premium===true) return true; return idx>0; }
function lessonReadText(l){ return parasOf(l.read || l.body || l.content || l.text).join('\n\n'); }
function renderLearn(){
  renderLearnHub();
  const host = $('#learn-body'); if(!host) return;
  host.innerHTML='';
  const kb = KB();
  if(!kb || !Array.isArray(kb.stages) || !kb.stages.length){
    host.innerHTML = `<div class="card"><h2 class="card-title">Learn</h2><p class="empty-note">Lessons are not yet written with care.<br>Please it will appear here when it is ready — your practices are here in the meantime.</p></div>`;
    return;
  }
  kb.stages.forEach((stage, si)=>{
    const wrap = document.createElement('div'); wrap.className='learn-stage'; wrap.style.setProperty('--i', si);
    const stagePremium = stageIsPremium(stage, si);
    const premium = stagePremium && !isUnder18(); // under-18: no Premium upsell; free practice unaffected
    wrap.innerHTML = `<div class="learn-stage-head"><h2>${esc(stage.title||('Stage '+(si+1)))}</h2></div>${stage.subtitle? `<p style="font-size:13px;line-height:1.6;color:var(--brown-soft);margin-bottom:6px">${esc(stage.subtitle)}</p>`:''}`;
    if(premium){
      const n = document.createElement('p'); n.className='premium-note';
      n.textContent = 'Free right now — Premium is not on sale yet, so every stage is open. Stage 1 and your daily sitting stay free forever.';
      wrap.appendChild(n);
    } else if(stagePremium && isUnder18()){
      const n = document.createElement('p'); n.className='premium-note';
      n.textContent = 'Premium needs a parent or guardian’s consent (DPDP), so it stays off for now. Your free practice and Stage 1 are fully yours.';
      wrap.appendChild(n);
    }
    for(const l of (stage.lessons||[])){
      const row = document.createElement('button'); row.className='tech-row';
      row.innerHTML = `<span class="tech-medal">${icon('lotus')}</span>
        <span class="tech-main"><span class="tech-name">${esc(l.title||'Lesson')}</span><br><span class="tech-tag">${esc(l.subtitle||l.tag||'Read · Listen · Practise · Reflect')}</span></span>
        <span class="tech-meta">${l.closedDoor?'Info →':'Open →'}</span>`;
      row.addEventListener('click',()=>openLesson(l, false));
      wrap.appendChild(row);
    }
    host.appendChild(wrap);
  });
  if(Array.isArray(kb.talks) && kb.talks.length){
    const wrap = document.createElement('div'); wrap.className='learn-stage'; wrap.id='learn-talks';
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
function openLesson(l, premium){
  premium = !!premium && !isUnder18(); // under-18: no Premium purchase path; reading continues free
  funnel('lesson_opened');
  stopChunks();
  $('#lesson-topbar').textContent = l.title||'Lesson';
  const host = $('#lesson-body');
  const readText = lessonReadText(l);
  const paras = parasOf(readText);
  host.innerHTML = `<h2 class="lesson-title">${esc(l.title||'Lesson')}</h2>
    ${l.minutes? `<p style="color:var(--ochre);font-size:12.5px;font-weight:600">About ${l.minutes} minutes · Read · Listen · Practise · Reflect</p>`:''}
    ${l.subtitle? `<p style="color:var(--brown-soft);font-size:13.5px">${esc(l.subtitle)}</p>`:''}
    <h3>Read</h3>
    <div class="lesson-body">${paras.length? paras.map(p=>`<p>${esc(p)}</p>`).join('') : '<p>Reading text is not yet written.</p>'}</div>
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
    n.textContent = l.practiseNote || 'Sit quietly for a few minutes and let this lesson settle. The practices in Breathe are your companions.';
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
  host.querySelector('#lesson-listen').addEventListener('click',()=>{
    if(getLang()==='hi'){
      const hiT = l.listenHi || (KB() && KB().lessonHi && KB().lessonHi[l.id]) || readText;
      speakChunks(hiT);
    } else speakChunks(readText);
  });
  host.querySelector('#lesson-stop').addEventListener('click',()=>stopChunks());
  host.querySelector('#lesson-reflect-save').addEventListener('click',()=>{
    const note = host.querySelector('#lesson-reflect').value.trim();
    if(!note){ host.querySelector('#lesson-reflect').focus(); return; }
    saveDiary({ techName: l.title||'Lesson', seconds:0, note });
    funnel('diary_saved');
    host.querySelector('#lesson-reflect-saved').classList.remove('hidden');
    const mq = mirrorQuestion(note, l);
    let mqEl = host.querySelector('#lesson-mirror');
    if(!mqEl){ mqEl=document.createElement('p'); mqEl.id='lesson-mirror'; mqEl.className='mirror-q'; host.appendChild(mqEl); }
    mqEl.textContent = mq;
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
    <div class="lesson-body">${transcript.length? transcript.map(p=>`<p>${esc(p)}</p>`).join('') : '<p>Transcript is not yet written.</p>'}</div>`;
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
  if(e.premium && !isUnder18()) chips.push('<span class="chip plain">Free right now</span>');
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
$('#library-search').addEventListener('input', kbDebounce(e=>{ libState.q = e.target.value; renderLibraryList(); }, 150));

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
let postureReturn = 'learn';
function openPosture(id){
  const t = techById(id); if(!t) return;
  postureReturn = currentView==='library' ? 'library' : 'learn';
  $('#posture-topbar').textContent = t.name;
  const host = $('#posture-body');
  const steps = postureSteps(t);
  host.innerHTML = `<div class="posture-hero"><img src="${techArtSrc(t)}" alt=""></div>
    <div class="eyebrow">POSTURE &amp; PREPARATION</div>
    <h2 class="lesson-title">${esc(t.name)}</h2>
    <p style="color:var(--brown-soft);font-size:13.5px;margin-bottom:6px">${esc(t.tag)} · ${esc(t.difficulty)} · ${esc(techLibraryMeta(t))}</p>
    <ol class="posture-steps">${steps.map((s,i)=>`<li><span class="step-num">${i+1}</span><span>${esc(s)}</span></li>`).join('')}</ol>
    <div class="caution-box"><strong>Take care —</strong> ${esc(t.caution)}</div>
    <button class="btn-gold big" id="posture-begin">Open practice</button>
    <button class="btn-ghost" id="posture-library">${postureReturn==='library' ? 'Back to the library' : 'Back to Learn'}</button>`;
  host.querySelector('#posture-begin').addEventListener('click',()=>openDetail(t.id));
  host.querySelector('#posture-library').addEventListener('click',()=>show(postureReturn));
  show('posture');
}
$('#posture-back').addEventListener('click',()=>show(postureReturn));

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
  const te = $('#together-emblem'); te.src = ART.sceneSitTogether || ART.emblem; te.classList.add('scene-wide'); te.alt = 'Babaji sitting together with devotees';
  $('#gathering-emblem').src = ART.closeup || ART.emblem;
  const note = $('#together-room-note');
  if(SIT_ROOM_URL){
    note.textContent = 'Our live room opens 5 minutes before each sit, and stays open until the closing bell.';
  } else {
    note.textContent = 'There is no live room yet — it opens with our first hosted sit. Until then, we sit together in shared silence at the same hour, opened and closed by the bell here.';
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
    $('#together-state').textContent = 'Our next shared silence is ' + fmtIST(sit.start) + ' (' + fmtLocal(sit.start) + ' your time). The gathering opens 5 minutes before the hour.';
    sitBtn.disabled = false;
    sitBtn.textContent = store.get('together-reminder', false) ? 'Reminder on — see you at the sit' : 'Remind me 10 minutes before';
    $('#together-sit-hint').textContent = 'Sitting opens 5 minutes before — ' + fmtLocalTime(sit.start - 5*60000) + ' your time. Until then, set a reminder or simply return at the hour.';
  }
  if(SIT_ROOM_URL){
    joinBtn.disabled = !st.current;
    joinBtn.textContent = st.current ? 'Join live room' : 'Join live room — opens 5 minutes before';
  } else {
    joinBtn.disabled = true;
    joinBtn.textContent = 'Live room not open yet';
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
  if(!st.current){
    // Off-hours primary action: turn the reminder on (next-sit info above).
    const box = $('#together-reminder-on');
    if(!store.get('together-reminder', false)){ box.checked = true; box.dispatchEvent(new Event('change')); }
    $('#together-sit-hint').textContent = st.next
      ? 'Reminder on. Next sit: ' + fmtIST(st.next.start) + ' · ' + fmtLocal(st.next.start) + ' your time.'
      : 'Reminder on.';
    tickTogether();
    return;
  }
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
  status.textContent = 'There is no live room yet. We sit together in shared silence at the same hour — the shared silence above works today, with the same bell for everyone.';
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


/* ============================================================
   v0.2.0 WEB MIRROR — growth, content mirrors, monetization
   ============================================================ */

/* ---------- Sacred Calendar computation ---------- */
function lunarAge(date){
  return ((date.getTime() - Date.UTC(2000,0,6,18,14))/864e5) % 29.53059;
}
function sacredEventsForYear(year){
  if(Array.isArray(window.KB_EVENTS)){
    return window.KB_EVENTS
      .filter(e=>String(e.date||'').startsWith(String(year)+'-'))
      .map(e=>({date:new Date(e.date+'T00:00:00'), days:1, name:e.name, kind:e.kind, line:e.line, tech:e.tech, lesson:e.lesson, approx:!!e.approx}))
      .sort((a,b)=>a.date-b.date);
  }
  const out = [];
  const cal = window.KB_CALENDAR || [];
  for(const e of cal){
    if(e.year && e.year!==year) continue;
    out.push({date:new Date(year, e.month-1, e.day), days:e.days||1, name:e.name, kind:e.kind, line:e.line, tech:e.tech, lesson:e.lesson, approx:!!e.year});
  }
  // Full moons + Ekadashi (approx from lunar age: Ekadashi ≈ tithi 11 → age ~10.8 and ~25.6)
  const start = new Date(year,0,1), end = new Date(year,11,31);
  let lastFull=-99, lastEka=-99;
  for(let d=new Date(start); d<=end; d.setDate(d.getDate()+1)){
    const age = lunarAge(d);
    const dayIdx = Math.floor((d-start)/864e5);
    if(age>14.2 && age<15.4 && dayIdx-lastFull>20){
      lastFull=dayIdx;
      out.push({date:new Date(d), days:1, name:'Full Moon', kind:'Moon', line:'Antar Naad — the practice we never skip on a full moon.', tech:'antarnaad', lesson:'spine-1-antar-naad', approx:true});
    }
    const isEka = (age>10.3 && age<11.3) || (age>25.1 && age<26.1);
    if(isEka && dayIdx-lastEka>10){
      lastEka=dayIdx;
      out.push({date:new Date(d), days:1, name:'Ekadashi', kind:'Tithi', line:'A day for lightness and remembrance. A gentle sit and a simple offering fit Ekadashi.', tech:'hongsau', lesson:'lineage-6-karma', approx:true});
    }
  }
  out.sort((a,b)=>a.date-b.date);
  return out;
}
function sacredToday(){
  const now = new Date(); now.setHours(0,0,0,0);
  const evs = sacredEventsForYear(now.getFullYear()).concat(sacredEventsForYear(now.getFullYear()+1));
  for(const e of evs){
    const end = new Date(e.date); end.setDate(end.getDate()+(e.days||1)-1);
    if(now>=e.date && now<=end) return {ev:e, when:'today'};
    if(e.date>now) return {ev:e, when:'next', inDays:Math.round((e.date-now)/864e5)};
  }
  return null;
}
function renderSacredStrip(){
  const host = $('#sacred-strip'); if(!host) return;
  const s = sacredToday(); host.innerHTML='';
  if(!s) return;
  const b = document.createElement('button'); b.className='sacred-strip';
  const when = s.when==='today' ? 'Today' : (s.inDays===1 ? 'Tomorrow' : 'In '+s.inDays+' days');
  b.innerHTML = `${icon('calendar')}<span><strong>${esc(when)} · ${esc(s.ev.name)}</strong><span>${esc(s.ev.line)}</span></span>`;
  b.addEventListener('click',()=>{
    funnel('sacred_strip_tap');
    if(s.when==='today' && s.ev.tech && techById(s.ev.tech)) openDetail(s.ev.tech);
    else show('calendar');
  });
  host.appendChild(b);
}
function renderCalendar(){
  const host = $('#calendar-body'); if(!host) return;
  const now = new Date(); now.setHours(0,0,0,0);
  const evs = sacredEventsForYear(now.getFullYear()).concat(sacredEventsForYear(now.getFullYear()+1))
    .filter(e=>{ const end=new Date(e.date); end.setDate(end.getDate()+(e.days||1)-1); return end>=now; })
    .slice(0, 40);
  host.innerHTML = `<div class="card"><h2 class="card-title">Sacred Calendar</h2>
    <p>Ekadashi, full moons, Navaratri, Mahashivratri and guru days — each mapped to a practice. Lunar dates are computed from the moon's age and marked approximate; please confirm with your local panchanga.</p></div>`;
  for(const e of evs){
    const row = document.createElement('div'); row.className='cal-row';
    const mon = e.date.toLocaleDateString(undefined,{month:'short'});
    row.innerHTML = `<div class="cal-date"><b>${e.date.getDate()}</b><span>${esc(mon)} ${e.date.getFullYear()}</span></div>
      <div style="flex:1"><strong style="color:var(--brown)">${esc(e.name)}</strong> <span class="chip plain">${esc(e.kind)}${e.approx?' · approx':''}</span>
      <p style="font-size:13px;line-height:1.6;margin-top:4px">${esc(e.line)}</p>
      <div class="chain-row"></div></div>`;
    const actions = row.querySelector('.chain-row');
    if(e.tech && techById(e.tech)){
      const b=document.createElement('button'); b.className='btn-gold small'; b.textContent='Practise: '+techName(e.tech);
      b.addEventListener('click',()=>openDetail(e.tech)); actions.appendChild(b);
    }
    if(e.lesson){
      const kb=KB(); let lesson=null;
      if(kb) for(const st of kb.stages||[]) for(const l of st.lessons||[]) if(l.id===e.lesson) lesson=l;
      if(lesson){ const b=document.createElement('button'); b.className='btn-ghost small'; b.textContent='Read the lesson'; b.addEventListener('click',()=>openLesson(lesson, lessonIsPremium(lesson))); actions.appendChild(b); }
    }
    host.appendChild(row);
  }
}

/* ---------- Adaptive Sadhana Plan ---------- */
function onboardData(){ return store.get('onboard', null); }
function planForWeek(){
  const ob = onboardData() || {goal:'calm', minutes:10};
  let base = Math.max(3, Math.min(45, ob.minutes||10));
  if(isSenior()) base = Math.min(base, 10); // gentler defaults for 55+
  const started = store.get('plan-started-at', null);
  const weekIdx = started ? Math.floor((Date.now()-started)/(7*864e5)) : 0;
  const lengthened = Math.min(isSenior() ? 15 : 45, Math.round(base * Math.pow(1.1, Math.min(weekIdx,8))));
  const rotations = {
    calm:['hongsau','longdeep','meditation-basics','swaroopa-darshan','segmented','hongsau',null],
    energy:['eightstroke','satkriya','breathoffire','kirtankriya','eightstroke','segmented',null],
    devotion:['antarnaad','hongsau','kirtankriya','satkriya','antarnaad','hongsau',null],
    concentration:['hongsau','trataka','segmented','shambhavi','om-japa','chakra-anusandhana',null]
  };
  const rot = rotations[ob.goal] || rotations.calm;
  const last = store.get('last-practice-at', 0);
  const missedDays = last ? Math.floor((Date.now()-last)/864e5) : 0;
  const soften = missedDays>=2;
  const today = new Date(); today.setHours(0,0,0,0);
  const monday = new Date(today); monday.setDate(today.getDate() - ((today.getDay()+6)%7));
  const days = [];
  for(let i=0;i<7;i++){
    const d = new Date(monday); d.setDate(monday.getDate()+i);
    const isToday = d.getTime()===today.getTime();
    let mins = lengthened;
    if(isToday && soften) mins = Math.max(3, Math.round(lengthened*0.7));
    days.push({date:d, techId:rot[i], minutes:mins, isToday, soften:isToday&&soften, past:d<today});
  }
  return {days, base, lengthened, weekIdx, goal:ob.goal, soften, missedDays};
}
function todaysSitting(){
  const plan = planForWeek();
  const today = plan.days.find(d=>d.isToday) || plan.days[0];
  const s = sacredToday();
  const hour = new Date().getHours();
  if(s && s.when==='today' && s.ev.tech) return {techId:s.ev.tech, minutes:today.minutes, why:s.ev.name+' — '+s.ev.line, plan};
  if(today.techId) return {techId:today.techId, minutes:today.minutes, why: today.soften ? 'A softer sit today — missed days soften the plan, never punish it.' : 'From your weekly plan, built around your goal.', plan};
  return {techId:null, minutes:today.minutes, why:'Sunday rest: silence is the practice today.', plan};
}
function renderTodaySitting(){
  const host = $('#today-sitting'); if(!host) return;
  const t = todaysSitting();
  const name = t.techId ? techName(t.techId) : 'Sit in Silence';
  host.innerHTML = `<div class="today-card">
    <div class="eyebrow">TODAY'S SITTING</div>
    <h2>${esc(name)}</h2>
    <p>${esc(t.why)} ${t.minutes} minutes, guided gently. One sitting is enough.</p>
    <button class="btn-gold" id="today-begin">Begin today's sitting</button>
    <div class="today-alt">
      <button id="today-silence">Sit in Silence</button>
      <button id="today-plan">View weekly plan</button>
    </div>
  </div>`;
  host.querySelector('#today-begin').addEventListener('click',()=>{
    funnel('today_sitting_tap');
    if(t.techId) openDetail(t.techId); else openSilence();
  });
  host.querySelector('#today-silence').addEventListener('click',()=>openSilence());
  host.querySelector('#today-plan').addEventListener('click',()=>show('journey'));
}

/* ---------- Lapse win-back (3-day, max 1/week, invitation copy) ---------- */
function renderWinback(){
  const host = $('#winback-host'); if(!host) return;
  host.innerHTML='';
  const last = store.get('last-practice-at', 0);
  if(!last) return;
  const days = Math.floor((Date.now()-last)/864e5);
  if(days<3) return;
  const shown = store.get('winback-shown-at', 0);
  if(Date.now()-shown < 7*864e5) return;
  store.set('winback-shown-at', Date.now());
  funnel('winback_shown');
  const card = document.createElement('div'); card.className='banner-card';
  card.innerHTML = `<h3>The cushion is waiting</h3>
    <p>It has been ${days} days — no debt, no broken chain. One short sitting is enough to begin again. Would a gentle 3-minute Hong-Sau suit today?</p>
    <div class="banner-row"><button class="btn-gold" id="wb-begin">Sit for 3 minutes</button><button class="btn-ghost" id="wb-dismiss">Not today</button></div>`;
  host.appendChild(card);
  card.querySelector('#wb-begin').addEventListener('click',()=>{ funnel('winback_accepted'); openDetail('hongsau'); });
  card.querySelector('#wb-dismiss').addEventListener('click',()=>{ host.innerHTML=''; });
}

/* ---------- Sunday weekly introspection ---------- */
function renderSunday(){
  const host = $('#sunday-host'); if(!host) return;
  host.innerHTML='';
  if(new Date().getDay()!==0) return;
  const key = 'sunday-'+new Date().getFullYear()+'-'+dayOfYear(new Date());
  if(store.get('sunday-done','')===key) return;
  const card = document.createElement('div'); card.className='banner-card';
  card.innerHTML = `<h3>Sunday introspection</h3>
    <p id="sunday-summary">Looking back at your week with kindness…</p>
    <textarea id="sunday-text" class="reflect-text" rows="3" placeholder="What did this week teach you? What will you offer next week?"></textarea>
    <div class="banner-row"><button class="btn-gold" id="sunday-save">Save to diary</button><button class="btn-ghost" id="sunday-skip">Later</button></div>`;
  host.appendChild(card);
  weeklySummaryText().then(txt=>{ const el=card.querySelector('#sunday-summary'); if(el) el.textContent=txt; });
  card.querySelector('#sunday-save').addEventListener('click',()=>{
    const note = card.querySelector('#sunday-text').value.trim();
    if(!note){ card.querySelector('#sunday-text').focus(); return; }
    saveDiary({techName:'Sunday introspection', seconds:0, note});
    store.set('sunday-done', key); funnel('sunday_introspection');
    host.innerHTML='';
  });
  card.querySelector('#sunday-skip').addEventListener('click',()=>{ store.set('sunday-done', key); host.innerHTML=''; });
}
async function weeklySummaryText(){
  let rows=[]; try{ rows=await idbAll('history'); }catch(e){}
  const weekAgo = Date.now()-7*864e5;
  const wk = rows.filter(r=>(r.at||0)>=weekAgo);
  const mins = Math.round(wk.reduce((a,r)=>a+(r.seconds||0),0)/60);
  const diary = store.get('diary',[]).filter(e=>(e.at||0)>=weekAgo);
  if(!wk.length && !diary.length) return 'A quiet week. Whenever you are ready, the cushion is waiting — one sitting is enough to begin again.';
  const words = {};
  for(const e of diary) for(const w of String(e.note||'').toLowerCase().replace(/[^a-z\s]/g,'').split(/\s+/)) if(w.length>4) words[w]=(words[w]||0)+1;
  const top = Object.entries(words).sort((a,b)=>b[1]-a[1]).slice(0,3).map(x=>x[0]);
  return `This week: ${wk.length} sitting${wk.length===1?'':'s'}, ${mins} minutes, ${diary.length} diary note${diary.length===1?'':'s'}.` + (top.length? ` Words that returned: ${top.join(', ')}.` : '');
}
async function renderWeeklySummary(){
  const host = $('#weekly-summary'); if(!host) return;
  const txt = await weeklySummaryText();
  host.innerHTML = `<h3 style="font-family:var(--font-display);color:var(--brown);margin-top:14px">Your week, gently</h3><p style="font-size:13.5px;line-height:1.65">${esc(txt)}</p>`;
}

/* ---------- Reflection companion (local mirror questions) ---------- */
function mirrorQuestion(note, lesson){
  const n = String(note||'').toLowerCase();
  if(lesson && lesson.reflectPrompt) return 'A mirror question from this lesson: '+lesson.reflectPrompt;
  if(/tired|sleep|exhaust/.test(n)) return 'A mirror question: what would rest — real rest, without guilt — look like tonight?';
  if(/angry|anger|frustrat|annoy/.test(n)) return 'A mirror question: beneath the anger, what is asking to be protected or heard?';
  if(/calm|peace|quiet|still/.test(n)) return 'A mirror question: where in your day could this quiet visit next, uninvited?';
  if(/sad|grief|lonely|heavy/.test(n)) return 'A mirror question: who could sit beside this heaviness with you, even for five minutes?';
  if(/grateful|thank|bless/.test(n)) return 'A mirror question: to whom will you pass this gratitude on today?';
  if(/mind|wander|distract|focus/.test(n)) return 'A mirror question: when your mind wandered, what brought it back — and can you thank that moment instead of scolding it?';
  return 'A mirror question: what did this sitting leave with you that you want to carry into tomorrow?';
}

/* ---------- 40-Day Sankalpa Offering (offerings counted, never broken) ---------- */
function sankalpa(){ return store.get('sankalpa', null); }
function checkSankalpaOffering(){
  const s = sankalpa(); if(!s) return;
  const todayKey = new Date().getFullYear()+'-'+new Date().getMonth()+'-'+new Date().getDate();
  if(!s.offeredDays.includes(todayKey)){
    s.offeredDays.push(todayKey);
    store.set('sankalpa', s);
    funnel('sankalpa_offering');
  }
}

/* ---------- Completion chain: rest, tomorrow-arm, share ---------- */
function tomorrowArmCheck(){
  const arm = store.get('tomorrow-arm', null); if(!arm) return;
  const now = new Date();
  const target = new Date(arm.at);
  if(now < target) return;
  if(arm.fired) return;
  arm.fired = true; store.set('tomorrow-arm', arm);
  funnel('tomorrow_reminder_fired');
  chime();
  if('Notification' in window && Notification.permission==='granted'){
    try{ new Notification('Kriya Breathing', {body:'Your sitting is waiting — gently, when you are ready.'}); }catch(e){}
  }
  toastMode='presence';
  $('#presence-toast-title').textContent='Your sitting is waiting';
  $('#presence-toast-sub').textContent='You armed this reminder after yesterday\'s practice. One short sitting is enough.';
  $('#presence-pause-btn').textContent='Pause 30 seconds';
  $('#presence-toast').classList.remove('hidden');
}
setInterval(tomorrowArmCheck, 30000);
async function shareBlessing(opts){
  opts = opts||{};
  funnel('share_attempted');
  const status = $('#chain-share-status');
  try{
    const blob = await renderDarshanCard(opts);
    const file = new File([blob], 'kriya-blessing.png', {type:'image/png'});
    const text = opts.quote ? '“'+opts.quote+'” — Kriyaba · Kriya Breathing' : 'May the fruits of this practice bless all beings. Namaste. — Kriya Breathing';
    if(navigator.canShare && navigator.canShare({files:[file]})){
      await navigator.share({files:[file], text, title:'A blessing for you'});
      funnel('share_completed');
      if(status) status.textContent='Shared with love.';
      return;
    }
    if(navigator.share){
      await navigator.share({text, title:'A blessing for you'});
      downloadBlob(blob, 'kriya-blessing.png');
      if(status) status.textContent='Shared — the darshan card was also saved to your device.';
      return;
    }
    downloadBlob(blob, 'kriya-blessing.png');
    if(status) status.textContent='Darshan card saved — send it to someone you love.';
    funnel('share_completed');
  }catch(e){
    if(status) status.textContent='Sharing was not completed. The blessing remains yours to carry.';
  }
}
function downloadBlob(blob, name){
  const a=document.createElement('a');
  a.href=URL.createObjectURL(blob); a.download=name;
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(()=>URL.revokeObjectURL(a.href), 4000);
}
function renderDarshanCard(opts){
  return new Promise((resolve,reject)=>{
    const cv=document.createElement('canvas'); cv.width=1080; cv.height=1350;
    const ctx=cv.getContext('2d');
    const g=ctx.createLinearGradient(0,0,0,1350);
    g.addColorStop(0,'#2A2118'); g.addColorStop(0.6,'#171208'); g.addColorStop(1,'#0E0A05');
    ctx.fillStyle=g; ctx.fillRect(0,0,1080,1350);
    const rg=ctx.createRadialGradient(540,430,60,540,430,420);
    rg.addColorStop(0,'rgba(240,199,94,0.5)'); rg.addColorStop(1,'rgba(240,199,94,0)');
    ctx.fillStyle=rg; ctx.fillRect(0,0,1080,1350);
    const img=new Image();
    img.onload=()=>{
      ctx.save();
      ctx.beginPath(); ctx.arc(540,430,250,0,Math.PI*2); ctx.clip();
      ctx.drawImage(img,290,180,500,500);
      ctx.restore();
      ctx.beginPath(); ctx.arc(540,430,258,0,Math.PI*2);
      ctx.strokeStyle='#E6B439'; ctx.lineWidth=8; ctx.stroke();
      ctx.fillStyle='#F7E6C8'; ctx.textAlign='center';
      ctx.font='600 44px Georgia, serif';
      const quote = opts.quote || 'May the fruits of this practice bless all beings.';
      wrapCanvasText(ctx, '“'+quote+'”', 540, 800, 880, 58);
      ctx.font='600 34px Georgia, serif'; ctx.fillStyle='#E6B439';
      ctx.fillText('Namaste', 540, 1080);
      ctx.font='28px sans-serif'; ctx.fillStyle='rgba(247,230,200,0.75)';
      ctx.fillText(opts.stats || 'Kriya Breathing · sit with Babaji', 540, 1140);
      cv.toBlob(b=>b?resolve(b):reject(new Error('canvas')), 'image/png');
    };
    img.onerror=()=>reject(new Error('image'));
    img.src = ART.emblem;
  });
}
function wrapCanvasText(ctx, text, x, y, maxW, lh){
  const words=String(text).split(/\s+/); let line='', yy=y;
  for(const w of words){
    const test=line?line+' '+w:w;
    if(ctx.measureText(test).width>maxW && line){ ctx.fillText(line,x,yy); line=w; yy+=lh; }
    else line=test;
  }
  if(line) ctx.fillText(line,x,yy);
}

/* ---------- Welcome flow (v0.5.0): Google (optional) → name → age band →
   intention → Breathe. Shown when no 'kb-profile-v050' profile exists.
   Existing users (other kb- keys, no profile) see it once as a migration,
   prefilled from their stored Google name and legacy goal. Returning
   users with a profile skip it. Replaces the pre-v0.5.0 goal/sit-time/
   taster onboarding; the intention maps onto the weekly-plan goal so the
   adaptive plan keeps working. ---------- */
const WF = {active:false, step:0, name:'', ageBand:null, intention:null, googleSub:null, migration:false, edit:false};
function legacyIntentionFromGoal(goal){
  return {calm:'calm', energy:'daily', devotion:'deeper', concentration:'deeper'}[goal] || null;
}
function applyProfileToPlan(profile, resetStart){
  const goalByIntention = {calm:'calm', deeper:'concentration', learn:'calm', daily:'calm'};
  const minutesByIntention = {calm:10, deeper:15, learn:10, daily:10};
  const senior = profile && (profile.ageBand==='55-64' || profile.ageBand==='65+');
  const minutes = Math.min(minutesByIntention[profile && profile.intention] || 10, senior ? 10 : 45);
  store.set('onboard', {goal: goalByIntention[profile && profile.intention] || 'calm', minutes, at:Date.now()});
  if(resetStart || !store.get('plan-started-at', null)) store.set('plan-started-at', Date.now());
  store.set('onboarded', true);
}
function hasLegacyLocalData(){
  try{ return Object.keys(localStorage).some(k=>k.startsWith('kb-') && k!=='kb-profile-v050'); }catch(e){ return false; }
}
function openWelcomeFlow(opts){
  opts = opts || {};
  const existing = getProfile();
  const acct = accountProfile();
  const legacy = onboardData();
  WF.active = true;
  WF.edit = !!opts.edit;
  WF.step = 0;
  WF.migration = !existing && hasLegacyLocalData();
  WF.name = (existing && existing.name) || (acct && acct.name) || '';
  WF.ageBand = existing ? existing.ageBand : null;
  WF.intention = existing ? (existing.intention || null) : legacyIntentionFromGoal(legacy && legacy.goal);
  WF.googleSub = (existing && existing.googleSub) || (acct && acct.sub) || null;
  const oe = $('#onboard-emblem'); oe.src = ART.cave || ART.emblem; oe.classList.add('scene-wide'); oe.alt = 'Babaji in the Himalayan cave';
  renderWelcome();
  $('#onboard-overlay').classList.remove('hidden');
  funnel(WF.migration ? 'welcome_migration_started' : 'welcome_started');
}
async function maybeOnboard(){
  await restoreFromIDB(); // IDB mirror may hold the profile / legacy keys
  if(getProfile()){ paintProfileChip(); return; }
  openWelcomeFlow({});
}
function wfDots(){
  const idx = Math.min(WF.step, 4);
  return [0,1,2,3,4].map(i=>`<i class="${i===idx?'on':''}"></i>`).join('');
}
function renderWelcome(){
  const host = $('#onboard-body'); if(!host) return;
  host.classList.remove('kb-step-in'); void host.offsetWidth; if(!kbReduced()) host.classList.add('kb-step-in');
  const acct = accountProfile();
  if(WF.step===0){
    const signedIn = !!acct;
    host.innerHTML = `<div class="wf-step-label">Welcome</div>
      <h2>${WF.migration ? 'Welcome back' : 'Welcome to Kriya Breathing'}</h2>
      <p>${WF.migration
        ? 'A few gentle questions, so Kriyaba can greet you properly and order your practice around what brings you here. Your sittings, diary and settings stay exactly as they are.'
        : 'Ancient breath, guided gently. A few gentle questions first, so Kriyaba can greet you properly — then we sit.'}</p>
      <p style="margin-top:10px">Your practice is <strong>fully free either way</strong> — everything is free right now: every technique, Sit in Silence, Sit Together, Learn and your diary. Premium is not on sale yet. An account is optional and only gives Premium a restore identity later.</p>
      <div class="opt-row" style="justify-content:center;margin-top:12px" role="group" aria-label="Language / भाषा">
        <button class="opt-btn${getLang()==='en'?' sel':''}" id="wf-lang-en">English</button>
        <button class="opt-btn${getLang()==='hi'?' sel':''}" id="wf-lang-hi">हिन्दी</button>
      </div>
      <p class="wf-note" style="text-align:center">हिन्दी चुनें तो मार्गदर्शन की आवाज़ हिन्दी में होगी। · Choose हिन्दी for Hindi voice guidance.</p>
      ${signedIn
        ? `<p style="margin-top:14px">Signed in as <strong>${esc(acct.name)}</strong> · ${esc(acct.email)}</p>
           <button class="btn-gold" id="wf-next">Continue</button>`
        : `<div class="wf-google-host" id="wf-google"></div>
           <button class="btn-gold" id="wf-next">Continue without account</button>`}
      <button class="btn-ghost" id="wf-breathe-first">Breathe first — tell Kriyaba later</button>
      <div class="onboard-dots">${wfDots()}</div>`;
    if(!signedIn) mountGoogleButton(host.querySelector('#wf-google'));
    host.querySelector('#wf-lang-en').addEventListener('click',()=>{ setLang('en'); renderWelcome(); });
    host.querySelector('#wf-lang-hi').addEventListener('click',()=>{ setLang('hi'); renderWelcome(); });
    host.querySelector('#wf-breathe-first').addEventListener('click',()=>{
      funnel('welcome_breathe_first');
      if(!WF.ageBand) WF.ageBand = 'unspecified';
      finishWelcome();
    });
    host.querySelector('#wf-next').addEventListener('click',()=>{ WF.step=1; renderWelcome(); });
  } else if(WF.step===1){
    host.innerHTML = `<div class="wf-step-label">Your name</div>
      <h2>What shall Kriyaba call you?</h2>
      <p>The name you like to be greeted by. It stays on this device.</p>
      <input type="text" id="wf-name" class="wf-name-input" maxlength="40" autocomplete="given-name" placeholder="Your name" value="${esc(WF.name||'')}" aria-label="What shall Kriyaba call you?">
      <p class="wf-hint" id="wf-name-hint"></p>
      <div class="onboard-dots">${wfDots()}</div>
      <button class="btn-gold" id="wf-next">Continue</button>
      <button class="btn-ghost" id="wf-prefer-not">Prefer not to say</button>
      <button class="btn-ghost" id="wf-back">Back</button>`;
    const input = host.querySelector('#wf-name');
    setTimeout(()=>{ try{ input.focus(); }catch(e){} }, 60);
    host.querySelector('#wf-next').addEventListener('click',()=>{
      const v = input.value.trim().slice(0,40);
      if(!v){ host.querySelector('#wf-name-hint').textContent = 'Add a name, or choose “Prefer not to say”.'; input.focus(); return; }
      WF.name = v; WF.step=2; renderWelcome();
    });
    host.querySelector('#wf-prefer-not').addEventListener('click',()=>{ WF.name=''; WF.step=2; renderWelcome(); });
    host.querySelector('#wf-back').addEventListener('click',()=>{ WF.name = input.value.trim().slice(0,40); WF.step=0; renderWelcome(); });
  } else if(WF.step===2){
    host.innerHTML = `<div class="wf-step-label">Your age</div>
      <h2>Your age</h2>
      <p>We ask for a range, never your birth date. It helps us choose gentler defaults (55+) and keep accounts safe. It stays on this device. Skipping is fine — age stays “prefer not to say”, gentler defaults simply won't apply, and you can set it later in your profile. If you are under 18, please choose “Under 18” so account and Premium stay off until a parent or guardian consents (DPDP).</p>
      <div class="wf-age-grid">
        ${AGE_BANDS.map(b=>`<button class="onboard-opt${WF.ageBand===b.v?' sel':''}${b.v==='unspecified'?' wide':''}" data-age="${b.v}">${b.t}</button>`).join('')}
      </div>
      <div class="onboard-dots">${wfDots()}</div>
      <button class="btn-ghost" id="wf-age-skip">Skip — prefer not to say</button>
      <button class="btn-ghost" id="wf-back">Back</button>`;
    host.querySelector('#wf-age-skip').addEventListener('click',()=>{ WF.ageBand='unspecified'; WF.step=3; renderWelcome(); });
    host.querySelectorAll('[data-age]').forEach(b=>b.addEventListener('click',()=>{
      WF.ageBand = b.dataset.age;
      if(WF.ageBand==='under18'){
        if(accountProfile()) signOutAccount(); // signed in before age was known — an account needs guardian consent (DPDP)
        WF.googleSub = null;
        WF.step = 25; // guardian notice
      } else WF.step = 3;
      renderWelcome();
    }));
    host.querySelector('#wf-back').addEventListener('click',()=>{ WF.step=1; renderWelcome(); });
  } else if(WF.step===25){
    host.innerHTML = `<div class="wf-step-label">Your age</div>
      <h2>A note for younger seekers</h2>
      <div class="wf-guardian"><p>${esc(GUARDIAN_COPY)}</p></div>
      <p style="margin-top:12px">Sit, breathe, learn Stage 1, keep a diary — all of it is yours, free, with no account. When a parent or guardian can consent, Premium and an account can be switched on in your profile.</p>
      <div class="onboard-dots">${wfDots()}</div>
      <button class="btn-gold" id="wf-free">Continue to free practice</button>
      <button class="btn-ghost" id="wf-back">Back</button>`;
    host.querySelector('#wf-free').addEventListener('click',()=>{ WF.intention = WF.intention || null; WF.step=4; renderWelcome(); });
    host.querySelector('#wf-back').addEventListener('click',()=>{ WF.step=2; renderWelcome(); });
  } else if(WF.step===3){
    host.innerHTML = `<div class="wf-step-label">Your intention</div>
      <h2>What brings you to Kriya?</h2>
      <p>Your Breathe practices will be ordered around this. Change it any time in your profile.</p>
      <div class="onboard-opts">
        ${INTENTIONS.map(i=>`<button class="onboard-opt${WF.intention===i.v?' sel':''}" data-intention="${i.v}">${i.t} — ${i.d}</button>`).join('')}
      </div>
      <div class="onboard-dots">${wfDots()}</div>
      <button class="btn-ghost" id="wf-skip">Skip for now</button>
      <button class="btn-ghost" id="wf-back">Back</button>`;
    host.querySelectorAll('[data-intention]').forEach(b=>b.addEventListener('click',()=>{ WF.intention=b.dataset.intention; WF.step=4; renderWelcome(); }));
    host.querySelector('#wf-skip').addEventListener('click',()=>{ WF.intention=null; WF.step=4; renderWelcome(); });
    host.querySelector('#wf-back').addEventListener('click',()=>{ WF.step=2; renderWelcome(); });
  } else {
    const fn = firstNameOf(WF.name);
    const line = WF.ageBand==='under18'
      ? 'Your free practice is ready — no account, nothing to pay. Breathe gently, and stop any practice if you feel dizzy or unwell.'
      : ({calm:'Stillness and the cooling-sensation breaths will come first in Breathe.',
          deeper:'Hong-Sau and the deepening practices will come first in Breathe.',
          learn:'Foundations will come first in Breathe, and the Learn path is ready when you are.',
          daily:'Short daily sits will come first in Breathe — one sitting is enough.'}[WF.intention]
        || 'Today’s sitting is ready in Breathe. One sitting is enough.');
    host.innerHTML = `<div class="wf-step-label">Ready</div>
      <div class="wf-finish-name">Welcome${fn ? ', ' + esc(fn) : ''}</div>
      <p>${esc(line)}</p>
      <p style="margin-top:8px">Breathe is your practice, Learn is the path, Connect is where we sit together.</p>
      <div class="onboard-dots">${wfDots()}</div>
      <button class="btn-gold" id="wf-begin">Begin in Breathe</button>
      <button class="btn-ghost" id="wf-back">Back</button>`;
    host.querySelector('#wf-begin').addEventListener('click', finishWelcome);
    host.querySelector('#wf-back').addEventListener('click',()=>{ WF.step = WF.ageBand==='under18' ? 25 : 3; renderWelcome(); });
  }
}
function finishWelcome(){
  const profile = {name: (WF.name||'').trim().slice(0,40), ageBand: WF.ageBand || 'unspecified', intention: WF.intention || null};
  if(profile.ageBand!=='under18' && WF.googleSub) profile.googleSub = WF.googleSub;
  saveProfile(profile);
  applyProfileToPlan(profile, !WF.migration && !WF.edit);
  funnel(WF.migration ? 'welcome_migration_completed' : 'welcome_completed');
  WF.active = false;
  $('#onboard-overlay').classList.add('hidden');
  renderHome();
  paintProfileChip();
  if(pendingDeepGo){
    const t = techById(pendingDeepGo); pendingDeepGo = null;
    if(t){
      currentOpts = defaultOptsFor(t);
      if(t.cautionGate && !store.get('caution-'+t.id, false)){ openDetail(t.id); return; }
      startSession(t, {...currentOpts});
      return;
    }
  }
  if(currentView==='home' || !currentView) show('home', {enter:'fade'}); // welcome -> home ceremony fade; a deep-linked view underneath is kept
}

/* ---------- Paywall (annual-first, honest pre-launch) ---------- */
function renderPaywall(reason){
  const host = $('#paywall-body'); if(!host) return;
  if(isUnder18()){
    host.innerHTML = `
    <div class="pay-hero">
      <div class="eyebrow" style="color:var(--gold-1)">KRIYA BREATHING PREMIUM</div>
      <h2>Premium waits for a guardian’s consent</h2>
      <p>Your daily sitting stays free — always.</p>
    </div>
    <div class="card">
      <h2 class="card-title">A note for younger seekers</h2>
      <p>${esc(GUARDIAN_COPY)}</p>
      <p style="margin-top:8px">Nothing here needs payment: your sitting, the free techniques, Sit in Silence, Sit Together, Learn Stage 1 and your diary are fully yours.</p>
    </div>
    <button class="btn-gold" id="paywall-continue">Continue to free practice</button>
    <p class="stop-line">Initiation-only techniques are never sold. Premium or not, they remain info-only — learned from a teacher.</p>`;
    host.querySelector('#paywall-continue').addEventListener('click',()=>{
      store.set('premium-web-continue', true);
      funnel('paywall_continue_free_under18');
      const cb = paywallReturn; paywallReturn=null;
      if(cb) cb(); else show('home');
    });
    return;
  }
  host.innerHTML = `
    <div class="pay-hero">
      <div class="eyebrow" style="color:var(--gold-1)">KRIYA BREATHING</div>
      <h2>Everything is free right now</h2>
      <p>Premium is not on sale yet. While the Android app is prepared for Google Play, every practice, lesson and talk here is open, with nothing to pay and no trial countdown.</p>
    </div>
    <div class="card">
      <h2 class="card-title">What stays free, forever</h2>
      <p>Your daily sitting, the core techniques, Sit in Silence, Sit Together, Learn Stage 1 and your diary. Premium, when it opens, will charge for depth, never for dignity.</p>
    </div>
    <button class="btn-gold" id="paywall-continue">Continue to free practice</button>
    <p class="stop-line">Initiation-only techniques are never sold. Premium or not, they remain info-only, learned from a teacher.</p>`;
  host.querySelector('#paywall-continue').addEventListener('click',()=>{
    store.set('premium-web-continue', true);
    funnel('paywall_continue_free');
    const cb = paywallReturn; paywallReturn=null;
    if(cb) cb(); else show('home');
  });
}
$('#paywall-back').addEventListener('click',()=>{ paywallReturn=null; show(paywallFrom==='paywall' ? 'home' : paywallFrom); });

/* ---------- Your Journey: stats, plan, Sankalpa, settings ---------- */
async function renderJourneyView(){
  const host = $('#journey-body'); if(!host) return;
  let rows=[]; try{ rows=await idbAll('history'); }catch(e){}
  const mins = Math.round(rows.reduce((a,r)=>a+(r.seconds||0),0)/60);
  const weekAgo = Date.now()-7*864e5;
  const wkMins = Math.round(rows.filter(r=>(r.at||0)>=weekAgo).reduce((a,r)=>a+(r.seconds||0),0)/60);
  const diary = store.get('diary',[]);
  const plan = planForWeek();
  const sk = sankalpa();
  const funnelData = store.get('funnel', {});
  const funnelRows = Object.entries(funnelData).filter(([k])=>!k.startsWith('_')).sort((a,b)=>b[1]-a[1]);
  const dayNames=['Mon','Tue','Wed','Thu','Fri','Sat','Sun'];
  host.innerHTML = `
    <div class="card"><h2 class="card-title">Your journey</h2>
      <p>Everything here lives only on this device. An account is optional and never required — no tracking servers, your practice is yours.</p>
      <div class="stat-grid">
        <div class="stat-box"><b>${rows.length}</b><span>Sittings</span></div>
        <div class="stat-box"><b>${mins}</b><span>Minutes</span></div>
        <div class="stat-box"><b>${(wkMins/7).toFixed(1)}</b><span>Min/day · 7-day avg</span></div>
        <div class="stat-box"><b>${diary.length}</b><span>Diary notes</span></div>
      </div>
    </div>
    <div class="card profile-form" id="profile-card"><h2 class="card-title">Profile</h2>
      <p>How Kriyaba greets you, and how your practice is ordered. This stays only on this device — your age is a range, never a birth date.</p>
      ${(()=>{ const p = getProfile(); return p ? `
      <label for="profile-name">What shall Kriyaba call you?</label>
      <input type="text" id="profile-name" maxlength="40" autocomplete="given-name" value="${esc(p.name||'')}" placeholder="Your name (optional)">
      <label for="profile-age">Your age</label>
      <select id="profile-age">${AGE_BANDS.map(b=>`<option value="${b.v}"${b.v===p.ageBand?' selected':''}>${b.t}</option>`).join('')}</select>
      <label for="profile-intention">What brings you to Kriya?</label>
      <select id="profile-intention"><option value=""${!p.intention?' selected':''}>Not set</option>${INTENTIONS.map(i=>`<option value="${i.v}"${i.v===p.intention?' selected':''}>${i.t}</option>`).join('')}</select>
      <button class="btn-gold" id="profile-save" style="margin-top:16px">Save profile</button>
      <p class="presence-status" id="profile-status"></p>
      ${isUnder18() ? `<div class="wf-guardian"><p>${esc(GUARDIAN_COPY)}</p></div>` : ''}`
      : `<p style="margin-top:8px">No profile yet — a few gentle questions so Kriyaba can greet you properly.</p>
      <button class="btn-gold" id="profile-setup" style="margin-top:12px">Set up your profile</button>`; })()}
    </div>
    <div class="card"><h2 class="card-title">Your weekly plan</h2>
      <p>Built from your goal (${esc(plan.goal)}) and sit time. Week ${plan.weekIdx+1}: sittings lengthen gently to ${plan.lengthened} minutes. ${plan.soften? 'Missed days have softened today\'s sit — begin again kindly.':''} Guidance fades as your sittings accumulate; change it per practice any time.</p>
      <div class="plan-grid">${plan.days.map((d,i)=>`<div class="plan-day${d.isToday?' today':''}${d.past?' done':''}"><b>${dayNames[i]}</b>${d.techId? esc(techName(d.techId).split(' ')[0]) : 'Silence'}<br>${d.minutes} min</div>`).join('')}</div>
      <button class="btn-gold" id="journey-today" style="margin-top:14px">Begin today's sitting</button>
    </div>
    <div class="card"><h2 class="card-title">40-Day Sankalpa Offering</h2>
      ${sk ? `<p>“${esc(sk.intention)}”</p><div class="sankalpa-bar"><div class="sankalpa-fill" style="width:${Math.min(100, sk.offeredDays.length/40*100)}%"></div></div>
      <p><strong>${sk.offeredDays.length} of 40 offerings given.</strong> Offerings are counted, never broken — a missed day takes nothing away.</p>
      <button class="btn-ghost" id="sk-end">Complete / release this Sankalpa</button>`
      : `<p>Forty days of offering your sitting to an intention — counted as offerings given, never as a chain that can break.</p>
      <div class="notify-row"><input type="text" id="sk-intention" placeholder="My intention…" aria-label="Sankalpa intention"><button class="btn-gold small" id="sk-begin" style="flex:0 0 auto">Begin</button></div>`}
    </div>
    <div class="card"><h2 class="card-title">Account <span style="font-weight:500;font-size:12px">(optional)</span></h2>
      ${(()=>{ if(isUnder18()) return `<div class="wf-guardian"><p>${esc(GUARDIAN_COPY)}</p></div>
      <p style="margin-top:10px">Google sign-in and Premium stay off until a parent or guardian consents. Your free practice needs no account.</p>`;
      const p = accountProfile(); return p ? `
      <p>Signed in as <strong>${esc(p.name)}</strong> · ${esc(p.email)}</p>
      <p>This Google account is your Premium restore identity. Your diary is never uploaded — it stays on this device.</p>
      <div class="chain-row"><button class="btn-gold small" id="acct-signout">Sign out</button></div>`
      : `<p>Your full practice works without an account — sitting, the free techniques, your diary and Learn Stage 1 are never gated behind sign-in. Signing in only gives Premium a cross-device restore identity.</p>
      ${GOOGLE_WEB_CLIENT_ID ? '<div id="g-signin-btn" style="display:flex;justify-content:center;margin-top:10px"></div>'
        : '<p class="presence-status">Google sign-in activates once it is configured for this app.</p>'}`; })()}
      <div class="chain-row" style="margin-top:12px"><button class="btn-ghost small" id="acct-delete">Delete account &amp; all my data</button></div>
      <p class="stop-line" style="text-align:left">Deleting erases your account and all local data on this device. Premium subscriptions are managed by Google Play — cancel there if needed.</p>
    </div>
    <div class="card"><h2 class="card-title">Settings</h2>
      <div class="chain-row"><button class="btn-ghost small" id="set-theme">${icon(isDarkNow()?'sun':'moon')} Theme: ${isDarkNow()?'Dark':'Light'}</button>
      <button class="btn-ghost small" id="set-lang">Language: ${getLang()==='hi'?'हिन्दी':'English'}</button></div>
      <div class="chain-row"><button class="btn-ghost small" id="set-onboard">Redo welcome questions</button>
      </div>
      <p class="stop-line" style="text-align:left"><a href="privacy.html">Privacy</a> · Diary and stats never leave this device.</p>
    </div>
    <div class="card"><h2 class="card-title">Your local counters</h2>
      <p>Counted only on this device, so you can see your own path — never sent anywhere.</p>
      ${funnelRows.length? funnelRows.map(([k,v])=>`<div class="funnel-row"><span>${esc(k.replace(/_/g,' '))}</span><strong>${v}</strong></div>`).join('') : '<p class="empty-note">Your counters will appear as you practise.</p>'}
    </div>`;
  host.querySelector('#journey-today').addEventListener('click',()=>{ const t=todaysSitting(); if(t.techId) openDetail(t.techId); else openSilence(); });
  const skBegin = host.querySelector('#sk-begin');
  if(skBegin) skBegin.addEventListener('click',()=>{
    const intention = host.querySelector('#sk-intention').value.trim() || 'For the blessing of all beings';
    store.set('sankalpa', {intention, startedAt:Date.now(), offeredDays:[]});
    funnel('sankalpa_started');
    renderJourneyView();
  });
  const skEnd = host.querySelector('#sk-end');
  if(skEnd) skEnd.addEventListener('click',()=>{ store.set('sankalpa', null); renderJourneyView(); });
  host.querySelector('#set-theme').addEventListener('click',()=>{
    store.set('theme', isDarkNow()?'light':'dark'); applyTheme(); renderJourneyView();
  });
  host.querySelector('#set-lang').addEventListener('click',()=>setLang(getLang()==='hi'?'en':'hi'));
  host.querySelector('#set-onboard').addEventListener('click',()=>openWelcomeFlow({edit:true}));
  const setPremium = host.querySelector('#set-premium');
  if(setPremium) setPremium.addEventListener('click',()=>openPaywall('journey', null));
  const profileSave = host.querySelector('#profile-save');
  if(profileSave) profileSave.addEventListener('click',()=>{
    const name = host.querySelector('#profile-name').value.trim().slice(0,40);
    const ageBand = host.querySelector('#profile-age').value;
    const intention = host.querySelector('#profile-intention').value || null;
    const prev = getProfile() || {};
    const next = {name, ageBand, intention};
    const acct = accountProfile();
    if(ageBand==='under18'){
      if(acct) signOutAccount(); // account needs guardian consent (DPDP)
    } else if(prev.googleSub || acct){
      next.googleSub = (acct && acct.sub) || prev.googleSub;
    }
    saveProfile(next);
    applyProfileToPlan(next, false);
    funnel('profile_edited');
    renderHome(); paintProfileChip(); renderJourneyView();
    setTimeout(()=>{ const st = $('#profile-status'); if(st) st.textContent = ageBand==='under18' ? 'Saved. Google sign-in and Premium are off — a parent or guardian’s consent is needed for those (DPDP).' : 'Saved on this device.'; }, 60);
  });
  const profileSetup = host.querySelector('#profile-setup');
  if(profileSetup) profileSetup.addEventListener('click',()=>openWelcomeFlow({edit:true}));
  const gBtn = host.querySelector('#g-signin-btn'); if(gBtn) mountGoogleButton(gBtn);
  const soBtn = host.querySelector('#acct-signout'); if(soBtn) soBtn.addEventListener('click', signOutAccount);
  const delBtn = host.querySelector('#acct-delete');
  if(delBtn) delBtn.addEventListener('click', ()=>{
    if(confirm('Delete your account and ALL local data on this device? Profile, diary, history, routines and settings will be erased. This cannot be undone. Premium subscriptions are managed by Google Play and are not cancelled by this.')) deleteAccountAndData();
  });
}


/* ---------- Talk with Kriyaba (v0.8.1 web parity) ----------
   Same backend + contract as Android (POST /api/chat/stream, SSE
   sentences spoken as they arrive), same gates: consent before any
   network, under-18 blocked from AI chat, honesty label always,
   report flow, offline answers labelled excerpts — never live
   Kriyaba. NOTE (2026-12-21): the live backend sends no CORS
   headers (OPTIONS preflight -> 405, no Access-Control-Allow-
   Origin), so browser fetch is blocked until the backend adds
   CORS for this origin; until then every question honestly falls
   back to labelled offline excerpts, and live chat starts working
   with no web change once CORS lands. CSP connect-src already
   allows the backend origin. */
const KRIYABA_BASE = 'https://cotax.tail0f1e05.ts.net/kriyaba';
const kriyabaState = {
  hindi: null, greeted: false, busy: false, library: false,
  abort: null, messages: [],
  sessionId: (window.crypto && crypto.randomUUID) ? crypto.randomUUID() : 'web-' + Array.from({length:4},()=>Math.random().toString(36).slice(2,10)).join('-'),
  sessionToken: null,
  // Production-32 client circuit breaker: 3 consecutive network
  // failures -> 60 s of honest library answers, no fetch tax.
  failures: 0, breakerUntil: 0
};
function kriyabaHindi(){ return kriyabaState.hindi === null ? getLang()==='hi' : kriyabaState.hindi; }
function kriyabaGreeting(){
  const name = (profileName()||'').trim().split(/\s+/)[0].replace(/[^A-Za-z\u0900-\u097F'-]/g,'').slice(0,24);
  const hour = new Date().getHours();
  if(kriyabaHindi()){
    const sal = hour>=4&&hour<=11 ? 'सुप्रभात' : hour>=17&&hour<=21 ? 'शुभ संध्या' : 'नमस्ते';
    return `${sal}, ${name||'प्रिय साधक'}। मैं क्रियाबा हूँ। आज आपकी श्वास कैसी है — कुछ बेचैन, या थोड़ी शांत?`;
  }
  const sal = hour>=4&&hour<=11 ? 'Good morning' : hour>=17&&hour<=21 ? 'Good evening' : 'Namaste';
  return `${sal}, ${name||'dear one'}. I am Kriyaba. How is your breath today — a little restless, or a little quiet?`;
}
function kriyabaChips(){
  const hindi = kriyabaHindi();
  let techName = '';
  try{ const t = todaysSitting(); if(t && t.techId) techName = techNameOf(t.techId); }catch(e){}
  const banned = /kriya pranayama|talabya|navi kriya|maha mudra|initiation|diksha/i;
  if(banned.test(techName)) techName = '';
  let stage = '', lesson = '';
  const kb = KB();
  if(kb && Array.isArray(kb.stages) && kb.stages.length){
    stage = kb.stages[0].title || '';
    lesson = (kb.stages[0].lessons && kb.stages[0].lessons[0] && kb.stages[0].lessons[0].title) || '';
    if(banned.test(stage)) stage = '';
    if(banned.test(lesson)) lesson = '';
  }
  if(hindi) return [
    techName ? `आज की साधना में ${techName} को सहजता से कैसे करूँ?` : 'आज की साधना सहजता से कैसे आरंभ करूँ?',
    lesson ? `मैं ${stage} में “${lesson}” पर हूँ — मुझे क्या ध्यान देना चाहिए?` : 'मेरे अभ्यास को गहरा करने के लिए अगला छोटा कदम क्या है?',
    'बैठने से पहले मेरी श्वास बेचैन लगती है — उसे कैसे शांत करूँ?'
  ];
  return [
    techName ? `How do I practise ${techName} gently in today's sitting?` : "How do I begin today's sitting gently?",
    lesson ? `I am on “${lesson}” in ${stage} — what should I notice?` : 'What is one small next step to deepen my practice?',
    'My breath feels restless before sitting — how do I settle it?'
  ];
}
function techNameOf(id){ const t = techById(id); return t ? t.name : ''; }
function kriyabaDetectHindi(text){
  const dev = (String(text).match(/[\u0900-\u097F]/g)||[]).length;
  const lat = (String(text).match(/[A-Za-z]/g)||[]).length;
  if(dev>0 && dev>=lat) return true;
  if(lat>0) return false;
  return kriyabaHindi();
}
function kriyabaSpeakSentence(text){
  if(!('speechSynthesis' in window)) return;
  const u = new SpeechSynthesisUtterance(text);
  u.lang = /[\u0900-\u097F]/.test(text) ? 'hi-IN' : 'en-IN';
  u.rate = 0.95;
  try{ speechSynthesis.speak(u); }catch(e){}
}
function kriyabaOfflineExcerpts(q){
  const data = window.KB_ASK || [];
  const query = String(q||'').toLowerCase().trim();
  const initiationTerms = ['kriya pranayama','aum technique','mahamudra','maha mudra','navi kriya','khechari','initiation technique','higher kriya'];
  const proceduralTerms = ['how','step','steps','sequence','procedure','teach me','exact'];
  if(initiationTerms.some(t=>query.includes(t)) && proceduralTerms.some(t=>query.includes(t))){
    return [{ title:'Learned from a teacher', excerpt:'This is learned from a teacher, in person — the lineage does not publish its steps, and this app will not invent them.', cite:'' }];
  }
  const words = query.replace(/[^a-z0-9\s-]/g,'').split(/\s+/).filter(w=>w.length>2);
  const scored = data.map(e=>{
    let score=0;
    const hay = (e.title+' '+(e.keywords||[]).join(' ')+' '+e.excerpt).toLowerCase();
    for(const w of words){ if(e.title.toLowerCase().includes(w)) score+=3; if((e.keywords||[]).some(k=>k.includes(w))) score+=2; if(hay.includes(w)) score+=1; }
    return {e, score};
  }).filter(x=>x.score>0).sort((a,b)=>b.score-a.score).slice(0,2);
  if(!scored.length) return [{ title:'No coverage in the bundled excerpts', excerpt:'The Knowledge Base excerpts on this device do not cover that yet. We would rather say so honestly than invent an answer.', cite:'' }];
  return scored.map(x=>x.e);
}
function renderKriyaba(){
  const host = $('#kriyaba-body'); if(!host) return;
  const hindi = kriyabaHindi();
  const profile = getProfile();
  const under18 = !!(profile && profile.ageBand==='under18');
  const consent = !!store.get('kriyaba-consent', false);
  const open = (consent || kriyabaState.library) && !under18 || kriyabaState.library;
  const honesty = hindi
    ? 'क्रियाबा — महावतार बाबाजी की शिक्षाओं से प्रेरित एक AI साथी। उनकी भावना में मार्गदर्शन, स्वयं बाबाजी के शब्द नहीं।'
    : "Kriyaba — an AI companion inspired by Mahavatar Babaji's teachings. Guidance in his spirit, not the words of Babaji himself.";
  let html = `<div style="text-align:center;margin:6px 0 10px">
      <img src="${ART.closeup||ART.emblem}" alt="Babaji close-up" class="talk-portrait">
      <p style="font-size:12px;opacity:.75;margin-top:8px">${esc(honesty)}</p>
      <div class="opt-row" style="justify-content:center;margin-top:8px">
        <button class="opt-btn small${!hindi?' sel':''}" id="kb-lang-en">English</button>
        <button class="opt-btn small${hindi?' sel':''}" id="kb-lang-hi">हिन्दी</button>
      </div>
    </div>`;
  if(under18 && !kriyabaState.library){
    html += `<div class="card"><h2 class="card-title">${hindi?'अभिभावक की सहमति आवश्यक है':"A guardian's consent is needed"}</h2>
      <p>${hindi?'क्रियाबा से बातचीत में आपके प्रश्न हमारे सर्वर पर जाते हैं, इसलिए 18 वर्ष से कम आयु के साधकों के लिए पहले माता-पिता या अभिभावक की सहमति आवश्यक है। नीचे की लाइब्रेरी हमारी पुस्तकों से उत्तर दे सकती है।':'Talk with Kriyaba sends your questions to our server, so for practitioners under 18 it needs a parent or guardian\'s consent first. The library below can still answer from our books.'}</p>
      <button class="btn-gold" id="kb-library" style="margin-top:12px">${hindi?'लाइब्रेरी के उत्तर देखें':'Browse library answers'}</button></div>`;
  } else if(!consent && !kriyabaState.library){
    html += `<div class="card"><h2 class="card-title">${hindi?'क्रियाबा से बात करें':'Talk with Kriyaba'}</h2>
      <p>${hindi?'क्रियाबा महावतार बाबाजी की शिक्षाओं से प्रेरित एक AI साथी हैं — स्वयं बाबाजी नहीं। आपके प्रश्न उत्तर रचने के लिए हमारे सर्वर पर और आगे तीसरे पक्ष के AI प्रदाताओं को भेजे जाते हैं। सर्वर बातचीत को दो घंटे तक स्मृति में रखता है, फिर वह मिट जाती है। क्रियाबा कभी दीक्षा-विशेष तकनीकें नहीं सिखाते और कभी चिकित्सा या वित्तीय सलाह नहीं देते।':'Kriyaba is an AI companion inspired by Mahavatar Babaji\'s teachings — not Babaji himself, and not a channel. Your questions are sent to our server and onward to third-party AI providers to compose a reply, grounded in our Kriya library. The server keeps the conversation in memory for up to two hours, then it is gone. Kriyaba never teaches initiation-only techniques and never gives medical or financial advice.'}</p>
      <button class="btn-gold" id="kb-consent" style="margin-top:12px">${hindi?'आरंभ करें':'Begin'}</button>
      <button class="btn-ghost" id="kb-library" style="margin-top:12px">${hindi?'अभी नहीं — लाइब्रेरी':'Not now — library answers'}</button></div>`;
  }
  if(open){
    if(kriyabaState.library) html += `<div class="card"><p>${hindi?'लाइब्रेरी मोड — उत्तर हमारी पुस्तकों से, इसी डिवाइस पर। कुछ बाहर नहीं जाता।':'Library mode — answers come from our books, on this device. Nothing leaves your device.'}</p></div>`;
    if(!kriyabaState.messages.length){
      html += `<div class="card" style="text-align:center"><h2 class="card-title">${esc(kriyabaGreeting())}</h2>
        <div class="opt-row" style="justify-content:center;margin-top:10px">${kriyabaChips().map((c,i)=>`<button class="opt-btn small" data-kb-chip="${i}">${esc(c)}</button>`).join('')}</div></div>`;
    }
    html += `<div id="kb-transcript">${kriyabaState.messages.map((m,i)=>{
      if(m.role==='user') return `<div class="card" style="margin-left:12%"><p>${esc(m.text)}</p></div>`;
      if(m.role==='offline') return `<div class="ask-result"><span class="lock-badge">${hindi?'ऑफ़लाइन अंश — लाइव क्रियाबा नहीं':'Offline excerpt — not live Kriyaba'}</span>${m.excerpts.map(e=>`<h3>${esc(e.title)}</h3><p style="font-size:14px;line-height:1.7">${esc(e.excerpt)}</p>${e.cite?`<p class="cite">Source: ${esc(e.cite)}</p>`:''}`).join('')}</div>`;
      const fresh = m._fresh; m._fresh = false;
      return `<div class="card${fresh?' kb-sentence-in':''}" style="margin-right:8%"><p>${esc(m.text)}</p>
        ${m.partial?`<p style="font-size:13px;opacity:.8">${hindi?'उत्तर बीच में रुक गया।':'The reply stopped partway.'} <button class="btn-ghost small" data-kb-continue="1">${hindi?'आगे बढ़िए':'Continue'}</button></p>`:''}
        <div class="chain-row"><button class="btn-ghost small" data-kb-listen="${i}">${hindi?'सुनें':'Listen'}</button>
        <button class="btn-ghost small" data-kb-report="${i}">${hindi?'रिपोर्ट करें':'Report'}</button></div></div>`;
    }).join('')}</div>
    <p id="kb-status" style="text-align:center;font-size:13px;opacity:.8;min-height:20px"></p>
    <div class="opt-row" style="justify-content:center;align-items:center;margin:8px 0">
      <button class="btn-gold" id="kb-mic" style="border-radius:999px;width:72px;height:72px" aria-label="${hindi?'बोलने के लिए दबाएँ':'Tap to speak'}">${icon('mic')}</button>
      <button class="btn-ghost" id="kb-stop">${hindi?'रोकें':'Stop'}</button>
    </div>
    <p style="text-align:center;font-size:12px;opacity:.75">${hindi?'बोलने के लिए दबाएँ · असीमित प्रश्न':'Tap to speak · Unlimited questions'}</p>
    <div style="display:flex;gap:8px;margin-top:10px">
      <input type="text" id="kb-input" class="lib-search" style="flex:1" placeholder="${hindi?'क्रियाबा से पूछिए…':'Ask Kriyaba…'}" aria-label="Ask Kriyaba">
      <button class="btn-gold" id="kb-ask">${hindi?'पूछें':'Ask'}</button>
    </div>`;
  }
  host.innerHTML = html;
  const setKbLang = h => { stopChunks(); kriyabaState.hindi = h; kriyabaState.greeted = kriyabaState.messages.length>0; renderKriyaba(); kriyabaMaybeGreet(); };
  const en = host.querySelector('#kb-lang-en'); if(en) en.addEventListener('click', ()=>setKbLang(false));
  const hi = host.querySelector('#kb-lang-hi'); if(hi) hi.addEventListener('click', ()=>setKbLang(true));
  const consentBtn = host.querySelector('#kb-consent');
  if(consentBtn) consentBtn.addEventListener('click', ()=>{ store.set('kriyaba-consent', true); kriyabaState.library=false; renderKriyaba(); kriyabaMaybeGreet(); });
  const libBtn = host.querySelector('#kb-library');
  if(libBtn) libBtn.addEventListener('click', ()=>{ kriyabaState.library=true; renderKriyaba(); kriyabaMaybeGreet(); });
  host.querySelectorAll('[data-kb-chip]').forEach(b=>b.addEventListener('click', ()=>kriyabaAsk(kriyabaChips()[Number(b.dataset.kbChip)])));
  host.querySelectorAll('[data-kb-listen]').forEach(b=>b.addEventListener('click', ()=>speakChunks(kriyabaState.messages[Number(b.dataset.kbListen)].text)));
  host.querySelectorAll('[data-kb-report]').forEach(b=>b.addEventListener('click', ()=>kriyabaReport(kriyabaState.messages[Number(b.dataset.kbReport)].text)));
  host.querySelectorAll('[data-kb-continue]').forEach(b=>b.addEventListener('click', ()=>kriyabaAsk(kriyabaHindi()?'कृपया वहीं से आगे बढ़िए जहाँ आप रुके थे।':'Please continue from where you stopped.')));
  const askBtn = host.querySelector('#kb-ask');
  if(askBtn) askBtn.addEventListener('click', ()=>{ const v = host.querySelector('#kb-input').value; kriyabaAsk(v); });
  const input = host.querySelector('#kb-input');
  if(input) input.addEventListener('keydown', e=>{ if(e.key==='Enter') kriyabaAsk(input.value); });
  const stopBtn = host.querySelector('#kb-stop');
  if(stopBtn) stopBtn.addEventListener('click', kriyabaStop);
  const micBtn = host.querySelector('#kb-mic');
  if(micBtn) micBtn.addEventListener('click', kriyabaListen);
  kriyabaMaybeGreet();
}
function kriyabaMaybeGreet(){
  const consent = !!store.get('kriyaba-consent', false);
  if(!(consent || kriyabaState.library) || kriyabaState.messages.length || kriyabaState.greeted) return;
  kriyabaState.greeted = true;
  kriyabaSpeakSentence(kriyabaGreeting());
}
function kriyabaStop(){
  if(kriyabaState.abort){ try{ kriyabaState.abort.abort(); }catch(e){} kriyabaState.abort = null; }
  kriyabaState.busy = false;
  stopChunks();
  const st = $('#kb-status'); if(st) st.textContent = '';
}
function kriyabaListen(){
  const Rec = window.SpeechRecognition || window.webkitSpeechRecognition;
  const st = $('#kb-status');
  if(!Rec){ if(st) st.textContent = kriyabaHindi() ? 'इस डिवाइस पर आवाज़ इनपुट उपलब्ध नहीं है — अपना प्रश्न लिखें।' : 'Voice input is not available on this device — type your question below.'; return; }
  kriyabaStop(); // barge-in
  const rec = new Rec();
  rec.lang = kriyabaHindi() ? 'hi-IN' : 'en-IN';
  rec.interimResults = true;
  if(st) st.textContent = kriyabaHindi() ? 'सुन रहे हैं… अब बोलें' : 'Listening… speak now';
  rec.onresult = e=>{
    let text = '';
    for(const r of e.results) text += r[0].transcript;
    if(st) st.textContent = text;
    if(e.results[e.results.length-1].isFinal && text.trim()) kriyabaAsk(text.trim());
  };
  rec.onerror = ()=>{ if(st) st.textContent = kriyabaHindi() ? 'स्पष्ट सुनाई नहीं दिया — कृपया पुनः प्रयास करें।' : 'I could not hear that clearly — please try again.'; };
  try{ rec.start(); }catch(e){}
}
async function kriyabaReport(replyText){
  const st = $('#kb-status');
  try{
    const res = await fetch(KRIYABA_BASE + '/api/report', {
      method:'POST',
      headers:{'Content-Type':'application/json', 'Idempotency-Key': kbIdempotencyKey()},
      signal: (window.AbortSignal && AbortSignal.timeout) ? AbortSignal.timeout(10000) : undefined,
      body: JSON.stringify({ reply_text: String(replyText).slice(0,4000), reason:'Other', note:'', session_id: kriyabaState.sessionId, ...(kriyabaState.sessionToken ? {session_token: kriyabaState.sessionToken} : {}) })
    });
    if(!res.ok) throw new Error('report ' + res.status);
    if(st) st.textContent = kriyabaHindi() ? 'धन्यवाद — आपकी रिपोर्ट भेज दी गई।' : 'Thank you — your report was sent.';
  }catch(e){
    if(st) st.innerHTML = (kriyabaHindi() ? 'रिपोर्ट नहीं भेजी जा सकी। ' : 'The report could not be sent just now. ') +
      '<a href="mailto:krishnaformanu@gmail.com?subject=' + encodeURIComponent('Kriyaba reply report') + '">' + (kriyabaHindi()?'ईमेल करें':'Email instead') + '</a>';
  }
}
function kbTalkThinking(){ const el = $('#kb-status'); if(el && kriyabaState.busy) el.classList.add('kb-thinking'); }
async function kriyabaAsk(raw){
  const q = String(raw||'').trim();
  if(!q) return;
  kriyabaState.hindi = kriyabaDetectHindi(q);
  kriyabaStop();
  kriyabaState.messages.push({ role:'user', text:q });
  const profile = getProfile();
  const under18 = !!(profile && profile.ageBand==='under18');
  const consent = !!store.get('kriyaba-consent', false);
  if(kriyabaState.library || !consent || under18 || Date.now() < kriyabaState.breakerUntil){
    kriyabaState.messages.push({ role:'offline', excerpts: kriyabaOfflineExcerpts(q) });
    renderKriyaba();
    return;
  }
  kriyabaState.busy = true;
  renderKriyaba();
  const st = () => $('#kb-status');
  if(st()) st().textContent = kriyabaHindi() ? 'क्रियाबा सुन रहे हैं…' : 'Kriyaba is listening…';
  kbTalkThinking();
  const slowTimer = setTimeout(()=>{ if(kriyabaState.busy && st()) st().textContent = kriyabaHindi() ? 'क्रियाबा थोड़ा समय ले रहे हैं… आप रोक सकते हैं।' : 'Kriyaba is taking a little longer… you can stop, or interrupt.'; }, 12000);
  const reply = { role:'ai', text:'', partial:false };
  let sentences = 0, done = false;
  try{
    const ctrl = new AbortController();
    kriyabaState.abort = ctrl;
    // Stall guard: abort if no chunk arrives for 45 s (server
    // deadline is 45 s); reset on every chunk below. A user stop
    // also aborts via kriyabaStop — same honest partial handling.
    let stallTimer = setTimeout(()=>{ try{ ctrl.abort(); }catch(e){} }, 45000);
    kriyabaState.stallTimer = stallTimer;
    const res = await fetch(KRIYABA_BASE + '/api/chat/stream', {
      method:'POST',
      headers:{'Content-Type':'application/json', 'Idempotency-Key': kbIdempotencyKey()},
      body: JSON.stringify({ session_id: kriyabaState.sessionId, message: q, ...(kriyabaState.sessionToken ? {session_token: kriyabaState.sessionToken} : {}) }),
      signal: ctrl.signal
    });
    if(!res.ok || !res.body) throw new Error('chat ' + res.status);
    const reader = res.body.getReader();
    const decoder = new TextDecoder();
    let buf = '', event = 'message';
    for(;;){
      const { value, done: streamDone } = await reader.read();
      clearTimeout(kriyabaState.stallTimer);
      kriyabaState.stallTimer = setTimeout(()=>{ try{ ctrl.abort(); }catch(e){} }, 45000);
      if(streamDone) break;
      buf += decoder.decode(value, { stream:true });
      let idx;
      while((idx = buf.indexOf('\n')) >= 0){
        const line = buf.slice(0, idx).trim();
        buf = buf.slice(idx + 1);
        if(line.startsWith('event:')) event = line.slice(6).trim();
        else if(line.startsWith('data:')){
          try{
            const data = JSON.parse(line.slice(5).trim());
            if(event==='sentence' && data.text){
              sentences++;
              reply.text = reply.text ? reply.text + ' ' + data.text : data.text;
              reply._fresh = true; // v0.9.1: sentence reveal on this card only
              if(sentences===1) kriyabaState.messages.push(reply);
              renderKriyaba();
              kbTalkThinking();
              kriyabaSpeakSentence(data.text);
            } else if(event==='done'){ done = true; if(data.session_token) kriyabaState.sessionToken = data.session_token; }
          }catch(e){}
        }
      }
    }
    if(!sentences) throw new Error('empty stream');
    kriyabaState.failures = 0;
    reply.partial = !done;
  }catch(e){
    clearTimeout(kriyabaState.stallTimer);
    if(e && e.name==='AbortError' && sentences>0){ reply.partial = true; }
    else if(e && e.name==='AbortError' && !kriyabaState.busy){ /* user stopped */ }
    else if(sentences>0){ reply.partial = true; }
    else {
      // Offline / CORS-blocked / server resting: honest excerpt.
      if(++kriyabaState.failures >= 3){ kriyabaState.breakerUntil = Date.now() + 60000; kriyabaState.failures = 0; }
      kriyabaState.messages.push({ role:'offline', excerpts: kriyabaOfflineExcerpts(q) });
    }
  }finally{
    clearTimeout(slowTimer);
    clearTimeout(kriyabaState.stallTimer);
    kriyabaState.busy = false;
    kriyabaState.abort = null;
    renderKriyaba();
  }
}

/* ---------- Ask the KB (local search over bundled excerpts) ---------- */
function renderAsk(){
  const chips = $('#ask-chips'); if(!chips) return;
  if(!chips.children.length){
    for(const q of ['What is Kriya?','Hong-Sau','Chakras','Householder practice','Kriya Pranayama','Breath of Fire safety']){
      const b=document.createElement('button'); b.className='opt-btn small'; b.textContent=q;
      b.addEventListener('click',()=>{ $('#ask-input').value=q; runAsk(q); });
      chips.appendChild(b);
    }
    $('#ask-input').addEventListener('input', kbDebounce(e=>runAsk(e.target.value), 200));
    runAsk('');
  }
}
function runAsk(q){
  const host = $('#ask-results'); if(!host) return;
  const data = window.KB_ASK || [];
  const query = String(q||'').toLowerCase().trim();
  if(!query){
    host.innerHTML = `<div class="card"><p class="empty-note">Ask about a technique, a concept, or the lineage.<br>Answers come only from the bundled excerpts, with citations.</p></div>`;
    return;
  }
  funnel('ask_search');
  const initiationTerms = ['kriya pranayama','aum technique','om technique','mahamudra','maha mudra','navi kriya','nabhi kriya','jyoti mudra','yoni mudra','thokar','tribhangamurari','khechari','initiation technique','initiated kriya','higher kriya','second kriya','third kriya','fourth kriya'];
  const proceduralTerms = ['how','step','steps','count','counts','sequence','procedure','instructions','teach me','do it','perform','practice it','practise it','breath count','how many','exact','technique for'];
  if(initiationTerms.some(t=>query.includes(t)) && proceduralTerms.some(t=>query.includes(t))){
    host.innerHTML = `<div class="ask-result closed-door"><span class="lock-badge">${icon('lock')} Taught by a teacher</span>
      <h3>Learned from a teacher</h3>
      <p style="font-size:14px;line-height:1.7">This is learned from a teacher, in person — the lineage does not publish its steps, and this app will not invent them. The info entries in Practice explain what it is and how it is properly learned.</p>
      <div class="chain-row"></div></div>`;
    const actions = host.querySelector('.chain-row');
    for(const info of INFO){
      const b=document.createElement('button'); b.className='btn-ghost small'; b.textContent='About: '+info.name;
      b.addEventListener('click',()=>openInfo(info.id)); actions.appendChild(b);
    }
    return;
  }
  const words = query.replace(/[^a-z0-9\s-]/g,'').split(/\s+/).filter(w=>w.length>2);
  const scored = data.map(e=>{
    let score=0;
    // Haystack cached on the excerpt object: was rebuilt (lowercase
    // of full text) for every excerpt on every keystroke.
    const hay = e._hay || (e._hay = (e.title+' '+e.keywords.join(' ')+' '+e.excerpt).toLowerCase());
    for(const w of words){ if(e.title.toLowerCase().includes(w)) score+=3; if(e.keywords.some(k=>k.includes(w))) score+=2; if(hay.includes(w)) score+=1; }
    if(hay.includes(query)) score+=4;
    return {e, score};
  }).filter(x=>x.score>0).sort((a,b)=>b.score-a.score).slice(0,5);
  if(!scored.length){
    host.innerHTML = `<div class="card"><h2 class="card-title">No coverage in the bundled excerpts</h2>
      <p>The Knowledge Base excerpts on this device do not cover “${esc(q)}” yet. We would rather say so honestly than invent an answer. Try a technique name, or browse Learn.</p>
      <button class="btn-gold" id="ask-to-learn" style="margin-top:12px">Browse Learn</button></div>`;
    host.querySelector('#ask-to-learn').addEventListener('click',()=>show('learn'));
    return;
  }
  host.innerHTML='';
  for(const {e} of scored){
    const card=document.createElement('div'); card.className='ask-result'+(e.tag==='initiation'?' closed-door':'');
    if(e.tag==='initiation'){
      card.innerHTML = `<span class="lock-badge">${icon('lock')} Taught by a teacher</span>
        <h3>${esc(e.title)}</h3><p style="font-size:14px;line-height:1.7">${esc(e.excerpt)}</p>
        <p class="cite">Source: ${esc(e.cite)}</p>
        <p style="font-size:13px;margin-top:8px">This door is closed in the app by the tradition's own rule — premium or not. Learn it from a teacher through the SRF/YSS Lessons or Ananda's Kriya preparation.</p>
        <div class="chain-row"></div>`;
    } else {
      card.innerHTML = `<h3>${esc(e.title)}</h3><p style="font-size:14px;line-height:1.7">${esc(e.excerpt)}</p>
        <p class="cite">Source: ${esc(e.cite)}</p><div class="chain-row"></div>`;
    }
    const actions = card.querySelector('.chain-row');
    if(e.tech && techById(e.tech)){
      const b=document.createElement('button'); b.className='btn-gold small'; b.textContent='Practise: '+techName(e.tech);
      b.addEventListener('click',()=>openDetail(e.tech)); actions.appendChild(b);
    }
    if(e.info){
      const b=document.createElement('button'); b.className='btn-ghost small'; b.textContent='About: '+techName(e.info);
      b.addEventListener('click',()=>openInfo(e.info)); actions.appendChild(b);
    }
    if(e.lesson){
      const kb=KB(); let lesson=null;
      if(kb) for(const st of kb.stages||[]) for(const l of st.lessons||[]) if(l.id===e.lesson) lesson=l;
      if(lesson){ const b=document.createElement('button'); b.className='btn-ghost small'; b.textContent='Read the lesson'; b.addEventListener('click',()=>openLesson(lesson, lessonIsPremium(lesson))); actions.appendChild(b); }
    }
    host.appendChild(card);
  }
}

/* ---------- Diary tools: export / delete (local-only) ---------- */
function diaryExport(){
  const entries = store.get('diary', []);
  const st = $('#diary-tools-status');
  if(!entries.length){ if(st) st.textContent='Your diary is empty — nothing to export yet.'; return; }
  const text = entries.map(e=>{
    const d=new Date(e.at||Date.now());
    return d.toLocaleString()+' · '+(e.techName||'Practice')+(e.seconds?' · '+Math.max(1,Math.round(e.seconds/60))+' min':'')+'\n'+(e.note||'')+'\n';
  }).join('\n---\n\n');
  downloadBlob(new Blob(['Kriya Breathing — Diary export\nExported '+new Date().toLocaleString()+'\n\n'+text], {type:'text/plain'}), 'kriya-diary.txt');
  funnel('diary_exported');
  if(st) st.textContent='Diary exported as a text file.';
}
function diaryDelete(){
  const st = $('#diary-tools-status');
  if(!store.get('diary-delete-arm', false)){
    store.set('diary-delete-arm', true);
    if(st) st.textContent='Tap Delete again to permanently remove every diary entry from this device.';
    setTimeout(()=>store.set('diary-delete-arm', false), 6000);
    return;
  }
  store.set('diary-delete-arm', false);
  store.set('diary', []);
  funnel('diary_deleted');
  renderDiary();
  const st2 = $('#diary-tools-status');
  if(st2) st2.textContent='Diary deleted from this device.';
}

/* ---------- Bottom nav + toggles + completion chain wiring ---------- */
document.querySelectorAll('#bottom-nav button').forEach(b=>b.addEventListener('click',()=>{
  stopSession(false); stopSilence(false); cancelRoutine(); cancelGathering(); stopChunks();
  show(b.dataset.bnav);
}));
document.querySelectorAll('[data-profile-chip]').forEach(chip=>chip.addEventListener('click', openProfileSettings));
$('#theme-toggle').addEventListener('click',()=>{
  if(!kbReduced()){ document.documentElement.classList.add('theme-anim');
    setTimeout(()=>document.documentElement.classList.remove('theme-anim'), 360); }
  store.set('theme', isDarkNow()?'light':'dark'); applyTheme();
});
$('#lang-toggle').addEventListener('click',()=>setLang(getLang()==='hi'?'en':'hi'));
$('#foot-journey').addEventListener('click',()=>show('journey'));
$('#foot-premium').addEventListener('click',()=>openPaywall('footer', null));
$('#chain-rest').addEventListener('click',()=>{
  $('#complete-overlay').classList.add('hidden');
  startSilence(1, false);
});
$('#chain-arm').addEventListener('click',()=>{
  const v = $('#chain-time').value || '06:30';
  const [h,m] = v.split(':').map(Number);
  const at = new Date(); at.setDate(at.getDate()+1); at.setHours(h||6, m||30, 0, 0);
  store.set('tomorrow-arm', {at:at.getTime(), fired:false});
  funnel('tomorrow_armed');
  const st = $('#chain-arm-status');
  const done = ()=>{ if(st) st.textContent='Armed for tomorrow at '+v+'. Best effort: keep the app installed and notifications allowed.'; };
  if('Notification' in window && Notification.permission==='default'){
    Notification.requestPermission().then(done).catch(done);
  } else done();
});
$('#chain-share').addEventListener('click',()=>{
  const kb=KB(); let quote=null;
  if(kb && kb.quotes && kb.quotes.length){
    const qi=dayOfYear(new Date())%kb.quotes.length;
    quote = (getLang()==='hi' && kb.quotesHi && kb.quotesHi[qi]) ? kb.quotesHi[qi] : kb.quotes[qi].text;
  }
  shareBlessing({quote, stats: pendingReflect? pendingReflect.techName+' · '+Math.max(1,Math.round((pendingReflect.seconds||0)/60))+' minutes' : null});
});
$('#diary-export').addEventListener('click', diaryExport);
$('#diary-delete').addEventListener('click', diaryDelete);

/* Manifest shortcut deep links: ?go=hongsau | silence | together */
function handleShortcut(){
  try{
    const go = new URLSearchParams(location.search).get('go');
    if(!go) return;
    if(go==='hongsau') openDetail('hongsau');
    else if(go==='silence') openSilence();
    else if(go==='together') show('together');
  }catch(e){}
}


/* ---------------- v0.9.1 motion init ----------------
   Ripple + chip pop are delegated and cheap (one span, removed on
   animationend); skipped under reduced motion, in session (calm) and on
   the initiation-only info view. Parallax is rAF-throttled, passive,
   home-only. Infinite animations pause while the tab is hidden. */
document.addEventListener('pointerdown', e=>{
  if(kbReduced()) return;
  const host = e.target.closest && e.target.closest('.btn-gold,.btn-ghost,.opt-btn,.onboard-opt,.home-card-row,.tech-row,.sacred-strip,.pill-toggle,.profile-chip');
  if(!host || host.disabled || host.closest('#view-session,#view-info')) return;
  const r = host.getBoundingClientRect(); if(!r.width) return;
  host.classList.add('kb-ripple-host');
  const rip = document.createElement('span'); rip.className = 'kb-ripple';
  const d = Math.max(r.width, r.height) * 2.2;
  rip.style.width = rip.style.height = d + 'px';
  rip.style.left = (e.clientX - r.left) + 'px'; rip.style.top = (e.clientY - r.top) + 'px';
  rip.addEventListener('animationend', ()=>rip.remove());
  host.appendChild(rip);
  setTimeout(()=>rip.remove(), 450);
}, {passive:true});
document.addEventListener('click', e=>{
  if(kbReduced()) return;
  const chip = e.target.closest && e.target.closest('.opt-btn,.onboard-opt');
  if(!chip || chip.closest('#view-info')) return;
  chip.classList.remove('kb-pop'); void chip.offsetWidth; chip.classList.add('kb-pop');
  chip.addEventListener('animationend', ()=>chip.classList.remove('kb-pop'), {once:true});
});
(function kbParallax(){
  const wrap = document.querySelector('.medallion-wrap'); if(!wrap) return;
  let ticking = false;
  const paint = ()=>{
    ticking = false;
    if(kbReduced() || currentView!=='home'){ wrap.style.transform = ''; return; }
    const y = Math.min(window.scrollY || 0, 340);
    wrap.style.transform = y ? 'translate3d(0,' + (y*0.10).toFixed(1) + 'px,0)' : '';
  };
  window.addEventListener('scroll', ()=>{ if(!ticking){ ticking = true; requestAnimationFrame(paint); } }, {passive:true});
})();
document.addEventListener('visibilitychange', ()=>{
  document.documentElement.classList.toggle('kb-hidden', document.hidden);
});
if(window.matchMedia){
  const mq = matchMedia('(prefers-reduced-motion: reduce)');
  const onMq = e=>{ kbReducedMedia = !!e.matches; kbPaintReduced(); };
  if(mq.addEventListener) mq.addEventListener('change', onMq);
}
kbPaintReduced();
requestAnimationFrame(()=>{ kbBooted = true; const nav = $('#bottom-nav'); if(nav) nav.classList.add('kb-nav-ready'); });

/* ---------------- Init ---------------- */
FX.init();
paintSoundToggle(); paintVoiceToggle();
applyTheme(); paintLangToggle();
renderHome();
paintProfileChip();
restoreFromIDB().then(()=>{ renderHome(); paintProfileChip(); if(/^#\/(go|practice)\//.test(location.hash)) routeFromHash(); });
handleShortcut();
tomorrowArmCheck();
routeFromHash(); // section routes + legacy hashes + #/practice/<id> + #/go/<id> (deferred while welcome is pending)
setTimeout(maybeOnboard, 600);
