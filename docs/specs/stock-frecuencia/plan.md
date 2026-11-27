# Plan · PLAT-15 · Controlar el stock y la frecuencia de canje de un beneficio

**Estado:** borrador, pendiente de revisión. La IA lo propone y una persona lo revisa y aprueba (`../../../../claude-promotick/base/CLAUDE.md`).
Sin plan aprobado no se crea el Core (`cores/CLAUDE.md`).
**Parte de:** `docs/specs/stock-frecuencia/spec.md` (R1–R14, D-01–D-11, N-01–N-05, S-01–S-13, C-01–C-07).
**Rama:** la de la célula 3 (hoy `feat/plataforma-core`). Un commit por fase, para poder revertir cada una (§6).
**Rutas:** `CC/` es `cores/core-catalogo/`; `…/catalogo/` es `CC/src/main/java/com/promotick/plataforma/catalogo/` y
`…/test/catalogo/` es `CC/src/test/java/com/promotick/plataforma/catalogo/`.

> Este plan no cierra lo pendiente de la especificación (§5 de `spec.md`). Una fase bloqueada no se empieza y no se
> inventa la respuesta: sus CA quedan con `@duda` y sin prueba.

---

## 0. Resumen

| Fase | Qué | Bloqueada por | Toca código |
|---|---|---|---|
| F0 | Decisiones previas (sin código) | — | No |
| F1 | Revisión de casos y datos en `qa/casos/` | F0 (QA) | No |
| F2 | Esqueleto de `CC/` y generación desde el contrato | F0: D-10, versiones | Sí |
| F3 | Dominio: stock, regla y ventana de frecuencia | F2; P-02, P-03 para sus CA | Sí, sólo `dominio` |
| F4 | `getAvailability`, seguridad, errores y contract test | F3; S-01, S-02 | Sí |
| F5 | `decrementStock` con bloqueo e idempotencia | F4; D-01, D-03 | Sí |
| F6 | **Concurrencia** (paso más arriesgado) | F5 | Sólo pruebas |
| F7 | `restoreStock` | F5; P-04, P-05 para sus CA | Sí |
| F8 | `updateStock` y llamadores no autorizados | F4; P-08, P-10 para CA-30 | Sí |
| F9 | Trazabilidad y comprobación de «hecho» | F4–F8 | No |

Orden: F0 → F1 → F2 → F3 → F4 → F5 → F6 → F7 → F8 → F9. F7 y F8 pueden ir en paralelo tras F5 y F4.

### Comandos

| Alcance | Comando (desde `cores/core-catalogo/`) |
|---|---|
| Todo el Core, una pasada | `./mvnw test` |
| Una clase | `./mvnw test -Dtest=<Clase>` |
| Sólo PLAT-15 | `./mvnw test -Dgroups=PLAT-15` |
| Ver lo generado | `./mvnw generate-sources` y mirar `target/generated-sources/openapi/` |

«Hecho» (`CLAUDE.md`): pruebas en verde y cada CA con su prueba. Esta rama no tiene frontend ni e2e (épica P-E13) y la
definición de hecho del alcance no está en el repositorio (épica P-E09).

---

## 1. Fases

### F0 · Decisiones previas (sin código)

| P | Pregunta (alcance §8 o spec) | Desbloquea | Propuesta (a validar) |
|---|---|---|---|
| P-02 | Período móvil o por días naturales; borde exacto | F3, CA-11 | Móvil (S-03); el canje de hace `periodDays` días exactos ya no cuenta |
| P-03 | Frecuencia por canjes o por unidades | F3, CA-13 | Por canjes: un `decrementStock` = 1 |
| P-07 | Qué `type` si fallan stock y frecuencia | F3, CA-14 | `out-of-stock` (orden de Bim) |
| P-06 | Producto `INACTIVE` | F4, F5, CA-04, CA-15 | Hace falta un PR al contrato si se rechaza (N-03); no se propone `type` |
| P-04, P-05 | Restore y frecuencia; restore repetido con otra clave | F7, CA-20, CA-21 | P-04: sí devuelve el cupo; P-05: 409 por duplicado |
| P-08, P-10 | Identidad del orquestador; matriz en el Core | F8, CA-30 | D-07 y D-08 |
| D-01…D-11 | Decisiones de diseño | F2–F8 | Las de `spec.md` §3 |
| Versiones | Plugin y librerías «a confirmar» (§F2) | F2 | Alguien con red las comprueba en Maven Central |

