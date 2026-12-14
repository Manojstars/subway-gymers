/* VAJRA SABHA demo storefront — catalogue, cart, demo checkout. */
"use strict";
const $ = (s, r=document) => r.querySelector(s);
const $$ = (s, r=document) => [...r.querySelectorAll(s)];
const inr = n => "₹" + n.toLocaleString("en-IN");

const SIZES = ["S","M","L","XL","XXL"];
const PRODUCTS = [
 {id:"p01", name:"Indra Vajra Tee — Black", cat:"tshirts", price:1249, mrp:1499, img:"p01-tee-vajra-black", tag:"Hero",
  story:"वज्र — Indra raises the thunderbolt that freed the rivers. Our launch hero, printed large on storm black.",
  options:{Size:SIZES, Colour:["Black","Charcoal","Deep Navy"]}, details:"240 GSM combed cotton · Large front DTG print · Pre-shrunk, bio-washed"},
 {id:"p02", name:"Monsoon Emblem Tee — White", cat:"tshirts", price:1249, mrp:1499, img:"p02-tee-vajra-white", tag:"",
  story:"इन्द्र — the Monsoon God medallion: bolt and rain inside one ring, set on cloud white.",
  options:{Size:SIZES, Colour:["White","Black"]}, details:"240 GSM combed cotton · Centre-chest medallion print · Pre-shrunk, bio-washed"},
 {id:"p03", name:"Airavat Oversized Tee", cat:"tshirts", price:1499, mrp:1799, img:"p03-tee-airavat-oversized", tag:"Premium",
  story:"ऐरावत — the king beside the white elephant who carries the rain. Oversized, regal, unhurried.",
  options:{Size:SIZES, Colour:["Black","Deep Navy"]}, details:"260 GSM heavyweight cotton · Oversized drop-shoulder fit · Large front print"},
 {id:"p04", name:"Indra Sabha Tee — Back Print", cat:"tshirts", price:1499, mrp:1799, img:"p04-tee-sabha-back", tag:"",
  story:"सभा — the court of Indra in gold arch lines, worn across the back. Small emblem at the chest.",
  options:{Size:SIZES, Colour:["Deep Navy","Black"]}, details:"240 GSM combed cotton · Full back print + chest emblem · Pre-shrunk, bio-washed"},
 {id:"p05", name:"Indra Vajra Hoodie", cat:"hoodies", price:2249, mrp:2699, img:"p05-hoodie-vajra", tag:"Hero",
  story:"वज्र — the strike across the back, emblem at the heart. Built for thunder-season evenings.",
  options:{Size:SIZES, Colour:["Black","Charcoal"]}, details:"400 GSM fleece · Poster back print · Kangaroo pocket, gold-tipped drawcords"},
 {id:"p06", name:"Airavat Oversized Hoodie", cat:"hoodies", price:2499, mrp:2999, img:"p06-hoodie-airavat", tag:"Premium",
  story:"ऐरावत — Sabha Editions heavyweight hoodie with the Airavat King across the back.",
  options:{Size:SIZES, Colour:["Charcoal","Black"]}, details:"420 GSM fleece · Oversized fit · Poster back print, ribbed cuffs"},
 {id:"p07", name:"Sahasraksh Sweatshirt", cat:"hoodies", price:1799, mrp:2199, img:"p07-sweatshirt-eyes", tag:"",
  story:"सहस्राक्ष — the Thousand-Eyed. A field of watching eyes in gold and teal on monsoon teal fleece.",
  options:{Size:SIZES, Colour:["Monsoon Teal","Black"]}, details:"360 GSM fleece · Chest print · Ribbed collar and cuffs"},
 {id:"p08", name:"Vajra Strike Poster — A3", cat:"artwork", price:749, mrp:999, img:"p08-poster-vajra-a3", tag:"Bestseller pick",
  story:"वज्र — the launch artwork as a wall print. Lightning you can hang.",
  options:{Size:["A4","A3","12×18 in"]}, details:"300 GSM matte art paper · Archival inks · Ships rolled in a tube"},
 {id:"p09", name:"Indra Sabha Poster — 18×24", cat:"artwork", price:999, mrp:1299, img:"p09-poster-sabha", tag:"",
  story:"सभा — the court arches and throne, drawn in gold line. A quiet, regal wall.",
  options:{Size:["12×18 in","18×24 in"]}, details:"300 GSM matte art paper · Archival inks · Ships rolled in a tube"},
 {id:"p10", name:"Vajra Strike — Framed A3", cat:"artwork", price:1499, mrp:1899, img:"p10-framed-vajra", tag:"",
  story:"वज्र — framed and ready to hang, with a gallery mat that lets the storm breathe.",
  options:{Frame:["Walnut","Black","Gold edge"]}, details:"A3 print, gallery mat · Solid frame, acrylic glaze · Hanging hardware fitted"},
 {id:"p11", name:"Airavat King Canvas — 16×20", cat:"artwork", price:1999, mrp:2499, img:"p11-canvas-airavat", tag:"Premium",
  story:"ऐरावत — the king and his elephant on gallery canvas. The Sabha's centrepiece.",
  options:{Size:["12×16 in","16×20 in","20×28 in"]}, details:"Gallery-wrapped canvas · Fade-resistant inks · Ready to hang"},
 {id:"p12", name:"Vajra Strike Metal Poster", cat:"artwork", price:1499, mrp:1899, img:"p12-metal-vajra", tag:"Collector",
  story:"वज्र — printed on brushed metal so the lightning catches real light as you pass.",
  options:{Size:["A4","A3"]}, details:"Brushed aluminium print · Magnetic mount included · Collector finish"},
 {id:"p13", name:"Indra Emblem Mug — 11oz", cat:"accessories", price:499, mrp:649, img:"p13-mug", tag:"",
  story:"इन्द्र — morning coffee under the monsoon emblem. The court's smallest throne.",
  options:{Colour:["Storm Navy","White"]}, details:"11oz ceramic · Dishwasher-safe print · Gift box included"},
 {id:"p14", name:"Sabha Tote", cat:"accessories", price:599, mrp:799, img:"p14-tote", tag:"",
  story:"सभा — carry the court with you. Heavyweight canvas, emblem front, room for a monsoon of books.",
  options:{Colour:["Natural","Black"]}, details:"12oz canvas · Reinforced handles · Inner pocket"},
 {id:"p15", name:"Vajra Phone Case", cat:"accessories", price:699, mrp:899, img:"p15-phonecase", tag:"",
  story:"वज्र — the strike wrapped around your phone, camera-safe and drop-tested at launch.",
  options:{Model:["iPhone 15","iPhone 16","Galaxy S24","Pixel 8","OnePlus 12"]}, details:"Matte hard case · Raised camera guard · Wireless-charging friendly"},
 {id:"p16", name:"Sticker Pack — Set of 4", cat:"accessories", price:299, mrp:399, img:"p16-stickers", tag:"Basket builder",
  story:"वज्र · ऐरावत · सहस्राक्ष — four die-cut stickers: emblem, strike, king and the watching eyes.",
  options:{Pack:["Set of 4"]}, details:"Waterproof vinyl · Matte finish · Laptop, bottle, journal ready"},
];
const CATS = [["all","All pieces"],["tshirts","T-Shirts"],["hoodies","Hoodies & Sweats"],["artwork","Artwork & Posters"],["accessories","Accessories"]];
const byId = id => PRODUCTS.find(p => p.id === id);
const assetUrl = key => (window.VS_ASSETS && window.VS_ASSETS[key]) || "";
$$("img[data-asset]").forEach(im => { im.src = assetUrl(im.dataset.asset); });

