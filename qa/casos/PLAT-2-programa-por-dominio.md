# PLAT-2 · Resolver el programa al que pertenece un dominio

Épica: PLAT-1 (★ célula 1). Core: `core-programa` · `getProgramByDomain` (`GET /api/v1/domains/{domain}/program`,
`apis/core-programa/v0.1.0/openapi.yaml`). Alcance: `docs/alcance/PLAT-2-programa-por-dominio.md`.
Spec y plan: `docs/specs/programa-por-dominio/`. Escenarios: `qa/casos/PLAT-2-programa-por-dominio.feature`.

> Como Gateway de la plataforma quiero saber a qué programa pertenece el dominio por el que entró cada petición
> para dirigirla a su tenant y firmar su `X-UIRequest` sin fiarme de nada que mande el navegador.

**Estado:** borrador, pendiente de revisión de QA. Las pruebas de la columna «Tests» existen (27/11/2026), salvo las
marcadas «pendiente», y están en verde. Los nombres siguen `.claude/rules/pruebas.md` (`@Tag("PLAT-2")`, sin cero delante, y
`@DisplayName("CA-xx · …")`). Las pruebas de CA-04 y CA-06 usan la propuesta (D-05, D-09) y llevan `// duda P-xx`.
«Ahora»: **2026-12-01T10:00:00-05:00**. Salvo que se diga otra cosa, cada petición lleva `tok-gateway` y
`X-Correlation-Id: c0rr-p2n-01`, sin `X-UIRequest`. `…/` es `https://apis.promotick.com/problems/` (propuesta D-04,
pregunta P-03 del alcance). Las pruebas de la API validan además la respuesta contra el contrato (CA-19).

