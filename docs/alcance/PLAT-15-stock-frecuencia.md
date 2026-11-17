# PLAT-15 · Controlar el stock y la frecuencia de canje de un beneficio

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-15 | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **orquestador del canje** (el servicio interno que hace el canje) quiero **descontar y devolver el stock de un
> beneficio validando en la misma operación su stock y la frecuencia de canje del participante** para **que no se
> entregue un beneficio sin stock o por encima de su frecuencia, ni dos veces por un reintento**.

Clave provisional (épica P-E10). Core: `core-catalogo`, tag `availability`. Además, la aplicación cliente consulta la
disponibilidad y el operador fija el stock. Quién llama a cada operación sale de la matriz del Gateway
(`contratos/gen-gateway-rutas.py`, `TAG_RULES` y `OP_OVERRIDES`; `contratos/portal/guias/gateway-autorizacion.html`):

| Operación | Quién la llama | Cómo llega | `channel` del `X-UIRequest` |
|-----------|----------------|------------|-----------------------------|
| `getAvailability` | Aplicación cliente: participante y admins | Por el Gateway: `WEB`, `ADM`, `SAAS`, `CON` (`OP_OVERRIDES`) | `WEB`, `WEB_SAAS`, `ADMIN`, `ADMIN_SAAS`, `CONSOLA` |
| `updateStock` | Operador del programa | Por el Gateway: hereda el tag `availability`, `ADM`, `SAAS`, `CON` (`TAG_RULES`); la guía: «SOLO ADMIN» | `ADMIN`, `ADMIN_SAAS`, `CONSOLA` |
| `decrementStock`, `restoreStock` | Orquestador del canje (la guía nombra al Core de Puntos) | Nunca por el Gateway: `SRV`, red privada con mTLS y JWT interno | El enum no tiene canal de servicio (P-09) |

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el orquestador del canje:** una sola llamada atómica que dice sí o no al stock y a la frecuencia
  antes de debitar puntos, y que no descuenta dos veces si reintenta (`decrementStock`); y su compensación si el canje
  se revierte (`restoreStock`).
- **Qué consigue la aplicación cliente:** Bim valida «Queda stock (-3)», «No se superó la frecuencia (-4)» y valida
  uno tras otro los canjes simultáneos del mismo beneficio («Reglas del negocio › Canje»). Con esta historia esas
  reglas viven en la plataforma; además puede mostrar si el participante puede canjear (`canRedeem`) y su operador
  repone stock.
- **Por qué ahora:** PLAT-13 (canje) y PLAT-18 (cupón) dependen de ella (épica §4), y cabe entera en el contrato que
  ya existe. Depende de PLAT-14 para dar de alta productos; mientras no exista, usa datos de arranque (S-09).

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Debitar puntos y registrar el canje (PLAT-13, core-puntos `createRedemption`).
- Dar de alta, editar o activar productos y su `redemptionLimit` (PLAT-14): aquí sólo se leen.
- El resto de validaciones del canje de Bim: en campaña y destacado (-1), informativo (-7), participante activo (-2),
  nivel (-8), cupón vigente (-5), códigos de precarga o reutilizables (-6, -3) (PLAT-13, PLAT-16, PLAT-18).
