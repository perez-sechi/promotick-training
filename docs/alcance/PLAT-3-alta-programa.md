# PLAT-3 · Dar de alta, consultar y suspender el programa de una aplicación cliente

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-3 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **ejecutivo de Promotick** quiero **dar de alta el programa de una aplicación cliente con su dominio, consultarlo
> y suspenderlo o darlo de baja** para **que la aplicación cliente tenga su tenant en la plataforma sin desplegar nada y
> que deje de atender cuando el negocio lo decida, sin perder datos**.

**Fuentes:** `contratos/apis/core-programa/v0.1.0/openapi.yaml` (`createProgram`, `getProgram`, `listPrograms`,
`changeProgramStatus`), ADR-001, ADR-006, ADR-012, ADR-014, ADR-018, las guías `convenciones.html` y
`gateway-autorizacion.html`, y la aplicación de referencia («Alcance», «Contratos de integración», «Lo que falta»).
Borrador propuesto por la IA: lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el ejecutivo de Promotick:** desde la Consola de Programas registra el tenant (nombre, slug, línea de
  producto y dominio) en una operación síncrona; la provisión lenta (Keycloak, DNS, caché) sigue en segundo plano
  (`createProgram`: «levantar una web en segundos»). Puede listar los programas, ver uno y suspenderlo o darlo de baja.
- **Qué consigue la aplicación cliente:** un `programId` con su dominio y su catálogo por defecto, que es lo que el
  Gateway necesita para resolver sus peticiones (PLAT-2, ADR-001). En Bim: «Ser un programa con su dominio y su
  catálogo por defecto» (épica §4).
- **Por qué ahora:** es la primera historia del orden de la épica y PLAT-4 y PLAT-5 dependen de ella. Si entra en la
  primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Resolver el programa de un dominio (`getProgramByDomain`) y el rechazo en el borde de un programa `SUSPENDED`: PLAT-2.
- La provisión asíncrona (client y group en Keycloak, DNS, precalentar Redis) y el paso de `provisioningStatus` a
  `READY` o `FAILED`: lo hace el Provisioning Consumer, que no tiene historia en la épica (P-10).
