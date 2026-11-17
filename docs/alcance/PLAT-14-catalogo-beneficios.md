# PLAT-14 · Mantener marcas, categorías y beneficios del catálogo

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-14 | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **operador del programa** quiero **mantener las marcas, el árbol de categorías y los beneficios (productos y
> descuentos) del catálogo, con sus imágenes** para **que la aplicación cliente ofrezca a sus participantes un
> catálogo al día sin tener su propia base de beneficios**.

Borrador propuesto por la IA a partir de la épica, del contrato `core-catalogo` y de la aplicación de referencia:
lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el operador:** da de alta, edita, activa y desactiva marcas (maestro del tenant), categorías
  jerárquicas, productos y descuentos del catálogo, y sube sus imágenes, con las operaciones que ya existen en
  core-catalogo (tags `brands`, `categories`, `products`, `discounts` y `uploadAsset`).
- **Qué consigue la aplicación cliente:** lee marcas, categorías y productos sin base propia; cada escritura
  invalida la caché por versión y publica `catalog.updated.v1` (ADR-003).
- **Qué necesita la aplicación de referencia:** marcas con locales por departamento, categorías y beneficios con
  tipo, forma de canje, nivel mínimo, campaña, stock, frecuencia, vigencia del cupón y subvención («Alcance › El
  modelo del negocio»). Esta historia cubre lo que el contrato ya tiene; el resto son huecos (sección 2).
- **Por qué ahora:** PLAT-15, PLAT-16 y PLAT-17 dependen de ella (épica §4). Si entra en la primera entrega: P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Fijar, descontar y restaurar stock y consultar la disponibilidad (`updateStock`, `decrementStock`,
  `restoreStock`, `getAvailability`): PLAT-15. Aquí sólo el `stock` inicial del alta y guardar la regla
  `redemptionLimit`; aplicarla en el canje es de PLAT-15.
- Destacados, banners y preguntas frecuentes: PLAT-16. Cargas en lote de productos e imágenes: PLAT-17.
  `promoted-products` (precio rebajado en puntos, C-E16): ninguna historia de la épica lo usa.
- Catálogos (`createCatalog`, `getCatalog`): nacen con el programa (PLAT-3). Branding, módulos, plantillas de
  mailing y fuentes: fuera de la épica (épica §1). Reportes de visitas: PLAT-20.
- La autorización por canal y rol (el participante sólo lee; `ANALYST` no escribe): la aplica el Gateway
  (`contratos/portal/guias/gateway-autorizacion.html`, «Matriz de autorización»), no este Core.
- **Huecos de la aplicación de referencia** (no hay operación; cada uno empieza por una ADR y un cambio de contrato,
  épica §0 «Contract-first»):
  - Locales de la marca por departamento («El modelo del negocio», Marca, local y categoría): no existen en ningún
    Core (P-01).
  - Atributos del beneficio: tipo (descuento en porcentaje, oferta con precio o solo texto), forma de canje (en
    tienda o virtual), nivel mínimo (PLAT-12, C-E03), fechas de campaña, vigencia del cupón y porcentaje de
    subvención (PLAT-18). `Product` no los tiene; `Discount` sólo tiene `validFrom` y `validTo` (P-02).
  - Stock -1 «sin límite» («Reglas del negocio › Canje») y beneficio sin precio en puntos: C-E14, P-E04.
  - Códigos del cupón (precarga y reutilizables): PLAT-18.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | El beneficio de la aplicación de referencia es un `Product` (tiene `stock` y `redemptionLimit`, que usa PLAT-15), no un `Discount` | Arquitectura | Pendiente |
