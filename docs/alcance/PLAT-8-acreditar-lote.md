# PLAT-8 · Acreditar puntos en lote por archivo

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-8 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **operador del programa** quiero **subir un archivo con miles de acreditaciones y consultar cómo terminó cada
> fila** para **cargar los puntos de muchos participantes de una vez, sin bloquear el Admin y sabiendo qué filas
> corregir**.

**Fuentes:** `contratos/apis/core-puntos/v0.1.0/openapi.yaml` (`info`, `createBulkAccrual`, `getBulkAccrualStatus`,
schemas `AccrualRequest`, `Reference`, `Movement`, `BatchAccepted`, `BatchStatus`), `API-STYLE-GUIDE.md` «Cargas
masivas», `admin-cobertura.html`, `gateway-rutas.html` y la aplicación de referencia («Reglas del negocio › Puntos y
niveles», «Contratos de integración», «El Admin, por área › Cargas en Excel», «Plataforma en AWS»). Borrador propuesto
por la IA: lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el operador:** sube el archivo tal cual (hasta ~10.000 filas / 10 MB), recibe al momento un `batchId`
  y consulta el avance: filas procesadas, exitosas, fallidas y el motivo de cada error. Una fila mala no frena el lote
  (`createBulkAccrual`).
- **Qué consigue la aplicación cliente:** cargar puntos en volumen sin lógica propia de puntos. En Bim, el datalake
  envía «hasta 10 000 por envío» y espera «por cada evento, status, pointsAwarded, currentBalance y currentLevel»
  («Reglas del negocio › Puntos y niveles»): la plataforma lo resuelve con archivo y lote asíncrono (C-E08).
- **Por qué ahora:** depende de PLAT-7 (acreditación individual). Si entra en la primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Acreditar una sola vez por un hecho de negocio (`createAccrual`): PLAT-7. Saldo y movimientos: PLAT-9 y PLAT-10.
- El integrador externo: la API externa no tiene carga masiva y la ruta del lote es sólo de Admin y Admin SaaS
  (`gateway-rutas.html`; `admin-cobertura.html`: «solo Admin bespoke y Admin SaaS»). El envío JSON del datalake de Bim
  con respuesta por evento (C-E08) va con PLAT-19 y P-09.
