const VERSION = 'jaay-jend-v2-4';
const RESSOURCES = [
  '/style.css',
  '/app.js',
  '/htmx.min.js',
  '/hors-ligne.html',
  '/manifest.json',
  '/icones/favicon.png',
  '/images/logo.png',
  '/images/embleme.png',
  '/icones/icone-192.png',
  '/icones/icone-512.png'
];

self.addEventListener('install', (evenement) => {
  evenement.waitUntil(caches.open(VERSION).then((cache) => cache.addAll(RESSOURCES)));
  self.skipWaiting();
});

self.addEventListener('activate', (evenement) => {
  evenement.waitUntil(
    caches.keys()
      .then((cles) => Promise.all(cles.filter((cle) => cle !== VERSION).map((cle) => caches.delete(cle))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (evenement) => {
  const requete = evenement.request;
  if (requete.method !== 'GET') return;
  const url = new URL(requete.url);
  if (url.origin !== self.location.origin) return;

  if (requete.mode === 'navigate') {
    evenement.respondWith(fetch(requete).catch(() => caches.match('/hors-ligne.html')));
    return;
  }

  if (RESSOURCES.includes(url.pathname) || url.pathname.startsWith('/icones/') || url.pathname.startsWith('/images/')) {
    evenement.respondWith(
      caches.open(VERSION).then((cache) =>
        cache.match(requete).then((enCache) => {
          const reseau = fetch(requete)
            .then((reponse) => {
              if (reponse.ok) cache.put(requete, reponse.clone());
              return reponse;
            })
            .catch(() => enCache);
          return enCache || reseau;
        })
      )
    );
  }
});
