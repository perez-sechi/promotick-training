# Especificación · PLAT-15 · Controlar el stock y la frecuencia de canje de un beneficio

**Estado:** borrador, pendiente de revisión. La IA lo propone y una persona lo revisa y aprueba (`../../../../claude-promotick/base/CLAUDE.md`).
**Historia:** PLAT-15 (clave provisional, épica P-E10) · **Épica:** PLAT-1 · **Core:** `core-catalogo`.
**Fuente:** `docs/alcance/PLAT-15-stock-frecuencia.md`. Rutas relativas a la raíz del repositorio; `…/catalogo/` es
`cores/core-catalogo/src/main/java/com/promotick/plataforma/catalogo/`.
**Prioridad de fuentes** (épica, cabecera): ADR → contrato y `API-STYLE-GUIDE.md` → guías del portal → aplicación de
referencia. Si el alcance contradice el contrato, manda el contrato y el alcance se corrige.

---

## 1. Requisitos

| R | Requisito | De dónde sale | CA |
|---|---|---|---|
| R1 | **Disponibilidad.** `getAvailability` devuelve `productId`, `stock`, `status` y `redemptionLimit`; `canRedeem` sólo si la consulta lleva `participantId`. | `getAvailability`, `Availability` | CA-01 a CA-04 |
| R2 | **`canRedeem`.** Stock ≥ 1 y, con la frecuencia activa, canjes del participante en el período < `maxPerParticipant`. | `Availability.canRedeem` («stock + frecuencia»); S-05 | CA-02, 03, 08, 21, 24 |
| R3 | **Descuento con stock.** Si stock ≥ `quantity`, el stock baja en `quantity`; si no, 422 `out-of-stock` sin ningún cambio. `quantity` ≥ 1. | `decrementStock`, `StockOperation` | CA-05, 06, 07 |
| R4 | **Frecuencia.** Con `enabled: true`, si el participante ya tiene `maxPerParticipant` canjes en el período, 422 `redemption-frequency-exceeded` sin cambios; con `enabled: false` no hay límite. Un descuento con éxito registra el canje del participante. | `decrementStock`, `RedemptionLimit`, `StockOperation.participantId` («validar/registrar») | CA-08, 09, 12, 13, 14 |
| R5 | **Período.** Cuentan los canjes de los últimos `periodDays` días hasta «ahora» (S-03; borde, P-02). | `RedemptionLimit.periodDays` | CA-10, 11 |
| R6 | **Uno tras otro.** Los descuentos simultáneos del mismo producto se evalúan en serie: nunca se descuenta por debajo de 0 ni se supera la frecuencia. | `decrementStock` («atómica»); Bim «Reglas del negocio › Canje» | CA-22, 23 |
| R7 | **Idempotencia.** `decrementStock` y `restoreStock`: misma `Idempotency-Key` y mismo cuerpo → 200 con el resultado original, sin repetir el efecto; otro cuerpo → 409. | `IdempotencyKey`; `API-STYLE-GUIDE.md` «Idempotencia»; épica T-03 | CA-16, 17, 19 |
| R8 | **Restauración.** `restoreStock` suma `quantity` al stock (compensación de un `decrementStock`). | `restoreStock` | CA-18 a CA-21 |
| R9 | **Stock fijado.** `updateStock` fija el stock absoluto (≥ 0) y guarda `reason` para auditoría. | `updateStock` | CA-24 a CA-26 |
| R10 | **Seguridad y tenant.** `Authorization` y `X-UIRequest` válidos (ES256, `aud` `core-catalogo`, `exp`, `jti`); el tenant sale del `X-UIRequest`; otro tenant → 403; no existe → 404. | Épica T-01, T-05; `uirequest.html`; `convenciones.html` | CA-27 a CA-30 |
| R11 | **Errores.** RFC 9457 con `correlationId` = `X-Correlation-Id`; un 500 no deja efectos parciales. | Épica T-02; `API-STYLE-GUIDE.md` «Errores» | CA-31 y todos los 4xx |
| R12 | **Contract-first.** El controlador implementa la interfaz generada del contrato y cada respuesta de las pruebas pasa el contract test. | Épica T-06; `cores/CLAUDE.md` | Todos |
| R13 | **Sin caché en el stock.** `decrementStock`, `restoreStock` y `updateStock` leen y escriben la base, nunca una caché. | ADR-003 | CA-16, 22 |
| R14 | **«Ahora».** Sale del `Clock` inyectado; en las pruebas, 2026-12-01T10:00:00-05:00. | `cores/CLAUDE.md`; `qa/casos/datos-sinteticos.md` | CA-10, 11 |

