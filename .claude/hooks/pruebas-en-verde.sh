#!/usr/bin/env bash
# Stop: prueba los Cores con cambios y avisa a la persona; no bloquea
cd "${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel)}" || exit 0
rojos=""
for core in cores/*/; do
  [ -x "$core/mvnw" ] || continue
  [ -n "$(git status --porcelain -- "$core")" ] || continue # sin cambios
  (cd "$core" && ./mvnw -q test >/dev/null 2>&1) ||
    rojos="$rojos $(basename "$core")"
done
[ -z "$rojos" ] && exit 0 # en verde, en silencio
msg="Pruebas en rojo en:$rojos. Si no es la fase roja, pide que siga."
printf '{"systemMessage": "%s"}' "$msg" # salida 0: no bloquea
