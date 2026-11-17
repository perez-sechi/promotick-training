#!/usr/bin/env python3
"""Genera portal/guias/gateway-rutas.html: el inventario COMPLETO de rutas que el
Gateway proxya para las apps first-party, derivado de los 4 contratos internos.
Se regenera en cada build — NUNCA se edita a mano (el contrato de cada Core manda).
"""
import json, html, os

BASE = os.path.dirname(os.path.abspath(__file__))
GW_HOST = "https://api.puntos.promotick.com/v1"

SPECS = [
    ("core-puntos", "Core de Puntos"),
    ("participantes-membresias", "Core de Participantes"),
    ("core-programa", "Core de Programa"),
    ("core-catalogo", "Core de Catálogo"),
]

# Consumidores: WEB=Participante (Web de Puntos/Web SaaS), ADM=Admin bespoke,
# SAAS=Admin SaaS, CON=Consola. SRV = solo servicio interno (el Gateway NO la enruta).
# Regla por (slug, tag) + overrides por operationId (la matriz de la guía de autorización).
TAG_RULES = {
    ("core-puntos", "balance"):      ["WEB", "ADM", "SAAS"],
    ("core-puntos", "movements"):    ["WEB", "ADM", "SAAS"],
    ("core-puntos", "redemptions"):  ["WEB", "ADM", "SAAS"],
    ("core-puntos", "accruals"):     ["ADM", "SAAS"],
    ("core-puntos", "reports"):      ["ADM", "SAAS"],
    # v0.2: procesos programados, política de vencimiento y aceleradores son
    # exclusivamente administrativos (ni Participante, ni Consola, ni externos).
    ("core-puntos", "jobs"):         ["ADM", "SAAS"],
    ("core-puntos", "expiration"):   ["ADM", "SAAS"],
    ("core-puntos", "accelerators"): ["ADM", "SAAS"],
    ("participantes-membresias", "participants"): ["ADM", "SAAS"],
    ("participantes-membresias", "memberships"):  ["ADM", "SAAS"],
    ("participantes-membresias", "profile-schemas"): ["ADM", "SAAS", "CON"],
    # Adjuntos de campos FILE (ADR-019): el participante sube/descarga los suyos
    # (self, el Gateway fuerza la pertenencia); los admins, los de su tenant.
    ("participantes-membresias", "profile-files"): ["WEB", "ADM", "SAAS"],
    # v0.2: ubigeos — maestro de plataforma de SOLO lectura (seed INEI, sin
    # escrituras en el tag): la Web arma los dropdowns de dirección en cascada.
    ("participantes-membresias", "geo"): ["WEB", "ADM", "SAAS"],
    # v0.2: referidos — la gestión (estados, batches) es de admins; el alta y
    # la vista self del participante web van por overrides (createReferral,
    # listReferrals). Los batches de estado heredan esta regla.
    ("participantes-membresias", "referrals"): ["ADM", "SAAS"],
    # v0.2: segmentos (targeting de banners/popups sobre campos dinámicos del
    # perfil, ADR-019) — definición y miembros solo para admins.
    ("participantes-membresias", "segments"): ["ADM", "SAAS"],
    # v0.2: aceptaciones de TyC (evidencia legal) — el reporte es de admins;
    # el registro (recordTermAcceptance) y la vista self van por overrides.
    ("participantes-membresias", "term-acceptances"): ["ADM", "SAAS"],
    ("core-programa", "programs"):   ["CON"],
    # Gestión de admins externos del tenant (ADR-020): en el Admin SaaS solo el
    # rol OWNER (el Gateway evalúa canal × rol); la Consola invita al primer
    # Propietario durante el alta.
    ("core-programa", "company-users"): ["SAAS", "CON"],
    ("core-programa", "settings"): ["ADM", "SAAS", "CON"],
    ("core-programa", "companies"):  ["ADM", "SAAS", "CON"],
    ("core-programa", "domains"):    ["SRV"],
    ("core-catalogo", "catalogs"):   ["ADM", "SAAS", "CON"],
    ("core-catalogo", "categories"): ["ADM", "SAAS", "CON"],
    ("core-catalogo", "products"):   ["ADM", "SAAS", "CON"],
    ("core-catalogo", "availability"): ["ADM", "SAAS", "CON"],
    ("core-catalogo", "assets"):     ["ADM", "SAAS", "CON"],
    ("core-catalogo", "merchandising"): ["ADM", "SAAS", "CON"],
    ("core-catalogo", "discounts"):  ["ADM", "SAAS", "CON"],
    ("core-catalogo", "branding"):   ["ADM", "SAAS", "CON"],
    ("core-catalogo", "modules"):    ["ADM", "SAAS", "CON"],
    ("core-catalogo", "banners"):    ["ADM", "SAAS", "CON"],
    ("core-catalogo", "content"):    ["ADM", "SAAS", "CON"],
    ("core-catalogo", "mail-templates"): ["ADM", "SAAS", "CON"],
    # v0.2: marcas — la escritura es coherente con products (ADM/SAAS/CON);
    # la lectura de la web va por override (listBrands: filtro por marca).
    ("core-catalogo", "brands"):     ["ADM", "SAAS", "CON"],
    # v0.2: reportes de navegación del catálogo (product-visits,
    # category-visits) — solo administrativos, como los reportes de puntos.
    ("core-catalogo", "reports"):    ["ADM", "SAAS"],
    # v0.2: analítica de visitas del programa (reports/visits, visit-summary)
    # — solo administrativos; la ingesta va por Kafka (web.visit.v1), no aquí.
    ("core-programa", "analytics"):  ["ADM", "SAAS"],
}