| CA | Criterio | Datos | Esperado | Tests |
|----|----------|-------|----------|-------|
| CA-01 | Un dominio registrado resuelve a su programa, sin `X-UIRequest` | `bim.puntos.promotick.com` | 200 `{"tenantId":"bim","programId":"prg_bim","defaultCatalogId":"cat_bim_main","status":"ACTIVE"}` | `ResolverProgramaPorDominioServiceTest` «CA-01 · bim.puntos.promotick.com resuelve a prg_bim, bim, cat_bim_main y ACTIVE»; `ProgramaPorDominioApiTest` «CA-01 · el dominio de bim da 200 con su ProgramByDomain y sin X-UIRequest» |
| CA-02 | Cada dominio resuelve a su programa y no a otro | `el-tornillo.puntos.promotick.com` | 200 `prg_el-tornillo`, `el-tornillo`, `cat_el-tornillo_main`, `ACTIVE` | `ResolverProgramaPorDominioServiceTest` «CA-02 · el-tornillo.puntos.promotick.com resuelve a su programa y no a prg_bim»; `ProgramaPorDominioApiTest` «CA-02 · el dominio de el-tornillo da 200 con prg_el-tornillo» |
| CA-03 | Un programa `SUSPENDED` se resuelve con su estado | `p2n01.puntos.promotick.com` | 200 `prg_p2n01`, `SUSPENDED` | `ResolverProgramaPorDominioServiceTest` «CA-03 · un programa SUSPENDED se resuelve con su estado»; `ProgramaPorDominioApiTest` «CA-03 · un programa SUSPENDED da 200 con status SUSPENDED» |
| CA-04 | Un programa `DECOMMISSIONED` se resuelve con su estado · **duda P-01** | `p2n02.puntos.promotick.com` | 200 `prg_p2n02`, `DECOMMISSIONED` | `ResolverProgramaPorDominioServiceTest` «CA-04 · un programa DECOMMISSIONED se resuelve con su estado»; `ProgramaPorDominioApiTest` «CA-04 · un programa DECOMMISSIONED da 200 con status DECOMMISSIONED» |
| CA-05 | Un dominio válido sin programa da 404 | `p2n99.puntos.promotick.com` | 404 `problem+json`, `…/domain-not-found`, `correlationId` `c0rr-p2n-01`, sin `tenantId` ni `programId` | `ResolverProgramaPorDominioServiceTest` «CA-05 · un dominio sin programa lanza DominioSinProgramaException»; `ProgramaPorDominioApiTest` «CA-05 · un dominio sin programa da 404 domain-not-found con correlationId» |
| CA-06 | El padre y un subdominio de un dominio registrado no resuelven · **duda P-05** | `www.bim.puntos.promotick.com`, `puntos.promotick.com` | 404 `…/domain-not-found` | `ResolverProgramaPorDominioServiceTest` «CA-06 · el dominio padre y un subdominio no resuelven»; `ProgramaPorDominioApiTest` «CA-06 · el dominio padre y un subdominio dan 404» |
| CA-07 | La única entrada es `{domain}` | `bim.puntos.promotick.com?programId=prg_el-tornillo`, `X-UIRequest` de `el-tornillo`, `Host: el-tornillo.puntos.promotick.com` | 200 igual que CA-01 | `ProgramaPorDominioApiTest` «CA-07 · ni la query, ni X-UIRequest, ni Host cambian el programa» |
| CA-08 | Una etiqueta admite hasta 63 caracteres | `a{63}.puntos.promotick.com`, `a{64}.puntos.promotick.com` | 200 `prg_p2n03`; 400 `…/invalid-domain` | `DominioTest` «CA-08 · una etiqueta de 63 caracteres es válida y una de 64 no»; `ResolverProgramaPorDominioServiceTest` «CA-08 · un dominio con una etiqueta de 63 caracteres resuelve a prg_p2n03»; `ProgramaPorDominioApiTest` «CA-08 · etiqueta de 63 da 200 y de 64 da 400 invalid-domain» |
| CA-09 | El dominio admite hasta 253 caracteres | `D253`, `D254` | 404 `…/domain-not-found`; 400 `…/invalid-domain` | `DominioTest` «CA-09 · 253 caracteres es válido y 254 no, aunque cada etiqueta cumpla»; `ProgramaPorDominioApiTest` «CA-09 · 253 caracteres da 404 y 254 da 400» |
| CA-10 | La forma del hostname decide si es válido | Válidos y no válidos de «Datos sintéticos» | Válidos 404; no válidos 400 `…/invalid-domain` | `DominioTest` «CA-10 · la forma del hostname decide si es válido»; `ProgramaPorDominioApiTest` «CA-10 · la forma del hostname da 404 o 400» |
| CA-11 | El Core no normaliza | `BIM.puntos.promotick.com`, `bim.puntos.promotick.com.`, `bim.puntos.promotick.com:443`, `https:bim.puntos.promotick.com` | 400 `…/invalid-domain`, sin `programId` | `DominioTest` «CA-11 · mayúsculas, punto final, puerto y esquema no son válidos»; `ProgramaPorDominioApiTest` «CA-11 · un dominio sin normalizar da 400 y nunca prg_bim» |
| CA-12 | Un dominio codificado se rechaza | `bim%2Epuntos.promotick.com`, `%62im.puntos.promotick.com`, `b%C3%ADm.example.com` | 400 `…/invalid-domain`, sin `programId` | `DominioTest` «CA-12 · un dominio con % no es válido»; `ProgramaPorDominioApiTest` «CA-12 · un dominio codificado da 400 aunque decodifique a uno registrado»; `ProgramaPorDominioServidorTest` «CA-12 · bim%2Epuntos.promotick.com da 400 problem+json por el servidor real» (pendiente) |
| CA-13 | Un path con segmentos de más no llega a ningún programa · **duda P-04** | Los cuatro paths de «Datos sintéticos» | 400 `problem+json`, sin `programId` | `ProgramaPorDominioApiTest` «CA-13 · un path con segmentos de más da 400 sin datos»; `ProgramaPorDominioServidorTest` «CA-13 · los cuatro paths con segmentos de más dan 400 problem+json por el servidor real» (pendiente) |
| CA-14 | Sin `X-Correlation-Id` la petición está mal formada | `bim.puntos.promotick.com`, sin la cabecera | 400 `…/invalid-request`, sin `programId` | `ProgramaPorDominioApiTest` «CA-14 · sin X-Correlation-Id da 400 invalid-request» |
| CA-15 | Sin token da 401 antes de mirar el dominio | Sin `Authorization`; `bim.puntos.promotick.com` y `BIM.puntos.promotick.com` | 401 `…/unauthorized` en los dos | `ProgramaPorDominioSeguridadTest` «CA-15 · sin Authorization da 401 unauthorized, también con un dominio no válido» |
| CA-16 | Un token no válido da 401 · **duda P-02** | `tok-otra-llave`, `tok-gateway-caducado`, `tok-otro-emisor`, `tok-mal-formado`; `tok-gateway-al-limite` | 401 `…/unauthorized` los cuatro; 200 el último | `ProgramaPorDominioSeguridadTest` «CA-16 · otra llave, caducado, otro emisor o mal formado dan 401»; «CA-16 · el token del Gateway que caduca en 1 s todavía da 200» |
| CA-17 | Sólo el Gateway; el 403 no revela si el dominio existe · **duda P-02** | `tok-core-puntos` y `tok-participante`, con `bim.puntos.promotick.com` y `p2n99.puntos.promotick.com` | 403 `…/forbidden`, mismos `type`, `title` y `detail` | `ProgramaPorDominioSeguridadTest` «CA-17 · otro servicio o un participante dan 403 con el mismo cuerpo, exista o no el dominio»; `ProgramaPorDominioSeguridadTest` «CA-17 · un token con el sub del Gateway pero otro llamador en azp da 403» (`@regresion`, PLAT-22) |
| CA-18 | Un fallo interno no devuelve datos ni traza | `ProgramaRepository` lanza `DataAccessResourceFailureException` | 500 `…/internal-error`, `correlationId` `c0rr-p2n-01`, sin `programId` ni mensaje de la excepción | `ProgramaPorDominioFalloTest` «CA-18 · si la base falla da 500 internal-error sin datos ni traza» |
| CA-19 | Toda respuesta cumple el contrato | Las de CA-01 a CA-18 | 200 `ProgramByDomain` en `application/json`; errores `Problem` en `application/problem+json`, `status` = código HTTP | Validación con `ContratoPrograma` en cada prueba de `ProgramaPorDominioApiTest`, `…SeguridadTest`, `…FalloTest` (`…ServidorTest`, pendiente) |

