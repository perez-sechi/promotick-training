# PLAT-7 · Acreditar puntos por un hecho de negocio · casos

**Estado:** borrador. La IA lo propone; QA lo revisa y una persona lo aprueba (`../../../claude-promotick/base/CLAUDE.md`).
**Alcance:** [`docs/alcance/PLAT-7-acreditar-puntos.md`](../../docs/alcance/PLAT-7-acreditar-puntos.md) ·
**Escenarios:** [`PLAT-7-acreditar-puntos.feature`](PLAT-7-acreditar-puntos.feature) ·
**Spec y plan:** [`docs/specs/acreditar-puntos/`](../../docs/specs/acreditar-puntos/spec.md).
**Operación:** `POST /api/v1/points/accruals` (`createAccrual`, `apis/core-puntos/v0.1.0/openapi.yaml`).
**«Ahora»:** 2026-12-01T10:00:00-05:00 (`2026-12-01T15:00:00Z`, epoch 1796137200), de un `Clock` fijo.

Todas las pruebas: clase con `@Tag("PLAT-7")`, cada test con `@DisplayName("CA-xx · …")`, y las de la API validan
la respuesta contra el contrato (`.claude/rules/pruebas.md`). Ninguna está escrita todavía: «Tests» es la
propuesta del plan, **pendiente**. Salvo que se diga otra cosa: U-01, `Authorization` presente, `X-Correlation-Id`
`c0rr-p7-00xx` (xx = el CA) y B-01. «Sin movimiento»: el libro y la cuenta no cambian y no hay evento.

## Criterios