- Crear el catálogo por defecto: es `createCatalog` de core-catalogo, que invoca la provisión (P-02).
- Dominio propio del cliente (`mode: CUSTOM`) con verificación DNS: sub-decisión pendiente de ADR-012 (P-04).
- Branding, tipografía, módulos, banners y mailings: viven en el catálogo (ADR-018) y la épica no los incluye (§1).
- Settings del programa (`listSettings`, `updateSetting`) y reportes de visitas: fuera de la épica (§1) y PLAT-20.
- Empresas y operadores del programa: PLAT-4. Editar nombre o dominio de un programa: no hay operación en el contrato.
- La Consola de Programas (su pantalla) y la autenticación con Microsoft Entra ID del ejecutivo (ADR-012).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | El `id` es `prg_` + `slug` y el `tenantId` del `X-UIRequest` es el `slug`, como en los ejemplos del contrato (`el-tornillo` → `prg_el-tornillo`) y en `datos-sinteticos.md` (`bim` → `prg_bim`) | Arquitectura | Pendiente |
| S-02 | La respuesta es exactamente el schema `Program`: el «branding básico y módulos» que aún nombran las descripciones de `createProgram` y `getProgram` quedaron en el catálogo con ADR-018 | Arquitectura | Pendiente |
| S-03 | Un `slug` repetido responde 409 con el mismo `type` que el dominio (`domain-already-taken`): así se lee la descripción del 409 | Arquitectura | Pendiente |
| S-04 | Falta de un header obligatorio, `Idempotency-Key` que no es UUID o un valor fuera del schema → 400 (`BadRequest`, validación sintáctica) | Arquitectura | Pendiente |
| S-05 | El `correlationId` del Problem es el `X-Correlation-Id` recibido (T-02, T-07) | Arquitectura | Pendiente |
| S-06 | Las fechas salen del `Clock` y van en UTC con zona: «ahora» → `createdAt` `2026-12-01T15:00:00Z` (C-E11) | Desarrollo | Pendiente |
| S-07 | `createProgram`, `listPrograms` y `changeProgramStatus` no llevan `X-UIRequest` (exentas por diseño, `info` del contrato): el Core sólo exige el Bearer con scope de plataforma | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7. «Ahora» = 2026-12-01T10:00:00-05:00. «Token Consola» = Bearer con scope de plataforma.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | Token Consola, clave K1, `{name: "Programa Sintético P3N01", slug: "p3n01", productLine: SAAS, domain: {mode: SUBDOMAIN, value: "p3n01.puntos.promotick.com"}}` | 201, `Location` `/api/v1/programs/prg_p3n01`, cuerpo `id` `prg_p3n01`, `slug`, `name`, `productLine` `SAAS`, `domain`, `provisioningStatus` `PROVISIONING`, `createdAt` `2026-12-01T15:00:00Z`; `status` y `defaultCatalogId` según P-01 y P-02 |
| CA-02 | Tras CA-01 | Se publica un solo `program.provisioned.v1` del programa `prg_p3n01` (payload: P-10) |
| CA-03 | Repetir CA-01 con K1 y el mismo cuerpo | 200 con el mismo `Program` de CA-01; no se crea otro programa ni se publica otro evento (T-03) |
| CA-04 | K1 con `name` "Programa Sintético P3N01 bis" | 409, Problem; el programa de CA-01 no cambia |
| CA-05 | Clave K2, `slug` `p3n04`, dominio `bim.puntos.promotick.com` (de `prg_bim`) | 409, `type` `…/problems/domain-already-taken`; no se crea `prg_p3n04` |
| CA-06 | Clave K3, `slug` `bim`, dominio `p3n04.puntos.promotick.com` | 409 (S-03); no se crea programa |
| CA-07 | `slug` `p3-n05` / `p3--n05` / `P3N05` / `-p3n05` (claves distintas, dominio libre) | 201 / 400 / 400 / 400 (`pattern` `^[a-z0-9]+(-[a-z0-9]+)*$`) |
| CA-08 | Cuerpo sin `domain`; `productLine` `PREMIUM`; sin `Idempotency-Key` | 400 en los tres, Problem; no se crea programa (S-04) |
| CA-09 | Bearer sin scope de plataforma (canal `ADMIN_SAAS`) hace CA-01, `listPrograms` o `changeProgramStatus` | 403, Problem; nada cambia (`Forbidden`: «se requiere scope de plataforma»; matriz: sólo Consola) |
| CA-10 | Sin `Authorization`, o con un Bearer de firma no válida | 401, Problem (qué valida el Core del Bearer: P-07) |
| CA-11 | `X-UIRequest` de `prg_bim` (canal `WEB`), `GET /programs/prg_bim` | 200 con el `Program` de `prg_bim`: dominio `bim.puntos.promotick.com`, `defaultCatalogId` `cat_bim_main`, `status` `ACTIVE` |
| CA-12 | El mismo `X-UIRequest` de CA-11, `GET /programs/prg_el-tornillo` | 403, Problem, sin datos de `prg_el-tornillo` (T-05) |
| CA-13 | `GET /programs/prg_bim` con `X-UIRequest` de firma no válida, con `aud` `core-puntos` o con `exp` = ahora − 1 s | 401, Problem (T-01) |
| CA-14 | `GET /programs/prg_p3n99` (no existe) | 404, Problem. Desde qué canal y con qué `X-UIRequest`: P-08 |
| CA-15 | Token Consola, `GET /programs?status=SUSPENDED` con los cuatro programas existentes de la sección 7 | 200, `items` = [`prg_p3n02`], `page` 0, `size` 20, `totalItems` 1, `totalPages` 1 |
| CA-16 | `GET /programs?status=DECOMMISSIONED&productLine=SAAS` | 200, `items` = [`prg_p3n03`], `totalItems` 1 |
| CA-17 | `GET /programs?size=1` con los mismos cuatro programas | 200, un `item`, `size` 1, `totalItems` 4, `totalPages` 4 (orden: P-11) |
| CA-18 | `size` 100 / 101 / 0; `page` -1 | 200 / 400 / 400 / 400 (T-04) |
| CA-19 | Token Consola, `PATCH /programs/prg_p3n01/status` `{status: SUSPENDED, reason: "Suspensión sintética P3"}` | 200, `Program` con `status` `SUSPENDED`, `updatedAt` `2026-12-01T15:00:00Z`; `domain`, `slug` y `defaultCatalogId` sin cambios |
| CA-20 | Tras CA-19 | `GET /programs?status=SUSPENDED` incluye `prg_p3n01`, y `getProgramByDomain` de `p3n01.puntos.promotick.com` devuelve `status` `SUSPENDED` (PLAT-2): no se borra nada |
| CA-21 | `prg_p3n02` (`SUSPENDED`) → `{status: ACTIVE, reason: "Reactivación sintética P3"}` | 200, `status` `ACTIVE` |
| CA-22 | `prg_p3n03` (`DECOMMISSIONED`) → `ACTIVE`; `prg_bim` (`ACTIVE`) → `ACTIVE` | Pendiente de P-03 (el contrato no define transiciones ni tiene 422) |
| CA-23 | Cambio de estado sin `reason`; con `status` `PAUSED` | 400, Problem; el estado no cambia |
| CA-24 | `PATCH /programs/prg_p3n99/status` | 404, Problem |
| CA-25 | La base de datos falla durante CA-01 o CA-19 | 500, Problem con `correlationId`; no queda programa creado ni estado cambiado, y no se publica evento |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (del contrato salvo donde se indica):
- El alta valida y persiste; la provisión va por `program.provisioned.v1` y su avance en `provisioningStatus`
  (`PROVISIONING`, `READY`, `FAILED`). No dispara ningún despliegue (`createProgram`).
