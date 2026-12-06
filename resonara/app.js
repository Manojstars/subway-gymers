"use strict";
/* Resonara — clean-room frequency studio. All audio is synthesised with WebAudio. */
const $=s=>document.querySelector(s), $$=s=>[...document.querySelectorAll(s)];

const FREQUENCIES=[
 {hz:136.1,name:"OM",desc:"Deep grounding tone"},
 {hz:174,name:"Foundation",desc:"Safety and ease"},
 {hz:285,name:"Restoration",desc:"Repair and renewal"},
 {hz:369,name:"Tesla",desc:"Pattern and spark"},
 {hz:396,name:"Liberation",desc:"Letting go of fear and guilt"},
 {hz:417,name:"Change",desc:"Clearing old patterns"},
 {hz:432,name:"Natural Tuning",desc:"Soft, natural pitch"},
 {hz:528,name:"Transformation",desc:"The miracle tone"},
 {hz:639,name:"Connection",desc:"Heart and relationships"},
 {hz:741,name:"Expression",desc:"Voice and clarity"},
 {hz:852,name:"Intuition",desc:"Inner seeing"},
 {hz:963,name:"Oneness",desc:"Crown and unity"},
 {hz:111,name:"Angel 111",desc:"Angel number 111 — new beginnings"},
 {hz:222,name:"Angel 222",desc:"Angel number 222 — balance"},
 {hz:333,name:"Angel 333",desc:"Angel number 333 — support"},
 {hz:444,name:"Angel 444",desc:"Angel number 444 — protection"},
 {hz:555,name:"Angel 555",desc:"Angel number 555 — change"},
 {hz:777,name:"Angel 777",desc:"Angel number 777 — luck"},
 {hz:888,name:"Angel 888",desc:"Angel number 888 — abundance"},
 {hz:999,name:"Angel 999",desc:"Angel number 999 — completion"},
 {hz:1111,name:"Angel 1111",desc:"Angel number 1111 — portal"},
 {hz:1212,name:"Angel 1212",desc:"Angel number 1212 — alignment"},
];
const FILTERS={
 "All":null,
 "Sleep":[136.1,174,285,396,432],
 "Focus":[417,528,741,852,963],
 "Anxiety":[174,396,432,528,639],
 "Chakra":[396,417,528,639,741,852,963],
 "Manifestation":[369,528,777,888,1111,1212],
 "Solfeggio":[174,285,396,417,528,639,741,852,963],
 "Angel numbers":[111,222,333,444,555,777,888,999,1111,1212],
};
const CHAKRAS=[
 {hz:396,en:"Root",sa:"Muladhara",color:"#e5484d"},
 {hz:417,en:"Sacral",sa:"Svadhisthana",color:"#f76b15"},
 {hz:528,en:"Solar Plexus",sa:"Manipura",color:"#ffd60a"},
 {hz:639,en:"Heart",sa:"Anahata",color:"#46a758"},
 {hz:741,en:"Throat",sa:"Vishuddha",color:"#3e9bff"},
 {hz:852,en:"Third Eye",sa:"Ajna",color:"#6e56cf"},
 {hz:963,en:"Crown",sa:"Sahasrara",color:"#b07ee8"},
];
const FEELINGS=[
 {label:"I can't switch off",hz:174,mins:20,result:"Deep Rest"},
 {label:"I'm worried",hz:396,mins:10,result:"Release"},
 {label:"I want to feel loved",hz:528,mins:10,result:"Warmth"},
 {label:"I miss someone",hz:639,mins:10,result:"Connection"},
 {label:"I want more",hz:888,mins:10,result:"Abundance"},
 {label:"I need to focus",hz:963,mins:10,result:"Focus"},
];
const TONES=["Sine Tone","Crystal Bowl","Tibetan Bowl","Ambient Drone","Shamanic Drum","Harmonic Chimes"];
const SHAPINGS=["Soft","Warm","Bright","Pure"];
/* Ambience recipes: filter type/freq/Q, LFO rate/depth, base gain, kind */
const AMBIENCES=[
 {name:"Rain",type:"lowpass",freq:1400,q:.5,lfo:.3,depth:200},
 {name:"Ocean",type:"lowpass",freq:480,q:.7,lfo:.08,depth:220},
 {name:"Forest",type:"bandpass",freq:700,q:.4,lfo:.15,depth:150},
 {name:"Stream",type:"bandpass",freq:950,q:1.2,lfo:.6,depth:300},
 {name:"Waterfall",type:"lowpass",freq:2800,q:.3,lfo:.2,depth:300},
 {name:"Dawn chorus",type:"highpass",freq:900,q:.5,lfo:.9,depth:400,chirp:true},
 {name:"Night pond",type:"lowpass",freq:600,q:1,lfo:.25,depth:120},
 {name:"Summer night",type:"bandpass",freq:1200,q:2,lfo:1.4,depth:300},
 {name:"Rainforest",type:"bandpass",freq:850,q:.6,lfo:.4,depth:250},
 {name:"Thunderstorm",type:"lowpass",freq:320,q:.4,lfo:.05,depth:120,brown:true,rumble:true},
 {name:"Wind",type:"bandpass",freq:420,q:1.5,lfo:.11,depth:260},
 {name:"Fireplace",type:"lowpass",freq:900,q:.4,lfo:.2,depth:80,crackle:true},
 {name:"Cave drips",type:"lowpass",freq:500,q:.5,lfo:.1,depth:60,drips:true},
 {name:"Cosmic",type:"lowpass",freq:240,q:.6,lfo:.07,depth:60,drone:55},
 {name:"Angelic choir",type:"lowpass",freq:1100,q:.4,lfo:.13,depth:100,choir:true},
 {name:"White noise",type:"lowpass",freq:12000,q:.2,lfo:0,depth:0,white:true},
 {name:"Pink noise",type:"lowpass",freq:4000,q:.2,lfo:0,depth:0,pink:true},
 {name:"Brown noise",type:"lowpass",freq:900,q:.2,lfo:0,depth:0,brown:true},
];
const BREATHING={
 "Box 4-4-4-4":[["Breathe in",4],["Hold",4],["Breathe out",4],["Hold",4]],
 "4-7-8":[["Breathe in",4],["Hold",7],["Breathe out",8]],
 "Long exhale 4-6":[["Breathe in",4],["Breathe out",6]],
 "Heart coherence 5-5":[["Breathe in",5],["Breathe out",5]],
 "Alternate nostril":[["In — left",4],["Hold",4],["Out — right",4],["In — right",4],["Hold",4],["Out — left",4]],
 "Humming bee":[["Breathe in",4],["Hum out",6]],
};
const JOURNEYS=[
 {id:"kundalini",name:"Kundalini Rising",desc:"396→963",mins:60,steps:[396,417,528,639,741,852,963]},
 {id:"sleep-chakras",name:"7 Chakras While You Sleep",desc:"396→963 · 7 steps, 1h each chakra",mins:420,steps:[396,417,528,639,741,852,963]},
 {id:"god",name:"Frequency of God",desc:"963",mins:180,steps:[963,963,963]},
 {id:"kundalini-sleep",name:"Kundalini Rising for Sleep",desc:"396→963, slowed for sleep",mins:240,steps:[396,417,528,639,741,852,963]},
 {id:"nervous-reset",name:"Nervous System Reset",desc:"174→528",mins:60,steps:[174,285,396,432,528]},
 {id:"regeneration",name:"Whole Body Regeneration",desc:"285→528",mins:120,steps:[285,396,417,528]},
 {id:"portal-1111",name:"11:11 Portal",desc:"1111",mins:71,steps:[1111,1111]},
 {id:"ancestral",name:"Ancestral Healing",desc:"396→417",mins:60,steps:[396,417,396,417]},
 {id:"morning",name:"Good Morning",desc:"528",mins:60,steps:[528,528]},
 {id:"abundance-888",name:"888 Abundance",desc:"888",mins:60,steps:[888,888]},
 {id:"let-go-year",name:"Let Go of the Year",desc:"396→528 · this month",mins:30,steps:[396,432,528]},
];
const PRESETS=[
 {name:"Deep Sleep",tone:"Tibetan Bowl",hz:174,pulse:2,amb:{"Brown noise":60,"Rain":45}},
 {name:"Calm Waters",tone:"Crystal Bowl",hz:528,pulse:0,amb:{"Ocean":60}},
 {name:"Morning Focus",tone:"Sine Tone",hz:741,pulse:14,amb:{"Pink noise":30,"Forest":45}},
 {name:"Heart Drone",tone:"Ambient Drone",hz:639,pulse:0,amb:{"Forest":50}},
];