Los 31 CA tienen al menos un requisito. Nueve dependen de una pregunta abierta (§4.4).

---

## 2. Diseño

Sigue `cores/CLAUDE.md`: `api` → `aplicacion` → `dominio` y `persistencia`, interfaz generada del contrato, errores
`ProblemDetail`, `Clock` inyectado y H2 en memoria. No se propone ninguna capa ni patrón nuevo.

### 2.1 API

Base `/api/v1` (`servers` del contrato). Todas exigen `Authorization`, `X-UIRequest` y `X-Correlation-Id` (T-01).

| Operación | Ruta | Respuestas del contrato | Notas |
|---|---|---|---|
| `getAvailability` | `GET /catalogs/{catalogId}/products/{productId}/availability[?participantId=]` | 200, 401, 403, 404, 500 | No tiene 400 documentado (N-03) |
| `decrementStock` | `POST …/stock/decrement` + `Idempotency-Key` (UUID) + `StockOperation` | 200, 400, 401, 403, 404, 409, 422, 500 | Único con 422 |
| `restoreStock` | `POST …/stock/restore` + `Idempotency-Key` + `StockOperation` | 200, 400, 401, 403, 404, 409, 500 | Sin 422 (P-05, P-06) |
| `updateStock` | `PUT …/stock` con `{stock, reason}` | 200, 400, 401, 403, 404, 500 | Sin `Idempotency-Key`: el PUT absoluto ya es idempotente |

**200** (`Availability`), ejemplo de CA-02 con `prt_sint02`:

```json
{ "productId": "prd_p15n04", "stock": 50, "status": "ACTIVE",
  "redemptionLimit": { "enabled": true, "maxPerParticipant": 2, "periodDays": 30 }, "canRedeem": true }
```

**422**, ejemplo de CA-09:

```json
{ "type": "https://apis.promotick.com/problems/redemption-frequency-exceeded",
  "title": "Frecuencia de canje excedida", "status": 422,
  "detail": "El participante ya hizo 2 canjes de 2 permitidos en 30 días.",
  "instance": "/api/v1/catalogs/cat_bim_main/products/prd_p15n04/stock/decrement", "correlationId": "c0rr-p15-09" }
```

| Situación | `status` | `type` | `title` |
|---|---|---|---|
| Sin stock | 422 | `https://apis.promotick.com/problems/out-of-stock` | «Sin stock disponible» (ejemplo del contrato) |
| Frecuencia superada | 422 | `https://apis.promotick.com/problems/redemption-frequency-exceeded` | «Frecuencia de canje excedida» (propuesta, D-04) |
| Resto | 400, 401, 403, 404, 409, 500 | `about:blank` (propuesta, D-04) | El del código HTTP |

**Orden de comprobación** (D-05): 401 (filtro) → 400 (cuerpo y cabeceras) → 403 → 404 → idempotencia (200 repetido o
409) → reglas 422 (stock antes que frecuencia, propuesta pendiente de P-07).

### 2.2 Capas

| Capa | Qué se añade |
|---|---|
| `api` | `DisponibilidadController implements AvailabilityApi` (generada): llama al servicio y traduce su record al modelo generado. `FiltroUIRequest` (`OncePerRequestFilter`): valida `Authorization` y `X-UIRequest` y deja un `ContextoUIRequest` en la petición; responde 401 él mismo con `EscritorProblema`. `ManejadorProblemas` (`@RestControllerAdvice`): excepción → `ProblemDetail` con `type`, `instance` y `correlationId`. |
| `aplicacion` | `ConsultaDisponibilidadService` (`@Transactional(readOnly = true)`), `DescuentoStockService`, `RestauracionStockService`, `AjusteStockService`; record `Disponibilidad`; `ContextoUIRequest` (tenantId, programId, catalogId, participantId, channel); excepciones `SinStockException`, `FrecuenciaExcedidaException`, `ClaveIdempotenciaReutilizadaException`, `RecursoDeOtroTenantException`, `RecursoNoEncontradoException`, `UIRequestNoValidoException`. |
| `dominio` | Java puro: `EstadoProducto` (enum), `ReglaFrecuencia` (record `activa`, `maximo`, `dias`; `permite(canjesEnPeriodo, cantidad)`), `VentanaFrecuencia` (`desde(ahora)`; R5), `Stock` (`descontar`, `restaurar`, `puedeCanjear`). |
| `persistencia` | Entidades `Catalogo`, `Producto`, `RegistroCanje`, `AjusteStock`, `RespuestaIdempotente` y sus `JpaRepository` (§2.3). |
| Configuración | `PropiedadesCatalogo` (`@ConfigurationProperties("promotick")`): zona `America/Lima`, audiencia `core-catalogo`, llave pública del Gateway, `jti` vistos; `Clock` como bean. |

