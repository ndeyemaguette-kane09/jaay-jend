#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

JOUR=${1:?"Indique la sauvegarde à restaurer, par exemple : ./restaurer.sh 2026-10-12-0230"}
DOSSIER=/var/sauvegardes/jaayjend

for fichier in "agricol-$JOUR.dump" "messagerie-$JOUR.dump" "fichiers-$JOUR.tar.gz"; do
  [ -f "$DOSSIER/$fichier" ] || { echo "Introuvable : $DOSSIER/$fichier"; exit 1; }
done

read -rp "Tout ce qui a été fait depuis $JOUR sera perdu. Taper RESTAURER pour continuer : " confirmation
[ "$confirmation" = "RESTAURER" ] || { echo "Annulé."; exit 1; }

docker compose stop app messagerie
docker compose exec -T base pg_restore -U agricol -d agricol --clean --if-exists < "$DOSSIER/agricol-$JOUR.dump"
docker compose exec -T base pg_restore -U agricol -d messagerie --clean --if-exists < "$DOSSIER/messagerie-$JOUR.dump"
docker run --rm -v jaayjend_donnees-app:/donnees -v "$DOSSIER":/entree:ro alpine \
  sh -c "rm -rf /donnees/* && tar xzf /entree/fichiers-$JOUR.tar.gz -C /donnees && chown -R 10001 /donnees"
docker compose start messagerie app
echo "Restauration de $JOUR terminée."
