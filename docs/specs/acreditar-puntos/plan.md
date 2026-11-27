# Plan · PLAT-7 · Acreditar puntos por un hecho de negocio

**Estado:** borrador, pendiente de revisión. La IA lo propone y una persona lo revisa y aprueba (`../../../../claude-promotick/base/CLAUDE.md`).
Sin plan aprobado no se crea el Core (`cores/CLAUDE.md`).
**Parte de:** `docs/specs/acreditar-puntos/spec.md` (R1–R14, D-01–D-16, N-01–N-05, S-01–S-10, C-01–C-14) y de los
CA-01…CA-20 de `docs/alcance/PLAT-7-acreditar-puntos.md`.
**Rama:** `feat/plataforma-core`. Un commit por fase, para poder revertir cada una por separado (§6).
**Rutas:** `CP` = `cores/core-puntos/`; `…/puntos/` = `CP/src/main/java/com/promotick/plataforma/puntos/`;
`…/test/puntos/` = `CP/src/test/java/com/promotick/plataforma/puntos/`.

> Este plan **no** cierra lo pendiente de la spec (§5 de `spec.md`). Cada fase dice qué la bloquea. Una fase
> bloqueada no se empieza y su respuesta no se inventa. Cada fase escribe primero sus pruebas (en rojo) y después el
> código que las pone en verde.

---

## 0. Resumen

| Fase | Qué | Bloqueada por | Toca código de producción |
|---|---|---|---|
| F0 | Decisiones previas (sin código) | — | No |
| F1 | Esqueleto de `CP`: Maven, interfaz generada, contexto de pruebas | F0: P-A | Sí, sólo el esqueleto |
| F2 | Dominio y libro de movimientos: cuenta, saldo, inmutabilidad | F1 | Sí |
| F3 | Caso de uso «acreditar» con sus puertos y dobles | F2, F0: P-B | Sí |
| F4 | API: controlador, `X-UIRequest`, canal, errores y contract test | F3, F0: P-C, P-D | Sí |
| F5 | Idempotencia | F4, F0: P-E | Sí |
| F6 | Fallo interno, concurrencia y evento | F5 | Sí |
| F7 | Trazabilidad y comprobación de «hecho» | F6 | No |

Orden: F0 → F1 → … → F7. F1 puede empezar con F0 abierta salvo P-A.

### Comandos (desde `cores/core-puntos/`)

| Qué | Comando |
|---|---|
| Todo el Core, una sola pasada | `./mvnw test` |
| Una clase | `./mvnw test -Dtest=<Clase>` |
| Sólo PLAT-7 | `./mvnw test -Dgroups=PLAT-7` |
| Ver la interfaz generada | `./mvnw generate-sources` y mirar `target/generated-sources/openapi/` |

«Hecho» (`CLAUDE.md`): la definición de hecho del alcance, que no está en el repositorio (P-E09), y las pruebas en
verde. En esta rama no hay frontend ni e2e: si basta `./mvnw test` es P-E13.

---

## 1. Fases

### F0 · Decisiones previas (sin código)

Entre paréntesis, la referencia de la spec o del alcance.

| P | Pregunta | Desbloquea | Propuesta (a validar) |
|---|---|---|---|
| P-A | Versiones del plugin `openapi-generator-maven-plugin`, de `swagger-request-validator` y de `nimbus-jose-jwt`; y cómo se descargan sin red (S-07, S-08) | F1 | Las que estén en la caché de Maven de la máquina; si no hay, pedir red. Todas **a confirmar** |
| P-B | Qué estados acreditan (P-02, D-10) | F3 (CA-12) | `ACTIVE`, `BLOCKED` y `PENDING_ACTIVATION` |
| P-C | `type` de los errores (P-03, D-01) y 401 para el `X-UIRequest` no válido (P-04, D-03), acordados con PLAT-2 y PLAT-15 | F4 | D-01 y D-03 |
| P-D | Canal en el Core (P-05, D-04); `origin` fuera del enum (P-01, D-02) | F4 (CA-17, CA-04) | 403; 400 |
| P-E | Alcance y caducidad de la clave (P-06, D-06) | F5 (CA-10) | Por programa y operación; sin caducidad |