- Puntos por código de evento (P-E12) y vencimiento por evento (C-E05, P-E07): PLAT-11.
- Aceleradores: fuera de la épica (§1); el contrato los aplica solos si hay uno `ACTIVE` (S-03).
- `referenceType=ACTION`: «REQUIERE VALIDACIÓN de negocio» en el contrato.
- Revertir una fila ya acreditada (`reverseMovement`) y el débito en lote (`createRedemptionBatch`): sin historia.
- La plantilla oficial «que se publica en el portal»: no está en `contratos/portal/` (P-08).
- El nivel del participante tras la carga: PLAT-12.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | Cada fila se valida como un `AccrualRequest`: `points` entero ≥ 1, `origin` `CARGA_MANUAL`, `referenceType` del enum `Reference.type`, `effectiveDate` fecha; el participante se busca por `documentType` + `documentNumber` en el programa del `X-UIRequest` | Arquitectura | Pendiente |
| S-02 | Una fila de un participante `DISABLED` falla igual que `createAccrual` («participante deshabilitado», 422) | Arquitectura | Pendiente |
| S-03 | En los datos de prueba no hay aceleradores `ACTIVE`: cada movimiento lleva `acceleratorId` null | QA | Pendiente |
| S-04 | Cada fila bien genera un `Movement` `CARGA_MANUAL` con su `reference`, `channel` del `X-UIRequest` y `createdBy` del operador | Arquitectura | Pendiente |
| S-05 | `COMPLETED` = todas las filas bien; `COMPLETED_WITH_ERRORS` = alguna con error; `processed` < `totalRows` mientras `status` es `PROCESSING` | Arquitectura | Pendiente |
| S-06 | Header obligatorio ausente o archivo ausente → 400; `X-UIRequest` no válido → 401; `correlationId` = `X-Correlation-Id`; fechas desde el `Clock` | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7. «Ahora» = 2026-12-01T10:00:00-05:00. `X-UIRequest` de `prg_bim`, canal `ADMIN_SAAS`, rol
`OPERATOR`, salvo que se diga otra cosa.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | Clave K1, `POST /points/accruals/bulk` con `carga_p8n01.xlsx` (9 filas) y `notes` "Carga sintética P8" | 202, `BatchAccepted` con `batchId` `bat_…`, `fileName` `carga_p8n01.xlsx`, `statusUrl` `/api/v1/points/accruals/bulk/{batchId}` |
| CA-02 | `GET` del lote de CA-01 una vez procesado | 200, `status` `COMPLETED_WITH_ERRORS`, `totalRows` 9, `processed` 9, `succeeded` 3, `failed` 6; `errors[]` con las filas 3 a 8 (numeración: P-04), cada una con un `problem` (`type`: P-05) |
| CA-03 | Tras CA-02 | El saldo disponible de `prt_p8n01` pasa de 0 a 101 (filas 1 y 2) y tiene dos movimientos `CARGA_MANUAL` de 100 y 1 con `reference` `INVOICE fac-p8-0001` y `ORDER ord-p8-0002`, `channel` `ADMIN_SAAS` (S-04; se ven con PLAT-9 y PLAT-10) |
| CA-04 | Tras CA-02 | `prt_p8n06`, que no tenía cuenta de puntos, queda con 20 puntos (fila 9): la cuenta se crea «de forma perezosa en la primera acumulación» (`info`) |
| CA-05 | Tras CA-02 | `prt_p8n02` (`DISABLED`, fila 4) y los documentos de las filas 5 y 6 no tienen movimientos nuevos; `prt_sint51` (fila 6, otro programa) no cambia |
| CA-06 | Lote `carga_p8n02.xlsx` (sólo las filas 1, 2 y 9 de `carga_p8n01.xlsx`, clave K2) | 202 y, procesado, `status` `COMPLETED`, `succeeded` 3, `failed` 0, sin `errors` |
| CA-07 | El lote de CA-01 con el procesador detenido tras la fila 2 | 200, `status` `PROCESSING`, `totalRows` 9, `processed` 2 (S-05) |
| CA-08 | K1 otra vez con `carga_p8n01.xlsx` / con `carga_p8n02.xlsx` | Pendiente de P-06 (el contrato sólo documenta 202) / 409, Problem; no se crea otro lote ni se acredita nada |
| CA-09 | Archivo de 12 MB; petición sin `file`; sin `Idempotency-Key` | 413, Problem / 400 / 400; no se crea lote. El límite exacto (~10.000 filas / 10 MB): P-07 |
| CA-10 | Rol `ANALYST` o canal `WEB` llaman a `createBulkAccrual` | 403, Problem; no se crea lote (`gateway-rutas.html`: sólo Admin y Admin SaaS; `ANALYST`, sin escrituras, ADR-020) |
| CA-11 | Sin `Authorization`; `X-UIRequest` de firma no válida, con `aud` `participantes-membresias` o con `exp` = ahora − 1 s | 401, Problem |
| CA-12 | `GET /points/accruals/bulk/bat_p8n51` (de `prg_el-tornillo`) / `…/bat_p8n99` | 403 (T-05) / 404, Problem |
| CA-13 | Fila con `effectiveDate` `2026-12-02` (futura) o vacía; fila de `prt_p8n03` (`BLOCKED`) o `prt_p8n04` (`PENDING_ACTIVATION`) | Pendiente de P-01 y P-02 |
| CA-14 | Lote nuevo (clave K3) con la fila 1 otra vez: `prt_p8n01`, `INVOICE fac-p8-0001`, ya acreditada en CA-01 | Pendiente de P-03 (en Bim, un `transactionId` repetido no suma: REPETIDO) |
| CA-15 | La base de datos falla al recibir el lote | 500, Problem con `correlationId`; no se crea lote ni se acredita nada |
| CA-16 | La base de datos falla al procesar la fila 2 de CA-01 | Pendiente de P-07 (¿fila con error o lote `FAILED`?); nunca una fila acreditada dos veces |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (del contrato salvo donde se indica):
- Archivo `.xlsx` o CSV tal cual (`multipart/form-data`, campo `file`, `notes` opcional); el Core interpreta, valida y
  procesa de forma asíncrona; 202 + `batchId` + `statusUrl`; nunca filas JSON en el cuerpo (`API-STYLE-GUIDE.md`).
- Máximo ~10.000 filas / 10 MB → 413. Columnas: `documentType`, `documentNumber`, `points`, `origin` (sólo
  `CARGA_MANUAL`), `referenceType`, `referenceId`, `effectiveDate`.
- «Filas inválidas no frenan el lote: se reportan una a una en el estado del batch» (`errors[]` con `rowIndex` y un
  Problem). Los errores por fila reemplazan la descarga del Excel de errores (`admin-cobertura.html`).
