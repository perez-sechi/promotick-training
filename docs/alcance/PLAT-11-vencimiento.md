# PLAT-11 · Vencer los puntos según la política del programa

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-11 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **operador del programa** (y el **scheduler**, que corre el proceso cada día) quiero **configurar la regla de
> vencimiento de los puntos y aplicarla en corridas registradas, programadas o lanzadas a mano** para **que el saldo
> deje de contar los puntos vencidos y cada corrida quede auditada**.

**Fuentes:** core-puntos `getExpirationPolicy`, `updateExpirationPolicy`, `createJobRun` (`jobType`
`POINTS_EXPIRATION`), `listJobRuns` y `getJobRun`; la épica [`PLAT-1-epica.md`](PLAT-1-epica.md) (C-E05, P-E07);
Bim, «Reglas del negocio › Puntos y niveles» y «Plataforma en AWS › Tarea programada». Borrador de la IA: lo revisa
y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el operador:** fija cómo vencen los puntos del programa (`FIXED_DATE`, `ROLLING_MONTHS` o `NONE`)
  y con cuántos días de anticipación se avisa (`reminders`), y puede lanzar una corrida fuera de calendario. Cada
  corrida, manual o del scheduler, queda en un historial con quién la disparó y su resultado (core-puntos
  `createJobRun`, `listJobRuns`: «la vista de auditoría que el monolito no tiene»).
- **Qué consigue el participante:** su saldo refleja lo vencido: cada corrida genera movimientos `VENCIMIENTO` y
  `Balance.expired` es su resultado (core-puntos `getExpirationPolicy`).
- **Qué consigue la aplicación de referencia:** en Bim los puntos vencen («Reglas del negocio › Puntos y niveles»)
  y sólo cuentan los vigentes; el nivel (PLAT-12) depende de qué puntos siguen vivos.
- **Por qué ahora:** PLAT-12 depende de ella (épica §4). Si entra en la primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Vencer por acreditación (la `expirationDate` del evento, o su `date` más los días configurados), como Bim: la
  plataforma vence por política del programa (C-E05). Si se admite, es una ADR y un cambio de contrato (P-E07).
- El recálculo nocturno de niveles de las 00:05 de Lima: en Bim esa tarea es la de niveles («Plataforma en AWS ›
  Tarea programada»), no un vencimiento. Es de PLAT-12.
- Los otros procesos de `createJobRun`: `PERIOD_CLOSURE` y `ACCOUNT_STATEMENTS`. Ninguna historia de la épica los
  cubre.
- Emitir `points.expiring.v1` según `reminders` y enviar los correos `POINTS_EXPIRING` y `POINTS_EXPIRED`
  (plantillas de core-catalogo): el contrato no dice qué proceso los dispara (P-08). Aquí sólo se guardan los
  `reminders`.
- Mostrar el vencimiento de cada movimiento: PLAT-10 (P-04 de esa historia).
- Quién puede llamar: sólo los Admin (`portal/guias/gateway-autorizacion.html`, «Procesos programados» y «Política
  de vencimiento»); el rol `ANALYST` del Admin SaaS no escribe. Lo aplica el Gateway (PLAT-19, ADR-016).
