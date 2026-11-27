# Especificación · PLAT-2 · Resolver el programa al que pertenece un dominio

**Estado:** borrador, pendiente de revisión. La IA lo propone y una persona lo revisa y aprueba (`../../../../claude-promotick/base/CLAUDE.md`).
**Historia:** PLAT-2 (★ célula 1) · **Épica:** PLAT-1 · **Core:** `core-programa` · **Operación:** `getProgramByDomain`.
**Fuentes, por orden** (`CLAUDE.md`): ADR-001, ADR-004 y el contrato `apis/core-programa/v0.1.0/openapi.yaml`;
el alcance `docs/alcance/PLAT-2-programa-por-dominio.md`; los casos `qa/casos/PLAT-2-programa-por-dominio.md`.
**Rutas:** `…/programa/` es `cores/core-programa/src/main/java/com/promotick/plataforma/programa/`; «contrato» es el
`openapi.yaml` de arriba; `…/` en un `type` es `https://apis.promotick.com/problems/`.

---

## 1. Requisitos

| R | Requisito | CA |
|---|---|---|
| R1 | **Resolución.** Un dominio registrado responde 200 `ProgramByDomain` con `tenantId`, `programId`, `defaultCatalogId` y `status` de su programa, y de ningún otro (contrato, 200 y ejemplo `dominioSaaS`). | CA-01, CA-02, CA-08 |
| R2 | **Estado tal cual.** El Core devuelve el `status` del programa (`ACTIVE`, `SUSPENDED`, `DECOMMISSIONED`) y no lo filtra: «un programa SUSPENDED se rechaza en el borde» (`ProgramByDomain.description`). | CA-03, CA-04 |
| R3 | **Sin programa.** Un dominio válido sin programa responde 404 Problem (contrato, 404). Coincidencia exacta (S-03). | CA-05, CA-06, CA-09, CA-10 |
| R4 | **Única entrada.** Sólo cuenta `{domain}`: ni la query, ni `X-UIRequest`, ni `Host` cambian la respuesta (contrato: «la única entrada es la variable de path»; exenta de `X-UIRequest`, `info.description`). | CA-07 |
| R5 | **Validación del dominio.** `pattern` y `maxLength` 253 del parámetro, aplicados al valor tal como llega, sin decodificar ni normalizar; si no cumple → 400 (contrato, parámetro `domain`; capa 3 de `uirequest.html`). | CA-08 a CA-12 |
| R6 | **Path con segmentos de más** → 400, nunca 200 ni otro recurso («path traversal o inyección se rechaza con 400 en ambas capas»). | CA-13 |
| R7 | **`X-Correlation-Id` obligatoria** (`components.parameters.CorrelationId`) → si falta, 400; los errores la devuelven en `correlationId` (épica T-02). | CA-14, CA-19 |
| R8 | **Autenticación.** Bearer JWT válido (firma, emisor, `exp`/`nbf` según el `Clock`) o 401 (`security: internalAuth`, `components.responses.Unauthorized`). | CA-15, CA-16 |
| R9 | **Sólo el Gateway.** Un token válido de otro llamador → 403, igual exista o no el dominio (contrato: «allowlist por identidad»; `gen-gateway-rutas.py` `["SRV"]`; `gateway-autorizacion.html` «Operaciones que el Gateway NUNCA expone»; capa 4). | CA-17 |
| R10 | **Identidad antes que dominio.** 401 y 403 se deciden antes de validar o buscar el dominio (D-08). | CA-15, CA-17 |
| R11 | **Fallo interno** → 500 Problem, sin datos del programa ni traza (`components.responses.InternalError`). | CA-18 |
| R12 | **Contrato.** Toda respuesta cumple su schema: 200 `ProgramByDomain` en `application/json`; errores `Problem` en `application/problem+json` (épica T-02, T-06). | CA-19 |

Los diecinueve CA tienen al menos un requisito, y cada requisito, al menos un CA.

---

## 2. Diseño

Sigue `cores/CLAUDE.md`: proyecto Maven propio, interfaz generada desde el contrato, cuatro capas `api` →
`aplicacion` → `dominio` y `persistencia`, errores con `ProblemDetail`. No se propone ningún patrón nuevo.