Si F4 o F5 empiezan con una P abierta, sus pruebas `@duda` se escriben con la propuesta y se dejan marcadas en
`qa/casos/PLAT-7-acreditar-puntos.md`; no se dan por cerradas.

**Hecho cuando:** cada P tiene respuesta escrita (en `spec.md` §3 o en el ticket) y quién la dio.

---

### F1 · Esqueleto de `cores/core-puntos/`

**Ficheros**
- `CP/mvnw`, `CP/mvnw.cmd`, `CP/.mvn/wrapper/maven-wrapper.properties`: copiados del backend retirado
  (`git show d79c2cf:backend/mvnw`, etc.), sin cambios.
- `CP/.gitignore`: `target/`.
- `CP/pom.xml`:
  - padre `spring-boot-starter-parent` **4.1.2**, `java.version` **25**, `groupId` `com.promotick.plataforma`,
    `artifactId` `core-puntos`;
  - los starters del backend de niveles (`git show d79c2cf:backend/pom.xml`: web, data-jpa, validation, h2 y test),
    con sus nombres en Spring Boot 4.1 **a confirmar**;
  - `com.nimbusds:nimbus-jose-jwt` (versión **a confirmar**; la de Spring Boot si la gestiona);
  - test: `com.atlassian.oai:swagger-request-validator-mockmvc` (versión **a confirmar**);
  - lo que pida el código generado (`swagger-annotations` de Jakarta, `jakarta.validation`): **a confirmar** al
    generar;
  - `org.openapitools:openapi-generator-maven-plugin` (versión **a confirmar**): `inputSpec`
    `${project.basedir}/../../apis/core-puntos/v0.1.0/openapi.yaml`, `generatorName` `spring`,
    `interfaceOnly` `true`, `useTags` `true`, `useBeanValidation` `true`, `openApiNullable` `false`, `useJakartaEe`
    `true`, la opción de Spring Boot 3/4 que tenga la versión (**a confirmar**), `apiPackage`
    `com.promotick.plataforma.puntos.api.generado`, `modelPackage` `com.promotick.plataforma.puntos.api.generado.modelo`.
- `…/puntos/CorePuntosApplication.java`.
- `…/puntos/PromotickProperties.java` (`@ConfigurationProperties("promotick")`) y `CP/src/main/resources/application.properties`:
  `spring.jpa.open-in-view=false`, `promotick.zona-horaria=America/Lima`, `promotick.uirequest.audiencia=core-puntos`,
  `promotick.uirequest.emisor=https://gateway.promotick.internal`.
- `CP/src/test/resources/application.properties`: H2 en memoria, `create-drop` (D-13).
- `…/test/puntos/soporte/`: `RelojDePrueba` (`Clock` fijo en `2026-12-01T15:00:00Z`) y `ContratoCorePuntos` (el
  validador sobre `../../apis/core-puntos/v0.1.0/openapi.yaml`). Los dobles de los puertos llegan con sus
  puertos: F3 (`ParticipantesSinteticos`, `EventosEnMemoria`) y F4 (`ClavesDePrueba`, `UiRequestDePrueba`).

**Primero (rojo):** `…/test/puntos/ArranqueTest` (`@SpringBootTest`, `@Tag("PLAT-7")`): «el contexto arranca con
el reloj de prueba» y «la interfaz generada `AccrualsApi` declara `createAccrual`». No cuelga de ningún CA: es la
red del esqueleto.

**Comprobar al generar** (S-07): que la ruta final sea `/api/v1/points/accruals`; si no, añadir
`server.servlet.context-path=/api/v1`.

**Hecho cuando:** `./mvnw test` en verde desde `CP`.

---

### F2 · Dominio y libro de movimientos

