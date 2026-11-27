# Especificación · PLAT-7 · Acreditar puntos por un hecho de negocio

**Estado:** borrador, pendiente de revisión. La IA lo propone y una persona lo revisa y aprueba (`../../../../claude-promotick/base/CLAUDE.md`).
**Historia:** PLAT-7 · **Épica:** PLAT-1 «Plataforma Core de Puntos para aplicaciones cliente».
**Fuente:** `docs/alcance/PLAT-7-acreditar-puntos.md` (CA-01…CA-20, S-01…S-05, P-01…P-13). Las rutas son relativas a
la raíz del repositorio; `…/puntos/` es `cores/core-puntos/src/main/java/com/promotick/plataforma/puntos/`.

**Qué cubre:** la operación `createAccrual` (`POST /api/v1/points/accruals`) de
`apis/core-puntos/v0.1.0/openapi.yaml`. `createExternalAccrual` (api-gateway) aparece sólo como el origen
del canal `API_EXTERNA` (PLAT-19).

**Prioridad de fuentes** (épica, «Fuentes»): las ADR, después el contrato y la guía de estilo, después las guías del
portal y, al final, la aplicación de referencia. Si Bim pide algo distinto, es un conflicto (§4.3), no una regla.

---

## 1. Requisitos

| R | Requisito | De dónde sale | CA |
|---|---|---|---|
| R1 | **Acreditar.** Con un cuerpo válido, 201 y un `Movement`: `type` = `origin` (`CARGA_MANUAL`), `points` = el pedido, `participantId`, `reference` si vino, `channel` = el del `X-UIRequest`, `createdAt` = «ahora», `id` con prefijo `mov_` | `createAccrual` 201; `Movement`; `API-STYLE-GUIDE.md` «Diseño de recursos» (prefijos) | CA-01, CA-02, CA-16 |
| R2 | **Saldo resultante.** `balanceAfter` = disponible antes + `points`, calculado en la misma transacción que el movimiento. Se devuelve siempre, aunque el schema no lo exige | `Movement.balanceAfter`; ADR-003 («nunca [consistencia eventual] para saldo»); Bim «Reglas del negocio › Puntos y niveles» (la respuesta trae el saldo) | CA-01, CA-02, CA-07, CA-20 |
| R3 | **Cuenta perezosa.** Si el participante no tiene cuenta en el programa, la primera acreditación la crea | `core-puntos` · `info.description`; ADR-018 («la cuenta de puntos sigue siendo POR PROGRAMA») | CA-02, CA-10 |
| R4 | **Validación sintáctica → 400.** `participantId`, `points` (entero ≥ 1) y `origin` (enum) obligatorios; `reference` con `type` (enum) e `id`; `effectiveDate` en formato `date`; `X-Correlation-Id` e `Idempotency-Key` (UUID) presentes | `AccrualRequest`, `Reference`, `components.parameters`, `components.responses.BadRequest` | CA-03, CA-04, CA-05, CA-09 |
| R5 | **Idempotencia.** Misma clave y mismo cuerpo → 200 con el `Movement` original (también su `balanceAfter`), sin otro efecto; misma clave y otro cuerpo → 409. Las claves de un programa no se ven desde otro | T-03; `API-STYLE-GUIDE.md` «Idempotencia»; `createAccrual` 200 y 409; T-05 | CA-06, CA-07, CA-08, CA-10 |
| R6 | **Participante.** No existe → 404; de otro tenant → 403; `DISABLED` → 422. `BLOCKED` y `PENDING_ACTIVATION`: P-02 | `createAccrual` 422 («participante deshabilitado»); T-05; `getBalance` («este servicio revalida la pertenencia»); `ParticipantStatus` (participantes-membresias) | CA-11…CA-14 |
| R7 | **`X-UIRequest`.** Firma ES256 con la llave del Gateway, `aud` = `core-puntos`, `exp` posterior a «ahora», `jti` no usado; y `Authorization: Bearer` presente. Si no, 401 | T-01; api-gateway `UIRequestClaims`; `uirequest.html`; `components.responses.Unauthorized` | CA-15 |
| R8 | **Canal.** `ADMIN`, `ADMIN_SAAS` y `API_EXTERNA` acreditan; `WEB`, `WEB_SAAS` y `CONSOLA` reciben 403 | `gen-gateway-rutas.py` `TAG_RULES` `("core-puntos","accruals")`; `gateway-autorizacion.html` «Matriz de autorización» | CA-16, CA-17 |
| R9 | **Errores RFC 9457.** `application/problem+json` con `type`, `title`, `status`, `detail`, `instance` y `correlationId`; sin trazas ni detalles internos | T-02; `API-STYLE-GUIDE.md` «Errores»; `convenciones.html` | Todos los de error |
| R10 | **Evento.** Cada movimiento creado se publica una vez como `points.accrued.v1`; la repetición idempotente y los errores no publican | `createAccrual` · `description` («Al confirmar, publica…») | CA-19 |
| R11 | **Nada a medias.** Un error interno responde 500: sin movimiento, sin cambio de saldo, sin evento y sin gastar la clave | `components.responses.InternalError`; ADR-003 | CA-18 |
| R12 | **Concurrencia.** Dos acreditaciones simultáneas del mismo participante cuentan las dos, sin perder ninguna; la misma clave a la vez crea un solo movimiento | ADR-003; T-03 | CA-20 |
| R13 | **Reloj.** «Ahora» sale del `Clock` inyectado: `createdAt` y la caducidad del `X-UIRequest` | `cores/CLAUDE.md` «Reglas» | CA-01, CA-15 |
| R14 | **Contrato.** Toda respuesta, de éxito o de error, cumple el schema del contrato (contract test) | T-06; `docs/contract-testing.md` «Red 2» | Todos |