| S-02 | Un cuerpo, parámetro o cabecera que incumple el schema (`required`, `minimum`, `maximum`, `enum`) responde 400 `BadRequest` («validación sintáctica»), no 422 | Arquitectura | Pendiente |
| S-03 | Un `X-UIRequest` con firma no válida, `aud` de otro Core o caducado responde 401 (`Unauthorized`: «Token ausente o inválido») | Arquitectura | Pendiente |
| S-04 | `cat_bim_main` tiene `maxCategoryDepth` 2, el valor por defecto de `CatalogCreate` | QA | Pendiente |
| S-05 | Marcas, categorías, productos y descuentos nacen `ACTIVE`; el contrato no fija el estado inicial | Negocio | Pendiente |
| S-06 | La vigencia de un descuento es inválida (422) si `validTo` es anterior a `validFrom`; uno de un día (`validFrom` = `validTo`) es válido | Negocio | Pendiente |
| S-07 | 1 MB = 1.048.576 bytes: el máximo de `uploadAsset` son 10.485.760 bytes, incluidos | Arquitectura | Pendiente |
| S-08 | Un archivo que no es png, jpg, webp ni PDF (p. ej. SVG) responde 400 en `uploadAsset`, que no declara 415 ni 422 | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; «ahora» = 2026-12-01T10:00:00-05:00. Salvo que el CA diga otra cosa, cada llamada lleva
`Authorization`, `X-Correlation-Id` y un `X-UIRequest` válido de `prg_bim` (`aud` `core-catalogo`, `channel`
`ADMIN`; P-E06), y `{catalogId}` es `cat_bim_main`. «Problem» = `application/problem+json` con `type`, `title`,
`status` y `correlationId` (T-02).

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `createBrand` `{"name":"Marca Sintética Nueva","logoUrl":"https://assets.example.com/brd/p14-nueva.png"}` con una `Idempotency-Key` nueva | 201, `Location` `/api/v1/brands/{id}`; cuerpo con `id` `brd_…`, el mismo `name` y `logoUrl`, `status` `ACTIVE` (S-05) y `createdAt` |
| CA-02 | Se repite CA-01 con la misma clave y el mismo cuerpo; después, con la misma clave y `name` «Marca Sintética Otra» | 200 con la marca de CA-01 (mismo `id`) y ninguna marca nueva; el segundo, 409 Problem (T-03) |
| CA-03 | `createBrand` «MARCA SINTÉTICA UNO» (ya existe `brd_p14n01`); `createBrand` «Marca Sintética Ajena» (sólo existe en `el-tornillo`); `updateBrand` `brd_p14n02` con `name` «marca sintética uno» | 422 Problem; 201; 422 Problem. La unicidad es por tenant y sin distinguir mayúsculas (`type` del Problem: P-03; 422 frente a 409: P-04) |
| CA-04 | `listBrands` `query=Sintética&status=ACTIVE&page=0&size=1`; después con `size=100`, `size=101` y `format=xlsx` | 200 con 1 marca, `page` 0, `size` 1, `totalItems` 2 (`brd_p14n01`, `brd_p14n02`), `totalPages` 2, sin `brd_p14n03` ni `brd_p14t01`; `size=100` → 200; `size=101` → 400 (T-04); `format=xlsx` → 200 con un Excel |
| CA-05 | `changeBrandStatus` `brd_p14n01` `{"status":"INACTIVE","reason":"Marca sintética retirada"}`; después sin `reason` | 200 con `status` `INACTIVE`; `getProduct` `prd_p14n01` conserva `brandId` `brd_p14n01`; `listBrands` `status=ACTIVE` ya no la trae. Sin `reason` → 400 |
| CA-06 | `updateBrand` y `changeBrandStatus` sobre `brd_p14n99` y sobre `brd_p14t01` | 404 Problem para `brd_p14n99`; 403 Problem para `brd_p14t01`, de `el-tornillo` (T-05), sin cambiarla |
| CA-07 | `createCategory` «Categoría Sintética Nueva» sin `parentId`; con `parentId` `ctg_p14n01` (raíz); con `parentId` `ctg_p14n02` (nivel 2) | 201 con `parentId` nulo; 201 (nivel 2 = `maxCategoryDepth`, S-04); 422 Problem `type` `https://apis.promotick.com/problems/category-depth-exceeded` |
| CA-08 | `createCategory` «Categoría Sintética Hija» con `parentId` `ctg_p14n01`, donde ya está `ctg_p14n02`; el mismo nombre con `parentId` `ctg_p14n03` | 409 Problem; 201: la unicidad es bajo el mismo padre |
| CA-09 | `listCategories`; después con `format=xlsx` | 200 con `ctg_p14n01` y `ctg_p14n03` en la raíz y `ctg_p14n02` en `children` de `ctg_p14n01`; con `xlsx`, 200 con el Excel de categorías |
| CA-10 | `updateCategory` `ctg_p14n01` con `parentId` `ctg_p14n02` (su descendiente); `ctg_p14n02` con `parentId` nulo; `ctg_p14n03` con `sortOrder` 2 | 422 Problem y el árbol no cambia; 200 y `ctg_p14n02` pasa a raíz; 200 con `sortOrder` 2 |
| CA-11 | `changeCategoryStatus` `ctg_p14n03` `{"status":"INACTIVE","reason":"Línea sintética retirada"}` | 200 con `status` `INACTIVE`. Qué pasa con sus productos y subcategorías: P-06 |
| CA-12 | `listCategories`, `createCategory`, `createProduct` y `getProduct` `prd_p14t01` con `{catalogId}` `cat_el-tornillo_main`; los tres primeros con `cat_p14n99`; `updateCategory` `ctg_p14n99`; `getProduct` `prd_p14n99` | 403 Problem con `cat_el-tornillo_main`, sin datos ajenos (T-05); 404 Problem con `cat_p14n99`, `ctg_p14n99` y `prd_p14n99`; nada se crea |
| CA-13 | `createProduct` `{"name":"Beneficio Sintético Nuevo","categoryId":"ctg_p14n02","brandId":"brd_p14n02","points":1,"stock":0}` con clave nueva | 201, `Location` `/api/v1/catalogs/cat_bim_main/products/{id}`; `id` `prd_…`, `catalogId` `cat_bim_main`, `points` 1, `stock` 0, `status` `ACTIVE` (S-05) |
| CA-14 | CA-13 con `points` 0, sin `points` o con `stock` -1 | 400 Problem (S-02; `minimum` 1 y 0 de `ProductCreate`): ni el beneficio sin precio ni el stock «sin límite» caben (C-E14) |
| CA-15 | CA-13 con `categoryId` `ctg_p14n99` | 422 Problem («categoría inexistente»; `type`: P-03); no se crea el producto |
| CA-16 | Se repite CA-13 con la misma clave y el mismo cuerpo; después con la misma clave y `points` 2 | 200 con el producto de CA-13 (mismo `id`); 409 Problem (T-03) |
| CA-17 | CA-13 con `redemptionLimit` `{"enabled":true,"maxPerParticipant":1,"periodDays":1}`; después con `maxPerParticipant` 0 o `periodDays` 0 | 201 y `getProduct` devuelve la misma regla; 400 Problem (S-02). Aplicarla en el canje: PLAT-15 |
| CA-18 | `updateProduct` `prd_p14n01` `{"points":2,"brandId":null}`; con `points` 0; sobre `prd_p14n99` | 200 con `points` 2, sin `brandId` y `stock` 10 sin cambiar (el stock no se edita aquí); 400; 404 Problem |
| CA-19 | `changeProductStatus` `prd_p14n01` `{"status":"INACTIVE","reason":"Beneficio sintético retirado"}` | 200 con `status` `INACTIVE`; `listProducts` sin `status` ya no lo trae (por defecto, sólo `ACTIVE`); con `status=INACTIVE`, sí |
| CA-20 | `listProducts` con `categoryId=ctg_p14n01`; con `brandId=brd_p14n01`; con `sort=points_desc`; con `size=101` | `prd_p14n01` (de su subcategoría `ctg_p14n02`); sólo `prd_p14n01`; `prd_p14n02` (5.000) antes que `prd_p14n01` (1.000); 400 (T-04) |
| CA-21 | `createDiscount` `{"name":"Descuento Sintético Nuevo","points":1,"validFrom":"2026-12-01","validTo":"2026-12-01"}`; con `validTo` `2026-11-30`; con `points` 0 | 201 con `id` `dsc_…` y `status` `ACTIVE` (S-05); 422 Problem (S-06); 400 (S-02) |
| CA-22 | `updateDiscount` `dsc_p14n01` con `validTo` `2026-11-30` y después con `points` 600; `changeDiscountStatus` `dsc_p14n01` a `INACTIVE`; `updateDiscount` `dsc_p14n99` | 422 Problem; 200 con `points` 600; 200 y `listDiscounts` `status=ACTIVE` ya no lo trae; 404 Problem |
| CA-23 | `uploadAsset` `p14-limite.png` (10.485.760 bytes) y `p14-excede.png` (10.485.761 bytes) | 201 con `assetId` `ast_…`, `url`, `contentType` `image/png` y `sizeBytes` 10485760; 413 Problem y ningún asset (S-07) |
| CA-24 | `uploadAsset` `p14-logo.svg`; después `p14-logo.png` con la clave de CA-23 | 400 Problem y ningún asset (S-08; «Seguridad › Admin»: sin SVG); 409 Problem (T-03) |
| CA-25 | Una escritura de CA-01…CA-22 sin `Authorization`, o con un `X-UIRequest` firmado con otra llave, con `aud` `core-puntos` o caducado (`exp` = ahora − 1 s) | 401 Problem (S-03) y ningún cambio |
| CA-26 | `getCatalog` `cat_bim_main` devuelve `version` 7; se ejecuta CA-07 (primera llamada) | `getCatalog` devuelve `version` 8 y se publica un `catalog.updated.v1` (ADR-003; su esquema: P-11) |
| CA-27 | La base de datos falla durante CA-13 | 500 Problem con `correlationId` igual al `X-Correlation-Id`; no queda producto a medias y `version` no cambia |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de `contratos/apis/core-catalogo/v0.1.0/openapi.yaml`, salvo que se diga otra cosa):
- Marcas: maestro del tenant (`/brands`, sin `catalogId`); nombre único dentro del tenant sin distinguir mayúsculas
  (`createBrand`, 422); nunca se borran: `INACTIVE` deja de ofrecerse en los filtros y los productos conservan su
  `brandId` (`changeBrandStatus`). `brand` (texto libre) está deprecado: se usa `brandId`, nulo = sin marca.
