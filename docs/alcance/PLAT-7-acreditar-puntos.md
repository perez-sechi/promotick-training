# PLAT-7 · Acreditar puntos por un hecho de negocio

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-7 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **aplicación cliente** (desde su Admin, canal `ADMIN` o `ADMIN_SAAS`, o como integrador externo a través
> del Gateway, canal `API_EXTERNA`) quiero **acreditar puntos a un participante por un hecho de negocio y recibir
> su saldo resultante** para **que cada hecho sume una sola vez, aunque repita la petición**.

**Fuentes:** `contratos/apis/core-puntos/v0.1.0/openapi.yaml` · `createAccrual`; `contratos/API-STYLE-GUIDE.md`;
`contratos/portal/guias/convenciones.html`, `uirequest.html` y `gateway-autorizacion.html`;
`contratos/gen-gateway-rutas.py` (`TAG_RULES`); la épica (T-01…T-07); la aplicación de referencia
`docs/referencia/bim-beneficios-arquitectura-v2.html`. Borrador propuesto por la IA: lo revisa y aprueba una persona.

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue la aplicación cliente:** registra en la plataforma los puntos de un hecho de negocio (una factura,
  una venta, un evento de su datalake) y recibe el movimiento con el saldo disponible resultante (`balanceAfter`).
  Si reintenta con la misma `Idempotency-Key`, recibe el mismo resultado y el participante no recibe los puntos dos veces.
- **Qué pide la aplicación de referencia:** «Los puntos llegan del datalake como eventos» («Alcance › El recorrido
  del participante», Suma puntos); «Un `transactionId` repetido no suma puntos» y la respuesta trae el saldo
  (`currentBalance`) («Alcance › Reglas del negocio › Puntos y niveles»).
- **Por qué ahora:** es la historia de arranque de la célula 2. PLAT-8, PLAT-9, PLAT-10, PLAT-11 y PLAT-19 dependen
  de ella (épica §4).

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- La acreditación externa (`createExternalAccrual` de api-gateway) y buscar al participante por documento: PLAT-19.
  Aquí sólo se recibe lo que el Gateway reenvía, con canal `API_EXTERNA` (S-01).
- La acreditación en lote (`createBulkAccrual`, `getBulkAccrualStatus`): PLAT-8 (C-E08).
- Calcular los puntos con el código de evento: el llamador envía los puntos ya calculados (P-E12).
- El vencimiento de los puntos: PLAT-11 (C-E05, P-E07). Aquí `effectiveDate` sólo se guarda (P-09).
- El nivel en la respuesta: PLAT-12 (C-E03).
- Registrar al participante que no existe, como hace Bim: PLAT-5 (C-E02). Aquí la respuesta es 404.
- Los aceleradores (`acceleratorId`): no son de la épica (PLAT-1 §1) (S-03).
- Revertir una carga (`reverseMovement`): no está en ninguna historia de la épica (P-13).
- Publicar el evento en Kafka y fijar su formato. Aquí el evento sale por un puerto con un doble de prueba (P-08).
- Consultar el saldo y los movimientos: PLAT-9 y PLAT-10.
- mTLS (ADR-013), validar el Bearer, la tecnología del Gateway (ADR-016), el backend de observabilidad (ADR-009) y la
  convivencia con el monolito (ADR-002, ADR-011): son decisiones pendientes, no esta historia.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | El Gateway atiende `createExternalAccrual` llamando a `createAccrual` con el `participantId` que resuelve, `origin` `CARGA_MANUAL` (el único valor admitido), la misma `Idempotency-Key` y `channel` `API_EXTERNA` en el `X-UIRequest` | Arquitectura | Pendiente |
