# PLAT-13 · Registrar y revertir un canje de puntos

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-13 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **aplicación cliente que orquesta el canje** (y el **operador**, que lo revierte) quiero **registrar el
> débito de puntos de un canje, consultarlo y revertirlo** para **que el participante pague con sus puntos una sola
> vez aunque haya reintentos, y los recupere si el canje se anula**.

**Fuentes:** core-puntos `createRedemption`, `getRedemption`, `listRedemptions`, `reverseRedemption` y
`getRedemptionItems`; la épica [`PLAT-1-epica.md`](PLAT-1-epica.md) (C-E04, C-E06, C-E14; P-E04); Bim, «Reglas del
negocio › Canje». Borrador de la IA: lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue la aplicación cliente:** un débito de puntos atómico e idempotente: un reintento con la misma
  `Idempotency-Key` nunca descuenta dos veces, y un saldo que no alcanza da un error explícito (core-puntos
  `createRedemption`). Cada canje queda consultable con su estado `CONFIRMED` o `REVERSED`.
- **Qué consigue el operador:** revierte un canje y devuelve sus puntos con un movimiento `REVERCION_CANJE`
  auditado, y lista los canjes del programa con filtros (`reverseRedemption`, `listRedemptions`; sólo canales Admin,
  `gen-gateway-rutas.py` `OP_OVERRIDES`).
- **Qué consigue la aplicación de referencia:** Bim valida el canje en un orden fijo (-1…-8, «Reglas del negocio ›
  Canje»). La mayoría de esas validaciones vive en otras historias (sección 5); aquí está el registro del canje en
  el Core de Puntos. Que el canje de Bim gaste puntos está por decidir (C-E04, P-E04).
- **Por qué ahora:** PLAT-18 y PLAT-20 dependen de ella (épica §4). Si entra en la primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Las validaciones de Bim que no son del Core de Puntos (tabla de la sección 5): beneficio y campaña (PLAT-14),
  destacados (PLAT-16), nivel (PLAT-12), cupón y códigos (PLAT-18), stock y frecuencia (PLAT-15), estado del
  participante (PLAT-6; aquí sólo su efecto: 422 `participant-disabled`).
- Emitir el cupón y su QR: PLAT-18. «Cupón» en la plataforma es el código de descuento del checkout (C-E16).
- El canje de un integrador externo (`createExternalRedemption`): PLAT-19.
- El Excel de canjes y el reporte de descuentos canjeados (`listRedemptions` con `format=xlsx` o `discountId`):
  PLAT-20. El resto de filtros de `listRedemptions` sí entra.
- El débito masivo (`createRedemptionBatch`, `getRedemptionBatchStatus`) y el reverso de una carga
  (`reverseMovement`): ninguna historia de la épica los cubre.