### 2.1 API

`GET /api/v1/domains/{domain}/program`; `/api/v1` sale de `servers` del contrato. Cabeceras: `Authorization` y
`X-Correlation-Id`. Sin `X-UIRequest` ni cuerpo.

| Situación | Código | Cuerpo | De dónde sale |
|---|---|---|---|
| Dominio con programa, cualquier estado | 200 `application/json` | `ProgramByDomain` | contrato 200; D-05 |
| `{domain}` con `%`, fuera de `pattern` o de `maxLength` | 400 | Problem `…/invalid-domain` | contrato 400 (`BadRequest`); D-02, D-04 |
| Path con segmentos de más bajo `/domains/` | 400 | Problem `…/invalid-domain` | D-03 (P-04) |
| Falta `X-Correlation-Id` | 400 | Problem `…/invalid-request` | contrato 400; D-04 |
| Sin token o token no válido | 401 | Problem `…/unauthorized` | contrato 401 (`Unauthorized`); D-04 |
| Token válido, llamador que no es el Gateway | 403 | Problem `…/forbidden` | contrato 403 (`Forbidden`); D-04, D-08 |
| Dominio válido sin programa | 404 | Problem `…/domain-not-found` | contrato 404; D-04, D-09 |
| Error no manejado | 500 | Problem `…/internal-error` | contrato 500 (`InternalError`); D-04 |

**200** (CA-01), sin campos fuera del schema:

```json
{ "tenantId": "bim", "programId": "prg_bim", "defaultCatalogId": "cat_bim_main", "status": "ACTIVE" }
```

**404** (CA-05). `title` y `detail` son propuesta (D-04); `instance` es la ruta pedida (`convenciones.html`):

```json
{ "type": "https://apis.promotick.com/problems/domain-not-found", "title": "Dominio sin programa", "status": 404,
  "detail": "Ningún programa registrado para ese dominio.", "instance": "/api/v1/domains/p2n99.puntos.promotick.com/program",
  "correlationId": "c0rr-p2n-01" }
```

El 403 no lleva el dominio en `detail`, para que sea idéntico exista o no (CA-17). El 500 no lleva el mensaje de la
excepción.

### 2.2 Orden de las comprobaciones

1. Servidor y firewall: Tomcat y el `StrictHttpFirewall` de Spring Security rechazan antes de todo algunas URI
   (`%2F`, `//`, `..`, `%2E`). Se les da cuerpo Problem 400 (D-12; riesgo del plan F5).
2. Autenticación (R8) → 401. 3. Autorización por identidad sobre `/domains/**` (R9) → 403.
4. Forma del path y segmento crudo (filtro de la capa `api`, D-02 y D-03) → 400 `invalid-domain`.
5. `X-Correlation-Id` (R7) → 400 `invalid-request`. 6. `pattern` y `maxLength` (`Dominio.de`, R5) → 400.
7. Búsqueda (R1, R3) → 200 o 404. Cualquier excepción no prevista → 500 (R11).

### 2.3 Capas

| Capa | Qué se añade |
|---|---|
| `api` | `ProgramaPorDominioController` implementa la interfaz generada `DomainsApi`: convierte `{domain}` en `Dominio`, llama al servicio y traduce su record a `ProgramByDomain`. `RutaDominioFilter`: forma del path y segmento crudo (D-02, D-03). `ErroresProblem` (`@RestControllerAdvice`): excepciones → `ProblemDetail` con el `type` de D-04 y `correlationId`. `api.seguridad`: cadena de Spring Security, punto de entrada 401, manejador 403 y del firewall, todos con `ProblemDetail` (D-06, D-12). |
| `aplicacion` | `ResolverProgramaPorDominioService` (`@Service`, `@Transactional(readOnly = true)`): `resolver(Dominio)` → record `ProgramaDelDominio(tenantId, programId, catalogoPorDefectoId, estado)`; sin programa → `DominioSinProgramaException`. |
| `dominio` | `Dominio` (record): `Dominio.de(String)` aplica el `pattern` y los 253 caracteres del contrato, o lanza `DominioNoValidoException`. `EstadoPrograma` (enum `ACTIVE`, `SUSPENDED`, `DECOMMISSIONED`, el vocabulario del contrato). Java puro. |
| `persistencia` | Entidad `Programa` y `ProgramaRepository` (`JpaRepository<Programa, String>`, `Optional<Programa> findByDominio(String)`). |
| Configuración | Record `@ConfigurationProperties("promotick.seguridad")`: emisor, llave pública, claim de identidad y llamadores permitidos (D-06). Bean `Clock` (el del sistema; fijo en pruebas). `spring.jpa.open-in-view=false`. |

