# PLAT-6 · Habilitar, deshabilitar y bloquear el canje de un participante

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-6 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **operador del programa** quiero **habilitar, deshabilitar o bloquear a un participante, bloquear sólo su canje
> y hacer esos cambios en lote con un archivo** para **decidir quién puede entrar y canjear, con el motivo registrado,
> sin borrar a nadie**.

**Fuentes:** `contratos/apis/participantes-membresias/v0.1.0/openapi.yaml` (`changeParticipantStatus`,
`changeRedemptionStatus`, `createParticipantStatusBatch`, `getParticipantStatusBatchStatus`, schemas `Participant`,
`ParticipantStatus`, `BatchAccepted`, `BatchStatus`), `API-STYLE-GUIDE.md` «Cargas masivas», `admin-cobertura.html`,
`gateway-autorizacion.html` y la aplicación de referencia («El modelo del negocio», «Contratos de integración»,
«Reglas del negocio › Canje», «El Admin, por área»). Borrador propuesto por la IA: lo revisa y aprueba una persona.

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el operador:** cambia el estado de un participante (`ACTIVE`, `DISABLED`, `BLOCKED`) con un motivo,
  y el login se ajusta en Keycloak; bloquea o habilita sólo el canje ante una disputa, sin tocar el login; y sube un
  archivo para cambiar muchos estados, con el resultado fila por fila.
- **Qué consigue la aplicación cliente:** en Bim, el participante está activo o inactivo y «uno inactivo no recibe
  token» ni canjea (-2) («Contratos de integración», «Reglas del negocio › Canje»). La plataforma tiene cuatro
  estados y un bloqueo de canje aparte (épica §4): esta historia los expone.
- **Por qué ahora:** depende de PLAT-5; si entra en la primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Registrar y consultar participantes: PLAT-5. Aprobar un registro pendiente (`approveParticipant`): sin historia (P-09).
- Qué hace el Core de Puntos con un participante `DISABLED` o con el canje bloqueado (`participant-disabled` en
  `createAccrual` y `createRedemption`): PLAT-7 y PLAT-13. Cómo se entera ese Core del estado: P-08.
