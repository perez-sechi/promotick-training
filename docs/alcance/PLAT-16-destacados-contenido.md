# PLAT-16 · Destacar beneficios y publicar banners, pop-ups y preguntas frecuentes

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-16 | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **operador del programa** quiero **destacar beneficios del catálogo y publicar banners, pop-ups y preguntas
> frecuentes, dirigidos a segmentos de participantes cuando haga falta** para **que la aplicación cliente los lea y
> los muestre a sus participantes en cuanto se publican, sin desplegar nada**.

Borrador propuesto por la IA a partir de la épica, del contrato `core-catalogo` y de la aplicación de referencia:
lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el operador:** mantiene la lista de productos destacados del catálogo (tag `merchandising`,
  `featured-products`), publica banners en tres ubicaciones (`HOME` = carrusel del inicio, `FLOATING` = flotante,
  `POPUP` = pop-up de entrada) con orden, vigencia y segmentos (tag `banners`), y mantiene las preguntas frecuentes
  con su exportación a Excel (tag `content`).
- **Qué consigue la aplicación cliente:** lee destacados, banners y preguntas frecuentes del catálogo (tier) del
  participante (ADR-018); cada cambio publica `catalog.updated.v1` y la web se refresca sin redeploy (`createBanner`).
- **Qué necesita la aplicación de referencia:** destacados con los usuarios que pueden canjearlos, banners, pop-ups
  y preguntas frecuentes («Alcance › El modelo del negocio», Destacado y Contenido; «El Admin, por área › Catálogo
  y contenido»). La lista de usuarios por destacado es un hueco (sección 2).
- **Por qué ahora:** depende de PLAT-14 (los destacados son productos). Si entra en la primera entrega: P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- `promoted-products` (precio en puntos rebajado, `regularPoints` frente a `points`): no son los destacados de la
  aplicación de referencia, aunque allí se llamen «Promociones» (C-E16). Ninguna historia de la épica lo usa.
- **Hueco: usuarios habilitados por destacado.** En la referencia, «mientras está activo, solo pueden canjearlo los
  usuarios cargados para él en Promociones», y se cargan en Excel («usuarios de promociones», «El Admin › Cargas en
  Excel»). La plataforma no tiene lista de participantes por destacado, y sus segmentos van por criterios, sin carga
  de miembros (`createSegment`: «NO existe carga de miembros por Excel»). Pide ADR y cambio de contrato (P-01); la
  validación en el canje (-1, «Reglas del negocio › Canje») sería de PLAT-13.
- **Hueco: estado propio del destacado** (activo o inactivo en la referencia): en la plataforma un producto está o
  no está en la lista (P-02).
- Definir y mantener segmentos (participantes-membresias, tag `segments`): aquí sólo se referencian por
  `segmentIds`; la épica no tiene historia para ellos (P-10).
- Productos y su estado, y subir la imagen del banner (`uploadAsset`): PLAT-14. Visitas a destacados (C-E15):
  PLAT-20.
- Branding, módulos y plantillas de mailing: fuera de la épica (épica §1). Términos y condiciones (`terms`, tag
  `content`): la épica deja fuera su aceptación y ninguna historia cubre su publicación.
- La autorización por canal y rol (el participante sólo lee contenido; `ANALYST` no escribe): la aplica el Gateway
  (`contratos/portal/guias/gateway-autorizacion.html`), no este Core.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | El destacado de la aplicación de referencia es un producto en `featured-products` (beneficio = producto, PLAT-14 S-01); su pop-up es un banner `POPUP` y su banner, uno `HOME` | Negocio | Pendiente |
