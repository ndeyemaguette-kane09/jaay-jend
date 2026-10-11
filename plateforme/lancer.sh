#!/usr/bin/env bash
set -e

if [ -f telephone.env ]; then
  set -a; . ./telephone.env; set +a
fi

mvn -q clean install -DskipTests -pl app -am
mvn -pl app spring-boot:run