const state={hz:528,tone:"Crystal Bowl",shaping:"Warm",pulse:0,filter:"All",
 sessionMins:0,sleepHours:0,breath:"Box 4-4-4-4",breathOn:false,sweep:false,
 playing:false,paused:false,endsAt:null,journey:null,journeyStep:0,journeyEndsAt:null,amb:{}};

/* ---------- Audio ---------- */
let ctx=null,master, toneGain, ambMaster, toneNodes=[], drumTimer=null, chimeTimer=null, sweepTimer=null;
function ensureCtx(){
 if(ctx) { if(ctx.state==="suspended") ctx.resume(); return; }
 ctx=new (window.AudioContext||window.webkitAudioContext)();
 master=ctx.createGain(); master.gain.value=.9; master.connect(ctx.destination);
 toneGain=ctx.createGain(); toneGain.gain.value=$("#toneVol").value/100; toneGain.connect(master);
 ambMaster=ctx.createGain(); ambMaster.gain.value=$("#ambVol").value/100; ambMaster.connect(master);
}
function shapingFilter(){
 const f=ctx.createBiquadFilter(); f.type="lowpass";
 f.frequency.value={Soft:750,Warm:1600,Bright:5200,Pure:18000}[state.shaping]; f.Q.value=.4; return f;
}
function stopToneNodes(){ toneNodes.forEach(n=>{try{n.stop&&n.stop()}catch(e){} try{n.disconnect()}catch(e){}}); toneNodes=[];
 clearInterval(drumTimer); clearInterval(chimeTimer); drumTimer=chimeTimer=null; }