| S-02 | `createBanner`, `updateBanner`, `changeBannerStatus`, `createFaq`, `updateFaq` y `deleteFaq` exigen `X-UIRequest` como el resto del Core (T-01), aunque el contrato no lo declara en esas seis operaciones (P-07) | Arquitectura | Pendiente |
| S-03 | La vigencia de un banner es inválida (422) si `validTo` es anterior a `validFrom`; uno de un día es válido | Negocio | Pendiente |
| S-04 | Un cuerpo o parámetro fuera del schema (`required`, `enum`, `format: uri`) responde 400 `BadRequest`, no 422 | Arquitectura | Pendiente |
| S-05 | Un `X-UIRequest` con firma no válida, `aud` de otro Core o caducado responde 401 (`Unauthorized`) | Arquitectura | Pendiente |
| S-06 | Un banner nace `ACTIVE`; el contrato no fija el estado inicial | Negocio | Pendiente |
| S-07 | `listFaqs` ordena por `sortOrder` ascendente («ordenadas»; `updateFaq` edita el «orden») | UX | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; «ahora» = 2026-12-01T10:00:00-05:00. Salvo que el CA diga otra cosa, cada llamada lleva
`Authorization`, `X-Correlation-Id` y un `X-UIRequest` válido de `prg_bim` (`aud` `core-catalogo`, `channel`
`ADMIN`; P-E06), y `{catalogId}` es `cat_bim_main`. «Problem» = `application/problem+json` con `type`, `title`,
`status` y `correlationId` (T-02).

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `addFeaturedProduct` `prd_p16n01` (no destacado) | 201 con el `Product` `prd_p16n01`; `listFeaturedProducts` devuelve `prd_p16n02` y `prd_p16n01`, una vez cada uno (orden: P-03) |
| CA-02 | `addFeaturedProduct` `prd_p16n02` (ya destacado) | 200 con el `Product`; `listFeaturedProducts` sigue trayendo `prd_p16n02` una sola vez |
| CA-03 | `removeFeaturedProduct` `prd_p16n02` | 204 sin cuerpo; `listFeaturedProducts` ya no lo trae y `getProduct` `prd_p16n02` sigue con `status` `ACTIVE` |
| CA-04 | `addFeaturedProduct` y `removeFeaturedProduct` con `prd_p16n99`; `listFeaturedProducts` con `{catalogId}` `cat_el-tornillo_main` | 404 Problem; 403 Problem (T-05) |
| CA-05 | `createBanner` `{"placement":"POPUP","imageUrl":"https://assets.example.com/bnr/p16-popup.png","validFrom":"2026-12-01","validTo":"2026-12-01","sortOrder":1}` con una `Idempotency-Key` nueva | 201 con `id` `bnr_…`, `catalogId` `cat_bim_main`, `placement` `POPUP`, las mismas fechas y `status` `ACTIVE` (S-06): un banner de un día es válido (S-03) |
| CA-06 | Se repite CA-05 con la misma clave y el mismo cuerpo; después con la misma clave y `validTo` `2026-12-02` | 200 con el banner de CA-05 (mismo `id`) y ningún banner nuevo; 409 Problem (T-03) |
| CA-07 | CA-05 con `validFrom` `2026-12-01` y `validTo` `2026-11-30` | 422 Problem («vigencia inválida», S-03; `type`: P-09) y ningún banner |
| CA-08 | CA-05 con `placement` `SIDEBAR`; sin `imageUrl`; con `imageUrl` `no-es-una-url` | 400 Problem en los tres (S-04) |
| CA-09 | `createBanner` `HOME` con `segmentIds` `["seg_p16n01"]`; otro sin `segmentIds` | 201 con `segmentIds` `["seg_p16n01"]`; 201 sin segmentos, que según el contrato «lo ven todos». Segmento inexistente o archivado: P-06 |
| CA-10 | `listBanners` con `placement=HOME&status=ACTIVE`; con `placement=POPUP`; sin filtros con `size=2`; con `placement=SIDEBAR` | Sólo `bnr_p16n02` (`totalItems` 1); sólo `bnr_p16n01`; 2 banners con `totalItems` 3 y `totalPages` 2 (T-04); 400 |
| CA-11 | `updateBanner` `bnr_p16n02` `{"sortOrder":2,"validTo":"2027-01-31"}`; después `{"validTo":"2026-10-31"}` (antes de su `validFrom` 2026-11-01) | 200 con `sortOrder` 2 y `validTo` `2027-01-31`; 422 Problem y el banner no cambia (S-03) |
| CA-12 | `changeBannerStatus` `bnr_p16n01` `{"status":"INACTIVE","reason":"Campaña sintética terminada"}`; después sin `reason` | 200 con `status` `INACTIVE`; `listBanners` `placement=POPUP&status=ACTIVE` devuelve `items` vacío y `totalItems` 0. Sin `reason` → 400 |
| CA-13 | `updateBanner` y `changeBannerStatus` sobre `bnr_p16n99`; sobre `bnr_p16t01` por `cat_el-tornillo_main` | 404 Problem; 403 Problem sin cambiarlo (T-05, S-02) |
| CA-14 | `createFaq` `{"question":"¿Dónde veo mis cupones?","answer":"En la sección de cupones de la aplicación.","sortOrder":3}` con clave nueva; se repite igual; se repite con otra `answer`; sin `answer` | 201 con `id` `faq_…` y `catalogId` `cat_bim_main`; 200 con la misma FAQ; 409 Problem; 400 Problem |
| CA-15 | `listFaqs`; después con `format=xlsx` | 200 con `faq_p16n02` (`sortOrder` 1) antes que `faq_p16n01` (`sortOrder` 2), sin `faq_p16t01` (S-07); con `xlsx`, 200 con un Excel |
| CA-16 | `updateFaq` `faq_p16n01` `{"sortOrder":0}`; `updateFaq` `faq_p16n99` | 200; `listFaqs` pone `faq_p16n01` primero; 404 Problem |
| CA-17 | `deleteFaq` `faq_p16n02`; otra vez `deleteFaq` `faq_p16n02`; `deleteFaq` `faq_p16t01` por `cat_el-tornillo_main` | 204 y `listFaqs` ya no la trae (borrado real); 404 Problem; 403 Problem y `faq_p16t01` sigue (S-02) |
| CA-18 | La aplicación cliente (`channel` `WEB`, `participantId` `prt_sint01`, `catalogId` `cat_bim_main`) pide `listFeaturedProducts`, `listBanners` `placement=HOME&status=ACTIVE` y `listFaqs` | 200 con `prd_p16n02`; 200 con `bnr_p16n02` (`prt_sint01` está en `seg_p16n01`); 200 con `faq_p16n02` y `faq_p16n01`. Un participante fuera del segmento: P-04 |
| CA-19 | `createBanner`, `addFeaturedProduct` o `createFaq` sin `Authorization`, o con un `X-UIRequest` firmado con otra llave, con `aud` `core-puntos` o caducado (`exp` = ahora − 1 s) | 401 Problem (S-05) y ningún cambio |
| CA-20 | `getCatalog` `cat_bim_main` devuelve `version` 7; se ejecuta CA-01 | `getCatalog` devuelve `version` 8 y se publica un `catalog.updated.v1` (ADR-003; su esquema: PLAT-14 P-11) |
| CA-21 | La base de datos falla durante CA-05 | 500 Problem con `correlationId` igual al `X-Correlation-Id`; ningún banner creado y `version` sin cambiar |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de `contratos/apis/core-catalogo/v0.1.0/openapi.yaml`, salvo que se diga otra cosa):
- Banners, pop-ups y FAQs viven en el catálogo (tier), no en el programa (ADR-018, que en esto reemplaza el reparto
  de ADR-006). La lectura del catálogo se cachea por versión (ADR-003).
