# PLAT-19 · Dar acceso a los integradores externos de una aplicación cliente

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-19 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **integrador externo de una aplicación cliente** quiero **consultar saldo, movimientos y catálogo, acreditar
> puntos y ejecutar canjes en el programa al que está vinculado mi client, identificando al participante por su
> documento**, para **integrar mis sistemas sin entrar a la red privada y sin poder tocar otro programa**.

**Contrato:** `contratos/apis/api-gateway/v0.1.0/openapi.yaml`, sus seis operaciones (tags `points` y `catalog`).
Decisiones: ADR-004 (Gateway como única superficie pública), ADR-001 (un client por integración) y dos pendientes que
bloquean la implementación, no la especificación: ADR-016 (tecnología del Gateway) y ADR-013 (mTLS hacia los Cores).
Borrador de la IA: lo revisa y aprueba una persona.

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el integrador:** con un token `client_credentials` consulta y opera los puntos y el catálogo del
  programa de su client, nombrando al participante por `documentType` y `documentNumber`, sin conocer los `prt_…`.
- **Qué consigue el programa:** un solo borde para scopes, rate limiting, auditoría (`channel` `API_EXTERNA`) y
  revocación (ADR-004, «Consecuencias»). Para Bim, la sección 5 dice qué cabe de sus tres integradores y qué es hueco.
- **Por qué ahora:** la épica deja el acceso externo para el final (§4); en Bim, los puntos llegan sólo por el
  datalake. La prioridad: P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Lo que significa cada respuesta: el saldo (PLAT-9), los movimientos (PLAT-10), la acreditación (PLAT-7), el canje
  (PLAT-13) y el producto (PLAT-14). Aquí, sólo lo que añade el borde (S-01).
- Emitir el token de un participante a pedido de un tercero (Bim `POST /auth/token` y `/auth/token/refresh`): no hay
  operación; necesitaría una ADR nueva que matice ADR-001 y ADR-004 (P-05).
- Exportar al datalake participantes, cupones y consumos por fecha (Bim `GET /datalake/v1/export/…`): no hay
  operación externa (P-06). El consumo y el reporte de consumos de ValidCode: PLAT-18. El lote: PLAT-8 (P-04).
- Las rutas first-party (webs y admins), que el Gateway pasa 1:1 a los Cores (guía «Gateway: rutas y
  autorización»), y la resolución del dominio, que responde el Core de Programa (PLAT-2).