| S-02 | El disponible es la suma de los `points` de todos los movimientos del participante en el programa (créditos en positivo; canjes, vencimientos y reversos en negativo); `pending` no interviene. `PLAT-9-saldo.md` S-01 lo escribe como `accrued` − `redeemed` − `expired` − `pending`: hay que acordar una sola definición | Arquitectura (con PLAT-9) | Pendiente |
| S-03 | `prg_bim` no tiene aceleradores activos, así que `acceleratorId` no viene y `points` es el pedido | Jefe de proyecto | Pendiente |
| S-04 | El estado y el programa del participante los da participantes-membresias. En esta historia los da un doble de prueba con los participantes sintéticos (spec D-08) | Arquitectura | Pendiente |
| S-05 | El Core sólo comprueba que llega `Authorization: Bearer …`; validarlo depende de ADR-013 | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7. Salvo que se diga otra cosa: `X-UIRequest` U-01 (`prg_bim`, canal `ADMIN`), `Authorization`
presente, `X-Correlation-Id` presente, cuerpo B-01 y «ahora» = 2026-12-01T10:00:00-05:00. «Sin movimiento» quiere
decir que el libro de movimientos y el disponible no cambian y que no se publica evento. Cada CA parte de los datos de
la sección 7, no del resultado de otro CA. Los `type` van bajo `https://apis.promotick.com/problems/`:
`participant-disabled` y `participant-not-found` ya los usa core-puntos (`createRedemption`); `idempotency-key-reused`
es una propuesta (spec D-01, P-03).

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `prt_p7n02` (ACTIVE, disponible 1.500), K-01 y B-01 (1.000 puntos, `CARGA_MANUAL`, `INVOICE` `fac-p7-0002`, `effectiveDate` 2026-12-01) | 201 · `Movement` con `id` `mov_…`, `participantId` `prt_p7n02`, `type` `CARGA_MANUAL`, `points` 1000, `balanceAfter` 2500, `reference` `INVOICE`/`fac-p7-0002`, `channel` `ADMIN`, `createdAt` `2026-12-01T15:00:00Z`. El disponible queda en 2.500 |
| CA-02 | Frontera inferior: `prt_p7n01` (ACTIVE, sin cuenta de puntos), 1 punto, K-03 | 201 · `points` 1, `balanceAfter` 1; se crea su cuenta de puntos |
| CA-03 | `points` 0, −1, 1.5 y `"1000"` (cadena) para `prt_p7n02`, K-04 | 400 en los cuatro; sin movimiento; el disponible sigue en 1.500 |
| CA-04 | `origin` `CANJE_NORMAL` (es un débito) y `EVENTO_DATALAKE` (no existe), K-04 | 400 (propuesta D-02); sin movimiento |
| CA-05 | Cuerpo sin `participantId`, sin `points` o sin `origin`; `reference` sin `id`; `reference.type` `FLIGHT`; `effectiveDate` `2026-02-30` o `01/12/2026`; cuerpo vacío | 400 en todos; sin movimiento |
| CA-06 | K-01 + B-01 enviado dos veces, cada vez con su propio `X-UIRequest` (otro `jti`) | La primera, 201; la segunda, 200 con el mismo `Movement` (mismo `id`, `balanceAfter` 2500, `createdAt`). Un solo movimiento; disponible 2.500; un solo evento |
| CA-07 | K-01 + B-01 (201), después K-02 con 500 puntos (201, `balanceAfter` 3000), después K-01 + B-01 otra vez | La última, 200 con `balanceAfter` 2500 (el original, no 3000); el disponible sigue en 3.000 |
| CA-08 | K-01 ya usada con B-01; llega K-01 con B-02 (1.001 puntos) | 409 · `type` `…/problems/idempotency-key-reused`; sin segundo movimiento; disponible 2.500 |
| CA-09 | Sin `Idempotency-Key`; con `Idempotency-Key` `clave-1` (no es UUID); sin `X-Correlation-Id` | 400 en los tres; sin movimiento |
| CA-10 | K-01 ya usada en `prg_bim` (CA-01); desde `prg_el-tornillo` (U-09) llega K-01 con B-10 (`prt_sint51`, 1.000 puntos) | 201 con un movimiento nuevo de `prt_sint51` (`balanceAfter` 1000); nunca el movimiento de `prg_bim` |
| CA-11 | `prt_sint03` (DISABLED), K-05 | 422 · `type` `…/problems/participant-disabled`; sin movimiento |
| CA-12 | `prt_sint04` (BLOCKED) con K-06 y `prt_sint05` (PENDING_ACTIVATION) con K-07 | Propuesta (el contrato sólo excluye al «deshabilitado», D-10): 201 en los dos. **Pendiente de P-02** |
| CA-13 | `prt_sint51` (de `prg_el-tornillo`) con U-01 (`prg_bim`), K-08 | 403; sin movimiento en ninguno de los dos programas |
| CA-14 | `prt_sint99` (no existe), K-09 | 404 · `type` `…/problems/participant-not-found`; no se crea cuenta |
| CA-15 | Sin `X-UIRequest`; firmado con otra llave (U-05); `aud` `core-catalogo` (U-06); `exp` = «ahora» (U-07); `jti` ya usado (U-08); sin `Authorization` | 401 en los seis (propuesta D-03); sin movimiento |
| CA-16 | `prt_sint01` (ACTIVE) con canal `ADMIN` (K-10), `ADMIN_SAAS` (K-11) y `API_EXTERNA` (K-12) | 201 en los tres, con `channel` igual al del `X-UIRequest` |
| CA-17 | `prt_sint01` con canal `WEB`, `WEB_SAAS` y `CONSOLA` (U-04) | 403 en los tres (propuesta D-04); sin movimiento |
| CA-18 | Falla el guardado en la base de datos con K-13 para `prt_p7n02`; después llega K-13 con el mismo cuerpo, sin fallo | La primera, 500 con `correlationId` y sin detalle interno, sin movimiento y disponible 1.500; la segunda, 201 con `balanceAfter` 2500 (un error no gasta la clave) |
| CA-19 | Las peticiones de CA-01 (201), CA-06 (la repetición, 200) y CA-11 (422) | Se publica `points.accrued.v1` una sola vez, por el movimiento de CA-01; ninguno por la repetición ni por el error |
| CA-20 | `prt_p7n03` (disponible 0): K-14 (+100) y K-15 (+200) a la vez; después K-16 (+300) enviada dos veces a la vez | K-14 y K-15: dos movimientos, `balanceAfter` 100 y 300 en algún orden. K-16: un solo movimiento, una respuesta 201 y otra 200 con el mismo cuerpo. Disponible final 600 |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas:**
- `points` entero ≥ 1, sin máximo; `origin` sólo `CARGA_MANUAL`; `participantId`, `points` y `origin`
  obligatorios; `reference` opcional, con `type` (`ORDER`, `INVOICE`, `CAMPAIGN`, `TRAINING`, `ACTION`, `OTHER`; no
  hay `FLIGHT`) e `id`; `effectiveDate` opcional, en formato `date` (`AccrualRequest`, `Reference`).