- Categorías: árbol con `parentId` y `sortOrder`; profundidad máxima `maxCategoryDepth` del catálogo (1 a 4, 2 por
  defecto, `CatalogCreate`), con 422 `category-depth-exceeded`; nombre único bajo el mismo padre (409); una categoría
  no puede ser hija de su descendiente (422, `updateCategory`); desactivar cambia la visibilidad «de la categoría (y
  sus productos)» sin borrarla (`changeCategoryStatus`).
- Productos: `name`, `categoryId` y `points` (≥ 1) obligatorios; `stock` ≥ 0, 0 por defecto; `redemptionLimit` con
  `maxPerParticipant` y `periodDays` ≥ 1; el stock no se edita en `updateProduct`; nunca se borran (un producto con
  canjes históricos no se elimina, `changeProductStatus`); `listProducts` devuelve sólo `ACTIVE` por defecto y
  `categoryId` incluye las subcategorías.
- Descuentos: `name`, `points` (≥ 1), `validFrom` y `validTo` obligatorios; vigencia inválida → 422. `Discount.code`
  (el código del checkout, C-E16) está en la respuesta pero no en `DiscountCreate` ni en `DiscountUpdate` (P-12).
- Assets: imagen png, jpg o webp, o PDF, de 10 MB como máximo (413); devuelve la URL para usarla en productos,
  categorías o banners. La aplicación de referencia no admite SVG («Seguridad › Admin»).