OP_OVERRIDES = {
    # Puntos: reversos, débito masivo y vistas admin no son de participante
    "reverseRedemption":   ["ADM", "SAAS"],
    "reverseMovement":     ["ADM", "SAAS"],
    "listRedemptions":     ["ADM", "SAAS"],
    "createRedemptionBatch":    ["ADM", "SAAS"],
    "getRedemptionBatchStatus": ["ADM", "SAAS"],
    # getRedemptionItems hereda la regla del tag redemptions (Participante self + Admins),
    # coherente con getRedemption: quien ve el estado de su canje ve sus líneas.
    # Participantes: self-service del participante y registro
    "getMyProfile":        ["WEB"],
    "updateMyProfile":     ["WEB"],
    "registerParticipant": ["WEB", "ADM", "SAAS"],
    # Esquema de perfil: la Web lo lee para renderizar el formulario dinámico;
    # la escritura (updateProfileSchema, option-batches, plantilla) hereda el tag.
    "getProfileSchema":    ["WEB", "ADM", "SAAS", "CON"],
    # Referidos: el participante web recomienda y ve SOLO los suyos (self —
    # el Gateway fuerza el referrerId del token, ignora el que venga en la
    # request); createAddressBatch/getAddressBatchStatus heredan el tag
    # participants (ADM, SAAS) y los status-batches heredan referrals (ADM, SAAS).
    "createReferral":      ["WEB", "ADM", "SAAS"],
    "listReferrals":       ["WEB", "ADM", "SAAS"],
    # Aceptaciones de TyC: SOLO el participante acepta (nadie acepta por otro);
    # el participante web además ve las suyas (self, participantId del token).
    "recordTermAcceptance": ["WEB"],
    "listTermAcceptances":  ["WEB", "ADM", "SAAS"],
    # Programa: lectura del programa para theming en runtime
    "getProgram":          ["WEB", "ADM", "SAAS", "CON"],
    "listBanners":         ["WEB", "ADM", "SAAS", "CON"],
    "listFaqs":            ["WEB", "ADM", "SAAS", "CON"],
    "listTerms":           ["WEB", "ADM", "SAAS", "CON"],
    "getProgramByDomain":  ["SRV"],
    # Catálogo: la lectura es de todos; el stock transaccional es solo servicio
    "listCatalogs":        ["WEB", "ADM", "SAAS", "CON"],
    "getCatalog":          ["WEB", "ADM", "SAAS", "CON"],
    "listCategories":      ["WEB", "ADM", "SAAS", "CON"],
    "listProducts":        ["WEB", "ADM", "SAAS", "CON"],
    "getProduct":          ["WEB", "ADM", "SAAS", "CON"],
    "getAvailability":     ["WEB", "ADM", "SAAS", "CON"],
    "listFeaturedProducts": ["WEB", "ADM", "SAAS", "CON"],
    "listPromotedProducts": ["WEB", "ADM", "SAAS", "CON"],
    "listDiscounts":       ["WEB", "ADM", "SAAS", "CON"],
    # Marcas: la web filtra productos por marca (lectura); las escrituras
    # (createBrand, updateBrand, changeBrandStatus) heredan el tag brands.
    "listBrands":          ["WEB", "ADM", "SAAS", "CON"],
    "decrementStock":      ["SRV"],
    "restoreStock":        ["SRV"],
}

BADGE = {
    "WEB":  ("Participante", "#2f8132"),
    "ADM":  ("Admin", "#186faf"),
    "SAAS": ("Admin SaaS", "#0e7490"),
    "CON":  ("Consola", "#7c3aed"),
    "SRV":  ("Solo servicio — NO enrutada", "#b91c1c"),
}
M_COLOR = {"get": "#2f8132", "post": "#186faf", "put": "#b45309", "patch": "#0e7490", "delete": "#b91c1c"}

def consumers(slug, tag, op_id):
    return OP_OVERRIDES.get(op_id) or TAG_RULES.get((slug, tag)) or ["ADM"]