- El token de 120 minutos de Bim y su caché de 5 minutos («Seguridad › Api»): el login es de Keycloak.
- Bloquear el canje en lote: el contrato no tiene esa operación; sólo el estado se cambia en lote.
- La pantalla del Admin, la descarga Excel del listado (PLAT-5) y el recálculo de niveles (PLAT-12).
- El participante técnico Precarga de Bim: la plataforma no lo tiene (PLAT-18).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | `PENDING_ACTIVATION` → `ACTIVE` se puede hacer con `changeParticipantStatus` («cubre parte del flujo», `admin-cobertura.html`) | Arquitectura | Pendiente |
| S-02 | El `statusUrl` del 202 es `/api/v1/participant-status-batches/{batchId}` (el ejemplo del schema compartido apunta a `participant-batches`) | Arquitectura | Pendiente |
| S-03 | Cada fila del lote aplica las mismas reglas que `changeParticipantStatus`, buscando al participante por `documentType` + `documentNumber` dentro del programa del `X-UIRequest` | Arquitectura | Pendiente |
| S-04 | `COMPLETED` = todas las filas bien; `COMPLETED_WITH_ERRORS` = alguna fila con error; `processed` < `totalRows` mientras `status` es `PROCESSING` | Arquitectura | Pendiente |
| S-05 | En las pruebas, Keycloak es un doble que registra si el login de cada participante está habilitado | Desarrollo | Pendiente |
| S-06 | Header obligatorio ausente o valor fuera del schema → 400; `X-UIRequest` no válido → 401; `correlationId` = `X-Correlation-Id`; fechas en UTC desde el `Clock` | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7. «Ahora» = 2026-12-01T10:00:00-05:00. `X-UIRequest` de `prg_bim`, canal `ADMIN_SAAS`, rol
`OPERATOR`, salvo que se diga otra cosa.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `prt_p6n01` (`ACTIVE`) → `{status: DISABLED, reason: "Baja sintética P6"}` | 200, `Participant` con `status` `DISABLED`, `updatedAt` `2026-12-01T15:00:00Z`; el doble de Keycloak deshabilita su login |
| CA-02 | `prt_p6n02` (`DISABLED`) → `{status: ACTIVE, reason: "Reactivación sintética P6"}` | 200, `status` `ACTIVE`; Keycloak habilita su login |
| CA-03 | `prt_p6n01` (`ACTIVE`) → `{status: BLOCKED, reason: "Bloqueo sintético P6"}` | 200, `status` `BLOCKED`; efecto en el login: P-01 |
| CA-04 | `prt_p6n04` (`PENDING_ACTIVATION`) → `ACTIVE` | 200, `status` `ACTIVE` (S-01) |
| CA-05 | `prt_sint01` (`ACTIVE`) → `PENDING_ACTIVATION` | 422, Problem; el estado no cambia («asignar `PENDING_ACTIVATION` a un participante ya activo») |
| CA-06 | `prt_p6n01` (`ACTIVE`) → `ACTIVE`; `prt_p6n02` (`DISABLED`) → `BLOCKED` | Pendiente de P-02 (transiciones) |
| CA-07 | Sin `reason`; `status` `INACTIVE` | 400, Problem; el estado no cambia |
| CA-08 | `PATCH /participants/prt_sint51/status` / `…/prt_sint99/status` | 403 (T-05) / 404, Problem |
| CA-09 | `prt_p6n03` (`ACTIVE`, canje habilitado) → `PATCH …/redemption-status` `{enabled: false, reason: "Disputa sintética P6"}` | 200, `redemptionEnabled` false, `status` `ACTIVE`; el login sigue habilitado en Keycloak |
| CA-10 | `prt_p6n05` (canje bloqueado) → `{enabled: true, reason: "Disputa cerrada P6"}` | 200, `redemptionEnabled` true |
| CA-11 | `{reason: "x"}` sin `enabled`; `enabled` "no" | 400, Problem |
| CA-12 | Canje de `prt_p6n02` (`DISABLED`) → `{enabled: false}`; `prt_p6n03` con `enabled` false → `false` | Pendiente de P-03 |
| CA-13 | Rol `ANALYST` o canal `WEB` llaman a cualquiera de las cuatro operaciones | 403, Problem; nada cambia (matriz del Gateway: «Gestión de participantes», sólo Admin y Admin SaaS; `ANALYST`, sin escrituras) |
| CA-14 | Sin `Authorization`; `X-UIRequest` de firma no válida, con `aud` `core-puntos` o con `exp` = ahora − 1 s | 401, Problem |
| CA-15 | Clave K1, `POST /participant-status-batches` con `estados_p6n01.xlsx` (las 5 filas de la sección 7) | 202, `BatchAccepted` con `batchId` `bat_…`, `fileName` `estados_p6n01.xlsx`, `statusUrl` (S-02) |
| CA-16 | `GET` del lote de CA-15 una vez procesado | 200, `status` `COMPLETED_WITH_ERRORS`, `totalRows` 5, `processed` 5, `succeeded` 2, `failed` 3; `errors[]` con las filas 3, 4 y 5 (numeración: P-04) y un `problem` en cada una (`type`: P-06) |
| CA-17 | Tras CA-16 | `prt_p6n11` está `DISABLED` y su login deshabilitado; `prt_p6n12` está `ACTIVE`; `prt_p6n13` sigue `ACTIVE`; `prt_sint51` no cambia |
| CA-18 | Lote `estados_p6n02.xlsx` con las 2 filas válidas de CA-15 | 202 y, procesado, `status` `COMPLETED`, `succeeded` 2, `failed` 0, sin `errors` |
| CA-19 | El lote de CA-15 mientras se procesa (procesador detenido tras la fila 2) | 200, `status` `PROCESSING`, `totalRows` 5, `processed` 2 (S-04) |
| CA-20 | K1 con el mismo archivo / con `estados_p6n02.xlsx` | Pendiente de P-05 (el contrato no documenta 200) / 409, Problem; no se crea otro lote |
| CA-21 | Archivo de 12 MB; petición sin `file`; sin `Idempotency-Key` | 413, Problem / 400 / 400; no se crea lote. El límite exacto (~10.000 filas / 10 MB): P-07 |
| CA-22 | `GET /participant-status-batches/bat_p6n51` (de `prg_el-tornillo`) / `…/bat_p6n99` | 403 / 404, Problem |
| CA-23 | La base de datos falla al recibir el lote o en CA-01 | 500, Problem con `correlationId`; no se crea lote ni cambia el estado |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (del contrato salvo donde se indica):
- Cuatro estados: `ACTIVE`, `PENDING_ACTIVATION`, `DISABLED`, `BLOCKED` (`ParticipantStatus`). El cambio exige
  `reason` (auditoría) y «se sincroniza con Keycloak (deshabilitar aquí también deshabilita el login)».
