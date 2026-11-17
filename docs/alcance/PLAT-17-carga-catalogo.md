# PLAT-17 · Cargar el catálogo en lote

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-17 | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **operador del programa** quiero **subir en lote los productos del catálogo en un Excel y sus imágenes en un
> comprimido, y consultar el resultado fila por fila** para **dar de alta muchos beneficios de una vez y corregir
> sólo las filas que fallaron**.

Borrador propuesto por la IA a partir de la épica, del contrato `core-catalogo` y de la aplicación de referencia:
lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el operador:** sube el archivo tal cual; el Core lo interpreta, valida y procesa de forma
  asíncrona (202 + `batchId`) y deja en el estado del lote cuántas filas pasaron y por qué falló cada una, sin que
  una fila mala frene el lote (`bulkUpsertProducts`, `getBulkProductsStatus`). Las imágenes van en un ZIP o RAR y
  se asocian a los productos por el nombre del archivo (`createAssetBatch`, `getAssetBatchStatus`).
- **Qué consigue la plataforma:** una sola forma de cargar catálogo, la de la guía de estilo («Cargas masivas»:
  archivo tal cual, `202` + `batchId` + `statusUrl`, errores por fila). Mientras ADR-007 siga pendiente, el lote por
  archivo es la vía de sincronización del catálogo (`admin-cobertura.html`).
- **Qué necesita la aplicación de referencia:** ocho formatos Excel con plantilla, validación fila por fila, las
  filas con error descargables en Excel, imágenes en zip o sueltas sin SVG y Excel de hasta 20 MB («El Admin, por
  área › Cargas en Excel», «Seguridad › Admin»). La plataforma cubre uno de los ocho y con otros límites (C-E13).
- **Por qué ahora:** depende de PLAT-14 (las reglas de cada fila son las del alta de un producto). Si entra en la
  primera entrega: P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Las reglas de cada campo del producto (puntos, stock, categoría, marca): PLAT-14. Aquí, el mecanismo del lote.
  Fijar stock después del alta (`updateStock`): PLAT-15.
- Siete de los ocho formatos de la referencia no tienen lote en el contrato: marcas y categorías (hueco, P-10),
  locales (no existen, PLAT-14 P-01), beneficios reutilizables, cupones (precarga) y cupones automáticos (PLAT-18),
  y usuarios de promociones (hueco de PLAT-16). Sólo «beneficios» tiene lote: `bulkUpsertProducts` (S-01).
- El Excel de filas con error para descargar, guardado 120 minutos y borrado al cerrar sesión en la referencia
  («Plataforma en AWS › Redis»): la plataforma devuelve `errors[]` en el estado del lote, que «reemplazan el
  'descargar-excel-error'» (`admin-cobertura.html`); quién arma el Excel: P-04.
- El histórico del archivo cargado (en la referencia, en S3 salvo la precarga manual): no está en el contrato (P-11).
- La integración con un ERP: ADR-007 está pendiente y «se decide después de estabilizar la carga por archivo».
- Acreditar puntos o registrar participantes en lote: PLAT-8 y participantes-membresias, fuera de esta historia.
- Subir una imagen suelta (`uploadAsset`): PLAT-14.
- La autorización por canal y rol (lotes de catálogo: Admin bespoke, Admin SaaS con `OWNER` u `OPERATOR` y la
  Consola para el catálogo inicial; `ANALYST` no escribe): la aplica el Gateway
  (`contratos/portal/guias/gateway-autorizacion.html`), no este Core.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | El beneficio de la aplicación de referencia es un `Product` (PLAT-14 S-01), así que su formato «beneficios» es `bulkUpsertProducts` | Arquitectura | Pendiente |
