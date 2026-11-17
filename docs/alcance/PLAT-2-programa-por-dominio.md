# PLAT-2 · Resolver el programa al que pertenece un dominio

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-2 | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **Gateway de la plataforma** quiero **saber a qué programa pertenece el dominio por el que entró cada
> petición** para **dirigirla a su tenant y firmar su `X-UIRequest` sin fiarme de nada que mande el navegador**.

Historia de arranque (★) de la célula 1, en `core-programa`. Operación del contrato: `getProgramByDomain`
(`GET /api/v1/domains/{domain}/program`, `contratos/apis/core-programa/v0.1.0/openapi.yaml`). La IA redacta este
alcance y una persona lo revisa y aprueba (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el Gateway:** en cada petición entrante sabe el tenant, el programa, el catálogo por defecto y el
  estado del dominio, y con eso arma el `X-UIRequest`. Es la fuente de verdad que impide el *tenant spoofing*
  (contrato, descripción de `getProgramByDomain`; ADR-001 «Consecuencias»: «el registro dominio→programa del Core
  de Programa se vuelve crítico para el aislamiento»).
- **Qué consigue la aplicación cliente:** que las peticiones de su web y de su app lleguen a su programa y no a otro
  (épica §4, fila PLAT-2; Bim: «Alcance › Fuera de este sistema», «La web y la app del participante: usan la Api»).
- **Por qué ahora:** el Gateway resuelve `dominio → programa` «antes de reenviar cualquier request de cualquier otra
  API» (contrato, `info.description`). Todas las demás historias de la épica pasan por aquí; no depende de ninguna.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Dar de alta un programa, cambiar su dominio o su estado (va en PLAT-3: `createProgram`, `changeProgramStatus`).
  Aquí los programas existen como datos sintéticos de prueba (S-01).
- Dominio propio del cliente frente a subdominio de Promotick y su verificación DNS (pendiente en ADR-012).
- Lo que hace el Gateway: routing TLS/SNI y el `421` a un `Host` no registrado, normalizar el hostname, rechazar un
  programa `SUSPENDED` en el borde, fabricar y firmar el `X-UIRequest`, y el cruce de membresía (capas 1, 3 del lado
  del Gateway y 5 de `contratos/portal/guias/uirequest.html`). Su tecnología es ADR-016, pendiente.
- El mTLS entre servicios (ADR-013, pendiente): el Core comprueba el JWT de servicio, no el certificado (S-06).
- Cachés del lado del Gateway o en Redis.
- El resto de operaciones de `core-programa` (`getProgram`, banners, empresas, analítica…).
- La instrumentación OpenTelemetry y los logs JSON (épica T-07): pendiente de P-07.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | Los programas viven en la base de `core-programa`. PLAT-2 crea la tabla y la llena sólo en las pruebas; PLAT-3 escribe en esa misma tabla | Jefe de proyecto | Pendiente |
| S-02 | Un dominio pertenece a un solo programa (`createProgram` responde 409 `domain-already-taken`) y un programa tiene un solo dominio (`Program.domain` no es una lista) | Arquitectura | Confirmado por contrato; ver P-06 |
| S-03 | El dominio se busca tal cual, sin comodines: un subdominio o el dominio padre de uno registrado no resuelven | Arquitectura | Pendiente (P-05) |
| S-04 | La respuesta siempre lleva `defaultCatalogId`: es opcional en `ProgramByDomain`, pero obligatorio en `Program` | Arquitectura | Pendiente |
| S-05 | La operación no lee el `X-UIRequest`: está «exenta por diseño» (contrato, `info.description`), aunque la épica T-01 diga que toda API interna lo exige | Arquitectura | Confirmado por contrato |
| S-06 | Mientras ADR-013 esté pendiente, «identidad de servicio del Gateway» = un JWT Bearer válido cuyo llamador está en una lista permitida | Arquitectura | Pendiente (P-02) |
| S-07 | Base H2 en memoria, como dice `cores/CLAUDE.md`; PostgreSQL (ADR-002) cuando haya entorno | Desarrollo | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de §7. Salvo que el CA diga otra cosa, la petición es `GET /api/v1/domains/{domain}/program` con el token
del Gateway `tok-gateway` y `X-Correlation-Id: c0rr-p2n-01`, sin `X-UIRequest`. Los `type` son la propuesta D-04
de la especificación (P-03); `…/` es `https://apis.promotick.com/problems/`.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `bim.puntos.promotick.com` | 200 `application/json` `{"tenantId":"bim","programId":"prg_bim","defaultCatalogId":"cat_bim_main","status":"ACTIVE"}` |
| CA-02 | `el-tornillo.puntos.promotick.com` | 200 con `tenantId` `el-tornillo`, `programId` `prg_el-tornillo`, `defaultCatalogId` `cat_el-tornillo_main`, `status` `ACTIVE` |
| CA-03 | `p2n01.puntos.promotick.com` (`prg_p2n01`, `SUSPENDED`) | 200 con `programId` `prg_p2n01` y `status` `SUSPENDED`: el Core informa y el Gateway rechaza en el borde |
| CA-04 | `p2n02.puntos.promotick.com` (`prg_p2n02`, `DECOMMISSIONED`) · **duda P-01** | 200 con `programId` `prg_p2n02` y `status` `DECOMMISSIONED` |
| CA-05 | `p2n99.puntos.promotick.com`, sin programa | 404 `application/problem+json`, `type` `…/domain-not-found`, `status` 404, `correlationId` `c0rr-p2n-01`; sin `tenantId` ni `programId` |
| CA-06 | `www.bim.puntos.promotick.com` y `puntos.promotick.com` · **duda P-05** | 404 `…/domain-not-found` en los dos, como CA-05 |
| CA-07 | `bim.puntos.promotick.com` con `?programId=prg_el-tornillo`, un `X-UIRequest` de `el-tornillo` y `Host: el-tornillo.puntos.promotick.com` | 200 con el mismo cuerpo que CA-01 (`prg_bim`): la única entrada es `{domain}` |
| CA-08 | Etiqueta de 63 caracteres `a{63}.puntos.promotick.com` (`prg_p2n03`) y de 64 `a{64}.puntos.promotick.com` | 63 → 200 con `programId` `prg_p2n03`; 64 → 400 `…/invalid-domain` |
| CA-09 | Longitud total 253 `a{63}.b{63}.c{63}.d{49}.example.com` y 254 `a{63}.b{63}.c{63}.d{50}.example.com` | 253 → 404 `…/domain-not-found` (pasa la validación); 254 → 400 `…/invalid-domain` |
| CA-10 | Válidos `a.example.com`, `p2n--x.example.com`, `127.0.0.1`; no válidos `localhost`, `-p2n.example.com`, `p2n-.example.com`, `p2n_x.example.com`, `p2n..example.com`, `.p2n.example.com` | Válidos → 404 `…/domain-not-found`; no válidos → 400 `…/invalid-domain` |
| CA-11 | Sin normalizar: `BIM.puntos.promotick.com`, `bim.puntos.promotick.com.`, `bim.puntos.promotick.com:443`, `https:bim.puntos.promotick.com` | 400 `…/invalid-domain` en los cuatro; ninguno devuelve `prg_bim` |
| CA-12 | Codificados: `bim%2Epuntos.promotick.com`, `%62im.puntos.promotick.com`, `b%C3%ADm.example.com` | 400 `…/invalid-domain`, aunque los dos primeros decodifican a `bim.puntos.promotick.com` |
| CA-13 | Path con segmentos de más: `/domains/bim.puntos.promotick.com/admin/program`, `/domains/https://bim.puntos.promotick.com/program`, `/domains/bim.puntos.promotick.com%2Fx/program`, `/domains/../programs/prg_bim` · **duda P-04** | 400 `application/problem+json`; nunca 200 ni datos de un programa |
| CA-14 | `bim.puntos.promotick.com` sin `X-Correlation-Id` | 400 `…/invalid-request`, sin datos del programa |
| CA-15 | Sin `Authorization`, con `bim.puntos.promotick.com` y con `BIM.puntos.promotick.com` | 401 `…/unauthorized` en los dos: la identidad se comprueba antes que el dominio |
| CA-16 | Tokens no válidos: firmado con otra llave, caducado (`exp` = «ahora» − 1 s), de otro emisor, `Bearer p2n-no-es-un-jwt`; y el del Gateway con `exp` = «ahora» + 1 s · **duda P-02** | 401 `…/unauthorized` en los cuatro primeros; 200 `prg_bim` en el último |
| CA-17 | Token válido de otro servicio (`p2n-core-puntos`) y de un participante (`prt_sint01`), cada uno con `bim.puntos.promotick.com` y con `p2n99.puntos.promotick.com` · **duda P-02** | 403 `…/forbidden` en los cuatro, con el mismo `type`, `title` y `detail`: no revela si el dominio existe |
| CA-18 | La base de datos falla al buscar `bim.puntos.promotick.com` | 500 `…/internal-error` con `correlationId` `c0rr-p2n-01`; sin `tenantId`, `programId` ni traza de la excepción |
| CA-19 | Las respuestas de CA-01 a CA-18 | Cumplen el contrato: 200 → `ProgramByDomain` en `application/json`; errores → `Problem` en `application/problem+json` con `type`, `title`, `status` igual al código HTTP y `correlationId` cuando vino la cabecera |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de `contratos/apis/core-programa/v0.1.0/openapi.yaml` · `getProgramByDomain`, salvo que se diga otra
fuente):
- La única entrada es `{domain}`: «Al ser un GET, no lleva cuerpo de request: la única entrada es la variable de path».
- `{domain}`: `pattern` `^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$` y `maxLength`
  253; «sin esquema, puerto, path ni caracteres codificados»; lo que no lo cumple → 400. Es la capa 3 de
  `uirequest.html`: el Gateway normaliza y el Core re-valida, sin normalizar.