---

## 2. Diseño

Sigue `cores/CLAUDE.md`: proyecto Maven `cores/core-puntos/`, paquete `com.promotick.plataforma.puntos`, capas `api` →
`aplicacion` → `dominio` y `persistencia`, interfaz generada desde el contrato. No se propone ninguna capa nueva.

### 2.1 API

`POST /api/v1/points/accruals` (`servers[0].url` + `/points/accruals`). Orden de las comprobaciones (D-05):

1. `Authorization` y `X-UIRequest` → 401 (R7).
2. Canal del `X-UIRequest` → 403 (R8).
3. Cabeceras y cuerpo contra el contrato → 400 (R4).
4. `Idempotency-Key` ya usada en el programa → 200 (mismo cuerpo) o 409 (otro cuerpo) (R5).
5. Participante: no existe → 404; otro programa → 403; `DISABLED` → 422 (R6).
6. Movimiento, saldo, clave y evento, en una transacción → 201 (R1–R3, R10).

| Situación | Código | Cuerpo |
|---|---|---|
| Acreditación nueva | 201 | `Movement` (sin cabecera `Location`: C-02) |
| Repetición idempotente | 200 | El `Movement` original, byte a byte |
| Contrato no cumplido | 400 | Problem `about:blank` |
| Sin credenciales válidas | 401 | Problem `about:blank` |
| Otro tenant o canal no autorizado | 403 | Problem `about:blank` |
| Participante inexistente | 404 | Problem `https://apis.promotick.com/problems/participant-not-found` |
| Clave reutilizada con otro cuerpo | 409 | Problem `https://apis.promotick.com/problems/idempotency-key-reused` |
| Participante deshabilitado | 422 | Problem `https://apis.promotick.com/problems/participant-disabled` |
| Error interno | 500 | Problem `about:blank`, `detail` genérico |

**201 de CA-01:**

```json
{
  "id": "mov_k3v9q2x7m1cd",
  "participantId": "prt_p7n02",
  "type": "CARGA_MANUAL",
  "points": 1000,
  "balanceAfter": 2500,
  "reference": { "type": "INVOICE", "id": "fac-p7-0002" },
  "channel": "ADMIN",
  "createdAt": "2026-12-01T15:00:00Z"
}
```

El `id` es aleatorio (D-11): las pruebas comprueban su patrón, `^mov_[a-z0-9]{12}$`. `acceleratorId` y `createdBy`
no se envían (D-11). **409 de CA-08:**

```json
{
  "type": "https://apis.promotick.com/problems/idempotency-key-reused",
  "title": "Idempotency-Key reutilizada",
  "status": 409,
  "detail": "La Idempotency-Key ya se usó con otro cuerpo.",
  "instance": "/api/v1/points/accruals",
  "correlationId": "c0rr-p7-0008"
}
```

### 2.2 Capas