/* ---------- state ---------- */
let cart = [];
try { cart = JSON.parse(localStorage.getItem("vs-cart") || "[]"); } catch(e){ cart = []; }
let activeCat = "all", query = "", sortMode = "featured";
let pdState = { id:null, opts:{}, qty:1 };
const saveCart = () => { try{ localStorage.setItem("vs-cart", JSON.stringify(cart)); }catch(e){} };
const cartKey = (id, opts) => id + "|" + Object.entries(opts).sort().map(([k,v]) => k+"="+v).join(",");
const cartCount = () => cart.reduce((a,i) => a+i.qty, 0);
const cartTotal = () => cart.reduce((a,i) => a + byId(i.id).price*i.qty, 0);

/* ---------- toast ---------- */
function toast(msg, actionLabel, actionFn){
  const t = document.createElement("div"); t.className = "toast";
  t.innerHTML = `<span>${msg}</span>`;
  if(actionLabel){ const b = document.createElement("button"); b.textContent = actionLabel; b.onclick = () => { actionFn && actionFn(); t.remove(); }; t.appendChild(b); }
  const x = document.createElement("button"); x.textContent = "Dismiss"; x.onclick = () => t.remove(); t.appendChild(x);
  $("#toasts").appendChild(t);
  setTimeout(() => t.remove(), 5200);
}