rows_by_contract, totals = {}, {"ops": 0, "srv": 0}
for slug, nombre in SPECS:
    spec = json.load(open(f"{BASE}/portal/specs/{slug}.json"))
    rows = []
    for path, item in spec.get("paths", {}).items():
        for method in ("get", "post", "put", "patch", "delete"):
            op = item.get(method)
            if not op:
                continue
            op_id = op.get("operationId", "")
            tag = (op.get("tags") or ["?"])[0]
            cons = consumers(slug, tag, op_id)
            totals["ops"] += 1
            if cons == ["SRV"]:
                totals["srv"] += 1
            rows.append((tag, method, path, op.get("summary", ""), cons, op_id, slug))
    rows.sort(key=lambda r: (r[0], r[2], r[1]))
    rows_by_contract[nombre] = (slug, rows)

def render_row(tag, method, path, summary, cons, op_id, slug):
    srv = cons == ["SRV"]
    badges = " ".join(
        f'<span class="cbadge" style="background:{BADGE[c][1]}">{BADGE[c][0]}</span>' for c in cons)
    gw = f"{GW_HOST}{html.escape(path)}" if not srv else "— (mTLS interno)"
    link = f'../{slug}.html#tag/{tag}/operation/{op_id}'
    cls = ' class="srv"' if srv else ""
    doc = "" if srv else f'<a class="doc" href="{link}">Ver request / response →</a>'
    return f"""<tr{cls}>
      <td><span class="method" style="background:{M_COLOR[method]}">{method.upper()}</span></td>
      <td class="path"><a href="{link}">{html.escape(path)}</a><div class="gw">{gw}</div></td>
      <td>{html.escape(summary)}<div>{doc}</div></td>
      <td>{badges}</td>
    </tr>"""

sections = ""
for nombre, (slug, rows) in rows_by_contract.items():
    body = "\n".join(render_row(*r) for r in rows)
    sections += f"""
  <h2>{html.escape(nombre)} <span class="count">{len(rows)} operaciones</span></h2>
  <table>
    <tr><th style="width:64px"></th><th>Ruta (contrato interno → vía Gateway)</th><th>Operación</th><th>Quién puede llamarla</th></tr>
    {body}
  </table>"""

page = f"""<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Rutas del Gateway (generado)</title>
<link rel="stylesheet" href="_estilo.css">
<style>
  .method {{ display:inline-block; width:52px; text-align:center; color:#fff;
    font-size:10px; font-weight:700; border-radius:4px; padding:3px 0; }}
  .cbadge {{ display:inline-block; color:#fff; font-size:10px; font-weight:650;
    border-radius:999px; padding:2px 9px; margin:1px 2px 1px 0; white-space:nowrap; }}
  .path {{ font-family: ui-monospace, "SF Mono", Menlo, monospace; font-size:12.5px; }}
  .path a {{ color: var(--text); text-decoration: none; border-bottom: 1px dotted #9ca3af; }}
  .path a:hover {{ color: var(--accent); }}
  .gw {{ font-size:11px; color:var(--text-dim); margin-top:2px; }}
  .count {{ font-size:12px; font-weight:600; color:var(--text-dim); margin-left:8px; }}
  a.doc {{ font-size:11.5px; color:#186faf; text-decoration:none; font-weight:600; }}
  a.doc:hover {{ text-decoration:underline; }}
  tr.srv {{ background:#fff5f5; }}
  td {{ font-size:13px; vertical-align:top; }}
</style>
</head>
<body>
<article style="max-width:1120px">
  <div class="eyebrow">Guía · Generado automáticamente en cada build — no editar a mano</div>
  <h1>Las APIs para construir la Web y el Admin</h1>
  <p class="lead"><strong>¿Vas a construir la Web de Puntos o un Admin? Esta es tu lista completa.</strong>
  Las apps NUNCA se conectan a un Core directamente (viven en una VPC privada, sin
  IP pública): toda llamada va al <strong>Gateway</strong> — <code>{GW_HOST}</code> —
  usando estas {totals['ops']} rutas, que son las de los contratos internos proxyadas 1:1.
  Reportes, cargas masivas, contenido, catálogo, participantes: todo está aquí, con la URL
  completa vía Gateway debajo de cada ruta y los badges de quién puede llamarla.
  <strong>Haz clic en cualquier ruta (o en "Ver request / response") para abrir su
  documentación completa — parámetros, cuerpo, respuestas por código, errores y cURL —
  en el contrato del Core dueño.</strong> Las {totals['srv']} filas en rojo son
  servicio-a-servicio (el Gateway no las enruta jamás).
  Las 6 operaciones del contrato <em>Gateway · API externa</em> son OTRA cosa: la superficie
  para integraciones de terceros, no para las apps de la plataforma.</p>
{sections}
</article>
</body>
</html>
"""
open(f"{BASE}/portal/guias/gateway-rutas.html", "w").write(page)
print(f"gateway-rutas.html generado: {totals['ops']} operaciones ({totals['srv']} solo-servicio)")