- Transición no permitida → 422; el contrato sólo da un ejemplo (`PENDING_ACTIVATION` a un activo).
- `redemptionEnabled` (por defecto true) es independiente del login: «un participante ACTIVE puede tener el canje
  bloqueado». `changeRedemptionStatus` exige `enabled` y `reason` y no toca el estado.
- Lote: archivo `.xlsx` o CSV tal cual (`multipart/form-data`, campo `file`, `notes` opcional), máximo ~10.000 filas /
  10 MB (413); columnas `documentType`, `documentNumber`, `status` (`ACTIVE`, `DISABLED` o `BLOCKED`), `reason`;
  asíncrono, 202 + `batchId` + `statusUrl`; estado con `errors[]` por fila (`API-STYLE-GUIDE.md` «Cargas masivas»).
- Quién: Admin y Admin SaaS (`gateway-rutas.html`); el rol `ANALYST` no escribe (ADR-020). Aislamiento T-05.
- En Bim: activo o inactivo; el inactivo no recibe token ni canjea (-2) («Contratos de integración», «Reglas del
  negocio › Canje»); el cambio es uno a uno en el Admin («El Admin, por área › Catálogo y contenido»).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Deshabilitar / rehabilitar | `ACTIVE` → `DISABLED` → `ACTIVE` | 200 y login deshabilitado / habilitado |
| Volver a pendiente | `ACTIVE` → `PENDING_ACTIVATION` | 422 |
| Activar un pendiente | `PENDING_ACTIVATION` → `ACTIVE` | 200 (S-01) |
| Mismo estado; `DISABLED` → `BLOCKED` | — | P-02 |
| Canje | `true` → `false` → `true` | 200, `status` intacto |
| Estado en el lote | `ACTIVE`, `DISABLED`, `BLOCKED` / `PENDING_ACTIVATION` | fila bien / fila con error |
| Documento en el lote | del programa / de otro programa / inexistente | fila bien / error / error |
| Tamaño del archivo | 3 KB / 12 MB | 202 / 413; justo en el límite: P-07 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad del Core de Participantes sin pantalla; el Admin de la aplicación cliente está fuera de la
épica (§0). Lo observable son las respuestas:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 200 | Estado o canje cambiados; consulta de un lote | `Participant`; `BatchStatus` |
| 202 | Lote aceptado | `BatchAccepted` (`batchId`, `fileName`, `statusUrl`) |
| 400 | Cuerpo, header o archivo ausentes o fuera del schema | Problem (el contrato no nombra el `type`, P-06) |
| 401 | Sin Bearer; Bearer o `X-UIRequest` no válidos | Problem |
| 403 | Participante o lote de otro tenant; rol o canal sin permiso | Problem |
| 404 | Participante o lote inexistentes | Problem |
| 409 | Clave reutilizada con otro archivo | Problem |
| 413 | Archivo por encima del máximo | Problem |
| 422 | Transición de estado no permitida | Problem |
| 500 | Fallo interno | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base: `qa/casos/datos-sinteticos.md` (`prt_sint01` `ACTIVE`, `prt_sint51` en `prg_el-tornillo`, `prt_sint99`
inexistente). Propios de PLAT-6, todos en `prg_bim` y con correo `…@example.com`:

| Id | Documento | Estado · canje | Para qué |
|----|-----------|----------------|----------|
| `prt_p6n01` | DNI `00000601` | `ACTIVE` · habilitado | CA-01, CA-03, CA-06 |
| `prt_p6n02` | DNI `00000602` | `DISABLED` · habilitado | CA-02, CA-06, CA-12 |
| `prt_p6n03` | DNI `00000603` | `ACTIVE` · habilitado | CA-09, CA-12 |
| `prt_p6n04` | DNI `00000604` | `PENDING_ACTIVATION` · habilitado | CA-04 |
| `prt_p6n05` | DNI `00000605` | `ACTIVE` · bloqueado | CA-10 |
| `prt_p6n11` / `prt_p6n12` / `prt_p6n13` | DNI `00000611` / `00000612` / `00000613` | `ACTIVE` / `DISABLED` / `ACTIVE` | CA-15 a CA-19 |

`estados_p6n01.xlsx` (encabezado y 5 filas; `estados_p6n02.xlsx` = sólo las filas 1 y 2):