/* ---------- epithet strip ---------- */
const EPITHETS = [["इन्द्र","Indra · King of Devas"],["वज्र","Vajra · The Thunderbolt"],["ऐरावत","Airavat · The White Elephant"],["सहस्राक्ष","Sahasraksh · Thousand-Eyed"],["सभा","Sabha · The Court"],["मेघवाहन","Meghavahana · Cloud-Rider"],["देवाधिपति","Devadhipati · Lord of Devas"],["वृत्रहा","Vritraha · Slayer of Vritra"]];
$("#epithetTrack").innerHTML = [...EPITHETS, ...EPITHETS].map(([d,t]) => `<span class="item"><span class="dev">${d}</span><span class="tr">${t}</span></span>`).join("");

/* ---------- shop rendering ---------- */
function renderChips(){
  $("#catChips").innerHTML = CATS.map(([k,label]) =>
    `<button class="chip" data-cat="${k}" aria-pressed="${k===activeCat}">${label}</button>`).join("");
  $$("#catChips .chip").forEach(c => c.onclick = () => { activeCat = c.dataset.cat; renderChips(); renderGrid(); });
}
function visibleProducts(){
  let list = PRODUCTS.filter(p => (activeCat==="all" || p.cat===activeCat) &&
    (p.name+" "+p.story).toLowerCase().includes(query.toLowerCase()));
  if(sortMode==="price-asc") list = [...list].sort((a,b)=>a.price-b.price);
  if(sortMode==="price-desc") list = [...list].sort((a,b)=>b.price-a.price);
  if(sortMode==="name") list = [...list].sort((a,b)=>a.name.localeCompare(b.name));
  return list;
}
function renderGrid(){
  const grid = $("#productGrid");
  const list = visibleProducts();
  if(!list.length){
    grid.innerHTML = `<div class="empty-state"><h3 style="font-size:24px">The court is quiet here</h3>
      <p class="muted">No pieces match that search. Try another word, or browse the full drop.</p>
      <button class="btn btn-teal btn-sm" id="resetFilters">Show all 16 pieces</button></div>`;
    $("#resetFilters").onclick = () => { activeCat="all"; query=""; $("#searchInput").value=""; renderChips(); renderGrid(); };
    return;
  }
  grid.innerHTML = list.map(p => `
    <article class="card">
      <div class="thumb">${p.tag?`<span class="tag">${p.tag}</span>`:""}<img src="${assetUrl(p.img)}" alt="${p.name}" loading="lazy"></div>
      <div class="body">
        <h3>${p.name}</h3>
        <p class="story">${p.story.split("—")[1]?.trim().split(".")[0] || ""}.</p>
        <div class="row">
          <span class="price">${inr(p.price)}<span class="mrp">${inr(p.mrp)}</span></span>
        </div>
        <div class="row" style="margin-top:4px">
          <button class="btn btn-ghost btn-sm" data-view="${p.id}">View &amp; story</button>
          <button class="btn btn-gold btn-sm" data-add="${p.id}">Add to cart</button>
        </div>
      </div>
    </article>`).join("");
  $$("[data-view]", grid).forEach(b => b.onclick = () => openProduct(b.dataset.view));
  $$("[data-add]", grid).forEach(b => b.onclick = () => openProduct(b.dataset.add, true));
}
$("#searchInput").addEventListener("input", e => { query = e.target.value; renderGrid(); });
$("#sortSelect").addEventListener("change", e => { sortMode = e.target.value; renderGrid(); });
$$("[data-cat-link]").forEach(a => a.addEventListener("click", () => { activeCat = a.dataset.catLink; renderChips(); renderGrid(); }));