- Emitir el cupón y devolver la unidad cuando un cupón vence o se anula (PLAT-18; ver P-11).
- Caché en Redis y el evento `catalog.updated.v1` (ADR-003; ver P-14).
- La matriz de canales: es configuración del Gateway, «no lógica de los Cores» (guía de autorización; ver P-10).
- Instrumentación OpenTelemetry (épica T-07): espera a ADR-009. Aquí, sólo `correlationId` en errores y logs.
- Traducir los códigos de Bim (-3, -4 y su 409) a los del contrato (épica C-E06, P-E05).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | El tenant de un catálogo es su `programId` (`Catalog.programId`); el `catalogId` de la ruta puede ser otro catálogo del mismo programa que el del `X-UIRequest` | Arquitectura | Pendiente |
| S-02 | Sin `Authorization` o con un `X-UIRequest` ausente o no válido (firma, `aud`, `exp`, `jti` repetido) → 401, el «Token ausente o inválido» del contrato (épica T-01) | Arquitectura | Pendiente |
| S-03 | El período es móvil: cuentan los canjes posteriores a «ahora» − `periodDays` × 24 h (ver P-02) | Negocio | Pendiente |
| S-04 | core-catalogo no comprueba que el participante exista ni su estado: es de participantes-membresias (Bim -2, PLAT-13) | Arquitectura | Pendiente |
| S-05 | `canRedeem` = stock ≥ 1 y, si la frecuencia está activa, canjes del participante en el período < `maxPerParticipant` («stock + frecuencia», `Availability`) | Negocio | Pendiente |
| S-06 | Las respuestas de `decrementStock`, `restoreStock` y `updateStock` no llevan `canRedeem` («sólo presente si la consulta incluyó `participantId`») | Arquitectura | Pendiente |
| S-07 | `redemptionLimit` va siempre en la respuesta; sin regla, `{"enabled": false}` (default del schema) | Arquitectura | Pendiente |
| S-08 | Para la idempotencia sólo se guarda un 200; un 4xx no se guarda y el reintento se vuelve a evaluar (ver P-13) | Arquitectura | Pendiente |
| S-09 | Mientras PLAT-14 no exista, catálogos y productos de prueba se cargan como datos sintéticos de las pruebas | Desarrollo | Pendiente |
| S-10 | En las pruebas, `decrementStock` y `restoreStock` llevan un `X-UIRequest` con `aud` `core-catalogo`, `channel` `WEB` y el `participantId` del canje (ver P-09) | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos en §7 y en `qa/casos/PLAT-15-stock-frecuencia.md`; «ahora» = 2026-12-01T10:00:00-05:00. Cada CA empieza desde
esos datos. Todo error es `application/problem+json` con `correlationId` (épica T-02). `…/problems/` es
`https://apis.promotick.com/problems/`.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `getAvailability` de `prd_p15n04` (stock 50, 2 canjes cada 30 días) sin `participantId`, canal `ADMIN` | 200 con `productId` `prd_p15n04`, `stock` 50, `status` `ACTIVE`, `redemptionLimit` `{enabled: true, maxPerParticipant: 2, periodDays: 30}` y sin `canRedeem` |
| CA-02 | `prd_p15n04` con `participantId` `prt_sint02` (1 canje en el período) y `prt_sint01` (2), canal `WEB` | 200 con `canRedeem` `true` para `prt_sint02` y `false` para `prt_sint01`; `stock` 50 |
| CA-03 | `prd_p15n03` (stock 0, sin frecuencia) con `prt_sint02` | 200 con `stock` 0 y `canRedeem` `false` |
| CA-04 | `prd_p15n06` (`INACTIVE`, stock 10) con `prt_sint02` | 200 con `status` `INACTIVE`; `canRedeem` según P-06 |
| CA-05 | `decrementStock` de `prd_p15n01` (stock 3), `quantity` 3 | 200 con `stock` 0 |
| CA-06 | `prd_p15n01` (stock 3) con `quantity` 4; `prd_p15n03` (stock 0) con `quantity` 1 | 422 `type` `…/problems/out-of-stock`; el stock sigue en 3 y en 0, sin canje registrado |
| CA-07 | `prd_p15n01` (stock 3) con `quantity` 1; y con `quantity` 0 | 200 con `stock` 2; 400 y el stock sigue en 3 |
| CA-08 | `prd_p15n04`, `prt_sint02` (1 de 2), `quantity` 1 | 200 con `stock` 49; después, `canRedeem` de `prt_sint02` es `false` |
| CA-09 | `prd_p15n04`, `prt_sint01` (2 de 2), `quantity` 1 | 422 `…/problems/redemption-frequency-exceeded`; `stock` sigue en 50 |
| CA-10 | `prd_p15n04`, `prt_p15a03`: un canje hace 30 días y 1 ms y otro hace 6 días | 200 con `stock` 49 (el de hace 30 días y 1 ms no cuenta) |
| CA-11 | `prd_p15n04`: `prt_p15a01` (un canje hace 30 días exactos + otro), `prt_p15a02` (hace 30 días menos 1 ms + otro) | `prt_p15a02`: 422 `redemption-frequency-exceeded` (S-03); `prt_p15a01`: según P-02 |
| CA-12 | `prd_p15n05` (`enabled: false`), `prt_sint01` con 5 canjes en los últimos 30 días | 200 con `stock` 49 |
| CA-13 | `prd_p15n04`, `prt_sint02` (1 de 2), `quantity` 2 | Según P-03: 200 con `stock` 48 si cuentan canjes; 422 `redemption-frequency-exceeded` si cuentan unidades |
| CA-14 | `prd_p15n04`, `prt_sint01` (2 de 2), `quantity` 51 (fallan las dos reglas) | 422 con el `type` que fije P-07; `stock` sigue en 50 |
| CA-15 | `decrementStock` de `prd_p15n06` (`INACTIVE`, stock 10), `quantity` 1 | Según P-06; si no es 200, el stock sigue en 10 |
| CA-16 | Dos `decrementStock` de `prd_p15n01`, `quantity` 1, con la clave K01 y el mismo cuerpo | Los dos 200 con `stock` 2; `getAvailability` da `stock` 2 y hay un solo canje registrado |
| CA-17 | Tras CA-16, la clave K01 con `quantity` 2 | 409; `stock` sigue en 2 |
| CA-18 | `prd_p15n02` (stock 1): `decrementStock` (K03, `ord_p15_0003`) y `restoreStock` con el mismo cuerpo (K04) | 200 con `stock` 0 y después 200 con `stock` 1 |
| CA-19 | Repetir el `restoreStock` de CA-18 con K04 | 200 con `stock` 1, no 2 |
| CA-20 | Tras CA-18, otro `restoreStock` de `ord_p15_0003` con K05 | Según P-05; hasta entonces, `stock` no pasa de 1 |
| CA-21 | `restoreStock` de `ord_p15_0102` (un canje previo de `prt_sint01` en `prd_p15n04`) | 200 con `stock` 51; `canRedeem` de `prt_sint01` según P-04 |
| CA-22 | `prd_p15n02` (stock 1): `decrementStock` simultáneos de `prt_sint01` (K06) y `prt_sint02` (K07) | Exactamente uno 200 con `stock` 0 y el otro 422 `out-of-stock`; stock final 0 y un solo canje |
| CA-23 | `prd_p15n04`: dos `decrementStock` simultáneos de `prt_sint02` (1 de 2), K08 y K09 | Exactamente uno 200 y el otro 422 `redemption-frequency-exceeded`; stock final 49 |
| CA-24 | Canal `ADMIN`: `updateStock` de `prd_p15n03` con `{stock: 40, reason: "Reposición sintética de diciembre"}` | 200 con `stock` 40; después, `canRedeem` de `prt_sint02` es `true` |
| CA-25 | `updateStock` de `prd_p15n03` con `stock` 0; con `stock` -1; sin `reason` | 200 con `stock` 0; 400; 400. En los 400 el stock no cambia |
| CA-26 | Un beneficio sin límite de stock (en Bim, stock -1) | Según P-01; hoy el contrato no lo admite (CA-25) |
| CA-27 | `X-UIRequest` firmado con otra llave, con `aud` `core-puntos`, caducado (`exp` = «ahora» − 1 s) o con un `jti` ya usado; o sin `Authorization` | 401; ningún stock cambia |
| CA-28 | `X-UIRequest` de `prg_bim` y `prd_p15t01` en `cat_el-tornillo_main` (`getAvailability` y `decrementStock`) | 403; el stock de `prd_p15t01` sigue en 10 |
| CA-29 | `prd_p15n99` en `cat_bim_main`; `prd_p15t01` bajo `cat_bim_main`; el catálogo `cat_p15x99` | 404 en los tres |
| CA-30 | `decrementStock` o `restoreStock` con el token de un participante (canal `WEB`) en vez de la identidad del orquestador; `updateStock` con canal `WEB` | 403 según P-08 y P-10; ningún stock cambia |
| CA-31 | La base de datos falla durante un `decrementStock` de `prd_p15n01` con `X-Correlation-Id` `c0rr-p15-31` | 500 con `correlationId` `c0rr-p15-31`; stock 3 y sin canje |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de `contratos/apis/core-catalogo/v0.1.0/openapi.yaml`, tag `availability`, salvo donde se dice):
- `decrementStock` descuenta de forma atómica y valida en una sola operación (a) que hay stock suficiente y (b) que el
  participante no excede la frecuencia; si no, 422 `out-of-stock` o `redemption-frequency-exceeded`.
