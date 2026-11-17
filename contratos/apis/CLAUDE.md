# apis · contratos OpenAPI 3.0.3
<!-- Capa de carpeta. Entre paréntesis, el fichero u operación de la que sale cada regla. «core-puntos» es
     apis/core-puntos/v0.1.0/openapi.yaml; los ficheros de contratos/ se citan por su nombre. -->
## Estructura
- Una carpeta por API y versión: `{api}/v0.1.0/openapi.yaml`. Las cinco siguen en 0.1.0 con `x-lifecycle: draft`;
  lo añadido después se marca «v0.2» en descripciones y comentarios, sin cambiar de carpeta. (`info` de cada
  contrato, `gen-gateway-rutas.py`)
- Cuatro Cores internos (`servers: http://{api}.internal/api/v1`, `x-audience: internal`, `security: internalAuth`)
  y el Gateway, única superficie pública (`x-audience: external`). (core-puntos `info`/`servers`, api-gateway, ADR-004)
- `info.description` dice de qué es dueño el Core y de qué no («Este Core NO registra participantes»). (core-puntos)
- Una API nueva se suma a `redocly.yaml`, a `APIS` y `TITLES` de `build-portal.sh`, a `SPECS` de
  `gen-gateway-rutas.py` y a la navegación de `portal/index.html`. (`build-portal.sh:8-10`)
## Operaciones
- `operationId` en camelCase verbo+recurso, `summary`, `description` funcional y un solo tag: el tag decide qué
  canales del Gateway la ven. (`API-STYLE-GUIDE.md`, `gen-gateway-rutas.py` `TAG_RULES`)
- Cada operación lleva `x-codeSamples` con un cURL completo: `Authorization`, `X-UIRequest`, `X-Correlation-Id` e
  `Idempotency-Key` si aplica. (core-puntos `getBalance`)
- Parámetros y respuestas comunes por `$ref` a `components`: `UIRequestHeader`, `CorrelationId`, `IdempotencyKey`;
  `BadRequest`, `Unauthorized`, `Forbidden`, `NotFound`, `InternalError`. (core-puntos)
- 409 y 422 van en línea, con `application/problem+json` y `Problem`, y la descripción dice cuándo ocurren y su
  `type`. (core-puntos `createAccrual`, core-catalogo `decrementStock`)
- Lo que reemplaza del sistema anterior (SP, controlador) va en
  `<details><summary>Nota de migración (monolito)</summary>`, nunca en el texto principal. (core-puntos `getBalance`)
- Cada CA de una historia que toca el contrato tiene un ejemplo con nombre en la respuesta que lo cumple, para que
  `../../qa/casos/PLAT-*.md` lo cite y el lint lo valide (`no-invalid-media-type-examples: error`). (propuesta;
  `redocly.yaml`)
## Schemas
- Toda propiedad lleva `example`, salvo boolean, enum y binary; nada de `"string"`. (`API-STYLE-GUIDE.md`)
- Ids con prefijo legible (`prt_`, `mov_`, `cat_`…); un prefijo nuevo se añade a la lista de `API-STYLE-GUIDE.md`
  en el mismo PR. (`API-STYLE-GUIDE.md`)
- Listados: `page` base 0, `size` de 1 a 100 (20 por defecto); respuesta `items`, `page`, `size`, `totalItems`,
  `totalPages`; Excel con `format=xlsx`. (`API-STYLE-GUIDE.md`, core-puntos `listMovements`)
- Instantes en `date-time` con zona (`"2026-08-15T14:30:00Z"`); fechas contables en `date`. (core-puntos `Balance`,
  `AccrualRequest`)
- Los enums heredados del sistema anterior lo dicen en su `description`. (core-puntos `MovementType`)
## Reglas de la plataforma
- Errores sólo en RFC 9457 con `correlationId`; 422 para reglas de negocio y 409 para duplicados o una
  `Idempotency-Key` reutilizada con otro cuerpo. (`API-STYLE-GUIDE.md`)
- Creación con efecto económico o de alta: `Idempotency-Key`, salvo clave natural documentada en el contrato.
  (`API-STYLE-GUIDE.md`, participantes-membresias `recordTermAcceptance`)
- Cargas masivas: archivo en `multipart/form-data` (`file`) → 202 con `batchId` y `statusUrl`; nunca filas JSON en
  el cuerpo. (`API-STYLE-GUIDE.md`)
- Nada de rutas ambiguas: un literal no convive con `{variable}` en el mismo segmento; `/participants/me` vale
  porque el parámetro exige el prefijo `prt_`. (`redocly.yaml` `no-ambiguous-paths`, participantes-membresias
  `getMyProfile`)
- Lo del participante es *self*: el Gateway fuerza el `participantId` del token e ignora el de la petición.
  (`portal/guias/gateway-autorizacion.html`)
- Si una operación o un tag nuevos cambian quién la ve, actualiza `TAG_RULES` u `OP_OVERRIDES` en
  `gen-gateway-rutas.py`. (`.github/PULL_REQUEST_TEMPLATE.md`)
- Español neutro con «tú», nunca voseo; prohibidos «panimilla», «framework-api-client» e «IdP corporativo del
  cliente». (`API-STYLE-GUIDE.md`)
