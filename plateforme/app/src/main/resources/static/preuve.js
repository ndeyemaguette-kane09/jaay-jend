(function () {
  var formulaire = document.querySelector('form[data-preuve]');
  if (!formulaire) return;

  var COTE_MAX = 1600;
  var PHOTOS_MAX = 5;
  var entreePhotos = formulaire.querySelector('[data-photos]');
  var toile = formulaire.querySelector('[data-signature]');
  var champSignature = formulaire.querySelector('[data-signature-donnees]');
  var boutonEffacer = formulaire.querySelector('[data-effacer]');
  var champNom = formulaire.querySelector('[data-receptionnaire]');
  var lienAutre = formulaire.querySelector('[data-autre]');
  var contexte = toile.getContext('2d');
  var preparation = Promise.resolve();
  var trace = false;
  var signe = false;

  function viderToile() {
    contexte.fillStyle = '#ffffff';
    contexte.fillRect(0, 0, toile.width, toile.height);
    contexte.lineWidth = 3;
    contexte.lineCap = 'round';
    contexte.lineJoin = 'round';
    contexte.strokeStyle = '#16211C';
    signe = false;
  }

  function position(evenement) {
    var cadre = toile.getBoundingClientRect();
    return {
      x: (evenement.clientX - cadre.left) * toile.width / cadre.width,
      y: (evenement.clientY - cadre.top) * toile.height / cadre.height
    };
  }

  toile.addEventListener('pointerdown', function (evenement) {
    evenement.preventDefault();
    toile.setPointerCapture(evenement.pointerId);
    var point = position(evenement);
    contexte.beginPath();
    contexte.moveTo(point.x, point.y);
    trace = true;
  });

  toile.addEventListener('pointermove', function (evenement) {
    if (!trace) return;
    var point = position(evenement);
    contexte.lineTo(point.x, point.y);
    contexte.stroke();
    signe = true;
  });

  ['pointerup', 'pointercancel'].forEach(function (nom) {
    toile.addEventListener(nom, function () { trace = false; });
  });

  boutonEffacer.addEventListener('click', viderToile);

  if (lienAutre && champNom) {
    lienAutre.addEventListener('click', function () {
      champNom.readOnly = false;
      champNom.focus();
      champNom.select();
      lienAutre.hidden = true;
    });
  }

  function reduire(fichier) {
    return createImageBitmap(fichier).then(function (image) {
      var echelle = Math.min(1, COTE_MAX / Math.max(image.width, image.height));
      var cadre = document.createElement('canvas');
      cadre.width = Math.round(image.width * echelle);
      cadre.height = Math.round(image.height * echelle);
      cadre.getContext('2d').drawImage(image, 0, 0, cadre.width, cadre.height);
      return new Promise(function (resoudre) {
        cadre.toBlob(function (blob) {
          resoudre(blob ? new File([blob], 'photo.jpg', { type: 'image/jpeg' }) : fichier);
        }, 'image/jpeg', 0.82);
      });
    }).catch(function () { return fichier; });
  }

  entreePhotos.addEventListener('change', function () {
    var fichiers = Array.prototype.slice.call(entreePhotos.files);
    if (fichiers.length > PHOTOS_MAX) {
      alert('Cinq photos au maximum.');
      entreePhotos.value = '';
      return;
    }
    preparation = Promise.all(fichiers.map(reduire)).then(function (reduits) {
      var lot = new DataTransfer();
      reduits.forEach(function (fichier) { lot.items.add(fichier); });
      entreePhotos.files = lot.files;
    });
  });

  formulaire.addEventListener('submit', function (evenement) {
    evenement.preventDefault();
    if (!signe) {
      alert('La signature du réceptionnaire est obligatoire.');
      return;
    }
    var envoi = formulaire.querySelector('button[type="submit"]');
    envoi.disabled = true;
    preparation.then(function () {
      champSignature.value = toile.toDataURL('image/png');
      if (!window.EnvoisDifferes || !window.FormData) {
        formulaire.submit();
        return;
      }
      var donnees = new FormData(formulaire);
      var adresse = formulaire.action;
      var garder = function () {
        return window.EnvoisDifferes.mettreEnAttente(adresse, donnees, formulaire.dataset.titre || '')
          .then(montrerEnregistre, function () { formulaire.submit(); });
      };
      if (!navigator.onLine) {
        garder();
        return;
      }
      window.EnvoisDifferes.envoyer(adresse, donnees).then(function (reponse) {
        if (reponse.status === 204) {
          window.location.reload();
          return;
        }
        if (reponse.redirected && reponse.url.indexOf('/connexion') !== -1) {
          return garder();
        }
        return reponse.text().then(function (texte) {
          montrerErreur(reponse.status === 409 && texte ? texte : 'La livraison n\'a pas pu être enregistrée.');
          envoi.disabled = false;
        });
      }, garder);
    });
  });

  function montrerEnregistre() {
    var message = document.createElement('p');
    message.className = 'information';
    message.textContent = 'Livraison enregistrée sur ce téléphone. Elle partira toute seule dès le retour du réseau.';
    formulaire.replaceWith(message);
    window.EnvoisDifferes.vider();
  }

  function montrerErreur(texte) {
    var erreur = formulaire.querySelector('.erreur') || document.createElement('p');
    erreur.className = 'erreur';
    erreur.textContent = texte.charAt(0).toUpperCase() + texte.slice(1);
    formulaire.prepend(erreur);
  }

  viderToile();

  if (window.EnvoisDifferes) {
    window.EnvoisDifferes.enAttente().then(function (liste) {
      var dejaEnregistree = liste.some(function (envoi) { return envoi.adresse === formulaire.action; });
      if (dejaEnregistree) montrerEnregistre();
    });
  }
})();
