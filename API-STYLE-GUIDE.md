# Style Guide de APIs — Plataforma de Puntos

Reglas obligatorias para todo contrato OpenAPI de `apis/`. El ruleset de
`redocly.yaml` valida automáticamente lo validable; el resto se exige en revisión
de PR (ver plantilla). La guía navegable equivalente vive en el portal
(Guías → Convenciones de API).

## Diseño de recursos
- Rutas en inglés, recursos en plural: `/participants`, `/companies`, `/programs`.
- **Sin ambigüedad literal-vs-variable** en un mismo segmento: un literal nunca
  convive con `{param}` (por eso `/domains/{domain}/program` y no
  `/programs/by-domain/{domain}`; por eso `/product-batches` y no `/products/bulk`).
- `operationId` en camelCase verbo+recurso: `createRedemption`, `listCompanies`.
- Identificadores con prefijo legible: `prt_` participante, `emp_` Empresa,
  `prg_` programa, `cat_` catálogo, `ctg_` categoría, `prd_` producto,
  `rdm_` canje, `mov_` movimiento, `bat_` lote, `dsc_` descuento, `bnr_` banner,
  `faq_`, `trm_`, `ast_` asset, `seg_` segmento, `inv_` invitación,
  `usr_ext_` admin externo del tenant, `usr_int_` ejecutivo interno Promotick,
  `acc_` acelerador, `run_` corrida de proceso programado, `brd_` marca,
  `ref_` referido, `tac_` aceptación de TyC. Excepción: el ubigeo usa el **código INEI como id natural**
  (ej. `150141` = Santiago de Surco), sin prefijo — es un maestro de plataforma.

## Errores
- Un solo formato: **Problem Details (RFC 9457)**, media type `application/problem+json`,
  miembros `type` (URI estable — lo que el consumidor evalúa programáticamente),
  `title`, `status`, `detail`, `instance`, más la extensión `correlationId`.
- `422` para reglas de negocio; `409` para duplicados e `Idempotency-Key` reutilizada
  con cuerpo distinto; nunca códigos numéricos mágicos en el body.

## Idempotencia
- Toda creación con efecto económico o de alta exige header `Idempotency-Key` (UUID) —
  salvo recursos cuya **clave natural de idempotencia** esté documentada en el propio
  contrato (ej. `term-acceptances`: participante + termId + termVersion → repetir
  responde `200` con el registro original, sin header).
- Repetir con la misma key y el mismo cuerpo → `200` con el resultado original.
- Misma key con cuerpo distinto → `409`.

## Paginación
- Query `page` (base 0) y `size` (default 20, máx 100).
- Respuesta: `items`, `page`, `size`, `totalItems`, `totalPages` — sin endpoints
  separados de "contar".

## Headers
- APIs internas: `Authorization` (Bearer), `X-UIRequest` (SOLO lo fabrica el Gateway,
  firmado) y `X-Correlation-Id` — requeridos vía `$ref` a components.
- API externa: `X-Correlation-Id` opcional (el Gateway lo genera si falta y siempre
  lo devuelve).

## Cargas masivas
- Archivo tal cual (`multipart/form-data`, campo `file`) → `202` + `batchId` +
  `statusUrl`; estado con `errors[]` por fila. Nunca filas JSON en el body.

## Versionado
- Path `/api/v1/…` (solo cambia en rupturas); contrato `vX.Y.Z` en `apis/`;
  eventos Kafka con sufijo `.v1`.

## Documentación por operación (checklist de PR)
- `operationId` + `summary` + `description` funcional (la trazabilidad al monolito
  va en un desplegable `<details>`, nunca como texto principal).
- Todas las respuestas relevantes (éxito y errores) documentadas.
- `security` declarado; headers obligatorios referenciados.
- Al menos un ejemplo de response y un `x-codeSamples` (cURL) con la llamada completa.
- **Toda propiedad de schema con `example`** (salvo boolean/enum/binary) — sin
  placeholders tipo `"string"`.

## Idioma y terminología
- Español neutro con "tú" — nunca voseo.
- Prohibido: "panimilla" (es **Empresa**), "framework-api-client" (legacy),
  "IdP corporativo del cliente" (es **Microsoft Entra ID**), "RFC 7807" salvo
  en la frase "obsoleta a RFC 7807".