| S-02 | 1 MB = 1.048.576 bytes: el Excel admite hasta 10.485.760 bytes y el comprimido hasta 104.857.600, los dos incluidos | Arquitectura | Pendiente |
| S-03 | Un `X-UIRequest` con firma no válida, `aud` de otro Core o caducado responde 401 (`Unauthorized`) | Arquitectura | Pendiente |
| S-04 | Misma `Idempotency-Key` y mismo archivo → 202 con el mismo `batchId`, sin lote nuevo. T-03 dice «200 con el resultado original», pero el contrato sólo declara 202 (P-07) | Arquitectura | Pendiente |
| S-05 | `rowIndex` cuenta desde 1 la primera fila de datos (sin la cabecera) y, en un comprimido, el primer archivo | QA | Pendiente |
| S-06 | Una fila es inválida si su producto no se podría crear con `createProduct` (PLAT-14): falta `name`, `categoryId` o `points`, `points` < 1, `stock` < 0 o categoría inexistente | Arquitectura | Pendiente |
| S-07 | `COMPLETED_WITH_ERRORS` = terminó con al menos una fila fallida; `FAILED` = el archivo entero no se pudo procesar | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; «ahora» = 2026-12-01T10:00:00-05:00. Salvo que el CA diga otra cosa, cada llamada lleva
`Authorization`, `X-Correlation-Id` y un `X-UIRequest` válido de `prg_bim` (`aud` `core-catalogo`, `channel`
`ADMIN`; P-E06); `{catalogId}` es `cat_bim_main`, y cada subida, una `Idempotency-Key` nueva y el archivo en el
campo `file` (`multipart/form-data`). «Problem» = `application/problem+json` con `type`, `title`, `status` y
`correlationId` (T-02). «Al terminar» = cuando `getBulkProductsStatus` o `getAssetBatchStatus` deja `PROCESSING`.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `bulkUpsertProducts` con `p17-validos.xlsx` (3 filas válidas) y `notes` «Carga sintética de prueba» | 202 con `batchId` `bat_…`, `fileName` `p17-validos.xlsx` y `statusUrl` `/api/v1/catalogs/cat_bim_main/product-batches/{batchId}` |
| CA-02 | El lote de CA-01, al terminar | `getBulkProductsStatus` → 200 con `status` `COMPLETED`, `totalRows` 3, `processed` 3, `succeeded` 3, `failed` 0 y sin `errors`; `listProducts` `query=Lote` devuelve los 3 productos |
| CA-03 | `getBulkProductsStatus` `bat_p17n01` (lote en curso) | 200 con `status` `PROCESSING`, `totalRows` 340 y `processed` 120 |
| CA-04 | `bulkUpsertProducts` con `p17-mixto.xlsx`: fila 1 válida, fila 2 con `points` 0, fila 3 con `categoryId` `ctg_p17n99`, fila 4 válida | Al terminar: `COMPLETED_WITH_ERRORS`, `totalRows` 4, `succeeded` 2, `failed` 2 y `errors` con `rowIndex` 2 y 3 (S-05), cada uno con un `problem` RFC 9457 (`type`: P-07); las filas 1 y 4 quedan creadas (S-06, S-07) |
| CA-05 | Frontera de tamaño: `p17-limite.xlsx` (10.485.760 bytes) y `p17-excede.xlsx` (10.485.761 bytes) | 202 con su `batchId`; 413 Problem y ningún lote (S-02) |
| CA-06 | Frontera de filas: `p17-10000.xlsx` (10.000 filas válidas) y `p17-10001.xlsx` (10.001 filas) | 202; 413 Problem y ningún lote. El contrato dice «~10.000 filas»: la frontera exacta depende de P-02 |
| CA-07 | Se repite CA-01 con la misma clave y el mismo archivo; después con la misma clave y `p17-mixto.xlsx` | 202 con el mismo `batchId` y ningún lote nuevo (S-04); 409 Problem (T-03) |
| CA-08 | `bulkUpsertProducts` sin el campo `file` | 400 Problem y ningún lote |
| CA-09 | `getBulkProductsStatus` `bat_p17n99`; `getBulkProductsStatus` `bat_p17t01` por `cat_el-tornillo_main` | 404 Problem; 403 Problem, sin datos del lote (T-05) |
| CA-10 | `createAssetBatch` con `p17-imagenes.zip` (`prd_p17n01.png`, `prd_p17n02.png`); después con `p17-imagenes.rar` (los mismos archivos) | 202 con `batchId`, `fileName` y `statusUrl` `/api/v1/catalogs/cat_bim_main/asset-batches/{batchId}`; el RAR, también 202 |
| CA-11 | El lote ZIP de CA-10, al terminar | `getAssetBatchStatus` → 200 con `COMPLETED`, `totalRows` 2, `succeeded` 2, `failed` 0; `getProduct` `prd_p17n01` y `prd_p17n02` incluyen en `images` la URL de su imagen (reemplaza o se suma: P-05) |
| CA-12 | `createAssetBatch` con `p17-sin-producto.zip` (1.º `prd_p17n01.png`, 2.º `prd_p17n99.png`) | Al terminar: `COMPLETED_WITH_ERRORS`, `succeeded` 1, `failed` 1, `errors` con `rowIndex` 2 (S-05) y `problem.type` `https://apis.promotick.com/problems/asset-not-matched`, `status` 422 |
| CA-13 | Frontera de tamaño: `p17-zip-limite.zip` (104.857.600 bytes) y `p17-zip-excede.zip` (104.857.601 bytes) | 202; 413 Problem y ningún lote (S-02) |
| CA-14 | Se repite CA-10 (ZIP) con la misma clave y `p17-sin-producto.zip` | 409 Problem y ningún lote nuevo (T-03) |
| CA-15 | `getAssetBatchStatus` `bat_p17n98`; `getAssetBatchStatus` `bat_p17t02` por `cat_el-tornillo_main` | 404 Problem; 403 Problem (T-05) |
| CA-16 | `bulkUpsertProducts` y `createAssetBatch` con `{catalogId}` `cat_el-tornillo_main` | 403 Problem y ningún lote (T-05). Catálogo inexistente: P-09 |
| CA-17 | CA-01 o CA-10 sin `Authorization`, o con un `X-UIRequest` firmado con otra llave, con `aud` `core-puntos` o caducado (`exp` = ahora − 1 s) | 401 Problem (S-03) y ningún lote |
| CA-18 | `getCatalog` `cat_bim_main` devuelve `version` 7; termina el lote de CA-01 | `getCatalog` devuelve una `version` mayor que 7 y `listProducts` ya trae los productos nuevos, sin esperar a que caduque la caché (ADR-003; una versión por lote o por fila: P-12) |
| CA-19 | La base de datos falla al recibir CA-01 | 500 Problem con `correlationId` igual al `X-Correlation-Id`; ningún lote creado. Fallo a mitad del proceso: P-06 |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de `contratos/apis/core-catalogo/v0.1.0/openapi.yaml`, salvo que se diga otra cosa):
- `bulkUpsertProducts`: «alta/actualización masiva subiendo el archivo Excel tal cual»; Excel (.xlsx) o CSV de
  «hasta ~10.000 filas / 10 MB» (`BulkFileUpload`), más un `notes` opcional para auditoría; más grande → 413.
  Columnas: `name`, `categoryId`, `brandId`, `points`, `regularPoints`, `stock`, `imageUrl`; `brand` (texto libre)
  se acepta sólo durante la migración. «Filas inválidas no frenan el lote: se reportan una a una en el estado».