- Elegir la tecnología del Gateway (ADR-016) y el mTLS (ADR-013): decisiones, no historias (épica §1).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | PLAT-19 es el borde: credenciales, scopes, programa por token, documento → participante, rate limit, correlación y errores. `getExternalBalance` y `listExternalMovements` también figuran en PLAT-9 y PLAT-10: allí va el contenido; aquí, el acceso | Jefe de proyecto | Pendiente |
| S-02 | Un documento registrado sólo en otro programa responde 404, igual que uno no registrado: el client no puede nombrar otro programa (`NotFound`: «no encontrado dentro del programa del client») | Arquitectura | Pendiente |
| S-03 | `points:read` da saldo y movimientos; `points:write`, acreditar y canjear; `catalog:read`, productos (descripción de `externalOAuth`, matriz de la guía). Ningún scope incluye a otro; sin el suyo, 403 | Arquitectura | Pendiente |
| S-04 | `from` y `to` incluyen el día entero en hora de Lima (C-E11); el contrato externo no dice si son inclusivos | Arquitectura | Pendiente |
| S-05 | `points` 0 responde 400 (el schema exige `minimum: 1`); el 422 «puntos fuera de rango» es por un máximo que el contrato no fija (P-07) | Arquitectura | Pendiente |
| S-06 | Cada integrador tiene su client, con sólo los scopes que usa («clients dedicados por integración externa», ADR-001) | Arquitectura | Pendiente |
| S-07 | El Gateway llama a los Cores con un `X-UIRequest` con el `programId` del client y `channel` `API_EXTERNA` (T-01, `UIRequestClaims`) | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; «ahora» = 2026-12-01T10:00:00-05:00. Salvo que el CA diga otra cosa, llama `cli_p19n01`
(`prg_bim`, los tres scopes) y el documento es DNI `00000001` (`prt_sint01`). Toda respuesta trae `X-Correlation-Id`;
todo error es `application/problem+json` (T-02).

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `getExternalBalance` | 200: `programId` `prg_bim`, `documentType` `DNI`, `documentNumber` `00000001`, `available` 1000, `accrued` 1500, `redeemed` 500, `pending` 0, `expired` 0 |
| CA-02 | Saldo de DNI `00000099` (no registrado) y de DNI `00000051` (registrado sólo en `prg_el-tornillo`) | 404 en los dos, sin datos del participante (S-02) |
| CA-03 | `cli_p19n51` (de `prg_el-tornillo`) pide el saldo de DNI `00000051` | 200 con `programId` `prg_el-tornillo`: el programa sale del token; la petición no lo lleva |
| CA-04 | Saldo sin `documentNumber`; sin `Authorization`; con un token vencido o de otro emisor | 400; 401; 401 |
| CA-05 | `cli_p19n03` (sólo `catalog:read`) pide saldo y movimientos | 403 en los dos (S-03) |
| CA-06 | `listExternalMovements` con `page=0&size=1` | 200: 1 item, `page` 0, `size` 1, `totalItems` 2, `totalPages` 2 (T-04) |
| CA-07 | `size=1` y `size=100`; `size=0`, `size=101` y `page=-1` | 200; 400 en los tres (C-E07: Bim admite hasta 1000) |
| CA-08 | `from=2026-11-20&to=2026-11-20`; `from=2026-11-21` | Sólo `mov_p19n02` (12:00 del 20 en Lima); 200 con `items` vacío y `totalItems` 0 (S-04) |
| CA-09 | `type=CANJE_NORMAL`; `type=OTRO` | Sólo `mov_p19n02`; 400 |
| CA-10 | `createExternalAccrual` a DNI `00000002`: 1 punto, `Idempotency-Key` K1, `reference` `INVOICE` `fac-p19n01`, `effectiveDate` 2026-12-01 | 201: `type` `CARGA_MANUAL` (único origen de `AccrualRequest`), `points` 1, `balanceAfter` 1, la misma `reference`. En core-puntos, el movimiento es de `prg_bim` con `channel` `API_EXTERNA` (S-07) |
| CA-11 | CA-10 otra vez con K1 y el mismo cuerpo; después K1 con `points` 2 | 200 con el mismo `id` y `balanceAfter` 1 (no acredita dos veces); 409 (T-03) |
| CA-12 | Acreditación con `points` 0; acreditación sin `Idempotency-Key` | 400 en las dos, sin movimiento (S-05) |
| CA-13 | Acreditación a DNI `00000003` (`prt_sint03`, `DISABLED`) | 422 (participante deshabilitado), sin movimiento |
| CA-14 | `cli_p19n02` (sólo `points:read`) acredita y canjea | 403 en las dos, sin movimiento |
| CA-15 | `createExternalRedemption` de 1000 puntos, K2, `reference` `ORDER` `pos-p19n01` | 201: `points` −1000, `balanceAfter` 0 |
| CA-16 | Canje de 1001 puntos | 422 `https://apis.promotick.com/problems/insufficient-balance`, sin débito |
| CA-17 | Canje de DNI `00000003` (`DISABLED`) | 422 `participant-disabled`, sin débito |
| CA-18 | `listExternalProducts` de `cat_bim_main`; con `categoryId=ctg_p19n02` | 200 con `prd_p19n01` y `prd_p19n02`, nunca `prd_p19n51`; con la categoría, sólo `prd_p19n02` |
| CA-19 | `getExternalProduct` `cat_bim_main` / `prd_p19n01`; `prd_p19n51` y `prd_p19n99` bajo `cat_bim_main` | 200: `catalogId` `cat_bim_main`, `name`, `categoryId` `ctg_p19n01`, `points` 500, `status` `ACTIVE`, `stock` 10; 404 en los otros dos |
| CA-20 | Productos de `cat_el-tornillo_main` (de otro programa); de `cat_p19n99` (no existe) | 403; 404 |
| CA-21 | `cli_p19n02` (sin `catalog:read`) lista productos | 403 |
| CA-22 | `cli_p19n01` pide `GET /points/reports/movements`, ruta interna que la matriz no da al cliente externo | 403 del Gateway, sin datos |
| CA-23 | Saldo sin `X-Correlation-Id`; con `X-Correlation-Id: c0rr-p19n01` | La respuesta trae uno generado; trae `c0rr-p19n01`. En un error, el Problem lleva el mismo `correlationId` |
| CA-24 | `cli_p19n01` hace N peticiones en la ventana del rate limit y una más; espera `Retry-After` y repite | Las N: 200; la N+1: 429 con `Retry-After` (segundos, entero) y Problem; después, 200. N y ventana: **pendiente de P-02** |
| CA-25 | `cli_p19n51` agota su límite; `cli_p19n01` pide su saldo en ese momento | `cli_p19n01` recibe 200: el límite es por client (ADR-004) |
| CA-26 | Falla interna del Core de Puntos al pedir el saldo | 500 con `correlationId`, sin datos parciales |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de `api-gateway/v0.1.0/openapi.yaml` salvo que se diga otra fuente):
- Cada client `client_credentials` está vinculado a UN programa en su alta; el Gateway lo lee del token y la petición
  no lleva programa: «no existe forma de consultar otro» (`info`, ADR-004). Un `catalogId` ajeno, 403.
