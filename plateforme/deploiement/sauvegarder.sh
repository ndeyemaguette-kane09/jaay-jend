#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

DOSSIER=/var/sauvegardes/jaayjend
JOUR=$(date +%F-%H%M)
GARDER_JOURS=14

docker compose exec -T base pg_dump -U agricol -Fc agricol > "$DOSSIER/agricol-$JOUR.dump"
docker compose exec -T base pg_dump -U agricol -Fc messagerie > "$DOSSIER/messagerie-$JOUR.dump"
docker run --rm -v jaayjend_donnees-app:/donnees:ro -v "$DOSSIER":/sortie alpine \
  tar czf "/sortie/fichiers-$JOUR.tar.gz" -C /donnees .

find "$DOSSIER" -type f \( -name '*.dump' -o -name '*.tar.gz' \) -mtime +$GARDER_JOURS -delete
echo "$(date '+%F %T') sauvegarde $JOUR faite"