| Capa | Qué se crea |
|---|---|
| `api` | `AcreditacionController` implementa la interfaz generada del tag `accruals` (sólo `createAccrual`; D-16) y elige 201 o 200. `InterceptorUiRequest` (`HandlerInterceptor`, D-14) valida `Authorization`, `X-UIRequest` y canal antes de leer cabeceras y cuerpo, y deja un `ContextoUiRequest(tenantId, programId, channel)` en la petición; lanza `UiRequestNoValidoException` o `CanalNoAutorizadoException`. `ErroresApi` (`@RestControllerAdvice` sobre `ResponseEntityExceptionHandler`) traduce todas las excepciones a `ProblemDetail` con `correlationId`. |
| `aplicacion` | `AcreditarPuntosService` (`@Service`, `@Transactional`): `acreditar(ContextoUiRequest, Acreditacion, UUID clave)` → `ResultadoAcreditacion(MovimientoAcreditado, boolean repetido)`. Puertos: `ConsultaParticipantes`, `EventosPuntos`, `ClavesGateway`. Excepciones: `ParticipanteNoEncontradoException`, `ParticipanteDeOtroProgramaException`, `ParticipanteDeshabilitadoException`, `ClaveReutilizadaException`. `HuellaCuerpo` (SHA-256 de la forma canónica, D-06). |
| `dominio` | `TipoMovimiento` y `EstadoParticipante` (enum); `ReglaAcreditacion.admite(EstadoParticipante)` (D-10); `Saldo` (record, suma en `long` y comprueba el rango del contrato, P-10). Java puro. |
| `persistencia` | `MovimientoPuntos`, `CuentaPuntos`, `ClaveIdempotencia` (entidades sin setters, `@Table`/`@Column` en snake_case, enums `EnumType.STRING`) y sus `JpaRepository`. `CuentaPuntosRepository.bloquear(programId, participantId)` con `@Lock(PESSIMISTIC_WRITE)`. |
| Configuración | `PromotickProperties` (`promotick.*`): `zona-horaria` (`America/Lima`), `uirequest.audiencia` (`core-puntos`), `uirequest.emisor` (`https://gateway.promotick.internal`). `Clock` como bean. |

### 2.3 Modelo: libro de movimientos y cuenta

- **`movimiento_puntos`** (inmutable, D-07): `id` (`mov_…`), `program_id`, `participant_id`, `tipo`, `puntos`,
  `saldo_despues`, `referencia_tipo`, `referencia_id`, `fecha_contable` (la `effectiveDate`, nula si no vino, D-12),
  `canal`, `creado_en` (instante). Nunca se actualiza ni se borra (`reverseMovement`: «El ledger es inmutable»).
- **`cuenta_puntos`**: clave (`program_id`, `participant_id`), `disponible` (`bigint`), `creada_en`. Es la fila que
  se bloquea para serializar las acreditaciones del mismo participante.
- **`balanceAfter`**: dentro de la transacción, `bloquear` la cuenta (crearla si no existe, R3), `disponible + points`,
  guardar el movimiento con `saldo_despues` y actualizar la cuenta. Invariante, comprobada en pruebas:
  `cuenta.disponible = Σ movimiento.puntos` del participante en el programa (S-02).
- El `balanceAfter` de una repetición es el `saldo_despues` guardado, no el disponible actual (CA-07).

### 2.4 Idempotencia

- **`clave_idempotencia`**: clave (`program_id`, `operacion`, `clave`), `huella_cuerpo`, `movimiento_id`, `creada_en`.
  `operacion` = `createAccrual`. Se inserta en la misma transacción que el movimiento.
- **Huella:** SHA-256 de la forma canónica del cuerpo ya deserializado (`participantId`, `points`, `origin`,
  `reference.type`, `reference.id`, `effectiveDate`, en ese orden; ausente = nulo). Ni el orden de los campos ni los
  espacios ni un campo no declarado cambian la huella.
- **Sólo se guarda tras un 201.** Un 4xx o un 500 no gasta la clave (CA-18, §5 del alcance).
- **Concurrencia con la misma clave:** si la inserción choca con la clave única, se deshace la transacción, se relee
  la clave y se responde 200 (misma huella) o 409 (otra).
- Sin caducidad en el piloto (P-06).

### 2.5 Puertos de salida