### Regresión

| Bug | CA | Defecto | Prueba |
|---|---|---|---|
| PLAT-22 | CA-17 | el sub del Gateway no basta si el llamador es otro | `ProgramaPorDominioSeguridadTest` «CA-17 · un token con el sub del Gateway pero otro llamador en azp da 403» |

## Datos sintéticos

Todo es inventado (`../../../claude-promotick/base/CLAUDE.md`). Se suman a los de `qa/casos/datos-sinteticos.md` (`prg_bim`,
`prg_el-tornillo`, `prt_sint01`) sin chocar con ellos: el prefijo `p2n` es de esta historia. Viven sólo en
`cores/core-programa/src/test/resources/import.sql` (D-11), cargados en H2: las pruebas del servicio y de la API los
leen de ahí, sin dobles; el único doble es el de CA-18. `a{63}` son 63 letras `a` seguidas.

### Programas

| tenantId | programId | Dominio | Catálogo por defecto | Estado | Para qué |
|---|---|---|---|---|---|
| `bim` | `prg_bim` | `bim.puntos.promotick.com` | `cat_bim_main` | `ACTIVE` | Base común · CA-01, CA-07, CA-11 a CA-18 |
| `el-tornillo` | `prg_el-tornillo` | `el-tornillo.puntos.promotick.com` | `cat_el-tornillo_main` | `ACTIVE` | Base común · CA-02, CA-07 |
| `p2n01` | `prg_p2n01` | `p2n01.puntos.promotick.com` | `cat_p2n01_main` | `SUSPENDED` | CA-03 |
| `p2n02` | `prg_p2n02` | `p2n02.puntos.promotick.com` | `cat_p2n02_main` | `DECOMMISSIONED` | CA-04 |
| `p2n03` | `prg_p2n03` | `a{63}.puntos.promotick.com` (84 caracteres) | `cat_p2n03_main` | `ACTIVE` | CA-08 |

### Dominios sin programa (cumplen el contrato → 404)