/* ---------- product detail ---------- */
const SWATCH = {Black:"#14161c", Charcoal:"#2a2e36", "Deep Navy":"#14263f", White:"#f2efe6", "Monsoon Teal":"#0e6b6b", "Storm Navy":"#0f1b2e", Natural:"#e8e4d8", Walnut:"#4a3421", "Gold edge":"#c9972b"};
function openProduct(id, focusAdd=false){
  const p = byId(id); if(!p) return;
  pdState = { id, opts:{}, qty:1 };
  Object.entries(p.options).forEach(([k,v]) => pdState.opts[k] = v[Math.min(1, v.length-1)] && k==="Size" && v.includes("M") ? "M" : v[0]);
  const optHtml = Object.entries(p.options).map(([k, vals]) => `
    <div class="opt-label"><span>${k}</span>${k==="Size"&&p.cat!=="artwork"?'<a href="#help" class="small" id="pdSizeGuide">Size guide</a>':""}</div>
    <div class="opts" data-opt="${k}">${vals.map(v => `<button class="opt" data-val="${v}" aria-pressed="${pdState.opts[k]===v}">${SWATCH[v]?`<span class="sw" style="background:${SWATCH[v]}"></span>`:""}${v}</button>`).join("")}</div>`).join("");
  $("#pdContent").innerHTML = `
    <div class="media"><img src="${assetUrl(p.img)}" alt="${p.name}">${p.tag?`<span class="tag">${p.tag}</span>`:""}</div>
    <div class="info">
      <div class="eyebrow">${CATS.find(c=>c[0]===p.cat)[1]}</div>
      <h3 id="pdTitle">${p.name}</h3>
      <div class="price">${inr(p.price)}<span class="mrp">${inr(p.mrp)}</span></div>
      <div class="small muted">GST &amp; shipping included · Launch price</div>
      <div class="story-card"><span class="dev">${p.story.split("—")[0].trim()}</span> — ${p.story.split("—").slice(1).join("—").trim()}</div>
      ${optHtml}
      <div class="opt-label"><span>Quantity</span></div>
      <div class="qty"><button id="pdMinus" aria-label="Decrease quantity">−</button><span id="pdQty">1</span><button id="pdPlus" aria-label="Increase quantity">+</button></div>
      <div class="err-text" id="pdErr" role="alert"></div>
      <div class="actions">
        <button class="btn btn-gold" id="pdAdd">Add to cart · <span id="pdAddPrice">${inr(p.price)}</span></button>
        <button class="btn btn-ghost" id="pdBuyNow">Buy now</button>
      </div>
      <details class="faq" style="margin-top:20px"><summary>Details &amp; print</summary><div class="a">${p.details}. Printed on demand in India after you order; ships in 7–10 days at launch.</div></details>
      <details class="faq"><summary>Shipping &amp; returns</summary><div class="a">Free shipping across India. Defects replaced free with 48-hour photos; size exchanges via store credit. Demo store: no real orders yet.</div></details>
    </div>`;
  $$("#pdContent .opts").forEach(group => {
    $$(".opt", group).forEach(b => b.onclick = () => {
      pdState.opts[group.dataset.opt] = b.dataset.val;
      $$(".opt", group).forEach(x => x.setAttribute("aria-pressed", x===b ? "true" : "false"));
    });
  });
  const syncQty = () => { $("#pdQty").textContent = pdState.qty; $("#pdAddPrice").textContent = inr(p.price*pdState.qty); };
  $("#pdMinus").onclick = () => { pdState.qty = Math.max(1, pdState.qty-1); syncQty(); };
  $("#pdPlus").onclick = () => { pdState.qty = Math.min(9, pdState.qty+1); syncQty(); };
  $("#pdAdd").onclick = () => { addToCart(p.id, pdState.opts, pdState.qty); closeProduct(); openCart(); };
  $("#pdBuyNow").onclick = () => { addToCart(p.id, pdState.opts, pdState.qty, true); closeProduct(); showCheckout(); };
  const sg = $("#pdSizeGuide"); if(sg) sg.onclick = () => closeProduct();
  $("#productModal").classList.add("open"); $("#scrim").classList.add("open");
  $("#productModal").setAttribute("aria-hidden","false");
  document.body.style.overflow = "hidden";
  (focusAdd ? $("#pdAdd") : $("#closePd")).focus();
}
function closeProduct(){
  $("#productModal").classList.remove("open"); $("#scrim").classList.remove("open");
  $("#productModal").setAttribute("aria-hidden","true"); document.body.style.overflow = "";
}
$("#closePd").onclick = closeProduct;
$("#productModal").addEventListener("click", e => { if(e.target.id==="productModal") closeProduct(); });

