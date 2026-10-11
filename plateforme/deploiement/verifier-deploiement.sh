#!/usr/bin/env bash
set -uo pipefail

SITE=${1:?"Indique l'adresse du site, par exemple : ./deploiement/verifier-deploiement.sh jaayjend.sn"}
SITE=${SITE#https://}; SITE=${SITE#http://}; SITE=${SITE%%/*}
URL="https://$SITE"
REUSSIS=0; RATES=0

verifier() {
  if [ "$2" = "oui" ]; then echo "  OK   $1"; REUSSIS=$((REUSSIS + 1)); else echo "  NON  $1"; RATES=$((RATES + 1)); fi
}
vrai() { if eval "$1" >/dev/null 2>&1; then echo oui; else echo non; fi; }

echo "Vérification de $URL"
echo
echo "Chiffrement"
verifier "certificat HTTPS valide" "$(vrai "curl -sS -o /dev/null --max-time 15 $URL/connexion")"
redirection=$(curl -s -o /dev/null -w '%{http_code} %{redirect_url}' --max-time 15 "http://$SITE/connexion")
verifier "HTTP renvoie vers HTTPS ($redirection)" "$( [[ "$redirection" == 30[18]\ https://* ]] && echo oui || echo non)"
verifier "TLS 1.1 refusé" "$(vrai "! curl -s -o /dev/null --max-time 10 --tlsv1.1 --tls-max 1.1 $URL/connexion")"

ENTETES=$(curl -s -D - -o /dev/null --max-time 15 "$URL/connexion" | tr -d '\r')
contient() { echo "$ENTETES" | grep -qi "$1" && echo oui || echo non; }
echo
echo "En-têtes de sécurité"
verifier "HSTS" "$(contient '^strict-transport-security: max-age=31536000')"
verifier "politique de contenu stricte" "$(contient "^content-security-policy: default-src 'self'")"
verifier "affichage dans un cadre interdit" "$(contient '^x-frame-options: DENY')"
verifier "type de contenu non deviné" "$(contient '^x-content-type-options: nosniff')"
verifier "politique de référent" "$(contient '^referrer-policy:')"
verifier "permissions limitées" "$(contient '^permissions-policy:')"
verifier "aucun nom de serveur affiché" "$( echo "$ENTETES" | grep -qi '^server:' && echo non || echo oui)"
COOKIE=$(echo "$ENTETES" | grep -i '^set-cookie: JSESSIONID')
verifier "cookie de session Secure, HttpOnly, SameSite" "$( [[ "$COOKIE" == *Secure* && "$COOKIE" == *HttpOnly* && "$COOKIE" == *SameSite=Lax* ]] && echo oui || echo non)"

code() { curl -s -o /dev/null -w '%{http_code}' --max-time 15 "$@"; }
echo
echo "Portes fermées"
verifier "console de base inaccessible ($(code "$URL/console-base"))" "$( [ "$(code "$URL/console-base")" != 200 ] && echo oui || echo non)"
verifier "état interne inaccessible ($(code "$URL/actuator/health"))" "$( [ "$(code "$URL/actuator/health")" != 200 ] && echo oui || echo non)"
entrant=$(code -X POST -H 'Content-Type: application/json' -d '{"expediteur":"771000002","texte":"AIDE"}' "$URL/sms/entrant")
verifier "SMS entrant refusé sans clé ($entrant)" "$( [ "$entrant" = 401 ] && echo oui || echo non)"
android=$(code -X POST -H 'Content-Type: application/json' -d '{"event":"sms:received"}' "$URL/sms/android")
verifier "SMS du téléphone refusé sans signature ($android)" "$( [ "$android" = 401 ] || [ "$android" = 503 ] && echo oui || echo non)"

ouvert() {
  if [ "$(uname)" = "Darwin" ]; then nc -z -G 3 "$SITE" "$1" >/dev/null 2>&1; else nc -z -w 3 "$SITE" "$1" >/dev/null 2>&1; fi
}
for port in 5432 5672 15672 8090 8091; do
  verifier "port $port fermé depuis Internet" "$(ouvert $port && echo non || echo oui)"
done

echo
echo "$REUSSIS vérifications réussies, $RATES ratées."
[ "$RATES" -eq 0 ]
