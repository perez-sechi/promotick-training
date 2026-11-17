# PLAT-20 · Sacar los reportes del programa

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-20 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **operador del programa, también con el rol `ANALYST`**, quiero **sacar los reportes de puntos, canjes y
> visitas del programa, en listado paginado o en Excel**, para **seguir la actividad del programa sin ver datos de
> otro programa**.

**Contratos:** core-puntos (`reportMovements`, `reportAccountStatements`, `reportRedeemedProducts`, `listRedemptions`),
core-catalogo (`reportProductVisits`, `reportCategoryVisits`) y core-programa (`reportVisits`, `reportVisitSummary`).
Todas son lecturas; el Excel sale con `format=xlsx`. Borrador de la IA: lo revisa y aprueba una persona.

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el operador:** movimientos, estados de cuenta, canjes (también por descuento), productos canjeados
  y visitas de su programa, paginados o en Excel, y la serie del gráfico de visitas del inicio.
- **Qué consigue la aplicación cliente:** cuatro de sus siete vistas (seis reportes y el gráfico) salen de la
  plataforma; las otras tres son huecos (sección 5).
- **Por qué ahora:** la épica deja los reportes para el final (§4): leen lo que escriben PLAT-7, PLAT-13 y PLAT-18. La
  prioridad: P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Reportes de subvencionados y de consumos: sin contrato, dependen de PLAT-18. Favoritos: sin concepto ni historia
  (P-08).
- Ingerir las visitas (`web.visit.v1` y `catalog.product.viewed.v1` por Kafka) y publicarlas desde la web: los
  contratos no tienen el schema de esos eventos (S-05, P-09).