### 2.3 Modelo

| Tabla | Columnas | Para qué |
|---|---|---|
| `catalogo` | `id` (pk), `programa_id` | Tenant del catálogo (S-01). Mínima: el resto es de PLAT-14 |
| `producto` | `id` (pk), `catalogo_id`, `estado` (`ACTIVE`, `INACTIVE`, `EnumType.STRING`), `stock` (int ≥ 0), `frecuencia_activa`, `frecuencia_maximo`, `frecuencia_dias` | Stock y regla. Mínima: PLAT-14 añade el resto de la ficha |
| `registro_canje` | `id`, `producto_id`, `participante_id`, `cantidad`, `referencia_tipo`, `referencia_id`, `descontado_en` (instante con zona), `restaurado_en` (nulo) | Un registro por `decrementStock` con éxito; base de la frecuencia (D-02) |
| `ajuste_stock` | `id`, `producto_id`, `stock_anterior`, `stock_nuevo`, `motivo`, `canal`, `ajustado_en` | Auditoría de `updateStock` (`reason`) |
| `respuesta_idempotente` | `programa_id`, `operacion`, `clave` (pk compuesta), `huella`, `cuerpo`, `creada_en` | Idempotencia (D-03) |

**Frecuencia:** canjes en el período = registros de (`producto_id`, `participante_id`) con `descontado_en` >
«ahora» − `frecuencia_dias` días (S-03; borde, P-02) y `restaurado_en` nulo (si P-04 dice que el restore devuelve el
cupo). Si cuentan unidades (P-03), se suma `cantidad` en vez de contar filas. Índice por (`producto_id`,
`participante_id`, `descontado_en`).

### 2.4 Atomicidad y concurrencia

- `decrementStock`, `restoreStock` y `updateStock` son una transacción cada uno que empieza bloqueando la fila del
  producto: `@Lock(PESSIMISTIC_WRITE)` en el repositorio, que genera `SELECT … FOR UPDATE` (D-01).
- Con la fila bloqueada: idempotencia → reglas (stock y frecuencia, contando `registro_canje`) → `UPDATE` del stock,
  `INSERT` del registro y de la respuesta idempotente → commit. Todo o nada: un 422 o un 500 no escriben.
- Bloquear el producto serializa todos los canjes de ese producto, que es lo que hace Bim («se validan uno tras
  otro»), y cubre a la vez el stock y la frecuencia del participante.
- **H2 ahora:** el motor MVStore admite `SELECT … FOR UPDATE` con bloqueo de fila; lectura confirmada por defecto.
- **PostgreSQL después** (ADR-002): el mismo `SELECT … FOR UPDATE`; hay que fijar `lock_timeout` (la espera máxima es
  un pendiente, §4.2) y confirmar el comportamiento con un test contra PostgreSQL (Testcontainers) cuando haya entorno.
- `getAvailability` no bloquea: lee el último stock confirmado (R13 no lo prohíbe; el contrato admite caché ahí).

### 2.5 Idempotencia

- Clave: (`programa_id` del `X-UIRequest`, operación, `Idempotency-Key`). La misma clave en `decrementStock` y en
  `restoreStock` son dos registros distintos (D-03).
- Huella: SHA-256 de `catalogId`, `productId` y el cuerpo canónico (deserializado al modelo generado y serializado con
  campos ordenados), para que «mismo cuerpo» no dependa de espacios ni del orden de los campos.
- Misma huella → 200 con `cuerpo` guardado (el stock de entonces, CA-16); otra huella → 409 (CA-17).
- Sólo se guarda un 200, en la misma transacción que el efecto (S-08, P-13).
- Dos peticiones simultáneas con la misma clave y el mismo producto se serializan por el bloqueo de §2.4. Con la misma
  clave y otro producto, la segunda choca con la clave primaria: se captura, se relee y responde 409.

### 2.6 Seguridad

- `X-UIRequest`: JWT ES256 verificado con la llave pública del Gateway (configurable); `aud` = `core-catalogo`; `exp`
  posterior a «ahora» del `Clock`; `jti` no visto antes (D-06). Claims según `UIRequestClaims` (contrato api-gateway).