- `quantity` ≥ 1 (`StockOperation`); en `updateStock`, `stock` ≥ 0 y `reason` obligatorio («auditoría»).
- `RedemptionLimit`: `maxPerParticipant` canjes por participante dentro de `periodDays` días; `enabled` `false` = sin
  límite de frecuencia.
- `canRedeem` sólo si la consulta lleva `participantId` (`Availability`).
- `decrementStock` y `restoreStock`: misma `Idempotency-Key` y mismo cuerpo → 200 con el resultado original; otro
  cuerpo → 409 (épica T-03).
- El stock del checkout nunca se decide contra caché (ADR-003); `getAvailability` puede venir de caché, el descuento no.
- Los canjes simultáneos del mismo beneficio se validan uno tras otro (Bim «Reglas del negocio › Canje»).
- Otro tenant → 403; no existe en el tenant → 404 (épica T-05).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Stock igual a la cantidad | stock 3, `quantity` 3 | 200, `stock` 0 (CA-05) |
| Stock menor que la cantidad | stock 3, `quantity` 4 | 422 `out-of-stock` (CA-06) |
| Cantidad mínima | `quantity` 1 / 0 | 200 / 400 (CA-07) |
| Frecuencia, uno por debajo | 1 canje de 2 | 200 (CA-08) |
| Frecuencia, en el límite | 2 canjes de 2 | 422 `redemption-frequency-exceeded` (CA-09) |
| Período, fuera | canje hace 30 días y 1 ms | no cuenta (CA-10) |
| Período, borde | canje hace 30 días exactos | P-02 (CA-11) |
| Período, dentro | canje hace 30 días menos 1 ms | cuenta, si se confirma S-03 (CA-11) |
| Frecuencia desactivada | 5 canjes, `enabled: false` | 200 (CA-12) |
| Stock fijado | `stock` 0 / -1 | 200 / 400 (CA-25) |
| `canRedeem` | sin / con `participantId` | ausente / presente (CA-01, CA-02) |
| Última unidad, dos a la vez | stock 1, dos peticiones | una 200 y otra 422 (CA-22) |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una API interna de un Core, sin pantalla; la pantalla del canje es de la aplicación cliente (épica §0).
Respuestas del Core:

