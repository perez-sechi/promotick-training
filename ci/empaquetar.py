"""Arma piloto.tar.gz, el paquete que ci/deploy.py sube al contenedor del piloto en DEV002.

Publica el portal de documentación que deja build-portal.sh en portal/ (hay que generarlo
antes). El servidor sólo acepta index.html, healthz y version.json, y el paquete no puede
pasar de 512 KB, así que el portal entero se mete en un único index.html:

- Cada página (las cinco de las APIs y las guías) va dentro como texto y el menú la abre
  en el iframe como blob; los enlaces entre páginas se redirigen al menú.
- La hoja de estilo de las guías se incrusta. Redoc y Mermaid no caben: se cargan de
  jsDelivr en la versión vendoreada en portal/assets/, con integridad SRI calculada de esos
  mismos ficheros, así que el navegador rechaza cualquier otro contenido.

Sólo usa la stdlib de Python.
"""
import base64
import gzip
import hashlib
import json
import os
from pathlib import Path
import re
import tarfile

commit = os.environ["GIT_COMMIT"]
build = os.environ["BUILD_NUMBER"]
assert re.fullmatch(r"[0-9a-f]{40}", commit)
assert re.fullmatch(r"[0-9]{1,10}", build)

PORTAL = Path("portal")
CDN = {
    "assets/redoc.standalone.js": "https://cdn.jsdelivr.net/npm/redoc@2.5.3/bundles/redoc.standalone.js",
    "assets/mermaid.min.js": "https://cdn.jsdelivr.net/npm/mermaid@11.16.1/dist/mermaid.min.js",
}
VERSIONES = {"assets/redoc.standalone.js": '"2.5.3"', "assets/mermaid.min.js": 'version:"11.16.1"'}


def leer(ruta):
    fichero = PORTAL / ruta
    if not fichero.is_file():
        raise SystemExit(f"Falta {fichero}: ejecuta antes bash build-portal.sh")
    return fichero.read_text()


def script_cdn(asset):
    vendoreado = (PORTAL / asset).read_bytes()
    assert VERSIONES[asset].encode() in vendoreado, f"{asset} ya no es la versión de {CDN[asset]}: actualiza CDN"
    sri = "sha384-" + base64.b64encode(hashlib.sha384(vendoreado).digest()).decode()
    return f'<script src="{CDN[asset]}" integrity="{sri}" crossorigin="anonymous"></script>'


shell = leer("index.html")
rutas = sorted(set(re.findall(r'data-src="([\w./-]+\.html)"', shell)))
assert rutas, "portal/index.html no enlaza ninguna página"

# Va dentro de cada página: los enlaces relativos (a otra página del portal) los abre el menú.
ENLACES = """<script>
document.addEventListener('click', function (e) {
  var a = e.target.closest && e.target.closest('a[href]');
  if (!a) return;
  var href = a.getAttribute('href');
  if (/^([a-z][a-z0-9+.-]*:|#)/i.test(href)) return;
  e.preventDefault();
  parent.portalAbrir(href, __RUTA__);
});
</script>
"""

paginas = {}
for ruta in rutas:
    html = leer(ruta)
    carpeta = ruta.rsplit("/", 1)[0] + "/" if "/" in ruta else ""
    for asset in CDN:
        relativo = os.path.relpath(asset, carpeta or ".")
        html = html.replace(f'<script src="{relativo}"></script>', script_cdn(asset))
    if '<link rel="stylesheet" href="_estilo.css">' in html:
        html = html.replace('<link rel="stylesheet" href="_estilo.css">', "<style>\n" + leer(carpeta + "_estilo.css") + "</style>")
    assert "</body>" in html, ruta
    html = html.replace("</body>", ENLACES.replace("__RUTA__", json.dumps(ruta)) + "</body>", 1)
    restos = re.findall(r'(?:src|href)="(?![a-z][a-z0-9+.-]*:|#)([^"]+\.(?:js|css))"', html)
    assert not restos, f"{ruta} todavía carga ficheros locales: {restos}"
    paginas[ruta] = html

# El menú abre cada página como blob en lugar de pedirla al servidor. Las páginas van
# comprimidas (gzip en base64) y el navegador las descomprime con DecompressionStream:
# el servidor de DEV002 rechaza un index.html de 1 MB sin comprimir.
NAVEGACION = """<script>
const PORTAL_PAGINAS = (async () => {
  const bytes = Uint8Array.from(atob('__PAGINAS__'), c => c.charCodeAt(0));
  const flujo = new Blob([bytes]).stream().pipeThrough(new DecompressionStream('gzip'));
  return JSON.parse(await new Response(flujo).text());
})();
const portalBlobs = {};
async function portalUrl(base, hash) {
  const paginas = await PORTAL_PAGINAS;
  if (!portalBlobs[base]) {
    portalBlobs[base] = URL.createObjectURL(new Blob([paginas[base]], {type: 'text/html'}));
  }
  return portalBlobs[base] + (hash ? '#' + hash : '');
}
async function portalAbrir(href, desde) {
  const destino = new URL(href, 'https://portal.invalid/' + desde);
  const base = destino.pathname.slice(1);
  const hash = destino.hash.slice(1);
  if (!(base in await PORTAL_PAGINAS)) return;
  const sel = hash
    ? `.nav-item[data-src="${base}"][data-hash="${hash}"]`
    : `.nav-item[data-src="${base}"]:not([data-hash])`;
  const item = document.querySelector(sel) || document.querySelector(`.nav-item[data-src="${base}"]:not([data-hash])`);
  if (item) {
    const group = item.closest('details.group');
    if (group) group.open = true;
    navigate(item);
  }
  if (!item || (hash && item.dataset.hash !== hash)) {
    document.getElementById('frame').src = await portalUrl(base, hash);
    currentBase = base;
  }
}
</script>
"""
datos = base64.b64encode(gzip.compress(json.dumps(paginas, ensure_ascii=False).encode(), 9, mtime=0)).decode()
assert shell.count("frame.src = url;") == 1, "portal/index.html cambió: revisa cómo carga las páginas"
shell = shell.replace("frame.src = url;", "portalUrl(base, hash).then(u => { frame.src = u; });")
marca = "<script>\n  const frame = document.getElementById('frame');"
assert shell.count(marca) == 1, "portal/index.html cambió: revisa dónde empieza su script"
shell = shell.replace(marca, NAVEGACION.replace("__PAGINAS__", datos) + marca)

output = Path("dist")
output.mkdir(exist_ok=True)
(output / "index.html").write_text(shell)
(output / "version.json").write_text(json.dumps(
    {"application": "promotick-proyecto-piloto", "commit": commit, "build": build}) + "\n")
(output / "healthz").write_text("ok\n")

with tarfile.open("piloto.tar.gz", "w:gz") as archive:
    for path in sorted(output.iterdir()):
        archive.add(path, arcname=path.name)
indice = (output / "index.html").stat().st_size
assert indice < 524288, f"index.html ocupa {indice} bytes: el servidor no admite más de 524288"
tamano = Path("piloto.tar.gz").stat().st_size
assert tamano < 524288, f"piloto.tar.gz ocupa {tamano} bytes: el servidor no admite más de 524288"
print(f"Portal empaquetado en un solo index.html ({len(paginas)} páginas, {indice} bytes): piloto.tar.gz, {tamano} bytes")