| Fila | `documentType` · `documentNumber` | `status` | `reason` | Resultado |
|------|-----------------------------------|----------|----------|-----------|
| 1 | DNI `00000611` | `DISABLED` | Baja lote P6 | bien |
| 2 | DNI `00000612` | `ACTIVE` | Alta lote P6 | bien |
| 3 | DNI `00000613` | `PENDING_ACTIVATION` | Lote P6 | error: estado no admitido en el lote |
| 4 | DNI `00000051` (sólo en `prg_el-tornillo`) | `BLOCKED` | Lote P6 | error: no existe en el programa |
| 5 | DNI `00000699` (no existe) | `DISABLED` | Lote P6 | error: no existe |

- Lotes ya existentes: `bat_p6n51` (de `prg_el-tornillo`); `bat_p6n99` no existe. Clave K1
  `00000000-0000-4000-8000-000000000601`. Archivo de 12 MB generado en la prueba con filas válidas repetidas.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Qué diferencia hay entre `DISABLED` y `BLOCKED`? ¿`BLOCKED` también deshabilita el login? ¿A cuál equivale el «inactivo» de Bim? | Negocio | 2026-11-24 | — |
| P-02 | ¿Qué transiciones se admiten (p. ej. `DISABLED` → `BLOCKED`, `BLOCKED` → `ACTIVE`) y qué responde repetir el estado actual: 200 sin efecto o 422? | Negocio | 2026-11-24 | — |
| P-03 | ¿Se puede bloquear el canje de un participante `DISABLED`? ¿Repetir el mismo `enabled` es 200 sin efecto? | Negocio | 2026-11-24 | — |
| P-04 | ¿`rowIndex` cuenta desde 1 con el encabezado como fila 1, o desde la primera fila de datos? | Arquitectura | 2026-11-24 | — |
| P-05 | Misma `Idempotency-Key` y mismo archivo: ¿202 con el mismo `batchId`, o 200 como dice T-03? ¿Qué es «el mismo cuerpo» en `multipart` (bytes del archivo y `notes`)? | Arquitectura | 2026-11-24 | — |
| P-06 | ¿Qué `type` lleva cada error de fila (estado no admitido, documento inexistente, transición) y los 400, 403, 404, 422 y 500? | Arquitectura | 2026-11-24 | — |
| P-07 | ¿El límite es exacto (10.000 filas / 10 MB)? ¿Se rechaza con 413 al recibir el archivo o el lote termina `FAILED`? ¿Cuándo un lote queda `FAILED`? | Arquitectura | 2026-11-24 | — |
| P-08 | ¿Cómo sabe el Core de Puntos que un participante está `DISABLED` o tiene el canje bloqueado, y qué `type` devuelve el canje con `redemptionEnabled` false? | Arquitectura | 2026-11-24 | — |
| P-09 | `approveParticipant` no está en ninguna historia: ¿la aprobación entra en la épica, y por PLAT-6? | Jefe de proyecto | 2026-11-24 | — |
| P-10 | ¿`reason` puede ir vacío en la operación y en el lote? ¿Una fila repetida del mismo participante en un lote se aplica dos veces? | Negocio | 2026-11-24 | — |
| P-11 | Si Keycloak falla al sincronizar un cambio, ¿se deshace el estado (500) o queda aplicado? ¿Y en una fila de lote? | Arquitectura | 2026-11-24 | — |

De la épica le tocan P-E09, P-E10, P-E11 y P-E13; conflictos C-E06 (código -2 frente a Problem), C-E13 (cargas), C-E01
y C-E11. Hueco de la épica: Bim tiene dos estados; la plataforma, cuatro y un bloqueo de canje aparte (P-01).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Mapa de la épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | [`participantes-membresias/v0.1.0/openapi.yaml`](../../contratos/apis/participantes-membresias/v0.1.0/openapi.yaml): `changeParticipantStatus`, `changeRedemptionStatus`, `createParticipantStatusBatch`, `getParticipantStatusBatchStatus` |
| ADR | [ADR-020](../../contratos/adrs/ADR-020.md) (roles del Admin SaaS); la épica no asigna ADR a esta historia |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) «Cargas masivas», [`admin-cobertura.html`](../../contratos/portal/guias/admin-cobertura.html), [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance) «El modelo del negocio», «Reglas del negocio › Canje», «Contratos de integración», «El Admin, por área» |
| Alcance relacionado | [`PLAT-5-registro-participante.md`](PLAT-5-registro-participante.md) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-6-estado-participante.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-6-estado-participante.md` |
| Historia en Jira | `PLAT-6` (provisional) |
| Pull request | pendiente |