| Dominio | Longitud | Para qué |
|---|---|---|
| `p2n99.puntos.promotick.com` | 26 | CA-05, CA-17 |
| `www.bim.puntos.promotick.com`, `puntos.promotick.com` | 28, 20 | CA-06 |
| `D253` = `a{63}.b{63}.c{63}.d{49}.example.com` | 253 | CA-09, en el límite |
| `a.example.com`, `p2n--x.example.com`, `127.0.0.1` | 13, 18, 9 | CA-10, lado válido (tres de los nueve) |

### Entradas que no cumplen el contrato (→ 400)

| Entrada | Qué incumple | Para qué |
|---|---|---|
| `a{64}.puntos.promotick.com` | Etiqueta de 64 (`pattern`) | CA-08 |
| `D254` = `a{63}.b{63}.c{63}.d{50}.example.com` | 254 caracteres (`maxLength`); el `pattern` sí lo cumple | CA-09 |
| `localhost`, `-p2n.example.com`, `p2n-.example.com`, `p2n_x.example.com`, `p2n..example.com`, `.p2n.example.com` | Una sola etiqueta, guion al borde, `_`, etiqueta vacía | CA-10, lado no válido (seis de los nueve) |
| `BIM.puntos.promotick.com`, `bim.puntos.promotick.com.`, `bim.puntos.promotick.com:443`, `https:bim.puntos.promotick.com` | Mayúsculas, punto final, puerto, esquema | CA-11 (contraste válido: `bim.puntos.promotick.com`) |
| `bim%2Epuntos.promotick.com`, `%62im.puntos.promotick.com`, `b%C3%ADm.example.com` | Caracteres codificados | CA-12 |
| `/api/v1/domains/bim.puntos.promotick.com/admin/program`, `/api/v1/domains/https://bim.puntos.promotick.com/program`, `/api/v1/domains/bim.puntos.promotick.com%2Fx/program`, `/api/v1/domains/../programs/prg_bim` | Segmentos de más, barra codificada, `..` (se envían tal cual) | CA-13 |

Las longitudes y el resultado del `pattern` de cada dominio se han comprobado con la expresión del contrato.

### Tokens de servicio (propuesta D-06 y D-07; lo real depende de P-02)

Firmados en ES256 con una llave de prueba generada al arrancar la prueba; ninguna llave en el repositorio. Emisor
configurado en las pruebas: `https://emisor.p2n.example.com`. Llamadores permitidos: `p2n-gateway`. El claim que
lleva la identidad es configurable (P-02).

| Token | Identidad | Diferencia con `tok-gateway` | Para qué |
|---|---|---|---|
| `tok-gateway` | `p2n-gateway` | — (`iat` = «ahora», `exp` = «ahora» + 60 s) | Todos los CA con 200, 400, 404 y 500 |
| `tok-gateway-al-limite` | `p2n-gateway` | `exp` = «ahora» + 1 s | CA-16, lado válido |
| `tok-gateway-caducado` | `p2n-gateway` | `iat` = «ahora» − 61 s, `exp` = «ahora» − 1 s | CA-16 |
| `tok-otra-llave` | `p2n-gateway` | Firmado con una segunda llave generada | CA-16 |
| `tok-otro-emisor` | `p2n-gateway` | `iss` = `https://otro-emisor.p2n.example.com` | CA-16 |
| `tok-mal-formado` | — | La cadena `p2n-no-es-un-jwt` | CA-16 |
| `tok-core-puntos` | `p2n-core-puntos` | Otro servicio de la plataforma | CA-17 |
| `tok-participante` | `p2n-web-puntos` | `sub` = `prt_sint01` (base común) | CA-17 |

### Otras entradas

- `X-Correlation-Id`: `c0rr-p2n-01` en todos los CA salvo CA-14, que no la lleva.
- `X-UIRequest` de CA-07: los claims base de `datos-sinteticos.md` con `tenantId` `el-tornillo`, `programId`
  `prg_el-tornillo`, `catalogId` `cat_el-tornillo_main` y `aud` `core-programa`. Su firma no importa: el Core no lo lee.
- Fallo de CA-18: `ProgramaRepository` sustituido con `@MockitoBean` que lanza `DataAccessResourceFailureException`.