- Altas con `Idempotency-Key` (T-03); listados paginados, `size` de 1 a 100 (T-04, C-E07); otro tenant → 403 y no
  existe → 404 (T-05); contract test (T-06); traza y log con `correlationId` (T-07). Toda escritura incrementa la
  versión del catálogo y publica `catalog.updated.v1` (ADR-003); productos y categorías son del Core de Catálogo
  (ADR-006).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Nombre de marca repetido | «MARCA SINTÉTICA UNO» / «Marca Sintética Ajena» (de otro tenant) | 422 / 201 |
| Profundidad de categorías (máx. 2) | Raíz → nivel 2 / nivel 2 → nivel 3 | 201 / 422 `category-depth-exceeded` |
| Nombre de categoría repetido | Mismo padre / otro padre | 409 / 201 |
| Puntos del producto | 1 / 0 / ausente | 201 / 400 / 400 (C-E14) |
| Stock del producto | 0 / -1 | 201 / 400 (C-E14) |
| Regla de frecuencia | `maxPerParticipant` 1 / 0 | 201 / 400 |
| Vigencia del descuento | Mismo día / `validTo` un día antes | 201 / 422 (S-06) |
| Tamaño del asset | 10.485.760 / 10.485.761 bytes | 201 / 413 (S-07) |
| Formato del asset | PNG / SVG | 201 / 400 (S-08) |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: PLAT-14 es una capacidad de core-catalogo, sin pantallas. Las del Admin de la aplicación cliente quedan
fuera de la épica (épica §0). Lo que el Core responde:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 200 | Lectura, edición, cambio de estado o repetición idempotente de un alta | `Brand`, `BrandPage`, `Category[]`, `Product`, `ProductPage`, `Discount`, `DiscountPage`, o un Excel con `format=xlsx` |
| 201 | Alta de marca, categoría, producto, descuento o asset | El recurso creado (`Location` en marca y producto); `AssetUploaded` |
| 400 | Request malformado o fuera del schema (S-02) | Problem |
| 401 | Sin token o `X-UIRequest` no válido (S-03) | Problem |
| 403 | Recurso o catálogo de otro tenant (T-05) | Problem |
| 404 | No existe en el tenant | Problem |
| 409 | Categoría repetida bajo el mismo padre; `Idempotency-Key` con otro cuerpo | Problem |
| 413 | Asset de más de 10 MB | Problem |
| 422 | Marca repetida, profundidad excedida, movimiento inválido, categoría inexistente, vigencia inválida | Problem; sólo `category-depth-exceeded` tiene `type` en el contrato (P-03) |
| 500 | Error interno | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: `qa/casos/datos-sinteticos.md` (programas `prg_bim` y `prg_el-tornillo`, catálogos `cat_bim_main` y
`cat_el-tornillo_main`) más los de esta historia. «Ahora» = **2026-12-01T10:00:00-05:00**. Todo es inventado; las
URL usan el dominio reservado `example.com`.