function buildTone(){
 if(!ctx) return; stopToneNodes();
 const out=ctx.createGain(); out.gain.value=1; const filt=shapingFilter(); out.connect(filt); filt.connect(toneGain); toneNodes.push(out);
 const addOsc=(type,freq,gain,pan=0)=>{ const o=ctx.createOscillator(),g=ctx.createGain(),p=ctx.createStereoPanner?ctx.createStereoPanner():null;
  o.type=type;o.frequency.value=freq;g.gain.value=gain; o.connect(g); if(p){p.pan.value=pan;g.connect(p);p.connect(out);}else g.connect(out); o.start(); toneNodes.push(o,g); return o; };
 const hz=state.hz;
 if(state.tone==="Sine Tone"){ addOsc("sine",hz,.6); if(state.pulse>0) addOsc("sine",hz+state.pulse,.6,0), toneNodes[toneNodes.length-2]&&0; }
 else if(state.tone==="Crystal Bowl"){ addOsc("sine",hz,.5); addOsc("sine",hz*2.76,.14); addOsc("sine",hz*5.4,.05);
   const lfo=ctx.createOscillator(),lg=ctx.createGain(); lfo.frequency.value=.18; lg.gain.value=.08; lfo.connect(lg); lg.connect(out.gain); lfo.start(); toneNodes.push(lfo,lg); }
 else if(state.tone==="Tibetan Bowl"){ addOsc("sine",hz,.55); addOsc("sine",hz*2,.18); addOsc("sine",hz*2.99,.09); addOsc("sine",hz*.5,.12); }
 else if(state.tone==="Ambient Drone"){ addOsc("sawtooth",hz,.07); addOsc("sawtooth",hz*1.005,.07); addOsc("triangle",hz/2,.22); addOsc("sine",hz*1.5,.1); }
 else if(state.tone==="Shamanic Drum"){ addOsc("sine",hz,.18);
   const hit=()=>{ const o=ctx.createOscillator(),g=ctx.createGain(); o.type="sine";
     o.frequency.setValueAtTime(150,ctx.currentTime); o.frequency.exponentialRampToValueAtTime(48,ctx.currentTime+.22);
     g.gain.setValueAtTime(.7,ctx.currentTime); g.gain.exponentialRampToValueAtTime(.001,ctx.currentTime+.3);
     o.connect(g); g.connect(toneGain); o.start(); o.stop(ctx.currentTime+.32); };
   hit(); drumTimer=setInterval(hit,857); /* ~70 bpm */ }
 else if(state.tone==="Harmonic Chimes"){ addOsc("sine",hz,.22);
   const scale=[1,1.125,1.25,1.5,2];
   const chime=()=>{ const o=ctx.createOscillator(),g=ctx.createGain(); o.type="sine"; o.frequency.value=hz*scale[Math.floor(Math.random()*scale.length)];
     g.gain.setValueAtTime(.0001,ctx.currentTime); g.gain.exponentialRampToValueAtTime(.28,ctx.currentTime+.02); g.gain.exponentialRampToValueAtTime(.0001,ctx.currentTime+2.4);
     o.connect(g); g.connect(toneGain); o.start(); o.stop(ctx.currentTime+2.5); };
   chime(); chimeTimer=setInterval(chime,2600); }
 // binaural: right-channel offset tone for sine-like tones
 if(state.pulse>0 && state.tone!=="Sine Tone"){ const o=ctx.createOscillator(),g=ctx.createGain(),p=ctx.createStereoPanner();
   o.type="sine"; o.frequency.value=hz+state.pulse; g.gain.value=.18; p.pan.value=1; o.connect(g); g.connect(p); p.connect(toneGain); o.start(); toneNodes.push(o,g); }
}
function setHz(hz,glide=true){
 state.hz=Math.round(hz*10)/10;
 $("#freqValue").textContent=Number.isInteger(state.hz)?state.hz:state.hz.toFixed(1);
 const f=FREQUENCIES.find(x=>x.hz===state.hz);
 $("#freqLabel").textContent=(f?f.name:"Custom frequency").toUpperCase();
 $("#customFreq").value=Math.min(9999,Math.max(20,state.hz)); $("#customFreqOut").textContent=state.hz+" Hz";
 $("#ovFreq").textContent=state.hz+" Hz";
 if(ctx&&state.playing&&glide){ toneNodes.forEach(n=>{ if(n.frequency&&n.type){ try{n.frequency.exponentialRampToValueAtTime(Math.max(20,state.hz*(n._ratio||1)),ctx.currentTime+1.2);}catch(e){} }});
   // ratios are not tracked per-osc; rebuild for accuracy on big jumps instead:
   buildTone(); }
 $$(".freq-card").forEach(c=>c.classList.toggle("selected",+c.dataset.hz===state.hz));
}

