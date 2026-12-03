/* ============================================================
   Kriya Breathing — app logic
   Content & timings: ~/workspace/breathflow-build/KRIYA-RESEARCH.md
   ============================================================ */
'use strict';
const $ = s => document.querySelector(s);
const fmt = s => { s = Math.max(0, Math.ceil(s)); return Math.floor(s/60) + ':' + String(s%60).padStart(2,'0'); };
const store = {
  get(k, d){ try{ const v = localStorage.getItem('kb-'+k); return v===null? d : JSON.parse(v); }catch(e){ return d; } },
  set(k, v){ try{ localStorage.setItem('kb-'+k, JSON.stringify(v)); }catch(e){} }
};

/* ---------------- Technique data ---------------- */
const TECHNIQUES = [
 { id:'sitali', name:'Sitali Pranayama', section:'kundalini', icon:'❄', difficulty:'Beginner',
   tag:'The cooling breath', meta:'26 breaths',
   purpose:'Tradition says this cooling breath calms heat and anger, and settles the mind. Practised slowly, sipping the air through a curled tongue.',
   pattern:'Curl your tongue into a tube and sip the air in (about 4 seconds). Close your mouth and breathe out through the nose (about 4 seconds). Counted in breaths, not minutes.',
   caution:'Keep the inhale gentle — never force a deep gasp through the curl. Avoid in very cold weather or with a irritated throat. Stop if dizzy.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'breaths', label:'Breaths', def:26, choices:[{v:26,t:'26 breaths'},{v:52,t:'52 breaths'},{v:108,t:'108 · deep practice'}]},
     {key:'form', label:'Form', def:'sitali', choices:[{v:'sitali',t:'Sitali · curled tongue'},{v:'sitkari',t:'Sitkari · through teeth'}]}
   ]},
 { id:'segmented', name:'Segmented Breath', section:'kundalini', icon:'▤', difficulty:'Beginner',
   tag:'Measured breath, in equal strokes', meta:'3 min · 4:4',
   purpose:'Segmented breaths divide each breath into equal parts with a tiny pause between. The KRI manual links the 4:4 rhythm with clarity and alertness (traditional claim).',
   pattern:'Breathe in through the nose in 4 equal strokes, then out in 4 equal strokes — a gentle staircase, never gasping. Ratios change the character: 8:8 to calm, 4 in : 8 out to let go.',
   caution:'Keep the strokes soft. The pause between strokes is a slight suspension, not a held breath. Stop if dizzy.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'ratio', label:'Ratio', def:'4:4', choices:[{v:'4:4',t:'4 : 4 · Clarity'},{v:'8:8',t:'8 : 8 · Calm'},{v:'4:8',t:'4 in : 8 out · Let go'}]},
     {key:'minutes', label:'Session length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'eightstroke', name:'8 Stroke Breath', section:'kundalini', icon:'♜', difficulty:'Beginner',
   tag:'Energy and stress release', meta:'3 min',
   purpose:'Taught for energy and stress release — the counting itself is said to force full breath awareness. Watch the gold fill you up with each stroke, and drain away as you exhale.',
   pattern:'Sit tall. Breathe in through the nose in 8 equal strokes, filling the lungs step by step. Breathe out in one deep, powerful stroke. Start with 3–7 minutes; the traditional practice is 11.',
   caution:'Ease off or stop if you feel dizzy. Keep the strokes comfortable, never forced. The short hold in the finish can be skipped if you are pregnant or have high blood pressure.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'minutes', label:'Session length', def:3, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:7,t:'7 min'},{v:11,t:'11 min · traditional'}]}
   ]},
 { id:'antarnaad', name:'Antar Naad', section:'kundalini', icon:'☽', difficulty:'Beginner',
   tag:'Mantra meditation · the full-moon practice', meta:'11 min',
   purpose:'“Antar Naad” means inner sound. A mantra-and-mudra meditation — honestly, no breath counting here: your breath stays natural while your hands journey from navel to brow. The academy that teaches it never skips it on a full moon.',
   pattern:'Palms together at the navel. On SA RE SA SA the hands rise slowly; on SA RANG they open like a lotus at the brow. On HAR RE HAR HAR the fingers turn down and the hands float back to the navel. 11 minutes for beginners, up to 31.',
   caution:'No breath cautions — the breath is natural. Rest your hands in your lap for a cycle whenever your shoulders tire.',
   art:'moon', heroPos:'center 30%',
   options:[
     {key:'minutes', label:'Session length', def:11, choices:[{v:11,t:'11 min'},{v:31,t:'31 min · traditional'}]},
     {key:'voice', label:'Mantra', def:'aloud', choices:[{v:'aloud',t:'Chant aloud'},{v:'whisper',t:'Whisper'},{v:'silent',t:'Silent · mental'}]}
   ]},
 { id:'satkriya', name:'Sat Kriya', section:'kundalini', icon:'☀', difficulty:'Beginner–Intermediate',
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
 { id:'oneminute', name:'One-Minute Breath', section:'kundalini', icon:'◎', difficulty:'Intermediate–Advanced',
   tag:'One breath per minute, built step by step', meta:'Level 2 · 5 min',
   purpose:'The advanced Kundalini benchmark: one complete breath lasting a whole minute. Tradition claims profound calm and meditative depth. It is a goal to grow toward — the levels build you there gently.',
   pattern:'Breathe in, hold, and breathe out for equal counts of time — 5-5-5 at Level 1, growing to the full 20-20-20 at Level 4. The app suggests levelling up only after a week of comfortable practice.',
   caution:'Breath retention is involved: the hold must always feel soft — never strain, and release the hold early if you need to. Not for pregnancy or uncontrolled high blood pressure. Stop if dizzy.',
   art:'neutral', heroPos:'center 20%',
   options:[
     {key:'level', label:'Level', def:10, choices:[{v:5,t:'Level 1 · 5-5-5'},{v:10,t:'Level 2 · 10-10-10'},{v:15,t:'Level 3 · 15-15-15'},{v:20,t:'Level 4 · 20-20-20'}]},
     {key:'minutes', label:'Session length', def:5, choices:[{v:3,t:'3 min'},{v:5,t:'5 min'},{v:11,t:'11 min'}]}
   ]},
 { id:'breathoffire', name:'Breath of Fire', section:'kundalini', icon:'♨', difficulty:'Intermediate',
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
 { id:'hongsau', name:'Hong-Sau', section:'yogananda', icon:'〜', difficulty:'Beginner',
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
 { id:'aum', name:'Aum Technique', section:'yogananda', icon:'ॐ', art:'detail',
   what:'The third technique of the Yogananda path, practised after Energization Exercises and Hong-Sau are established: listening for the inner Aum sound — described publicly as heard first in the right ear, then in both ears, then throughout the body.',
   why:'Ananda — the most open publisher in this lineage — explicitly declines to publish the method, saying it is best learned from a qualified instructor in person. If the lineage’s own teachers won’t print the steps, this app won’t invent them.',
   learn:'Through the SRF/YSS Lessons path, or Ananda’s Kriya preparation courses, where the technique is given personally when a student is ready.' },
 { id:'kriyapranayama', name:'Kriya Pranayama', section:'yogananda', icon:'❖', art:'neutral',
   what:'The central technique of the path — an advanced Raja Yoga pranayama said to revolve the life current up and down around the spine. It was transmitted from Babaji to Lahiri Mahasaya, to Sri Yukteswar, to Paramahansa Yogananda.',
   why:'It is initiation-only by the tradition’s explicit, published rule: SRF gives Kriya to Lessons students who apply after a preliminary period of study and practice. Yogananda himself wrote that these techniques cannot be given in a book for the general public, “for they are sacred.” Leaked manuals exist online; they are deliberately not used here.',
   learn:'Study the SRF/YSS Lessons (about eight months), practise the preliminary techniques, then apply to receive Kriya initiation.' },
 { id:'mahamudra', name:'Mahamudra', section:'yogananda', icon:'♆', art:'detail',
   what:'A posture-and-bandha practice taught inside the path — students learn the Aum Technique and Maha Mudra after discipleship, before Kriya initiation.',
   why:'It is a lineage-gated teaching, and third-party descriptions mix hatha-style versions that vary by school — there is no single public, authoritative pattern this app could honestly guide.',
   learn:'Within SRF or Ananda Kriya preparation, directly from a teacher.' },
 { id:'navikriya', name:'Navi Kriya', section:'yogananda', icon:'✿', art:'neutral',
   what:'A navel-centre practice of the Kriya path involving repeated Om chanting focused at the navel and then at the Manipura region — with the breath deliberately left natural and uncontrolled, never synchronised with the chanting.',
   why:'It is a pillar of initiation practice, and even the published repetition counts conflict between sources. Guiding it would mean teaching an initiation technique from contested secondary numbers.',
   learn:'Through the Kriya initiation path — SRF/YSS Lessons or Ananda’s Kriya preparation.' },
 { id:'jyotimudra', name:'Jyoti Mudra', section:'yogananda', icon:'✧', art:'detail',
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
      row.innerHTML = `<span class="tech-medal">${t.icon}</span>
        <span class="tech-main"><span class="tech-name">${t.name}</span><br><span class="tech-tag">${t.tag}</span></span>
        <span class="tech-meta">${t.difficulty}<br>${t.meta}</span>`;
      row.addEventListener('click',()=>openDetail(t.id));
      host.appendChild(row);
    }
    if(sec.key==='yogananda'){
      for(const t of INFO){
        const row = document.createElement('button'); row.className='tech-row';
        row.innerHTML = `<span class="tech-medal info">${t.icon}</span>
          <span class="tech-main"><span class="tech-name">${t.name}</span><br><span class="tech-tag">About this technique</span></span>
          <span class="tech-meta"><span class="lock">🔒 Learn from<br>a teacher</span></span>`;
        row.addEventListener('click',()=>openInfo(t.id));
        host.appendChild(row);
      }
    }
  }
  // Full-moon banner (approx lunar age from a known new moon, 6 Jan 2000)
  const age = ((Date.now() - Date.UTC(2000,0,6,18,14)) / 864e5) % 29.53059;
  if (age > 13.7 && age < 15.9) $('#moon-banner').classList.remove('hidden');
}
$('#moon-banner').addEventListener('click',()=>openDetail('antarnaad'));

/* ---------------- Detail ---------------- */
let currentTech = null, currentOpts = {};
function openDetail(id){
  const t = TECHNIQUES.find(x=>x.id===id); currentTech = t;
  currentOpts = {}; t.options.forEach(o=>currentOpts[o.key]=o.def);
  $('#detail-name').textContent = t.name;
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

/* ---------------- Audio (soft Web Audio cues) ---------------- */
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
$('#sound-toggle').textContent = soundOn ? '♪' : '✕';
$('#sound-toggle').addEventListener('click',()=>{
  soundOn = !soundOn; store.set('sound', soundOn);
  $('#sound-toggle').textContent = soundOn ? '♪' : '✕';
  if(soundOn) chime();
});

/* ---------------- Session engine ---------------- */
const SE = {
  active:false, plan:null, tech:null, raf:0, t0:0, paused:false, pauseStart:0, pausedTotal:0,
  lastPhase:'', wakeLock:null, level:0, auraBoost:0
};
function setPill(text, gold){ const p=$('#phase-pill'); p.textContent=text; p.classList.toggle('gold', !!gold); }
function setCue(main, sub){ $('#cue-main').innerHTML = main||''; $('#cue-sub').innerHTML = sub||''; }
function setFigure(level){ SE.level = Math.max(0, Math.min(1, level)); $('#fig-gold').style.opacity = SE.level.toFixed(3); }
function setProgress(f){ $('#progress-fill').style.width = (Math.max(0,Math.min(1,f))*100).toFixed(1)+'%'; }
function setRoundLabel(t){ $('#round-label').textContent = t||''; }
function phaseChanged(name){ if(SE.lastPhase!==name){ SE.lastPhase=name; } }

/* Kriyaba — the golden teacher — demonstrates every technique.
   Signature transformation: the base image is Kriyaba serene and natural
   (the calm artwork); the overlay is the same figure, framing-identical,
   with a fully golden statue body (the peak artwork). setFigure() crossfades
   calm -> golden with the session's breath/energy level — as energy builds,
   he turns to gold. Antar Naad adds the moon. */
function setFigureArt(tech){
  const base = $('#fig-base'), gold = $('#fig-gold'), ov = $('#fig-overlay');
  ov.innerHTML='';
  base.src = ART.calm; gold.src = ART.golden;
  gold.style.filter = '';
  gold.style.opacity = 0;
  const md = $('#moon-disc'); if(md) md.style.display = tech.id==='antarnaad' ? 'block' : 'none';
}

/* ---- Radiant energy layer: halo · crown beam · warmth · sparkles · bubbles ---- */
let bubbleCount = 0;
function spawnBubble(){
  if(bubbleCount > 14) return;
  const zone = $('#figure-zone'); if(!zone) return;
  const b = document.createElement('div'); b.className='bubble';
  const size = 6 + Math.random()*13;
  b.style.width = b.style.height = size.toFixed(0)+'px';
  b.style.left = `calc(50% + ${Math.round(Math.random()*150-75)}px)`;
  b.style.bottom = (64 + Math.random()*44)+'px';
  const dur = 2600 + Math.random()*1700;
  b.style.animationDuration = dur+'ms';
  zone.appendChild(b); bubbleCount++;
  setTimeout(()=>{ b.remove(); bubbleCount--; }, dur);
}
function updateAura(prog){
  const e = Math.max(SE.level||0, SE.auraBoost||0);
  const halo = $('#halo'), beam = $('#crown-beam'), warm = $('#warmth');
  if(halo) halo.style.opacity = (.16 + .62*e).toFixed(3);
  if(beam) beam.style.opacity = (Math.max(0, e-.45) * 1.5 * (.5+.5*prog)).toFixed(3);
  if(warm) warm.style.opacity = Math.min(.5, prog*.36 + e*.1).toFixed(3);
  const s3 = $('#sparkle-3'), s4 = $('#sparkle-4');
  if(s3) s3.style.opacity = (.25+.75*e).toFixed(2);
  if(s4) s4.style.opacity = (.25+.75*e).toFixed(2);
  if(e > .2 && Math.random() < e*.085) spawnBubble();
  SE.auraBoost = (SE.auraBoost||0) * .94;
}
function resetAura(){
  ['halo','crown-beam','warmth'].forEach(id=>{ const n=$('#'+id); if(n) n.style.opacity=0; });
  document.querySelectorAll('.bubble').forEach(b=>b.remove()); bubbleCount = 0;
  SE.level = 0; SE.auraBoost = 0;
}

function startSession(tech, opts){
  stopSession(false);
  audio(); // unlock on user gesture
  SE.tech = tech; SE.active = true; SE.paused=false; SE.pausedTotal=0; SE.lastPhase='';
  $('#session-name').textContent = tech.name;
  $('#complete-overlay').classList.add('hidden');
  $('#pause-glyph').textContent = '❚❚';
  setFigureArt(tech);
  $('#instrument-zone').innerHTML='';
  const factory = FACTORIES[tech.id];
  SE.plan = factory(opts, api);
  SE.plan.setup && SE.plan.setup();
  show('session');
  SE.t0 = performance.now();
  if(navigator.wakeLock){ navigator.wakeLock.request('screen').then(w=>SE.wakeLock=w).catch(()=>{}); }
  const loop = (now)=>{
    if(!SE.active) return;
    if(!SE.paused){
      const el = (now - SE.t0 - SE.pausedTotal)/1000;
      const p = SE.plan;
      const total = p.total();
      $('#session-clock').textContent = total===Infinity ? fmt(el) : fmt(Math.max(0, total-el));
      p.tick(el);
      const prog = p.progress(el);
      setProgress(prog);
      updateAura(prog);
      if(p.isDone(el)){ finishSession(); return; }
    }
    SE.raf = requestAnimationFrame(loop);
  };
  SE.raf = requestAnimationFrame(loop);
}
function stopSession(resetView=true){
  SE.active=false; cancelAnimationFrame(SE.raf);
  resetAura();
  if(SE.wakeLock){ try{ SE.wakeLock.release(); }catch(e){} SE.wakeLock=null; }
  if(resetView) show('home');
}
function finishSession(){
  const stats = SE.plan.stats ? SE.plan.stats() : '';
  stopSession(false);
  bell(528, 1.6, 0.06);
  $('#complete-stats').textContent = stats;
  $('#complete-overlay').classList.remove('hidden');
  show('session');
}
$('#pause-btn').addEventListener('click',()=>{
  if(!SE.active) return;
  if(SE.paused){ SE.pausedTotal += performance.now()-SE.pauseStart; SE.paused=false; $('#pause-glyph').textContent='❚❚'; }
  else { SE.paused=true; SE.pauseStart=performance.now(); $('#pause-glyph').textContent='▶'; }
});
$('#end-btn').addEventListener('click',()=>stopSession(true));
$('#session-back').addEventListener('click',()=>stopSession(true));
$('#complete-done').addEventListener('click',()=>{ $('#complete-overlay').classList.add('hidden'); show('home'); });

/* shared helpers for factories */
const api = {
  setPill, setCue, setFigure, setRoundLabel, bell, chime,
  setAura(v){ SE.auraBoost = Math.max(SE.auraBoost||0, v); },
  overlay(html){ $('#fig-overlay').innerHTML = html; },
  el(html){ const d=document.createElement('div'); d.innerHTML=html; return d.firstElementChild; },
  instrument(html){ const z=$('#instrument-zone'); z.innerHTML=html; return z; }
};
/* A plan: { setup(), tick(el), total(), progress(el), isDone(el), stats() } */
function timedPlan(totalSec, tickFn, statsFn){
  return { total:()=>totalSec, progress:el=>el/totalSec, isDone:el=>el>=totalSec, tick:tickFn, stats:statsFn||(()=> '') };
}

/* ================= FACTORIES ================= */
const FACTORIES = {};

/* ---------- 8 Stroke Breath ---------- */
FACTORIES.eightstroke = function(opts, api){
  const total = opts.minutes*60, SETTLE = 15, FIN = 11, CYCLE = 11.2, IN = 7.2;
  let bars = [], lastStroke = -1, lastPhase = '', rounds = 0;
  return {
    setup(){
      const z = api.instrument('<div class="bars"></div>');
      const wrap = z.firstElementChild;
      for(let i=0;i<8;i++){
        const h = Math.round(18 + i*(46/7));
        const col = api.el(`<div class="bar-col"><div class="bar-num">${i+1}</div><div class="bar" style="height:${h}px"><i></i></div></div>`);
        wrap.appendChild(col); bars.push({fill: col.querySelector('i'), num: col.querySelector('.bar-num')});
      }
      api.overlay('');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${opts.minutes} minutes · ${rounds} rounds`,
    tick(el){
      const setBars = f => bars.forEach((b,i)=>{ const v = Math.max(0, Math.min(1, f*8 - i)); b.fill.style.height = (v*100)+'%'; b.num.classList.toggle('on', v>0); });
      if(el < SETTLE){
        const ph = (el % 5)/5, lvl = ph<0.5 ? ph*2 : 2-ph*2;
        api.setPill('Settle', false); api.setFigure(lvl*0.85); setBars(0);
        api.setCue('Long, deep breaths — <span class="gold-word">settle in</span>', 'Through the nose · sit tall');
        api.setRoundLabel(''); return;
      }
      if(el > total - FIN){
        const f = el-(total-FIN);
        setBars(0);
        if(f < 2){ api.setPill('Finish', true); api.setFigure(f/2); api.setCue('One last <span class="gold-word">deep breath in</span>',''); }
        else if(f < 7){ api.setPill('Hold', true); api.setFigure(1); api.setCue('Hold — <span class="gold-word">roll your shoulders</span> slowly','Skip the hold if it strains — just breathe out'); }
        else { api.setPill('Release', false); api.setFigure(Math.max(0,1-(f-7)/3)); api.setCue('Let it <span class="gold-word">go</span>','Relax — let the breath be natural'); }
        return;
      }
      const ct = (el-SETTLE) % CYCLE; rounds = Math.floor((el-SETTLE)/CYCLE)+1;
      api.setRoundLabel('Round '+rounds);
      if(ct < IN){
        const idx = Math.floor(ct/0.9), frac = (ct - idx*0.9)/0.9;
        const lvl = (idx + Math.min(1, frac*1.4))/8;
        api.setPill('Breathe in', true); api.setFigure(lvl); setBars(lvl);
        api.setCue(`Breathe in — <span class="gold-word">stroke ${idx+1}</span>`, 'Through the nose · sit tall');
        if(idx!==lastStroke){ lastStroke=idx; bell(740, .3, .010); }
        lastPhase='in';
      } else {
        const f = (ct-IN)/4, lvl = 1-f;
        api.setPill('Breathe out', false); api.setFigure(lvl); setBars(lvl);
        api.setCue('One <span class="gold-word">long</span> breath out', 'Deep and powerful · through the nose');
        if(lastPhase!=='out'){ lastPhase='out'; chime(); }
        lastStroke=-1;
      }
    }
  };
};

/* ---------- Segmented Breath ---------- */
FACTORIES.segmented = function(opts, api){
  const [inn, out] = opts.ratio.split(':').map(Number);
  const total = opts.minutes*60, SEG = 0.9, SETTLE = 10, CYCLE = (inn+out)*SEG;
  let inSegs=[], outSegs=[], inNums=null, outNums=null, cycles=0;
  const numsHTML = n => Array.from({length:n},(_,i)=>`<span data-n="${i}">${i+1}</span>`).join(' · ');
  function paintNums(node, active){ if(!node) return; node.querySelectorAll('span').forEach(s=>{ s.style.color = (+s.dataset.n===active)? 'var(--gold-deep)' : ''; s.style.fontWeight = (+s.dataset.n===active)? '700':''; }); }
  return {
    setup(){
      const z = api.instrument(`<div class="tracks">
        <div class="track-row"><span class="track-lab">IN</span><div class="segs" id="segs-in"></div></div>
        <div class="track-row"><span class="track-lab">OUT</span><div class="segs" id="segs-out"></div></div></div>`);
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
        if(cueEl.dataset.m!=='in'){ cueEl.dataset.m='in'; cueEl.innerHTML = `<span class="gold-word">In</span> — ${numsHTML(inn)}`; }
        paintNums(cueEl, idx);
        api.setCue(cueEl.innerHTML, 'Equal strokes · tiny pause between each'); cueEl.dataset.m='in';
      } else {
        const ct2 = ct - inn*SEG, idx = Math.floor(ct2/SEG), frac = (ct2-idx*SEG)/SEG;
        api.setPill('Breathe out', false);
        api.setFigure(1 - (idx + Math.min(1,frac/0.72))/out);
        paint(inSegs,-1,0); inSegs.forEach(s=>s.className='seg');
        paint(outSegs, idx, frac);
        if(cueEl.dataset.m!=='out'){ cueEl.dataset.m='out'; cueEl.innerHTML = `<span class="gold-word">Out</span> — ${numsHTML(out)}`; }
        paintNums(cueEl, idx);
        api.setCue(cueEl.innerHTML, 'Equal strokes · tiny pause between each'); cueEl.dataset.m='out';
      }
    }
  };
};

/* ---------- Sitali ---------- */
FACTORIES.sitali = function(opts, api){
  const N = opts.breaths, CYCLE = 8, QUIET = 60, total = N*CYCLE + QUIET;
  const C = 2*Math.PI*54; let ring=null, numEl=null, lastPhase='';
  return {
    setup(){
      const z = api.instrument(`<div class="ring-wrap">
        <svg width="216" height="216" viewBox="0 0 216 216">
          <circle cx="108" cy="108" r="54" fill="none" stroke="#D8CBBB" stroke-width="9"/>
          <circle id="sitali-arc" cx="108" cy="108" r="54" fill="none" stroke="url(#gg)" stroke-width="9" stroke-linecap="round"
            stroke-dasharray="0 ${C}" transform="rotate(-90 108 108)"/>
          <defs><linearGradient id="gg" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stop-color="#F0C75E"/><stop offset="1" stop-color="#DEAD2D"/></linearGradient></defs>
        </svg>
        <div class="ring-center"><div class="ring-num" id="sitali-num">1</div><div class="ring-word">OF ${N} BREATHS</div></div></div>`);
      ring = z.querySelector('#sitali-arc'); numEl = z.querySelector('#sitali-num');
      api.overlay('<div class="aqua-stream" id="aqua-stream"></div>');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${N} breaths · one quiet minute`,
    tick(el){
      const stream = $('#aqua-stream');
      if(el >= N*CYCLE){
        api.setPill('Rest', false); api.setFigure(0.12);
        if(stream) stream.style.opacity=0;
        ring.setAttribute('stroke-dasharray', `${C} 0`);
        numEl.textContent = N;
        api.setCue('Sit <span class="gold-word">quietly</span>', 'Feel the coolness · nothing to do');
        api.setRoundLabel(''); return;
      }
      const idx = Math.floor(el/CYCLE), ct = el - idx*CYCLE, inhale = ct < 4;
      const done = idx + ct/CYCLE;
      ring.setAttribute('stroke-dasharray', `${(done/N)*C} ${C}`);
      numEl.textContent = idx+1;
      api.setRoundLabel('');
      if(inhale){
        const f = ct/4; api.setPill('Breathe in', true); api.setFigure(f*0.7);
        if(stream) stream.style.opacity = Math.sin(f*Math.PI)*0.9;
        api.setCue(opts.form==='sitkari' ? '<span class="gold-word">Sip</span> the air in through your teeth'
                                        : '<span class="gold-word">Sip</span> the air in through your curled tongue', 'Feel the coolness · go slowly');
        if(lastPhase!=='in'){ lastPhase='in'; bell(660,.5,.02); }
      } else {
        const f = (ct-4)/4; api.setPill('Breathe out', false); api.setFigure((1-f)*0.7);
        if(stream) stream.style.opacity=0;
        api.setCue('Close your mouth — <span class="gold-word">out</span> through the nose', 'Feel the coolness · go slowly');
        if(lastPhase!=='out'){ lastPhase='out'; chime(); }
      }
    }
  };
};

/* ---------- One-Minute Breath ---------- */
FACTORIES.oneminute = function(opts, api){
  const L = opts.level, CYCLE = 3*L, total = opts.minutes*60;
  const R = 92, C = 2*Math.PI*R, ARC = C*(112/360);
  let arcs=[], dot=null, numEl=null, wordEl=null, breaths=0, lastPhase='';
  const arcStart = i => -90 + i*120;
  return {
    setup(){
      const z = api.instrument(`<div class="ring-wrap" style="width:216px;height:216px">
        <svg width="216" height="216" viewBox="0 0 216 216">
          <defs><linearGradient id="gg2" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stop-color="#F0C75E"/><stop offset="1" stop-color="#DEAD2D"/></linearGradient></defs>
          ${[0,1,2].map(i=>`<circle class="om-arc" data-i="${i}" cx="108" cy="108" r="${R}" fill="none"
             stroke="${i===1?'#977D28':'url(#gg2)'}" stroke-width="${i===1?9:10}" stroke-linecap="round"
             stroke-dasharray="0 ${C}" transform="rotate(${arcStart(i)+4} 108 108)" opacity="${i===2?0.45:1}"/>`).join('')}
          <circle id="om-dot" r="7.5" fill="#DEAD2D" stroke="#fff" stroke-width="2"/>
        </svg>
        <div class="ring-center"><div class="ring-num" id="om-num">1</div><div class="ring-word" id="om-word">INHALE</div></div></div>`);
      arcs = [...z.querySelectorAll('.om-arc')]; dot = z.querySelector('#om-dot');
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
      const ang = (arcStart(phase)+4 + frac*112) * Math.PI/180;
      dot.setAttribute('cx', 108 + R*Math.cos(ang)); dot.setAttribute('cy', 108 + R*Math.sin(ang));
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
      if(pn!==lastPhase){ lastPhase=pn; chime(); }
    }
  };
};

/* ---------- Breath of Fire (+ Long Deep Breathing fallback) ---------- */
FACTORIES.breathoffire = function(opts, api){
  const pace = opts.pace, REH = 30, WORK = 60, REST = 30, FIN = 24;
  const total = REH + 3*WORK + 2*REST + FIN;
  let counterEl=null, lastCycle=-1, cycles=0;
  const seg = el => { // returns [name, local, round]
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
      const z = api.instrument(`<div style="text-align:center">
        <div class="big-counter" id="bof-count">0</div>
        <div class="counter-sub">breath cycles</div>
        <div class="pace-dots">${[1,2,3].map(p=>`<span class="${p===pace?'on':''}"><b>●</b> ${p} / sec</span>`).join('')}</div></div>`);
      counterEl = z.querySelector('#bof-count');
      api.overlay('<div class="navel-glow" id="bof-glow"></div>');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${cycles} cycles · 3 rounds at ${pace} / sec`,
    tick(el){
      const [name, lt, round] = seg(el);
      const glow = $('#bof-glow');
      if(name==='reh'){
        const c = (lt*0.5)%1;
        api.setPill('Rehearse — slow', false);
        api.setFigure(0.15 + 0.1*Math.sin(lt*Math.PI));
        if(glow){ glow.style.transform=`scale(${c<0.5? 1-0.2*c*2 : 0.8+0.2*(c-0.5)*2})`; glow.style.opacity=.55; }
        api.setCue('Rehearsal — <span class="gold-word">feel the navel</span> move','Slow and easy · half a breath per second');
        api.setRoundLabel('Rehearsal'); counterEl.textContent = Math.floor(lt*0.5);
      } else if(name==='work'){
        const cyc = Math.floor(lt*pace); cycles = (round-1)*WORK*pace + cyc;
        const c = (lt*pace)%1;
        api.setPill('Breath of Fire', true);
        api.setFigure(0.15 + 0.05*Math.sin(el*7));
        if(glow){ glow.style.transform=`scale(${c<0.5? 1-0.22*c*2 : 0.78+0.22*(c-0.5)*2})`; glow.style.opacity=.95; }
        if(cyc!==lastCycle){ lastCycle=cyc;
          const r = api.el('<div class="ripple"></div>'); $('#fig-overlay').appendChild(r); setTimeout(()=>r.remove(), 1000);
        }
        counterEl.textContent = cycles;
        api.setCue('<span class="gold-word">Equal in · equal out</span> — powered from the navel','Through the nose · no pauses');
        api.setRoundLabel(`Round ${round} of 3`);
      } else if(name==='rest'){
        const ph=(lt%8)/8, lvl = ph<0.5? ph*2 : 2-ph*2;
        api.setPill('Rest — breathe normally', false);
        api.setFigure(lvl*0.8);
        if(glow) glow.style.opacity=.25;
        counterEl.textContent = cycles;
        api.setCue('Rest — <span class="gold-word">breathe normally</span>','Let the fire settle');
        api.setRoundLabel(`Rest after round ${round}`);
      } else {
        const b = Math.floor(lt/8)+1, ph=(lt%8)/8, lvl = ph<0.5? ph*2 : 2-ph*2;
        api.setPill('Finish', true); api.setFigure(lvl);
        if(glow) glow.style.opacity=.3;
        counterEl.textContent = cycles;
        api.setCue('Three <span class="gold-word">long, deep</span> breaths',`Breath ${Math.min(3,b)} of 3`);
        api.setRoundLabel('');
      }
    }
  };
};
FACTORIES.ldb = function(opts, api){
  const total = 180; let n=0;
  return {
    setup(){ api.instrument('<div style="text-align:center"><div class="big-counter" id="ldb-n">0</div><div class="counter-sub">slow breaths</div></div>'); },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>'3 minutes of Long Deep Breathing',
    tick(el){
      const ct = el % 8; n = Math.floor(el/8)+1;
      const e = $('#ldb-n'); if(e) e.textContent = Math.min(n, 22);
      if(ct<4){ api.setPill('Breathe in', true); api.setFigure(ct/4); api.setCue('Breathe in — <span class="gold-word">long and deep</span>','Fill the belly, then the chest'); }
      else { api.setPill('Breathe out', false); api.setFigure(1-(ct-4)/4); api.setCue('Breathe out — <span class="gold-word">slow and complete</span>','Let everything soften'); }
    }
  };
};

/* ---------- Sat Kriya ---------- */
FACTORIES.satkriya = function(opts, api){
  const PRAC = opts.minutes*60, FIN = 6, REST = PRAC, total = PRAC + FIN + REST;
  let chips=null, rod=null, bob=null, glowEl=null, starEl=null, skipRest=false, restBtnShown=false;
  return {
    setup(){
      const z = api.instrument(`<div style="display:flex;flex-direction:column;align-items:center">
        <div class="chips-words"><div class="word-chip" id="chip-sat">SAT</div><div class="word-chip" id="chip-naam">NAAM</div></div>
        <div class="pendulum"><div class="rod" id="pend-rod"></div><div class="bob" id="pend-bob"></div></div></div>`);
      chips = { sat: z.querySelector('#chip-sat'), naam: z.querySelector('#chip-naam') };
      rod = z.querySelector('#pend-rod'); bob = z.querySelector('#pend-bob');
      api.overlay('<div class="navel-glow" id="sat-glow" style="top:60%"></div><div class="crown-star" id="sat-star" style="top:2%">✦</div>');
      glowEl = $('#sat-glow'); starEl = $('#sat-star');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total || skipRest,
    stats:()=>`${opts.minutes} min practice · ${opts.minutes} min rest`,
    tick(el){
      if(el < PRAC){
        const c = el % 1.25, sat = c < 0.6;
        chips.sat.classList.toggle('on', sat); chips.naam.classList.toggle('on', !sat);
        const a = Math.sin(el/1.25*Math.PI*2)*22;
        rod.style.transform = `rotate(${a}deg)`; bob.style.transform = `translateX(${Math.sin(el/1.25*Math.PI*2)*19}px)`;
        if(glowEl){ glowEl.style.opacity = sat? .95 : .35; glowEl.style.transform = `scale(${sat? 1.25 : 1})`; }
        if(starEl) starEl.style.opacity = sat? .45 : 1;
        SE.level = sat? .9 : .35;
        if(!sat) api.setAura(.85); // crown pulse on NAAM — Kriyaba's crown light flares
        api.setPill('Sat Kriya', true);
        api.setCue(sat ? '<span class="gold-word">SAT</span> — pull the navel in and up' : '<span class="gold-word">NAAM</span> — let the belly go',
                   'Eyes closed · focus at the brow point');
        api.setRoundLabel(fmt(PRAC-el)+' of practice left');
      } else if(el < PRAC+FIN){
        chips.sat.classList.remove('on'); chips.naam.classList.remove('on');
        api.setPill('Finish', true); api.setFigure(1);
        api.setCue('Breathe in — <span class="gold-word">squeeze</span> from the base of the spine upward','Hold briefly, then let go');
        api.setRoundLabel('');
      } else {
        const rt = el - PRAC - FIN;
        api.setPill('Rest', false);
        $('#fig-base').style.opacity = .82;
        if(glowEl) glowEl.style.opacity=0; if(starEl) starEl.style.opacity=.3;
        chips.sat.style.opacity=.35; chips.naam.style.opacity=.35;
        api.setCue('Rest — <span class="gold-word">at least</span> as long as you practised','Lie on your back · let everything integrate');
        api.setRoundLabel('Rest · '+fmt(REST-rt)+' left');
        if(rt > REST/2 && !restBtnShown){
          restBtnShown = true;
          const z = $('#instrument-zone');
          const b = api.el('<button class="btn-ghost" style="width:auto;padding:9px 22px;margin-top:10px">End rest now</button>');
          b.addEventListener('click',()=>{ skipRest=true; });
          z.appendChild(b);
        }
      }
    }
  };
};

/* ---------- Antar Naad ---------- */
FACTORIES.antarnaad = function(opts, api){
  const total = opts.minutes*60, CYCLE = 30;
  let hands=null, glowEl=null, mantraEl=null, dotsEl=null;
  const SYL = { rise:['SA','RE','SA','SA'], ret:['HAR','RE','HAR','HAR'] };
  function mantraHTML(words, active){
    return words.map((w,i)=>`<span class="syl${i===active?' on':''}">${w}</span>`).join(' ');
  }
  return {
    setup(){
      const z = api.instrument(`<div style="display:flex;flex-direction:column;align-items:center">
        <div class="hands-stage"><div class="hand-glow" id="hand-glow"></div><div class="hand left" id="hand-l"></div><div class="hand right" id="hand-r"></div></div>
        <div class="mantra-line" id="mantra-line"></div>
        <div class="mantra-dots" id="mantra-dots"><i></i><i></i><i></i></div></div>`);
      hands = { l: z.querySelector('#hand-l'), r: z.querySelector('#hand-r') };
      glowEl = z.querySelector('#hand-glow'); mantraEl = z.querySelector('#mantra-line'); dotsEl = z.querySelector('#mantra-dots');
    },
    total:()=>total, progress:el=>el/total, isDone:el=>el>=total,
    stats:()=>`${opts.minutes} minutes · ${Math.floor(total/CYCLE)} mantra cycles`,
    tick(el){
      const ct = el % CYCLE, cyc = Math.floor(el/CYCLE)+1;
      api.setRoundLabel('Cycle '+cyc);
      const voiceSub = opts.voice==='silent' ? 'Repeat mentally, in silence' : opts.voice==='whisper' ? 'Whisper the mantra' : 'Chant aloud with the words';
      const setHands = (y, rot, glowS)=>{
        hands.l.style.transform = `translateY(${y}px) rotate(${-rot}deg)`;
        hands.r.style.transform = `translateY(${y}px) rotate(${rot}deg)`;
        glowEl.style.transform = `translateY(${y}px) scale(${glowS})`;
      };
      const dots = rep => [...dotsEl.children].forEach((d,i)=>d.classList.toggle('on', i<rep));
      if(ct < 12){ // rising — SA RE SA SA ×3
        const rep = Math.floor(ct/4), syl = Math.floor(ct%4);
        setHands(-46*(ct/12), 0, 1);
        mantraEl.innerHTML = mantraHTML(SYL.rise, syl); dots(rep+ (ct%4>3.6?1:0));
        api.setPill('Rising', true);
        api.setCue('Palms together — <span class="gold-word">rise</span> slowly', voiceSub+' · your breath stays natural');
      } else if(ct < 15){ // SA RANG — lotus
        const f = (ct-12)/3;
        setHands(-46, 26*Math.sin(Math.min(1,f)*Math.PI*0.5), 1+0.5*Math.sin(f*Math.PI));
        mantraEl.innerHTML = '<span class="syl on">SA RANG</span>'; dots(3);
        api.setPill('Lotus', true);
        api.setCue('Open like a <span class="gold-word">lotus</span> at your brow', voiceSub);
      } else if(ct < 27){ // returning — HAR RE HAR HAR ×3
        const lt = ct-15, rep = Math.floor(lt/4), syl = Math.floor(lt%4);
        setHands(-46*(1-lt/12), 14, 1);
        mantraEl.innerHTML = mantraHTML(SYL.ret, syl); dots(rep);
        api.setPill('Returning', false);
        api.setCue('Fingers turn down — <span class="gold-word">float</span> back to your navel', voiceSub+' · your breath stays natural');
      } else { // HAR RANG — settle
        setHands(0, 0, 1.15);
        mantraEl.innerHTML = '<span class="syl on">HAR RANG</span>'; dots(0);
        api.setPill('Settle', false);
        api.setCue('Settle at the <span class="gold-word">navel</span>', 'Your breath stays natural — nothing to count');
      }
    }
  };
};

/* ---------- Hong-Sau ---------- */
FACTORIES.hongsau = function(opts, api){
  const PREP = opts.prep==='yes' ? 144 : 0, PRAC = opts.minutes*60, END = 18, STILL = 300;
  let phase = PREP? 'prep':'calibrate', phaseStart = 0, taps = [], cycleLen = 5.2;
  let wavePath=null, hongEl=null, sauEl=null, bigEl=null, finished=false;
  function setPhase(p, el){ phase=p; phaseStart=el; SE.lastPhase=''; chime(); }
  return {
    setup(){
      api.instrument('<div id="hs-host"></div>');
      bigEl = $('#hs-host');
      api.overlay('');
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
      const host = bigEl; if(!host) return;
      const lt = el - phaseStart;
      if(phase==='prep'){
        if(host.dataset.m!=='prep'){ host.dataset.m='prep';
          host.innerHTML = `<div style="text-align:center"><div class="big-counter" id="hs-prep-n">8</div>
            <div class="counter-sub" id="hs-prep-w">INHALE · even-count preparation</div>
            <button class="btn-ghost" id="hs-prep-skip" style="width:auto;padding:8px 20px;margin-top:12px">Skip preparation</button></div>`;
          host.querySelector('#hs-prep-skip').addEventListener('click',()=>setPhase('calibrate', el));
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
          host.innerHTML = `<div style="text-align:center"><button class="tap-btn" id="hs-tap">Tap when a breath <b>begins</b></button>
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
        }
        api.setFigure(0.15 + 0.1*Math.sin(el*1.2));
        api.setPill('Calibration', false);
        api.setCue('Breathe <span class="gold-word">naturally</span> — do not control it','Tap the circle as each new breath begins');
        api.setRoundLabel('');
      }
      else if(phase==='practice'){
        if(host.dataset.m!=='prac'){ host.dataset.m='prac';
          host.innerHTML = `<div class="wave-wrap"><svg width="320" height="96" viewBox="0 0 320 96" style="max-width:88vw">
            <path id="hs-wave" fill="none" stroke="#DEAD2D" stroke-width="2.5" stroke-linecap="round"/></svg>
            <div style="display:flex;justify-content:space-between;font-weight:600;font-size:16px;color:var(--brown)">
              <span id="hs-hong">Hong</span><span id="hs-sau">Sau</span></div></div>`;
          wavePath = host.querySelector('#hs-wave'); hongEl = host.querySelector('#hs-hong'); sauEl = host.querySelector('#hs-sau');
        }
        const IN = cycleLen*0.42, ct = lt % cycleLen, inhale = ct < IN;
        const lvl = inhale ? ct/IN : 1-(ct-IN)/(cycleLen-IN);
        const smooth = lvl*lvl*(3-2*lvl);
        api.setFigure(smooth*0.9);
        if(wavePath){
          let d='';
          for(let x=0;x<=320;x+=10){ const y = 48 - smooth*26 + 5*Math.sin(x/17 + el*1.6); d += (x===0?'M':'L')+x+' '+y.toFixed(1)+' '; }
          wavePath.setAttribute('d', d);
        }
        if(hongEl){ hongEl.style.color = inhale? 'var(--gold-deep)':'var(--taupe)'; sauEl.style.color = inhale? 'var(--taupe)':'var(--gold-deep)'; }
        api.setPill(inhale? 'Hong' : 'Sau', inhale);
        api.setCue(inhale? '<span class="gold-word">Hong</span> — the breath flows in' : '<span class="gold-word">Sau</span> — the breath flows out',
                   'Gaze gently at the point between the eyebrows');
        api.setRoundLabel(fmt(PRAC-lt)+' of practice left');
        if(lt >= PRAC) setPhase('ending', el);
      }
      else if(phase==='ending'){
        if(host.dataset.m!=='end'){ host.dataset.m='end'; host.innerHTML='<div class="counter-sub" style="text-align:center">One deep breath in — and let it go, three times</div>'; }
        const b = Math.floor(lt/6), ct = lt%6, lvl = ct<3? ct/3 : 1-(ct-3)/3;
        api.setFigure(lvl);
        api.setPill('Ending', true);
        api.setCue('One deep breath in — and <span class="gold-word">let it go</span>', `Breath ${Math.min(3,b+1)} of 3`);
        if(lt >= END) setPhase('stillness', el);
      }
      else if(phase==='stillness'){
        if(host.dataset.m!=='still'){ host.dataset.m='still';
          host.innerHTML = `<div style="text-align:center"><div class="still-dot"></div>
            <div class="big-counter" id="hs-still-n">${fmt(STILL)}</div>
            <button class="btn-ghost" id="hs-still-end" style="width:auto;padding:8px 20px;margin-top:10px">End stillness</button></div>`;
          host.querySelector('#hs-still-end').addEventListener('click',()=>{ finished=true; });
        }
        const n = host.querySelector('#hs-still-n'); if(n) n.textContent = fmt(STILL-lt);
        api.setFigure(0.1);
        api.setAura(.5 + .28*Math.sin(el*0.8)); // stillness glows — the aura stays radiant
        api.setPill('Stillness', false);
        api.setCue('Sit in the <span class="gold-word">stillness</span>','The after-peace is part of the practice');
        api.setRoundLabel('');
        if(lt >= STILL) finished = true;
      }
    }
  };
};

/* ---------------- Init ---------------- */
renderHome();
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