### 2.4 Modelo

Tabla `programa`: `id` (`prg_…`, clave), `tenant_id`, `dominio` (único, en minúsculas), `catalogo_por_defecto_id`
y `estado` (`EnumType.STRING`). Es el mínimo de `ProgramByDomain`; PLAT-3 añadirá las columnas de `Program` (S-01).
El dominio es único porque `createProgram` responde 409 `domain-already-taken`; la búsqueda es por igualdad (D-09).

### 2.5 Identidad del llamador sin mTLS

El contrato pide «certificado mTLS + JWT interno» (descripción de la operación; `internalAuth`). El mTLS depende de
ADR-013 (pendiente), así que el Core comprueba sólo el JWT (S-06, N-01):
- **Autenticación:** resource server JWT de Spring Security con la llave pública de `promotick.seguridad` (o JWKS,
  según P-02); valida firma, `iss` y `exp`/`nbf` con el `Clock` inyectado y tolerancia 0 (D-07).
- **Autorización:** `/domains/**` exige que el claim de identidad (configurable; cuál, P-02) esté en
  `promotick.seguridad.llamadores-permitidos`, que sólo contiene al Gateway. Todo lo demás se deniega.
- **Pruebas:** una llave ES256 generada al arrancar la prueba (`cores/CLAUDE.md`), «ahora» fijo y tokens de
  `qa/casos/PLAT-2-programa-por-dominio.md`. Ningún secreto en el repositorio.

### 2.6 Contrato

- `openapi-generator-maven-plugin`, generador `spring`, sólo interfaces, desde
  `../../apis/core-programa/v0.1.0/openapi.yaml`; sólo el tag `domains` (D-13). Si el contrato cambia y el
  controlador no, el build falla (`contract-testing.md` «Red 1», adaptado a Spring).
- Contract test: cada respuesta de la API se valida contra el contrato con `swagger-request-validator`
  (`contract-testing.md` «Red 2»). El contrato se copia al classpath de pruebas en el build, nunca a mano.
- El generador entra en el build con la API (plan F4), no con el esqueleto: `dominio`, `aplicacion` y
  `persistencia` no lo necesitan (S-09).

### 2.7 Pruebas

- `dominio`: Java puro, sin Spring; los dos lados de cada frontera del `pattern` y del `maxLength`.
- `aplicacion`: `@SpringBootTest` contra H2 con los programas de `src/test/resources/import.sql` (D-11), **sin
  dobles**: la arquitectura no tiene puertos (`cores/CLAUDE.md`) y la búsqueda por igualdad es parte de lo que se
  prueba (D-09, CA-06). El único doble es el `@MockitoBean ProgramaRepository` del fallo interno (CA-18).
- Todas con `@Tag("PLAT-2")` y `@DisplayName("CA-xx · …")` (`.claude/rules/pruebas.md`); un CA con pregunta
  abierta se prueba con la propuesta y lleva `// duda P-xx`.

---

## 3. Decisiones