- La infraestructura del scheduler (cómo se programa y dónde corre): P-03 y P-04.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | Una acumulación sin `effectiveDate` vence contando desde la fecha en que se registró. El contrato sólo dice que `effectiveDate` «afecta el cálculo de vencimiento» (core-puntos `AccrualRequest`) | Arquitectura | Pendiente |
| S-02 | El 202 de `createJobRun` devuelve la corrida en `QUEUED` («Corrida encolada»), con `participantsAffected` y `pointsAffected` en `null` («null mientras corre») | Arquitectura | Pendiente |
| S-03 | `triggeredBy` y `updatedBy` son el usuario del token (`usr_int_…`); `triggeredBy` es `scheduler` en las programadas (schema `JobRun`) | Arquitectura | Pendiente |
| S-04 | Los `VENCIMIENTO` llevan `channel` `JOB` también en una corrida manual (`Channel`: «JOB (procesos internos)») | Arquitectura | Pendiente |
| S-05 | Un `X-UIRequest` no válido (firma, `aud`, caducado o `jti` repetido) responde 401, como un token no válido (core-puntos `UIRequestHeader` dice «rechaza», sin código) | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; cada CA parte de ellos. `X-UIRequest` de `prg_bim` con `channel` `ADMIN`, llamada de
`usr_int_p11n01`. «Ahora» = 2026-12-01T10:00:00-05:00 (`2026-12-01T15:00:00Z`).

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | Política de `prg_bim` de la sección 7 | `getExpirationPolicy` → 200 · `mode` `ROLLING_MONTHS`, `monthsToExpire` 12, `reminders` [30, 7], `updatedAt` `2026-11-01T15:00:00Z`, `updatedBy` `usr_int_p11n01` |
| CA-02 | `PUT` con `mode` `FIXED_DATE`, `fixedMonth` 12, `fixedDay` 31, `reminders` [30, 7] | 200 · `ExpirationPolicy` con esos valores, `monthsToExpire` `null`, `updatedAt` `2026-12-01T15:00:00Z`; el `GET` siguiente devuelve lo mismo |
| CA-03 | Fecha fija a los dos lados del límite: `FIXED_DATE` 30/04 y 31/04; 29/02 y 30/02 | 30/04 → 200; 31/04 → 422 `invalid-fixed-date`. 29/02 → 200 (en años no bisiestos vence el 28); 30/02 → 422 `invalid-fixed-date` |
| CA-04 | `FIXED_DATE` sin `fixedDay`; `ROLLING_MONTHS` sin `monthsToExpire`; `reminders` [7, 7] | 422 en los tres (el contrato no nombra su `type`: P-05); el `GET` siguiente devuelve la política anterior |
| CA-05 | Límites del schema: `fixedMonth` 0 y 13, `fixedDay` 0 y 32, `monthsToExpire` 0, `reminders` [0], `mode` `DAYS` | 400 · `Problem` (`BadRequest`) en todos. En el límite válido: `fixedMonth` 1 y 12 (con `fixedDay` 31), `monthsToExpire` 1 y `reminders` [] (sin avisos) → 200 |
| CA-06 | `createJobRun` `{jobType: POINTS_EXPIRATION, cutoffDate: 2026-12-01}` con la clave K1 | 202 · `JobRun` con `id` `run_…`, `jobType` `POINTS_EXPIRATION`, `status` `QUEUED`, `triggeredBy` `usr_int_p11n01`, `cutoffDate` 2026-12-01, `participantsAffected` y `pointsAffected` `null` (S-02) |
| CA-07 | La corrida de CA-06, al terminar | `getJobRun` → `COMPLETED` con `startedAt` y `finishedAt`. `prt_p11n01` tiene un `VENCIMIENTO` de −300 y `getBalance` da `expired` 300, `available` 900. `prt_p11n03` (vence el 2026-12-02) no tiene `VENCIMIENTO` y sigue con `expired` 0. `pointsAffected` es la suma de los `VENCIMIENTO` de la corrida y `participantsAffected`, cuántos participantes tienen uno |
| CA-08 | Misma clave K1 y mismo cuerpo, después de CA-06 | 200 · el mismo `id` de corrida; ningún `VENCIMIENTO` nuevo |
| CA-09 | Clave K1 con `cutoffDate` 2026-11-30 | 409 · `Problem`; no se crea corrida |
| CA-10 | `run_p11n04` (`POINTS_EXPIRATION`, `RUNNING`) y un `createJobRun` `POINTS_EXPIRATION` con otra clave, K2 | 409 · `type` `job-already-running`; `listJobRuns` con `status` `RUNNING` sigue trayendo sólo `run_p11n04` |
| CA-11 | `X-UIRequest` de `prg_el-tornillo`, cuya política es `NONE`; `createJobRun` `POINTS_EXPIRATION` | 422 · `type` `expiration-policy-none`; no se crea corrida |
| CA-12 | Después de CA-07, `PUT` con `mode` `NONE`, `reminders` [] | 200. `prt_p11n01` conserva su `VENCIMIENTO` de −300 y `expired` 300: la política aplica hacia adelante y no recalcula lo ya vencido |
| CA-13 | `listJobRuns` con `jobType`=`POINTS_EXPIRATION`; con `status`=`FAILED`; con `size`=101 | 200 con `run_p11n01` (`triggeredBy` `scheduler`) y `run_p11n02`, sin `run_p11n03` (`ACCOUNT_STATEMENTS`); 200 con `run_p11n02` solo, `errorDetail` no nulo; 400 |
| CA-14 | `getJobRun` de `run_p11n51` (de `prg_el-tornillo`) y de `run_p11n99` (no existe) | 403 · `Problem` (`Forbidden`); 404 · `Problem` (`NotFound`) |
| CA-15 | Sin `Authorization`, o con un `X-UIRequest` con `aud` `core-catalogo`, en `PUT` de la política y en `createJobRun` | 401 · `Problem` (`Unauthorized`); ni la política ni las corridas cambian (S-05) |
| CA-16 | Falla el almacén durante la corrida de CA-06 (fallo simulado) | `getJobRun` → `FAILED` con `errorDetail` no nulo. Qué pasa con los `VENCIMIENTO` ya generados: P-09 |
| CA-17 | Falla el almacén al pedir `getExpirationPolicy` | 500 · `Problem` (`InternalError`) con `correlationId` |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas de la plataforma** (core-puntos, tags `expiration` y `jobs`):
- `FIXED_DATE`: todo vence en una fecha fija anual; `ROLLING_MONTHS`: cada acumulación vence N meses después de su
  `effectiveDate`; `NONE`: no vence y desactiva la corrida `POINTS_EXPIRATION`.