| Código | Operación | Cuándo | Cuerpo |
|--------|-----------|--------|--------|
| 200 | `getAvailability` | Lectura | `Availability`; `canRedeem` sólo con `participantId` |
| 200 | `decrementStock`, `restoreStock` | Éxito o repetición idempotente | `Availability` con el stock resultante; en la repetición, el original |
| 200 | `updateStock` | Stock fijado | `Availability` |
| 400 | `decrementStock`, `restoreStock`, `updateStock` | `quantity` < 1, `stock` < 0, falta `reason`, `participantId` o `reference` | Problem |
| 401 | Todas | Sin `Authorization` o `X-UIRequest` no válido (S-02) | Problem |
| 403 | Todas | Catálogo de otro tenant; llamador no autorizado (P-08, P-10) | Problem |
| 404 | Todas | Catálogo o producto que no existe en el tenant | Problem |
| 409 | `decrementStock`, `restoreStock` | Misma `Idempotency-Key` con otro cuerpo | Problem |
| 422 | `decrementStock` | Sin stock / frecuencia superada | Problem `type` `…/out-of-stock` / `…/redemption-frequency-exceeded` |
| 500 | Todas | Error interno | Problem con `correlationId`; sin cambios en el stock |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: `qa/casos/datos-sinteticos.md` (programas, catálogos, `prt_sint01`, `prt_sint02`) y la sección «Datos
sintéticos» de `qa/casos/PLAT-15-stock-frecuencia.md` (canjes previos, claves K01…K29, `X-UIRequest` por operación).
«Ahora»: **2026-12-01T10:00:00-05:00**.

