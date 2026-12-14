/* Kriya Breathing — service worker (offline after first load) */
const CACHE = 'kriya-breathing-v13'; // v0.5.0: Breathe/Learn/Connect + welcome flow
const ASSETS = ['./', './index.html', './privacy.html', './styles.css', './fonts.css', './app.js', './icons.js', './rig.js', './assets-data.js', './learn-data.js', './kb-data.js',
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
      const copy = res.clone();
      caches.open(CACHE).then(c => c.put(e.request, copy)).catch(() => {});
      return res;
    }).catch(() => caches.match('./index.html')))
  );
});
