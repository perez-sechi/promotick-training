#!/usr/bin/env bash
# Prueba y empaqueta cada Core de cores/<api>/ que tenga pom.xml (./mvnw verify).
# Lo ejecuta el Jenkinsfile; también se puede lanzar en local desde cualquier carpeta.
set -euo pipefail
cd "$(dirname "$0")/.."
shopt -s nullglob

poms=(cores/*/pom.xml)
if (( ${#poms[@]} == 0 )); then
  echo "No hay ningún Core en cores/: nada que compilar."
  exit 0
fi

for pom in "${poms[@]}"; do
  core=$(dirname "$pom")
  echo "== $core"
  (cd "$core" && ./mvnw -B -ntp verify)
done