| CA | Criterio | Datos | Esperado | Tests |
|----|----------|-------|----------|-------|
| CA-01 | Acreditar devuelve el movimiento y el saldo resultante | `prt_p7n02` (disponible 1.500), K-01, B-01 | 201; `Movement` con `id` `^mov_[a-z0-9]{12}$`, `participantId` `prt_p7n02`, `type` `CARGA_MANUAL`, `points` 1000, `balanceAfter` 2500, `reference` `INVOICE`/`fac-p7-0002`, `channel` `ADMIN`, `createdAt` `2026-12-01T15:00:00Z`; disponible 2.500 | `AcreditacionApiTest` · «CA-01 · 201 con el movimiento y `balanceAfter` 2.500»; `AcreditarPuntosServiceTest` · «CA-01 · acredita 1.000 puntos y devuelve `balanceAfter` 2.500»; `SaldoTest`; `LibroMovimientosTest` (pendientes) |
| CA-02 | 1 punto es la frontera inferior; la primera acreditación crea la cuenta | `prt_p7n01` (sin cuenta), K-03, B-04 | 201; `points` 1, `balanceAfter` 1; existe la cuenta (`prg_bim`, `prt_p7n01`) con disponible 1 | `AcreditacionApiTest` · «CA-02 · 1 punto es la frontera: 201»; `AcreditarPuntosServiceTest` · «CA-02 · la primera acreditación de 1 punto crea la cuenta» (pendientes) |
| CA-03 | Puntos fuera del contrato dan 400 | `prt_p7n02`, K-04; `points` 0, −1, 1.5, `"1000"` | 400 Problem con `correlationId` `c0rr-p7-0003`; sin movimiento; disponible 1.500 | `AcreditacionApiTest` · «CA-03 · 0, −1, 1.5 y "1000" dan 400 sin movimiento» (pendiente) |
| CA-04 | Un `origin` fuera del enum da 400 (`@duda` P-01) | `prt_p7n02`, K-04; `origin` `CANJE_NORMAL`, `EVENTO_DATALAKE` | 400; sin movimiento | `AcreditacionApiTest` · «CA-04 · un `origin` fuera del enum da 400» (pendiente) |
| CA-05 | Cuerpo incompleto o mal formado da 400 | K-04; los cuerpos de la tabla «Cuerpos no válidos» | 400 en todos; sin movimiento | `AcreditacionApiTest` · «CA-05 · campos obligatorios, `FLIGHT` y fechas mal formadas dan 400» (pendiente) |
| CA-06 | Misma clave y mismo cuerpo: el resultado original, sin repetir el efecto | K-01 + B-01 dos veces (U-01 con `jti` distinto cada vez); también B-01r | 1.ª 201; 2.ª 200 con el mismo cuerpo (mismo `id`, `balanceAfter` 2500, `createdAt`); un movimiento; disponible 2.500; un evento | `IdempotenciaApiTest` · «CA-06 · misma clave y mismo cuerpo: 200 con el movimiento original y un solo movimiento», «CA-06 · mismo cuerpo con otro orden de campos y espacios: 200», «CA-06 · la repetición devuelve el original aunque el participante ya esté deshabilitado» (pendientes) |
| CA-07 | La repetición devuelve el saldo de entonces, no el actual | K-01 + B-01; K-02 + B-03; K-01 + B-01 | 201 (2500); 201 (3000); 200 con `balanceAfter` 2500; disponible 3.000 | `IdempotenciaApiTest` · «CA-07 · la repetición devuelve el `balanceAfter` original, no el actual»; `LibroMovimientosTest` · «CA-07 · cada movimiento guarda su saldo resultante y no se modifica» (pendientes) |
| CA-08 | Misma clave y otro cuerpo: 409 (`type`: `@duda` P-03) | K-01 + B-01; después K-01 + B-02 | 409 Problem `https://apis.promotick.com/problems/idempotency-key-reused`; un solo movimiento; disponible 2.500 | `IdempotenciaApiTest` · «CA-08 · misma clave y otro cuerpo: 409 `idempotency-key-reused`» (pendiente) |
| CA-09 | Cabeceras obligatorias | B-01 sin `Idempotency-Key`; con `Idempotency-Key: clave-1`; sin `X-Correlation-Id` (con K-04) | 400 en los tres; sin movimiento | `AcreditacionApiTest` · «CA-09 · sin clave, clave no UUID o sin `X-Correlation-Id` dan 400» (pendiente) |
| CA-10 | La clave de un programa no se ve desde otro (`@duda` P-06) | K-01 + B-01 en `prg_bim` (201); después K-01 + B-10 con U-09 | 201 con un movimiento nuevo de `prt_sint51`, `balanceAfter` 1000; el de `prt_p7n02` no aparece | `IdempotenciaApiTest` · «CA-10 · la misma clave en otro programa es otra clave» (pendiente) |
| CA-11 | Un participante deshabilitado no acredita | `prt_sint03` (DISABLED), K-05, B-05 | 422 Problem `https://apis.promotick.com/problems/participant-disabled`; sin movimiento | `ParticipanteApiTest` · «CA-11 · deshabilitado: 422 `participant-disabled`»; `AcreditarPuntosServiceTest` · «CA-11 · un participante deshabilitado no acredita»; `ReglaAcreditacionTest`; `IdempotenciaApiTest` · «CA-11 · tras un 422, la misma clave acredita cuando el participante vuelve a ACTIVE» (pendientes) |
| CA-12 | `BLOCKED` y `PENDING_ACTIVATION` acreditan (`@duda` P-02) | `prt_sint04` + K-06; `prt_sint05` + K-07; B-05 | 201 en los dos, `balanceAfter` 1000 | `ParticipanteApiTest` · «CA-12 · `BLOCKED` y `PENDING_ACTIVATION`: 201»; `AcreditarPuntosServiceTest`; `ReglaAcreditacionTest` (pendientes) |
| CA-13 | Participante de otro tenant | `prt_sint51` con U-01 (`prg_bim`), K-08, B-05 | 403; sin movimiento ni cuenta en `prg_bim` ni en `prg_el-tornillo` | `ParticipanteApiTest` · «CA-13 · de otro tenant: 403» (pendiente) |
| CA-14 | Participante inexistente | `prt_sint99`, K-09, B-05 | 404 Problem `https://apis.promotick.com/problems/participant-not-found`; no se crea cuenta | `ParticipanteApiTest` · «CA-14 · inexistente: 404 `participant-not-found`» (pendiente) |
| CA-15 | Credenciales no válidas (código: `@duda` P-04) | K-17; sin `X-UIRequest`; U-05; U-06; U-07; U-08 (2.ª vez); sin `Authorization` | 401 en los seis; sin movimiento. Con U-07b (`exp` = «ahora» + 1 s) y K-18: 201 | `UiRequestApiTest` · «CA-15 · sin `X-UIRequest`, otra llave, otro `aud`, caducado, `jti` repetido o sin `Authorization`: 401», «CA-15 · `exp` un segundo después de ahora: 201» (pendientes) |
| CA-16 | Los canales del Admin y del cliente externo acreditan | `prt_sint01`; U-01 + K-10, U-02 + K-11, U-03 + K-12; B-05 | 201 en los tres; `channel` `ADMIN`, `ADMIN_SAAS`, `API_EXTERNA` | `CanalApiTest` · «CA-16 · `ADMIN`, `ADMIN_SAAS` y `API_EXTERNA` acreditan y el movimiento lleva su canal» (pendiente) |
| CA-17 | Los canales del participante y de la Consola no acreditan (`@duda` P-05) | `prt_sint01`; U-04 (`WEB`, `WEB_SAAS`, `CONSOLA`); K-17; B-05 | 403 en los tres; sin movimiento | `CanalApiTest` · «CA-17 · `WEB`, `WEB_SAAS` y `CONSOLA`: 403» (pendiente) |
| CA-18 | Un error interno no deja nada a medias ni gasta la clave | `prt_p7n02`, K-13, B-01; la base de datos falla una vez | 1.ª: 500 Problem con `correlationId` `c0rr-p7-0018`, sin traza ni detalle interno; sin movimiento ni evento; disponible 1.500. 2.ª (mismo K-13 y cuerpo): 201, `balanceAfter` 2500 | `FalloInternoApiTest` · «CA-18 · un fallo de la base de datos da 500 sin movimiento ni evento», «CA-18 · tras el fallo, la misma clave acredita» (pendientes) |
| CA-19 | Se publica un evento por movimiento creado (formato: `@duda` P-08) | Las peticiones de CA-01, CA-06 (2.ª) y CA-11 | Un solo `points.accrued.v1` en el doble, con el movimiento de CA-01; ninguno por la repetición ni por el 422 | `EventoAcreditacionApiTest` · «CA-19 · un 201 publica un evento; la repetición y el 422, ninguno»; `AcreditarPuntosServiceTest` · «CA-19 · la acreditación entrega un evento al puerto; un error, ninguno» (pendientes) |
| CA-20 | Acreditaciones simultáneas | `prt_p7n03` (disponible 0): K-14 (B-20a) y K-15 (B-20b) a la vez; después K-16 (B-20c) dos veces a la vez | K-14 y K-15: 201 los dos, `balanceAfter` {100, 300}. K-16: un 201 y un 200 con el mismo cuerpo, un movimiento. Disponible final 600 = suma de los movimientos | `AcreditacionConcurrenteTest` · «CA-20 · dos acreditaciones a la vez cuentan las dos», «CA-20 · la misma clave a la vez deja un solo movimiento» (pendientes) |