- 200 `ProgramByDomain`: `tenantId`, `programId` y `status` obligatorios, `defaultCatalogId` opcional; `status` ∈
  `ACTIVE`, `SUSPENDED`, `DECOMMISSIONED`. «Un programa SUSPENDED se rechaza en el borde, sin llegar a los Cores».
- 404 «Ningún programa registrado para ese dominio» (capa 2 de `uirequest.html`).
- Sólo la identidad de servicio del Gateway puede llamarla: «allowlist por identidad, no solo por red» (capa 4). El
  Gateway nunca la enruta a ningún consumidor: `("core-programa","domains")` y `getProgramByDomain` son `["SRV"]` en
  `contratos/gen-gateway-rutas.py` (`TAG_RULES`, `OP_OVERRIDES`); `contratos/portal/guias/gateway-autorizacion.html`
  «Operaciones que el Gateway NUNCA expone»: único llamador, «el propio Gateway, al fabricar el UIRequest».
- `X-Correlation-Id` obligatoria (`components.parameters.CorrelationId`); errores en RFC 9457 con `correlationId`
  (épica T-02, `API-STYLE-GUIDE.md` «Errores»). No hay `X-UIRequest` (S-05).

`a{63}` son 63 letras `a` seguidas; `d{49}`, 49 letras `d`.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Etiqueta, en el límite (CA-08) | `a{63}.puntos.promotick.com` | 200 `prg_p2n03` |
| Etiqueta, uno más (CA-08) | `a{64}.puntos.promotick.com` | 400 |
| Longitud total, en el límite (CA-09) | 253 caracteres | 404 (válido, sin programa) |
| Longitud total, uno más (CA-09) | 254 caracteres, todas las etiquetas ≤ 63 | 400 (sólo falla `maxLength`) |
| Mínimo de etiquetas (CA-10) | `a.example.com` / `localhost` | 404 / 400 (el patrón exige al menos un punto) |
| Guion (CA-10) | `p2n--x.example.com` / `-p2n.example.com`, `p2n-.example.com` | 404 / 400 |
| IPv4 (CA-10) | `127.0.0.1` | 404: el patrón la admite |
| Mayúsculas (CA-01, CA-11) | `bim.puntos.promotick.com` / `BIM.puntos.promotick.com` | 200 / 400 |
| Punto final, puerto, esquema (CA-11) | `….com.`, `….com:443`, `https:…` | 400 |
| Codificado (CA-12) | `bim%2Epuntos.promotick.com` | 400, no 200 |
| Path (CA-13) | `…/bim.puntos.promotick.com/admin/program` | 400 (propuesta D-03) |
| Estados (CA-01, CA-03, CA-04) | `ACTIVE` / `SUSPENDED` / `DECOMMISSIONED` | 200 con su `status` |
| Padre y subdominio (CA-06) | `puntos.promotick.com`, `www.bim.puntos.promotick.com` | 404 |
| Llamador (CA-15, CA-17) | Gateway / otro servicio / participante / sin token | 200 / 403 / 403 / 401 |
| Caducidad del token (CA-16) | `exp` = «ahora» − 1 s / «ahora» + 1 s | 401 / 200 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una operación servicio a servicio que sólo llama el Gateway (`["SRV"]`); no tiene pantalla ni la ve
ningún usuario. Respuestas del Core:

| Código | Cuándo | Cuerpo |
|--------|--------|--------|
| 200 | El dominio tiene programa, en cualquier estado | `ProgramByDomain` (`tenantId`, `programId`, `defaultCatalogId`, `status`) |
| 400 | `{domain}` no cumple `pattern` o `maxLength`, viene codificado o con segmentos de más | Problem `type` `…/invalid-domain` (D-04) |
| 400 | Falta `X-Correlation-Id` | Problem `type` `…/invalid-request` (D-04) |
| 401 | Sin token, o token no válido (firma, emisor, caducado) | Problem `type` `…/unauthorized` (D-04) |
| 403 | Token válido de un llamador que no es el Gateway | Problem `type` `…/forbidden` (D-04) |
| 404 | Dominio válido sin programa registrado | Problem `type` `…/domain-not-found` (D-04) |
| 500 | Error interno no manejado | Problem `type` `…/internal-error` (D-04) |

El contrato no fija ningún `type` para esta operación: los de la tabla son una propuesta (P-03).

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: `qa/casos/datos-sinteticos.md` (`prg_bim`, `prg_el-tornillo`, `prt_sint01`) y la sección «Datos
sintéticos» de `qa/casos/PLAT-2-programa-por-dominio.md`. «Ahora»: **2026-12-01T10:00:00-05:00**.