- `Authorization`: Bearer obligatorio. Qué emisor y qué dato identifican al orquestador está pendiente (P-08).
- Tenant: el `programa_id` del catálogo de la ruta debe ser el `programId` del `X-UIRequest`; si no, 403; catálogo o
  producto inexistentes en el tenant, 404 (T-05, S-01).
- `decrementStock` y `restoreStock` (`SRV`): sólo la identidad de servicio del orquestador (D-07, bloqueada por P-08),
  como la capa 4 de `uirequest.html` para `getProgramByDomain`. 403 en otro caso («el scope no autoriza», contrato).
- Llaves de prueba generadas al arrancar las pruebas; ninguna en el repositorio (`../../../../claude-promotick/base/CLAUDE.md`).

### 2.7 Caché

Fuera de esta historia. ADR-003: «El stock del checkout NUNCA se decide contra caché». Si más adelante
`getAvailability` se sirve de Redis, `decrementStock`, `restoreStock` y `updateStock` siguen yendo a la base.

---

## 3. Decisiones (propuestas para aprobar)

| D | Decisión | Motivo | Estado |
|---|---|---|---|
| D-01 | Bloqueo pesimista de la fila del producto en las tres escrituras. | Un `UPDATE … WHERE stock >= :q` cubre el stock pero no la frecuencia; el bloqueo optimista obliga a reintentar justo en el producto más pedido; `SERIALIZABLE` se comporta distinto en H2 y PostgreSQL. | Propuesta |
| D-02 | Un `registro_canje` por descuento, con su referencia e instante; la frecuencia se cuenta en la misma transacción. | `StockOperation.participantId` «para validar/registrar»; R4, R5. | Propuesta |
| D-03 | Idempotencia en tabla propia, en la misma transacción, por (programa, operación, clave), con huella de ruta + cuerpo canónico; sólo los 200. | T-03; atomicidad de R3 y R7; S-08. | Propuesta (P-13) |
| D-04 | `type` del contrato para los dos 422 y `about:blank` para el resto; `title` del 422 de frecuencia «Frecuencia de canje excedida». | El contrato sólo fija esos dos `type` y el `title` de `out-of-stock`; RFC 9457 y `convenciones.html` usan `about:blank` por defecto. | Propuesta |
| D-05 | Orden de comprobación de §2.1. | Ninguna fuente fija el orden salvo Bim (stock antes que frecuencia). | Propuesta (P-07) |
| D-06 | `jti` vistos en memoria durante su TTL (60 s). | Basta para una instancia; varias réplicas necesitan un almacén compartido (§4.2). | Propuesta |
| D-07 | El Core rechaza con 403 un `decrementStock` o `restoreStock` que no venga del orquestador. | Guía de autorización «NUNCA EXPUESTA» y «ninguna capa asume que la anterior funcionó». | Bloqueada por P-08 |
| D-08 | El Core no vuelve a comprobar la matriz de canales en `getAvailability` ni en `updateStock`. | La guía dice que la matriz es «configuración del Gateway … no lógica de los Cores». | Propuesta (P-10) |
| D-09 | Sin `canRedeem` en las respuestas de `decrementStock`, `restoreStock` y `updateStock`. | S-06. | Propuesta |
| D-10 | Generar del contrato sólo el tag `availability` y sus modelos (plan, F2). | El contrato tiene más de 4 000 líneas y 14 tags; 13 son de otras historias. | Propuesta |
| D-11 | Datos de prueba sólo en `src/test/resources`, cargados con `@Sql` antes de cada prueba. | S-09; las pruebas de concurrencia confirman en hilos propios y no se pueden deshacer con un rollback. | Propuesta |

---

## 4. Áreas de preocupación

### 4.1 Lo que no se puede cumplir hoy

- **N-01 · Stock sin límite** (épica C-E14). Bim usa -1; el contrato pide `stock` ≥ 0 en `updateStock` y en
  `ProductCreate`. CA-26 espera P-01, y la solución pasa por una ADR o un cambio de contrato.
- **N-02 · Llamada del orquestador.** Sólo el Gateway firma el `X-UIRequest`, con `aud` por salto; el orquestador no
  tiene uno con `aud` `core-catalogo`, y el enum `channel` no tiene canal de servicio (P-09). El Core se construye y se
  prueba con S-10, pero la integración con PLAT-13 queda bloqueada.
- **N-03 · Respuestas sin documentar.** `getAvailability` no tiene 400 (falta de `X-Correlation-Id`); `restoreStock` no
  tiene 422 (P-05); no hay `type` para un producto inactivo (P-06). Responder un código no documentado rompe el contract
  test (T-06): hace falta un PR al contrato con su plantilla.