## Datos sintéticos

Todo inventado (`../../../claude-promotick/base/CLAUDE.md`). Se suman a los de [`datos-sinteticos.md`](datos-sinteticos.md), de donde salen
`prg_bim`, `prg_el-tornillo`, `prt_sint01`, `prt_sint03`, `prt_sint04`, `prt_sint05`, `prt_sint51` y `prt_sint99`.
Ningún id de aquí está allí. En las pruebas, los participantes los da el doble `ParticipantesSinteticos` y las
cuentas y movimientos, `CP/src/test/resources/datos/PLAT-7.sql` (plan F2).

### Participantes propios (doble de participantes-membresias)

| participantId | Programa | Documento | Nombre | Estado | Para qué |
|---|---|---|---|---|---|
| `prt_p7n01` | `prg_bim` | DNI `00000701` | Gabriela Sintética | `ACTIVE` | CA-02: sin cuenta de puntos |
| `prt_p7n02` | `prg_bim` | DNI `00000702` | Héctor Sintético | `ACTIVE` | CA-01, CA-03…CA-09, CA-18: disponible 1.500 |
| `prt_p7n03` | `prg_bim` | DNI `00000703` | Inés Sintética | `ACTIVE` | CA-20: cuenta con disponible 0 |

`prt_sint01`, `prt_sint03`, `prt_sint04`, `prt_sint05` y `prt_sint51` no tienen cuenta en esta historia: su
primera acreditación la crea.