| D | Decisión | Motivo | Estado |
|---|---|---|---|
| D-01 | Spring Boot 4.1.2 y Java 25 en `cores/core-programa/`, paquete `com.promotick.plataforma.programa` | `cores/CLAUDE.md`; épica C-E01 | Firme para la formación (17/11/2026); la de plataforma, P-E01 |
| D-02 | Se valida el segmento crudo de la URI: un `%` → 400 `invalid-domain`, y después `pattern` y `maxLength` | El contrato dice «sin caracteres codificados», pero Spring decodifica las variables de path: `bim%2Epuntos.promotick.com` llegaría como `bim.puntos.promotick.com` y daría 200 | Propuesta |
| D-03 | Un path bajo `/api/v1/domains/` que no sea `/domains/{un segmento}/program` → 400 `invalid-domain`, no el 404 del enrutado | Contrato: «path traversal o inyección se rechaza con `400` en ambas capas» | Pendiente (P-04) |
| D-04 | `type` de Problem: `invalid-domain` y `invalid-request` (400), `unauthorized` (401), `forbidden` (403), `domain-not-found` (404), `internal-error` (500), bajo `https://apis.promotick.com/problems/` | El contrato no fija ninguno para esta operación; la base de la URI sale de sus ejemplos (`domain-already-taken`) y de `convenciones.html` | Pendiente (P-03) |
| D-05 | 200 con el `status` del programa en los tres estados; el Core no rechaza | `SUSPENDED`: `ProgramByDomain.description`. `DECOMMISSIONED`: está en el enum de la respuesta, el contrato no dice más | Firme `SUSPENDED`; `DECOMMISSIONED` pendiente (P-01) |
| D-06 | Spring Security resource server con JWT y una lista de llamadores permitidos en `promotick.seguridad` | Capa 4 sin mTLS (ADR-013); es una dependencia nueva respecto del backend de niveles | Propuesta; claim y llave, P-02 |
| D-07 | Tolerancia de reloj 0 s en `exp` y `nbf` | Spring tolera 60 s por defecto: un token caducado hace 1 s pasaría (CA-16) | Pendiente (P-02) |
| D-08 | 401 y 403 antes de validar o buscar el dominio; 403 idéntico para dominios con y sin programa | Un servicio comprometido no debe poder sondear qué dominios existen (capa 4, «movimiento lateral interno») | Propuesta |
| D-09 | Búsqueda por igualdad exacta del dominio guardado, sin comodines ni dominio padre | Capa 2: «solo existen dominios provisionados»; el contrato no menciona comodines | Pendiente (P-05) |
| D-10 | Se ignoran `X-UIRequest`, query y `Host` | Exenta de `X-UIRequest`; única entrada `{domain}` | Propuesta (choca con T-01, C-01) |
| D-11 | Datos sintéticos sólo en `src/test/resources/` | Un Core de plataforma no arranca con programas inventados; los reales llegan con PLAT-3 | Propuesta |
| D-12 | Todos los errores con `ProblemDetail` y `correlationId`, también los de los filtros de seguridad y del firewall | `cores/CLAUDE.md`; épica T-02; si no, Spring responde con su formato y el contract test falla | Propuesta |
| D-13 | Se genera e implementa sólo `DomainsApi`; los demás tags llegan con sus historias (PLAT-3, PLAT-4, PLAT-20) | «No se crea un endpoint que no esté en el contrato» y alcance acotado | Propuesta |

---

## 4. Áreas de preocupación

### 4.1 Lo que no se puede cumplir hoy

- **N-01 · mTLS.** La capa 4 queda a medias: sólo el JWT. ADR-013 «debe decidirse antes de implementar el primer
  Core en un entorno real». No bloquea las pruebas; bloquea cualquier entorno.
- **N-02 · Token real del Gateway.** Emisor, llave y claim son desconocidos (P-02, C-02). El Core los lee de
  configuración; las pruebas usan una llave generada. CA-16 y CA-17 se prueban con la propuesta.
- **N-03 · Sin programas reales.** Hasta PLAT-3 la tabla sólo tiene datos en las pruebas: fuera de ellas, todo
  dominio da 404 (S-01, D-11).
- **N-04 · Contract test de CA-13.** Un path con segmentos de más no casa con `/domains/{domain}/program`, así que el
  validador no encuentra la operación; sólo se comprueba que el cuerpo cumple `Problem`.
- **N-05 · Observabilidad.** El destino de OpenTelemetry está pendiente (ADR-009) y T-07 no tiene dueño (P-07).

### 4.2 Supuestos sin verificar

