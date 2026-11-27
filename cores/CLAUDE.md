# cores · implementación de los Cores (Spring Boot 4.1 · Java 25)
<!-- Capa de carpeta. Todavía no hay ningún Core: la carpeta se llena con las historias de arranque (PLAT-2, PLAT-7,
     PLAT-15). Entre paréntesis, de dónde sale cada regla: «backend» es el backend de niveles retirado
     (`git show d79c2cf:backend/CLAUDE.md`), «contrato» son los contratos de la raíz (`../apis/`,
     `../docs/contract-testing.md`) y «propuesta» es lo que falta aprobar. -->
## Dónde va cada cosa
- Un proyecto Maven por Core, con el nombre de su contrato y su propio `./mvnw`: `core-programa/`, `core-puntos/`,
  `core-catalogo/`, `participantes-membresias/`. (propuesta; nombres de `../apis/`)
- Spring Boot 4.1.2 y Java 25, como el backend de niveles. (decisión del 17/11/2026; `git show d79c2cf:backend/pom.xml`)
- Paquete raíz `com.promotick.plataforma.<core>`: `programa`, `puntos`, `catalogo`, `participantes`. (propuesta;
  el backend usaba `com.promotick.piloto.niveles`)
- El plan de cada historia (`../docs/specs/<modulo>/plan.md`) dice qué crea y en qué orden. Sin plan aprobado no
  se crea un Core.
## Contract-first
- La interfaz HTTP y sus modelos se generan desde el contrato con `openapi-generator-maven-plugin` (generador
  `spring`, sólo interfaces), leyendo `../../apis/<api>/v0.1.0/openapi.yaml`, y el controlador la
  implementa: si el contrato cambia y el código no, el build falla. No se crea un endpoint que no esté en el
  contrato. (contrato `../docs/contract-testing.md` «Red 1», escrito para Quarkus; adaptado a Spring: propuesta)
- Contract test: las pruebas de la API validan cada respuesta contra el schema del contrato (p. ej.
  `swagger-request-validator`). (`contract-testing.md` «Red 2»: propuesta)
- Si un contract test falla, se corrige el código. El contrato sólo cambia por PR, con el flujo «Cambiar un
  contrato» de `../CLAUDE.md` y el checklist de `../.github/PULL_REQUEST_TEMPLATE.md`. (`contract-testing.md`
  «Regla de oro»)
- Las versiones del plugin y de las librerías las fija el plan; ninguna está comprobada todavía.
## Capas (las del backend de niveles)
- Un paquete por Core con cuatro capas: `api` → `aplicacion` → `dominio` y `persistencia`. (backend)
- `dominio`: reglas de negocio en Java puro (enum, record), sin Spring ni JPA. (backend)
- `aplicacion`: un `@Service` por caso de uso; usa repositorios y dominio y devuelve un record propio, no la
  entidad. (backend)
- `api`: el controlador implementa la interfaz generada, sólo llama al servicio y traduce su record al modelo
  generado; nunca toca repositorios ni devuelve entidades. (backend; la interfaz generada: propuesta)
- `persistencia`: entidades sin setters, constructor `protected` vacío «Para JPA», `@Table`/`@Column` en
  snake_case, enums `EnumType.STRING`; repositorios `JpaRepository`. (backend)
- Lo propio, en español: `<Caso>Service`, `<Situación>Exception`; lo generado desde el contrato queda en inglés.
  (backend; contrato)
## Reglas
- Inyección por constructor con campos `final`; sin `@Autowired`. (backend)
- «Ahora» sale del `Clock` inyectado, nunca de `Instant.now()` sin reloj; en pruebas, el instante de
  `../qa/casos/datos-sinteticos.md`. (backend)
- Lecturas con `@Transactional(readOnly = true)` y `spring.jpa.open-in-view=false`. (backend)
- En las operaciones que declaran `X-UIRequest`, el tenant sale de ahí, validado (firma ES256, `aud` = este Core,
  `exp`, `jti`); nunca de un parámetro. Otro tenant → 403; no existe en el tenant → 404. Las exentas
  (`getProgramByDomain` y la Consola en core-programa) se autorizan por la identidad del llamador. (épica T-01, T-05)
- Lo que las tres historias de arranque resuelven distinto (`type` de los errores, filtro o interceptor, orden de
  las comprobaciones, ámbito de la `Idempotency-Key`) se decide una vez para todos los Cores (épica P-E23); hasta
  entonces, cada Core sigue su spec y no copia la solución de otro sin decirlo.
- Errores en RFC 9457 (`ProblemDetail`) con el `type` que fija el contrato y la extensión `correlationId`; 422
  para reglas de negocio, 409 para duplicados o idempotencia. Sustituye al `ErrorDto` del backend. (épica T-02)
- Creación con efecto económico o de alta: `Idempotency-Key`; misma clave y mismo cuerpo → 200 con el resultado
  original; otro cuerpo → 409. (épica T-03)
- Configuración propia bajo `promotick.*`, en un record `@ConfigurationProperties`. (backend)
- Base de datos: H2 en memoria, como el backend de niveles; PostgreSQL compartido (ADR-002) cuando haya entorno.
  (propuesta: cada plan lo confirma)
- Sólo datos sintéticos; ninguna llave ni secreto en el repositorio: la llave ES256 de las pruebas se genera al
  arrancarlas. (`../../claude-promotick/base/CLAUDE.md`)
## Pruebas
- `./mvnw test` desde la carpeta del Core, una sola pasada. Nombres y etiquetas: `../.claude/rules/pruebas.md`.