- `slug` único con `pattern` `^[a-z0-9]+(-[a-z0-9]+)*$`; dominio único: el registro dominio → programa es crítico para
  el aislamiento (ADR-001). El dominio es `SUBDOMAIN` (de Promotick) o `CUSTOM` (pendiente en ADR-012).
- `productLine` `SAAS` o `BESPOKE`: «el Core trata ambos igual; el campo existe para reporting y para que la Consola
  liste solo su línea» (schema `ProductLine`, ADR-014).
- El programa es la cáscara del tenant: dominio, estado, línea de producto, Empresa dueña y `defaultCatalogId`
  (ADR-018); programa y catálogo son Cores distintos (ADR-006).
- Suspender bloquea el acceso de sus participantes en el Gateway «sin borrar ningún dato» (`changeProgramStatus`);
  `reason` es obligatorio (auditoría).
- Alta, listado y cambio de estado: sólo Consola (`gateway-autorizacion.html`), operada por ejecutivos internos con
  Entra ID (ADR-012). `getProgram`: participante, Admin, Admin SaaS y Consola, con `X-UIRequest` (T-01).
- Idempotencia T-03, errores T-02, paginación T-04, aislamiento T-05.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Slug válido mínimo con guion | `p3-n05` | 201 |
| Slug con guion doble, mayúscula o guion inicial | `p3--n05`, `P3N05`, `-p3n05` | 400 |
| Dominio libre / tomado | `p3n01.puntos.promotick.com` / `bim.puntos.promotick.com` | 201 / 409 `domain-already-taken` |
| Mayúsculas en el dominio | `BIM.puntos.promotick.com` | P-05 |
| Misma clave, mismo cuerpo / otro cuerpo | K1 | 200 original / 409 |
| Tamaño de página | 1 y 100 / 0 y 101 | 200 / 400 |
| Estado | `ACTIVE` → `SUSPENDED` → `ACTIVE` | 200 en los dos pasos |
| Estado | `DECOMMISSIONED` → `ACTIVE`; mismo estado | P-03 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: PLAT-3 es una capacidad del Core de Programa sin pantalla; la Consola que la usa está fuera de la épica
(§0). Lo observable son las respuestas del Core:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 201 | Alta nueva | `Program` y header `Location` |
| 200 | Repetición idempotente del alta; `getProgram`; `listPrograms`; cambio de estado | `Program` o `ProgramPage` |
| 400 | Cuerpo, header o parámetro fuera del schema | Problem (el contrato no nombra el `type`, P-06) |
| 401 | Sin Bearer, Bearer o `X-UIRequest` no válidos | Problem |
| 403 | Sin scope de plataforma; programa de otro tenant | Problem |
| 404 | Programa inexistente | Problem |
| 409 | Slug o dominio ya registrados; clave reutilizada con otro cuerpo | Problem, `type` `…/domain-already-taken` en el dominio |
| 500 | Fallo interno | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base: `qa/casos/datos-sinteticos.md` («ahora» 2026-12-01T10:00:00-05:00; `prg_bim` y `prg_el-tornillo`, `ACTIVE`).
Propios de PLAT-3 (dominios inexistentes, todo inventado):

| Id | Slug · dominio | Línea | Estado inicial | Para qué |
|----|----------------|-------|----------------|----------|
| `prg_p3n01` | `p3n01` · `p3n01.puntos.promotick.com` | `SAAS` | no existe en CA-01 a CA-04; `ACTIVE` en CA-19 y CA-20 | CA-01 a CA-04, CA-19, CA-20 |
| `prg_p3n02` | `p3n02` · `p3n02.puntos.promotick.com` | `BESPOKE` | `SUSPENDED` | CA-15, CA-21 |
| `prg_p3n03` | `p3n03` · `p3n03.puntos.promotick.com` | `SAAS` | `DECOMMISSIONED` | CA-16, CA-22 |
| `prg_p3n99` | — | — | no existe | CA-14, CA-24 |