- Excluir al participante técnico «Precarga» («Cupones y códigos»): sólo si PLAT-18 lo adopta (P-06 de PLAT-18).
- Las pantallas del Admin y su gráfico: fuera de la épica (§0).
- Reportes de otros Cores no nombrados aquí (p. ej. `listParticipants` con `format=xlsx`).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | Los reportes se piden por el Gateway (canal `ADMIN` o `ADMIN_SAAS`). El `X-UIRequest` no lleva el rol (`UIRequestClaims`): el Core no distingue a un `ANALYST`; la matriz canal × rol vive en el Gateway (guía «Gateway: rutas y autorización») | Arquitectura | Pendiente |
| S-02 | El programa sale del `X-UIRequest`; los datos de otro programa nunca aparecen (T-01, T-05) | Arquitectura | Pendiente |
| S-03 | `from`, `to` y `cutoffDate` incluyen el día entero en hora de Lima (C-E11). core-catalogo y core-programa dicen «inclusive»; core-puntos no lo dice | Arquitectura | Pendiente |
| S-04 | Un `X-UIRequest` ausente, mal firmado, con otro `aud`, caducado o con un `jti` repetido responde 401 (`Unauthorized`: «Token ausente o inválido»); el contrato no fija el código | Arquitectura | Pendiente |
| S-05 | En las pruebas, las vistas y visitas de la sección 7 se cargan como datos, sin consumidor Kafka | Arquitectura | Pendiente |
| S-06 | Un filtro sin resultados responde 200 con `items` vacío y `totalItems` 0 (T-04) | QA | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; «ahora» = 2026-12-01T10:00:00-05:00. Salvo que el CA diga otra cosa, el `X-UIRequest` es de
`prg_bim` (`cat_bim_main`), canal `ADMIN`, y la respuesta es JSON. Todo error es `application/problem+json` (T-02).

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `reportMovements` sin filtros | 200 con `mov_p20n01`…`mov_p20n04`, `totalItems` 4; nunca `mov_p20n51` (de `prg_el-tornillo`) |
| CA-02 | `type=CARGA_MANUAL`; `channel=WEB`; `type=OTRO` | `mov_p20n01` y `mov_p20n03`; `mov_p20n02` y `mov_p20n04`; 400 |
| CA-03 | `from=2026-11-30&to=2026-11-30` | Sale `mov_p20n03` (23:59:59 del 30 en Lima, `2026-12-01T04:59:59Z`); no sale `mov_p20n04` (00:00 del 1 de diciembre) (S-03) |
| CA-04 | `size=1`; `size=100`; `size=0`, `size=101` y `page=-1` | 1 item, `totalItems` 4, `totalPages` 4; 200 con los 4; 400 en los tres (T-04) |
| CA-05 | `format=xlsx`; `format=csv` | 200 con `Content-Type` `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` (qué filas trae: P-03); 400 |
| CA-06 | `reportAccountStatements` sin `cutoffDate` (hoy) | `prt_sint01`: `available` 1000, `accrued` 1500, `redeemed` 500, `expired` 0; `prt_sint02`: 530, 800, 270, 0; `cutoffDate` 2026-12-01; sin `prt_sint51`. Cada fila trae `documentType` y `documentNumber`, que el contrato exige (P-02) |
| CA-07 | `cutoffDate=2026-11-19`; `cutoffDate=2026-11-20` | `prt_sint01` con `available` 1500 y `redeemed` 0; con el 20, 1000 y 500 (S-03) |
| CA-08 | `listRedemptions` sin filtros; `status=REVERSED`; `channel=ADMIN` | `rdm_p20n01` y `rdm_p20n02` con su `participantId`; vacío; vacío (S-06) |
| CA-09 | `discountId=dsc_p20n01`; `discountId=dsc_p20n99` | Sólo `rdm_p20n02`: `points` 270 y `discount` con `discountId` `dsc_p20n01`, `code` `P20N01`, `pointsDiscounted` 30; vacío, sin 404 (el contrato no lo tiene) |
| CA-10 | `discountId=dsc_p20n01&format=xlsx` | 200 con el Excel del reporte de descuentos canjeados |
| CA-11 | `reportRedeemedProducts` con `from=2026-11-01&to=2026-11-30` | `prd_p20n01` con `redemptions` 1 y `points` 500; no sale `prd_p20n02` (su canje es del 1 de diciembre a las 00:00) |
| CA-12 | `from=2026-12-01&to=2026-12-01` | `prd_p20n02` con `redemptions` 1; `points` 300 (bruto) o 270 (neto): **pendiente de P-06** |
| CA-13 | `reportProductVisits` de `cat_bim_main` con `from=2026-11-20&to=2026-11-20` | `prd_p20n01` con `visits` 3 y `uniqueVisitors` 2 |
| CA-14 | Sin `from` ni `to` (últimos 30 días hasta hoy) | `prd_p20n01` (3 visitas) antes que `prd_p20n02` (orden por visitas descendente); `prd_p20n02` con 1 visita (la del 2026-11-02) o 2 (también la del 2026-11-01): **pendiente de P-05** |
| CA-15 | `reportCategoryVisits` con `from=2026-11-01&to=2026-11-30` | `ctg_p20n01` con `visits` 5 y `uniqueVisitors` 2 |
| CA-16 | Reportes de visitas de `cat_el-tornillo_main` (otro programa); de `cat_p20n99` (no existe) | 403; 404 (T-05) |
| CA-17 | `reportVisits` de `prg_bim` con `from=2026-11-20&to=2026-11-20` | 2 filas: `ses_p20n01` con `participantId` `prt_sint01` y `ses_p20n02` con `participantId` null; sin `ses_p20n51` |
| CA-18 | `reportVisitSummary` con `from=2026-11-20&to=2026-11-23`, sin `granularity` | `granularity` `DAY`, `totalVisits` 4, `totalUniqueVisitors` 4; puntos ascendentes 2026-11-20 (2), 2026-11-22 (1) y 2026-11-23 (1). El 2026-11-21, con 0 o ausente: **pendiente de P-07** |
| CA-19 | Mismo periodo con `granularity=WEEK`; `MONTH`; `YEAR` | `periodStart` 2026-11-16 con 3 visitas (la del domingo 22 a las 23:59:59 de Lima) y 2026-11-23 con 1; 2026-11-01 con 4; 400 |
| CA-20 | `reportVisits` y `reportVisitSummary` con `programId` `prg_el-tornillo` desde `prg_bim` | 403 (T-05). Con un `programId` que no existe: **pendiente de P-10** |
| CA-21 | Cualquier reporte sin `X-UIRequest`, o firmado con otra llave, con `aud` de otro Core, caducado (`exp` = «ahora» − 1 s) o con un `jti` ya usado | 401, sin datos (S-04) |
| CA-22 | En el Gateway: un `ANALYST` de `prg_bim` (canal `ADMIN_SAAS`) pide cada reporte | 200: «solo lectura y reportería» (ADR-020). Depende de P-01 |
| CA-23 | En el Gateway: un participante (canal `WEB`), un client externo (`API_EXTERNA`) o la Consola (`CONSOLA`) piden `reportMovements` | 403: la matriz no les da reportería (guía «Gateway: rutas y autorización») |
| CA-24 | Falla interna al generar `reportMovements` o su Excel | 500 con `correlationId`; ni página ni archivo parcial |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de cada operación del contrato salvo que se diga otra fuente):
- `format`: `json` por defecto o `xlsx`; `page` desde 0, `size` de 1 a 100, 20 por defecto (`components.parameters`,
  T-04). `reportMovements` no exige `participantId` y filtra por `type`, `channel`, `from` y `to`.
