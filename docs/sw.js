const CACHE_NAME = 'olympus-odyssey-pwa-v14';

const PRECACHE_URLS = [
  './',
  './index.html',
  './styles.css?v=14',
  './audio.js?v=14',
  './cards.js?v=14',
  './app.js?v=14',
  './manifest.webmanifest?v=14',
  './assets/apple-touch-icon.png',
  './assets/icon-192.png',
  './assets/icon-512.png',
  './assets/icon.webp',
  './assets/title_image.webp',
  './assets/game_background.webp',
  './assets/card_back.webp',
  './assets/card_alexiores.webp',
  './assets/card_anicetus.webp',
  './assets/card_aphrodite.webp',
  './assets/card_apollo.webp',
  './assets/card_ares.webp',
  './assets/card_artemis.webp',
  './assets/card_athena.webp',
  './assets/card_brontomelos.webp',
  './assets/card_eros.webp',
  './assets/card_hades.webp',
  './assets/card_hephaestus.webp',
  './assets/card_hercules.webp',
  './assets/card_hermes.webp',
  './assets/card_koalemos.webp',
  './assets/card_poseidon.webp',
  './assets/card_python.webp',
  './assets/card_zeus.webp'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_URLS))
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter((key) => key !== CACHE_NAME)
          .map((key) => caches.delete(key))
      )
    )
  );
  self.clients.claim();
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;

  const url = new URL(event.request.url);
  const isImage =
    url.pathname.endsWith('.webp') ||
    url.pathname.endsWith('.png') ||
    url.pathname.endsWith('.jpg');

  if (isImage) {
    // Cache-first for static artwork
    event.respondWith(
      caches.match(event.request).then((cached) => {
        if (cached) return cached;
        return fetch(event.request).then((response) => {
          if (response && response.status === 200) {
            const copy = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
          }
          return response;
        });
      })
    );
    return;
  }

  // Network-first (falling back to cache offline) for HTML, JS, CSS & manifest
  event.respondWith(
    fetch(event.request)
      .then((response) => {
        if (response && response.status === 200) {
          const copy = response.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
        }
        return response;
      })
      .catch(() => caches.match(event.request))
  );
});