- Claves de idempotencia: K1 `00000000-0000-4000-8000-000000000301`, K2 `…0302`, K3 `…0303` (UUID inventados).
- Tokens: «token Consola» de `usr_int_p3n01` (scope de plataforma) y un Bearer `ADMIN_SAAS` sin ese scope, firmados
  con una llave de prueba generada al arrancar; nunca llaves reales.
- La línea de producto de `prg_bim` y `prg_el-tornillo` no está en la base (P-12): CA-15 a CA-17 no dependen de ella.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Con qué `status` nace un programa: `ACTIVE` desde el alta o sólo cuando la provisión llega a `READY`? | Negocio | 2026-11-24 | — |
| P-02 | `Program.defaultCatalogId` es obligatorio, pero `ProgramCreate` no lo trae y el catálogo lo crea la provisión (`createCatalog`). ¿Qué valor lleva el 201 (¿`cat_<slug>_main`?) y quién crea ese catálogo? | Arquitectura | 2026-11-24 | — |
| P-03 | ¿Qué transiciones de estado se admiten? ¿`DECOMMISSIONED` es final? ¿Qué responde un cambio no permitido (el contrato no tiene 422) y repetir el estado actual? | Negocio | 2026-11-24 | — |
| P-04 | Mientras ADR-012 no decida el dominio propio, ¿`createProgram` acepta `mode: CUSTOM` (201 con `verified: false`) o lo rechaza, y con qué código? | Arquitectura | 2026-11-24 | — |
| P-05 | ¿El Core valida `domain.value` (hostname RFC 1123 como en `getProgramByDomain`; en `SUBDOMAIN`, bajo `puntos.promotick.com`)? ¿Compara sin distinguir mayúsculas? | Arquitectura | 2026-11-24 | — |
| P-06 | ¿Qué `type` llevan el 409 por slug y los 400, 401, 403, 404 y 500? El contrato sólo nombra `domain-already-taken` | Arquitectura | 2026-11-24 | — |
| P-07 | ¿Cómo se llama el scope de plataforma y qué valida el Core del Bearer (emisor, firma, audiencia)? | Arquitectura | 2026-11-24 | — |
| P-08 | `getProgram` exige `X-UIRequest`: ¿con qué `programId` llega desde la Consola, que ve todos los programas? Un `programId` inexistente pedido desde otro tenant, ¿403 o 404? | Arquitectura | 2026-11-24 | — |
| P-09 | `createProgram` acepta `ownerCompanyId`, pero `createCompany` exige un programa existente y ninguna operación asigna la Empresa dueña después. ¿Cómo se registra la dueña? (afecta a PLAT-4) | Arquitectura | 2026-11-24 | — |
| P-10 | ¿Qué payload tiene `program.provisioned.v1` y quién pasa `provisioningStatus` a `READY` o `FAILED`? No hay historia para el Provisioning Consumer | Arquitectura | 2026-11-24 | — |
| P-11 | ¿En qué orden devuelve `listPrograms` los programas? ¿El slug y el dominio de un programa `DECOMMISSIONED` quedan libres para otro? | Negocio | 2026-11-24 | — |
| P-12 | ¿Qué `productLine` y qué dominio tiene el programa de Bim? Su ruta pública está «por decidir» («Lo que falta › Decisiones del corte») | Negocio | 2026-11-24 | — |

De la épica le tocan P-E01 (stack), P-E09 (definición de hecho), P-E10 (claves), P-E11 (primera entrega) y P-E13;
conflictos C-E01 y C-E11. Hueco de la épica: dominio propio frente a subdominio de Promotick (P-04).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Mapa de la épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | [`core-programa/v0.1.0/openapi.yaml`](../../contratos/apis/core-programa/v0.1.0/openapi.yaml): `createProgram`, `getProgram`, `listPrograms`, `changeProgramStatus` |
| ADR | [ADR-001](../../contratos/adrs/ADR-001.md), [ADR-006](../../contratos/adrs/ADR-006.md), [ADR-012](../../contratos/adrs/ADR-012.md), [ADR-014](../../contratos/adrs/ADR-014.md), [ADR-018](../../contratos/adrs/ADR-018.md) |
| Guías | [`convenciones.html`](../../contratos/portal/guias/convenciones.html), [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html), [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance) «Alcance», «Contratos de integración», «Lo que falta» |
| Datos sintéticos | [`qa/casos/datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-3-alta-programa.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-3-alta-programa.md` |
| Historia en Jira | `PLAT-3` (provisional) |
| Pull request | pendiente |