- Destacados: lista ordenada de productos «en orden de exhibición»; marcar es idempotente (201 la primera vez, 200
  después, sin duplicar) y quitar responde 204; los dos publican `catalog.updated.v1`. Quitar un destacado no toca
  el producto.
- Banners: obligatorios `placement` (`HOME`, `FLOATING`, `POPUP`), `imageUrl`, `validFrom` y `validTo` (fechas
  `date`, C-E11); opcionales `linkUrl`, `sortOrder` y `segmentIds` («se muestra solo a los participantes de al menos
  uno de estos segmentos (vacío/ausente = lo ven todos)»); `segmentId` está deprecado. Imagen o vigencia inválidas →
  422. Activar y desactivar exige `reason`; nunca se borran.
- Segmentos (participantes-membresias): se definen por criterios (`catalogIds`, `companyIds`, `fieldCriteria`, en
  AND) y la membresía se calcula al evaluar; un segmento `ARCHIVED` deja de mostrar el contenido segmentado por él
  hasta reactivarlo (`changeSegmentStatus`).
- FAQs: obligatorios `question` y `answer`; `sortOrder` opcional; sin estado; el borrado es real («contenido
  editorial, sin efectos económicos»); `format=xlsx` exporta el listado.
- Altas de banner y FAQ con `Idempotency-Key` (T-03); listados paginados (T-04, C-E07); otro tenant → 403 y no
  existe → 404 (T-05); contract test (T-06); traza y log con `correlationId` (T-07).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Destacar dos veces | `prd_p16n02` ya destacado | 200, sin duplicar |