**Hecho cuando:** cada P tiene respuesta escrita (en el alcance §8 o en el ticket) con quién la dio.

### F1 · Revisión de casos y datos

Los ficheros ya están escritos: `qa/casos/PLAT-15-stock-frecuencia.md` y `.feature`. QA los revisa con la skill
`casos`; si P-02 elige días naturales, se rehacen los canjes de `prt_p15a01` a `prt_p15a03`.
**Hecho cuando:** QA aprueba los dos ficheros. Comando: ninguno.

### F2 · Esqueleto de `cores/core-catalogo/`

**Ficheros**
- `CC/mvnw`, `CC/mvnw.cmd`, `CC/.mvn/wrapper/maven-wrapper.properties`: copiados de `git show d79c2cf:backend/…` (el
  wrapper del backend de niveles); el primer `./mvnw` descarga Maven.
- `CC/.gitignore` con `target/`.
- `CC/pom.xml`: padre `spring-boot-starter-parent` **4.1.2**, `java.version` **25**; dependencias: web MVC, Data JPA,
  validation, H2 (`runtime`) y test (los nombres exactos de los starters, a confirmar: Boot 4 los separó por módulo);
  `com.nimbusds:nimbus-jose-jwt` (versión a confirmar) para ES256; en test, `com.atlassian.oai:swagger-request-validator-mockmvc`
  (versión a confirmar).
- `openapi-generator-maven-plugin` (versión a confirmar, con soporte de Spring Boot 4 y Jackson 3):
  - `inputSpec` = `${project.basedir}/../../apis/core-catalogo/v0.1.0/openapi.yaml`; generador `spring`.
  - `apiPackage` `com.promotick.plataforma.catalogo.contrato`, `modelPackage` `…contrato.modelo` (generado, en inglés).
  - **Sólo el tag `availability`** (D-10): `apisToGenerate` = `availability` y `modelsToGenerate` = `Availability,
    RedemptionLimit,ProductStatus,StockOperation,Reference,Problem` más el cuerpo en línea de `updateStock` (el
    generador lo nombra; se espera `UpdateStockRequest`, a confirmar). Si el nombre de la API no coincide con el tag,
    se ajusta mirando `target/generated-sources`.
  - `configOptions`: `interfaceOnly`, `skipDefaultInterface`, `useTags`, `useJakartaEe`, `useBeanValidation` a `true`;
    `openApiNullable` a `false` (evita `jackson-databind-nullable`, de Jackson 2); `documentationProvider` y
    `annotationLibrary` a `none`; la opción de Spring Boot 3/4, a confirmar.
  - Por qué no todo: el contrato tiene 4 177 líneas y 14 tags; generar lo de otras historias no protege nada de esta y
    arrastra multipart, ficheros y nulos. Cada historia de core-catalogo añade su tag a la lista.
- `maven-resources-plugin`: copia el mismo `openapi.yaml` a `target/test-classes/contrato/core-catalogo.yaml` para el
  contract test; nunca una copia a mano (`contract-testing.md`).
- `…/catalogo/CoreCatalogoApplication.java`; `CC/src/main/resources/application.properties`:
  `spring.application.name=core-catalogo`, `spring.jpa.open-in-view=false`, H2 en memoria con `create-drop`,
  `promotick.zona-horaria=America/Lima`, `promotick.uirequest.audiencia=core-catalogo`.
- `…/test/catalogo/ArranqueTest.java`: el contexto arranca.

