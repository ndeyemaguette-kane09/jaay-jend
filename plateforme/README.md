# Jaay-Jënd

Plateforme de vente de produits agricoles entre agriculteurs, acheteurs, transporteurs et agents relais.

Java 17, Spring Boot 3.4, Thymeleaf, HTMX, Maven multi-modules.

## Modules

| Module | Contenu |
|---|---|
| `shared` | types communs (kg, FCFA, numéros), évènements, outbox |
| `acteurs` | comptes, rôles, profils |
| `marche` | demandes d'achat, offres, correspondances |
| `commande` | propositions, commandes, preuves de livraison, règlement |
| `notification` | SMS (lecture et rédaction), notifications, appels du relais |
| `app` | application web |
| `messagerie` | service séparé qui envoie les SMS |

## Lancer en local

Il faut Java 17 ou plus et Maven.

```bash
chmod +x *.sh deploiement/*.sh
./lancer.sh
```

Le site est sur http://localhost:8090. La base H2 est dans `app/donnees`. Pour repartir de zéro, arrêter l'application puis supprimer ce dossier.

Comptes créés au premier démarrage, mot de passe `agricol2026` :

| Numéro | Rôle |
|---|---|
| 77 100 00 00 | admin |
| 77 100 00 01 | acheteur |
| 77 100 00 02 | agriculteur |
| 77 100 00 04 | transporteur |
| 77 100 00 05 | agent relais |

Console de la base : http://localhost:8090/console-base (`jdbc:h2:file:./donnees/agricol`, agricol / agricol).

Le simulateur de téléphone est dans le menu Outils du compte admin.

Tests : `mvn test`

## Profil complet (PostgreSQL et RabbitMQ)

```bash
docker compose up -d
bash lancer-messagerie.sh
PROFIL=complet COOKIE_SECURISE=false bash lancer.sh
```

Si le volume PostgreSQL existait avant l'ajout de la messagerie, créer sa base une fois :

```bash
docker compose exec base createdb -U agricol messagerie
```

La première fois, démarrer la messagerie avant l'application : c'est elle qui crée la file `messagerie.sms`.

État de la messagerie : http://localhost:8091/actuator/health

## Commandes SMS

```
OFFRE <produit> <quantité> <unité> <prix par unité>
DEMANDES [produit] [page]
PRIX [produit]
VENDRE <code>
VENDRE <code> <quantité> <unité> <prix par unité>
OUI <code>
NON <code>
AIDE
```

Unités : `KG`, `TONNE`, `SAC25`, `SAC50`, `SAC100`. Un sac, une caisse ou un carton sans poids est refusé.

Exemple : `OFFRE OIGNON 100 SAC50 9000` donne 100 sacs de 50 kg à 9 000 F le sac.

Tester sans téléphone :

```bash
curl -X POST http://localhost:8090/sms/entrant \
  -H 'Content-Type: application/json' \
  -d '{"expediteur":"771000002","texte":"DEMANDES"}'
```

## SMS réels avec un téléphone Android

1. Installer SMS Gateway for Android sur un téléphone Android avec une carte SIM, activer le serveur local.
2. Brancher le téléphone en USB (débogage USB activé), installer `adb` : `brew install android-platform-tools`.
3. `cp telephone.env.exemple telephone.env` puis remplir l'utilisateur et le mot de passe affichés par l'appli.
4. `bash brancher-telephone.sh`, puis copier la clé de signature de l'appli (Réglages, Webhooks, Signing Key) dans `SMS_ANDROID_CLE`.
5. `./lancer.sh`

Sans fichier `telephone.env`, les SMS restent dans le simulateur.

## Règles de gestion

