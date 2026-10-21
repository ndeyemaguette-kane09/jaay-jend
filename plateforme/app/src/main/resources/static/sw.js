const VERSION = 'jaay-jend-v2-6';
const PAGES = 'jaay-jend-pages';
const RESSOURCES = [
  '/style.css',
  '/app.js',
  '/envois.js',
  '/preuve.js',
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
      .then((cles) => Promise.all(cles.filter((cle) => cle !== VERSION && cle !== PAGES).map((cle) => caches.delete(cle))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (evenement) => {
  const requete = evenement.request;
  if (requete.method !== 'GET') return;
  const url = new URL(requete.url);
  if (url.origin !== self.location.origin) return;

  if (requete.mode === 'navigate' && url.pathname.startsWith('/livraisons')) {
    evenement.respondWith(
      fetch(requete)
        .then((reponse) => {
          if (reponse.ok && !reponse.redirected) {
            const copie = reponse.clone();
            caches.open(PAGES).then((cache) => cache.put(url.pathname, copie));
          }
          return reponse;
        })
        .catch(() => caches.open(PAGES)
          .then((cache) => cache.match(url.pathname))
          .then((enCache) => enCache || caches.match('/hors-ligne.html')))
    );
    return;
  }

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

self.addEventListener('message', (evenement) => {
  if (evenement.data === 'oublier-pages') {
    evenement.waitUntil(caches.delete(PAGES));
  }
});

self.addEventListener('push', (evenement) => {
  let donnees = {};
  try { donnees = evenement.data ? evenement.data.json() : {}; } catch (e) { donnees = {}; }
  evenement.waitUntil(self.registration.showNotification(donnees.titre || 'Jaay-Jënd', {
    body: donnees.texte || '',
    icon: '/icones/icone-192.png',
    badge: '/icones/icone-192.png',
    lang: 'fr',
    data: { lien: donnees.lien || '/notifications' }
  }));
});

self.addEventListener('notificationclick', (evenement) => {
  evenement.notification.close();
  const lien = new URL((evenement.notification.data && evenement.notification.data.lien) || '/notifications',
    self.location.origin);
  if (lien.origin !== self.location.origin) return;
  evenement.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((fenetres) => {
      for (const fenetre of fenetres) {
        if ('navigate' in fenetre && 'focus' in fenetre) {
          return fenetre.navigate(lien.href).then((ouverte) => (ouverte || fenetre).focus());
        }
      }
      return self.clients.openWindow(lien.href);
    })
  );
});