**Primero (rojo)**
- `…/test/puntos/dominio/SaldoTest` (unitario): «CA-01 · 1.500 más 1.000 deja 2.500», «CA-02 · sin cuenta, 1 punto
  deja 1», «CA-03 · 0 puntos no es una acreditación».
- `…/test/puntos/dominio/ReglaAcreditacionTest`: «CA-11 · `DISABLED` no acredita», «CA-12 · `BLOCKED` y
  `PENDING_ACTIVATION` acreditan» (`@duda` hasta P-B).
- `…/test/puntos/persistencia/LibroMovimientosTest` (`@DataJpaTest`, datos de `datos/PLAT-7.sql`):
  «CA-01 · la cuenta de `prt_p7n02` suma lo mismo que sus movimientos», «CA-02 · la cuenta se crea con la primera
  acreditación», «CA-07 · cada movimiento guarda su saldo resultante y no se modifica» (la entidad no tiene setters
  y el repositorio no expone `delete`).

**Después (verde)**
- `…/puntos/dominio/TipoMovimiento.java`, `EstadoParticipante.java`, `ReglaAcreditacion.java`, `Saldo.java`.
- `…/puntos/persistencia/MovimientoPuntos.java`, `CuentaPuntos.java`, `ClaveIdempotencia.java` y sus repositorios;
  `CuentaPuntosRepository.bloquear(...)` con `@Lock(PESSIMISTIC_WRITE)`.
- `CP/src/test/resources/datos/PLAT-7.sql`: las cuentas y movimientos de `qa/casos/PLAT-7-acreditar-puntos.md`.

**Hecho cuando:** `./mvnw test -Dtest='SaldoTest,ReglaAcreditacionTest,LibroMovimientosTest'` y `./mvnw test` en verde.

---

### F3 · Caso de uso «acreditar» y puertos

**Primero (rojo)** · `…/test/puntos/aplicacion/AcreditarPuntosServiceTest` (`@SpringBootTest` sin web, dobles de
F1, `@Tag("PLAT-7")`):

| Test (`@DisplayName`) | CA |
|---|---|
| «CA-01 · acredita 1.000 puntos y devuelve `balanceAfter` 2.500» | CA-01 |
| «CA-02 · la primera acreditación de 1 punto crea la cuenta» | CA-02 |
| «CA-11 · un participante deshabilitado no acredita» | CA-11 |
| «CA-12 · `BLOCKED` y `PENDING_ACTIVATION` acreditan» (`@duda` P-B) | CA-12 |
| «CA-13 · un participante de otro programa da otro programa, sin movimiento» | CA-13 |
| «CA-14 · un participante inexistente no crea cuenta» | CA-14 |
| «CA-19 · la acreditación entrega un evento al puerto; un error, ninguno» | CA-19 |

**Después (verde)**
- `…/puntos/aplicacion/`: `AcreditarPuntosService`, `Acreditacion`, `MovimientoAcreditado`,
  `ResultadoAcreditacion`, `ContextoUiRequest`; puertos `ConsultaParticipantes`, `EventosPuntos`, `ClavesGateway`;
  las excepciones de `spec.md` §2.2.
- La entrega del evento después del commit (`@TransactionalEventListener(phase = AFTER_COMMIT)`, D-09).
- `…/test/puntos/soporte/ParticipantesSinteticos.java` (los participantes de `datos-sinteticos.md` y de los casos de
  PLAT-7, con su estado cambiable dentro de una prueba) y `EventosEnMemoria.java`.

**Hecho cuando:** `./mvnw test -Dtest=AcreditarPuntosServiceTest` y `./mvnw test` en verde.

---

### F4 · API, `X-UIRequest`, canal, errores y contract test

Todas las pruebas de la API usan MockMvc, firman su `X-UIRequest` con `UiRequestDePrueba` y validan cada respuesta
contra el contrato con `ContratoCorePuntos` (T-06, R14).

**Primero (rojo)**