/* ---------- cart ---------- */
function addToCart(id, opts, qty=1, silent=false){
  const key = cartKey(id, opts);
  const found = cart.find(i => i.key === key);
  if(found) found.qty = Math.min(9, found.qty + qty);
  else cart.push({ key, id, opts:{...opts}, qty });
  saveCart(); renderCart();
  if(!silent) toast(`${byId(id).name} added to your cart.`, "View cart", openCart);
}
function renderCart(){
  const n = cartCount();
  const badge = $("#cartCount"); badge.hidden = n===0; badge.textContent = n;
  const box = $("#cartItems"), foot = $("#cartFooter");
  if(!cart.length){
    box.innerHTML = `<div class="empty-state"><h3 style="font-size:22px">Your cart awaits its first thunder</h3>
      <p class="muted">Add a piece from the First Sabha Drop.</p>
      <button class="btn btn-gold btn-sm" id="emptyShop">Browse the drop</button></div>`;
    foot.innerHTML = "";
    $("#emptyShop").onclick = () => { closeCart(); document.querySelector("#shop").scrollIntoView({behavior:"smooth"}); };
    return;
  }
  box.innerHTML = cart.map((i, idx) => { const p = byId(i.id); return `
    <div class="cart-item">
      <img src="${assetUrl(p.img)}" alt="${p.name}">
      <div><h4>${p.name}</h4>
        <div class="small muted">${Object.entries(i.opts).map(([k,v])=>`${k}: ${v}`).join(" · ")}</div>
        <div style="display:flex; gap:12px; align-items:center; margin-top:8px">
          <span class="qty"><button data-dec="${idx}" aria-label="Decrease">−</button><span>${i.qty}</span><button data-inc="${idx}" aria-label="Increase">+</button></span>
          <button class="link-btn" data-rm="${idx}">Remove</button>
        </div>
      </div>
      <strong>${inr(p.price*i.qty)}</strong>
    </div>`; }).join("");
  $$("[data-inc]", box).forEach(b => b.onclick = () => { cart[+b.dataset.inc].qty = Math.min(9, cart[+b.dataset.inc].qty+1); saveCart(); renderCart(); });
  $$("[data-dec]", box).forEach(b => b.onclick = () => { const i=+b.dataset.dec; cart[i].qty--; if(cart[i].qty<1) removeItem(i); else { saveCart(); renderCart(); } });
  $$("[data-rm]", box).forEach(b => b.onclick = () => removeItem(+b.dataset.rm));
  foot.innerHTML = `
    <div class="totals">
      <div class="row"><span>Subtotal</span><span>${inr(cartTotal())}</span></div>
      <div class="row"><span>Shipping</span><span class="free-ship">Free</span></div>
      <div class="row grand"><span>Total</span><span>${inr(cartTotal())}</span></div>
    </div>
    <button class="btn btn-gold btn-block" id="goCheckout">Checkout</button>
    <p class="small muted" style="text-align:center; margin:10px 0 0">Demo checkout — no real payment.</p>`;
  $("#goCheckout").onclick = () => { closeCart(); showCheckout(); };
}
function removeItem(idx){
  const [removed] = cart.splice(idx, 1); saveCart(); renderCart();
  toast(`${byId(removed.id).name} removed.`, "Undo", () => { cart.splice(idx, 0, removed); saveCart(); renderCart(); });
}
function openCart(){ $("#cartDrawer").classList.add("open"); $("#scrim").classList.add("open"); $("#cartDrawer").setAttribute("aria-hidden","false"); document.body.style.overflow="hidden"; $("#closeCart").focus(); }
function closeCart(){ $("#cartDrawer").classList.remove("open"); if(!$("#productModal").classList.contains("open")) $("#scrim").classList.remove("open"); $("#cartDrawer").setAttribute("aria-hidden","true"); document.body.style.overflow=""; }
$("#cartBtn").onclick = openCart;
$("#closeCart").onclick = closeCart;
$("#scrim").onclick = () => { closeCart(); closeProduct(); };
document.addEventListener("keydown", e => { if(e.key==="Escape"){ closeCart(); closeProduct(); } });

