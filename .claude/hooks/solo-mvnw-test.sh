#!/usr/bin/env bash
# Hook PreToolUse del agente verificador (.claude/agents/verificador.md): sólo
# deja pasar Bash si el comando es «./mvnw test», opcionalmente precedido de
# «cd cores/<core> &&» y seguido de opciones simples (-q, -Dtest=Clase…).
# Cualquier otro comando, o encadenado (;, |, &&, $(...), redirecciones), se
# bloquea con exit 2.

set -uo pipefail

bloquear() {
  echo "🔒 Bloqueado por .claude/hooks/solo-mvnw-test.sh: $1" >&2
  echo "El verificador sólo puede ejecutar «./mvnw test» (opcionalmente «cd cores/<core> && ./mvnw test ...»)." >&2
  exit 2
}

command -v jq >/dev/null 2>&1 || bloquear "falta jq y no se puede revisar la llamada."

entrada=$(cat)
[[ $(jq -r '.tool_name // empty' <<<"$entrada") == Bash ]] || exit 0
comando=$(jq -r '.tool_input.command // empty' <<<"$entrada")

opcion='-[A-Za-z][A-Za-z0-9._=,#*-]*'
patron="^[[:space:]]*(cd[[:space:]]+(\\./)?cores/[A-Za-z0-9_-]+/?[[:space:]]*&&[[:space:]]*)?\\./mvnw[[:space:]]+test([[:space:]]+${opcion})*[[:space:]]*$"

if [[ $comando =~ $patron ]]; then
  exit 0
fi
bloquear "«$comando» no es ./mvnw test."