| Clase (`@Tag("PLAT-7")`) | Tests (`@DisplayName`) | CA |
|---|---|---|
| `AcreditacionApiTest` | «CA-01 · 201 con el movimiento y `balanceAfter` 2.500» · «CA-02 · 1 punto es la frontera: 201» · «CA-03 · 0, −1, 1.5 y "1000" dan 400 sin movimiento» · «CA-04 · un `origin` fuera del enum da 400» (`@duda`) · «CA-05 · campos obligatorios, `FLIGHT` y fechas mal formadas dan 400» · «CA-09 · sin clave, clave no UUID o sin `X-Correlation-Id` dan 400» | CA-01…CA-05, CA-09 |
| `ParticipanteApiTest` | «CA-11 · deshabilitado: 422 `participant-disabled`» · «CA-12 · `BLOCKED` y `PENDING_ACTIVATION`: 201» (`@duda`) · «CA-13 · de otro tenant: 403» · «CA-14 · inexistente: 404 `participant-not-found`» | CA-11…CA-14 |
| `UiRequestApiTest` | «CA-15 · sin `X-UIRequest`, otra llave, otro `aud`, caducado, `jti` repetido o sin `Authorization`: 401» · «CA-15 · `exp` un segundo después de ahora: 201» | CA-15 |
| `CanalApiTest` | «CA-16 · `ADMIN`, `ADMIN_SAAS` y `API_EXTERNA` acreditan y el movimiento lleva su canal» · «CA-17 · `WEB`, `WEB_SAAS` y `CONSOLA`: 403» (`@duda`) | CA-16, CA-17 |

Cada test de error comprueba además: `Content-Type` `application/problem+json`, `correlationId` igual al
`X-Correlation-Id` enviado (salvo CA-09 sin él), y que el disponible no cambió.

**Después (verde)**
- `…/puntos/api/AcreditacionController.java`, `InterceptorUiRequest.java` (y su registro en un
  `WebMvcConfigurer`), `ValidadorUiRequest.java` (`nimbus-jose-jwt`; `jti` vistos en memoria 60 s, N-04),
  `ErroresApi.java`, `UiRequestNoValidoException.java`, `CanalNoAutorizadoException.java`.
- Configuración de Jackson si S-06 falla (que `1.5` y `"1000"` no pasen a entero).
- `…/test/puntos/soporte/ClavesDePrueba.java` (par ES256 generado al arrancar; ninguna llave en el repositorio) y
  `UiRequestDePrueba.java` (firma U-01…U-09; U-05 con un segundo par).

**Hecho cuando:** las cuatro clases y `./mvnw test` en verde, con el contract test pasando en todas las respuestas.

---

### F5 · Idempotencia

**Primero (rojo)** · `…/test/puntos/api/IdempotenciaApiTest` (`@Tag("PLAT-7")`):

| Test (`@DisplayName`) | CA |
|---|---|
| «CA-06 · misma clave y mismo cuerpo: 200 con el movimiento original y un solo movimiento» | CA-06 |
| «CA-06 · mismo cuerpo con otro orden de campos y espacios: 200» | CA-06 (D-06) |
| «CA-07 · la repetición devuelve el `balanceAfter` original, no el actual» | CA-07 |
| «CA-08 · misma clave y otro cuerpo: 409 `idempotency-key-reused`» (`type` `@duda` P-C) | CA-08 |
| «CA-10 · la misma clave en otro programa es otra clave» (`@duda` P-E) | CA-10 |
| «CA-11 · tras un 422, la misma clave acredita cuando el participante vuelve a ACTIVE» | CA-11 (D-06) |
| «CA-06 · la repetición devuelve el original aunque el participante ya esté deshabilitado» | CA-06 (D-05) |

**Después (verde)**
- `…/puntos/aplicacion/HuellaCuerpo.java`; búsqueda de la clave antes del participante (D-05); inserción de
  `ClaveIdempotencia` en la transacción del movimiento; el controlador responde 200 si `repetido`.

**Hecho cuando:** `./mvnw test -Dtest=IdempotenciaApiTest` y `./mvnw test` en verde.