- `createAssetBatch`: ZIP o RAR de 100 MB como máximo (413); las imágenes se asocian a productos por nombre de
  archivo, «convención: `{sku|productId}.png`»; errores por archivo, con `asset-not-matched` cuando no hay producto.
- `BatchStatus`: `PROCESSING`, `COMPLETED`, `COMPLETED_WITH_ERRORS` o `FAILED`; `totalRows`, `processed`,
  `succeeded`, `failed` y `errors[]` con `rowIndex` y un `problem` RFC 9457. En `asset-batches` cada «fila» es un
  archivo del comprimido.
- Guía de estilo, «Cargas masivas»: archivo tal cual (`multipart/form-data`, campo `file`) → `202` + `batchId` +
  `statusUrl`; nunca filas JSON en el cuerpo. Altas con `Idempotency-Key` (T-03); otro tenant → 403 y no existe →
  404 (T-05); contract test (T-06); traza y log con `correlationId` (T-07).
- Toda escritura incrementa la versión del catálogo y publica `catalog.updated.v1` (ADR-003).
- La referencia valida cada carga al momento, admite Excel de hasta 20 MB y ofrece el Excel de errores durante 120
  minutos; la plataforma procesa en lote asíncrono con ~10.000 filas / 10 MB (C-E13). La integración ERP sigue
  pendiente (ADR-007).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Tamaño del Excel | 10.485.760 / 10.485.761 bytes | 202 / 413 (S-02) |