/* noise buffers */
let buffers={};
function noiseBuffer(kind){
 if(buffers[kind]) return buffers[kind];
 const len=ctx.sampleRate*3, buf=ctx.createBuffer(1,len,ctx.sampleRate), d=buf.getChannelData(0);
 let last=0, b0=0,b1=0,b2=0;
 for(let i=0;i<len;i++){ const w=Math.random()*2-1;
   if(kind==="brown"){ last=(last+.02*w)/1.02; d[i]=last*3.2; }
   else if(kind==="pink"){ b0=.997*b0+.029*w; b1=.985*b1+.032*w; b2=.95*b2+.048*w; d[i]=(b0+b1+b2+w*.05)*.6; }
   else d[i]=w; }
 buffers[kind]=buf; return buf;
}
const ambNodes={};
function setAmbience(def,on,vol=55){
 const existing=ambNodes[def.name];
 if(!on){ if(existing){ existing.timers.forEach(clearInterval); existing.nodes.forEach(n=>{try{n.stop&&n.stop()}catch(e){} try{n.disconnect()}catch(e){}}); delete ambNodes[def.name]; } state.amb[def.name]=undefined; return; }
 ensureCtx();
 if(existing){ existing.gain.gain.setTargetAtTime((vol/100)*.5,ctx.currentTime,.1); state.amb[def.name]=vol; return; }
 const kind=def.brown?"brown":def.pink?"pink":"white";
 const src=ctx.createBufferSource(); src.buffer=noiseBuffer(kind); src.loop=true;
 const filt=ctx.createBiquadFilter(); filt.type=def.type; filt.frequency.value=def.freq; filt.Q.value=def.q;
 const g=ctx.createGain(); g.gain.value=(vol/100)*.5;
 src.connect(filt); filt.connect(g); g.connect(ambMaster); src.start();
 const nodes=[src,filt,g], timers=[];
 if(def.lfo){ const lfo=ctx.createOscillator(),lg=ctx.createGain(); lfo.frequency.value=def.lfo; lg.gain.value=def.depth; lfo.connect(lg); lg.connect(filt.frequency); lfo.start(); nodes.push(lfo,lg); }
 if(def.drone){ const o=ctx.createOscillator(),og=ctx.createGain(); o.type="sine"; o.frequency.value=def.drone; og.gain.value=.3; o.connect(og); og.connect(g); o.start(); nodes.push(o,og); }
 if(def.choir){ [261.6,329.6,392].forEach(fr=>{ const o=ctx.createOscillator(),og=ctx.createGain(); o.type="sine"; o.frequency.value=fr; og.gain.value=.12; o.connect(og); og.connect(g); o.start(); nodes.push(o,og); }); }
 if(def.chirp||def.crackle||def.drips||def.rumble){ timers.push(setInterval(()=>{ if(!ctx) return;
   const o=ctx.createOscillator(),og=ctx.createGain(); o.type="sine";
   if(def.drips){ o.frequency.setValueAtTime(1400,ctx.currentTime); o.frequency.exponentialRampToValueAtTime(500,ctx.currentTime+.12); og.gain.setValueAtTime(.35,ctx.currentTime); og.gain.exponentialRampToValueAtTime(.001,ctx.currentTime+.15); }
   else if(def.rumble){ o.frequency.value=42+Math.random()*20; og.gain.setValueAtTime(.6,ctx.currentTime); og.gain.exponentialRampToValueAtTime(.001,ctx.currentTime+1.6); }
   else if(def.crackle){ o.frequency.value=1800+Math.random()*1800; og.gain.setValueAtTime(.3,ctx.currentTime); og.gain.exponentialRampToValueAtTime(.001,ctx.currentTime+.05); }
   else { o.frequency.setValueAtTime(2400+Math.random()*1200,ctx.currentTime); o.frequency.exponentialRampToValueAtTime(3200+Math.random()*800,ctx.currentTime+.18); og.gain.setValueAtTime(.15,ctx.currentTime); og.gain.exponentialRampToValueAtTime(.001,ctx.currentTime+.2); }
   o.connect(og); og.connect(g); o.start(); o.stop(ctx.currentTime+1.7); }, def.drips?2100:def.rumble?7000:def.crackle?420:1600)); }
 ambNodes[def.name]={nodes,gain:g,timers}; state.amb[def.name]=vol;
}

/* ---------- Playback / timers ---------- */
let tick=null;
function fmt(ms){ const s=Math.max(0,Math.ceil(ms/1000)); const h=Math.floor(s/3600),m=Math.floor(s%3600/60),ss=s%60;
 return h?`${h}:${String(m).padStart(2,"0")}:${String(ss).padStart(2,"0")}`:`${m}:${String(ss).padStart(2,"0")}`; }