- Cabeceras obligatorias: `X-UIRequest`, `X-Correlation-Id` e `Idempotency-Key` (UUID) (`createAccrual`
  · parámetros; `API-STYLE-GUIDE.md` «Headers»).
- Misma clave y mismo cuerpo → 200 con el resultado original; misma clave y otro cuerpo → 409 (T-03;
  `API-STYLE-GUIDE.md` «Idempotencia»; `createAccrual` 200 y 409).
- `balanceAfter` es el «saldo disponible resultante tras aplicar el movimiento» (`Movement.balanceAfter`). El saldo
  nunca es de consistencia eventual (ADR-003).
- El libro de movimientos es inmutable: una corrección es un reverso más una acreditación nueva (`reverseMovement`).
- La cuenta de puntos se crea «de forma perezosa en la primera acumulación» (`core-puntos` · `info.description`).
- Participante deshabilitado → 422 (`createAccrual` 422), `type` `participant-disabled` (`createRedemption` 422 y
  api-gateway `createExternalRedemption`). No existe → 404 (`participant-not-found`, nota de migración de
  `createRedemption`). De otro tenant → 403 (T-05; `getBalance`: «este servicio revalida la pertenencia»).
- Pueden acreditar el Admin bespoke (`ADMIN`), el Admin SaaS (`ADMIN_SAAS`) y el cliente externo (`API_EXTERNA`,
  scope `points:write`); el participante (`WEB`, `WEB_SAAS`) y la Consola (`CONSOLA`), no
  (`gen-gateway-rutas.py` · `TAG_RULES` `("core-puntos","accruals")` = `ADM`, `SAAS`; `gateway-autorizacion.html`
  «Matriz de autorización», fila «Acumulación»).