---

### F6 · Fallo interno, concurrencia y evento

**Primero (rojo)**

| Clase (`@Tag("PLAT-7")`) | Tests (`@DisplayName`) | CA |
|---|---|---|
| `FalloInternoApiTest` (`MovimientoPuntosRepository` con `@MockitoBean` que lanza `DataAccessResourceFailureException` la primera vez) | «CA-18 · un fallo de la base de datos da 500 sin movimiento ni evento» · «CA-18 · tras el fallo, la misma clave acredita» | CA-18 |
| `AcreditacionConcurrenteTest` (`@SpringBootTest`, dos hilos y un `CountDownLatch`, contra el servicio) | «CA-20 · dos acreditaciones a la vez cuentan las dos» · «CA-20 · la misma clave a la vez deja un solo movimiento» | CA-20 |
| `EventoAcreditacionApiTest` | «CA-19 · un 201 publica un evento; la repetición y el 422, ninguno» (formato `@duda` P-08) | CA-19 |

**Después (verde)**
- Releer la clave cuando choca la clave única (spec §2.4); crear la cuenta «si no existe» de forma segura ante dos
  primeras acreditaciones a la vez; el 500 sin detalle interno en `ErroresApi`.

**Hecho cuando:** las tres clases y `./mvnw test` en verde, tres pasadas seguidas (la de concurrencia no puede ser
intermitente).

---

### F7 · Trazabilidad y «hecho»

**Ficheros**
- `qa/casos/PLAT-7-acreditar-puntos.md`: la columna «Tests» de cada CA pasa de «pendiente» al test real.
- `docs/specs/acreditar-puntos/spec.md`: las D aprobadas pasan a «Firme», con quién y cuándo.

**Hecho cuando:** `./mvnw test` en verde desde `CP`, la skill `hecho` no encuentra ningún CA-01…CA-20 sin prueba, los
`@duda` que queden tienen su pregunta abierta en el alcance, y una persona revisa y aprueba (`../../../../claude-promotick/base/CLAUDE.md`).

---

## 2. Cobertura de CA

| CA | Dominio y persistencia (F2) | Servicio (F3) | API con contract test (F4–F6) |
|---|---|---|---|
| CA-01 | ✔ | ✔ | ✔ `AcreditacionApiTest` |
| CA-02 | ✔ | ✔ | ✔ `AcreditacionApiTest` |
| CA-03 | ✔ (`Saldo`) | — | ✔ `AcreditacionApiTest` |
| CA-04 | — | — | ✔ `AcreditacionApiTest` (`@duda`) |
| CA-05 | — | — | ✔ `AcreditacionApiTest` |
| CA-06 | — | — | ✔ `IdempotenciaApiTest` |
| CA-07 | ✔ (inmutable) | — | ✔ `IdempotenciaApiTest` |
| CA-08 | — | — | ✔ `IdempotenciaApiTest` |
| CA-09 | — | — | ✔ `AcreditacionApiTest` |
| CA-10 | — | — | ✔ `IdempotenciaApiTest` (`@duda`) |
| CA-11 | ✔ | ✔ | ✔ `ParticipanteApiTest`, `IdempotenciaApiTest` |
| CA-12 | ✔ | ✔ | ✔ `ParticipanteApiTest` (`@duda`) |
| CA-13 | — | ✔ | ✔ `ParticipanteApiTest` |
| CA-14 | — | ✔ | ✔ `ParticipanteApiTest` |
| CA-15 | — | — | ✔ `UiRequestApiTest` |
| CA-16 | — | — | ✔ `CanalApiTest` |
| CA-17 | — | — | ✔ `CanalApiTest` (`@duda`) |
| CA-18 | — | — | ✔ `FalloInternoApiTest` |
| CA-19 | — | ✔ | ✔ `EventoAcreditacionApiTest` (formato `@duda`) |
| CA-20 | — | ✔ `AcreditacionConcurrenteTest` | — (MockMvc no aporta nada aquí) |