| Quitar de destacados | `prd_p16n02` | 204; el producto sigue `ACTIVE` |
| Vigencia del banner | Mismo día / `validTo` un día antes de `validFrom` | 201 / 422 (S-03) |
| Ubicación | `POPUP` / `SIDEBAR` | 201 / 400 |
| Segmentos | `["seg_p16n01"]` / ausente | Sólo sus miembros / todos (quién filtra: P-04) |
| Estado del banner | `INACTIVE` | Fuera de `listBanners` `status=ACTIVE` |
| Orden de FAQs | `sortOrder` 1 y 2; luego 0 | 1 antes que 2; el 0 pasa primero (S-07) |
| Borrar FAQ | Existente / ya borrada / de otro tenant | 204 / 404 / 403 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: PLAT-16 es una capacidad de core-catalogo, sin pantallas. Las del Admin y la web de la aplicación
cliente quedan fuera de la épica (épica §0). Lo que el Core responde:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 200 | Lectura; edición; cambio de estado; destacar un producto ya destacado; repetición idempotente de un alta | `Product[]`, `Product`, `BannerPage`, `Banner`, `FaqPage`, `Faq`, o un Excel con `format=xlsx` |
| 201 | Producto destacado por primera vez; banner o FAQ creados | `Product`, `Banner`, `Faq` |
| 204 | Producto quitado de destacados; FAQ borrada | Sin cuerpo |
| 400 | Request fuera del schema (S-04) | Problem |
| 401 | Sin token o `X-UIRequest` no válido (S-05) | Problem |
| 403 | Catálogo o recurso de otro tenant | Problem |
| 404 | No existe en el tenant | Problem |
| 409 | `Idempotency-Key` reutilizada con otro cuerpo | Problem |
| 422 | Imagen o vigencia del banner inválidas | Problem (`type`: P-09) |
| 500 | Error interno | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: `qa/casos/datos-sinteticos.md` (programas, catálogos y participantes `prt_sint01`…) más los de esta
historia. «Ahora» = **2026-12-01T10:00:00-05:00**. Todo es inventado; las URL usan el dominio reservado
`example.com`.

| Id | Qué es | Datos | Para qué |
|----|--------|-------|----------|
| `cat_bim_main` | Catálogo | `version` 7 | CA-20 |
| `prd_p16n01` | Producto de `cat_bim_main` | «Beneficio Sintético Destacable», `ACTIVE`, no destacado | CA-01 |
| `prd_p16n02` | Producto de `cat_bim_main` | «Beneficio Sintético Destacado», `ACTIVE`, destacado | CA-01…CA-03, CA-18 |
| `prd_p16n99` | — | No existe | CA-04 |
| `seg_p16n01` | Segmento de `prg_bim` (participantes-membresias) | «Segmento sintético catálogo principal», criterios `{"catalogIds":["cat_bim_main"]}`, `ACTIVE`; incluye a `prt_sint01` | CA-09, CA-18 |
| `bnr_p16n01` | Banner | `POPUP`, `ACTIVE`, del 2026-12-01 al 2026-12-31, `sortOrder` 1, sin segmentos | CA-10, CA-12 |
| `bnr_p16n02` | Banner | `HOME`, `ACTIVE`, del 2026-11-01 al 2026-12-31, `sortOrder` 1, `segmentIds` `["seg_p16n01"]` | CA-10, CA-11, CA-18 |
| `bnr_p16n03` | Banner | `HOME`, `INACTIVE`, del 2026-11-01 al 2026-12-31, `sortOrder` 2 | CA-10 |
| `bnr_p16t01` | Banner de `cat_el-tornillo_main` | `HOME`, `ACTIVE` | CA-13 |
| `bnr_p16n99` | — | No existe | CA-13 |
| `faq_p16n01` | FAQ | «¿Cómo canjeo un beneficio?», `sortOrder` 2 | CA-15, CA-16, CA-18 |
| `faq_p16n02` | FAQ | «¿Cuándo vencen mis puntos?», `sortOrder` 1 | CA-15, CA-17, CA-18 |
| `faq_p16t01` | FAQ de `cat_el-tornillo_main` | «Pregunta sintética ajena» | CA-15, CA-17 |
| `faq_p16n99` | — | No existe | CA-16 |

