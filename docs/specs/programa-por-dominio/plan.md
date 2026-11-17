# Plan · PLAT-2 · Resolver el programa al que pertenece un dominio

**Estado:** borrador, pendiente de revisión. La IA lo propone y una persona lo revisa y aprueba (`base/CLAUDE.md`).
Sin plan aprobado no se crea el Core (`cores/CLAUDE.md`).
**Parte de:** `docs/specs/programa-por-dominio/spec.md` (R1–R12, D-01–D-13, N-01–N-05, S-01–S-11, C-01–C-08).
**Rutas:** `CP/` es `cores/core-programa/`; `…/programa/` es `CP/src/main/java/com/promotick/plataforma/programa/` y
`…/test/programa/` es `CP/src/test/java/com/promotick/plataforma/programa/`.
**Commits:** uno por fase, para poder revertir cada una por separado (§6).

> Este plan no cierra lo pendiente de la spec (§5). Cada fase dice qué pregunta la bloquea; una fase bloqueada no se
> empieza y su respuesta no se inventa (`CLAUDE.md`: «pregunta, no lo inventes»).
> En cada fase, primero las pruebas de sus CA, en rojo; después el código, hasta verde.

---

## 0. Resumen

| Fase | Qué | Bloqueada por | CA |
|---|---|---|---|
| F0 | Decisiones previas y revisión de casos (sin código) | — | — |
| F1 | Esqueleto de `CP/`: wrapper, `pom.xml`, interfaz generada | F0: D-01, D-13 | — |
| F2 | `Dominio`: `pattern` y `maxLength` del contrato (Java puro) | F1 | CA-08 a CA-12 |
| F3 | Tabla `programa`, repositorio y servicio | F2; F0: P-01, P-05 | CA-01 a CA-06, CA-08 |
| F4 | API: controlador, filtro del segmento crudo, Problem, contract test | F3; F0: P-03, P-04 | CA-01 a CA-14, CA-19 |
| F5 | Seguridad: JWT, sólo el Gateway, pruebas por el servidor real | F4; F0: P-02 | CA-12, CA-13, CA-15 a CA-17 |
| F6 | Fallo interno, trazabilidad y «hecho» | F5 | CA-18, CA-19 |

Orden: F0 → F1 → … → F6. F2 puede empezar con F0 abierta: no depende de ninguna pregunta.

### Comandos (desde `cores/core-programa/`)

| Qué | Comando |
|---|---|
| Todas las pruebas, una pasada | `./mvnw test` |
| Una clase | `./mvnw test -Dtest=DominioTest` |
| Sólo PLAT-2 | `./mvnw test -Dgroups=PLAT-2` |
| Ver la interfaz generada | `./mvnw generate-sources` (en `target/generated-sources/openapi/`) |

«Hecho» (`CLAUDE.md`, a falta de P-E09 y P-E13): `./mvnw test` en verde con sus contract tests, cada CA-01…CA-19
con su prueba y la definición de hecho del alcance, que no está en el repositorio.

---

## 1. Fases

### F0 · Decisiones previas (sin código)

| P | Pregunta (alcance §8) | Desbloquea | Propuesta (a validar) |
|---|---|---|---|
| P-01 | `DECOMMISSIONED`: 200 o 404 | F3 (CA-04) | 200 con su `status` (D-05) |
| P-02 | Token del Gateway: emisor, algoritmo, llave, claim, `aud`, tolerancia | F5 (CA-16, CA-17) | JWT con llave pública configurada, claim configurable, tolerancia 0 (D-06, D-07) |
| P-03 | `type` de Problem | F4 | Los de D-04 |
| P-04 | Paths con segmentos de más | F4 (CA-13) | 400 `invalid-domain` (D-03) |
| P-05 | Coincidencia exacta | F3 (CA-06) | Igualdad, sin comodines (D-09) |

Además: QA revisa `qa/casos/PLAT-2-programa-por-dominio.md` y su `.feature`; Arquitectura aprueba D-02, D-06,
D-08, D-10 a D-13. **Hecho cuando:** cada P tiene respuesta escrita en el alcance (§8) y quién la dio.

---

### F1 · Esqueleto del proyecto