- `effectiveDate` es la fecha contable y «afecta el cálculo de vencimiento» (`AccrualRequest`); `Reference.type`:
  `ORDER`, `INVOICE`, `CAMPAIGN`, `TRAINING`, `ACTION`, `OTHER` (no existe `FLIGHT`).
- Una fila generada por el lote se puede revertir después sin tocar el `BatchStatus` (`reverseMovement`).
- Idempotencia del lote con `Idempotency-Key` (409 con otro archivo). Quién: Admin y Admin SaaS (`gateway-rutas.html`).
- En Bim: hasta 10 000 eventos por envío, respuesta por evento, `transactionId` repetido no suma, Excel de hasta
  20 MB con filas de error descargables durante 120 minutos («Puntos y niveles», «Cargas en Excel», «Plataforma en AWS
  › Redis»): C-E08 y C-E13.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Puntos en el límite inferior | `points` 1 / 0 | fila bien / fila con error (S-01) |
| Origen | `CARGA_MANUAL` / `CANJE_MANUAL` | fila bien / error |
| Tipo de referencia | `INVOICE` / `FLIGHT` | fila bien / error |
| Participante | `ACTIVE` del programa / `DISABLED` / de otro programa / inexistente | bien / error (S-02) / error / error |
| Participante sin cuenta de puntos | `prt_p8n06` | fila bien, cuenta creada |
| Fecha contable | ayer, hoy / futura, vacía | fila bien / P-01 |
| Tamaño | 9 filas / 12 MB | 202 / 413; justo en el límite: P-07 |
| Misma clave | mismo archivo / otro archivo | P-06 / 409 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad del Core de Puntos sin pantalla; el Admin que sube el archivo está fuera de la épica (§0).
Lo observable son las respuestas:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 202 | Lote aceptado | `BatchAccepted` (`batchId`, `fileName`, `statusUrl`) |
| 200 | Consulta del lote | `BatchStatus` (`status`, `totalRows`, `processed`, `succeeded`, `failed`, `errors[]`) |
| 400 | Sin archivo o sin header obligatorio | Problem (el contrato no nombra el `type`, P-05) |
| 401 | Sin Bearer; Bearer o `X-UIRequest` no válidos | Problem |
| 403 | Lote de otro tenant; rol o canal sin permiso | Problem |
| 404 | Lote inexistente | Problem |
| 409 | Clave reutilizada con otro archivo | Problem |
| 413 | Archivo por encima del máximo | Problem |
| 500 | Fallo interno | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base: `qa/casos/datos-sinteticos.md` (`prt_sint51` y DNI `00000051` en `prg_el-tornillo`). Propios de PLAT-8, todos en
`prg_bim`, con saldo disponible 0 salvo que se diga otra cosa:

| Id | Documento | Estado | Para qué |
|----|-----------|--------|----------|
| `prt_p8n01` | DNI `00000801` | `ACTIVE`, cuenta con 0 puntos | CA-02, CA-03, CA-14 |
| `prt_p8n02` | DNI `00000802` | `DISABLED` | CA-02, CA-05 |
| `prt_p8n03` / `prt_p8n04` | DNI `00000803` / `00000804` | `BLOCKED` / `PENDING_ACTIVATION` | CA-13 |
| `prt_p8n06` | DNI `00000806` | `ACTIVE`, sin cuenta de puntos | CA-04 |

`carga_p8n01.xlsx` (encabezado y 9 filas; `origin` `CARGA_MANUAL` salvo la fila 7):

| Fila | Documento | `points` | `referenceType` · `referenceId` | `effectiveDate` | Resultado |
|------|-----------|----------|----------------------------------|-----------------|-----------|
| 1 | DNI `00000801` | 100 | `INVOICE` · `fac-p8-0001` | 2026-11-30 | bien |
| 2 | DNI `00000801` | 1 | `ORDER` · `ord-p8-0002` | 2026-12-01 | bien |
| 3 | DNI `00000801` | 0 | `ORDER` · `ord-p8-0003` | 2026-12-01 | error: puntos |
| 4 | DNI `00000802` | 50 | `INVOICE` · `fac-p8-0004` | 2026-12-01 | error: deshabilitado |
| 5 | DNI `00000899` (no existe) | 50 | `INVOICE` · `fac-p8-0005` | 2026-12-01 | error: no existe |
| 6 | DNI `00000051` (otro programa) | 50 | `INVOICE` · `fac-p8-0006` | 2026-12-01 | error: no existe en el programa |
| 7 | DNI `00000801`, `origin` `CANJE_MANUAL` | 50 | `INVOICE` · `fac-p8-0007` | 2026-12-01 | error: origen |
| 8 | DNI `00000801` | 50 | `FLIGHT` · `vue-p8-0008` | 2026-12-01 | error: tipo de referencia |
| 9 | DNI `00000806` | 20 | `CAMPAIGN` · `cmp-p8-0009` | 2026-12-01 | bien |

