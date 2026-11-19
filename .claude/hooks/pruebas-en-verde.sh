#!/usr/bin/env bash
# Stop hook: Claude no termina con pruebas en rojo en ningún Core
entrada=$(cat)
# Si ya se bloqueó una vez, dejar terminar (evita bucles)
echo "$entrada" | grep -q '"stop_hook_active": *true' && exit 0
for core in "${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel)}"/cores/*/; do
  [ -x "$core/mvnw" ] || continue
  if ! salida=$(cd "$core" && ./mvnw -q test 2>&1); then
    echo "Rojo en $(basename "$core"): corrige el código, no las pruebas." >&2
    echo "$salida" | grep -E "Tests run:|FAIL|ERROR" | tail -n 15 >&2
    exit 2
  fi
done
exit 0