**Ficheros**
- `CP/mvnw`, `CP/mvnw.cmd`, `CP/.mvn/wrapper/maven-wrapper.properties`: copia de los del backend de niveles
  (`git show d79c2cf:backend/mvnw`, ídem `mvnw.cmd` y `.mvn/wrapper/maven-wrapper.properties`).
- `CP/pom.xml`:
  - padre `spring-boot-starter-parent` **4.1.2**, `java.version` **25** (D-01; `git show d79c2cf:backend/pom.xml`);
  - starters de web MVC, validación, Data JPA y pruebas; `h2` en `runtime`. Los nombres exactos de los starters en
    Boot 4.1: **a confirmar** con el `pom.xml` del backend de niveles;
  - `openapi-generator-maven-plugin` (**versión a confirmar**): `inputSpec`
    `${project.basedir}/../../contratos/apis/core-programa/v0.1.0/openapi.yaml`, `generatorName` `spring`,
    `apisToGenerate` `Domains` (D-13), `configOptions`: `interfaceOnly` `true`, `useTags` `true`,
    `useBeanValidation` `true`, `openApiNullable` `false`, `skipDefaultInterface` `true`, `useSpringBoot3` `true`
    (o la opción para Boot 4, **a confirmar**), `apiPackage` `com.promotick.plataforma.programa.api.generado`,
    `modelPackage` `com.promotick.plataforma.programa.api.generado.modelo`;
  - `maven-resources-plugin`: copia el `openapi.yaml` a `target/test-classes/contrato/` para el contract test
    (`contract-testing.md`: «nunca duplicado a mano»).
- `…/programa/CoreProgramaApplication.java`.
- `CP/src/main/resources/application.properties`: `spring.application.name=core-programa`,
  `spring.jpa.open-in-view=false`, H2 en memoria con `create-drop` (S-07). La base `/api/v1` (de `servers`): con
  `server.servlet.context-path` o con la propiedad de base path del código generado; se elige al verlo.

**Pruebas:** ninguna todavía (toda prueba cuelga de un CA, `.claude/rules/pruebas.md`).
**Hecho cuando:** `./mvnw test` compila, genera `DomainsApi` y `ProgramByDomain`, y termina en verde con 0 pruebas.

---

### F2 · `Dominio` (Java puro)

**Primero las pruebas.** `…/test/programa/dominio/DominioTest.java`, `@Tag("PLAT-2")`, sin Spring.

| Test (`@DisplayName`) | CA |
|---|---|
| «CA-08 · una etiqueta de 63 caracteres es válida y una de 64 no» | CA-08 |
| «CA-09 · 253 caracteres es válido y 254 no, aunque cada etiqueta cumpla» | CA-09 |
| «CA-10 · la forma del hostname decide si es válido» (parametrizado con los diez de CA-10) | CA-10 |
| «CA-11 · mayúsculas, punto final, puerto y esquema no son válidos» | CA-11 |
| «CA-12 · un dominio con `%` no es válido» | CA-12 |

**Después el código**
- `…/programa/dominio/Dominio.java`: `record Dominio(String valor)` con `Dominio.de(String crudo)`; el `pattern` y
  los 253 caracteres son constantes copiadas del contrato, con un comentario que cita el parámetro `domain`.
- `…/programa/dominio/DominioNoValidoException.java`, `…/programa/dominio/EstadoPrograma.java`.

**Hecho cuando:** `./mvnw test -Dtest=DominioTest` y después `./mvnw test` en verde.

---

### F3 · Persistencia y servicio

**Primero las pruebas.** `…/test/programa/aplicacion/ResolverProgramaPorDominioServiceTest.java`
(`@SpringBootTest`, `@Tag("PLAT-2")`), contra los datos de prueba.

| Test | CA |
|---|---|
| «CA-01 · bim.puntos.promotick.com resuelve a prg_bim, bim, cat_bim_main y ACTIVE» | CA-01 |
| «CA-02 · el-tornillo.puntos.promotick.com resuelve a su programa y no a prg_bim» | CA-02 |
| «CA-03 · un programa SUSPENDED se resuelve con su estado» | CA-03 |
| «CA-04 · un programa DECOMMISSIONED se resuelve con su estado» (según P-01) | CA-04 |
| «CA-05 · un dominio sin programa lanza DominioSinProgramaException» | CA-05 |
| «CA-06 · el dominio padre y un subdominio no resuelven» (según P-05) | CA-06 |
| «CA-08 · un dominio con una etiqueta de 63 caracteres resuelve a prg_p2n03» | CA-08 |