| Filas del Excel | 10.000 / 10.001 | 202 / 413 (frontera exacta: P-02) |
| Tamaño del comprimido | 104.857.600 / 104.857.601 bytes | 202 / 413 (S-02) |
| Todas las filas válidas | 3 de 3 | `COMPLETED`, `failed` 0 |
| Filas inválidas entre válidas | 2 de 4 | `COMPLETED_WITH_ERRORS`; las válidas se crean |
| Imagen sin producto | `prd_p17n99.png` | Error de ese archivo, `asset-not-matched` |
| Comprimido RAR | `p17-imagenes.rar` | 202, igual que el ZIP |
| Misma clave | Mismo archivo / otro archivo | Mismo `batchId` (S-04) / 409 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: PLAT-17 es una capacidad de core-catalogo, sin pantallas. La subida, la plantilla y la descarga de
errores del Admin de la aplicación cliente quedan fuera de la épica (épica §0). Lo que el Core responde:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 202 | Lote aceptado (productos o imágenes) | `BatchAccepted`: `batchId`, `fileName`, `statusUrl` |
| 200 | Consulta del estado de un lote | `BatchStatus` con `status` y, si hay fallos, `errors[]` |
| 400 | Request malformado (sin `file`) | Problem |
| 401 | Sin token o `X-UIRequest` no válido (S-03) | Problem |
| 403 | Catálogo o lote de otro tenant | Problem |
| 404 | Lote que no existe en el tenant | Problem |
| 409 | `Idempotency-Key` reutilizada con otro archivo | Problem |
| 413 | Excel de más de ~10.000 filas o 10 MB; comprimido de más de 100 MB | Problem (`type`: P-07) |
| 500 | Error interno al recibir el archivo | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: `qa/casos/datos-sinteticos.md` (programas `prg_bim` y `prg_el-tornillo`, catálogos `cat_bim_main` y
`cat_el-tornillo_main`) más los de esta historia. «Ahora» = **2026-12-01T10:00:00-05:00**. Los archivos se generan
al preparar la prueba, con datos inventados; las columnas siguen la lista del contrato (plantilla: P-08).

| Id | Qué es | Datos | Para qué |
|----|--------|-------|----------|
| `cat_bim_main` | Catálogo | `version` 7 | CA-18 |
| `ctg_p17n01` | Categoría de `cat_bim_main` | «Categoría Sintética Lote» | Filas válidas |
| `brd_p17n01` | Marca de `bim` | «Marca Sintética Lote», `ACTIVE` | Filas válidas |
| `prd_p17n01`, `prd_p17n02` | Productos de `cat_bim_main` | «Beneficio Sintético Con Imagen 1» y «… 2», sin imágenes | CA-10…CA-12 |
| `bat_p17n01` | Lote de productos de `cat_bim_main` | `PROCESSING`, `totalRows` 340, `processed` 120 | CA-03 |
| `bat_p17t01` | Lote de productos de `cat_el-tornillo_main` | `COMPLETED` | CA-09 |
| `bat_p17t02` | Lote de imágenes de `cat_el-tornillo_main` | `COMPLETED` | CA-15 |
| `bat_p17n99`, `bat_p17n98`, `ctg_p17n99`, `prd_p17n99` | — | No existen | CA-04, CA-09, CA-12, CA-15 |
| `p17-validos.xlsx` | Excel | Tres filas con `ctg_p17n01`: «Beneficio Sintético Lote 1» (1 punto, `stock` 0), «… Lote 2» (4.999 puntos, `stock` 10) y «… Lote 3» (`brd_p17n01`, 1.000 puntos) | CA-01, CA-02, CA-07, CA-18, CA-19 |
| `p17-mixto.xlsx` | Excel | Fila 1 y fila 4 válidas; fila 2 con `points` 0; fila 3 con `categoryId` `ctg_p17n99` | CA-04, CA-07 |
| `p17-limite.xlsx`, `p17-excede.xlsx` | Excel | 10.485.760 y 10.485.761 bytes | CA-05 |
| `p17-10000.xlsx`, `p17-10001.xlsx` | Excel | 10.000 y 10.001 filas válidas, menos de 10 MB | CA-06 |
| `p17-imagenes.zip`, `p17-imagenes.rar` | Comprimidos | `prd_p17n01.png` y `prd_p17n02.png` | CA-10, CA-11, CA-14 |
| `p17-sin-producto.zip` | Comprimido | 1.º `prd_p17n01.png`, 2.º `prd_p17n99.png` | CA-12, CA-14 |
| `p17-zip-limite.zip`, `p17-zip-excede.zip` | Comprimidos | 104.857.600 y 104.857.601 bytes | CA-13 |

