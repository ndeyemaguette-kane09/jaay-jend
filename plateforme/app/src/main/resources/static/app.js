function ajusterContenant(select) {
  const choix = select.selectedOptions[0];
  const formulaire = select.form;
  const poids = formulaire.querySelector('[data-poids]');
  if (poids) {
    poids.hidden = choix.dataset.fixe === 'oui';
    const libelle = poids.querySelector('[data-libelle-poids]');
    if (libelle) libelle.textContent = 'Poids d\'' + choix.dataset.indefini + ' ' + choix.dataset.singulier + ', en kilos';
  }
  const prix = formulaire.querySelector('[data-libelle-prix]');
  if (prix) prix.textContent = prix.dataset.debut + ' ' + choix.dataset.indefini + ' ' + choix.dataset.singulier + ', en francs';
}

document.addEventListener('click', (evenement) => {
  if (evenement.target.closest('[data-imprimer]')) window.print();
});

document.addEventListener('submit', (evenement) => {
  if (evenement.target.matches('form.deconnexion, form[action$="/deconnexion"]')
      && navigator.serviceWorker && navigator.serviceWorker.controller) {
    navigator.serviceWorker.controller.postMessage('oublier-pages');
    navigator.serviceWorker.ready
      .then((enregistrement) => enregistrement.pushManager && enregistrement.pushManager.getSubscription())
      .then((abonnement) => abonnement && abonnement.unsubscribe())
      .catch(() => {});
  }
});

document.addEventListener('change', (evenement) => {
  if (evenement.target.matches('[data-contenant]')) ajusterContenant(evenement.target);
  if (evenement.target.matches('[data-envoi-auto]')) evenement.target.form.submit();
});

document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('[data-contenant]').forEach(ajusterContenant);
  const fil = document.getElementById('fil');
  if (fil) fil.scrollTop = fil.scrollHeight;
});

let messagesAffiches = null;

document.addEventListener('htmx:afterSwap', () => {
  const fil = document.getElementById('fil');
  if (!fil) return;
  const nombre = fil.dataset.nombre;
  if (nombre !== messagesAffiches) fil.scrollTop = fil.scrollHeight;
  messagesAffiches = nombre;
});

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  });
}

function octetsDepuisBase64(texte) {
  const base = (texte + '='.repeat((4 - texte.length % 4) % 4)).replace(/-/g, '+').replace(/_/g, '/');
  return Uint8Array.from(atob(base), (c) => c.charCodeAt(0));
}

function envoyerJson(adresse, corps) {
  const jeton = document.querySelector('meta[name="_csrf"]');
  const entete = document.querySelector('meta[name="_csrf_header"]');
  const entetes = { 'Content-Type': 'application/json' };
  if (jeton && entete && jeton.content) entetes[entete.content] = jeton.content;
  return fetch(adresse, { method: 'POST', credentials: 'same-origin', headers: entetes, body: JSON.stringify(corps) });
}

function preparerAlertes() {
  const zone = document.querySelector('[data-alertes-telephone]');
  const cle = document.querySelector('meta[name="cle-push"]');
  if (!zone || !cle || !cle.content) return;
  const bouton = zone.querySelector('[data-activer]');
  const etat = zone.querySelector('[data-etat]');
  const iphoneSansInstallation = /iphone|ipad/i.test(navigator.userAgent)
    && !window.matchMedia('(display-mode: standalone)').matches && !navigator.standalone;

  if (!('serviceWorker' in navigator) || !('PushManager' in window) || !('Notification' in window)) {
    if (iphoneSansInstallation) {
      etat.textContent = 'Sur iPhone, ajoute Jaay-Jënd à l\'écran d\'accueil pour recevoir les alertes.';
      zone.hidden = false;
    }
    return;
  }

  function montrer(abonne) {
    zone.hidden = false;
    bouton.hidden = abonne || Notification.permission === 'denied';
    etat.textContent = abonne ? 'Alertes activées sur ce téléphone.'
      : Notification.permission === 'denied' ? 'Alertes bloquées dans les réglages du téléphone.' : '';
  }

  navigator.serviceWorker.ready.then((enregistrement) => {
    enregistrement.pushManager.getSubscription().then((abonnement) => {
      if (abonnement) envoyerJson('/push/abonnement', abonnement.toJSON()).catch(() => {});
      montrer(!!abonnement);
    });
    bouton.addEventListener('click', () => {
      bouton.disabled = true;
      Notification.requestPermission()
        .then((permission) => {
          if (permission !== 'granted') return null;
          return enregistrement.pushManager.subscribe({
            userVisibleOnly: true,
            applicationServerKey: octetsDepuisBase64(cle.content)
          });
        })
        .then((abonnement) => {
          if (!abonnement) { montrer(false); return; }
          return envoyerJson('/push/abonnement', abonnement.toJSON()).then((reponse) => montrer(reponse.ok));
        })
        .catch(() => { etat.textContent = 'Activation impossible pour l\'instant.'; })
        .finally(() => { bouton.disabled = false; });
    });
  });
}

document.addEventListener('DOMContentLoaded', preparerAlertes);
