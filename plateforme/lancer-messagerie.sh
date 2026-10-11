#!/usr/bin/env bash
set -e

if [ -f telephone.env ]; then
  set -a; . ./telephone.env; set +a
fi
if [ -n "$SMS_ANDROID_URL" ]; then
  export SMS_OPERATEUR=android
fi

mvn -q clean install -DskipTests -pl messagerie -am
mvn -pl messagerie spring-boot:run