---

## 3. Qué no se toca

| Qué | Por qué |
|---|---|
| `apis/`, `adrs/` | El contrato sólo cambia por PR con su checklist (`contract-testing.md` «Regla de oro»). Si un contract test falla, se corrige el código |
| `Jenkinsfile`, `ci/`, `build.py`, `src/` | Zonas prohibidas: un push a `main` despliega en DEV002 (`CLAUDE.md`) |
| `base/` | Sólo por pull request (`../../../../claude-promotick/base/CLAUDE.md`) |
| `docs/alcance/PLAT-1-epica.md`, `qa/casos/datos-sinteticos.md`, `cores/CLAUDE.md` | Compartidos por las tres células: un cambio se propone, no se hace desde esta historia |
| `cores/core-programa/`, `cores/core-catalogo/` | Los construyen las células 1 y 3 |
| Generados: `CP/target/` (también `target/generated-sources/openapi/`) | `.gitignore`; la interfaz se regenera en cada build |

---

## 4. Riesgos

| Riesgo | Fase | Mitigación |
|---|---|---|
| Sin red no se descargan Spring Boot 4.1.2 ni los plugins | F1 | Mirar antes la caché de Maven (`~/.m2`); si falta algo, pedir red (§5) |
| El generador no soporta Spring Boot 4 o Jackson 3, o pone otra ruta base (S-07) | F1 | Comprobarlo en F1, antes de escribir código; si no, fijar otra versión del plugin |
| `swagger-request-validator` no funciona con MockMvc de Spring 7 (S-08) | F4 | Validar la respuesta capturada con `OpenApiInteractionValidator` |
| Jackson convierte `1.5` o `"1000"` en entero (S-06) | F4 | Desactivarlo en la configuración; lo fija CA-03 |
| Prueba de concurrencia intermitente, o H2 bloquea distinto que PostgreSQL (S-09) | F6 | `CountDownLatch` y tres pasadas seguidas; anotar que en PostgreSQL hay que repetirla (ADR-002) |
| Las tres células deciden distinto el `type` y el 401 | F4 | P-C antes de F4, decidido una vez para las tres |
| Las preguntas `@duda` se cierran con otra respuesta | F3–F6 | Las pruebas `@duda` se cambian juntas cuando llega la respuesta; el alcance manda |
| `balanceAfter` mayor que 2.147.483.647 (S-10) | F2 | `Saldo` suma en `long` y falla de forma explícita; el límite lo decide P-10 |

---

## 5. Lo que este plan necesita de fuera

- Las respuestas de F0, y de las preguntas del alcance que no bloquean fases (P-07…P-13).
- Red o una caché de Maven con Spring Boot 4.1.2, `openapi-generator-maven-plugin`, `swagger-request-validator` y
  `nimbus-jose-jwt`.
- Acordar con las células 1 y 3 D-01 y D-03 (P-C).
- La definición de hecho del alcance (P-E09) y si basta `./mvnw test` (P-E13).
- Hasta que se resuelvan P-07 y P-08, el Core sólo funciona en las pruebas (D-15): no recibe estados reales ni
  publica en Kafka.

---

## 6. Cómo revertir

- Cada fase es **un commit** en `feat/plataforma-core`. Para deshacer una: `git revert <sha>`. Para deshacer varias,
  en orden inverso (F7 → F1), porque cada una se apoya en la anterior.
- Todo es nuevo: `CP/` y los ficheros de PLAT-7 en `docs/` y `qa/casos/`. Revertir F1 quita el Core entero sin tocar
  nada de otra historia.
- No hay migraciones: H2 en memoria con `create-drop` se crea en cada prueba (D-13).
- No hay despliegue: sólo se despliega la web de `src/index.html` (`README.md`) y no se toca `Jenkinsfile`, `ci/`,
  `build.py` ni `src/`.
- Después de revertir, el «hecho cuando» de la fase anterior tiene que seguir en verde.
