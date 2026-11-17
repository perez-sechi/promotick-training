# PLAT-9 · Consultar el saldo del participante

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-9 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **aplicación cliente o integrador externo** quiero **consultar el saldo de puntos de un participante, con su
> desglose** para **mostrarle cuántos puntos tiene para canjear y de dónde sale esa cifra**.

**Fuentes:** core-puntos `getBalance` y api-gateway `getExternalBalance`; la épica
[`PLAT-1-epica.md`](PLAT-1-epica.md); Bim, «Alcance › El recorrido del participante» y «Reglas del negocio › Puntos
y niveles». Borrador de la IA: lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue la aplicación cliente:** en una sola llamada, el saldo del participante con su desglose:
  `available`, `accrued`, `redeemed`, `pending`, `expired` y `lastUpdatedAt` (core-puntos `getBalance`, schema
  `Balance`). El integrador externo obtiene lo mismo identificando al participante por su documento, sin conocer su
  `prt_` (api-gateway `getExternalBalance`).
- **Qué consigue la aplicación de referencia:** Bim muestra «nivel y puntos», y «los puntos vigentes del
  participante definen su nivel» («Alcance › El recorrido del participante»). Antes de calcular el nivel (PLAT-12)
  hay que saber qué cifra del saldo son esos puntos (P-01).
- **Por qué ahora:** PLAT-12, PLAT-13 y PLAT-19 dependen de esta historia (épica §4, «Depende de»). Si entra en la
  primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Los movimientos que componen el saldo: PLAT-10.
- Acreditar (PLAT-7, PLAT-8), canjear y revertir (PLAT-13) y vencer puntos (PLAT-11): aquí sólo se lee su efecto.
- El nivel del participante: PLAT-12.
- El saldo de todos los participantes a una fecha de corte (`reportAccountStatements`): PLAT-20.
- Lo que el Gateway aplica a cualquier ruta: la regla *self* (fuerza el `participantId` del participante), el alta
  del client `client_credentials`, sus scopes y el rate limiting (`429`). Es de PLAT-19 y de
  `portal/guias/gateway-autorizacion.html`; aquí sólo se prueba lo que responde la operación.
- Un campo «puntos vigentes» distinto de `available`: el contrato no lo tiene. Si hace falta, lo decide P-01 con un
  cambio de contrato.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | `available` = `accrued` − `redeemed` − `expired` − `pending`. El contrato no lo escribe como regla: sale del ejemplo `conSaldo` de `getBalance` (30 000 − 15 000 − 500 − 2 000 = 12 500) | Arquitectura | Pendiente |
| S-02 | Un `X-UIRequest` no válido (firma, `aud` distinto de `core-puntos`, caducado o `jti` repetido) responde 401, como un token no válido. El contrato dice que el servicio «rechaza» la petición, sin código (core-puntos `UIRequestHeader`) | Arquitectura | Pendiente |
| S-03 | `lastUpdatedAt` es el `createdAt` del último movimiento del participante (`Balance.lastUpdatedAt`: «Última actualización del saldo») | Arquitectura | Pendiente |
| S-04 | Hasta que corre `POINTS_EXPIRATION`, los puntos que ya pasaron su fecha de vencimiento siguen en `available`. El contrato sólo dice que `expired` es el resultado de esa corrida (core-puntos `getExpirationPolicy`) | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; cada CA parte de ellos. `X-UIRequest` con los claims base de `datos-sinteticos.md`
(`prg_bim`, `channel` `WEB` en CA-01…CA-10). CA-11…CA-14 van por el Gateway externo.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `prt_p9n01`: +3 000 acreditados y un canje de 1 200 | 200 · `Balance` con `participantId` `prt_p9n01`, `programId` `prg_bim`, `accrued` 3000, `redeemed` 1200, `expired` 0, `pending` 0, `available` 1800 (S-01) y `lastUpdatedAt` `2026-10-15T15:00:00Z` (S-03) |
| CA-02 | `prt_p9n02`, con cuenta de puntos y sin movimientos | 200 · los cinco contadores en 0 |
| CA-03 | Frontera del disponible: `prt_p9n03` (+500 y un canje de 500) | 200 · `available` 0, `accrued` 500, `redeemed` 500 |
| CA-04 | `prt_p9n04`: +1 000 y un `VENCIMIENTO` de −300 generado por la corrida `run_p9n01` | 200 · `expired` 300 y `available` 700 |
| CA-05 | `prt_p9n05`: +1 000 con `effectiveDate` 2025-11-30 y política `ROLLING_MONTHS` 12 (vencen el 2026-11-30); no ha corrido `POINTS_EXPIRATION` | 200 · `expired` 0. `available` 1000 si se confirma S-04; si esos puntos son «vigentes», lo decide P-01 |
| CA-06 | Otro tenant: `prt_sint51` pedido con el `X-UIRequest` de `prg_bim` | 403 · `Problem` (`Forbidden`) con `correlationId`, sin cifras |
| CA-07 | `prt_sint99`, que no existe | 404 · `Problem` (`NotFound`) con `correlationId`, sin cifras |
| CA-08 | Sin `participantId`; o sin `X-Correlation-Id` | 400 · `Problem` (`BadRequest`) |
| CA-09 | Sin `Authorization`; o con un `X-UIRequest` firmado con otra llave, con `aud` `core-catalogo` o con `exp` = «ahora» − 1 s | 401 · `Problem` (`Unauthorized`), sin cifras (S-02 para el `X-UIRequest`) |
| CA-10 | Falla el almacén de movimientos (fallo interno simulado) al pedir `prt_p9n01` | 500 · `Problem` (`InternalError`) con `correlationId`; ninguna cifra parcial |
| CA-11 | Externo: `client-p9-lectura` (`prg_bim`, `points:read`) pide DNI `00000911` (`prt_p9n01`) | 200 · `ExternalBalance` con `programId` `prg_bim`, `documentType` DNI, `documentNumber` `00000911` y las cifras de CA-01, más el header `X-Correlation-Id` |
| CA-12 | Externo: el mismo client pide DNI `00000051` (registrado sólo en `prg_el-tornillo`) y DNI `00000999` (no registrado) | Las dos: 404 · `Problem` (`NotFound`). Nunca el saldo de otro programa: la llave es documento + programa del client |
| CA-13 | Externo: `client-p9-catalogo` (sólo `catalog:read`) pide DNI `00000911`; y la misma petición sin token | 403 · `Problem` (`Forbidden`); 401 · `Problem` (`Unauthorized`) |
| CA-14 | Externo: `client-p9-lectura` sin `documentNumber` | 400 · `Problem` (`BadRequest`) |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas:**
- El saldo es el del programa del `X-UIRequest`. El `participantId` va en la query; el Gateway garantiza que es del
  tenant y el Core lo revalida (core-puntos `getBalance`; T-01, T-05).