function startTimers(){
 const now=Date.now(); let ends=[];
 if(state.sessionMins) ends.push(now+state.sessionMins*60000);
 if(state.sleepHours) ends.push(now+state.sleepHours*3600000);
 state.endsAt=ends.length?Math.min(...ends):null;
 if(state.journey){ state.journeyEndsAt=now+state.journey.mins*60000; state.journeyStep=0; applyJourneyStep(); }
}
function applyJourneyStep(){
 const j=state.journey; if(!j) return;
 const stepDur=j.mins*60000/j.steps.length, elapsed=Date.now()-(state.journeyEndsAt-j.mins*60000);
 const idx=Math.min(j.steps.length-1,Math.floor(elapsed/stepDur));
 if(idx!==state.journeyStep||elapsed<stepDur){ state.journeyStep=idx; setHz(j.steps[idx]); }
 $("#journeyStatus").hidden=false;
 $("#journeyStatus").textContent=`${j.name} — Step ${state.journeyStep+1} of ${j.steps.length} · ${j.steps[state.journeyStep]} Hz`;
}
function play(){
 ensureCtx(); state.playing=true; state.paused=false; buildTone();
 Object.entries(state.amb).forEach(([n,v])=>{ if(v!=null){ const d=AMBIENCES.find(a=>a.name===n); if(d&&!ambNodes[n]) setAmbience(d,true,v); }});
 if(!state.endsAt&&!state.journey) startTimers(); else if(state.journey&&!state.journeyEndsAt) startTimers();
 document.body.classList.add("playing"); $("#playBtn").textContent="❚❚ Playing"; $("#ovPlay").textContent="❚❚ Playing";
 clearInterval(tick); tick=setInterval(()=>{
   const now=Date.now();
   if(state.journey){ if(now>=state.journeyEndsAt){ stopAll(); return; } applyJourneyStep(); }
   let parts=[];
   if(state.endsAt) parts.push("Session ends in "+fmt(state.endsAt-now));
   if(state.journeyEndsAt&&state.journey) parts.push(state.journey.name+" · "+fmt(state.journeyEndsAt-now)+" left");
   $("#countdown").textContent=parts.length?parts.join(" · "):"No timer set — playing until you stop it";
   $("#ovTimer").textContent=$("#countdown").textContent;
   if(state.endsAt&&now>=state.endsAt) stopAll();
 },500);
 startSweep();
}
function pause(){ if(ctx) ctx.suspend(); state.paused=true; $("#playBtn").textContent="▶ Play"; $("#ovPlay").textContent="▶ Play"; }
function stopAll(){ if(ctx) ctx.suspend(); stopToneNodes(); Object.keys(ambNodes).forEach(n=>{ const d=AMBIENCES.find(a=>a.name===n); setAmbience(d,false); const cb=$(`input[data-amb="${CSS.escape(n)}"]`); if(cb) cb.checked=false; $(`.amb[data-name="${CSS.escape(n)}"]`)?.classList.remove("on"); });
 state.playing=false; state.endsAt=null; state.journey=null; state.journeyEndsAt=null; clearInterval(tick); clearInterval(sweepTimer);
 document.body.classList.remove("playing"); $("#playBtn").textContent="▶ Play"; $("#ovPlay").textContent="▶ Play";
 $("#countdown").textContent="No timer set"; $("#journeyStatus").hidden=true; }
function startSweep(){ clearInterval(sweepTimer); if(!state.sweep) return; const base=()=>state._sweepBase||state.hz; state._sweepBase=state.hz; let t=0;
 sweepTimer=setInterval(()=>{ t+=.1; const hz=base()*(1+.04*Math.sin(t)); if(ctx&&state.playing){ toneNodes.forEach(n=>{ if(n.frequency) try{n.frequency.setTargetAtTime(hz,ctx.currentTime,.2)}catch(e){} }); } },300); }

/* ---------- Breathing ---------- */
let breathTimer=null, breathTick=null;
function runBreathing(){
 clearTimeout(breathTimer); clearInterval(breathTick);
 if(!state.breathOn){ $("#breathOrb").hidden=true; return; }
 $("#breathOrb").hidden=false;
 const phases=BREATHING[state.breath]; let i=0;
 const step=()=>{ if(!state.breathOn) return; const [label,secs]=phases[i%phases.length]; i++;
   $("#breathPhase").textContent=label; $("#ovBreath").textContent=label+" · "+secs;
   const orb=$("#breathOrb"); orb.style.transform=(label.startsWith("Breathe in")||label.startsWith("In"))?"scale(1.35)":label==="Hold"?"scale(1.15)":"scale(.85)";
   let left=secs; $("#breathCount").textContent=left;
   clearInterval(breathTick); breathTick=setInterval(()=>{ left--; if(left>=0) $("#breathCount").textContent=left; $("#ovBreath").textContent=label+" · "+Math.max(0,left); },1000);
   breathTimer=setTimeout(step,secs*1000); };
 step();
}

