# Mise en ligne

Les commandes se lancent depuis le dossier `plateforme`, sur le Mac.

## Prérequis

- Un serveur Ubuntu 24.04 : 2 processeurs, 4 Go de mémoire, 40 Go de disque.
- Une clé SSH.
- Un nom de domaine, ou à défaut une adresse `sslip.io`.

## 1. Clé SSH

```bash
ssh-keygen -t ed25519 -C "magui-jaayjend"
cat ~/.ssh/id_ed25519.pub
```

Coller la clé chez l'hébergeur à la création du serveur. Noter l'adresse IP et l'utilisateur fourni (`ubuntu` ou `root`).

## 2. Adresse du site

Avec un domaine : enregistrement `A` vers l'IP du serveur.

Sans domaine : remplacer les points de l'IP par des tirets et ajouter `.sslip.io`. Exemple : `51.91.12.34` donne `51-91-12-34.sslip.io`.

## 3. Préparer le serveur

```bash
scp deploiement/preparer-serveur.sh ubuntu@51.91.12.34:
ssh ubuntu@51.91.12.34 'sudo bash preparer-serveur.sh'
```

Le script installe Docker, crée l'utilisateur `jaayjend`, interdit la connexion root et les mots de passe SSH, n'ouvre que les ports 22, 80 et 443, active fail2ban, les mises à jour de sécurité et la sauvegarde de nuit.

Vérifier dans un autre terminal que `ssh jaayjend@51.91.12.34` fonctionne avant de fermer la session.

## 4. Secrets

```bash
./deploiement/publier.sh jaayjend@51.91.12.34
ssh jaayjend@51.91.12.34
cd plateforme/deploiement && ./creer-env.sh
exit
```

Le premier `publier.sh` envoie le code et s'arrête faute de `.env`. `creer-env.sh` demande l'adresse du site, un e-mail, le numéro et le mot de passe de l'admin, et tire les autres mots de passe au hasard. Le fichier `.env` reste sur le serveur.

## 5. Démarrer

```bash
./deploiement/publier.sh jaayjend@51.91.12.34
```

La première construction prend 5 à 10 minutes. Le certificat HTTPS est obtenu et renouvelé automatiquement.

## 6. Contrôler

```bash
./deploiement/verifier-deploiement.sh 51-91-12-34.sslip.io
```

Toutes les lignes doivent être à OK. Se connecter ensuite avec le compte admin et changer son mot de passe dans le profil.

## Mises à jour

```bash
./deploiement/publier.sh jaayjend@51.91.12.34
```

## Logs

```bash
ssh jaayjend@51.91.12.34
cd plateforme/deploiement && docker compose logs -f app
```

## Sauvegardes

Chaque nuit à 2 h 30 dans `/var/sauvegardes/jaayjend`, conservées 14 jours. Les copier régulièrement sur le Mac :

```bash
scp -r jaayjend@51.91.12.34:/var/sauvegardes/jaayjend ~/Sauvegardes-jaayjend
```

Restaurer une sauvegarde :

```bash
cd plateforme/deploiement && ./restaurer.sh 2026-10-12-0230
```

## Avant d'ouvrir au public

- Déclarer le traitement des données à la CDP. Si le serveur est hors du Sénégal, demander si le transfert doit être autorisé.
- Les SMS restent dans les logs de la messagerie tant qu'aucune passerelle n'est branchée.