**Hecho cuando:** `./mvnw test` en verde y `target/generated-sources` tiene la interfaz con las cuatro operaciones del
tag y sólo los modelos de la lista. Ningún CA todavía.

### F3 · Dominio: stock, regla y ventana de frecuencia

Java puro, sin Spring (`cores/CLAUDE.md`). Primero las pruebas, luego el código.

**Ficheros:** `…/catalogo/dominio/{EstadoProducto, ReglaFrecuencia, VentanaFrecuencia, Stock}.java` y sus tests en
`…/test/catalogo/dominio/`.

| Test (`@Tag("PLAT-15")`, `@DisplayName`) | CA |
|---|---|
| `StockTest` · «CA-05 · stock igual a la cantidad deja 0» | CA-05 |
| `StockTest` · «CA-06 · stock menor que la cantidad no descuenta» | CA-06 |
| `StockTest` · «CA-03 · con stock 0 no se puede canjear» | CA-03 |
| `ReglaFrecuenciaTest` · «CA-08 · uno por debajo del máximo permite» | CA-08 |
| `ReglaFrecuenciaTest` · «CA-09 · en el máximo no permite» | CA-09 |
| `ReglaFrecuenciaTest` · «CA-12 · desactivada permite siempre» | CA-12 |
| `ReglaFrecuenciaTest` · «CA-13 · cantidad 2 con un canje de 2» (`@Disabled` hasta P-03) | CA-13 |
| `VentanaFrecuenciaTest` · «CA-10 · un canje de hace 30 días y 1 ms queda fuera» | CA-10 |
| `VentanaFrecuenciaTest` · «CA-11 · un canje de hace 30 días menos 1 ms queda dentro» y el borde exacto (`@Disabled` hasta P-02) | CA-11 |

**Hecho cuando:** `./mvnw test -Dtest='StockTest,ReglaFrecuenciaTest,VentanaFrecuenciaTest'` y `./mvnw test` en verde.

### F4 · `getAvailability`, seguridad, errores y contract test

Fija lo transversal que reutilizan F5–F8. Primero las pruebas de API (MockMvc), que validan cada respuesta contra el
contrato con `OpenApiValidationMatchers` (T-06).

**Ficheros**
- `…/catalogo/persistencia/`: `Catalogo`, `Producto`, `RegistroCanje` (sólo lectura aquí) y sus repositorios.
- `…/catalogo/aplicacion/`: `ContextoUIRequest`, `ConsultaDisponibilidadService`, `Disponibilidad`, excepciones.
- `…/catalogo/api/`: `DisponibilidadController implements AvailabilityApi` (las otras tres operaciones lanzan
  `UnsupportedOperationException` hasta F5, F7 y F8, y no se prueban), `FiltroUIRequest`, `ManejadorProblemas`,
  `EscritorProblema`.
- Configuración: `PropiedadesCatalogo`, bean `Clock`.
- Pruebas: `…/test/catalogo/soporte/` con `FirmaPruebas` (par ES256 generado al arrancar), `RelojPruebas`
  (2026-12-01T15:00:00Z, `America/Lima`) y `CC/src/test/resources/datos-plat15.sql` (catálogos, productos y canjes
  previos de `qa/casos/PLAT-15-stock-frecuencia.md`), aplicado con `@Sql` antes de cada prueba (D-11).

| Test | CA |
|---|---|
| `ConsultarDisponibilidadTest` · «CA-01 · sin participantId no hay canRedeem» | CA-01 |
| `ConsultarDisponibilidadTest` · «CA-02 · canRedeem según los canjes del período» | CA-02 |
| `ConsultarDisponibilidadTest` · «CA-03 · con stock 0 canRedeem es false» | CA-03 |
| `ConsultarDisponibilidadTest` · «CA-04 · un producto inactivo responde INACTIVE» (sin aserción de `canRedeem` hasta P-06) | CA-04 |
| `SeguridadUIRequestTest` · «CA-27 · firma, aud, exp, jti o Authorization no válidos dan 401» (parametrizado) | CA-27 |
| `TenantTest` · «CA-28 · un catálogo de otro tenant da 403» | CA-28 |
| `TenantTest` · «CA-29 · un producto o catálogo inexistente da 404» | CA-29 |