- Lotes ya existentes: `bat_p8n51` (de `prg_el-tornillo`); `bat_p8n99` no existe. Claves K1
  `00000000-0000-4000-8000-000000000801`, K2 `…0802`, K3 `…0803`. El archivo de 12 MB se genera en la prueba.
- El Core de Participantes es un doble que resuelve documento → participante y su estado (P-10).

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Se admite una `effectiveDate` futura? ¿Y vacía (¿hoy en `America/Lima`?)? | Negocio | 2026-11-24 | — |
| P-02 | ¿Una fila de un participante `BLOCKED` o `PENDING_ACTIVATION` acredita o falla? | Negocio | 2026-11-24 | — |
| P-03 | ¿Una fila con el mismo `referenceType` + `referenceId` ya acreditado al mismo participante se rechaza (como el REPETIDO de Bim) o se acredita otra vez? ¿Y dos filas iguales en el mismo archivo? | Negocio | 2026-11-24 | — |
| P-04 | ¿`rowIndex` cuenta desde 1 con el encabezado como fila 1, o desde la primera fila de datos? | Arquitectura | 2026-11-24 | — |
| P-05 | ¿Qué `type` lleva cada error de fila (puntos, origen, referencia, documento, deshabilitado) y los 400, 403, 404 y 500? | Arquitectura | 2026-11-24 | — |
| P-06 | Misma `Idempotency-Key` y mismo archivo: ¿202 con el mismo `batchId`, o 200 como dice T-03? ¿Qué es «el mismo cuerpo» en `multipart`? | Arquitectura | 2026-11-24 | — |
| P-07 | ¿El límite es exacto (10.000 filas / 10 MB)? ¿Un archivo ilegible o sin una columna obligatoria da 400 o un lote `FAILED`? ¿Cuándo queda `FAILED`? | Arquitectura | 2026-11-24 | — |
| P-08 | ¿Dónde está la plantilla oficial de columnas, si acepta columnas en otro orden y si hay tope de `points` por fila (la API externa habla de «puntos fuera de rango»)? | Arquitectura | 2026-11-24 | — |
| P-09 | El datalake de Bim envía JSON y espera el resultado de cada evento en la respuesta: ¿acepta un resultado diferido por lote, o hace falta otra pieza? (C-E08, P-E05) | Arquitectura | 2026-11-24 | — |
| P-10 | ¿Cómo resuelve el Core de Puntos documento → `participantId` y su estado: llama al Core de Participantes por fila o tiene una copia? | Arquitectura | 2026-11-24 | — |
| P-11 | ¿Se publica `points.accrued.v1` por cada fila acreditada, como en `createAccrual`? | Arquitectura | 2026-11-24 | — |
| P-12 | ¿Cuánto tiempo se puede consultar el estado de un lote? (en Bim, las filas con error duran 120 minutos) | Negocio | 2026-11-24 | — |

De la épica le tocan P-E05 (adaptar canales o pieza intermedia), P-E07 (vencimiento por acreditación), P-E09,
P-E10, P-E11, P-E12 y P-E13; conflictos C-E08 (envío masivo), C-E13 (cargas), C-E05, C-E06, C-E01 y C-E11.

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Mapa de la épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | [`core-puntos/v0.1.0/openapi.yaml`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml): `createBulkAccrual`, `getBulkAccrualStatus` |
| ADR | La épica no asigna ADR a esta historia |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) «Cargas masivas», [`admin-cobertura.html`](../../contratos/portal/guias/admin-cobertura.html), [`gateway-rutas.html`](../../contratos/portal/guias/gateway-rutas.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance) «Reglas del negocio › Puntos y niveles», «Contratos de integración», «El Admin, por área › Cargas en Excel»; [«Plataforma en AWS › Redis»](../referencia/bim-beneficios-arquitectura-v2.html#aws) |
| Alcance relacionado | `PLAT-7-acreditar-puntos.md` (célula 2) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-8-acreditar-lote.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-8-acreditar-lote.md` |
| Historia en Jira | `PLAT-8` (provisional) |
| Pull request | pendiente |
