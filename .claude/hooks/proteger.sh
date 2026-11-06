#!/usr/bin/env bash
# Hook PreToolUse de Claude Code: bloquea (exit 2) cualquier Bash, Read, Edit o
# Write que toque rutas protegidas. Refuerza los "deny" de .claude/settings.json.
#
# Rutas protegidas:
#   - .env y .env.* en cualquier carpeta
#   - secrets/**     (en la raíz del proyecto)
#   - deploy/prod/** (en la raíz del proyecto)
#
# Es una red de seguridad, no un sandbox: en Bash busca las rutas en el texto
# del comando, así que no ve rutas construidas con variables o comodines, y
# puede bloquear de más si el texto las nombra sin tocarlas.

set -uo pipefail

bloquear() {
  echo "🔒 Bloqueado por .claude/hooks/proteger.sh: $1" >&2
  echo "Las rutas .env, .env.*, secrets/** y deploy/prod/** están protegidas en este proyecto." >&2
  echo "Si de verdad hace falta, pídeselo a una persona del equipo: no lo intentes por otra vía." >&2
  exit 2
}

if ! command -v jq >/dev/null 2>&1; then
  bloquear "falta jq y no se puede revisar la llamada (se bloquea por seguridad)."
fi

entrada=$(cat)
herramienta=$(jq -r '.tool_name // empty' <<<"$entrada")
proyecto=${CLAUDE_PROJECT_DIR:-$(jq -r '.cwd // empty' <<<"$entrada")}
proyecto=$(realpath -m -- "${proyecto:-$PWD}")

# ¿La ruta (absoluta o relativa) cae en una zona protegida?
ruta_protegida() {
  local ruta=$1 base abs rel
  base=$(basename -- "$ruta")
  case $base in
    .env|.env.*) return 0 ;;
  esac
  case $ruta in
    /*) abs=$ruta ;;
    *)  abs=$proyecto/$ruta ;;
  esac
  abs=$(realpath -m -- "$abs")
  case $abs in
    "$proyecto"/*) rel=${abs#"$proyecto"/} ;;
    *) return 1 ;;
  esac
  case $rel in
    secrets|secrets/*|deploy/prod|deploy/prod/*) return 0 ;;
  esac
  return 1
}

case $herramienta in
  Read|Edit|Write)
    ruta=$(jq -r '.tool_input.file_path // empty' <<<"$entrada")
    if [[ -n $ruta ]] && ruta_protegida "$ruta"; then
      bloquear "$herramienta sobre «$ruta»."
    fi
    ;;
  Bash)
    comando=$(jq -r '.tool_input.command // empty' <<<"$entrada")
    # Límites de "palabra de ruta": lo que puede ir antes y después de un nombre.
    antes='(^|[[:space:]"'\''=:;|&<>()`/])'
    despues='($|[[:space:]"'\''/;|&<>()`])'
    if grep -Eq -- "${antes}\.env(\.[^[:space:]\"';|&<>()\`]*)?${despues}" <<<"$comando"; then
      bloquear "el comando Bash toca un fichero .env o .env.*."
    fi
    if grep -Eq -- "${antes}secrets${despues}" <<<"$comando"; then
      bloquear "el comando Bash toca secrets/."
    fi
    if grep -Eq -- "${antes}deploy/prod${despues}" <<<"$comando"; then
      bloquear "el comando Bash toca deploy/prod/."
    fi
    ;;
esac

exit 0