- Les quantités sont stockées en kg. Aucun contenant n'a de poids supposé : sur le web on saisit le poids du sac, de la caisse ou du carton, par SMS on écrit `SAC25`, `SAC50`, `SAC100`, `KG` ou `TONNE`.
- Score de correspondance sur 100 : prix 30, distance 25, période 20, quantité 15, fiabilité 10.
- Le paiement se fait au prorata du poids en bon état.
- L'acheteur peut contester pendant 2 h après la réception. Sans contestation, la commande est terminée et le paiement libéré.
- Un litige est tranché par l'admin, avec un motif.
- Prix du jour (page publique `/prix` et SMS `PRIX`) : prix payé moyen des ventes confirmées sur 7 jours, pondéré par le poids, et fourchette des prix demandés dans les offres en ligne.
- Bon de livraison (`/bons/{id}`), imprimable ou enregistrable en PDF depuis le navigateur. Les prix n'y figurent que pour l'acheteur et l'agriculteur, et pour l'admin en cas de contestation.
- L'annulation est libre jusqu'à l'affectation du transport, ensuite elle coûte 10 points de fiabilité à l'agriculteur.
- Fiabilité : 70 % historique, 30 % dernière livraison, 50 au départ.
- Photos et signature sont obligatoires pour déclarer une livraison.
- Péremption : une offre se garde le nombre de jours de sa filière (tomate 5, piment 10, pomme de terre 60, oignon 120, arachide et maïs 180, valeurs à confirmer avec le terrain) à partir du jour où elle est prête. L'agriculteur est alerté une fois, un quart de la durée avant la fin (entre 1 et 7 jours). Passé la date, l'offre disponible est retirée de la vente (statut `PERIMEE`). Vérification toutes les heures (`agricol.peremption.intervalle-ms`).
- Un SMS fait au plus 160 caractères, en alphabet GSM : les caractères comme ë, ç ou … sont remplacés avant l'envoi.
- Tout SMS reçu d'un numéro valide obtient une réponse, même si l'action est refusée.

## Sécurité

- Connexion par numéro et mot de passe (BCrypt). 5 échecs en 15 minutes bloquent le numéro 15 minutes.
- Inscription et mot de passe oublié : un code à 6 chiffres est envoyé par SMS, valable 10 minutes, 5 essais. Aucun compte n'est créé ou modifié avant le bon code. Ensuite l'admin valide l'inscription.
- Limites par adresse IP : 20 connexions par quart d'heure, 10 demandes de code par heure, 120 SMS entrants par minute. Réglables avec `agricol.limites.connexions-par-quart-heure`, `agricol.limites.codes-sms-par-heure` et `agricol.limites.sms-entrants-par-minute`.
- L'admin peut changer le numéro d'un compte. L'ancien et le nouveau numéro reçoivent un SMS.
- L'agent relais n'agit que pour les agriculteurs sans accès web.
- Chaque rôle n'a accès qu'à ses pages, et l'accès est vérifié sur chaque action.
- En-têtes envoyés : CSP, HSTS, X-Frame-Options, Referrer-Policy, Permissions-Policy.
- `/sms/entrant` exige l'en-tête `X-Cle-Passerelle` hors profil local.
- `/sms/android` vérifie la signature HMAC du téléphone, valable 5 minutes.
- Les photos déposées sont réencodées, sans leurs métadonnées.

## Téléphone : hors ligne et alertes

- Le transporteur peut ouvrir une livraison déjà consultée sans réseau, prendre les photos et faire signer. La livraison reste sur le téléphone et part toute seule au retour du réseau.
- Les alertes du site peuvent arriver sur le téléphone (bouton dans Alertes). Sur iPhone, il faut d'abord ajouter Jaay-Jënd à l'écran d'accueil (iOS 16.4 ou plus).
- Les clés des alertes sont créées au premier démarrage dans `donnees/cles-push.properties`. Ne pas les perdre : les changer désabonne tous les téléphones. Elles sont dans la sauvegarde de nuit.
- Le serveur n'envoie les alertes qu'aux services de push connus (Google, Mozilla, Apple, Microsoft).

## Architecture

Une demande de SMS est enregistrée dans la table outbox, dans la même transaction que l'action qui la provoque. Le relais la publie sur RabbitMQ (échange `agricol.evenements`, clé `sms.a-envoyer`). La messagerie la lit dans la file `messagerie.sms`, l'envoie, et garde son identifiant pour ne jamais l'envoyer deux fois. Après 5 essais ratés, le message part dans `messagerie.sms.echecs`.

En local, il n'y a ni RabbitMQ ni messagerie : le relais envoie les SMS au simulateur.

## Mise en ligne

Voir `deploiement/GUIDE.md`.