Datos que faltan y hay que crear: todos los de esta tabla, en la sección «Datos sintéticos» de
`qa/casos/PLAT-17-carga-catalogo.md` cuando exista.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | La carga es «alta/actualización», pero las columnas no traen `id` ni `sku`: ¿cómo sabe el Core que una fila actualiza un producto existente? ¿La columna `stock` fija el stock de un producto existente, que `updateProduct` no deja editar? | Arquitectura | 2026-11-24 | — |
| P-02 | ¿Cuáles son los máximos exactos («~10.000 filas / 10 MB»)? Pasar de filas, ¿se rechaza con 413 al subir o falla el lote? ¿Valen para la aplicación de referencia, que admite Excel de 20 MB (C-E13)? | Arquitectura | 2026-11-24 | — |
| P-03 | ¿Qué archivos admite la carga: sólo .xlsx, también CSV (el contrato lo admite) o .xls? ¿Qué pasa con un Excel sin filas? | Negocio | 2026-11-24 | — |
| P-04 | ¿Quién genera el Excel de filas con error: el Core (p. ej. `format=xlsx` en el estado del lote) o la aplicación cliente desde `errors[]`? ¿Cuánto tiempo se conserva el estado del lote (la referencia guarda los errores 120 minutos)? | Arquitectura | 2026-11-24 | — |
| P-05 | `Product` no tiene `sku`: ¿la imagen se nombra sólo por `productId`? ¿Sólo `.png`, o también jpg y webp (`uploadAsset` los admite)? ¿Un SVG dentro del comprimido es un error de ese archivo (la referencia no admite SVG)? ¿La imagen reemplaza `images` o se suma? | Arquitectura | 2026-11-24 | — |
| P-06 | ¿Un archivo que no es Excel o CSV, o sin las columnas obligatorias, da 400 al subir o un lote `FAILED`? ¿Si fallan todas las filas es `FAILED` o `COMPLETED_WITH_ERRORS`? ¿Qué queda creado si el Core cae a mitad del lote? (S-07) | Arquitectura | 2026-11-24 | — |
| P-07 | ¿Qué `type` llevan los Problem de cada fila (salvo `asset-not-matched`) y el 413? ¿Repetir con la misma clave y el mismo archivo devuelve 202 o 200 (S-04, T-03)? | Arquitectura | 2026-11-24 | — |
| P-08 | «La plantilla oficial se publica en el portal», pero no está en `contratos/portal/`: ¿quién la publica y con qué columnas? Faltan `description`, `redemptionLimit` y más de una imagen | Arquitectura | 2026-11-24 | — |
| P-09 | `bulkUpsertProducts` y `createAssetBatch` no declaran 404: ¿qué responden con un catálogo que no existe en el tenant? | Arquitectura | 2026-11-24 | — |
| P-10 | ¿Hacen falta lotes de marcas y categorías (formatos de la referencia)? Si sí, ADR y cambio de contrato; si no, ¿quedan fuera? | Jefe de proyecto | 2026-11-24 | — |
| P-11 | ¿La plataforma guarda el archivo cargado como histórico, como la referencia? ¿Quién lo consulta? | Negocio | 2026-11-24 | — |
| P-12 | Un lote, ¿incrementa la versión del catálogo y publica `catalog.updated.v1` una vez o una por fila? | Arquitectura | 2026-11-24 | — |

Además, de la épica: P-E05 (quién traduce errores y lotes para la aplicación cliente), P-E06 (quiénes son los
operadores), P-E09 (definición de hecho), P-E10 (clave de Jira) y P-E11 (primera entrega).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) (fila PLAT-17; T-01…T-07, C-E13, C-E14) |
| Contrato | [`core-catalogo/v0.1.0/openapi.yaml`](../../contratos/apis/core-catalogo/v0.1.0/openapi.yaml): `bulkUpsertProducts`, `getBulkProductsStatus`, `createAssetBatch`, `getAssetBatchStatus`; `getCatalog` y `getProduct` (comprobaciones) |
| ADR | [`ADR-003`](../../contratos/adrs/ADR-003.md) (caché y versión), [`ADR-007`](../../contratos/adrs/ADR-007.md) (integración ERP, pendiente) |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) («Cargas masivas»), [`admin-cobertura.html`](../../contratos/portal/guias/admin-cobertura.html), [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance): «El Admin, por área › Cargas en Excel»; [«Seguridad › Admin»](../referencia/bim-beneficios-arquitectura-v2.html#seguridad); [«Plataforma en AWS › Redis»](../referencia/bim-beneficios-arquitectura-v2.html#aws) |
| Datos sintéticos | [`datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-17-carga-catalogo.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-17-carga-catalogo.md` |
| Historia en Jira | pendiente (P-E10) |
| Pull request | pendiente |