- `reportAccountStatements`: saldo de cada participante a `cutoffDate` (por defecto, hoy). `listRedemptions` filtra por
  fechas, `status` (`CONFIRMED`, `REVERSED`), `channel` y `discountId`: «el reporte de descuentos canjeados». El
  `discountId` es un `Discount` del catálogo: el «cupón» de la plataforma, no el de Bim (C-E16).
- `reportProductVisits` y `reportCategoryVisits`: orden por visitas descendente; `from` y `to` inclusivos; sin
  `from`, «últimos 30 días»; sin `to`, hoy; minutos de rezago.
- `reportVisits`: una fila por visita, `participantId` null si era anónima. `reportVisitSummary`: serie ascendente por
  `DAY` (por defecto), `WEEK` (desde el lunes) o `MONTH`; `totalUniqueVisitors` no es la suma de los puntos.
- `ANALYST`: «solo lectura y reportería: el Gateway bloquea con 403 cualquier escritura» (ADR-020, guía).
- Bim: seis reportes con listado y Excel y un gráfico de visitas por fecha; «No muestran documento ni nombres: el
  participante aparece por su usuario» («El Admin, por área › Reportes»).

| Vista de Bim | En la plataforma | Diferencia |
|------|------|------|
| Beneficios canjeados | `reportRedeemedProducts` | El beneficio de Bim no cuesta puntos (C-E04, C-E14, P-E04) |
| Canjes | `listRedemptions` | Por `prt_…`, no por usuario (C-E02); sin el cupón de Bim (PLAT-18) |
| Beneficios visitados | `reportProductVisits` (y `reportCategoryVisits`) | Vistas de producto; Bim cuenta también marca, destacado y dispositivo (C-E15, P-09) |
| Gráfico de visitas del inicio | `reportVisitSummary` | Sesiones web, no consultas (C-E15) |
| Favoritos · Subvencionados · Consumos | — | Huecos: P-08; PLAT-18 |
| (Bim no los tiene) | `reportMovements`, `reportAccountStatements`, `reportVisits` | `AccountStatement` exige documento y trae `fullName` (P-02) |

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Fin del día en Lima | `to=2026-11-30` con movimientos a las 23:59:59 del 30 y a las 00:00 del 1 | Sale el primero, no el segundo (S-03) |
| Fecha de corte | `cutoffDate` 2026-11-19 / 2026-11-20, canje del 20 | `redeemed` 0 / 500 |
| Tamaño de página | `size` 0 / 1 / 100 / 101 | 400 / 200 / 200 / 400 |
| Formato | `json` / `xlsx` / `csv` | JSON / Excel / 400 |
| Ventana por defecto | Visitas del 2026-11-01 y del 2026-11-02 | P-05 |
| Semana | Domingo 22 / lunes 23 | `periodStart` 2026-11-16 / 2026-11-23 |
| Otro programa | `cat_el-tornillo_main`, `prg_el-tornillo` | 403 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: son capacidades de los Cores; las pantallas del Admin y su gráfico quedan fuera (§0). Respuestas del
contrato:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 200 JSON | Reporte con o sin filas | `MovementPage`, `AccountStatementPage`, `RedeemedProductPage`, `RedemptionPage`, `ProductVisitReportPage`, `CategoryVisitReportPage`, `VisitPage` o `VisitSummary` |
| 200 Excel | `format=xlsx` (no en `reportVisitSummary`) | Archivo `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` |
| 400 | `size`, `page`, `type`, `channel`, `status`, `format` o `granularity` fuera del schema; fecha mal formada | Problem |
| 401 | Sin token o `X-UIRequest` no válido (S-04) | Problem |
| 403 | Catálogo o programa de otro tenant; canal o rol sin reportería (Gateway) | Problem |
| 404 | Catálogo (core-catalogo) o programa (core-programa) que no existe | Problem |
| 500 | Error interno | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base común: `qa/casos/datos-sinteticos.md` (`prg_bim`, `prg_el-tornillo`, sus catálogos, `prt_sint01`, `prt_sint02`,
`prt_sint51`). «Ahora» = **2026-12-01T10:00:00-05:00**; horas en Lima. Todo sintético; los ids de visita (`vis_…`) los
asigna la ingesta.

