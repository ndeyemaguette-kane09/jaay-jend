#!/usr/bin/env bash
set -euo pipefail

SERVEUR=${1:?"Indique le serveur, par exemple : ./deploiement/publier.sh jaayjend@51.91.12.34"}
cd "$(dirname "$0")/.."

rsync -az --delete \
  --exclude 'donnees/' --exclude 'target/' --exclude '.DS_Store' \
  --exclude 'deploiement/.env' --exclude 'telephone.env' \
  ./ "$SERVEUR:plateforme/"

ssh "$SERVEUR" 'cd plateforme/deploiement \
  && test -f .env || { echo "Sur le serveur, lance d abord : ./creer-env.sh"; exit 1; }'
ssh "$SERVEUR" 'cd plateforme/deploiement && docker compose up -d --build && docker compose ps'
