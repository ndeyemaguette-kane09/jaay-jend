#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [ -f .env ]; then
  echo ".env existe déjà. Supprime-le d'abord si tu veux tout régénérer."
  exit 1
fi

alea() { openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | cut -c1-32; }

read -rp "Adresse du site (ex. jaayjend.sn ou 51-91-12-34.sslip.io) : " DOMAINE
read -rp "Ton e-mail (alertes du certificat HTTPS) : " EMAIL
read -rp "Numéro du compte admin (ex. 77 123 45 67) : " TELEPHONE
while true; do
  read -rsp "Mot de passe admin (12 caractères minimum, sans apostrophe) : " MDP; echo
  read -rsp "Encore une fois : " MDP2; echo
  if [ "$MDP" != "$MDP2" ]; then echo "Les deux ne sont pas identiques."; continue; fi
  if [ ${#MDP} -lt 12 ]; then echo "Trop court."; continue; fi
  if [[ "$MDP" == *"'"* ]]; then echo "Pas d'apostrophe, s'il te plaît."; continue; fi
  break
done

umask 077
cat > .env <<FIN
DOMAINE=$DOMAINE
EMAIL_ADMIN=$EMAIL
ADMIN_TELEPHONE=$TELEPHONE
ADMIN_MOT_DE_PASSE='$MDP'
BASE_MOTDEPASSE=$(alea)
RABBIT_MOTDEPASSE=$(alea)
SMS_ENTRANT_CLE=$(alea)
SMS_OPERATEUR=journal
FIN
chmod 600 .env
echo ".env créé (lisible par toi seule). Garde une copie des mots de passe dans un endroit sûr."
