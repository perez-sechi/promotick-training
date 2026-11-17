# PLAT-10 · Consultar los movimientos del participante

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-10 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **aplicación cliente o integrador externo** quiero **consultar los movimientos de puntos de un participante,
> paginados y filtrados por tipo y por fechas** para **mostrarle de dónde salen sus puntos y en qué se fueron**.

**Fuentes:** core-puntos `listMovements` y api-gateway `listExternalMovements`; la épica
[`PLAT-1-epica.md`](PLAT-1-epica.md); Bim, módulo `participante` de la Api («Las apps por dentro»,
`POST /api/points/movements») y «Contratos de integración». Borrador de la IA: lo revisa y aprueba una persona
(`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue la aplicación cliente:** el historial del participante en una respuesta paginada, filtrable por
  tipo de movimiento y por rango de fechas, con el signo del movimiento, el saldo que dejó y su referencia de negocio
  (core-puntos `listMovements`, schema `Movement`). El integrador externo obtiene lo mismo por documento
  (api-gateway `listExternalMovements`, schema `ExternalMovement`).
- **Qué consigue la aplicación de referencia:** Bim ofrece los movimientos de puntos del participante desde el módulo
  `participante` de su Api; con esta historia los lee de la plataforma en lugar de su base.
- **Por qué ahora:** PLAT-19 depende de ella (épica §4). Si entra en la primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- El saldo consolidado: PLAT-9.
- Crear movimientos: acreditar (PLAT-7, PLAT-8), canjear y revertir un canje (PLAT-13), vencer (PLAT-11).
- Los movimientos de todo el programa y su Excel (`reportMovements`, `format=xlsx`): PLAT-20.
- El código de evento y el vencimiento de cada movimiento, que Bim guarda por evento («El modelo del negocio ›
  Puntos»): `Movement` no tiene ninguno de los dos (P-04, P-E07, P-E12).
- Adaptar la paginación de Bim (`page` desde 1, `results` de 1 a 1000): C-E07, lo decide P-E05.
- Lo que el Gateway aplica a cualquier ruta: la regla *self*, el alta del client, sus scopes y el rate limiting
  (`429`): PLAT-19 y `portal/guias/gateway-autorizacion.html`.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | Mientras P-01 no fije el orden, los CA comprueban qué movimientos y cuántos trae cada página, no su posición | QA | Pendiente |
| S-02 | Una página más allá de la última responde 200 con `items` vacío y los totales reales (T-04 no lo dice) | Arquitectura | Pendiente |
| S-03 | Sin movimientos, la respuesta es `items` vacío, `totalItems` 0 y `totalPages` 0 | Arquitectura | Pendiente |
| S-04 | Un `X-UIRequest` no válido (firma, `aud`, caducado o `jti` repetido) responde 401, como un token no válido (core-puntos `UIRequestHeader` dice «rechaza», sin código) | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; cada CA parte de ellos. `X-UIRequest` de `prg_bim` con `channel` `WEB` en CA-01…CA-11;
CA-12…CA-14 van por el Gateway externo.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `prt_p10n01` (25 movimientos), sin `page` ni `size` | 200 · `MovementPage` con `page` 0, `size` 20, `totalItems` 25, `totalPages` 2 y 20 `items` |
| CA-02 | `prt_p10n01`, `page`=1 | 200 · `page` 1 y 5 `items`. Con CA-01 suman los 25 `id` sin repetir. Es la segunda página: en Bim `page`=1 es la primera (C-E07) |
| CA-03 | Fronteras de `size` (T-04): `prt_p10n01` con `size`=1 y `size`=100 | `size`=1 → 200, 1 item, `totalPages` 25. `size`=100 → 200, 25 items, `totalPages` 1 |
| CA-04 | `prt_p10n01` con `size`=0, `size`=101 o `page`=-1 | 400 · `Problem` (`BadRequest`) en los tres |
| CA-05 | `prt_p10n01`, `page`=2 (más allá de la última) | 200 · `items` vacío, `totalItems` 25, `totalPages` 2 (S-02) |
| CA-06 | `prt_p10n01`, `type`=`CANJE_NORMAL`; después `type`=`VENCIMIENTO` | `mov_p10n04` solo (`totalItems` 1); después `mov_p10n05` solo |
| CA-07 | Rango inclusivo en los dos extremos: `prt_p10n01`, `from`=2026-11-15, `to`=2026-11-20 | 200 · `mov_p10n03`, `mov_p10n04` y `mov_p10n05` (`totalItems` 3). No vienen `mov_p10n02` (14/11) ni `mov_p10n06` (21/11) |
| CA-08 | `prt_p10n01`, `type`=`BONO` o `from`=`15/11/2026` | 400 · `Problem` (`BadRequest`) |
| CA-09 | `mov_p10n04` dentro de la respuesta de CA-06 | `id` `mov_p10n04`, `participantId` `prt_p10n01`, `type` `CANJE_NORMAL`, `points` −500 (débito negativo), `balanceAfter` 2700, `reference` `{type: ORDER, id: ord_p10n01}`, `channel` `WEB`, `createdAt` `2026-11-18T15:00:00Z` |
| CA-10 | `prt_p10n02`, con cuenta y sin movimientos | 200 · `items` vacío, `totalItems` 0, `totalPages` 0 (S-03) |
| CA-11 | `prt_sint51` (otro tenant); `prt_sint99` (no existe); sin `participantId`; sin `Authorization` o con un `X-UIRequest` caducado; fallo interno al leer | 403 `Forbidden`; 404 `NotFound`; 400 `BadRequest`; 401 `Unauthorized` (S-04); 500 `InternalError` sin página parcial. Todos `Problem` con `correlationId` |
| CA-12 | Externo: `client-p10-lectura` (`prg_bim`, `points:read`) pide DNI `00001001` (`prt_p10n01`) | 200 · `MovementPage` con `totalItems` 25; cada item con los campos de `ExternalMovement` (`id`, `type`, `points`, `balanceAfter`, `reference`, `createdAt`) y el header `X-Correlation-Id` |
| CA-13 | Externo: lo mismo con `type`=`CANJE_NORMAL`; y con `from`=2026-11-15, `to`=2026-11-20 | Los mismos movimientos que CA-06 y CA-07 |
| CA-14 | Externo: DNI `00000051` (sólo en `prg_el-tornillo`); `client-p10-catalogo` (sólo `catalog:read`); sin token | 404 `NotFound`; 403 `Forbidden`; 401 `Unauthorized` |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas:**
- `participantId` obligatorio; el Gateway garantiza que es del tenant y el Core lo revalida (core-puntos
  `listMovements`; T-01, T-05).
- Filtros opcionales: `type` (enum `MovementType`, heredado del monolito) y `from` / `to` en formato `date`, los dos
  inclusive (core-puntos `listMovements`).
- `points` positivo es acreditación y negativo, débito; `balanceAfter` es el saldo disponible que deja el movimiento
  (schema `Movement`).
- Paginación de la plataforma: `page` desde 0; `size` de 1 a 100, 20 por defecto; respuesta `items`, `page`,
  `size`, `totalItems`, `totalPages`, sin endpoint de «contar» (T-04, `API-STYLE-GUIDE.md` «Paginación»).
- Externo: participante por documento, programa por el token del client (api-gateway `listExternalMovements`,
  ADR-004). Mismos filtros y paginación.
- Errores en RFC 9457 con `correlationId` (T-02). Valen T-01…T-07.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| `size` por debajo / en el mínimo | 0 / 1 | 400 / 200 |
| `size` en el máximo / por encima | 100 / 101 | 200 / 400 |
| `page` por debajo / en el mínimo | -1 / 0 | 400 / 200 |
| Última página / más allá | `page`=1 / `page`=2 | 5 items / vacío (S-02) |
| `from` justo en el día del movimiento / un día después | 2026-11-15 con `mov_p10n03` / 2026-11-16 | Viene / no viene |
| `to` justo en el día del movimiento / un día antes | 2026-11-20 con `mov_p10n05` / 2026-11-19 | Viene / no viene |
| Movimiento cerca de medianoche | `mov_p10n26`, `2026-11-15T03:00:00Z` (14/11 en Lima) con `from`=2026-11-15 | Pendiente (P-02) |
| `from` posterior a `to` | `from`=2026-11-20, `to`=2026-11-15 | Pendiente (P-03) |
| Participante deshabilitado | `prt_sint03` | Pendiente (P-05) |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad de core-puntos y del Gateway externo, sin pantalla. La web, la app y el Admin de la
aplicación cliente quedan fuera de la épica (épica §0). Lo que responde la plataforma:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 200 | Participante del programa; también sin movimientos o página vacía | `MovementPage` de `Movement` (interno) o de `ExternalMovement` (externo) |
| 400 | Parámetro obligatorio ausente, `type` fuera del enum, fecha mal formada, `page` o `size` fuera de rango | `Problem` (`BadRequest`) |
| 401 | Token o `X-UIRequest` ausente o no válido | `Problem` (`Unauthorized`) |
| 403 | Participante de otro tenant; client sin `points:read` | `Problem` (`Forbidden`) |
| 404 | Participante inexistente en el programa, o documento no registrado en el del client | `Problem` (`NotFound`) |
| 429 | Sólo externo: límite del client superado; header `Retry-After` | `Problem` (`TooManyRequests`) · PLAT-19 |
| 500 | Fallo interno | `Problem` (`InternalError`) |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: [`qa/casos/datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) («ahora» = **2026-12-01T10:00:00-05:00**;
`prg_bim`, `prt_sint03`, `prt_sint51`, `prt_sint99`) y los de esta historia, que irán a
`qa/casos/PLAT-10-movimientos.md`. `prt_p10n01` (DNI `00001001`) y `prt_p10n02` (DNI `00001002`) son de `prg_bim`,
`ACTIVE`. Instantes en UTC: 15:00Z son las 10:00 de Lima, el mismo día en las dos zonas.

| Id | Tipo | `points` | `balanceAfter` | `reference` | `channel` | `createdAt` | Para qué |
|----|------|----------|----------------|-------------|-----------|-------------|----------|
| `mov_p10n01` | `CARGA_MANUAL` | +200 | 200 | `INVOICE` `fac-p10-001` | `ADMIN` | 2025-11-20T15:00:00Z | Origen del vencimiento de `mov_p10n05` |
| `mov_p10n02` | `CARGA_MANUAL` | +1 000 | 1 200 | `INVOICE` `fac-p10-002` | `ADMIN` | 2026-11-14T15:00:00Z | CA-07, día antes de `from` |
| `mov_p10n03` | `CARGA_MANUAL` | +2 000 | 3 200 | `INVOICE` `fac-p10-003` | `ADMIN` | 2026-11-15T15:00:00Z | CA-07, en `from` |
| `mov_p10n04` | `CANJE_NORMAL` | −500 | 2 700 | `ORDER` `ord_p10n01` | `WEB` | 2026-11-18T15:00:00Z | CA-06, CA-07, CA-09 |
| `mov_p10n05` | `VENCIMIENTO` | −200 | 2 500 | — | `JOB` | 2026-11-20T15:00:00Z | CA-06, CA-07, en `to` |
| `mov_p10n06` | `REVERCION_CANJE` | +500 | 3 000 | `ORDER` `ord_p10n01` | `ADMIN` | 2026-11-21T15:00:00Z | CA-07, día después de `to` |
| `mov_p10n07`…`mov_p10n25` | `CARGA_MANUAL` | +10 cada uno | 3 010…3 190 | `CAMPAIGN` `cmp-p10` | `ADMIN` | 2026-11-25, de 15:00:00Z a 15:18:00Z, uno por minuto | Paginación: 25 en total |

- `mov_p10n26` (`CARGA_MANUAL` +10, `2026-11-15T03:00:00Z`) se añade sólo al caso de medianoche de §5 (P-02).
- `prt_p10n02`: sin movimientos (CA-10).
- Clients externos sintéticos: `client-p10-lectura` (`prg_bim`, `points:read`) y `client-p10-catalogo` (`prg_bim`,
  sólo `catalog:read`); sus tokens se fabrican al arrancar la prueba.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿En qué orden vienen los movimientos (¿`createdAt` descendente?)? El contrato no lo fija y sin orden la página 0 no es reproducible | Arquitectura | 2026-11-24 | — |
| P-02 | `from` y `to` son `date` y `createdAt` es un instante: ¿se comparan con `createdAt` o con la fecha contable (`effectiveDate`, que `Movement` no expone), y en qué zona (C-E11)? `2026-11-15T03:00:00Z` es el 14 en Lima | Arquitectura | 2026-11-24 | — |
| P-03 | Con `from` posterior a `to`, ¿400, 422 o página vacía? | Arquitectura | 2026-11-24 | — |
| P-04 | Bim guarda por evento su código y su vencimiento («El modelo del negocio › Puntos», «Evento»); `Movement` no tiene ninguno de los dos. ¿Se añaden al contrato y en qué historia (P-E07, P-E12)? | Arquitectura | 2026-11-24 | — |
| P-05 | Un participante `DISABLED`, `BLOCKED` o `PENDING_ACTIVATION`, ¿ve sus movimientos? Misma duda que P-04 de PLAT-9 | Negocio | 2026-11-24 | — |
| P-06 | `listExternalMovements` la implementa el Gateway (tecnología pendiente, ADR-016). ¿CA-12…CA-14 se prueban aquí o en PLAT-19? | Jefe de proyecto | 2026-11-24 | — |

Además, las de la épica que le tocan: P-E02 (usuario frente a documento), P-E05 (quién adapta la paginación y los
errores de Bim, C-E06 y C-E07), P-E09 (definición de hecho) y P-E11 (primera entrega).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato interno | [`core-puntos/v0.1.0/openapi.yaml`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml) · `listMovements` (schemas `MovementPage`, `Movement`, `MovementType`) |
| Contrato externo | [`api-gateway/v0.1.0/openapi.yaml`](../../contratos/apis/api-gateway/v0.1.0/openapi.yaml) · `listExternalMovements` (schema `ExternalMovement`) |
| ADR | ADR-001 (tenant por `X-UIRequest`), ADR-004 (Gateway e identificación por documento), ADR-016 (tecnología del Gateway, pendiente) |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) «Paginación» y «Errores»; [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) («Saldo y movimientos») |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html), «Las apps por dentro» (módulo `participante`) y «Contratos de integración» (paginación) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-10-movimientos.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-10-movimientos.md` |
| Historia en Jira | `PLAT-10` (provisional, P-E10) |
| Pull request | pendiente |
