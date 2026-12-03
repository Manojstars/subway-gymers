/* Kriya Breathing — custom SVG icon set (U6: replaces all Unicode glyph icons).
   Line icons, 24x24, stroke currentColor. Injected as a hidden sprite;
   use icon('flame') -> <svg class="ic"><use href="#i-flame"/></svg>. */
'use strict';
const ICON_PATHS = {
  /* techniques */
  sitali: '<path d="M12 3v18M5.2 7.5l13.6 9M18.8 7.5l-13.6 9M12 3l-2 2.2M12 3l2 2.2M12 21l-2-2.2M12 21l2-2.2M5.2 7.5l2.9.4M5.2 7.5l.4 2.9M18.8 16.5l-2.9-.4M18.8 16.5l-.4-2.9M18.8 7.5l-2.9.4M18.8 7.5l-.4 2.9M5.2 16.5l2.9-.4M5.2 16.5l.4-2.9"/>',
  segmented: '<path d="M4 20h4v-5H4zM10 20h4V9h-4zM16 20h4V4h-4z"/>',
  eightstroke: '<path d="M3 21h3.4v-3.4H9.8V14.2h3.4V10.8h3.4V7.4H20V4"/><circle cx="6.5" cy="14.8" r="1.6" fill="currentColor" stroke="none"/>',
  antarnaad: '<path d="M19.5 15.5A8.5 8.5 0 1 1 8.5 4.5a7 7 0 0 0 11 11z"/>',
  satkriya: '<circle cx="12" cy="12" r="4.2"/><path d="M12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.2 5.2l1.7 1.7M17.1 17.1l1.7 1.7M18.8 5.2l-1.7 1.7M6.9 17.1l-1.7 1.7"/>',
  oneminute: '<circle cx="12" cy="12" r="8.6"/><circle cx="12" cy="12" r="1.4" fill="currentColor" stroke="none"/><path d="M12 3.4a8.6 8.6 0 0 1 7.4 4.4"/>',
  breathoffire: '<path d="M12 3.2c.6 3.4-1.8 5-3.2 6.8C7.3 11.9 6.4 13.6 6.4 15.6a5.6 5.6 0 0 0 11.2 0c0-1.5-.5-2.7-1.2-4-.5 1-1.2 1.7-2.1 2.1.3-2.9-.6-7.4-2.3-10.5z"/>',
  hongsau: '<path d="M2.5 9.5c2.6-3 5.2-3 7.8 0s5.2 3 7.8 0 2.4-2.4 3.4-1.4M2.5 15.5c2.6-3 5.2-3 7.8 0s5.2 3 7.8 0 2.4-2.4 3.4-1.4"/>',
  lotus: '<path d="M12 19.5c-4.4 0-7.4-2.4-8.6-6.1 2.9-.3 5.4.7 7 2.7-.6-3.3.1-6.6 1.6-9.1 1.5 2.5 2.2 5.8 1.6 9.1 1.6-2 4.1-3 7-2.7-1.2 3.7-4.2 6.1-8.6 6.1z"/>',
  spine: '<path d="M12 3v18M12 6.5l3 2.7-3 2.7-3-2.7zM12 14.5l2.2 2-2.2 2-2.2-2z"/>',
  mahamudra: '<path d="M12 4.5L21 19.5H3z"/><circle cx="12" cy="15.4" r="1.3" fill="currentColor" stroke="none"/>',
  navikriya: '<circle cx="12" cy="12" r="2"/><path d="M12 10V4.8M13.7 10.9l4.5-2.6M13.7 13.1l4.5 2.6M12 14v5.2M10.3 13.1l-4.5 2.6M10.3 10.9L5.8 8.3"/>',
  jyotimudra: '<path d="M2.8 12S6 5.8 12 5.8 21.2 12 21.2 12 18 18.2 12 18.2 2.8 12 2.8 12z"/><circle cx="12" cy="12" r="3"/>',
  /* ui */
  lock: '<rect x="5.5" y="10.5" width="13" height="9.5" rx="2"/><path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5"/><circle cx="12" cy="15.2" r="1.3" fill="currentColor" stroke="none"/>',
  warn: '<path d="M12 4L21.5 20h-19z"/><path d="M12 10v4.4"/><circle cx="12" cy="17.2" r=".9" fill="currentColor" stroke="none"/>',
  bell: '<path d="M6 16.5v-5.5a6 6 0 0 1 12 0v5.5l1.4 2.7H4.6z"/><path d="M10 21.5a2.1 2.1 0 0 0 4 0"/>',
  belloff: '<path d="M6 16.5v-5.5a6 6 0 0 1 9.7-4.5M18 13.6v2.9l1.4 2.7H11"/><path d="M4 4l16 16"/>',
  mic: '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5.5 11.5a6.5 6.5 0 0 0 13 0M12 18v3.2"/>',
  micoff: '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5.5 11.5a6.5 6.5 0 0 0 10.8 4.9M12 18v3.2M4 4l16 16"/>',
  pause: '<path d="M8.5 5.5v13M15.5 5.5v13" stroke-width="3.2"/>',
  play: '<path d="M8 5.2v13.6L18.5 12z" fill="currentColor" stroke="none"/>',
  back: '<path d="M14.5 5.5L8 12l6.5 6.5"/>',
  close: '<path d="M6 6l12 12M18 6L6 18"/>',
  check: '<path d="M4.5 12.5l5 5L19.5 7"/>',
  moon: '<path d="M19.5 15.5A8.5 8.5 0 1 1 8.5 4.5a7 7 0 0 0 11 11z"/>',
  sparkle: '<path d="M12 3l1.8 6.2L20 11l-6.2 1.8L12 19l-1.8-6.2L4 11l6.2-1.8z"/>'
};
function icon(name, cls){
  return `<svg class="ic ${cls||''}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><use href="#i-${name}"></use></svg>`;
}
(function injectSprite(){
  const svg = document.createElementNS('http://www.w3.org/2000/svg','svg');
  svg.setAttribute('width','0'); svg.setAttribute('height','0');
  svg.style.position='absolute'; svg.setAttribute('aria-hidden','true');
  svg.innerHTML = Object.entries(ICON_PATHS).map(([k,v])=>`<symbol id="i-${k}" viewBox="0 0 24 24">${v}</symbol>`).join('');
  document.body.appendChild(svg);
})();