- Este Core no registra participantes: la cuenta de puntos se crea al consumir `participant.registered.v1` o en la
  primera acumulación (core-puntos `info`).
- `expired` y el movimiento `VENCIMIENTO` son el resultado de la corrida `POINTS_EXPIRATION` (core-puntos
  `getExpirationPolicy`).
- Por el Gateway externo, el participante se identifica por su documento y el programa sale del token del client:
  no hay forma de consultar otro programa (api-gateway `getExternalBalance`, ADR-004). El Gateway resuelve el
  `participantId` en participantes-membresias y consulta core-puntos, así que las cifras son las de `getBalance`.
- Errores en RFC 9457 con `correlationId` (T-02). Valen T-01…T-07.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Sin movimientos | `prt_p9n02` | 200, todo en 0 |
| Disponible justo en 0 | `prt_p9n03` | 200, `available` 0 |
| Disponible por encima de 0 | `prt_p9n01` | 200, `available` 1800 |
| Vencidos con corrida | `prt_p9n04` | `expired` 300, `available` 700 |
| Vencidos por fecha, sin corrida | `prt_p9n05` | `expired` 0; `available` según S-04 y P-01 |
| Canje revertido | `prt_p9n06` | `available` 2000 (el reverso «devuelve los puntos», `reverseRedemption`); `redeemed` y `accrued`: pendiente (P-03) |
| Participante deshabilitado | `prt_sint03` (`DISABLED`) | Pendiente (P-04) |
| Registrado sin cuenta de puntos | `prt_p9n07` | Pendiente (P-05) |
| Otro tenant / inexistente | `prt_sint51` / `prt_sint99` | 403 / 404 |
| Documento de otro programa / no registrado | DNI `00000051` / `00000999` | 404 / 404 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad de core-puntos y del Gateway externo, sin pantalla. La web, la app y el Admin de la
aplicación cliente quedan fuera de la épica (épica §0). Lo que responde la plataforma:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 200 | Participante del programa, con o sin movimientos | `Balance` (interno) o `ExternalBalance` (externo) |
| 400 | Falta un parámetro o una cabecera obligatorios | `Problem` (`BadRequest`) |
| 401 | Token o `X-UIRequest` ausente o no válido | `Problem` (`Unauthorized`) |
| 403 | Participante de otro tenant; client sin `points:read` | `Problem` (`Forbidden`) |
| 404 | Participante inexistente en el programa (interno) o documento no registrado en el programa del client (externo) | `Problem` (`NotFound`) |
| 429 | Sólo externo: el client superó su límite; header `Retry-After` | `Problem` (`TooManyRequests`) · PLAT-19 |
| 500 | Fallo interno | `Problem` (`InternalError`) |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: [`qa/casos/datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) («ahora» = **2026-12-01T10:00:00-05:00**;
`prg_bim`, `prt_sint03`, `prt_sint51`, `prt_sint99`) y los de esta historia, que irán a `qa/casos/PLAT-9-saldo.md`.
Los `prt_p9n…` son de `prg_bim`, `ACTIVE` y del catálogo `cat_bim_main`. Política de vencimiento de `prg_bim` en
estas pruebas: `ROLLING_MONTHS` 12 (PLAT-11). Instantes en UTC: 15:00Z son las 10:00 de Lima.

| Id | Documento | Movimientos | Esperado | Para qué |
|----|-----------|-------------|----------|----------|
| `prt_p9n01` | DNI `00000911` | `mov_p9n01` `CARGA_MANUAL` +3 000 (2026-06-01T15:00:00Z); `mov_p9n02` `CANJE_NORMAL` −1 200 (2026-10-15T15:00:00Z) | 3000 · 1200 · 0 · 0 · 1800 | CA-01, CA-10, CA-11 |
| `prt_p9n02` | DNI `00000912` | Ninguno; cuenta creada por `participant.registered.v1` | Todo en 0 | CA-02 |
| `prt_p9n03` | DNI `00000913` | `CARGA_MANUAL` +500; `CANJE_NORMAL` −500 | `available` 0 | CA-03 |
| `prt_p9n04` | DNI `00000914` | `CARGA_MANUAL` +1 000; `VENCIMIENTO` −300 de `run_p9n01` (2026-11-30) | `expired` 300 · `available` 700 | CA-04 |
| `prt_p9n05` | DNI `00000915` | `CARGA_MANUAL` +1 000 con `effectiveDate` 2025-11-30; sin corrida | `expired` 0 | CA-05 |
| `prt_p9n06` | DNI `00000916` | `CARGA_MANUAL` +2 000; canje `rdm_p9n01` −500; `REVERCION_CANJE` +500 | `available` 2000 | §5, P-03 |
| `prt_p9n07` | DNI `00000917` | Registrado en participantes-membresias; sin cuenta en core-puntos | Pendiente (P-05) | §5 |
| `prt_sint03` · `prt_sint51` · `prt_sint99` | Comunes | — | P-04 · 403 · 404 | §5, CA-06, CA-07 |
| — | DNI `00000051` · `00000999` | — | 404 · 404 | CA-12 |

Clients externos sintéticos: `client-p9-lectura` (`prg_bim`, `points:read`) y `client-p9-catalogo` (`prg_bim`, sólo
`catalog:read`). Sus tokens se fabrican al arrancar la prueba; ningún secreto en el repositorio.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Qué son en la plataforma los «puntos vigentes» de Bim? Bim los calcula en el momento («calculado con sus puntos vigentes en ese momento», «Reglas del negocio › Canje») y su canje no los gasta (C-E04). `available` resta lo canjeado y sólo baja por vencimiento cuando corre `POINTS_EXPIRATION` (CA-05). ¿Basta `available` o hace falta un dato nuevo (ADR-021, PLAT-12)? | Negocio | 2026-11-24 | — |
| P-02 | ¿Se confirma S-01? ¿Qué genera puntos `pending` («por confirmar») si `createAccrual` acredita al momento (201)? | Arquitectura | 2026-11-24 | — |
| P-03 | Un `REVERCION_CANJE`, ¿resta de `redeemed` o suma a `accrued`? ¿Y un `REVERCION_CARGA` (`reverseMovement`)? | Arquitectura | 2026-11-24 | — |
| P-04 | Para un participante `DISABLED`, `BLOCKED` o `PENDING_ACTIVATION`, ¿`getBalance` responde 200 con su saldo, 404 o 422 `participant-disabled` (el `type` de `createRedemption`)? | Negocio | 2026-11-24 | — |
| P-05 | Un participante registrado cuya cuenta aún no existe (no se consumió `participant.registered.v1` ni tiene acreditaciones), ¿da 404 o 200 con todo en 0? | Arquitectura | 2026-11-24 | — |
| P-06 | `getExternalBalance` la implementa el Gateway, cuya tecnología está pendiente (ADR-016). ¿CA-11…CA-14 se prueban en esta historia o en PLAT-19? | Jefe de proyecto | 2026-11-24 | — |

Además, las de la épica que le tocan: P-E02 (usuario de la aplicación cliente frente a documento y `prt_`), P-E04
(¿el canje gasta puntos?), P-E05 (errores de Bim, C-E06), P-E09 (definición de hecho) y P-E11 (primera entrega).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato interno | [`core-puntos/v0.1.0/openapi.yaml`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml) · `getBalance` (schema `Balance`) |
| Contrato externo | [`api-gateway/v0.1.0/openapi.yaml`](../../contratos/apis/api-gateway/v0.1.0/openapi.yaml) · `getExternalBalance` (schema `ExternalBalance`) |
| ADR | ADR-001 (tenant por `X-UIRequest`), ADR-004 (Gateway e identificación por documento), ADR-016 (tecnología del Gateway, pendiente) |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) «Errores»; [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) («Saldo y movimientos») |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html), «Alcance › El recorrido del participante» y «Reglas del negocio › Puntos y niveles» |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-9-saldo.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-9-saldo.md` |
| Historia en Jira | `PLAT-9` (provisional, P-E10) |
| Pull request | pendiente |