/* ---------- Rendering ---------- */
function renderAll(){
 $("#chakraRow").innerHTML=CHAKRAS.map(c=>`<button class="chakra" data-hz="${c.hz}"><span class="orb" style="color:${c.color};background:${c.color}33"></span>${c.en}<br><small>${c.sa} · ${c.hz} Hz</small></button>`).join("");
 $("#feelGrid").innerHTML=FEELINGS.map((f,i)=>`<button class="feel" data-feel="${i}"><strong>${f.label}</strong><span>→ ${f.hz} Hz · ${f.mins} min · ${f.result}</span></button>`).join("");
 $("#freqFilters").innerHTML=Object.keys(FILTERS).map(f=>`<button class="chip ${f===state.filter?"active":""}" data-filter="${f}">${f}</button>`).join("");
 renderFreqs();
 $("#toneGrid").innerHTML=TONES.map(t=>`<button class="choice ${t===state.tone?"selected":""}" data-tone="${t}">${t}</button>`).join("");
 $("#toneName").textContent=state.tone.toUpperCase();
 $("#shapeGrid").innerHTML=SHAPINGS.map(s=>`<button class="chip ${s===state.shaping?"active":""}" data-shape="${s}">${s}</button>`).join("");
 $("#angelChips").innerHTML=FILTERS["Angel numbers"].map(h=>`<button class="chip" data-hz="${h}">${h} Hz</button>`).join("");
 $("#ambGrid").innerHTML=AMBIENCES.map(a=>`<div class="amb" data-name="${a.name}"><header><strong>${a.name}</strong><input type="checkbox" data-amb="${a.name}" aria-label="Toggle ${a.name}"></header><input type="range" min="0" max="100" value="55" data-ambvol="${a.name}" aria-label="${a.name} volume"></div>`).join("");
 $("#journeyList").innerHTML=JOURNEYS.map(j=>`<div class="row"><div><strong>${j.name}</strong><p>${j.desc} · ${j.mins>=60?(j.mins/60)+"h":j.mins+" min"} · ${j.steps.length} steps</p></div><button class="btn gold" data-journey="${j.id}">Start</button></div>`).join("");
 $("#presetGrid").innerHTML=PRESETS.map((p,i)=>`<button class="choice" data-preset="${i}"><strong>${p.name}</strong><br><small>${p.tone} · ${p.hz} Hz</small></button>`).join("");
 $("#sessionChips").innerHTML=[0,10,20,30,45,60,90].map(m=>`<button class="chip ${m===state.sessionMins?"active":""}" data-session="${m}">${m===0?"OFF":m+" min"}</button>`).join("");
 $("#sleepChips").innerHTML=[0,1,2,4,8].map(h=>`<button class="chip ${h===state.sleepHours?"active":""}" data-sleep="${h}">${h===0?"OFF":h+"h"}</button>`).join("");
 $("#breathGrid").innerHTML=Object.keys(BREATHING).map(b=>`<button class="choice ${b===state.breath?"selected":""}" data-breath="${b}">${b}</button>`).join("");
 renderMyPresets();
 // streak (local days)
 try{ const days=JSON.parse(localStorage.getItem("resonara-days")||"[]"); const today=new Date().toDateString();
  if(!days.includes(today)){ days.push(today); localStorage.setItem("resonara-days",JSON.stringify(days.slice(-60))); }
  $("#streak").textContent=`✦ Day ${days.length} of listening — your streak grows each day you press play.`; }catch(e){}
}
function renderFreqs(){
 const allow=FILTERS[state.filter];
 $("#freqGrid").innerHTML=FREQUENCIES.filter(f=>!allow||allow.includes(f.hz)).map(f=>`<button class="freq-card ${f.hz===state.hz?"selected":""}" data-hz="${f.hz}"><strong>${f.hz} Hz</strong>${f.name}<span>${f.desc}</span></button>`).join("");
}
function renderMyPresets(){
 let mine=[]; try{ mine=JSON.parse(localStorage.getItem("resonara-presets-v1")||"[]"); }catch(e){}
 $("#myPresets").innerHTML=mine.length?mine.map((p,i)=>`<div class="row"><div><strong>${p.name}</strong><p>${p.tone} · ${p.hz} Hz</p></div><span><button class="btn gold" data-mypreset="${i}">Load</button> <button class="btn ghost" data-delpreset="${i}">Delete</button></span></div>`).join(""):`<p class="hint">No saved presets yet — build a mix in TONE, then save it there.</p>`;
 window._mine=mine;
}
function applyPreset(p){
 setHz(p.hz,false); state.tone=p.tone||state.tone; state.pulse=p.pulse||0; $("#pulse").value=state.pulse; $("#pulseOut").textContent=state.pulse+" Hz";
 $$("#ambGrid input[type=checkbox]").forEach(cb=>{ const on=p.amb&&p.amb[cb.dataset.amb]!=null; cb.checked=on; const d=AMBIENCES.find(a=>a.name===cb.dataset.amb);
   cb.closest(".amb").classList.toggle("on",on); if(on){ state.amb[cb.dataset.amb]=p.amb[cb.dataset.amb]; if(state.playing) setAmbience(d,true,p.amb[cb.dataset.amb]); } else if(ambNodes[cb.dataset.amb]) setAmbience(d,false); });
 renderAll(); if(state.playing) buildTone();
}