| Movimiento | Participante | Tipo y puntos | Momento | Canal | Para qué |
|------------|--------------|---------------|---------|-------|----------|
| `mov_p20n01` | `prt_sint01` | `CARGA_MANUAL` +1500 | 2026-11-10 09:00 | `API_EXTERNA` | CA-01…07 |
| `mov_p20n02` | `prt_sint01` | `CANJE_NORMAL` −500 (`rdm_p20n01`) | 2026-11-20 12:00 | `WEB` | CA-01…08, CA-11 |
| `mov_p20n03` | `prt_sint02` | `CARGA_MANUAL` +800 | 2026-11-30 23:59:59 | `ADMIN` | CA-01…06 |
| `mov_p20n04` | `prt_sint02` | `CANJE_NORMAL` −270 (`rdm_p20n02`) | 2026-12-01 00:00:00 | `WEB` | CA-01…06, CA-08…12 |
| `mov_p20n51` | `prt_sint51` | `CARGA_MANUAL` +900 | 2026-11-15 10:00 | `API_EXTERNA` | CA-01, CA-06 |

| Canje | Participante | Líneas | Descuento | Estado, canal |
|-------|--------------|--------|-----------|---------------|
| `rdm_p20n01` | `prt_sint01` | `prd_p20n01` × 1, 500 puntos | — | `CONFIRMED`, `WEB` |
| `rdm_p20n02` | `prt_sint02` | `prd_p20n02` × 1, 300 puntos | `dsc_p20n01` (`code` `P20N01`), 30 puntos: debita 270 | `CONFIRMED`, `WEB` |

