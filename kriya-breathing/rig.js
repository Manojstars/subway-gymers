/* rig.js — Kriya Breathing PWA
 * Rigged, animated VECTOR Kriyaba (golden Babaji) for session scenes.
 * Plain browser JS, no modules. Exposes window.Rig.
 *
 * v0.3.0 — Babaji breathes with you: Rig.setBreath(fullness, airflow)
 * makes the figure itself breathe (chest rises, head lifts a breath,
 * heart glow widens as the chest fills). The old liquid-gold fill is
 * demoted to a whisper of spine light near a completely full breath
 * (Rig.setFill kept for compatibility). Glow points are registered on
 * the body (navel / heart / crown / fingertip), the lotus figure has
 * travelling Antar Naad hands and a tiltable head, and the rock
 * (Sat Kriya, side profile) figure has a pulseable belly.
 */
(function () {
  'use strict';

  /* ------------------------------------------------------------------ *
   * Geometry constants (viewBox 0 0 400 440, ground line y = 408)
   * ------------------------------------------------------------------ */
  var LOTUS = {
    fillBottom: 350, fillTop: 140, fillCx: 200,
    anchors: {
      navel: { x: 200, y: 300 },
      heart: { x: 200, y: 206 },
      crown: { x: 200, y: 26 },
      nose: { x: 200, y: 96 },
      fingertip: null
    },
    auraCx: 200, auraCy: 226, groundY: 408
  };
  var ROCK = {
    fillBottom: 356, fillTop: 174, fillCx: 240,
    anchors: {
      navel: { x: 214, y: 300 },
      heart: { x: 238, y: 208 },
      crown: { x: 230, y: 70 },
      nose: { x: 242, y: 106 },
      fingertip: { x: 224, y: 12 }
    },
    auraCx: 232, auraCy: 216, groundY: 408
  };

  /* ------------------------------------------------------------------ *
   * SVG markup
   * ------------------------------------------------------------------ */
  var SVG = [
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 440" width="100%" height="100%" role="img" aria-label="Kriyaba, golden seated yogi">',
    '<defs>',

    /* Body gold: #f7dc8d -> #e3ac33 -> #a8741c */
    '<linearGradient id="rigGold" x1="0" y1="0" x2="0" y2="1">',
    '<stop offset="0" stop-color="#f7dc8d"/>',
    '<stop offset="0.52" stop-color="#e3ac33"/>',
    '<stop offset="1" stop-color="#a8741c"/>',
    '</linearGradient>',
    /* Side-lit body gold (rock pose) */
    '<linearGradient id="rigGoldSide" x1="0" y1="0" x2="1" y2="0">',
    '<stop offset="0" stop-color="#f7dc8d"/>',
    '<stop offset="0.55" stop-color="#e3ac33"/>',
    '<stop offset="1" stop-color="#a8741c"/>',
    '</linearGradient>',
    /* Bright liquid fill: #fff3b0 -> #ffd94d -> #f0a81c */
    '<linearGradient id="rigFillGrad" x1="0" y1="0" x2="0" y2="1">',
    '<stop offset="0" stop-color="#fff3b0"/>',
    '<stop offset="0.5" stop-color="#ffd94d"/>',
    '<stop offset="1" stop-color="#f0a81c"/>',
    '</linearGradient>',
    /* Hair: #3a2617 -> #191007 */
    '<linearGradient id="rigHair" x1="0" y1="0" x2="0" y2="1">',
    '<stop offset="0" stop-color="#3a2617"/>',
    '<stop offset="1" stop-color="#191007"/>',
    '</linearGradient>',
    /* Dhoti: #e8b23a -> #b57f16 */
    '<linearGradient id="rigDhoti" x1="0" y1="0" x2="0" y2="1">',
    '<stop offset="0" stop-color="#e8b23a"/>',
    '<stop offset="1" stop-color="#b57f16"/>',
    '</linearGradient>',
    /* Soft radial glow (body-registered points) */
    '<radialGradient id="rigGlowGrad" cx="0.5" cy="0.5" r="0.5">',
    '<stop offset="0" stop-color="#fffbe0" stop-opacity="0.95"/>',
    '<stop offset="0.35" stop-color="#ffe873" stop-opacity="0.75"/>',
    '<stop offset="0.7" stop-color="#ffc21f" stop-opacity="0.28"/>',
    '<stop offset="1" stop-color="#ffc21f" stop-opacity="0"/>',
    '</radialGradient>',
    '<radialGradient id="rigGlowCore" cx="0.5" cy="0.5" r="0.5">',
    '<stop offset="0" stop-color="#ffffff" stop-opacity="1"/>',
    '<stop offset="0.6" stop-color="#fff3b0" stop-opacity="0.9"/>',
    '<stop offset="1" stop-color="#fff3b0" stop-opacity="0"/>',
    '</radialGradient>',
    /* Aura wash */
    '<radialGradient id="rigAuraGrad" cx="0.5" cy="0.5" r="0.5">',
    '<stop offset="0.62" stop-color="#ffd94d" stop-opacity="0"/>',
    '<stop offset="0.85" stop-color="#ffd94d" stop-opacity="0.16"/>',
    '<stop offset="1" stop-color="#ffd94d" stop-opacity="0"/>',
    '</radialGradient>',

    /* Torso silhouettes double as the fill clips */
    '<clipPath id="rigClipLotus"><path d="M186,134 C196,144 228,150 254,170 C247,218 235,258 230,298 C236,320 242,336 244,350 L156,350 C158,336 164,320 170,298 C165,258 153,218 146,170 C172,150 180,142 186,134 Z"/></clipPath>',
    '<clipPath id="rigClipRock"><path d="M236,168 C252,174 260,196 263,228 C266,268 264,316 252,356 L238,356 C228,330 216,306 218,276 C220,240 226,198 236,168 Z"/></clipPath>',
    '</defs>',

    /* ================================================================ *
     * LOTUS — front-facing figure
     * ================================================================ */
    '<g id="rig-lotus">',

    /* aura rings (behind the figure) */
    '<circle class="rig-aura" cx="200" cy="226" r="148" fill="url(#rigAuraGrad)" stroke="#e3ac33" stroke-width="1.4" opacity="0"/>',
    '<circle class="rig-aura" cx="200" cy="226" r="176" fill="none" stroke="#e3ac33" stroke-width="1" stroke-dasharray="3 7" opacity="0"/>',

    /* ground shadow */
    '<ellipse cx="200" cy="408" rx="140" ry="9" fill="rgba(120,70,10,0.16)"/>',

    /* hair mass behind the torso: crown (200,52) over shoulders to y~216 */
    '<path d="M200,44 C150,44 132,90 138,152 C142,192 136,208 130,222 C148,231 166,221 171,197 L229,197 C234,221 252,231 270,222 C264,208 258,192 262,152 C268,90 250,44 200,44 Z" fill="url(#rigHair)"/>',
    '<path d="M146,120 C144,160 142,190 138,214" fill="none" stroke="#191007" stroke-width="3" stroke-linecap="round" opacity="0.55"/>',
    '<path d="M254,120 C256,160 258,190 262,214" fill="none" stroke="#191007" stroke-width="3" stroke-linecap="round" opacity="0.55"/>',

    /* torso silhouette (also the fill clip) */
    '<path d="M186,134 C196,144 228,150 254,170 C247,218 235,258 230,298 C236,320 242,336 244,350 L156,350 C158,336 164,320 170,298 C165,258 153,218 146,170 C172,150 180,142 186,134 Z" fill="url(#rigGold)"/>',

    /* liquid-gold fill, clipped inside the torso */
    '<g clip-path="url(#rigClipLotus)">',
    '<path class="rig-fill-level" id="rig-fill-lotus" d="" fill="url(#rigFillGrad)"/>','<path class="rig-fill-shimmer" id="rig-shimmer-lotus" d="" fill="rgba(255,248,201,0.55)"/>',
    '<ellipse class="rig-fill-surface" id="rig-surface-lotus" cx="200" cy="350" rx="36" ry="6" fill="#fff8c9" opacity="0"/>',
    /* soft light pooling at the base of the fill */
    '<ellipse cx="200" cy="346" rx="52" ry="12" fill="#fff3b0" opacity="0.35"/>',
    '</g>',

    /* torso shading + anatomy lines over the fill */
    '<path d="M186,134 C196,144 228,150 254,170 C247,218 235,258 230,298 C236,320 242,336 244,350 L156,350 C158,336 164,320 170,298 C165,258 153,218 146,170 C172,150 180,142 186,134 Z" fill="none" stroke="rgba(120,70,10,0.16)" stroke-width="2"/>',
    '<path d="M200,150 L200,286" stroke="rgba(120,70,10,0.07)" stroke-width="2" stroke-linecap="round"/>',
    '<path d="M164,208 C176,220 190,224 198,222" fill="none" stroke="rgba(120,70,10,0.16)" stroke-width="2.4" stroke-linecap="round"/>',
    '<path d="M236,208 C224,220 210,224 202,222" fill="none" stroke="rgba(120,70,10,0.16)" stroke-width="2.4" stroke-linecap="round"/>',
    '<path d="M172,262 C184,268 216,268 228,262" fill="none" stroke="rgba(120,70,10,0.13)" stroke-width="2" stroke-linecap="round"/>',
    '<ellipse cx="200" cy="300" rx="5" ry="3.4" fill="rgba(120,70,10,0.28)"/>',
    /* collarbones + shoulder light */
    '<path d="M172,168 C184,160 194,157 200,157 C206,157 216,160 228,168" fill="none" stroke="rgba(255,248,201,0.55)" stroke-width="3" stroke-linecap="round"/>',

    /* arms: shoulders -> elbows outside the torso -> forearms into the lap */
    '<path d="M252,172 C272,198 281,238 277,272 C273,302 242,328 215,338 L205,321 C231,309 254,292 258,267 C262,238 254,205 239,183 Z" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.6"/>',
    '<path d="M148,172 C128,198 119,238 123,272 C127,302 158,328 185,338 L195,321 C169,309 146,292 142,267 C138,238 146,205 161,183 Z" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.6"/>',

    /* lotus base / crossed legs in dhoti: mound x 66..334, y 348..408 */
    '<path d="M66,408 C68,376 104,350 154,345 L246,345 C296,350 332,376 334,408 Z" fill="url(#rigDhoti)"/>',
    '<path d="M66,408 C78,382 108,366 140,360 C128,380 124,394 126,408 Z" fill="rgba(120,70,10,0.16)"/>',
    '<path d="M334,408 C322,382 292,366 260,360 C272,380 276,394 274,408 Z" fill="rgba(120,70,10,0.16)"/>',
    '<path d="M154,345 L246,345 C240,362 232,372 224,380 L176,380 C168,372 160,362 154,345 Z" fill="rgba(255,243,176,0.35)"/>',
    /* fold curves */
    '<path d="M92,398 C130,384 168,380 200,381 C232,380 270,384 308,398" fill="none" stroke="rgba(120,70,10,0.22)" stroke-width="2.4" stroke-linecap="round"/>',
    '<path d="M108,374 C140,362 172,358 200,359 C228,358 260,362 292,374" fill="none" stroke="rgba(120,70,10,0.18)" stroke-width="2" stroke-linecap="round"/>',
    '<path d="M186,352 C188,362 188,370 186,380" fill="none" stroke="rgba(120,70,10,0.2)" stroke-width="2" stroke-linecap="round"/>',
    '<path d="M214,352 C212,362 212,370 214,380" fill="none" stroke="rgba(120,70,10,0.2)" stroke-width="2" stroke-linecap="round"/>',
    /* feet resting on the opposite thighs */
    '<ellipse cx="146" cy="356" rx="17" ry="7" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.2" transform="rotate(-14 146 356)"/>',
    '<ellipse cx="254" cy="356" rx="17" ry="7" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.2" transform="rotate(14 254 356)"/>',
    /* dhoti waist band */
    '<path d="M158,346 C176,340 224,340 242,346 L242,356 C224,350 176,350 158,356 Z" fill="#b57f16" opacity="0.75"/>',

    /* lap hands (dhyana mudra), hidden while travelling hands are active */
    '<g id="rig-lap-hands">',
    '<ellipse cx="185" cy="339" rx="27" ry="10.5" fill="url(#rigGold)" stroke="rgba(120,70,10,0.2)" stroke-width="1.4" transform="rotate(-8 185 339)"/>',
    '<ellipse cx="215" cy="339" rx="27" ry="10.5" fill="url(#rigGold)" stroke="rgba(120,70,10,0.2)" stroke-width="1.4" transform="rotate(8 215 339)"/>',
    '<path d="M172,334 C182,330 196,329 206,332" fill="none" stroke="rgba(120,70,10,0.25)" stroke-width="1.6" stroke-linecap="round"/>',
    '<path d="M194,345 C204,342 218,342 228,344" fill="none" stroke="rgba(120,70,10,0.25)" stroke-width="1.6" stroke-linecap="round"/>',
    '<ellipse cx="200" cy="330" rx="9" ry="5" fill="url(#rigGold)" stroke="rgba(120,70,10,0.2)" stroke-width="1.2"/>',
    '</g>',

    /* front hair strands framing the face, falling over the shoulders */
    '<path d="M166,58 C156,92 154,140 158,196 C159,208 161,216 164,222 L176,218 C171,180 170,140 174,104 C176,84 174,68 166,58 Z" fill="url(#rigHair)"/>',
    '<path d="M234,58 C244,92 246,140 242,196 C241,208 239,216 236,222 L224,218 C229,180 230,140 226,104 C224,84 226,68 234,58 Z" fill="url(#rigHair)"/>',

    /* head group — tilts around the neck (200,132) */
    /* neck first (behind the chin, so no block under the jaw) */
    '<path d="M186,128 L214,128 L212,146 C206,150 194,150 188,146 Z" fill="url(#rigGold)"/>',
    '<g id="rig-head" class="rig-head">',
    '<ellipse cx="162" cy="97" rx="7.5" ry="11" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.2"/>',
    '<ellipse cx="238" cy="97" rx="7.5" ry="11" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.2"/>',
    '<ellipse cx="200" cy="94" rx="37" ry="44" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.6"/>',
    /* hair cap */
    '<path d="M163,92 C159,48 178,32 200,32 C222,32 241,48 237,92 C231,64 218,52 200,52 C182,52 169,64 163,92 Z" fill="url(#rigHair)"/>',
    '<path d="M200,52 C200,60 200,66 200,72" stroke="#191007" stroke-width="2" stroke-linecap="round" opacity="0.6"/>',
    /* brows */
    '<path d="M174,85 Q186,80 197,85" fill="none" stroke="#3a2617" stroke-width="2.6" stroke-linecap="round"/>',
    '<path d="M203,85 Q214,80 226,85" fill="none" stroke="#3a2617" stroke-width="2.6" stroke-linecap="round"/>',
    /* closed eyes: gentle downward arcs */
    '<path d="M175,99 Q186,105 197,99" fill="none" stroke="#3a2617" stroke-width="2.6" stroke-linecap="round"/>',
    '<path d="M203,99 Q214,105 225,99" fill="none" stroke="#3a2617" stroke-width="2.6" stroke-linecap="round"/>',
    /* nose */
    '<path d="M200,100 L197.5,114 Q200,118 205,115.5" fill="none" stroke="rgba(120,70,10,0.4)" stroke-width="2" stroke-linecap="round"/>',
    /* serene closed mouth */
    '<path d="M188,124 Q200,129.5 212,124" fill="none" stroke="#8a5a1d" stroke-width="2.4" stroke-linecap="round"/>',
    /* soft cheek light */
    '<ellipse cx="178" cy="112" rx="8" ry="5" fill="#fff3b0" opacity="0.35"/>',
    '<ellipse cx="222" cy="112" rx="8" ry="5" fill="#fff3b0" opacity="0.35"/>',
    '</g>',

    /* body-registered glow points (lotus) */
    '<circle class="rig-glow" data-point="crown" cx="200" cy="26" r="30" fill="url(#rigGlowGrad)" opacity="0"/>',
    '<circle class="rig-glow" data-point="crown" cx="200" cy="26" r="11" fill="url(#rigGlowCore)" opacity="0"/>',
    '<circle class="rig-glow" data-point="heart" cx="200" cy="206" r="34" fill="url(#rigGlowGrad)" opacity="0"/>',
    '<circle class="rig-glow" data-point="heart" cx="200" cy="206" r="12" fill="url(#rigGlowCore)" opacity="0"/>',
    '<circle class="rig-glow" data-point="navel" cx="200" cy="300" r="28" fill="url(#rigGlowGrad)" opacity="0"/>',
    '<circle class="rig-glow" data-point="navel" cx="200" cy="300" r="10" fill="url(#rigGlowCore)" opacity="0"/>',

    /* travelling Antar Naad hands: navel (y 316) -> brow (y 120) */
    '<g id="rig-hands" style="display:none">',
    '<ellipse cx="0" cy="6" rx="26" ry="20" fill="url(#rigGlowGrad)" opacity="0.45"/>',
    '<g id="rig-hand-l">',
    '<path d="M-1,20 C-17,8 -20,-14 -10,-32 C-5,-40 -1,-44 -1,-48 C1,-42 2,-34 1,-24 C0,-8 0,8 -1,20 Z" fill="url(#rigGold)" stroke="rgba(120,70,10,0.25)" stroke-width="1.4"/>',
    '<path d="M-6,-26 C-7,-12 -7,2 -6,14" fill="none" stroke="rgba(120,70,10,0.22)" stroke-width="1.3" stroke-linecap="round"/>',
    '</g>',
    '<g id="rig-hand-r">',
    '<path d="M1,20 C17,8 20,-14 10,-32 C5,-40 1,-44 1,-48 C-1,-42 -2,-34 -1,-24 C0,-8 0,8 1,20 Z" fill="url(#rigGold)" stroke="rgba(120,70,10,0.25)" stroke-width="1.4"/>',
    '<path d="M6,-26 C7,-12 7,2 6,14" fill="none" stroke="rgba(120,70,10,0.22)" stroke-width="1.3" stroke-linecap="round"/>',
    '</g>',
    '</g>',

    '</g>', /* /rig-lotus */

    /* ================================================================ *
     * ROCK — side profile facing LEFT (Sat Kriya seat)
     * ================================================================ */
    '<g id="rig-rock" style="display:none">',

    /* aura rings (behind the figure) */
    '<circle class="rig-aura" cx="232" cy="216" r="148" fill="url(#rigAuraGrad)" stroke="#e3ac33" stroke-width="1.4" opacity="0"/>',
    '<circle class="rig-aura" cx="232" cy="216" r="176" fill="none" stroke="#e3ac33" stroke-width="1" stroke-dasharray="3 7" opacity="0"/>',

    /* ground shadow */
    '<ellipse cx="212" cy="408" rx="92" ry="8" fill="rgba(120,70,10,0.16)"/>',

    /* shins flat on the ground, knees front-left, feet/toes back-right */
    '<path d="M150,386 C170,380 220,380 252,384 L272,388 C280,390 282,398 276,404 C270,409 258,408 246,408 L158,408 C148,408 142,392 150,386 Z" fill="url(#rigDhoti)"/>',
    '<ellipse cx="274" cy="397" rx="13" ry="7.5" fill="url(#rigGold)" stroke="rgba(120,70,10,0.16)" stroke-width="1.2"/>',
    '<path d="M158,394 C190,390 226,390 258,394" fill="none" stroke="rgba(120,70,10,0.2)" stroke-width="2" stroke-linecap="round"/>',
    /* buttocks resting on the heels */
    '<path d="M222,366 C224,346 240,334 254,338 C268,342 276,356 272,372 C268,386 252,392 238,388 C226,384 220,378 222,366 Z" fill="url(#rigDhoti)"/>',
    /* thighs: knee (158,382) rising back to hip (250,356) */
    '<path d="M158,382 C182,360 218,350 250,356 C258,366 254,382 238,388 C214,394 182,394 168,392 C156,390 151,388 158,382 Z" fill="url(#rigDhoti)"/>',
    '<path d="M172,380 C196,366 222,360 242,361" fill="none" stroke="rgba(120,70,10,0.2)" stroke-width="2.2" stroke-linecap="round"/>',

    /* torso silhouette (also the fill clip): hip (250,356) -> shoulder (236,168) */
    '<path d="M236,168 C252,174 260,196 263,228 C266,268 264,316 252,356 L238,356 C228,330 216,306 218,276 C220,240 226,198 236,168 Z" fill="url(#rigGoldSide)"/>',

    /* liquid-gold fill, clipped inside the rock torso */
    '<g clip-path="url(#rigClipRock)">',
    '<path class="rig-fill-level" id="rig-fill-rock" d="" fill="url(#rigFillGrad)"/>','<path class="rig-fill-shimmer" id="rig-shimmer-rock" d="" fill="rgba(255,248,201,0.55)"/>',
    '<ellipse class="rig-fill-surface" id="rig-surface-rock" cx="240" cy="356" rx="22" ry="4.6" fill="#fff8c9" opacity="0"/>',
    '<ellipse cx="240" cy="352" rx="30" ry="10" fill="#fff3b0" opacity="0.35"/>',
    '</g>',

    /* pulseable belly overlay on the belly edge (Sat Kriya navel pump) */
    '<g id="rig-belly">',
    '<path d="M240,356 C229,331 216,307 218,277 C219,258 222,240 227,222 C237,258 240,308 240,356 Z" fill="url(#rigGoldSide)" stroke="rgba(120,70,10,0.14)" stroke-width="1.2"/>',
    '<ellipse cx="218" cy="300" rx="4.4" ry="3" fill="rgba(120,70,10,0.3)"/>',
    '</g>',

    /* torso outline + back shading */
    '<path d="M236,168 C252,174 260,196 263,228 C266,268 264,316 252,356" fill="none" stroke="rgba(120,70,10,0.2)" stroke-width="2" stroke-linecap="round"/>',
    '<path d="M252,196 C258,230 259,272 254,314" fill="none" stroke="rgba(255,248,201,0.4)" stroke-width="3" stroke-linecap="round"/>',

    /* hair mass behind the head (right side), falling to y~250 */
    '<path d="M228,62 C256,64 268,92 266,140 C265,182 269,216 276,252 L244,252 C251,214 249,178 247,146 C245,110 240,82 228,62 Z" fill="url(#rigHair)"/>',
    '<path d="M256,120 C257,160 259,204 264,240" fill="none" stroke="#191007" stroke-width="3" stroke-linecap="round" opacity="0.5"/>',

    /* head in profile at (230,116), face looking left */
    '<path d="M246,72 C228,67 211,81 209,101 C208,109 202,115 201,121 C205,125 207,127 206,132 C209,136 208,141 205,145 C209,152 213,158 222,161 C235,164 247,156 251,139 C255,116 255,86 246,72 Z" fill="url(#rigGoldSide)" stroke="rgba(120,70,10,0.16)" stroke-width="1.6"/>',
    '<path d="M222,66 C238,58 252,66 256,84 C248,72 236,68 222,66 Z" fill="url(#rigHair)"/>',
    '<ellipse cx="237" cy="117" rx="6" ry="9" fill="url(#rigGoldSide)" stroke="rgba(120,70,10,0.16)" stroke-width="1.1"/>',
    /* closed eye + brow in profile */
    '<path d="M213,106 Q219,110 225,106" fill="none" stroke="#3a2617" stroke-width="2.4" stroke-linecap="round"/>',
    '<path d="M213,96 Q219,92 226,95" fill="none" stroke="#3a2617" stroke-width="2.4" stroke-linecap="round"/>',
    /* lips hint on the profile edge */
    '<path d="M205,145 C208,147 211,147 213,146" fill="none" stroke="#8a5a1d" stroke-width="2" stroke-linecap="round"/>',

    /* arms overhead: one merged shape hugging the head, hands interlaced
       at (224,36), index fingers pointing up to (224,10) */
    '<path d="M236,168 C224,146 215,116 215,84 C215,62 217,48 220,38 L221.5,12 L224,8 L226.5,12 L228,38 C231,48 233,62 233,84 C233,116 240,144 250,164 C246,172 240,174 236,168 Z" fill="url(#rigGoldSide)" stroke="rgba(120,70,10,0.18)" stroke-width="1.6"/>',
    /* interlace notch + finger seams */
    '<path d="M217,52 C221,47 227,47 231,52" fill="none" stroke="rgba(120,70,10,0.3)" stroke-width="1.8" stroke-linecap="round"/>',
    '<path d="M216,66 C220,62 228,62 232,66" fill="none" stroke="rgba(120,70,10,0.22)" stroke-width="1.6" stroke-linecap="round"/>',
    '<path d="M224,38 L224,20" stroke="rgba(120,70,10,0.3)" stroke-width="1.6" stroke-linecap="round"/>',
    /* second arm hint behind */
    '<path d="M250,164 C242,140 238,112 239,84" fill="none" stroke="rgba(120,70,10,0.2)" stroke-width="2.4" stroke-linecap="round"/>',

    /* body-registered glow points (rock) */
    '<circle class="rig-glow" data-point="fingertip" cx="224" cy="12" r="24" fill="url(#rigGlowGrad)" opacity="0"/>',
    '<circle class="rig-glow" data-point="fingertip" cx="224" cy="12" r="9" fill="url(#rigGlowCore)" opacity="0"/>',
    '<circle class="rig-glow" data-point="crown" cx="230" cy="70" r="28" fill="url(#rigGlowGrad)" opacity="0"/>',
    '<circle class="rig-glow" data-point="crown" cx="230" cy="70" r="10" fill="url(#rigGlowCore)" opacity="0"/>',
    '<circle class="rig-glow" data-point="heart" cx="238" cy="208" r="30" fill="url(#rigGlowGrad)" opacity="0"/>',
    '<circle class="rig-glow" data-point="heart" cx="238" cy="208" r="11" fill="url(#rigGlowCore)" opacity="0"/>',
    '<circle class="rig-glow" data-point="navel" cx="228" cy="300" r="26" fill="url(#rigGlowGrad)" opacity="0"/>',
    '<circle class="rig-glow" data-point="navel" cx="228" cy="300" r="9" fill="url(#rigGlowCore)" opacity="0"/>',

    '</g>', /* /rig-rock */
    '</svg>'
  ].join('');

  /* ------------------------------------------------------------------ *
   * State
   * ------------------------------------------------------------------ */
  var state = {
    pose: 'lotus',
    fill: 0,
    breath: { fullness: 0, airflow: 0 },
    glows: { navel: 0, heart: 0, crown: 0, fingertip: 0 },
    handsT: null,
    handsOpen: 0,
    tilt: 0,
    pulse: 0,
    aura: 0
  };
  var root = null;   /* mounted container element */
  var nodes = null;  /* cached node refs */

  function clamp01(v) {
    v = Number(v);
    if (!isFinite(v)) return 0;
    return v < 0 ? 0 : (v > 1 ? 1 : v);
  }

  function cacheNodes() {
    if (!root) { nodes = null; return; }
    nodes = {
      lotus: root.querySelector('#rig-lotus'),
      rock: root.querySelector('#rig-rock'),
      fillLotus: root.querySelector('#rig-fill-lotus'),
      fillRock: root.querySelector('#rig-fill-rock'),
      surfLotus: root.querySelector('#rig-surface-lotus'),
      surfRock: root.querySelector('#rig-surface-rock'),
      shimLotus: root.querySelector('#rig-shimmer-lotus'),
      shimRock: root.querySelector('#rig-shimmer-rock'),
      head: root.querySelector('#rig-head'),
      hands: root.querySelector('#rig-hands'),
      handL: root.querySelector('#rig-hand-l'),
      handR: root.querySelector('#rig-hand-r'),
      lapHands: root.querySelector('#rig-lap-hands'),
      belly: root.querySelector('#rig-belly')
    };
  }

  function poseGroup() {
    if (!nodes) return null;
    return state.pose === 'rock' ? nodes.rock : nodes.lotus;
  }

  /* ------------------------------------------------------------------ *
   * Appliers (no-ops until mounted; state is replayed on mount)
   * ------------------------------------------------------------------ */
  function applyPose() {
    if (!nodes) return;
    nodes.lotus.style.display = state.pose === 'lotus' ? '' : 'none';
    nodes.rock.style.display = state.pose === 'rock' ? '' : 'none';
    applyFill();
    applyGlows();
    applyAura();
    applyBreath();
  }

  /* v0.3.0: Babaji breathes — the whole figure rises with the breath.
   * Scale about the ground line (base stays rooted, chest and head
   * lift), plus a breath of upward drift. Reduced motion: still. */
  function applyBreath() {
    var group = poseGroup();
    if (!group) return;
    var reduced = !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
    var f = reduced ? 0 : clamp01(state.breath.fullness);
    var cfg = state.pose === 'rock' ? ROCK : LOTUS;
    var sx = 1 + 0.028 * f, sy = 1 + 0.045 * f;
    group.setAttribute('transform',
      'translate(' + cfg.auraCx + ' ' + cfg.groundY + ') scale(' + sx.toFixed(4) + ' ' + sy.toFixed(4) +
      ') translate(' + (-cfg.auraCx) + ' ' + (-cfg.groundY) + ') translate(0 ' + (-5 * f).toFixed(2) + ')');
    applyTilt();
    applyGlows();
  }

  /* Demoted (v0.3.0): no liquid fill — only a whisper of spine light
   * near a completely full breath. */
  function applyFill() {
    if (!nodes) return;
    var v = state.fill;
    var cfg, rect, surf;
    if (state.pose === 'rock') {
      cfg = ROCK; rect = nodes.fillRock; surf = nodes.surfRock;
    } else {
      cfg = LOTUS; rect = nodes.fillLotus; surf = nodes.surfLotus;
    }
    if (!rect || !surf) return;
    var span = cfg.fillBottom - cfg.fillTop;
    var y = cfg.fillBottom - v * span;
    var peak = Math.max(0, (v - 0.75) / 0.25);
    var x0 = cfg.fillCx - 6, x1 = cfg.fillCx + 6;
    var d = 'M' + x0 + ',' + cfg.fillBottom + ' L' + x0 + ',' + y.toFixed(1) +
      ' L' + x1 + ',' + y.toFixed(1) + ' L' + x1 + ',' + cfg.fillBottom + ' Z';
    rect.setAttribute('d', peak > 0.02 ? d : '');
    rect.setAttribute('opacity', (0.22 * peak).toFixed(3));
    var shim = state.pose === 'rock' ? nodes.shimRock : nodes.shimLotus;
    if (shim) { shim.setAttribute('d', ''); shim.setAttribute('opacity', '0'); }
    surf.setAttribute('opacity', '0');
  }

  function applyGlows() {
    var group = poseGroup();
    if (!group) return;
    var circles = group.querySelectorAll('.rig-glow');
    for (var i = 0; i < circles.length; i++) {
      var name = circles[i].getAttribute('data-point');
      var v = clamp01(state.glows[name] || 0);
      circles[i].setAttribute('opacity', v.toFixed(3));
      /* The heart glow widens as the chest fills with breath. */
      if (name === 'heart') {
        var base = parseFloat(circles[i].getAttribute('data-base-r') || circles[i].getAttribute('r'));
        if (!circles[i].getAttribute('data-base-r')) circles[i].setAttribute('data-base-r', base);
        circles[i].setAttribute('r', (base * (0.8 + 0.5 * clamp01(state.breath.fullness))).toFixed(2));
      }
    }
  }

  function applyHands() {
    if (!nodes || !nodes.hands) return;
    if (state.handsT === null || state.handsT === undefined) {
      nodes.hands.style.display = 'none';
      if (nodes.lapHands) nodes.lapHands.style.display = '';
      return;
    }
    var t = clamp01(state.handsT);
    var y = 316 + (120 - 316) * t; /* navel 316 -> brow 120, centre line x=200 */
    nodes.hands.style.display = '';
    nodes.hands.setAttribute('transform', 'translate(200 ' + y.toFixed(2) + ') scale(0.88)');
    if (nodes.lapHands) nodes.lapHands.style.display = 'none';
    var openDeg = clamp01(state.handsOpen) * 30;
    if (nodes.handL) nodes.handL.setAttribute('transform', 'rotate(' + (-openDeg).toFixed(2) + ' 0 18)');
    if (nodes.handR) nodes.handR.setAttribute('transform', 'rotate(' + openDeg.toFixed(2) + ' 0 18)');
  }

  function applyTilt() {
    if (!nodes || !nodes.head) return;
    var deg = Number(state.tilt) || 0;
    var reduced = !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
    var lift = reduced ? 0 : -3 * clamp01(state.breath.fullness);
    nodes.head.setAttribute('transform',
      'translate(0 ' + lift.toFixed(2) + ') rotate(' + deg.toFixed(2) + ' 200 132)');
  }

  function applyPulse() {
    if (!nodes || !nodes.belly) return;
    var sx = 1 + clamp01(state.pulse) * 0.06; /* scaleX 1 .. 1.06 around the navel */
    nodes.belly.setAttribute('transform',
      'translate(214 300) scale(' + sx.toFixed(4) + ' 1) translate(-214 -300)');
  }

  function applyAura() {
    var group = poseGroup();
    if (!group) return;
    var cfg = state.pose === 'rock' ? ROCK : LOTUS;
    var rings = group.querySelectorAll('.rig-aura');
    var s = 1 + state.aura * 0.05 + clamp01(state.breath.fullness) * 0.04; /* aura breathes too */
    for (var i = 0; i < rings.length; i++) {
      rings[i].setAttribute('opacity', (state.aura * 0.55).toFixed(3));
      rings[i].setAttribute('transform',
        'translate(' + cfg.auraCx + ' ' + cfg.auraCy + ') scale(' + s.toFixed(4) +
        ') translate(' + (-cfg.auraCx) + ' ' + (-cfg.auraCy) + ')');
    }
  }

  function applyAll() {
    applyPose();
    applyHands();
    applyTilt();
    applyPulse();
    applyBreath();
  }

  /* ------------------------------------------------------------------ *
   * Public API
   * ------------------------------------------------------------------ */
  var Rig = {
    svgString: function () { return SVG; },

    mount: function (el) {
      if (!el) return;
      root = el;
      el.innerHTML = SVG;
      cacheNodes();
      applyAll();
    },

    setPose: function (pose) {
      state.pose = pose === 'rock' ? 'rock' : 'lotus';
      applyPose();
    },

    setFill: function (v) {
      state.fill = clamp01(v);
      applyFill();
    },

    setBreath: function (fullness, airflow) {
      state.breath.fullness = clamp01(fullness);
      var a = Number(airflow) || 0;
      state.breath.airflow = a < -1 ? -1 : (a > 1 ? 1 : a);
      applyBreath();
    },

    setGlow: function (name, v) {
      if (!(name in state.glows)) return;
      state.glows[name] = clamp01(v);
      applyGlows();
    },

    setHands: function (t, open) {
      if (t === null || t === undefined) {
        state.handsT = null;
        state.handsOpen = 0;
      } else {
        state.handsT = clamp01(t);
        state.handsOpen = clamp01(open || 0);
      }
      applyHands();
    },

    setTilt: function (deg) {
      state.tilt = Number(deg) || 0;
      applyTilt();
    },

    setPulse: function (s) {
      state.pulse = clamp01(s);
      applyPulse();
    },

    setAura: function (v) {
      state.aura = clamp01(v);
      applyAura();
    },

    anchors: function () {
      var a = (state.pose === 'rock' ? ROCK : LOTUS).anchors;
      return {
        navel: { x: a.navel.x / 400, y: a.navel.y / 440 },
        heart: { x: a.heart.x / 400, y: a.heart.y / 440 },
        crown: { x: a.crown.x / 400, y: a.crown.y / 440 },
        nose: { x: a.nose.x / 400, y: a.nose.y / 440 }
      };
    },

    reset: function () {
      state.fill = 0;
      state.breath = { fullness: 0, airflow: 0 };
      state.glows = { navel: 0, heart: 0, crown: 0, fingertip: 0 };
      state.handsT = null;
      state.handsOpen = 0;
      state.tilt = 0;
      state.pulse = 0;
      state.aura = 0;
      state.pose = 'lotus';
      applyAll();
    }
  };

  window.Rig = Rig;
})();