**Hecho cuando:** `./mvnw test` en verde y ninguna respuesta de estas pruebas falla el contract test.

### F5 · `decrementStock` con bloqueo e idempotencia

**Ficheros**
- `…/persistencia/ProductoRepository.java`: `buscarParaActualizar(catalogoId, productoId)` con
  `@Lock(PESSIMISTIC_WRITE)` y `jakarta.persistence.lock.timeout` (S-11).
- `…/persistencia/RespuestaIdempotente.java` y su repositorio; `…/persistencia/RegistroCanje.java` (escritura).
- `…/aplicacion/DescuentoStockService.java` (`@Transactional`): bloqueo → idempotencia → reglas del dominio → stock,
  registro y respuesta (spec §2.4, §2.5); `…/aplicacion/Idempotencia.java` (huella SHA-256 de ruta + cuerpo canónico).
- `ManejadorProblemas`: 422 con los `type` del contrato, 409, 400 de validación.

| Test (`DescontarStockTest` salvo indicación) | CA |
|---|---|
| «CA-05 · stock igual a la cantidad deja stock 0» | CA-05 |
| «CA-06 · sin stock suficiente da 422 out-of-stock y no cambia nada» | CA-06 |
| «CA-07 · quantity 1 descuenta; quantity 0 da 400» | CA-07 |
| «CA-08 · uno por debajo de la frecuencia descuenta y agota el cupo» | CA-08 |
| «CA-09 · en el límite de frecuencia da 422» | CA-09 |
| «CA-10 · un canje fuera del período no cuenta» | CA-10 |
| «CA-11 · borde del período» (lado dentro; el borde exacto, `@Disabled` hasta P-02) | CA-11 |
| «CA-12 · con la frecuencia desactivada descuenta» | CA-12 |
| «CA-13», «CA-14», «CA-15» (`@Disabled` hasta P-03, P-07, P-06) | CA-13, 14, 15 |
| `IdempotenciaDescuentoTest` · «CA-16 · misma clave y mismo cuerpo no descuenta dos veces» | CA-16 |
| `IdempotenciaDescuentoTest` · «CA-17 · misma clave y otro cuerpo da 409» | CA-17 |
| `TenantTest` · «CA-28 · decrementStock en otro tenant da 403» | CA-28 |
| `FalloInternoTest` · «CA-31 · un fallo de la base da 500 con correlationId y sin cambios» (`@MockitoBean` del repositorio de registros que lanza `DataAccessException`, en clase aparte) | CA-31 |

**Hecho cuando:** `./mvnw test` en verde, con el contract test.

### F6 · Concurrencia ⚠ paso más arriesgado

Sólo pruebas: si fallan, se corrige F5, no la prueba.

**Ficheros:** `…/test/catalogo/DescuentoConcurrenteTest.java`, `@SpringBootTest(webEnvironment = RANDOM_PORT)` con
peticiones HTTP reales desde dos hilos que arrancan a la vez (`CountDownLatch`), cada una con su `jti` y su clave.
`@RepeatedTest(50)` y `@Sql` antes de cada repetición.

| Test | CA |
|---|---|
| «CA-22 · dos descuentos simultáneos de la última unidad: uno 200 y otro 422» (además: stock 0 y un registro) | CA-22 |
| «CA-23 · dos descuentos simultáneos del mismo participante: uno 200 y otro 422 de frecuencia» (stock 49) | CA-23 |

**Por qué es el paso más arriesgado**
1. Una prueba de concurrencia que pasa no demuestra que no haya carrera; una que falla a veces se ignora.
2. H2 y PostgreSQL bloquean de forma parecida pero no igual; aquí sólo se prueba H2 (§4).
3. Si el bloqueo no se toma antes de leer el stock (p. ej. el producto ya está en el contexto de persistencia), las
   dos peticiones leen stock 1 y las dos descuentan.

