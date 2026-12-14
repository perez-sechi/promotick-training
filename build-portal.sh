#!/usr/bin/env bash
# Regenera el portal de documentación de APIs.
# Pipeline: lint → bundle (JSON) → página HTML por API renderizando Redoc
# con sidebar en 0 (opción de tema soportada — la navegación vive en index.html).
set -euo pipefail
cd "$(dirname "$0")"

APIS=(core-puntos participantes-membresias core-programa core-catalogo api-gateway)
# Al agregar una API nueva (ej. core-catalogo): súmala aquí, al dict TITLES
# del bloque python de abajo, y agrega su grupo en portal/index.html.

# El lint y el bundle necesitan npx. Si el agente no tiene Node, descarga Node LTS
# (versión y SHA-256 fijados) a una caché fuera del workspace y lo pone en el PATH.
if ! command -v npx >/dev/null; then
  NODE_VERSION=v26.15.0
  case "$(uname -m)" in
    x86_64)        arch=x64;   sha=a531f5c08156828506cb0db029ef0ed4c4411482a2961763bcb1408ff2dbc0c0 ;;
    aarch64|arm64) arch=arm64; sha=7fee839b2ac4e5f1ed4cf56c2e484b317e9ca8e06b7829fa10ba465a98251e67 ;;
    *) echo "Arquitectura $(uname -m) sin Node fijado en build-portal.sh" >&2; exit 1 ;;
  esac
  node_dir="${XDG_CACHE_HOME:-$HOME/.cache}/promotick-piloto/node-$NODE_VERSION-linux-$arch"
  if [ ! -x "$node_dir/bin/npx" ]; then
    echo "npx no encontrado: descargando Node $NODE_VERSION ($arch)"
    tmp=$(mktemp -d)
    tgz="$tmp/node.tar.gz"
    curl -fsSL -o "$tgz" "https://nodejs.org/dist/$NODE_VERSION/node-$NODE_VERSION-linux-$arch.tar.gz"
    echo "$sha  $tgz" | sha256sum -c - >/dev/null || { echo "SHA-256 de Node incorrecto" >&2; rm -rf "$tmp"; exit 1; }
    mkdir -p "$tmp/x" && tar xzf "$tgz" -C "$tmp/x" --strip-components=1
    mkdir -p "$(dirname "$node_dir")" && rm -rf "$node_dir" && mv "$tmp/x" "$node_dir"
    rm -rf "$tmp"
  fi
  export PATH="$node_dir/bin:$PATH"
  # Node para arm64 necesita libatomic.so.1, que el agente no tiene. Si node no arranca,
  # se extrae del paquete libatomic1 de Debian 12 (SHA-256 fijado; sólo pide glibc 2.17)
  # con python3, sin ar ni xz, y se carga con LD_LIBRARY_PATH.
  if [ "$arch" = arm64 ] && ! node --version >/dev/null 2>&1; then
    lib_dir="$node_dir/lib-libatomic"
    if [ ! -f "$lib_dir/libatomic.so.1" ]; then
      echo "node no arranca: descargando libatomic1 (Debian 12, arm64)"
      tmp=$(mktemp -d)
      deb="$tmp/libatomic1.deb"
      curl -fsSL -o "$deb" "https://deb.debian.org/debian/pool/main/g/gcc-12/libatomic1_12.2.0-14+deb12u1_arm64.deb"
      echo "1693aa13ce2b30d061a519fc28b77b9bab8c8e45804ced5969d99821e1bc2159  $deb" | sha256sum -c - >/dev/null \
        || { echo "SHA-256 de libatomic1 incorrecto" >&2; rm -rf "$tmp"; exit 1; }
      python3 - "$deb" "$tmp/libatomic.so.1" <<'PYDEB'
import io, sys, tarfile
data = open(sys.argv[1], "rb").read()
assert data[:8] == b"!<arch>\n", "no es un .deb"
pos = 8
while pos < len(data):
    name = data[pos:pos + 16].decode().strip().rstrip("/")
    size = int(data[pos + 48:pos + 58].decode().strip())
    body = data[pos + 60:pos + 60 + size]
    if name.startswith("data.tar"):
        with tarfile.open(fileobj=io.BytesIO(body)) as tar:
            member = tar.getmember("./usr/lib/aarch64-linux-gnu/libatomic.so.1.2.0")
            open(sys.argv[2], "wb").write(tar.extractfile(member).read())
        sys.exit(0)
    pos += 60 + size + (size % 2)
sys.exit("data.tar no encontrado en el .deb")
PYDEB
      mkdir -p "$lib_dir" && mv "$tmp/libatomic.so.1" "$lib_dir/"
      rm -rf "$tmp"
    fi
    export LD_LIBRARY_PATH="$lib_dir${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  fi
fi
echo "node $(node --version)"