- Los consumidores de `points.redeemed.v1` (Mailing, Netsuite) y la convivencia con el monolito (ADR-011).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | «Atómico» (`createRedemption`) significa que dos canjes simultáneos del mismo participante nunca dejan el saldo en negativo: el segundo que no alcanza recibe 422 `insufficient-balance` | Arquitectura | Pendiente |
| S-02 | Una repetición idempotente (200) y un rechazo (4xx o 5xx) no publican `points.redeemed.v1`; un 201 publica uno | Arquitectura | Pendiente |
| S-03 | `Redemption.channel` es el `channel` del `X-UIRequest` (schema `Channel`: «canon UIRequestClaims.channel») | Arquitectura | Pendiente |
| S-04 | Un `X-UIRequest` no válido responde 401, como en el resto de core-puntos (S-02 de PLAT-9) | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; cada CA parte de ellos. `X-UIRequest` de `prg_bim`; `channel` `WEB` en CA-01…CA-10 y
`ADMIN` en CA-11…CA-16. Cuerpo base: `origin` `CANJE_NORMAL`, `reference` `{type: ORDER, id: ord_p13n01}`.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `prt_p13n01` (4 500 disponibles) canjea 4 500 con la clave K1 | 201 · `Redemption` con `id` `rdm_…`, `status` `CONFIRMED`, `points` 4500, `movementId`, `channel` `WEB` (S-03) y `reference`; header `Location` `/api/v1/points/redemptions/{id}`. `getBalance` da `available` 0 y `listMovements`, un `CANJE_NORMAL` de −4500 con `balanceAfter` 0. Un mensaje en `points.redeemed.v1` |
| CA-02 | Frontera del saldo: `prt_p13n01` canjea 4 501 | 422 · `type` `insufficient-balance`; `available` sigue en 4500; sin movimiento ni mensaje (S-02) |
| CA-03 | Frontera de `points`: `prt_p13n02` (1 000) canjea 0; y canjea 1 | 0 → 400 · `Problem` (`BadRequest`, `minimum: 1`). 1 → 201, `available` 999 |
| CA-04 | Repetición: K1 con el cuerpo de CA-01, después de CA-01; y K1 con `points` 4 000 | 200 · el mismo `id`; `available` sigue en 0; sin mensaje nuevo. Con otro cuerpo: 409 · `Problem` |
| CA-05 | `prt_p13n01` canjea 100 sin `Idempotency-Key`; o con `origin` `CARGA_MANUAL` | 400 · `Problem` (`BadRequest`) en los dos; `available` sigue en 4500 |
| CA-06 | `prt_p13n02` canjea 450 con `discount` `{discountId: dsc_p13n01, code: SINT10, pointsDiscounted: 50}` | 201 · `points` 450 y el mismo `discount`: el Core guarda la evidencia y no recalcula el descuento; `available` 550 |
| CA-07 | `prt_sint99` (no existe) y `prt_sint51` (otro tenant) canjean 100 | 404 · `Problem` (`participant-not-found`, nota de migración de `createRedemption`); 403 · `Problem` (`Forbidden`) |
| CA-08 | `prt_p13n04` (`DISABLED`, 2 000 disponibles) canjea 100 | 422 · `type` `participant-disabled`; `available` sigue en 2000. `BLOCKED`, `PENDING_ACTIVATION` y canje bloqueado: P-06 |
| CA-09 | Concurrencia: `prt_p13n03` (5 000) manda a la vez dos canjes de 3 000 con claves K3 y K4 | Uno 201 y otro 422 `insufficient-balance`; `available` 2000 y un solo `CANJE_NORMAL` (S-01) |
| CA-10 | Falla el almacén al registrar el canje de CA-01 (fallo simulado) | 500 · `Problem` (`InternalError`) con `correlationId`; `available` sigue en 4500; sin movimiento ni mensaje |
| CA-11 | `getRedemption` de `rdm_p13n10`; de `rdm_p13n51` (de `prg_el-tornillo`); de `rdm_p13n99` (no existe) | 200 · `status` `CONFIRMED`, `points` 2000, `reference` `ord_p13n10`, `channel` `WEB`; 403 `Forbidden`; 404 `NotFound` |
| CA-12 | `reverseRedemption` de `rdm_p13n10` con `reason` «Pedido anulado (sintético)» y la clave K5 | 201 · `Movement` con `type` `REVERCION_CANJE`, `points` +2000 y `balanceAfter` 3000. `getRedemption` da `status` `REVERSED` |
| CA-13 | Después de CA-12: K5 con el mismo cuerpo; K5 con otro `reason`; otra clave, K6, sobre `rdm_p13n10`; y K7 sobre `rdm_p13n11` (ya `REVERSED`) | 200 · el mismo `Movement`, `available` sigue en 3000; 409; 409 (ya revertido; `type`: P-08); 409 |
| CA-14 | `reverseRedemption` de `rdm_p13n51` y de `rdm_p13n99` | 403 `Forbidden`; 404 `NotFound`; ningún movimiento |
| CA-15 | `listRedemptions` con `status`=`REVERSED`; con `from`=`to`=2026-11-20; con `size`=101 | 200 con `rdm_p13n11` y sin `rdm_p13n10`; 200 con `rdm_p13n10` y sin `rdm_p13n11` (del 21/11); 400 |
| CA-16 | `getRedemptionItems` de `rdm_p13n51` y de `rdm_p13n99` | 403 `Forbidden`; 404 `NotFound`. Las líneas de un canje propio: P-04 |
| CA-17 | Sin `Authorization`, o con un `X-UIRequest` con `aud` `core-catalogo`, en `createRedemption` y `reverseRedemption` | 401 · `Problem` (`Unauthorized`); ni débito ni reverso (S-04) |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas de la plataforma** (core-puntos, tag `redemptions`):
- `createRedemption` debita de forma atómica; exige `Idempotency-Key` (T-03); `points` ≥ 1 es el total neto;
  `origin` es `CANJE_NORMAL` o `CANJE_MANUAL`; al confirmar publica `points.redeemed.v1` y no espera sus efectos.
