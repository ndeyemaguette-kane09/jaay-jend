# Jaay-Jënd : mon aide-mémoire

Tout ce qu'il faut pour lancer la plateforme sur le Mac, se connecter avec chaque compte et tester.
État des comptes relevé le 3 novembre 2026, à partir de la base de `app/donnees`.

---

## 1. Lancer la plateforme

Prérequis : Java 17 ou plus, et Maven (`java -version`, `mvn -v` pour vérifier).

```bash
cd ~/Desktop/MASTER-2/agricol/plateforme
./lancer.sh
```

La première fois seulement, si le script refuse de se lancer :

```bash
chmod +x *.sh deploiement/*.sh
```

Le démarrage prend environ 30 secondes. Quand le terminal affiche `Started Application`, ouvre :

**http://localhost:8090**

- Arrêter : `Ctrl + C` dans le terminal.
- Après une modification (Java, HTML ou CSS) : `Ctrl + C` puis `./lancer.sh`, le script recompile tout.

### Repartir d'une base toute neuve

```bash
# arrêter l'application d'abord
mv app/donnees app/donnees-ancienne
./lancer.sh
```

Au démarrage, la plateforme recrée la base et le jeu d'essai (voir 2.2). Je propose `mv` plutôt que de supprimer : tu gardes l'ancienne base au cas où.

Attention, `app/donnees` contient aussi `cles-push.properties` (les clés des alertes sur téléphone). Une nouvelle base veut dire de nouvelles clés : il faudra réactiver les alertes sur les téléphones.

---

## 2. Les comptes

On se connecte avec le **numéro** (sans le +221, espaces acceptés) et le **mot de passe**.

### 2.1 Ta base actuelle (`app/donnees`)

| Numéro | Nom | Rôle | Mot de passe | Accès web |
|---|---|---|---|---|
| 77 100 00 00 | Administration | Admin | `agricol2026` | oui |
| 77 100 00 01 | Grossiste Thiaroye | Acheteur | `agricol2026` | oui |
| 77 125 36 82 | ndeye Maguette KANE | Acheteur | celui que tu as choisi | oui |
| 77 100 10 01 | fallou ba | Agriculteur (Ross Béthio) | celui que tu as choisi | oui |
| 77 100 00 05 | Alioune | Transporteur | celui que tu as choisi | oui |
| 77 100 00 02 | Coopérative de Potou | Agriculteur | aucun | non, SMS seulement |
| 77 100 00 03 | Ferme de Sangalkam | Agriculteur | aucun | non, SMS seulement |
| 77 100 00 04 | Transports Ndiaye | Transporteur | aucun | non |

À savoir :

- Les mots de passe sont stockés chiffrés (BCrypt) : personne ne peut les relire, même pas depuis la base. J'ai seulement vérifié que `agricol2026` marche encore pour l'admin et le Grossiste.
- Dans ta base, le 77 100 00 05 n'est plus l'agent relais : c'est « Alioune », transporteur. **Tu n'as donc plus de compte agent relais.** Pour en avoir un, deux solutions : changer le rôle d'un compte dans **Comptes** (admin), ou repartir d'une base neuve.
- Potou, Sangalkam et Transports Ndiaye n'ont pas de mot de passe. Ils passent par SMS, via le simulateur (voir 4).

### 2.2 Comptes créés quand on repart d'une base neuve

Mot de passe : **`agricol2026`** pour tous ceux qui ont l'accès web.

| Numéro | Nom | Rôle | Accès web |
|---|---|---|---|
| 77 100 00 00 | Administration | Admin | oui |
| 77 100 00 01 | Grossiste Thiaroye | Acheteur | oui |
| 77 100 00 02 | Coopérative de Potou | Agriculteur | oui |
| 77 100 00 03 | Ferme de Sangalkam | Agriculteur | non, SMS |
| 77 100 00 04 | Transports Ndiaye | Transporteur | oui |
| 77 100 00 05 | Agent relais | Agent relais | oui |
| 77 100 00 06 | Mame Diarra (Thiès) | Agriculteur | non, joignable par appel via le relais |

Plus deux récoltes d'oignon en vente : Potou 4 t à 160 F le kilo, Sangalkam 1,5 t à 190 F le kilo.

### 2.3 Donner un mot de passe à un compte qui n'en a pas (ou en cas d'oubli)