**Después el código**
- `…/programa/persistencia/Programa.java`: `@Table(name = "programa")`, columnas `id`, `tenant_id`, `dominio`
  (única), `catalogo_por_defecto_id`, `estado` (`EnumType.STRING`); sin setters, constructor `protected` vacío.
- `…/programa/persistencia/ProgramaRepository.java`: `Optional<Programa> findByDominio(String dominio)`.
- `…/programa/aplicacion/ResolverProgramaPorDominioService.java`, `ProgramaDelDominio.java` (record),
  `DominioSinProgramaException.java`.
- `CP/src/test/resources/import.sql`: los cinco programas de los casos; nada en `src/main/` (D-11).

**Hecho cuando:** `./mvnw test -Dtest=ResolverProgramaPorDominioServiceTest` y `./mvnw test` en verde.

---

### F4 · API, errores y contract test

Todavía sin seguridad. Las pruebas ya mandan `Authorization: Bearer` con el token del Gateway, para que sigan
valiendo en F5.

**Primero las pruebas.** `…/test/programa/api/ProgramaPorDominioApiTest.java` (`@SpringBootTest` + MockMvc,
`@Tag("PLAT-2")`). Cada test valida además la respuesta contra el contrato con `ContratoPrograma`
(`…/test/programa/api/ContratoPrograma.java`, sobre `swagger-request-validator`, **versión a confirmar**).

| Test | CA |
|---|---|
| «CA-01 · el dominio de bim da 200 con su ProgramByDomain y sin X-UIRequest» | CA-01, CA-19 |
| «CA-02 · el dominio de el-tornillo da 200 con prg_el-tornillo» | CA-02, CA-19 |
| «CA-03 · un programa SUSPENDED da 200 con status SUSPENDED» | CA-03, CA-19 |
| «CA-04 · un programa DECOMMISSIONED da 200 con status DECOMMISSIONED» (P-01) | CA-04, CA-19 |
| «CA-05 · un dominio sin programa da 404 domain-not-found con correlationId» | CA-05, CA-19 |
| «CA-06 · el dominio padre y un subdominio dan 404» (P-05) | CA-06, CA-19 |
| «CA-07 · ni la query, ni X-UIRequest, ni Host cambian el programa» | CA-07, CA-19 |
| «CA-08 · etiqueta de 63 da 200 y de 64 da 400 invalid-domain» | CA-08, CA-19 |
| «CA-09 · 253 caracteres da 404 y 254 da 400» | CA-09, CA-19 |
| «CA-10 · la forma del hostname da 404 o 400» (parametrizado) | CA-10, CA-19 |
| «CA-11 · un dominio sin normalizar da 400 y nunca prg_bim» | CA-11, CA-19 |
| «CA-12 · un dominio codificado da 400 aunque decodifique a uno registrado» | CA-12, CA-19 |
| «CA-13 · un path con segmentos de más da 400 sin datos» (P-04) | CA-13, CA-19 |
| «CA-14 · sin X-Correlation-Id da 400 invalid-request» | CA-14, CA-19 |

**Después el código**
- `…/programa/api/ProgramaPorDominioController.java`: implementa `DomainsApi`; `Dominio.de(domain)` → servicio →
  `ProgramByDomain`. No toca el repositorio.
- `…/programa/api/RutaDominioFilter.java` (`OncePerRequestFilter` sobre `/api/v1/domains/**`): forma del path y
  `%` en el segmento crudo de `getRequestURI()` → 400 `invalid-domain` (D-02, D-03).
- `…/programa/api/ErroresProblem.java` (`@RestControllerAdvice`, extiende `ResponseEntityExceptionHandler`):
  `DominioNoValidoException` y la validación del parámetro → 400 `invalid-domain`; cabecera que falta → 400
  `invalid-request`; `DominioSinProgramaException` → 404 `domain-not-found`; `Exception` → 500 `internal-error`.
  Todos con `correlationId` de la cabecera (D-04, D-12).

**Hecho cuando:** `./mvnw test -Dtest=ProgramaPorDominioApiTest` y `./mvnw test` en verde.

---

### F5 · Seguridad: sólo el Gateway

**Bloqueada por P-02** para la configuración real; las pruebas usan la propuesta D-06/D-07.