- El participante se identifica por `documentType` + `documentNumber`; el Gateway resuelve el `prt_…` contra el Core
  de Participantes (`getExternalBalance`).
- Scopes `points:read`, `points:write`, `catalog:read` (`externalOAuth`); la matriz de la guía «Gateway: rutas y
  autorización» da al cliente externo saldo, movimientos, canje, acumulación y catálogo; todo lo demás, 403. Rate
  limiting por client: 429 con `Retry-After`. `X-Correlation-Id` opcional: si falta, el Gateway lo genera y siempre
  lo devuelve. Errores RFC 9457 (`info`).
- Acreditar y canjear exigen `Idempotency-Key` (UUID): misma clave y cuerpo, 200 con el original; otro cuerpo, 409
  (T-03). `points` ≥ 1. Listados con `page` desde 0 y `size` de 1 a 100, 20 por defecto (T-04).

| Integrador de Bim («Contratos de integración») | En la plataforma | Estado |
|------|------|------|
| Datalake · `POST /datalake/v1/events` (hasta 10 000 por envío) | `createExternalAccrual`, de uno en uno, una `Idempotency-Key` por evento | Cabe sin lote (C-E08, P-04); puntos por código de evento (P-E12); `userId` → documento (C-E02, P-E02) |
| Datalake · `GET /datalake/v1/export/{users,coupons,redemptions}` | Ninguna operación externa | Hueco (P-06); `redemptions` son consumos (C-E16) |
| Emisor de tokens · `POST /auth/token`, `/auth/token/refresh` | Ninguna: el participante entra por el BFF (guía «Autenticación y UIRequest») | Hueco (P-05) |
| ValidCode · `POST /validcode/exchange`, `/validcode/report/consumos` | Ninguna | Hueco: PLAT-18 |
| Todos · usuario Basic con un rol por ruta | Client vinculado a un programa, con scopes | C-E09 (P-01) |

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Paginación | `size` 0 / 1 / 100 / 101; `page` −1 / 0 | 400 / 200 / 200 / 400; 400 / 200 |
| Rango de fechas | `to` = día del movimiento / día siguiente como `from` | Sale / no sale (S-04) |
| Puntos | `points` 0 / 1 | 400 / 201 |
| Saldo justo / uno más | Canje de 1000 / 1001 con `available` 1000 | 201 / 422 |
| Idempotencia | K1 mismo cuerpo / otro cuerpo | 200 / 409 |
| Scope | Con el suyo / sin él | 200 o 201 / 403 |
| Rate limit | Petición N / N+1 | 200 / 429 (P-02) |
| Programa | Catálogo propio / ajeno / inexistente | 200 / 403 / 404 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una API servidor a servidor, sin pantallas. Respuestas del contrato:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 200 | Consulta; reintento idempotente | `ExternalBalance`, `MovementPage`, `ProductPage`, `Product` o el `ExternalMovement` original |
| 201 | Acreditación o canje registrados | `ExternalMovement` |
| 400 | Falta un parámetro requerido; `size`, `page`, `type` o `points` fuera del schema; sin `Idempotency-Key` | Problem |
| 401 | Token ausente, inválido o vencido | Problem |
| 403 | Sin el scope; catálogo de otro programa; ruta que la matriz no da al cliente externo | Problem |
| 404 | Participante, catálogo o producto que no existe en el programa del client | Problem |
| 409 | Misma `Idempotency-Key` con otro cuerpo | Problem |
| 422 | `insufficient-balance`; `participant-disabled`; puntos fuera de rango | Problem |
| 429 | Rate limit del client excedido | Problem y `Retry-After` |
| 500 | Error interno | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base común: `qa/casos/datos-sinteticos.md` (`prg_bim`, `prg_el-tornillo`, sus catálogos, `prt_sint01`, `prt_sint02`,
`prt_sint03`, `prt_sint51`). «Ahora» = **2026-12-01T10:00:00-05:00**. Todo sintético: el secreto de cada client y la
llave de los tokens se generan al arrancar la prueba; nunca en el repositorio (`base/CLAUDE.md`).

| Client | Programa | Scopes | Para qué |
|--------|----------|--------|----------|
| `cli_p19n01` | `prg_bim` | `points:read points:write catalog:read` | Casi todos los CA |
| `cli_p19n02` | `prg_bim` | `points:read` | CA-14, CA-21 |
| `cli_p19n03` | `prg_bim` | `catalog:read` | CA-05 |
| `cli_p19n51` | `prg_el-tornillo` | los tres | CA-03, CA-25 |