1. Page de connexion → **Mot de passe oublié ?** → entrer le numéro.
2. Un code à 6 chiffres part par SMS. En local, il n'y a pas de vrai SMS :
    - si c'est un agriculteur, le code s'affiche dans le **simulateur** (admin → Outils) ;
    - sinon, il apparaît dans le **terminal** où tourne `./lancer.sh` (ligne `sms.a-envoyer`).
3. Saisir le code et le nouveau mot de passe (8 caractères minimum). Le compte a ensuite l'accès web.

### 2.4 Un seul compte par navigateur

Les onglets d'un même navigateur partagent la même connexion : si tu te connectes en admin dans un onglet, les autres onglets passent en admin. C'est ça qui donnait le 403 sur « Outils de test ».

Pour tester plusieurs rôles en même temps :

- Safari pour l'admin, Chrome pour l'acheteur, une fenêtre privée pour l'agriculteur ;
- ou plusieurs profils Chrome.

Après 5 mauvais mots de passe en 15 minutes, le numéro est bloqué 15 minutes.

---

## 3. Les pages de chaque rôle

| Rôle | Pages |
|---|---|
| Tout le monde | `/connexion`, `/inscription`, `/mot-de-passe`, `/prix` (prix du jour, page publique) |
| Acheteur | `/` accueil · `/besoins/nouveau` nouvelle demande · `/commandes` · `/notifications` |
| Agriculteur | `/agriculteur` accueil · `/agriculteur/vendre` · `/agriculteur/demandes` · `/agriculteur/commandes` |
| Transporteur | `/livraisons` · `/profil` (véhicule, capacité, zones) |
| Agent relais | `/relais` (appels à passer, offres pour les agriculteurs sans smartphone) |
| Admin | `/admin` supervision · `/admin/inscriptions` · `/acteurs` comptes · `/outils/console-sms` simulateur |

Autres pages utiles :

- `/commandes/{id}` : détail d'une commande, avec le suivi étape par étape.
- `/bons/{id}` : bon de livraison, imprimable ou à enregistrer en PDF.
- `/profil` : nom, zone, photo, mot de passe (pour tous les rôles).

Une nouvelle inscription (`/inscription`) doit être validée par l'admin dans **Inscriptions** avant de pouvoir se connecter.

---

## 4. Tester les SMS sans téléphone

### Le simulateur

Connecte-toi en admin → **Outils** → choisis un agriculteur en haut du téléphone. Tu vois les SMS qu'il reçoit et tu réponds à sa place (boutons rapides ou zone de saisie).

### Les commandes SMS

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

- Unités : `KG`, `TONNE`, `SAC25`, `SAC50`, `SAC100`. Un sac sans poids est refusé.
- Exemple : `OFFRE OIGNON 100 SAC50 9000`, soit 100 sacs de 50 kg à 9 000 F le sac.
- Produits : oignon, tomate, arachide, maïs, piment, pomme de terre.

### Envoyer un SMS depuis le terminal

```bash
curl -X POST http://localhost:8090/sms/entrant \
  -H 'Content-Type: application/json' \
  -d '{"expediteur":"771000002","texte":"DEMANDES"}'
```

---

## 5. Un parcours complet pour tout tester

1. **Acheteur** (77 100 00 01) : Demander → oignon, quantité, prix, lieu → Publier.
2. Sur la page de la demande : **Lui proposer** à un agriculteur.
3. **Agriculteur** : accepter sur son accueil (s'il a l'accès web) ou répondre `OUI <code>` dans le simulateur.
4. **Admin** : Supervision → Choisir un transporteur.
5. **Transporteur** : Livraisons → ouvrir → photos + signature → Livré.
6. **Acheteur** : sur la commande, constater la réception (poids en bon état), ou contester dans les 2 h.
7. **Admin** : s'il y a un litige, Examiner le dossier → trancher avec un motif.
8. Sans contestation, la commande passe à **Terminée** et le paiement est libéré au prorata.

---

## 6. La base de données

Console H2 : **http://localhost:8090/console-base**

| Champ | Valeur |
|---|---|
| JDBC URL | `jdbc:h2:file:./donnees/agricol` |
| Utilisateur | `agricol` |
| Mot de passe | `agricol` |

Tables principales : `acteur`, `offre`, `besoin`, `proposition`, `commande`, `preuve_livraison`, `notification`, `message_sortant`, `sms_recu`.