| S | Supuesto | Situación |
|---|---|---|
| S-01…S-07 | Los del alcance (§3) | S-02 y S-05 salen del contrato; el resto, pendientes |
| S-08 | Tomcat y el firewall rechazan `%2F`, `//`, `..` y `%2E` con 400 antes del código | Comportamiento por defecto que hay que comprobar en F5; su cuerpo no es Problem sin D-12 |
| S-09 | El código del generador `spring` compila con Spring Boot 4.1 y Jackson 3 | Versión del plugin sin comprobar; se ve al principio de F4. Boot 4.1.2, Java 25 y los starters del esqueleto, comprobados el 18/11/2026 |
| S-10 | `swagger-request-validator` funciona con MockMvc de Spring Framework 7 | Sin comprobar; alternativa: validar con `OpenApiInteractionValidator` directamente |
| S-11 | `127.0.0.1` cumple el patrón y no se rechaza | Es lo que dice el contrato; si se quiere excluir, es un cambio de contrato |

### 4.3 Conflictos

| C | Conflicto | Qué manda |
|---|---|---|
| C-01 | La épica T-01 y `uirequest.html` («Headers que exige toda API interna») piden `X-UIRequest`; el contrato exime a `getProgramByDomain` (`info.description`). `cores/CLAUDE.md` («El tenant sale del `X-UIRequest`») tampoco aplica aquí | El contrato (D-10) |
| C-02 | Quién emite el token de servicio: `uirequest.html` «Bearer de Keycloak (usuario o servicio)»; `internalAuth` «JWT interno… emitido/propagado por el Gateway» | Sin resolver: P-02 |
| C-03 | `components.responses.Forbidden` dice «se requiere scope de plataforma»; esta operación autoriza por identidad del Gateway, no por scope | La descripción de la operación; el texto común del 403 no encaja |
| C-04 | `defaultCatalogId` es opcional en `ProgramByDomain` y obligatorio en `Program` | S-04: siempre se devuelve |
| C-05 | El contrato dice «la implementación Quarkus»; el piloto construye en Spring Boot | Épica C-E01, P-E01 |
| C-06 | «Path traversal… 400 en ambas capas» frente al 404 del enrutado de Spring y el 400 sin cuerpo del servidor | D-03, P-04 |
| C-07 | Bim es un solo programa con web y app y conserva «mismas URL» (portada de la referencia); el contrato da un dominio por programa y el dominio propio está pendiente (ADR-012). No figura en la tabla de conflictos de la épica (§5) | P-06 |
| C-08 | La épica T-05 (403 = recurso de otro tenant) no aplica: aquí no hay tenant en el contexto; 403 = el llamador no es el Gateway | El contrato y `gateway-autorizacion.html` |

### 4.4 Calidad del alcance

- Lo redacta la IA y nadie lo ha revisado: no está «Listo» mientras tenga P-01…P-08 abiertas.
- Los `type` de todos los CA de error son la propuesta D-04: si P-03 los cambia, cambian CA, `.feature` y tests.
- CA-04, CA-06, CA-13, CA-16 y CA-17 dependen de una pregunta y llevan `@duda` en el `.feature` y `// duda P-xx`
  en su prueba. CA-04 y CA-06 se implementan ya con D-05 y D-09 (plan F3, aprobado el 18/11/2026); si P-01 o P-05
  responden otra cosa, cambian el CA, el `.feature` y la prueba.
- P-08 no tiene cifra: no hay CA de rendimiento.

---

## 5. Pendiente para aprobar

| # | Qué | Quién |
|---|---|---|
| 1 | `DECOMMISSIONED`: 200 o 404 (P-01, D-05) | Arquitectura |
| 2 | Token del Gateway: emisor, algoritmo, llave, claim, `aud` y tolerancia (P-02, D-06, D-07) | Arquitectura |
| 3 | `type` de Problem y si se documentan en el contrato por PR (P-03, D-04) | Arquitectura |
| 4 | 400 para paths con segmentos de más (P-04, D-03) | Arquitectura |
| 5 | Coincidencia exacta; programas en provisión y dominios propios sin verificar (P-05, D-09) | Arquitectura |
| 6 | Dominio de la web y la app de Bim (P-06) | Negocio |
| 7 | T-07 en PLAT-2 o común (P-07); objetivo de latencia (P-08) | Jefe de proyecto · Arquitectura |
| 8 | Las propuestas D-02, D-06, D-08, D-10 a D-13 | Arquitectura |
| 9 | Definición de hecho del alcance (P-E09) y «hecho» sin `npm test` ni e2e (P-E13) | Jefe de proyecto |