**Primero las pruebas**
- `…/test/programa/api/seguridad/LlaveDePrueba.java`: par ES256 generado al arrancar; ninguna llave en el
  repositorio (`cores/CLAUDE.md`). `TokensDePrueba.java`: los tokens de los casos, firmados con ella.
- `…/test/programa/api/seguridad/ProgramaPorDominioSeguridadTest.java` (MockMvc, `@Tag("PLAT-2")`):

| Test | CA |
|---|---|
| «CA-15 · sin Authorization da 401 unauthorized, también con un dominio no válido» | CA-15, CA-19 |
| «CA-16 · otra llave, caducado, otro emisor o mal formado dan 401» (parametrizado) | CA-16, CA-19 |
| «CA-16 · el token del Gateway que caduca en 1 s todavía da 200» | CA-16 |
| «CA-17 · otro servicio o un participante dan 403 con el mismo cuerpo, exista o no el dominio» | CA-17, CA-19 |

- `…/test/programa/api/ProgramaPorDominioServidorTest.java` (`webEnvironment = RANDOM_PORT`,
  `java.net.http.HttpClient` con la URI tal cual): MockMvc no pasa por Tomcat ni por todo el firewall.

| Test | CA |
|---|---|
| «CA-12 · bim%2Epuntos.promotick.com da 400 problem+json por el servidor real» | CA-12, CA-19 |
| «CA-13 · los cuatro paths con segmentos de más dan 400 problem+json por el servidor real» (P-04) | CA-13, CA-19 |

**Después el código**
- `CP/pom.xml`: starter del resource server OAuth2 (**nombre en Boot 4.1 a confirmar**).
- `…/programa/api/seguridad/SeguridadConfig.java`: `SecurityFilterChain` sin sesión; `/api/v1/domains/**` exige
  un `AuthorizationManager` que mira el claim de identidad contra la lista; el resto, `denyAll` (D-06, D-08).
  `JwtDecoder` con la llave de `promotick.seguridad`, `JwtIssuerValidator` y `JwtTimestampValidator` con
  `Duration.ZERO` y el `Clock` inyectado (D-07).
- `…/programa/api/seguridad/SeguridadProperties.java` (record `@ConfigurationProperties("promotick.seguridad")`).
- `ProblemAuthenticationEntryPoint` (401), `ProblemAccessDeniedHandler` (403) y `ProblemRequestRejectedHandler`
  (firewall, 400) en el mismo paquete, con `ProblemDetail` y `correlationId` (D-12).
- `…/programa/RelojConfig.java`: bean `Clock` del sistema; en pruebas, fijo en 2026-12-01T10:00:00-05:00.

**Hecho cuando:** las dos clases nuevas en verde y `./mvnw test` completo en verde: F2–F4 siguen pasando con
seguridad activa.

---

### F6 · Fallo interno, trazabilidad y «hecho»

**Primero las pruebas.** `…/test/programa/api/ProgramaPorDominioFalloTest.java` (clase aparte para no ensuciar el
contexto de las demás; `ProgramaRepository` con `@MockitoBean` que lanza `DataAccessResourceFailureException`):

| Test | CA |
|---|---|
| «CA-18 · si la base falla da 500 internal-error sin datos ni traza» | CA-18, CA-19 |

**Después**
- `ErroresProblem`: el 500 no copia el mensaje de la excepción.
- `qa/casos/PLAT-2-programa-por-dominio.md`: columna «Tests» con las pruebas de F2–F6 (quitar «pendiente»).

**Hecho cuando:** `./mvnw test` en verde, la skill `hecho` no encuentra ningún CA-01…CA-19 sin prueba y una
persona revisa y aprueba (`base/CLAUDE.md`).

---

## 2. Cobertura de CA