### Cuentas y movimientos previos

| Cuenta (`program_id`, `participant_id`) | Disponible |
|---|---|
| `prg_bim`, `prt_p7n02` | 1.500 |
| `prg_bim`, `prt_p7n03` | 0 (sin movimientos) |

| id | Participante | `type` | `points` | `saldo_despues` | `reference` | `fecha_contable` | `channel` | `createdAt` |
|---|---|---|---|---|---|---|---|---|
| `mov_p7n01` | `prt_p7n02` | `CARGA_MANUAL` | +3000 | 3000 | `INVOICE` `fac-p7-0001` | 2026-06-01 | `ADMIN` | `2026-06-01T14:00:00Z` |
| `mov_p7n02` | `prt_p7n02` | `CANJE_NORMAL` | −1200 | 1800 | `ORDER` `ord-p7-0001` | — | `WEB` | `2026-09-15T20:30:00Z` |
| `mov_p7n03` | `prt_p7n02` | `VENCIMIENTO` | −300 | 1500 | — | — | `JOB` | `2026-11-01T05:00:00Z` |

Disponible = suma de los movimientos (S-02): 3.000 − 1.200 − 300 = 1.500.

### Claves de idempotencia (UUID fijos)

| Clave | Valor | Para qué |
|---|---|---|
| K-01 | `00000007-0000-4000-8000-000000000001` | CA-01, CA-06, CA-07, CA-08, CA-10, CA-19 |
| K-02 | `00000007-0000-4000-8000-000000000002` | CA-07 (segunda acreditación) |
| K-03 | `00000007-0000-4000-8000-000000000003` | CA-02 |
| K-04 | `00000007-0000-4000-8000-000000000004` | CA-03, CA-04, CA-05, CA-09 (fallan antes de guardar: no se gasta) |
| K-05 | `00000007-0000-4000-8000-000000000005` | CA-11 y su reintento |
| K-06 | `00000007-0000-4000-8000-000000000006` | CA-12 (`BLOCKED`) |
| K-07 | `00000007-0000-4000-8000-000000000007` | CA-12 (`PENDING_ACTIVATION`) |
| K-08 | `00000007-0000-4000-8000-000000000008` | CA-13 |
| K-09 | `00000007-0000-4000-8000-000000000009` | CA-14 |
| K-10 | `00000007-0000-4000-8000-000000000010` | CA-16 (`ADMIN`) |
| K-11 | `00000007-0000-4000-8000-000000000011` | CA-16 (`ADMIN_SAAS`) |
| K-12 | `00000007-0000-4000-8000-000000000012` | CA-16 (`API_EXTERNA`) |
| K-13 | `00000007-0000-4000-8000-000000000013` | CA-18 |
| K-14 | `00000007-0000-4000-8000-000000000014` | CA-20 |
| K-15 | `00000007-0000-4000-8000-000000000015` | CA-20 |
| K-16 | `00000007-0000-4000-8000-000000000016` | CA-20 (la misma clave a la vez) |
| K-17 | `00000007-0000-4000-8000-000000000017` | CA-15, CA-17 (fallan antes de la idempotencia) |
| K-18 | `00000007-0000-4000-8000-000000000018` | CA-15 (U-07b, la frontera que se acepta) |