/* ---------- views + checkout ---------- */
function showView(id){
  $$(".view").forEach(v => v.classList.toggle("active", v.id===id));
  window.scrollTo({top:0, behavior:"smooth"});
}
function renderSummary(){
  $("#summaryItems").innerHTML = cart.length ? cart.map(i => { const p = byId(i.id); return `
    <div style="display:grid; grid-template-columns:56px 1fr auto; gap:12px; align-items:center">
      <img src="${assetUrl(p.img)}" alt="" style="width:56px; height:68px; object-fit:cover; border-radius:10px">
      <div><strong style="font-size:14px">${p.name}</strong><div class="small muted">${Object.values(i.opts).join(" · ")} × ${i.qty}</div></div>
      <strong>${inr(p.price*i.qty)}</strong></div>`; }).join("")
    : `<p class="muted">Your cart is empty. <a href="#shop" id="sumShop">Browse the drop</a></p>`;
  $("#summaryTotals").innerHTML = `
    <div class="row"><span>Subtotal</span><span>${inr(cartTotal())}</span></div>
    <div class="row"><span>Shipping</span><span class="free-ship">Free</span></div>
    <div class="row"><span>GST</span><span>Included</span></div>
    <div class="row grand"><span>Total</span><span>${inr(cartTotal())}</span></div>`;
  const s = $("#sumShop"); if(s) s.onclick = () => showView("view-home");
}
function showCheckout(){ renderSummary(); showView("view-checkout"); }
$("#backToShop").onclick = () => showView("view-home");
$("#successShop").addEventListener("click", e => { e.preventDefault(); showView("view-home"); document.querySelector("#shop").scrollIntoView({behavior:"smooth"}); });

const validators = {
  name: v => v.trim().length >= 3,
  phone: v => /^[6-9]\d{9}$/.test(v.replace(/\s/g,"")),
  email: v => /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(v.trim()),
  address: v => v.trim().length >= 10,
  city: v => v.trim().length >= 2,
  pin: v => /^\d{6}$/.test(v.trim()),
};
const fieldInputs = { name:"#coName", phone:"#coPhone", email:"#coEmail", address:"#coAddr", city:"#coCity", pin:"#coPin" };
function validateField(key){
  const input = $(fieldInputs[key]); const wrap = input.closest(".field");
  const ok = validators[key](input.value);
  wrap.classList.toggle("invalid", !ok); input.setAttribute("aria-invalid", ok ? "false" : "true");
  return ok;
}
Object.keys(fieldInputs).forEach(k => $(fieldInputs[k]).addEventListener("blur", () => validateField(k)));

