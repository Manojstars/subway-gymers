/* Kriya Breathing — service worker (offline after first load) */
const CACHE = 'kriya-breathing-v23'; // production-32: debounce, lazy/defer, breaker, timeouts
const ASSETS = ['./', './index.html', './privacy.html', './styles.css', './fonts.css', './app.js', './world-chanting.js', './icons.js', './rig.js', './assets-data.js', './assets-data-2.js', './learn-data.js', './kb-data.js',
  './manifest.webmanifest', './icon.svg', './yogi-icon.svg'];
self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(ASSETS)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET') return;
  e.respondWith(
    caches.match(e.request, { ignoreSearch: true }).then(hit => hit || fetch(e.request).then(res => {
      // Only cache same-origin successful responses — never cross-origin
      // (GIS/avatar) or error pages, so fixes cannot be masked by cache.
      if (res.ok && new URL(e.request.url).origin === self.location.origin) {
        const copy = res.clone();
        caches.open(CACHE).then(c => c.put(e.request, copy)).catch(() => {});
      }
      return res;
    }).catch(() => e.request.mode === 'navigate' ? caches.match('./index.html') : Response.error()))
  );
});