- `X-UIRequest`: JWT ES256 del Gateway, `aud` = `core-puntos`, TTL de 60 s y `jti` único (T-01, `UIRequestClaims`).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Puntos, lado de abajo | 0 | 400 |
| Puntos, en el límite | 1 | 201 |
| Puntos muy grandes | 2.147.483.647 y 2.147.483.648 | **Pendiente de P-10** |
| `exp` del `X-UIRequest`, en el límite | `exp` = «ahora» | 401 |
| `exp`, justo dentro | `exp` = «ahora» + 1 s | 201 |
| Mismo cuerpo con otro orden de campos o espacios | K-01 + B-01 reordenado | 200 (propuesta D-06) |
| Repetición cuando el participante ya está deshabilitado | K-01 + B-01 tras deshabilitar a `prt_p7n02` | 200 con el original (propuesta D-05) |
| Reintento tras un 422 | K-05 cuando `prt_sint03` vuelve a ACTIVE | 201: un error no gasta la clave (propuesta D-06) |
| Campo no declarado en el cuerpo | `"canal":"x"` en B-01 | Se ignora: el schema no pone `additionalProperties: false` |
| `effectiveDate` ausente, futura (2026-12-02) o pasada (2025-01-01) | — | Se guarda tal cual; qué significa: **pendiente de P-09** |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: core-puntos es una API interna, sin pantallas; sólo la alcanza el Gateway (`core-puntos`
· `info.description`). Respuestas del Core (`createAccrual`), todas las de error en `application/problem+json` con
`correlationId`:

| Código | Cuándo | Cuerpo |
|--------|--------|--------|
| 201 | Acreditación nueva | `Movement` |
| 200 | Misma `Idempotency-Key` y mismo cuerpo | El `Movement` original |
| 400 | Cuerpo o cabeceras que no cumplen el contrato | Problem `about:blank` (propuesta D-01) |
| 401 | Sin `Authorization`, o `X-UIRequest` ausente, mal firmado, caducado, con otro `aud` o `jti` repetido | Problem `about:blank` (propuesta D-03) |
| 403 | Participante de otro tenant, o canal no autorizado | Problem `about:blank` (propuestas D-01, D-04) |
| 404 | El participante no existe | Problem `…/problems/participant-not-found` |
| 409 | Misma `Idempotency-Key` con otro cuerpo | Problem `…/problems/idempotency-key-reused` (propuesta D-01) |
| 422 | Participante deshabilitado | Problem `…/problems/participant-disabled` |
| 500 | Error interno | Problem `about:blank`, sin detalle interno |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: `qa/casos/datos-sinteticos.md` y la sección «Datos sintéticos» de `qa/casos/PLAT-7-acreditar-puntos.md`, con
el detalle de cada dato. «Ahora»: **2026-12-01T10:00:00-05:00**.