$("#checkoutForm").addEventListener("submit", e => {
  e.preventDefault();
  if(!cart.length){ $("#coError").textContent = "Your cart is empty — add a piece from the drop first."; return; }
  const results = Object.keys(fieldInputs).map(validateField);
  if(results.includes(false)){
    $("#coError").textContent = "A few details need attention — check the highlighted fields.";
    const bad = Object.keys(fieldInputs)[results.indexOf(false)]; $(fieldInputs[bad]).focus(); return;
  }
  $("#coError").textContent = "";
  const btn = $("#placeOrderBtn"); btn.disabled = true; btn.textContent = "Placing demo order…";
  setTimeout(() => {
    const ref = "VS-DEMO-" + Math.floor(1000 + Math.random()*9000);
    const total = cartTotal(); const count = cartCount();
    const pay = document.querySelector('input[name="pay"]:checked').value;
    $("#orderRef").textContent = ref;
    $("#successLine").textContent = `${count} piece${count>1?"s":""} · ${inr(total)} · payment method: ${pay.toUpperCase()} (simulated). This was a rehearsal — no payment was taken and nothing will be shipped. When the First Sabha Drop opens, this same flow becomes real.`;
    $("#successTotals").innerHTML = `<div class="row"><span>Demo total</span><span>${inr(total)}</span></div><div class="row"><span>Charged</span><span>₹0 — demo</span></div>`;
    cart = []; saveCart(); renderCart();
    btn.disabled = false; btn.textContent = "Place demo order";
    showView("view-success");
  }, 900);
});

/* ---------- countdown + notify ---------- */
const DROP_DATE = new Date("2027-01-05T10:00:00+05:30");
function tick(){
  const diff = DROP_DATE - new Date();
  if(diff <= 0){ $("#cdD").textContent = "0"; $("#cdH").textContent="0"; $("#cdM").textContent="0"; $("#cdS").textContent="0"; return; }
  const d = Math.floor(diff/864e5), h = Math.floor(diff/36e5)%24, m = Math.floor(diff/6e4)%60, s = Math.floor(diff/1e3)%60;
  $("#cdD").textContent = d; $("#cdH").textContent = h; $("#cdM").textContent = m; $("#cdS").textContent = s;
}
tick(); setInterval(tick, 1000);

$("#notifyForm").addEventListener("submit", e => {
  e.preventDefault();
  const email = $("#notifyEmail").value.trim(); const msg = $("#notifyMsg");
  if(!validators.email(email)){ msg.textContent = "That email does not look complete — check it and try again."; msg.className = "form-msg err"; return; }
  let list = []; try{ list = JSON.parse(localStorage.getItem("vs-notify") || "[]"); }catch(err){}
  if(list.includes(email.toLowerCase())){ msg.textContent = "You are already on the list — the court remembers."; msg.className = "form-msg ok"; return; }
  list.push(email.toLowerCase());
  try{ localStorage.setItem("vs-notify", JSON.stringify(list)); }catch(err){}
  msg.textContent = "You are on the list. One email when the First Sabha Drop opens."; msg.className = "form-msg ok";
  $("#notifyEmail").value = "";
});

/* ---------- theme + menu ---------- */
$("#themeBtn").onclick = () => {
  const next = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
  document.documentElement.dataset.theme = next;
  try{ localStorage.setItem("vs-theme", next); }catch(e){}
  toast(next === "dark" ? "Court at night theme on." : "Cloud Mist theme on.");
};
$("#menuBtn").onclick = () => {
  const nav = $("#navLinks"); const open = nav.classList.toggle("open");
  $("#menuBtn").setAttribute("aria-expanded", open);
};
$$("#navLinks a").forEach(a => a.onclick = () => { $("#navLinks").classList.remove("open"); showView("view-home"); });

/* ---------- init ---------- */
renderChips();
$("#productGrid").innerHTML = Array.from({length:8}).map(() => `<div class="skeleton"></div>`).join("");
setTimeout(renderGrid, 350);
renderCart();