| Id | Qué es | Datos | Para qué |
|----|--------|-------|----------|
| `cat_bim_main` | Catálogo | `maxCategoryDepth` 2 (S-04), `version` 7 | Todos; CA-07, CA-26 |
| `brd_p14n01` | Marca de `bim` | «Marca Sintética Uno», `ACTIVE`, la usa `prd_p14n01` | CA-03, CA-05, CA-20 |
| `brd_p14n02` | Marca de `bim` | «Marca Sintética Dos», `ACTIVE` | CA-03, CA-04, CA-13 |
| `brd_p14n03` | Marca de `bim` | «Marca Sintética Inactiva», `INACTIVE` | CA-04 |
| `brd_p14t01` | Marca de `el-tornillo` | «Marca Sintética Ajena», `ACTIVE` | CA-03, CA-04, CA-06 |
| `ctg_p14n01` | Categoría raíz | «Categoría Sintética Raíz», `sortOrder` 1 | CA-07…CA-10, CA-20 |
| `ctg_p14n02` | Subcategoría de `ctg_p14n01` | «Categoría Sintética Hija» | CA-07, CA-08, CA-10, CA-13 |
| `ctg_p14n03` | Categoría raíz | «Categoría Sintética Otra Raíz», `sortOrder` 2 | CA-08, CA-10, CA-11 |
| `prd_p14n01` | Producto | «Beneficio Sintético Uno», `ctg_p14n02`, `brd_p14n01`, 1.000 puntos, `stock` 10, `ACTIVE` | CA-05, CA-18…CA-20 |
| `prd_p14n02` | Producto | «Beneficio Sintético Dos», `ctg_p14n03`, sin marca, 5.000 puntos, `stock` 0, `ACTIVE` | CA-20 |
| `prd_p14t01` | Producto de `cat_el-tornillo_main` | «Beneficio Sintético Ajeno» | CA-12 |
| `dsc_p14n01` | Descuento | «Descuento Sintético Uno», 500 puntos, del 2026-12-01 al 2026-12-31, `ACTIVE` | CA-22 |
| `brd_p14n99`, `ctg_p14n99`, `prd_p14n99`, `dsc_p14n99`, `cat_p14n99` | — | No existen | CA-06, CA-12, CA-15, CA-18, CA-22 |
| `p14-limite.png`, `p14-excede.png`, `p14-logo.svg`, `p14-logo.png` | Archivos | PNG de 10.485.760 y 10.485.761 bytes; SVG y PNG pequeños | CA-23, CA-24 |