| Id | Dato | Para qué |
|----|------|----------|
| `prd_p15n01` | `cat_bim_main`, `ACTIVE`, stock 3, sin frecuencia | CA-05, 06, 07, 16, 17, 31 |
| `prd_p15n02` | `cat_bim_main`, `ACTIVE`, stock 1, sin frecuencia | CA-18 a 20, 22 |
| `prd_p15n03` | `cat_bim_main`, `ACTIVE`, stock 0, sin frecuencia | CA-03, 06, 24, 25 |
| `prd_p15n04` | `cat_bim_main`, `ACTIVE`, stock 50, 2 canjes cada 30 días, con canjes previos | CA-01, 02, 08 a 11, 13, 14, 21, 23 |
| `prd_p15n05` | `cat_bim_main`, `ACTIVE`, stock 50, frecuencia desactivada, 5 canjes de `prt_sint01` | CA-12 |
| `prd_p15n06` | `cat_bim_main`, `INACTIVE`, stock 10 | CA-04, 15 |
| `prd_p15t01` | `cat_el-tornillo_main`, `ACTIVE`, stock 10 | CA-28, 29 |
| `prd_p15n99`, `cat_p15x99` | No existen | CA-29 |
| `prt_p15a01`…`a03` | Participantes de `prg_bim` que sólo usan los canjes de esta historia | CA-10, 11 |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | Épica C-E14: ¿cómo se representa un beneficio sin límite de stock (Bim: -1)? El contrato no admite negativos (`updateStock`, `ProductCreate`). Bloquea CA-26 | Arquitectura | 2026-11-24 | — |
| P-02 | ¿El período es móvil (S-03) o por días naturales en `America/Lima`? ¿Un canje de hace exactamente `periodDays` días cuenta? Bloquea CA-11 | Negocio | 2026-11-24 | — |
| P-03 | ¿La frecuencia cuenta canjes (un `decrementStock` = 1) o unidades (`quantity`)? Bloquea CA-13 | Negocio | 2026-11-24 | — |
| P-04 | ¿Un `restoreStock` devuelve al participante el cupo de frecuencia de ese canje? Bloquea CA-21 | Negocio | 2026-11-24 | — |
| P-05 | ¿Un segundo `restoreStock` de la misma `reference` con otra clave se rechaza (¿409 por duplicado?) o suma? ¿Y un `restoreStock` sin `decrementStock` previo o con más unidades? El contrato no tiene 422 en `restoreStock`. Bloquea CA-20 | Arquitectura | 2026-11-24 | — |
| P-06 | Producto `INACTIVE`: ¿`decrementStock` lo rechaza (¿con qué `type`? no hay ninguno en el contrato) o lo permite? ¿`canRedeem` es `false`? Bloquea CA-04 y CA-15 | Arquitectura y Negocio | 2026-11-24 | — |
| P-07 | Si fallan stock y frecuencia a la vez, ¿qué `type` responde? Bim valida el stock (-3) antes que la frecuencia (-4). Bloquea CA-14 | Negocio | 2026-11-24 | — |
| P-08 | ¿Quién es el orquestador del canje? La guía de autorización dice Core de Puntos; el contrato de core-catalogo, «Core de Puntos (u orquestador del canje)»; `createRedemption`, «el flujo de checkout»; la épica, la aplicación cliente. ¿Qué dato del JWT interno lo identifica? Bloquea CA-30 | Arquitectura | 2026-11-24 | — |
| P-09 | ¿Con qué `X-UIRequest` llama el orquestador? Sólo lo firma el Gateway, con `aud` por salto y TTL de 60 s: el que recibe el Core de Puntos lleva `aud` `core-puntos` y aquí da 401 (CA-27). El enum `channel` no tiene canal de servicio. Bloquea la integración con PLAT-13 | Arquitectura | 2026-11-24 | — |
| P-10 | ¿El Core vuelve a comprobar la matriz de canales (`updateStock` con canal `WEB` → 403) o sólo la firma y el tenant? Bloquea CA-30 | Arquitectura | 2026-11-24 | — |
| P-11 | Bim cuenta el stock contra cupones activos y consumidos: un cupón vencido o anulado libera la unidad solo. Aquí hay un contador que sólo sube con `restoreStock` o `updateStock`. ¿Quién llama a `restoreStock` cuando un cupón vence o se anula? ¿`updateStock` fija el stock restante o el total? | Negocio y Arquitectura | 2026-11-24 | — |
| P-12 | Con canal `WEB`, ¿`getAvailability` admite un `participantId` distinto del del `X-UIRequest`, o se fuerza el propio («self»)? | Arquitectura | 2026-11-24 | — |
| P-13 | ¿Cuánto tiempo se guarda una `Idempotency-Key`? ¿Un 422 se guarda como resultado (S-08)? | Arquitectura | 2026-11-24 | — |
| P-14 | ¿`decrementStock`, `restoreStock` y `updateStock` son «escrituras» que suben la versión del catálogo y publican `catalog.updated.v1` (ADR-003)? | Arquitectura | 2026-11-24 | — |

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | `contratos/apis/core-catalogo/v0.1.0/openapi.yaml` · `getAvailability`, `decrementStock`, `restoreStock`, `updateStock` |
| Matriz del Gateway | `contratos/gen-gateway-rutas.py` · `contratos/portal/guias/gateway-autorizacion.html` |
| ADR | `contratos/adrs/ADR-003.md` (caché), `contratos/adrs/ADR-002.md` (base compartida) |
| Aplicación de referencia | `docs/referencia/bim-beneficios-arquitectura-v2.html` · «Reglas del negocio › Canje» |
| Especificación y plan | [`docs/specs/stock-frecuencia/spec.md`](../specs/stock-frecuencia/spec.md), [`plan.md`](../specs/stock-frecuencia/plan.md) |
| Escenarios Gherkin | [`qa/casos/PLAT-15-stock-frecuencia.feature`](../../qa/casos/PLAT-15-stock-frecuencia.feature) |
| Casos de la historia | [`qa/casos/PLAT-15-stock-frecuencia.md`](../../qa/casos/PLAT-15-stock-frecuencia.md) |
| Historia en Jira | `PLAT-15` (provisional, épica P-E10) |
| Pull request | pendiente · `<enlace al PR>` |