| Id | Dato | Para qué |
|----|------|----------|
| `prg_bim` | `bim.puntos.promotick.com`, `ACTIVE` (base común) | CA-01, CA-07, CA-11 a CA-18 |
| `prg_el-tornillo` | `el-tornillo.puntos.promotick.com`, `ACTIVE` (base común) | CA-02, CA-07 |
| `prg_p2n01` | `p2n01.puntos.promotick.com`, `SUSPENDED` | CA-03 |
| `prg_p2n02` | `p2n02.puntos.promotick.com`, `DECOMMISSIONED` | CA-04 |
| `prg_p2n03` | `a{63}.puntos.promotick.com`, `ACTIVE` | CA-08 |
| Sin programa | `p2n99.puntos.promotick.com`, `www.bim.puntos.promotick.com`, `puntos.promotick.com`, los válidos de CA-09 y CA-10 | CA-05, CA-06, CA-09, CA-10 |
| Tokens | `tok-gateway` y los de CA-15 a CA-17, firmados con una llave de prueba generada al arrancar | CA-15 a CA-17 |

Datos que faltan y hay que crear: los de `prg_p2n01`…`prg_p2n03` y los tokens, en el fichero de casos.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿El dominio de un programa `DECOMMISSIONED` sigue resolviendo (200 con ese `status`) o responde 404? El enum lo admite en la respuesta, pero el contrato no lo dice. Bloquea CA-04 | Arquitectura | 2026-11-24 | — |
| P-02 | Token de servicio del Gateway: ¿quién lo emite (Keycloak, según `uirequest.html`, o el Gateway, según `internalAuth`), con qué algoritmo y llave (¿JWKS?), qué claim identifica al Gateway, lleva `aud` y qué tolerancia de reloj se acepta? Bloquea CA-16 y CA-17 | Arquitectura | 2026-11-24 | — |
| P-03 | ¿Se aprueban los `type` de D-04 y se documentan en el contrato con un PR a `contratos/`? Afecta a CA-05 y CA-08 a CA-19 | Arquitectura | 2026-11-24 | — |
| P-04 | Un path con segmentos de más o una barra codificada no llega a `{domain}`: ¿400 `invalid-domain` (D-03) o vale el 404 o 400 que dan el enrutado y el servidor? Bloquea CA-13 | Arquitectura | 2026-11-24 | — |
| P-05 | ¿Coincidencia exacta y sin comodines (S-03)? ¿Resuelve el dominio de un programa en `PROVISIONING` o `FAILED`, o uno propio aún sin verificar (`DomainConfig.verified` = false, ADR-012)? Bloquea CA-06 | Arquitectura | 2026-11-24 | — |
| P-06 | ¿Con qué dominio entran la web y la app de Bim? Bim conserva «mismas URL» (portada de la referencia) y el contrato da un dominio por programa (S-02) | Negocio | 2026-11-24 | — |
| P-07 | ¿La épica T-07 (OpenTelemetry y logs JSON con `correlationId`) entra en PLAT-2 o en una tarea común a los tres Cores? | Jefe de proyecto | 2026-11-24 | — |
| P-08 | El Gateway la llama en cada petición: ¿hay un objetivo de latencia o de carga? Sin cifra no se escribe un CA | Arquitectura | 2026-11-24 | — |