| CA | Dominio (F2) | Servicio (F3) | API MockMvc (F4–F6) | Servidor real (F5) |
|---|---|---|---|---|
| CA-01 | — | ✔ | ✔ | — |
| CA-02 | — | ✔ | ✔ | — |
| CA-03 | — | ✔ | ✔ | — |
| CA-04 | — | ✔ (P-01) | ✔ (P-01) | — |
| CA-05 | — | ✔ | ✔ | — |
| CA-06 | — | ✔ (P-05) | ✔ (P-05) | — |
| CA-07 | — | — | ✔ | — |
| CA-08 | ✔ | ✔ | ✔ | — |
| CA-09 | ✔ | — | ✔ | — |
| CA-10 | ✔ | — | ✔ | — |
| CA-11 | ✔ | — | ✔ | — |
| CA-12 | ✔ | — | ✔ | ✔ |
| CA-13 | — | — | ✔ (P-04) | ✔ (P-04) |
| CA-14 | — | — | ✔ | — |
| CA-15 | — | — | ✔ | — |
| CA-16 | — | — | ✔ (P-02) | — |
| CA-17 | — | — | ✔ (P-02) | — |
| CA-18 | — | — | ✔ | — |
| CA-19 | — | — | ✔ en cada prueba de API (`ContratoPrograma`) | ✔ (sólo `Problem`, N-04) |

---

## 3. Qué no se toca

| Qué | Por qué |
|---|---|
| `contratos/` | Sólo cambia por su flujo de PR (`contratos/CLAUDE.md`). Si P-03 decide documentar los `type`, es otro PR. |
| `Jenkinsfile`, `ci/`, `build.py`, `src/` | Un push a `main` despliega en DEV002 (`CLAUDE.md`). Los Cores no se despliegan. |
| `base/` | Sólo por pull request (`base/CLAUDE.md`). |
| `docs/referencia/` | El documento de Bim tal como llegó (`CLAUDE.md`). |
| `docs/alcance/PLAT-1-epica.md`, `qa/casos/datos-sinteticos.md` | Comunes a las tres células; los datos de PLAT-2 van en su fichero de casos. |
| `cores/core-puntos/`, `cores/core-catalogo/` | De las células 2 y 3. |
| Generados: `CP/target/` | `.gitignore`; el código generado no se edita ni se versiona. |

---

## 4. Riesgos

| Riesgo | Fase | Mitigación |
|---|---|---|
| El código del generador `spring` no compila con Boot 4.1 o Jackson 3 (S-09) | F1 | Verlo en F1 antes de seguir; ajustar `configOptions` o la versión del plugin |
| Spring decodifica `{domain}` y un dominio codificado da 200 | F4 | D-02 y las pruebas de CA-12 |
| Tomcat y el firewall responden sin Problem (S-08) | F5 | D-12 y `ProgramaPorDominioServidorTest` |
| La tolerancia de 60 s de Spring deja pasar un token caducado | F5 | D-07 y la frontera de CA-16 a ±1 s |
| Activar Spring Security deja en 401 las pruebas de F3 y F4 | F5 | Tokens desde F4; `./mvnw test` completo como «hecho» |
| El 403 revela si el dominio existe | F5 | D-08; CA-17 compara los cuerpos |
| `swagger-request-validator` no funciona con Spring Framework 7 (S-10) | F4 | Usar `OpenApiInteractionValidator` sin el adaptador de MockMvc |
| La tabla `programa` no le sirve a PLAT-3 (S-01) | F3 | Tabla mínima con los nombres de `Program`; revisarla con quien planifique PLAT-3 |

---

## 5. Lo que este plan necesita de fuera

- Las respuestas de F0 (P-01 a P-05) y la revisión de QA de los casos.
- Red para descargar Maven, las dependencias y el plugin en el primer `./mvnw test`, y para fijar las versiones
  marcadas «a confirmar»: aquí no se han podido comprobar.
- Para un entorno real, además: ADR-013 (mTLS), ADR-016 (Gateway), el token real del Gateway (P-02) y programas
  reales (PLAT-3). Hasta entonces PLAT-2 sólo existe en las pruebas.
- La definición de hecho del alcance (P-E09) y la respuesta a P-E13.

---

## 6. Cómo revertir

- Cada fase es un commit: `git revert <sha>`; varias, en orden inverso (F6 → F1).
- Todo el código vive en `cores/core-programa/`, que no existía: revertir F1–F6 deja el repositorio como estaba.
- No hay migración de base de datos (H2 en memoria con `create-drop`) ni despliegue (los Cores no se despliegan).
- F5 es la única que cambia el comportamiento de lo anterior (todo pasa a exigir token): revertirla devuelve el
  Core de F4, sin seguridad. No debe llegar así a ningún entorno.
- Los documentos (`docs/alcance/`, `docs/specs/programa-por-dominio/`, `qa/casos/PLAT-2-*`) se revierten aparte.