Datos que faltan y hay que crear: todos los de esta tabla, en la sección «Datos sintéticos» de
`qa/casos/PLAT-14-catalogo-beneficios.md` cuando exista.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | Locales de la marca por departamento: ¿ADR nueva y en qué Core (¿core-catalogo, con el ubigeo de participantes-membresias?), o los resuelve la aplicación cliente? | Arquitectura | 2026-11-24 | — |
| P-02 | Atributos del beneficio (tipo, forma de canje, nivel mínimo, campaña, vigencia del cupón, subvención): ¿amplían `Product` con una ADR y un cambio de contrato, o son otro recurso? ¿Qué es entonces un `Discount` para la aplicación de referencia? (S-01) | Arquitectura | 2026-11-24 | — |
| P-03 | ¿Qué `type` llevan los Problem de marca repetida, categoría repetida, movimiento inválido, categoría inexistente, vigencia inválida y asset demasiado grande? El contrato sólo nombra `category-depth-exceeded` | Arquitectura | 2026-11-24 | — |
| P-04 | Una marca repetida responde 422 y una categoría repetida 409, pero T-02 y la guía de estilo dicen 409 para duplicados: ¿se alinea el contrato? | Arquitectura | 2026-11-24 | — |
| P-05 | `createProduct` responde 422 con «puntos fuera de rango del programa»: ¿qué rango es y dónde se configura? Ningún contrato lo define | Negocio | 2026-11-24 | — |
| P-06 | Desactivar una categoría cambia la visibilidad «de la categoría (y sus productos)»: ¿cambia el `status` de sus productos y subcategorías, o sólo los oculta en `listProducts`? ¿Qué pasa al reactivarla? | Negocio | 2026-11-24 | — |
| P-07 | ¿Se valida el `brandId` de un producto (inexistente, de otro tenant o `INACTIVE`) y con qué código? ¿`createCategory` con un `parentId` inexistente da 404 o 422? ¿Mover un subárbol más allá de `maxCategoryDepth` da 422? | Arquitectura | 2026-11-24 | — |
| P-08 | La unicidad del nombre de marca, ¿ignora también tildes y espacios de más? ¿La de categoría distingue mayúsculas? | Negocio | 2026-11-24 | — |
| P-09 | ¿Quién administra las marcas en el modelo SaaS: Promotick como maestro o el operador del tenant? El contrato lo deja «REQUIERE VALIDACIÓN» | Negocio | 2026-11-24 | — |
| P-10 | Repetir `uploadAsset` con la misma clave y el mismo archivo: el contrato no declara el 200 de T-03. ¿Devuelve el asset original? | Arquitectura | 2026-11-24 | — |
| P-11 | ¿Qué esquema tiene `catalog.updated.v1`? Ningún contrato lo define y sin él no hay prueba del evento | Arquitectura | 2026-11-24 | — |
| P-12 | `Discount.code` sale en la respuesta, pero no se puede fijar en `createDiscount` ni en `updateDiscount`: ¿quién lo asigna? | Arquitectura | 2026-11-24 | — |

Además, de la épica: P-E04 (precio en puntos, C-E14), P-E05 (quién traduce paginación y errores, C-E06, C-E07),
P-E06 (quiénes son los operadores), P-E09 (definición de hecho), P-E10 (clave de Jira) y P-E11 (primera entrega).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) (fila PLAT-14; T-01…T-07, C-E03, C-E07, C-E11, C-E14, C-E16) |
| Contrato | [`core-catalogo/v0.1.0/openapi.yaml`](../../contratos/apis/core-catalogo/v0.1.0/openapi.yaml): `listBrands`, `createBrand`, `updateBrand`, `changeBrandStatus`, `listCategories`, `createCategory`, `updateCategory`, `changeCategoryStatus`, `listProducts`, `createProduct`, `getProduct`, `updateProduct`, `changeProductStatus`, `listDiscounts`, `createDiscount`, `updateDiscount`, `changeDiscountStatus`, `uploadAsset`; `getCatalog` (versión) |
| ADR | [`ADR-003`](../../contratos/adrs/ADR-003.md) (caché y versión), [`ADR-006`](../../contratos/adrs/ADR-006.md) (Catálogo frente a Programa), [`ADR-018`](../../contratos/adrs/ADR-018.md) (el catálogo es el tier) |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md), [`convenciones.html`](../../contratos/portal/guias/convenciones.html), [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance): «Alcance › El modelo del negocio» (Marca, local y categoría; Beneficio), «Reglas del negocio › Canje», «El Admin, por área › Catálogo y contenido», «Seguridad › Admin» |
| Datos sintéticos | [`datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-14-catalogo-beneficios.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-14-catalogo-beneficios.md` |
| Historia en Jira | pendiente (P-E10) |
| Pull request | pendiente |