- No valida stock: es del Core de Catálogo, «orquestado por el flujo de checkout antes de llamar aquí» (P-01).
- 422 por regla de negocio: `insufficient-balance`, `invalid-origin`, `participant-disabled`; 404
  `participant-not-found`. Los -1…-4 de la nota de migración son del monolito wilson-ec, no los de Bim.
- `reverseRedemption` devuelve los puntos con un `REVERCION_CANJE`; 409 si ya se revirtió o si la clave se reutiliza
  con otro cuerpo; 422 si el canje «no es reversible según las reglas del programa», que están por validar (P-03).
- Revertir y listar sólo desde los Admin; registrar, también el participante (*self*)
  (`portal/guias/gateway-autorizacion.html`, `gen-gateway-rutas.py`).
- Errores en RFC 9457 con `correlationId` (T-02); en Bim, un canje rechazado da 409 con `code` y `message` (C-E06).

**Las validaciones de Bim (-1…-8) y dónde vive cada una:**

| Bim | Qué comprueba («Reglas del negocio › Canje») | Historia | Respuesta en la plataforma |
|-----|-----------------------------------------------|----------|----------------------------|
| -1 | El beneficio existe, está activo y en campaña | PLAT-14 | core-catalogo: `Product.status` `ACTIVE`/`INACTIVE`; el producto no tiene fechas de campaña |
| -1 | Destacado activo: el participante está entre sus usuarios | PLAT-16 | No existe: los segmentos van por criterios, sin carga de miembros (épica §4) |
| -7 | El beneficio no es solo informativo | PLAT-14 | No existe |
| -2 | El participante existe y está activo | PLAT-6 y **esta** | 404 `participant-not-found`; 422 `participant-disabled` (CA-07, CA-08) |
| -8 | El nivel alcanza el del beneficio | PLAT-12, PLAT-14 | Sin contrato (ADR-021) |
| -5 | No tiene un cupón vigente del mismo beneficio | PLAT-18 | Sin contrato (ADR-022) |
| -6 / -3 | Quedan códigos de precarga / usos del reutilizable | PLAT-18 | Sin contrato |
| -3 | Queda stock (-1 = sin límite) | PLAT-15 | core-catalogo `decrementStock`: 422 `out-of-stock` (C-E14) |
| -4 | No superó la frecuencia | PLAT-15 | core-catalogo `decrementStock`: 422 `redemption-frequency-exceeded` |
| — | Le alcanzan los puntos (Bim no lo valida: C-E04) | **Esta** | 422 `insufficient-balance` (CA-02) |

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Saldo justo / un punto más | 4 500 / 4 501 con 4 500 disponibles | 201 / 422 `insufficient-balance` |
| `points` por debajo / en el mínimo | 0 / 1 | 400 / 201 |
| Misma clave: mismo cuerpo / otro cuerpo | K1 | 200 / 409 |
| Reverso: primero / segundo | `rdm_p13n10` | 201 / 409 |
| Varias reglas incumplidas a la vez | `DISABLED` y sin saldo | Pendiente (P-07) |
| `origin` `CANJE_MANUAL` desde `WEB` | `prt_p13n01` | Pendiente (P-05) |
| Canje sin puntos (beneficio de Bim) | `points` 0 | 400 hoy; pendiente (P-E04) |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad de core-puntos, sin pantalla; la web, la app y el Admin de la aplicación cliente quedan
fuera de la épica (épica §0). Lo que responde la plataforma:

| Operación | Respuesta | Cuándo | Cuerpo |
|-----------|-----------|--------|--------|
| `createRedemption` | 201 / 200 | Canje registrado (con `Location`) / repetición con la misma clave | `Redemption` |
| | 400 | Fuera del schema; sin `Idempotency-Key` | `Problem` (`BadRequest`) |
| | 404 | Participante inexistente | `Problem` (`participant-not-found`) |
| | 409 | Misma clave con otro cuerpo | `Problem` |
| | 422 | `insufficient-balance`, `invalid-origin`, `participant-disabled` | `Problem` |
| `getRedemption` · `getRedemptionItems` | 200 / 404 | Canje del programa / inexistente | `Redemption` · lista de `RedemptionItem` / `Problem` |
| `reverseRedemption` | 201 / 200 | Reverso registrado / repetición con la misma clave | `Movement` (`REVERCION_CANJE`) |
| | 409 / 422 | Ya revertido o clave con otro cuerpo / no reversible (P-03) | `Problem` |
| `listRedemptions` | 200 / 400 | Página de canjes / filtro o paginación fuera de rango | `RedemptionPage` / `Problem` |
| Todas | 401 / 403 / 500 | Token o `X-UIRequest` no válido / otro tenant / fallo interno | `Problem` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: [`qa/casos/datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) («ahora» = **2026-12-01T10:00:00-05:00**;
`prg_bim`, `prg_el-tornillo`, `prt_sint51`, `prt_sint99`) y los de esta historia, que irán a
`qa/casos/PLAT-13-canje-puntos.md`. Los puntos disponibles salen de una acreditación `CARGA_MANUAL` previa.
Claves sintéticas: K*n* = `13000000-0000-4000-8000-00000000000`*n* (K1…K7).

| Participante (`prg_bim`) | Documento | Estado | Disponibles | Para qué |
|--------------------------|-----------|--------|-------------|----------|
| `prt_p13n01` | DNI `00001301` | `ACTIVE` | 4 500 | CA-01, CA-02, CA-04, CA-05, CA-10 |
| `prt_p13n02` | DNI `00001302` | `ACTIVE` | 1 000 | CA-03, CA-06 |
| `prt_p13n03` | DNI `00001303` | `ACTIVE` | 5 000 | CA-09 |
| `prt_p13n04` | DNI `00001304` | `DISABLED` | 2 000 | CA-08 |
| `prt_p13n05` · `prt_p13n06` · `prt_p13n07` | DNI `00001305`…`07` | `BLOCKED` · `PENDING_ACTIVATION` · `ACTIVE` con `redemptionEnabled` false | 2 000 cada uno | P-06 |
| `prt_p13n08` | DNI `00001308` | `ACTIVE` | 1 000 (3 000 − el canje `rdm_p13n10`) | CA-11…CA-13 |

| Canje | Programa | Participante | Puntos | Estado | `reference` | `channel` | `createdAt` |
|-------|----------|--------------|--------|--------|-------------|-----------|-------------|
| `rdm_p13n10` | `prg_bim` | `prt_p13n08` | 2 000 | `CONFIRMED` | `ORDER` `ord_p13n10` | `WEB` | 2026-11-20T15:00:00Z |
| `rdm_p13n11` | `prg_bim` | `prt_p13n08` | 500 (devueltos el 2026-11-22) | `REVERSED` | `ORDER` `ord_p13n11` | `WEB` | 2026-11-21T15:00:00Z |
| `rdm_p13n51` | `prg_el-tornillo` | `prt_sint51` | 1 000 | `CONFIRMED` | `ORDER` `ord_p13n51` | `WEB` | 2026-11-20T15:00:00Z |
| `rdm_p13n99` | — | — | — | No existe | — | — | — |

Descuento: `dsc_p13n01`, código `SINT10`, del catálogo `cat_bim_main` (core-catalogo; aquí sólo viaja como evidencia).

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Quién llama a `decrementStock` y en qué orden frente a `createRedemption`? core-catalogo dice que lo ejecuta «el orquestador del canje ANTES de debitar puntos» y core-puntos, que lo orquesta «el flujo de checkout»; pero la guía del Gateway marca `stock/decrement` y `stock/restore` como «NUNCA EXPUESTA», con «Core de Puntos, durante el canje/reverso» como único llamador | Arquitectura | 2026-11-24 | — |
| P-02 | ¿`reverseRedemption` devuelve el stock (`restoreStock`)? ¿Quién lo llama? | Arquitectura | 2026-11-24 | — |
| P-03 | Reglas del reverso, que el contrato marca «REQUIERE VALIDACIÓN de negocio»: ventana de tiempo, quién autoriza y cuándo responde 422 | Negocio | 2026-11-24 | — |
| P-04 | ¿Cómo se registran las líneas que devuelve `getRedemptionItems` (producto, cantidad, puntos), si `RedemptionRequest` no las trae? | Arquitectura | 2026-11-24 | — |
| P-05 | ¿Cuándo responde 422 `invalid-origin`, si el enum ya limita `origin`? ¿`CANJE_MANUAL` sólo vale desde los Admin («Registrar canje: ✔ (manual)»)? | Arquitectura | 2026-11-24 | — |
| P-06 | ¿Qué estados dan `participant-disabled`: `BLOCKED`, `PENDING_ACTIVATION`, el canje bloqueado (`redemptionEnabled` false, `changeRedemptionStatus`)? ¿Cómo los conoce core-puntos? | Negocio | 2026-11-24 | — |
| P-07 | Si fallan varias reglas a la vez (deshabilitado y sin saldo), ¿qué `type` se devuelve? Bim responde el primero de su orden | Negocio | 2026-11-24 | — |
| P-08 | ¿Qué `type` llevan el 409 «ya revertido» y el 422 «no reversible»? `reverseRedemption` no documenta 400: ¿qué responde sin `reason`? | Arquitectura | 2026-11-24 | — |
| P-09 | ¿Qué lleva el mensaje `points.redeemed.v1`? No hay contrato de eventos en `contratos/` | Arquitectura | 2026-11-24 | — |

Además, las de la épica que le tocan: **P-E04** (¿el canje de un beneficio de Bim gasta puntos? Si no, `points` ≥ 1
lo impide), P-E05 (quién traduce los errores de Bim, C-E06), P-E08 (dueño del cupón), P-E09 y P-E11.

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | [`core-puntos/v0.1.0/openapi.yaml`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml) · `createRedemption`, `getRedemption`, `listRedemptions`, `reverseRedemption`, `getRedemptionItems` (schemas `RedemptionRequest`, `Redemption`, `AppliedDiscount`, `ReversalRequest`, `RedemptionItem`) |
| Contrato relacionado | [`core-catalogo/v0.1.0/openapi.yaml`](../../contratos/apis/core-catalogo/v0.1.0/openapi.yaml) · `decrementStock`, `restoreStock` (PLAT-15) |
| ADR | ADR-001 (tenant por `X-UIRequest`), ADR-011 (convivencia del canje con el monolito, pendiente); ADR-021 y ADR-022 por escribir (PLAT-12, PLAT-18) |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) «Errores» e «Idempotencia»; [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) («Registrar canje», «Revertir canje», «Operaciones que el Gateway NUNCA expone») |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html), «Reglas del negocio › Canje» y «El modelo del negocio» (Beneficio, Cupón) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-13-canje-puntos.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-13-canje-puntos.md` |
| Historia en Jira | `PLAT-13` (provisional, P-E10) |
| Pull request | pendiente |