npx --yes @redocly/cli@latest lint

mkdir -p portal/specs portal/assets

# Redoc standalone se vendorea una sola vez (no se descarga en cada build)
if [ ! -f portal/assets/redoc.standalone.js ]; then
  curl -sL -o portal/assets/redoc.standalone.js \
    "https://cdn.redoc.ly/redoc/latest/bundles/redoc.standalone.js"
fi

for api in "${APIS[@]}"; do
  npx --yes @redocly/cli@latest bundle "apis/$api/v0.1.0/openapi.yaml" \
    -o "portal/specs/$api.json" --ext json
done

python3 - <<'PYGEN'
import json

TEMPLATE = '<!DOCTYPE html>\n<html lang="es">\n<head>\n<meta charset="UTF-8">\n<meta name="viewport" content="width=device-width, initial-scale=1.0">\n<title>__TITLE__</title>\n<style>\n  html, body { margin: 0; padding: 0; }\n  #rp-resizer { position: fixed; top: 0; bottom: 0; width: 12px; cursor: col-resize; z-index: 40; }\n  #rp-resizer::after { content: ""; position: absolute; top: 0; bottom: 0; left: 5px; width: 2px;\n    background: transparent; transition: background .15s ease; }\n  #rp-resizer:hover::after { background: #186faf; }\n  #rp-ghost { display: none; position: fixed; top: 0; bottom: 0; width: 2px;\n    background: #186faf; z-index: 41; pointer-events: none; box-shadow: 0 0 0 1px rgba(24,111,175,.25); }\n  body.rp-dragging { cursor: col-resize; user-select: none; }\n</style>\n</head>\n<body>\n<div id="redoc"></div>\n<div id="rp-resizer" title="Arrastra para redimensionar el panel de ejemplos · doble clic para restablecer"></div>\n<div id="rp-ghost"></div>\n<script src="assets/redoc.standalone.js"></script>\n<script>\nconst spec = __SPEC__;\nconst el = document.getElementById("redoc");\nlet cur = Math.min(60, Math.max(22, parseFloat(localStorage.getItem("portal-rp-width")) || 40));\n\nfunction render(w) {\n  el.innerHTML = "";\n  Redoc.init(spec, {\n    disableSearch: true,\n    hideDownloadButton: false,\n    expandResponses: "200,201",\n    scrollYOffset: 0,\n    theme: {\n      sidebar: { width: "0px" },\n      rightPanel: { width: w + "%" },\n      breakpoints: { small: "0rem", medium: "0rem", large: "0rem" },\n      typography: {\n        fontFamily: \'-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif\',\n        headings: { fontFamily: \'-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif\' }\n      }\n    }\n  }, el);\n}\nrender(cur);\n\nconst rz = document.getElementById("rp-resizer");\nconst ghost = document.getElementById("rp-ghost");\nfunction place() { rz.style.left = "calc(" + (100 - cur) + "% - 6px)"; }\nplace();\nwindow.addEventListener("resize", place);\n\nlet dragging = false;\nrz.addEventListener("pointerdown", e => {\n  dragging = true; rz.setPointerCapture(e.pointerId);\n  ghost.style.display = "block"; ghost.style.left = e.clientX + "px";\n  document.body.classList.add("rp-dragging");\n});\nrz.addEventListener("pointermove", e => { if (dragging) ghost.style.left = e.clientX + "px"; });\nrz.addEventListener("pointerup", e => {\n  if (!dragging) return;\n  dragging = false; ghost.style.display = "none";\n  document.body.classList.remove("rp-dragging");\n  let w = Math.round((1 - e.clientX / window.innerWidth) * 100);\n  w = Math.min(60, Math.max(22, w));\n  if (w === cur) { place(); return; }\n  cur = w;\n  try { localStorage.setItem("portal-rp-width", w); } catch (err) {}\n  place(); render(w);\n});\nrz.addEventListener("dblclick", () => {\n  cur = 40;\n  try { localStorage.setItem("portal-rp-width", 40); } catch (err) {}\n  place(); render(40);\n});\n</script>\n</body>\n</html>\n'

TITLES = {
    "core-puntos": "Core de Puntos — Referencia de API",
    "participantes-membresias": "Core de Participantes — Referencia de API",
    "core-programa": "Core de Programa — Referencia de API",
    "core-catalogo": "Core de Catálogo — Referencia de API",
    "api-gateway": "API Gateway · API externa — Referencia",
}

for api, title in TITLES.items():
    spec = open(f"portal/specs/{api}.json").read()
    json.loads(spec)
    html = TEMPLATE.replace("__TITLE__", title).replace("__SPEC__", spec)
    open(f"portal/{api}.html", "w").write(html)
    print(f"portal/{api}.html generado")
PYGEN

python3 gen-gateway-rutas.py

echo "Portal regenerado. Abre portal/index.html"