| Dato | Qué es | Para qué |
|------|--------|----------|
| `mov_p19n01` | `prt_sint01`, `CARGA_MANUAL` +1500, 2026-11-10T09:00:00-05:00 | CA-01, CA-06…09 |
| `mov_p19n02` | `prt_sint01`, `CANJE_NORMAL` −500, 2026-11-20T12:00:00-05:00 | Ídem; deja `available` 1000 |
| `prt_sint02` | Sin movimientos (saldo 0) | CA-10, CA-11 |
| DNI `00000099` | No registrado en ningún programa | CA-02 |
| `prd_p19n01` | `cat_bim_main`, `ctg_p19n01`, `ACTIVE`, 500 puntos, stock 10 (el precio en puntos: C-E14) | CA-18, CA-19 |
| `prd_p19n02` | `cat_bim_main`, `ctg_p19n02`, `ACTIVE` | CA-18 |
| `prd_p19n51` | `cat_el-tornillo_main` | CA-18, CA-19 |
| `prd_p19n99`, `cat_p19n99` | No existen | CA-19, CA-20 |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Quién da de alta un client, lo vincula al programa, le da scopes, rota su secreto y lo revoca? El contrato dice «quedó vinculado a UN programa al momento de su alta», pero no hay operación ni historia (C-E09) | Arquitectura | 2026-11-24 | — |
| P-02 | ¿Cuál es el rate limit por client (peticiones y ventana)? ¿Es igual para todos los clients? Bloquea CA-24 | Arquitectura | 2026-11-24 | — |
| P-03 | ADR-016 y ADR-013 están pendientes: ¿con qué y dónde se construye el Gateway del piloto? Sin eso, la historia se especifica pero no se programa | Arquitectura | 2026-11-24 | — |
| P-04 | La matriz da al cliente externo «Acumulación (individual y batch)», pero el contrato externo sólo tiene `createExternalAccrual`: ¿falta una operación externa de lote o sobra el «batch» de la matriz? | Arquitectura | 2026-11-24 | — |
| P-05 | En Bim, un integrador pide el token del participante; en la plataforma, el participante entra por el BFF con Direct Access Grant. ¿Cómo entra el participante de la aplicación cliente? ¿Hace falta una ADR? | Arquitectura | 2026-11-24 | — |
| P-06 | ¿Se necesitan exportaciones por fecha (participantes, cupones, consumos) para el datalake? ¿Con qué datos personales y qué scope? | Negocio | 2026-11-24 | — |
| P-07 | ¿Cuál es el máximo de `points` («puntos fuera de rango», 422)? ¿Qué `origin` pone el Gateway al canje externo (`CANJE_NORMAL` o `CANJE_MANUAL`)? | Arquitectura | 2026-11-24 | — |
| P-08 | ¿Qué valores admite `documentType`? Uno desconocido, ¿400 o 404? (C-E02, P-E02) | Negocio | 2026-11-24 | — |
| P-09 | ¿Qué responde un `from` posterior a `to`? ¿Y una `page` más allá de la última? | Arquitectura | 2026-11-24 | — |

Además, de la épica: P-E01 (stack), P-E02 (usuario de Bim ↔ documento), P-E05 (quién traduce errores y paginación
de Bim), P-E09 (definición de hecho), P-E11 (prioridad), P-E12 (puntos por código de evento). Conflictos: C-E02,
C-E06, C-E07, C-E08, C-E09, C-E11, C-E16.

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) (§4, fila PLAT-19; §5, C-E09) |
| Contrato | [`api-gateway/v0.1.0/openapi.yaml`](../../contratos/apis/api-gateway/v0.1.0/openapi.yaml): `getExternalBalance`, `listExternalMovements`, `createExternalAccrual`, `createExternalRedemption`, `listExternalProducts`, `getExternalProduct` |
| Guías | [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) (matriz), [`uirequest.html`](../../contratos/portal/guias/uirequest.html) |
| ADR | [ADR-001](../../contratos/adrs/ADR-001.md), [ADR-004](../../contratos/adrs/ADR-004.md), [ADR-013](../../contratos/adrs/ADR-013.md) (pendiente), [ADR-016](../../contratos/adrs/ADR-016.md) (pendiente) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html) «Alcance › Contratos de integración», «Vista general › Quién entra y cómo», «Seguridad › Api» |
| Especificación (`spec.md`) y plan (`plan.md`) | pendiente · `docs/specs/api-gateway/` |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-19-integradores-gateway.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-19-integradores-gateway.md` |
| Historia en Jira | `PLAT-19` (provisional, P-E10) |
| Pull request | pendiente |