| Puerto (`aplicacion`) | Qué devuelve | En esta historia | Real |
|---|---|---|---|
| `ConsultaParticipantes.buscar(participantId)` | `Optional<ParticipanteRef(participantId, programId, EstadoParticipante)>` | `ParticipantesSinteticos` (`src/test`): los de `qa/casos/datos-sinteticos.md` y los de `qa/casos/PLAT-7-acreditar-puntos.md` | Sin decidir (N-01, P-07) |
| `EventosPuntos.acreditado(MovimientoAcreditado)` | — | `EventosEnMemoria` (`src/test`): guarda lo publicado para comprobarlo | Kafka, con formato y garantía sin decidir (N-02, P-08) |
| `ClavesGateway.clavePublica()` | La llave pública ES256 | `ClavesDePrueba` (`src/test`): par generado al arrancar las pruebas | JWKS interno del Gateway, sin URL publicada (N-05) |

El evento se entrega al puerto después del commit (`@TransactionalEventListener(phase = AFTER_COMMIT)`), con el
record propio `MovimientoAcreditado`: no se inventa el formato del mensaje (D-09).

---

## 3. Decisiones

| D | Decisión | Motivo | Estado |
|---|---|---|---|
| D-01 | `type` de los errores: 404 `participant-not-found` y 422 `participant-disabled` (ya usados en core-puntos y api-gateway); 409 `idempotency-key-reused` (nuevo); 400, 401, 403 y 500 `about:blank`. Todos bajo `https://apis.promotick.com/problems/`, `title` en español, `instance` = la ruta | El contrato no da `type` para estas respuestas; RFC 9457 usa `about:blank` cuando el código basta (`convenciones.html`) | Propuesta (P-03), a acordar con PLAT-2 y PLAT-15 |
| D-02 | Un `origin` fuera del enum es 400; `invalid-origin` (422) queda para un origen del enum que no valga en su contexto, que hoy no existe | El enum es parte del schema y el 400 es la «validación sintáctica» | Propuesta (P-01) |
| D-03 | Sin `Authorization`, o con un `X-UIRequest` ausente, mal firmado, caducado (`exp` ≤ «ahora», sin tolerancia), con otro `aud` o con `jti` repetido: 401 | `Unauthorized`: «Token ausente o inválido»; el `X-UIRequest` es un JWT | Propuesta (P-04), a acordar con PLAT-2 y PLAT-15 |
| D-04 | El Core vuelve a comprobar el canal: 403 a `WEB`, `WEB_SAAS` y `CONSOLA` | «Ninguna capa asume que la anterior funcionó» (`uirequest.html`, `gateway-autorizacion.html`) | Propuesta (P-05) |
| D-05 | Orden de las comprobaciones de §2.1. La idempotencia va antes que el participante: una repetición devuelve el original aunque el participante ya esté deshabilitado | «Devuelve el resultado original» (`API-STYLE-GUIDE.md`) | Propuesta |
| D-06 | Clave por (`programId`, operación, clave); huella SHA-256 canónica; sólo un 201 la gasta; sin caducidad en el piloto | Una clave global devolvería a un tenant el movimiento de otro (CA-10, T-05) | Propuesta (P-06) |
| D-07 | Libro inmutable + `cuenta_puntos` con bloqueo pesimista; `saldo_despues` guardado en cada movimiento; `balanceAfter` siempre presente | ADR-003; `reverseMovement`; Bim necesita el saldo en la respuesta | Propuesta |
| D-08 | El estado del participante sale del puerto `ConsultaParticipantes`; en esta historia, un doble sobre los participantes sintéticos. No se crea contrato ni cliente HTTP | Participantes es el dueño del estado (`core-puntos` · `info.description`) y no hay vía decidida (N-01) | Propuesta (P-07) |
| D-09 | `points.accrued.v1` sale por el puerto `EventosPuntos` después del commit; doble en memoria en las pruebas; sin Kafka en esta historia | El contrato obliga a publicar, pero no fija formato ni hay ADR del productor (N-02) | Propuesta (P-08) |
| D-10 | Acreditan `ACTIVE`, `BLOCKED` y `PENDING_ACTIVATION`; sólo `DISABLED` da 422 | Lectura literal del 422 de `createAccrual`. En Bim, el participante nuevo recibe sus puntos («Reglas del negocio › Puntos y niveles») | **Pendiente con negocio** (P-02) |
| D-11 | Sin cabecera `Location`; sin `createdBy` (P-11); `acceleratorId` no se envía (S-03). Ids `mov_` + 12 caracteres `[a-z0-9]` aleatorios | El 201 de `createAccrual` no declara `Location` ni hay `GET` de un movimiento (C-02); los dos campos son opcionales | Propuesta |
| D-12 | `effectiveDate` se guarda tal cual, nula si no viene; no se valida si es futura o pasada | El contrato sólo dice que «afecta el cálculo de vencimiento» (PLAT-11) | Propuesta (P-09) |
| D-13 | H2 en memoria, esquema desde las entidades (`create-drop`); los datos de cada prueba con `@Sql` desde `src/test/resources/datos/`; ningún dato en `src/main` | `cores/CLAUDE.md` («H2 en memoria… propuesta»); el código de producción no lleva datos | Propuesta |
| D-14 | Seguridad de entrada con un `HandlerInterceptor` propio y `nimbus-jose-jwt`, sin Spring Security. No un filtro: los `@RestControllerAdvice` no ven las excepciones de un filtro, y el interceptor corre antes de leer cabeceras y cuerpo (así el 401 gana al 400) | Sólo hace falta verificar un JWT ES256 y un canal; la validación del Bearer está pendiente (ADR-013) | Propuesta |
| D-15 | Los dobles viven en `src/test`. Fuera de las pruebas el Core no arranca hasta que existan los adaptadores reales | No inventar adaptadores (D-08, D-09) | Propuesta |
| D-16 | La interfaz generada del tag `accruals` también trae `createBulkAccrual` y `getBulkAccrualStatus`; se quedan con la implementación por defecto del generador (501) hasta PLAT-8 | No se crea ningún endpoint fuera del contrato (`cores/CLAUDE.md`), pero el tag agrupa las tres | Propuesta |