| Id | Dato | Para qué |
|----|------|----------|
| `prt_sint01`, `prt_sint03`, `prt_sint04`, `prt_sint05` | `prg_bim`: ACTIVE, DISABLED, BLOCKED, PENDING_ACTIVATION | CA-11, CA-12, CA-16, CA-17 |
| `prt_sint51`, `prt_sint99` | Otro tenant; no existe | CA-10, CA-13, CA-14 |
| `prt_p7n01` | ACTIVE, sin cuenta de puntos | CA-02 |
| `prt_p7n02` | ACTIVE, disponible 1.500 (`mov_p7n01` +3.000, `mov_p7n02` −1.200, `mov_p7n03` −300) | CA-01, CA-03…CA-09, CA-18 |
| `prt_p7n03` | ACTIVE, cuenta con disponible 0 | CA-20 |
| K-01…K-18 | `Idempotency-Key` fijas (UUID) | Todos |
| B-01…B-20 | Cuerpos de la petición, válidos y no válidos | Todos |
| U-01…U-09 | `X-UIRequest` firmados con la llave de prueba | Todos; CA-15, CA-17 |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | Un `origin` fuera del enum, ¿es 400 (no cumple el schema) o 422 `invalid-origin` (la descripción del 422 dice «origen inválido»)? Pasa lo mismo en `createRedemption` | Arquitectura | 2026-11-24 | — |
| P-02 | ¿Acredita un participante `BLOCKED` o `PENDING_ACTIVATION`? El contrato sólo dice «participante deshabilitado». En Bim, un participante que no existe se registra al llegar su evento | Negocio | 2026-11-24 | — |
| P-03 | ¿Qué `type` llevan el 409 por clave reutilizada y los 400, 401, 403 y 500? El contrato no los fija (propuesta D-01, compartida con PLAT-2 y PLAT-15) | Arquitectura | 2026-11-24 | — |
| P-04 | Un `X-UIRequest` ausente, mal firmado, caducado, con otro `aud` o con `jti` repetido, ¿es 401? El contrato sólo dice que «el servicio rechaza» la petición (compartida con PLAT-2 y PLAT-15) | Arquitectura | 2026-11-24 | — |
| P-05 | ¿El Core vuelve a comprobar el canal (403 a `WEB`, `WEB_SAAS` y `CONSOLA`) o sólo lo hace el Gateway? La guía dice que los Cores re-validan «firma y pertenencia al tenant», sin nombrar el canal | Arquitectura | 2026-11-24 | — |
| P-06 | ¿La `Idempotency-Key` vale dentro de un programa y una operación, o en toda la plataforma? ¿Cuánto tiempo se guarda? | Arquitectura | 2026-11-24 | — |
| P-07 | En producción, ¿cómo sabe core-puntos el estado y el programa de un participante? El `aud` del `X-UIRequest` es por salto y no hay evento de cambio de estado, sólo `participant.registered.v1` | Arquitectura | 2026-11-24 | — |
| P-08 | ¿Qué formato tiene `points.accrued.v1` y qué garantía de entrega (por ejemplo, outbox)? No hay schema en los contratos y ADR-010 sólo trata los consumidores | Arquitectura | 2026-11-24 | — |
| P-09 | `effectiveDate`: ¿qué vale si no viene? ¿Se admite una fecha futura, o una tan antigua que sus puntos ya habrían vencido? (P-E07) | Negocio | 2026-11-24 | — |
| P-10 | ¿Hay un máximo de puntos por acreditación? api-gateway habla de «puntos fuera de rango» (422) y el contrato no tiene `maximum` ni `format` | Negocio | 2026-11-24 | — |
| P-11 | ¿De dónde sale `createdBy`? Los claims del `X-UIRequest` no traen usuario y el Bearer no se valida todavía (S-05) | Arquitectura | 2026-11-24 | — |
| P-12 | ¿Cómo lleva Bim su `transactionId`: como `Idempotency-Key` derivada (es UUID) y como `reference.id` (¿con qué `reference.type`)? Hoy Bim responde REPETIDO aunque cambien los datos; la plataforma, 409 (P-E05, P-E12) | Arquitectura | 2026-11-24 | — |
| P-13 | `reverseMovement` (revertir una carga) no está en ninguna historia de la épica. ¿Entra en la primera entrega (P-E11)? | Jefe de proyecto | 2026-11-24 | — |

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) (fila PLAT-7; T-01…T-07; C-E02, C-E05, C-E08; P-E07, P-E12) |
| Contrato | `contratos/apis/core-puntos/v0.1.0/openapi.yaml` · `createAccrual`; contexto: `contratos/apis/api-gateway/v0.1.0/openapi.yaml` · `createExternalAccrual`, `UIRequestClaims` |
| Guías | `contratos/portal/guias/convenciones.html`, `uirequest.html`, `gateway-autorizacion.html`; `contratos/gen-gateway-rutas.py` |
| ADR | `contratos/adrs/ADR-003.md` (saldo sin consistencia eventual), ADR-009, ADR-010, ADR-013 |
| Aplicación de referencia | `docs/referencia/bim-beneficios-arquitectura-v2.html` · «Alcance › El recorrido del participante», «Alcance › Reglas del negocio › Puntos y niveles» |
| Especificación y plan | [`docs/specs/acreditar-puntos/spec.md`](../specs/acreditar-puntos/spec.md), [`plan.md`](../specs/acreditar-puntos/plan.md) |
| Escenarios Gherkin | [`qa/casos/PLAT-7-acreditar-puntos.feature`](../../qa/casos/PLAT-7-acreditar-puntos.feature) |
| Casos de la historia | [`qa/casos/PLAT-7-acreditar-puntos.md`](../../qa/casos/PLAT-7-acreditar-puntos.md) |
| Historia en Jira | `PLAT-7` (provisional) |
| Pull request | pendiente |