/* ---------- Events ---------- */
document.addEventListener("click",e=>{
 const t=e.target.closest("[data-hz],[data-filter],[data-tone],[data-shape],[data-session],[data-sleep],[data-breath],[data-journey],[data-preset],[data-feel],[data-mypreset],[data-delpreset],[data-open-guide],.chakra,.tab");
 if(e.target.closest("[data-open-guide]")){ $("#guideDlg").showModal(); return; }
 if(!t) return;
 if(t.classList.contains("tab")){ $$(".tab").forEach(x=>x.classList.toggle("active",x===t)); $$(".tabpage").forEach(p=>p.classList.toggle("active",p.id==="tab-"+t.dataset.tab)); return; }
 if(t.dataset.hz) setHz(+t.dataset.hz);
 if(t.dataset.filter){ state.filter=t.dataset.filter; renderAll(); }
 if(t.dataset.tone){ state.tone=t.dataset.tone; renderAll(); if(state.playing) buildTone(); }
 if(t.dataset.shape){ state.shaping=t.dataset.shape; renderAll(); if(state.playing) buildTone(); }
 if(t.dataset.session!=null){ state.sessionMins=+t.dataset.session; state.endsAt=null; renderAll(); if(state.playing) startTimers(); }
 if(t.dataset.sleep!=null){ state.sleepHours=+t.dataset.sleep; state.endsAt=null; renderAll(); if(state.playing) startTimers(); }
 if(t.dataset.breath){ state.breath=t.dataset.breath; renderAll(); runBreathing(); }
 if(t.dataset.journey){ const j=JOURNEYS.find(x=>x.id===t.dataset.journey); if(j){ state.journey=j; state.endsAt=null; state.journeyEndsAt=null; play(); } }
 if(t.dataset.preset!=null) applyPreset(PRESETS[+t.dataset.preset]);
 if(t.dataset.feel!=null){ const f=FEELINGS[+t.dataset.feel]; setHz(f.hz); state.sessionMins=f.mins; state.endsAt=null; renderAll(); play(); }
 if(t.dataset.mypreset!=null) applyPreset(window._mine[+t.dataset.mypreset]);
 if(t.dataset.delpreset!=null){ window._mine.splice(+t.dataset.delpreset,1); localStorage.setItem("resonara-presets-v1",JSON.stringify(window._mine)); renderMyPresets(); }
 const promo=e.target.closest("[data-journey]"); // promo cards handled above via closest data-journey on button ancestors
});
$$(".promo").forEach(p=>p.addEventListener("click",()=>{ const j=JOURNEYS.find(x=>x.id===p.dataset.journey); if(j){ state.journey=j; state.journeyEndsAt=null; state.endsAt=null; play(); } }));
$("#playBtn").onclick=()=> state.paused||!state.playing ? (state.paused?(ensureCtx(),state.paused=false,$("#playBtn").textContent="❚❚ Playing"):play()) : pause();
$("#ovPlay").onclick=()=>$("#playBtn").click();
$("#pauseBtn").onclick=pause; $("#stopBtn").onclick=stopAll;
$("#prevFreq").onclick=()=>{ const i=FREQUENCIES.findIndex(f=>f.hz===state.hz); setHz(FREQUENCIES[(i-1+FREQUENCIES.length)%FREQUENCIES.length].hz); };
$("#nextFreq").onclick=()=>{ const i=FREQUENCIES.findIndex(f=>f.hz===state.hz); setHz(FREQUENCIES[(i+1)%FREQUENCIES.length].hz); };
$("#toneVol").oninput=e=>{ $("#toneVolOut").textContent=e.target.value; if(toneGain) toneGain.gain.setTargetAtTime(e.target.value/100,ctx.currentTime,.05); };
$("#ambVol").oninput=e=>{ $("#ambVolOut").textContent=e.target.value; if(ambMaster&&ctx) ambMaster.gain.setTargetAtTime(e.target.value/100,ctx.currentTime,.05); };
$("#pulse").oninput=e=>{ state.pulse=+e.target.value; $("#pulseOut").textContent=state.pulse+" Hz"; if(state.playing) buildTone(); };
$("#customFreq").oninput=e=>setHz(+e.target.value,false);
$("#breathToggle").onchange=e=>{ state.breathOn=e.target.checked; runBreathing(); };
$("#sweepToggle").onchange=e=>{ state.sweep=e.target.checked; startSweep(); };
$("#intention").oninput=e=>{ state.intention=e.target.value; };
$("#ambGrid")?.addEventListener?.("change",()=>{});
document.addEventListener("change",e=>{
 if(e.target.dataset.amb){ const d=AMBIENCES.find(a=>a.name===e.target.dataset.amb); const vol=+document.querySelector(`[data-ambvol="${CSS.escape(d.name)}"]`).value;
   e.target.closest(".amb").classList.toggle("on",e.target.checked);
   if(e.target.checked){ ensureCtx(); setAmbience(d,true,vol); if(!state.playing){ /* ambience can play on its own */ state.playing=true; document.body.classList.add("playing"); } }
   else setAmbience(d,false); }
 if(e.target.dataset.ambvol){ const d=AMBIENCES.find(a=>a.name===e.target.dataset.ambvol); if(ambNodes[d.name]) setAmbience(d,true,+e.target.value); }
});
/* Per-ambience volume must respond WHILE dragging, not only on release (change) */
document.addEventListener("input",e=>{
 if(e.target.dataset&&e.target.dataset.ambvol){ const d=AMBIENCES.find(a=>a.name===e.target.dataset.ambvol); if(d&&ambNodes[d.name]) setAmbience(d,true,+e.target.value); }
});
$("#ambOff").onclick=()=>$$("#ambGrid input[type=checkbox]").forEach(cb=>{ if(cb.checked){ cb.checked=false; cb.dispatchEvent(new Event("change",{bubbles:true})); } });
$("#savePreset").onclick=()=>{ const name=$("#presetName").value.trim()||"My mix"; const mine=window._mine||[];
 const amb={}; Object.entries(state.amb).forEach(([k,v])=>{ if(v!=null) amb[k]=v; });
 mine.push({name,tone:state.tone,hz:state.hz,pulse:state.pulse,amb}); localStorage.setItem("resonara-presets-v1",JSON.stringify(mine)); $("#presetName").value=""; renderMyPresets(); };