---

## 4. Áreas de preocupación

### 4.1 Lo que no se puede cumplir hoy

- **N-01 · Estado del participante en producción.** El `aud` del `X-UIRequest` es «el Core destino… restringido por
  salto» (`UIRequestClaims`), así que core-puntos no puede reenviarlo a participantes-membresias; y no hay evento de
  cambio de estado (sólo `participant.registered.v1`). Mientras P-07 siga abierta, R6 sólo se cumple con el doble.
- **N-02 · Publicar en Kafka.** No hay schema de `points.accrued.v1` ni ADR del productor; ADR-010 trata los
  consumidores. R10 sólo se cumple contra el doble.
- **N-03 · Validar el Bearer.** Depende de ADR-013 (pendiente) y del «JWT interno» de `internalAuth`. Sólo se exige
  que esté (S-05).
- **N-04 · Anti-replay con varias réplicas.** Los `jti` vistos se guardan en memoria 60 s: con dos instancias, un
  `jti` repetido puede entrar por la otra. Hace falta un almacén compartido.
- **N-05 · Llave del Gateway.** No hay URL del JWKS interno. Las pruebas generan su par de llaves (`cores/CLAUDE.md`).

### 4.2 Supuestos sin verificar

| S | Supuesto | Situación |
|---|---|---|
| S-01…S-05 | Los del alcance (§3) | Pendientes |
| S-06 | Jackson 3 (Spring Boot 4) no convierte `1.5` ni `"1000"` en entero por defecto | Sin comprobar: si lo hace, CA-03 falla; se desactiva en la configuración y lo fija su prueba |
| S-07 | El generador `spring` de `openapi-generator` funciona con Spring Boot 4.1 y Jackson 3, y la ruta final queda en `/api/v1/points/accruals` | Sin comprobar (sin red). Si la ruta no lleva `/api/v1`, `server.servlet.context-path=/api/v1` |
| S-08 | `swagger-request-validator` valida con MockMvc de Spring 7 | Sin comprobar; alternativa: validar la respuesta capturada con `OpenApiInteractionValidator` |
| S-09 | `PESSIMISTIC_WRITE` en H2 serializa como en PostgreSQL | Sin comprobar; la prueba de CA-20 lo fija |
| S-10 | `points` cabe en `int` (el generador mapea `integer` sin `format` a `Integer`); un `balanceAfter` mayor que 2.147.483.647 no se puede representar | Sin decidir (P-10) |

### 4.3 Conflictos