- **N-04 · OpenTelemetry** (épica T-07): espera a ADR-009. Sólo `correlationId` en Problem y en el MDC de los logs.
- **N-05 · Tablas del monolito** (ADR-002): en producción los Cores escriben en las tablas actuales (`ProductoCatalogo`)
  con un solo escritor por tabla y fase. El modelo de §2.3 es propio del piloto y no busca esa paridad.

### 4.2 Supuestos sin verificar

| S | Situación |
|---|---|
| S-01 a S-10 | Los del alcance §3, todos pendientes. S-03 y S-10 sostienen CA-10, CA-11 y todas las pruebas de `decrementStock`. |
| S-11 | Espera máxima por el bloqueo de fila (`jakarta.persistence.lock.timeout`): ninguna fuente la fija. Propuesta: 2 s y 500 si se agota. |
| S-12 | `Authorization`: sin emisor ni JWKS conocidos, en el piloto se exige un Bearer firmado con la llave de prueba (P-08). |
| S-13 | `redemptionLimit` con `enabled: true` sin `maxPerParticipant` o sin `periodDays` es válido en el schema; se trata como configuración errónea de PLAT-14 y responde 500. Hay que confirmarlo con quien lleve PLAT-14. |

### 4.3 Conflictos

| C | Conflicto | Una fuente | La otra |
|---|---|---|---|
| C-01 | Quién descuenta | Épica PLAT-15 y PLAT-13: «Aplicación cliente (orquestador del canje)» | `gen-gateway-rutas.py` y la guía: `SRV`, «Core de Puntos»; `createRedemption`: «el flujo de checkout» (P-08) |
| C-02 | Qué es el stock | Bim: cupones activos y consumidos contra el stock; un cupón vencido o anulado libera la unidad | Contrato: contador que baja con `decrementStock` y sólo sube con `restoreStock` o `updateStock` (P-11). La épica no lo recoge |
| C-03 | Stock -1 | Bim: sin límite | Contrato: `stock` ≥ 0 (épica C-E14, P-01) |
| C-04 | Rechazo | Bim: 409 con el mensaje de su código (-3, -4) | Contrato: 422 con `type` (épica C-E06, P-E05) |
| C-05 | Stack | Contratos: Quarkus, generador `jaxrs-spec` (`contract-testing.md`) | Piloto: Spring Boot 4.1, generador `spring` (épica C-E01, P-E01) |
| C-06 | Canal del llamador | Épica §3: el scheduler usa el canal `JOB`; aquí, `decrementStock` y `restoreStock` son `SRV` | `UIRequestClaims.channel` (api-gateway) no tiene `JOB` (core-puntos lo añade en su propio enum) ni un canal de servicio (P-09) |
| C-07 | Versión del catálogo | ADR-003: «toda escritura incrementa la versión» | Cada canje es una escritura de stock: invalidaría la caché del catálogo en cada canje (P-14) |

### 4.4 Calidad del alcance

- 9 de 31 CA llevan `@duda` (CA-04, 11, 13, 14, 15, 20, 21, 26, 30): la historia no está «Lista» hasta cerrar P-01 a
  P-08 y P-10.
- CA-11 mezcla un lado confirmable sólo con S-03 y el borde exacto (P-02): si P-02 elige días naturales, hay que
  rehacer los datos de `prt_p15a01` a `prt_p15a03`.
- La fila de PLAT-15 en la épica cita sólo ADR-003; ADR-002 (escritor único por tabla) también le afecta.

---

## 5. Pendiente para aprobar

| # | Qué | Quién |
|---|---|---|
| 1 | Responder P-01 a P-14 del alcance | Arquitectura, Negocio |
| 2 | Aprobar o cambiar D-01 a D-11 | Arquitectura |
| 3 | Confirmar S-01 a S-13 | Arquitectura, Negocio, Desarrollo |
| 4 | Decidir si C-01 y C-02 entran en la épica (actor de PLAT-13 y PLAT-15; un C-E nuevo para la semántica del stock) | Jefe de proyecto |
| 5 | PR al contrato si N-01 o N-03 lo necesitan, con `.github/PULL_REQUEST_TEMPLATE.md` | Arquitectura |
| 6 | Revisar `qa/casos/PLAT-15-stock-frecuencia.md` y `.feature` | QA |
| 7 | Definición de hecho (épica P-E09, P-E13) | Jefe de proyecto |