| Dato | Qué es | Para qué |
|------|--------|----------|
| `prd_p20n01`, `prd_p20n02` | Productos de `cat_bim_main`, categoría `ctg_p20n01` | CA-11…15 |
| `dsc_p20n01`; `dsc_p20n99` | Descuento de `cat_bim_main` con `code` `P20N01`; descuento que no existe | CA-09, CA-10 |
| Vistas de producto | `prd_p20n01`: `prt_sint01` ×2 y `prt_sint02` ×1 el 2026-11-20; `prd_p20n02`: `prt_sint01` el 2026-11-02 y `prt_sint02` el 2026-11-01; `prd_p20n51` (de `cat_el-tornillo_main`) el 2026-11-20 | CA-13…16 |
| `ses_p20n01` / `ses_p20n02` | Visita web de `prt_sint01`, `WEB`, 2026-11-20 10:00 / anónima, `MOBILE_WEB`, 2026-11-20 11:00 | CA-17…19 |
| `ses_p20n03` / `ses_p20n04` | De `prt_sint02`, `WEB`, domingo 2026-11-22 23:59:59 / anónima, `WEB`, lunes 2026-11-23 00:00 | CA-18, CA-19 |
| `ses_p20n51` | Visita a `prg_el-tornillo`, 2026-11-20 | CA-17 |
| `cat_p20n99` | Catálogo que no existe | CA-16 |
| Operadores | Un `ANALYST` de `prg_bim` (Admin SaaS); un participante, el client `cli_p20n01` (`API_EXTERNA`) y un ejecutivo de la Consola | CA-22, CA-23 |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | P-E06 en esta historia: ¿los operadores de Bim usan el Admin bespoke (canal `ADMIN`, sin roles) o el Admin SaaS (`ADMIN_SAAS`, con `OWNER`, `OPERATOR` y `ANALYST`)? Si es el primero, el `ANALYST` no existe para ellos | Jefe de proyecto | 2026-11-24 | — |
| P-02 | `AccountStatement` exige `documentType` y `documentNumber` y trae `fullName`; Bim prohíbe documento y nombres en los reportes. ¿Se cambia el contrato o se acepta la diferencia? (conflicto que la épica no tiene) | Negocio | 2026-11-24 | — |
| P-03 | Con `format=xlsx`, ¿se ignoran `page` y `size` y sale todo el filtro? ¿Hay tope de filas? | Arquitectura | 2026-11-24 | — |
| P-04 | ¿Qué responde un `from` posterior a `to`: 400 o 422? ¿Hay un rango máximo? | Arquitectura | 2026-11-24 | — |
| P-05 | «Últimos 30 días» con hoy 2026-12-01: ¿empiezan el 2026-11-02 o el 2026-11-01? | Negocio | 2026-11-24 | — |
| P-06 | `RedeemedProductAggregate.points`: ¿puntos brutos de la línea o netos del descuento? ¿Cuentan los canjes `REVERSED`? | Negocio | 2026-11-24 | — |
| P-07 | `reportVisitSummary`: ¿salen los periodos sin visitas, con 0? ¿Un visitante único es una sesión o un participante? | Arquitectura | 2026-11-24 | — |
| P-08 | Favoritos: la plataforma no tiene el concepto y la Api de Bim no los marca (`sp_wishlist_registrar` no se llama desde Java, «De los SP a Java › Por decidir»). ¿Se descarta el reporte? | Negocio | 2026-11-24 | — |
| P-09 | C-E15: ¿se aceptan las visitas de la plataforma o se amplían los eventos (marca, destacado, dispositivo)? ¿Dónde está el schema de `web.visit.v1` y `catalog.product.viewed.v1`? | Arquitectura | 2026-11-24 | — |
| P-10 | `reportVisits` con un `programId` que no existe: ¿403 (no es el del `X-UIRequest`) o 404? El `Forbidden` de core-programa sólo habla de scope | Arquitectura | 2026-11-24 | — |

Además, de la épica: P-E01 (stack), P-E02 (usuario ↔ `prt_`), P-E04 (si el canje gasta puntos), P-E05 (paginación de
Bim), P-E09 (definición de hecho), P-E11 (prioridad). Conflictos: C-E02, C-E04, C-E07, C-E11, C-E14, C-E15, C-E16.

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) (§4, fila PLAT-20; §5, C-E15) |
| Contratos | [`core-puntos`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml): `reportMovements`, `reportAccountStatements`, `reportRedeemedProducts`, `listRedemptions` · [`core-catalogo`](../../contratos/apis/core-catalogo/v0.1.0/openapi.yaml): `reportProductVisits`, `reportCategoryVisits` · [`core-programa`](../../contratos/apis/core-programa/v0.1.0/openapi.yaml): `reportVisits`, `reportVisitSummary` |
| Guía | [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) (matriz y roles del Admin SaaS) |
| ADR | [ADR-020](../../contratos/adrs/ADR-020.md) (`ANALYST`), [ADR-012](../../contratos/adrs/ADR-012.md) (ejecutivos internos), [ADR-009](../../contratos/adrs/ADR-009.md) (OpenTelemetry, T-07) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html) «El Admin, por área › Reportes», «El modelo del negocio › Visita» |
| Especificación (`spec.md`) y plan (`plan.md`) | pendiente · un módulo por Core: `docs/specs/core-puntos/`, `core-catalogo/`, `core-programa/` |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-20-reportes.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-20-reportes.md` |
| Historia en Jira | `PLAT-20` (provisional, P-E10) |
| Pull request | pendiente |