| C | Conflicto | Plataforma (manda) | Otra fuente |
|---|---|---|---|
| C-01 | Origen inválido | `AccrualRequest.origin` es un enum (400 si no cumple) | La descripción del 422 dice «origen inválido»; igual en `createRedemption` (D-02, P-01) |
| C-02 | `Location` en el 201 | El 201 de `createAccrual` no la declara y no hay `GET` de un movimiento | `convenciones.html`: «201 Recurso creado (con header Location)»; `createRedemption` sí la declara (D-11) |
| C-03 | Repetición | `Idempotency-Key` UUID; otro cuerpo → 409 | Bim: un `transactionId` repetido es REPETIDO aunque cambien los datos (C-E02, P-12) |
| C-04 | Participante inexistente | 404: core-puntos «NO registra participantes» | Bim lo registra al llegar su evento (C-E02, PLAT-5) |
| C-05 | Vencimiento | Sólo `effectiveDate`; política por programa | Bim: `expirationDate` por evento (C-E05, P-E07, PLAT-11) |
| C-06 | Puntos | Los envía el llamador | Bim: los fija el código de evento (P-E12) |
| C-07 | Respuesta | Un `Movement` con `balanceAfter`, sin nivel | Bim: por evento, `status`, `pointsAwarded`, `currentBalance` y `currentLevel`, hasta 10 000 (C-E08, PLAT-8, PLAT-12) |
| C-08 | Actor | Acreditan `ADMIN`, `ADMIN_SAAS` y `API_EXTERNA` (matriz del Gateway) | La épica dice «aplicación cliente», que define como el backend de su web o app (canal `WEB`), que no puede acreditar |
| C-09 | Tipo del movimiento | Lo externo llega como `CARGA_MANUAL` (`ExternalAccrualRequest` no tiene `origin`) | Un evento del datalake no es una «carga manual» (vocabulario, C-E16) |
| C-10 | Saldo en la respuesta | `balanceAfter` no es obligatorio en `Movement` | Bim lo necesita: D-07 lo devuelve siempre |
| C-11 | Stack | Spring Boot 4.1 (decisión del 17/11/2026) | `core-puntos` · `info.description` y `contract-testing.md` dicen Quarkus (C-E01, P-E01) |
| C-12 | Base de datos | H2 con esquema propio (D-13) | ADR-002: PostgreSQL compartido sobre las tablas del monolito |
| C-13 | Errores entre historias de arranque | D-01: `participant-not-found`, `participant-disabled`, `idempotency-key-reused` y `about:blank`; idempotencia antes del participante (D-05); `HandlerInterceptor` (D-14) | `docs/specs/programa-por-dominio/spec.md` D-04: `invalid-request`, `unauthorized`, `forbidden`, `internal-error`. `docs/specs/stock-frecuencia/spec.md` D-04, D-05: `about:blank` también para 404 y 409, 403 y 404 antes de la idempotencia, y un `OncePerRequestFilter`. Hay que decidirlo una vez (P-03) |
| C-14 | Disponible | S-02: suma de los movimientos, sin `pending` | `docs/alcance/PLAT-9-saldo.md` S-01: `accrued` − `redeemed` − `expired` − `pending`. Coinciden mientras ninguna acreditación quede «pendiente»; hay que acordar una sola definición |

### 4.4 Calidad del alcance

- Siete CA dependen de una pregunta (`@duda` en el `.feature`): CA-04 (P-01), CA-08 sólo el `type` (P-03), CA-10
  (P-06), CA-12 (P-02), CA-15 (P-04), CA-17 (P-05) y CA-19 sólo el formato (P-08).
- `effectiveDate` y el máximo de puntos no tienen CA: el contrato no dice nada (P-09, P-10).
- El «por qué ahora» se apoya en las dependencias de la épica; falta la definición de hecho del alcance (P-E09).

---

## 5. Pendiente para aprobar

| # | Qué | Quién |
|---|---|---|
| 1 | D-01 (`type`), D-03 (401) y el orden de comprobaciones, comunes a las tres historias de arranque, que hoy los deciden distinto (C-13) | Arquitectura, con las células 1 y 3 |
| 2 | Una sola definición del disponible para PLAT-7 y PLAT-9 (S-02, C-14) | Arquitectura |
| 3 | P-01 (400 o 422), P-04, P-05 (canal en el Core) y P-06 (alcance de la clave) | Arquitectura |
| 4 | P-02: qué estados acreditan (D-10) | Negocio |
| 5 | P-07 y P-08: participantes y evento en producción (N-01, N-02) | Arquitectura |
| 6 | P-09, P-10: `effectiveDate` y máximo de puntos | Negocio |
| 7 | P-11, P-12, P-13 | Arquitectura; jefe de proyecto (P-13) |
| 8 | Decisiones D-05…D-09 y D-11…D-16 | Arquitectura |
| 9 | La definición de hecho del alcance (P-E09) y si basta `./mvnw test` (P-E13) | Jefe de proyecto |