También aplican las de la épica: P-E01 (Spring Boot o Quarkus, C-E01), P-E09 (definición de hecho del alcance),
P-E10 (clave de Jira) y P-E13 (qué es «hecho» sin `npm test` ni e2e).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | `contratos/apis/core-programa/v0.1.0/openapi.yaml` · `getProgramByDomain` |
| ADR | `contratos/adrs/ADR-001.md`, `ADR-004.md`; afectan: `ADR-012.md`, `ADR-013.md`, `ADR-016.md` |
| Guías del portal | `contratos/portal/guias/uirequest.html` (cinco capas), `gateway-autorizacion.html`, `convenciones.html` |
| Aplicación de referencia | `docs/referencia/bim-beneficios-arquitectura-v2.html` · «Alcance › Fuera de este sistema», «Contratos de integración» |
| Especificación y plan | [`docs/specs/programa-por-dominio/spec.md`](../specs/programa-por-dominio/spec.md), [`plan.md`](../specs/programa-por-dominio/plan.md) |
| Escenarios Gherkin | [`qa/casos/PLAT-2-programa-por-dominio.feature`](../../qa/casos/PLAT-2-programa-por-dominio.feature) |
| Casos de la historia | [`qa/casos/PLAT-2-programa-por-dominio.md`](../../qa/casos/PLAT-2-programa-por-dominio.md) |
| Historia en Jira | `PLAT-2` (provisional, P-E10) |
| Pull request | pendiente |