- La política aplica hacia adelante: cambiarla no recalcula vencimientos ya ejecutados.
- `POINTS_EXPIRATION` aplica la política vigente y genera movimientos `VENCIMIENTO`; `Balance.expired` es su
  resultado. `cutoffDate` es «hasta qué fecha se evalúa el vencimiento» y por defecto es hoy.
- Una sola corrida `RUNNING` por tipo de proceso en el programa (409 `job-already-running`); con política `NONE`,
  422 `expiration-policy-none`.
- `createJobRun` exige `Idempotency-Key` (T-03). Programadas y manuales quedan en el mismo historial.
- Errores en RFC 9457 con `correlationId` (T-02). Valen T-01…T-07.

**De la aplicación de referencia:** los puntos vencen en la `expirationDate` del evento o en su `date` más los días
configurados (C-E05). El nivel se recalcula cada noche a las 00:05 de Lima para quien tiene puntos vencidos, y esa
tarea corre una sola vez aunque haya varias réplicas («Reglas del negocio › Puntos y niveles»; «Plataforma en AWS ›
Tarea programada»: candado de ShedLock en Redis).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Vence antes de la fecha de corte | `prt_p11n01`: 300 con `effectiveDate` 2025-11-30 (vencen el 2026-11-30), corte 2026-12-01 | Vence: −300 |
| Vence justo en la fecha de corte | `prt_p11n02`: 300 con `effectiveDate` 2025-12-01, corte 2026-12-01 | Pendiente (P-01) |
| Vence después de la fecha de corte | `prt_p11n03`: 300 con `effectiveDate` 2025-12-02, corte 2026-12-01 | No vence |
| Acumulación ya canjeada en parte | `prt_p11n04`: 500 con `effectiveDate` 2025-11-01 y un canje de 400 | Pendiente (P-02) |
| Fin de mes | `ROLLING_MONTHS` 1 sobre `effectiveDate` 2026-01-31 | Pendiente (P-07) |
| Fecha fija válida / imposible | 30/04 · 29/02 / 31/04 · 30/02 | 200 / 422 `invalid-fixed-date` |
| Segunda corrida con la primera `RUNNING` | Otra clave | 409 `job-already-running` |
| Segunda corrida con la primera `COMPLETED` y la misma `cutoffDate` | Otra clave | Pendiente (P-04) |
| Misma clave, mismo cuerpo / otro cuerpo | K1 | 200 misma corrida / 409 |
| Política `NONE` | `prg_el-tornillo` | 422 `expiration-policy-none` |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad de core-puntos y del scheduler, sin pantalla. El Admin de la aplicación cliente queda
fuera de la épica (épica §0). Lo que responde la plataforma:

| Operación | Respuesta | Cuándo | Cuerpo |
|-----------|-----------|--------|--------|
| `getExpirationPolicy` | 200 / 403 | Política vigente / sin permiso para la operación (`Forbidden`) | `ExpirationPolicy` / `Problem` |
| `updateExpirationPolicy` | 200 | Política válida | `ExpirationPolicy` |
| | 400 | Fuera del schema (mes, día, meses, recordatorios, `mode`) | `Problem` (`BadRequest`) |
| | 422 | Combinación inválida; fecha imposible (`invalid-fixed-date`) | `Problem` |
| `createJobRun` | 202 / 200 | Corrida encolada / repetición con la misma clave | `JobRun` |
| | 409 | `job-already-running`; misma clave con otro cuerpo | `Problem` |
| | 422 | `expiration-policy-none` | `Problem` |
| `listJobRuns` | 200 / 400 | Página de corridas / filtro o paginación fuera de rango | `JobRunPage` / `Problem` |
| `getJobRun` | 200 / 403 / 404 | Corrida del programa / de otro tenant / inexistente | `JobRun` / `Problem` |
| Todas | 401 / 500 | Token o `X-UIRequest` no válido / fallo interno | `Problem` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: [`qa/casos/datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) («ahora» = **2026-12-01T10:00:00-05:00**;
`prg_bim`, `prg_el-tornillo`) y los de esta historia, que irán a `qa/casos/PLAT-11-vencimiento.md`.

- **Política de `prg_bim`:** `ROLLING_MONTHS`, `monthsToExpire` 12, `reminders` [30, 7], `updatedAt`
  `2026-11-01T15:00:00Z`, `updatedBy` `usr_int_p11n01`. **De `prg_el-tornillo`:** `NONE`, `reminders` [].
- **Operador:** `usr_int_p11n01`, ejecutivo de Promotick (canal `ADMIN`). Claves de idempotencia sintéticas: K1 =
  `11000000-0000-4000-8000-000000000001`, K2 = `11000000-0000-4000-8000-000000000002`.

| Participante (`prg_bim`, `ACTIVE`) | Acumulaciones (`CARGA_MANUAL`) | Con corte 2026-12-01 | Para qué |
|------------------------------------|--------------------------------|----------------------|----------|
| `prt_p11n01` | `mov_p11n01` +300 (`effectiveDate` 2025-11-30); `mov_p11n02` +900 (2026-06-01) | Vencen 300; quedan 900 | CA-07, CA-12 |
| `prt_p11n02` | `mov_p11n03` +300 (2025-12-01) | Pendiente (P-01) | §5 |
| `prt_p11n03` | `mov_p11n04` +300 (2025-12-02) | No vence | CA-07 |
| `prt_p11n04` | `mov_p11n05` +500 (2025-11-01); canje `mov_p11n06` −400 (2026-10-01) | Pendiente (P-02) | §5 |

| Corrida | Programa | Tipo | Estado | `triggeredBy` | `cutoffDate` | `createdAt` | Para qué |
|---------|----------|------|--------|---------------|--------------|-------------|----------|
| `run_p11n01` | `prg_bim` | `POINTS_EXPIRATION` | `COMPLETED`, 0 participantes, 0 puntos | `scheduler` | 2026-11-30 | 2026-11-30T05:05:00Z | CA-13 |
| `run_p11n02` | `prg_bim` | `POINTS_EXPIRATION` | `FAILED`, `errorDetail` «Fallo sintético de prueba» | `usr_int_p11n01` | 2026-11-29 | 2026-11-29T16:00:00Z | CA-13 |
| `run_p11n03` | `prg_bim` | `ACCOUNT_STATEMENTS` | `COMPLETED` | `scheduler` | 2026-11-30 | 2026-11-30T06:00:00Z | CA-13 |
| `run_p11n04` | `prg_bim` | `POINTS_EXPIRATION` | `RUNNING` (sólo en CA-10) | `scheduler` | 2026-12-01 | 2026-12-01T05:05:00Z | CA-10 |
| `run_p11n51` | `prg_el-tornillo` | `POINTS_EXPIRATION` | `COMPLETED` | `scheduler` | 2026-11-30 | 2026-11-30T05:05:00Z | CA-14 |
| `run_p11n99` | — | — | No existe | — | — | — | CA-14 |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | Un punto que vence justo en la `cutoffDate`, ¿vence en esa corrida? ¿«Vence el 2026-12-01» significa que ese día ya no cuenta, o que deja de contar al terminar el día? | Negocio | 2026-11-24 | — |
| P-02 | Si parte de una acumulación ya se canjeó, ¿cuánto vence? ¿El canje consume primero los puntos que vencen antes? | Negocio | 2026-11-24 | — |
| P-03 | ¿A qué hora y en qué zona corre el scheduler `POINTS_EXPIRATION` de cada programa (Bim recalcula a las 00:05 de Lima)? ¿El «hoy» por defecto de `cutoffDate` es la fecha de Lima (C-E11)? | Arquitectura | 2026-11-24 | — |
| P-04 | ¿Cómo dispara el scheduler la corrida, si `createJobRun` es la «ejecución manual del backoffice» y `UIRequestClaims.channel` no tiene `JOB`? ¿Cómo asegura una sola corrida por programa y día con varias réplicas (misma `Idempotency-Key`, el 409 o un candado propio), también cuando la primera ya terminó? | Arquitectura | 2026-11-24 | — |
| P-05 | ¿Qué `type` llevan los 422 de `updateExpirationPolicy` distintos de `invalid-fixed-date` y el 409 de una clave reutilizada en `createJobRun`? | Arquitectura | 2026-11-24 | — |
| P-06 | Mientras se resuelve P-E07 (vencimiento por acreditación), ¿qué política se configura para `prg_bim`? Bim vence por días desde el evento y `ROLLING_MONTHS` cuenta meses | Negocio | 2026-11-24 | — |
| P-07 | Aritmética de fechas: con `FIXED_DATE`, ¿vencen el 31/12 también los puntos acumulados el 30/12? Con `ROLLING_MONTHS` 1, ¿una acumulación del 2026-01-31 vence el 2026-02-28? | Negocio | 2026-11-24 | — |
| P-08 | ¿Qué proceso emite `points.expiring.v1` según `reminders` y avisa del vencimiento aplicado (plantillas `POINTS_EXPIRING` y `POINTS_EXPIRED` de core-catalogo)? Ningún `JobType` lo cubre | Arquitectura | 2026-11-24 | — |
| P-09 | Si la corrida falla a mitad, ¿se conservan los `VENCIMIENTO` ya generados? ¿Se relanza con la misma `cutoffDate` sin vencer dos veces? | Arquitectura | 2026-11-24 | — |
| P-10 | Un programa sin política configurada, ¿qué recibe en `getExpirationPolicy`, que no tiene 404? ¿`NONE` por defecto? | Arquitectura | 2026-11-24 | — |

Además, las de la épica que le tocan: P-E07 (C-E05), P-E09 (definición de hecho) y P-E11 (primera entrega).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | [`core-puntos/v0.1.0/openapi.yaml`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml) · `getExpirationPolicy`, `updateExpirationPolicy`, `createJobRun`, `listJobRuns`, `getJobRun` (schemas `ExpirationPolicy`, `ExpirationPolicyUpdate`, `JobRunRequest`, `JobRun`, `JobType`) |
| ADR | ADR-001 (tenant por `X-UIRequest`); ninguna ADR trata el vencimiento: si se admite el vencimiento por acreditación (P-E07), hará falta una nueva |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) «Errores», «Idempotencia» y «Paginación»; [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) («Procesos programados», «Política de vencimiento») |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html), «Reglas del negocio › Puntos y niveles» y «Plataforma en AWS › Tarea programada» |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-11-vencimiento.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-11-vencimiento.md` |
| Historia en Jira | `PLAT-11` (provisional, P-E10) |
| Pull request | pendiente |