$("#shareBtn").onclick=async()=>{ const data={hz:state.hz,tone:state.tone,shaping:state.shaping,pulse:state.pulse,amb:state.amb,sessionMins:state.sessionMins,breath:state.breath,intention:$("#intention").value};
 const url=location.href.split("#")[0]+"#mix="+btoa(unescape(encodeURIComponent(JSON.stringify(data))));
 history.replaceState(null,"",url);
 try{ await navigator.clipboard.writeText(url); $("#shareMsg").textContent="Link copied — it restores this exact mix."; }catch(e){ $("#shareMsg").textContent="Link is in the address bar — copy it to share."; } };
$("#unlockBtn").onclick=$("#premiumBtn").onclick=()=>$("#premiumDlg").showModal();
$("#guideBtn").onclick=()=>$("#guideDlg").showModal();
$$("[data-close-guide]").forEach(b=>b.onclick=()=>$("#guideDlg").close());
$$("[data-close-premium]").forEach(b=>b.onclick=()=>$("#premiumDlg").close());
function toggleVisuals(force){ const ov=$("#visualOverlay"); const show=force!=null?force:ov.hidden; ov.hidden=!show;
 if(show){ $("#ovFreq").textContent=state.hz+" Hz"; if(document.documentElement.requestFullscreen) document.documentElement.requestFullscreen().catch(()=>{}); }
 else if(document.fullscreenElement) document.exitFullscreen().catch(()=>{}); }
$("#fsBtn").onclick=()=>toggleVisuals(); $("#ovExit").onclick=()=>toggleVisuals(false);
document.addEventListener("keydown",e=>{
 if(/INPUT|TEXTAREA/.test(document.activeElement.tagName)) return;
 if(e.code==="Space"){ e.preventDefault(); $("#playBtn").click(); }
 if(e.key.toLowerCase()==="f") toggleVisuals();
 if(e.key==="Escape") toggleVisuals(false);
});
/* load from hash */
function loadHash(){ const m=location.hash.match(/mix=([A-Za-z0-9+/=]+)/); if(!m) return;
 try{ const d=JSON.parse(decodeURIComponent(escape(atob(m[1]))));
  if(d.hz) setHz(d.hz,false); if(d.tone) state.tone=d.tone; if(d.shaping) state.shaping=d.shaping;
  if(d.pulse!=null){ state.pulse=d.pulse; $("#pulse").value=d.pulse; $("#pulseOut").textContent=d.pulse+" Hz"; }
  if(d.sessionMins!=null) state.sessionMins=d.sessionMins; if(d.breath) state.breath=d.breath;
  if(d.intention) $("#intention").value=d.intention;
  if(d.amb) Object.entries(d.amb).forEach(([n,v])=>{ if(v!=null){ state.amb[n]=v; const cb=document.querySelector(`[data-amb="${CSS.escape(n)}"]`); if(cb){ cb.checked=true; cb.closest(".amb").classList.add("on"); const r=document.querySelector(`[data-ambvol="${CSS.escape(n)}"]`); if(r) r.value=v; } } });
 }catch(e){} }
renderAll(); loadHash(); renderAll(); setHz(state.hz,false);
