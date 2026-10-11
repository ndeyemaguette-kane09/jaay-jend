#!/usr/bin/env bash
set -e

if [ ! -f telephone.env ]; then
  echo "Crée d'abord telephone.env à partir de telephone.env.exemple."
  exit 1
fi
set -a; . ./telephone.env; set +a

if ! command -v adb >/dev/null; then
  echo "adb est introuvable. Installe-le avec : brew install android-platform-tools"
  exit 1
fi

adb get-state >/dev/null
adb forward tcp:8080 tcp:8080
adb reverse tcp:8090 tcp:8090
echo "Câble USB : le Mac joint le téléphone sur 127.0.0.1:8080, le téléphone joint la plateforme sur 127.0.0.1:8090."

curl -sS -u "$SMS_ANDROID_UTILISATEUR:$SMS_ANDROID_MOT_DE_PASSE" \
  -H 'Content-Type: application/json' \
  -d '{"url":"http://127.0.0.1:8090/sms/android","event":"sms:received"}' \
  "$SMS_ANDROID_URL/3rdparty/v1/webhooks"
echo
echo "Webhook enregistré. Si SMS_ANDROID_CLE est vide, recopie la clé affichée dans"
echo "Réglages > Webhooks > Signing Key de l'appli, puis relance la plateforme."