**Mitigación:** la prueba comprueba invariantes (exactamente un 200, stock final, número de registros), no tiempos; se
repite 50 veces; y se hace fallar a propósito una vez quitando el `@Lock` para ver que la prueba lo detecta.
**Hecho cuando:** `./mvnw test -Dtest=DescuentoConcurrenteTest` en verde tres veces seguidas y `./mvnw test` en verde.

### F7 · `restoreStock`

**Ficheros:** `…/aplicacion/RestauracionStockService.java` (`@Transactional`, mismo bloqueo e idempotencia que F5;
marca `restaurado_en` del registro de la misma `reference` si P-04 lo pide).

| Test (`RestaurarStockTest`) | CA |
|---|---|
| «CA-18 · devolver tras descontar recupera la unidad» | CA-18 |
| «CA-19 · devolver dos veces con la misma clave no suma dos veces» | CA-19 |
| «CA-20 · devolver dos veces con otra clave» (`@Disabled` hasta P-05) | CA-20 |
| «CA-21 · devolver libera el cupo de frecuencia» (`@Disabled` hasta P-04) | CA-21 |

**Hecho cuando:** `./mvnw test` en verde, con el contract test.

### F8 · `updateStock` y llamadores no autorizados

**Ficheros:** `…/aplicacion/AjusteStockService.java` (`@Transactional`, mismo bloqueo; guarda `AjusteStock` con
`reason` y canal); `…/persistencia/AjusteStock.java`; la comprobación de identidad de servicio en `FiltroUIRequest`
para `decrementStock` y `restoreStock` (D-07), sólo cuando P-08 diga qué dato mirar.

| Test (`FijarStockTest` salvo indicación) | CA |
|---|---|
| «CA-24 · el operador repone el stock y se puede canjear» (canal `ADMIN`) | CA-24 |
| «CA-25 · stock 0 se admite; -1 o sin reason da 400» | CA-25 |
| «CA-26 · stock sin límite» (`@Disabled` hasta P-01) | CA-26 |
| `LlamadorNoAutorizadoTest` · «CA-30 · …» (`@Disabled` hasta P-08 y P-10) | CA-30 |

**Hecho cuando:** `./mvnw test` en verde, con el contract test.

### F9 · Trazabilidad y «hecho»

- `qa/casos/PLAT-15-stock-frecuencia.md`: la columna «Tests» pasa de «pendiente» al nombre real de cada prueba.
- La skill `hecho` no encuentra ningún CA sin prueba salvo los `@duda` con su pregunta abierta.

**Hecho cuando:** `./mvnw test` en verde, la tabla de casos al día y una persona revisa y aprueba (`../../../../claude-promotick/base/CLAUDE.md`).

---

## 2. Cobertura de CA

| CA | Dominio (F3) | API + contrato (F4, F5, F7, F8) | Concurrencia (F6) | Espera a |
|---|---|---|---|---|
| CA-01, 02 | — | ✔ F4 | — | — |
| CA-03 | ✔ | ✔ F4 | — | — |
| CA-04 | — | ✔ F4 (sin `canRedeem`) | — | P-06 |
| CA-05, 06 | ✔ | ✔ F5 | — | — |
| CA-07 | — | ✔ F5 | — | — |
| CA-08, 09, 10, 12 | ✔ | ✔ F5 | — | — |
| CA-11 | ✔ (lado dentro) | ✔ F5 (lado dentro) | — | P-02 (borde) |
| CA-13 | `@Disabled` | `@Disabled` | — | P-03 |
| CA-14, 15 | — | `@Disabled` | — | P-07, P-06 |
| CA-16, 17 | — | ✔ F5 | — | — |
| CA-18, 19 | — | ✔ F7 | — | — |
| CA-20, 21 | — | `@Disabled` | — | P-05, P-04 |
| CA-22, 23 | — | — | ✔ | — |
| CA-24, 25 | — | ✔ F8 | — | — |
| CA-26 | — | `@Disabled` | — | P-01 |
| CA-27, 28, 29 | — | ✔ F4 (CA-28 también en F5) | — | — |
| CA-30 | — | `@Disabled` | — | P-08, P-10 |
| CA-31 | — | ✔ F5 | — | — |