Exemple : `SELECT nom, telephone, role FROM acteur;`

---

## 7. Profil complet : PostgreSQL + RabbitMQ (le mode « réparti »)

Il faut Docker Desktop lancé. Dans trois terminaux, depuis `plateforme/` :

```bash
# terminal 1 : la base et le bus
docker compose up -d

# terminal 2 : le service Messagerie (le démarrer AVANT l'appli la première fois)
bash lancer-messagerie.sh

# terminal 3 : l'application
PROFIL=complet COOKIE_SECURISE=false bash lancer.sh
```

| Service | Adresse | Identifiants |
|---|---|---|
| Application | http://localhost:8090 | comptes de la section 2 |
| Messagerie (état) | http://localhost:8091/actuator/health | - |
| RabbitMQ (interface) | http://localhost:15672 | `agricol` / `agricol` |
| PostgreSQL | localhost:5432, base `agricol` | `agricol` / `agricol` |

- En profil complet, le jeu d'essai n'est **pas** chargé. Pour créer le premier admin, ajoute devant la commande : `ADMIN_TELEPHONE=771000000 ADMIN_MOT_DE_PASSE=unMotDePasseDe12+`.
- Si le volume PostgreSQL existait avant la messagerie : `docker compose exec base createdb -U agricol messagerie`.
- Tout arrêter : `Ctrl + C` dans les terminaux 2 et 3, puis `docker compose down`. Pour effacer aussi la base : `docker compose down -v`.

---

## 8. Vrais SMS avec un téléphone Android

Impossible avec tes iPhones : il faut un Android avec une carte SIM.

1. Installer **SMS Gateway for Android**, activer le serveur local.
2. Débogage USB activé, câble branché, `brew install android-platform-tools`.
3. `cp telephone.env.exemple telephone.env`, puis remplir l'utilisateur et le mot de passe affichés par l'appli.
4. `bash brancher-telephone.sh`, puis recopier la clé (Réglages → Webhooks → Signing Key) dans `SMS_ANDROID_CLE`.
5. `./lancer.sh`

Sans `telephone.env`, les SMS restent dans le simulateur.

---

## 9. Tests

```bash
mvn test
```

---

## 10. Mise en ligne

Tout est dans `deploiement/GUIDE.md`. En bref :

```bash
./deploiement/publier.sh jaayjend@IP_DU_SERVEUR          # envoie le code
./deploiement/verifier-deploiement.sh IP-AVEC-TIRETS.sslip.io
```

Avant d'ouvrir au public : le mot de passe `agricol2026` ne doit **jamais** servir en ligne (le jeu d'essai est désactivé en profil complet), changer le mot de passe admin après la première connexion, et déclarer le traitement des données à la CDP.

---

## 11. Où modifier quoi

| Je veux changer… | Fichier |
|---|---|
| Les couleurs, la police | `app/src/main/resources/static/style.css` (variables en haut du fichier) |
| Une page | `app/src/main/resources/templates/*.html` |
| L'en-tête et le menu | `templates/base.html` |
| Le logo, l'emblème | `static/images/logo.png`, `static/images/embleme-champ.png` |
| Les produits et leur durée de conservation | `shared/.../Filiere.java` (vérifier aussi `UniteTerrain.java`) |
| Les comptes de test | `app/.../config/JeuEssaiLocal.java` |
| La base de données | nouvelle migration dans `db/migration` **et** `db/migration-h2` |
| Le port, les réglages | `app/src/main/resources/application.yml` |

---

## 12. Dépannage

| Problème | Solution |
|---|---|
| `Port 8090 was already in use` | une autre instance tourne : `lsof -i :8090` puis `kill <PID>` |
| 403 / Accès refusé | tu es connectée avec un autre rôle dans le même navigateur (voir 2.4) |
| « Numéro bloqué » | 5 échecs : attendre 15 minutes |
| `mvn: command not found` | `brew install maven` |
| Erreur de version Java | `java -version` doit afficher 17 ou plus (`brew install openjdk@17`) |
| La page ne change pas après une modif CSS | rafraîchissement forcé : `Cmd + Shift + R` |
| Alertes push qui n'arrivent plus | les clés de `donnees/cles-push.properties` ont changé : réactiver les alertes sur le téléphone |