### Cuerpos

| Cuerpo | JSON | Para qué |
|---|---|---|
| B-01 | `{"participantId":"prt_p7n02","points":1000,"origin":"CARGA_MANUAL","reference":{"type":"INVOICE","id":"fac-p7-0002"},"effectiveDate":"2026-12-01"}` | CA-01, CA-06…CA-08, CA-18 |
| B-01r | `{ "effectiveDate": "2026-12-01", "origin": "CARGA_MANUAL", "reference": { "id": "fac-p7-0002", "type": "INVOICE" }, "points": 1000, "participantId": "prt_p7n02" }` | CA-06: el mismo cuerpo, reordenado |
| B-02 | B-01 con `"points":1001` | CA-08 |
| B-03 | `{"participantId":"prt_p7n02","points":500,"origin":"CARGA_MANUAL","reference":{"type":"INVOICE","id":"fac-p7-0003"}}` | CA-07 |
| B-04 | `{"participantId":"prt_p7n01","points":1,"origin":"CARGA_MANUAL"}` | CA-02 (sin opcionales) |
| B-05 | `{"participantId":"<el del CA>","points":1000,"origin":"CARGA_MANUAL"}` | CA-11…CA-14, CA-16, CA-17 |
| B-10 | B-01 con `"participantId":"prt_sint51"` | CA-10 |
| B-20a / b / c | `{"participantId":"prt_p7n03","points":100 / 200 / 300,"origin":"CARGA_MANUAL"}` | CA-20 |

**Cuerpos no válidos (CA-03, CA-04, CA-05)**, todos sobre B-01: `points` 0, −1, 1.5 y `"1000"`; `origin`
`CANJE_NORMAL` y `EVENTO_DATALAKE`; sin `participantId`; sin `points`; sin `origin`; `reference` `{"type":"INVOICE"}`;
`reference` `{"type":"FLIGHT","id":"vue-p7-0001"}`; `effectiveDate` `2026-02-30` y `01/12/2026`; cuerpo vacío.

### `X-UIRequest` de prueba

Firmados en cada prueba con la llave ES256 de prueba, generada al arrancar (`datos-sinteticos.md`). Claims base
(U-01): `iss` `https://gateway.promotick.internal`, `aud` `core-puntos`, `iat` 1796137200, `exp` 1796137260 («ahora»
+ 60 s), `jti` `uir_p7_` + un número único por petición, `tenantId` `bim`, `programId` `prg_bim`, `catalogId`
`cat_bim_main`, `channel` `ADMIN`. El canal por defecto es `ADMIN` porque la matriz del Gateway sólo deja acreditar
a `ADMIN`, `ADMIN_SAAS` y `API_EXTERNA` (`gen-gateway-rutas.py` · `TAG_RULES`;
`portal/guias/gateway-autorizacion.html`).

| Id | Cambia respecto a U-01 | Para qué |
|---|---|---|
| U-02 | `channel` `ADMIN_SAAS` | CA-16 |
| U-03 | `channel` `API_EXTERNA` | CA-16 |
| U-04 | `channel` `WEB`, `WEB_SAAS` o `CONSOLA` | CA-17 |
| U-05 | Firmado con un segundo par ES256, que no es el del Gateway | CA-15 |
| U-06 | `aud` `core-catalogo` | CA-15 |
| U-07 | `exp` 1796137200 (= «ahora») | CA-15 |
| U-07b | `exp` 1796137201 («ahora» + 1 s) | CA-15 (frontera: se acepta) |
| U-08 | `jti` `uir_p7_0099`, enviado dos veces | CA-15 (la segunda) |
| U-09 | `tenantId` `el-tornillo`, `programId` `prg_el-tornillo`, `catalogId` `cat_el-tornillo_main` | CA-10 |

`Authorization: Bearer token-de-prueba-p7`: un texto fijo, no un token real; el Core sólo comprueba que está (S-05).
