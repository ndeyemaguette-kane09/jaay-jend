(function () {
  var BASE = 'jaay-jend';
  var MAGASIN = 'envois';

  function ouvrir() {
    return new Promise(function (resoudre, rejeter) {
      if (!('indexedDB' in window)) { rejeter(new Error('indexedDB indisponible')); return; }
      var demande = indexedDB.open(BASE, 1);
      demande.onupgradeneeded = function () {
        demande.result.createObjectStore(MAGASIN, { keyPath: 'id' });
      };
      demande.onsuccess = function () { resoudre(demande.result); };
      demande.onerror = function () { rejeter(demande.error); };
    });
  }

  function operation(mode, action) {
    return ouvrir().then(function (base) {
      return new Promise(function (resoudre, rejeter) {
        var transaction = base.transaction(MAGASIN, mode);
        var resultat = action(transaction.objectStore(MAGASIN));
        transaction.oncomplete = function () { resoudre(resultat && resultat.result); };
        transaction.onerror = function () { rejeter(transaction.error); };
      });
    });
  }

  function mettreEnAttente(adresse, donnees, titre) {
    var champs = [];
    donnees.forEach(function (valeur, nom) { champs.push([nom, valeur]); });
    return operation('readwrite', function (magasin) {
      return magasin.put({ id: adresse, adresse: adresse, titre: titre, champs: champs, le: Date.now() });
    });
  }

  function enAttente() {
    return operation('readonly', function (magasin) { return magasin.getAll(); })
      .catch(function () { return []; });
  }

  function retirer(id) {
    return operation('readwrite', function (magasin) { return magasin.delete(id); });
  }

  function envoyer(adresse, donnees) {
    return fetch(adresse, {
      method: 'POST',
      body: donnees,
      credentials: 'same-origin',
      headers: { 'X-Envoi-Differe': '1' }
    });
  }

  function jetonFrais(adresse) {
    return fetch(adresse.replace(/\/livrer$/, ''), { credentials: 'same-origin' }).then(function (reponse) {
      if (reponse.redirected && reponse.url.indexOf('/connexion') !== -1) return null;
      return reponse.text().then(function (html) {
        var champ = new DOMParser().parseFromString(html, 'text/html').querySelector('input[name="_csrf"]');
        return champ ? champ.value : '';
      });
    });
  }

  function afficher(nombre, message) {
    var bandeau = document.getElementById('envois-en-attente');
    if (!bandeau) return;
    if (message) {
      bandeau.textContent = message;
      bandeau.hidden = false;
      return;
    }
    bandeau.hidden = nombre === 0;
    bandeau.textContent = nombre === 1
      ? '1 livraison enregistrée sur ce téléphone, envoi dès le retour du réseau.'
      : nombre + ' livraisons enregistrées sur ce téléphone, envoi dès le retour du réseau.';
  }

  var enCours = false;

  function vider() {
    if (enCours || !navigator.onLine) return enAttente().then(function (liste) { afficher(liste.length); });
    enCours = true;
    return enAttente().then(function (liste) {
      var restantes = liste.length;
      var suite = Promise.resolve();
      var message = null;
      var arret = false;
      liste.forEach(function (envoi) {
        suite = suite.then(function () {
          if (arret) return;
          return jetonFrais(envoi.adresse).then(function (jeton) {
            if (jeton === null) {
              arret = true;
              message = 'Reconnecte-toi pour envoyer les livraisons enregistrées sur ce téléphone.';
              return;
            }
            var donnees = new FormData();
            envoi.champs.forEach(function (champ) {
              donnees.append(champ[0], champ[0] === '_csrf' && jeton ? jeton : champ[1]);
            });
            return envoyer(envoi.adresse, donnees).then(function (reponse) {
              if (reponse.status === 204) {
                restantes--;
                return retirer(envoi.id);
              }
              if (reponse.status === 409) {
                return reponse.text().then(function (texte) {
                  restantes--;
                  message = 'Livraison « ' + envoi.titre + ' » refusée : ' + (texte || 'motif inconnu') + '.';
                  return retirer(envoi.id);
                });
              }
              message = 'Envoi impossible pour l\'instant, nouvel essai au retour du réseau.';
            });
          }).catch(function () {});
        });
      });
      return suite.then(function () { afficher(restantes, message); });
    }).finally(function () { enCours = false; });
  }

  window.EnvoisDifferes = { mettreEnAttente: mettreEnAttente, envoyer: envoyer, vider: vider, enAttente: enAttente };

  window.addEventListener('online', vider);
  document.addEventListener('DOMContentLoaded', vider);
})();