---

## 3. Qué no se toca

| Qué | Por qué |
|---|---|
| `apis/`, `adrs/` | Sólo cambia por PR con `.github/PULL_REQUEST_TEMPLATE.md` («Regla de oro» de `contract-testing.md`). Si un contract test falla, se corrige el código |
| `Jenkinsfile`, `ci/` | Zonas prohibidas: un push a `main` despliega en DEV002 (`CLAUDE.md`) |
| `base/` | Sólo por pull request (`../../../../claude-promotick/base/CLAUDE.md`) |
| `docs/alcance/PLAT-1-epica.md`, `qa/casos/datos-sinteticos.md` | Comunes a la épica; los cambios que propone esta historia van a revisión (spec §5) |
| `cores/core-programa/`, `cores/core-puntos/` | Son de las células 1 y 2 |
| `cores/CLAUDE.md` | Reglas de todos los Cores; un cambio se acuerda entre células |
| Generados: `target/` | `.gitignore` |

---

## 4. Riesgos

| Riesgo | Fase | Mitigación |
|---|---|---|
| Versiones sin comprobar (plugin, validador, Nimbus) | F2 | Marcadas «a confirmar»; F0 las confirma con red antes de empezar |
| El generador no encaja con Spring Boot 4 (Jackson 3, `jakarta`) | F2 | `openApiNullable=false`, sólo interfaces; si no compila, se fija otra versión del plugin, no se escribe la interfaz a mano |
| Los nombres de API y modelos generados no son los esperados | F2 | Se miran en `target/generated-sources` y se ajusta la configuración |
| Carrera en el descuento | F5, F6 | Bloqueo de fila (D-01), pruebas de invariantes repetidas |
| H2 no reproduce PostgreSQL (bloqueos, `lock_timeout`, tipos con zona) | F5, F6 | Literales con `-05:00`; prueba contra PostgreSQL cuando haya entorno (spec §2.4) |
| Contención en un producto muy pedido: el bloqueo serializa sus canjes | F5 | Es lo que hace Bim; medir cuando haya entorno |
| Tres células escriben a la vez la validación del `X-UIRequest` | F4 | Mismo diseño en las tres; extraerlo a una librería común es otra historia |
| PLAT-14 cambia las tablas `catalogo` y `producto` | F4 | Tablas mínimas y sin datos en `main` (D-11); PLAT-14 las amplía |
| El validador de contratos usa Jackson 2 y Boot 4 Jackson 3 | F4 | Sólo en `test`; conviven en paquetes distintos |

---

## 5. Lo que este plan necesita de fuera

- Las respuestas de F0, sobre todo P-08 y P-09: sin ellas el Core funciona en pruebas pero PLAT-13 no puede llamarlo
  (spec N-02).
- Alguien con red que confirme las versiones de §F2.
- La revisión de QA de F1 y la aprobación de D-01…D-11.
- La definición de hecho del alcance (épica P-E09, P-E13).

---

## 6. Cómo revertir

- Cada fase es un commit. Para deshacer una: `git revert <sha>`; varias, en orden inverso (F9 → F2).
- `cores/core-catalogo/` es una carpeta nueva: revertir F2…F8 la deja como estaba (sin la carpeta). No cambia nada que
  usen otras historias.
- No hay migraciones: H2 en memoria con `create-drop` y datos de prueba en `src/test/resources`.
- No hay despliegue: los Cores no se despliegan y no se toca `Jenkinsfile` ni `ci/` (`CLAUDE.md`).
- F6 sólo añade pruebas: revertirla quita la red de seguridad de la concurrencia, no funcionalidad.
- Después de revertir, el «hecho cuando» de la fase anterior debe seguir en verde.
