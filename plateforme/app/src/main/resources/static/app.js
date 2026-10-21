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