Datos que faltan y hay que crear: todos los de esta tabla, en la sección «Datos sintéticos» de
`qa/casos/PLAT-16-destacados-contenido.md` cuando exista.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | Usuarios habilitados por destacado: ¿ADR nueva con una lista de participantes por producto destacado en core-catalogo, o segmentos con miembros cargados en participantes-membresias (hoy prohibido: «NO existe carga de miembros por Excel»)? ¿O lo resuelve la aplicación cliente? | Arquitectura | 2026-11-24 | — |
| P-02 | ¿«Destacado activo» de la referencia es «producto en la lista» y «desactivarlo» es quitarlo? ¿O el destacado necesita estado propio? | Negocio | 2026-11-24 | — |
| P-03 | ¿En qué orden devuelve `listFeaturedProducts` los destacados? `addFeaturedProduct` no recibe orden y no hay operación para reordenar. Además, `admin-cobertura.html` anuncia `page&size` y el contrato devuelve un array sin paginar | Arquitectura | 2026-11-24 | — |
| P-04 | ¿Quién aplica estado, vigencia y segmentos al leer? `listBanners` no recibe participante ni fecha: ¿el Core filtra por el `participantId` del `X-UIRequest` y por «ahora», o filtra la aplicación cliente? | Arquitectura | 2026-11-24 | — |
| P-05 | ¿Qué es una «imagen inválida» (422 en `createBanner` y `updateBanner`)? ¿Una URL que no salió de `uploadAsset`, un formato, unas dimensiones? | Arquitectura | 2026-11-24 | — |
| P-06 | `segmentIds` con un segmento inexistente, de otro programa o `ARCHIVED`: ¿422, 404 o se acepta? | Arquitectura | 2026-11-24 | — |
| P-07 | Las seis escrituras de banners y FAQs no declaran `X-UIRequest` (S-02): ¿se corrige el contrato con un PR? Sin él, el Core no sabe el tenant para responder 403 | Arquitectura | 2026-11-24 | — |
| P-08 | ¿Se puede destacar un producto `INACTIVE`? Si un destacado se desactiva, ¿`listFeaturedProducts` lo sigue devolviendo? ¿`removeFeaturedProduct` de un producto que no está en la lista da 204 o 404? | Negocio | 2026-11-24 | — |
| P-09 | ¿Qué `type` llevan los Problem de imagen inválida y de vigencia inválida? El contrato no los nombra | Arquitectura | 2026-11-24 | — |
| P-10 | ¿Qué historia crea y mantiene los segmentos (tag `segments`)? La épica no tiene una | Jefe de proyecto | 2026-11-24 | — |
| P-11 | ¿Un participante puede leer banners o destacados de un catálogo (tier) que no es el suyo (`catalogId` del `X-UIRequest`, ADR-018)? | Arquitectura | 2026-11-24 | — |

Además, de la épica: P-E05 (quién traduce paginación y errores, C-E06, C-E07), P-E06 (quiénes son los operadores),
P-E09 (definición de hecho), P-E10 (clave de Jira) y P-E11 (primera entrega).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) (fila PLAT-16; T-01…T-07, C-E07, C-E11, C-E15, C-E16) |
| Contrato | [`core-catalogo/v0.1.0/openapi.yaml`](../../contratos/apis/core-catalogo/v0.1.0/openapi.yaml): `listFeaturedProducts`, `addFeaturedProduct`, `removeFeaturedProduct`, `listBanners`, `createBanner`, `updateBanner`, `changeBannerStatus`, `listFaqs`, `createFaq`, `updateFaq`, `deleteFaq`; `getCatalog` (versión) |
| Contrato de segmentos | [`participantes-membresias/v0.1.0/openapi.yaml`](../../contratos/apis/participantes-membresias/v0.1.0/openapi.yaml): `createSegment`, `changeSegmentStatus`, `listSegmentMembers` (sólo referencia) |
| ADR | [`ADR-003`](../../contratos/adrs/ADR-003.md) (caché y versión), [`ADR-006`](../../contratos/adrs/ADR-006.md), [`ADR-018`](../../contratos/adrs/ADR-018.md) (la personalización vive en el catálogo) |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md), [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html), [`admin-cobertura.html`](../../contratos/portal/guias/admin-cobertura.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance): «Alcance › El modelo del negocio» (Destacado, Contenido), «Reglas del negocio › Canje», «El Admin, por área › Catálogo y contenido» y «› Cargas en Excel»; [«Las apps por dentro»](../referencia/bim-beneficios-arquitectura-v2.html#modulos) (módulos `contenido` y `promocion`) |
| Datos sintéticos | [`datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-16-destacados-contenido.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-16-destacados-contenido.md` |
| Historia en Jira | pendiente (P-E10) |
| Pull request | pendiente |
