# PLAT-15 · Controlar el stock y la frecuencia de canje de un beneficio

Épica: PLAT-1 (claves provisionales, épica P-E10). Core: `core-catalogo`, tag `availability`: `getAvailability`,
`decrementStock`, `restoreStock`, `updateStock` (`apis/core-catalogo/v0.1.0/openapi.yaml`).
Alcance: `docs/alcance/PLAT-15-stock-frecuencia.md`. Escenarios: `qa/casos/PLAT-15-stock-frecuencia.feature`.

> Como orquestador del canje quiero descontar y devolver el stock de un beneficio validando en la misma operación su
> stock y la frecuencia de canje del participante, para que no se entregue sin stock, por encima de su frecuencia ni
> dos veces por un reintento.

«Ahora»: **2026-12-01T10:00:00-05:00** (`2026-12-01T15:00:00Z`). Cada CA parte de los datos de abajo, recargados
antes de cada prueba. Todo error es `application/problem+json` con `correlationId` = el `X-Correlation-Id` enviado.
Las pruebas están **pendientes** (plan, F3–F8); clase con `@Tag("PLAT-15")` y `@DisplayName("CA-xx · …")`
(`.claude/rules/pruebas.md`). `@duda` = depende de una pregunta abierta del alcance (§8).

| CA | Criterio | Datos | Esperado | Tests |
|----|----------|-------|----------|-------|
| CA-01 | Sin `participantId` no hay `canRedeem` | `prd_p15n04`, canal `ADMIN` | 200 · `stock` 50 · `status` `ACTIVE` · `redemptionLimit` `{true, 2, 30}` · sin `canRedeem` | `ConsultarDisponibilidadTest` «CA-01 · sin participantId no hay canRedeem» (pendiente) |
| CA-02 | `canRedeem` según los canjes del período | `prd_p15n04`; `prt_sint02` (1 de 2), `prt_sint01` (2 de 2); canal `WEB` | 200 · `canRedeem` `true` / `false` · `stock` 50 | `ConsultarDisponibilidadTest` «CA-02 · canRedeem según los canjes del período» (pendiente) |
| CA-03 | Sin stock no se puede canjear | `prd_p15n03`, `prt_sint02` | 200 · `stock` 0 · `canRedeem` `false` | `StockTest` y `ConsultarDisponibilidadTest` «CA-03 · con stock 0 canRedeem es false» (pendiente) |
| CA-04 `@duda` | Producto inactivo | `prd_p15n06`, `prt_sint02` | 200 · `status` `INACTIVE` · `canRedeem` según P-06 | `ConsultarDisponibilidadTest` «CA-04 · un producto inactivo responde INACTIVE» (pendiente) |
| CA-05 | Stock igual a la cantidad | `prd_p15n01` (3), `quantity` 3, K02 | 200 · `stock` 0 | `StockTest`, `DescontarStockTest` «CA-05 · stock igual a la cantidad deja stock 0» (pendiente) |
| CA-06 | Stock menor que la cantidad | `prd_p15n01` (3) `quantity` 4, K11; `prd_p15n03` (0) `quantity` 1, K12 | 422 `out-of-stock` · stock 3 y 0 · sin registro | `StockTest`, `DescontarStockTest` «CA-06 · sin stock suficiente da 422 out-of-stock y no cambia nada» (pendiente) |
| CA-07 | Cantidad mínima | `prd_p15n01` `quantity` 1 (K13) y 0 (K14) | 200 · `stock` 2; 400 · stock 3 | `DescontarStockTest` «CA-07 · quantity 1 descuenta; quantity 0 da 400» (pendiente) |
| CA-08 | Frecuencia, uno por debajo | `prd_p15n04`, `prt_sint02` (1 de 2), K15 | 200 · `stock` 49; después `canRedeem` `false` | `ReglaFrecuenciaTest`, `DescontarStockTest` «CA-08 · uno por debajo de la frecuencia descuenta y agota el cupo» (pendiente) |
| CA-09 | Frecuencia en el límite | `prd_p15n04`, `prt_sint01` (2 de 2), K16 | 422 `redemption-frequency-exceeded` · stock 50 | `ReglaFrecuenciaTest`, `DescontarStockTest` «CA-09 · en el límite de frecuencia da 422» (pendiente) |
| CA-10 | Canje fuera del período | `prd_p15n04`, `prt_p15a03`, K17 | 200 · `stock` 49 | `VentanaFrecuenciaTest`, `DescontarStockTest` «CA-10 · un canje fuera del período no cuenta» (pendiente) |
| CA-11 `@duda` | Borde del período | `prd_p15n04`; `prt_p15a01` (K18), `prt_p15a02` (K19) | `prt_p15a02`: 422 `redemption-frequency-exceeded` (S-03); `prt_p15a01`: P-02 | `VentanaFrecuenciaTest`, `DescontarStockTest` «CA-11 · borde del período» (pendiente) |
| CA-12 | Frecuencia desactivada | `prd_p15n05`, `prt_sint01` (5 canjes), K20 | 200 · `stock` 49 | `ReglaFrecuenciaTest`, `DescontarStockTest` «CA-12 · con la frecuencia desactivada descuenta» (pendiente) |
| CA-13 `@duda` | Cantidad y frecuencia | `prd_p15n04`, `prt_sint02` (1 de 2), `quantity` 2, K21 | P-03: 200 · `stock` 48, o 422 `redemption-frequency-exceeded` | `ReglaFrecuenciaTest`, `DescontarStockTest` «CA-13 · cantidad 2 con un canje de 2» (pendiente) |
| CA-14 `@duda` | Fallan stock y frecuencia | `prd_p15n04`, `prt_sint01` (2 de 2), `quantity` 51, K22 | 422 con el `type` de P-07 · stock 50 | `DescontarStockTest` «CA-14 · si fallan las dos reglas responde un solo type» (pendiente) |
| CA-15 `@duda` | Descontar un producto inactivo | `prd_p15n06`, `prt_sint02`, K23 | P-06; si no es 200, stock 10 | `DescontarStockTest` «CA-15 · descontar un producto inactivo» (pendiente) |
| CA-16 | Misma clave, mismo cuerpo | `prd_p15n01`, K01 dos veces | 200 y 200 · `stock` 2 · `getAvailability` 2 · un registro | `IdempotenciaDescuentoTest` «CA-16 · misma clave y mismo cuerpo no descuenta dos veces» (pendiente) |
| CA-17 | Misma clave, otro cuerpo | Tras CA-16, K01 con `quantity` 2 | 409 · stock 2 | `IdempotenciaDescuentoTest` «CA-17 · misma clave y otro cuerpo da 409» (pendiente) |
| CA-18 | Devolver tras descontar | `prd_p15n02` (1): K03 y luego K04 | 200 · `stock` 0; 200 · `stock` 1 | `RestaurarStockTest` «CA-18 · devolver tras descontar recupera la unidad» (pendiente) |
| CA-19 | Devolver dos veces, misma clave | Tras CA-18, K04 otra vez | 200 · `stock` 1 | `RestaurarStockTest` «CA-19 · devolver dos veces con la misma clave no suma dos veces» (pendiente) |
| CA-20 `@duda` | Devolver dos veces, otra clave | Tras CA-18, K05 | P-05 · el stock no pasa de 1 | `RestaurarStockTest` «CA-20 · devolver dos veces con otra clave» (pendiente) |
| CA-21 `@duda` | Devolver libera el cupo | `prd_p15n04`, `ord_p15_0102` de `prt_sint01`, K10 | 200 · `stock` 51 · `canRedeem` según P-04 | `RestaurarStockTest` «CA-21 · devolver libera el cupo de frecuencia» (pendiente) |
| CA-22 | Última unidad, dos a la vez | `prd_p15n02` (1); K06 (`prt_sint01`) y K07 (`prt_sint02`) a la vez | Un 200 · `stock` 0 y un 422 `out-of-stock` · stock 0 · un registro | `DescuentoConcurrenteTest` «CA-22 · dos descuentos simultáneos de la última unidad: uno 200 y otro 422» (pendiente) |
| CA-23 | Frecuencia, dos a la vez | `prd_p15n04`; K08 y K09 de `prt_sint02` (1 de 2) a la vez | Un 200 y un 422 `redemption-frequency-exceeded` · stock 49 | `DescuentoConcurrenteTest` «CA-23 · dos descuentos simultáneos del mismo participante: uno 200 y otro 422 de frecuencia» (pendiente) |
| CA-24 | El operador repone | Canal `ADMIN`, `prd_p15n03`, `{40, "Reposición sintética de diciembre"}` | 200 · `stock` 40; `canRedeem` de `prt_sint02` `true` | `FijarStockTest` «CA-24 · el operador repone el stock y se puede canjear» (pendiente) |
| CA-25 | Fronteras de `updateStock` | `prd_p15n03`: `stock` 0; `stock` -1; sin `reason` | 200 · `stock` 0; 400; 400 · stock sin cambio | `FijarStockTest` «CA-25 · stock 0 se admite; -1 o sin reason da 400» (pendiente) |
| CA-26 `@duda` | Stock sin límite | Beneficio de Bim con stock -1 | P-01 | `FijarStockTest` «CA-26 · stock sin límite» (pendiente) |
| CA-27 | `X-UIRequest` o `Authorization` no válidos | Variantes de «`X-UIRequest` de prueba»; K24 | 401 · ningún stock cambia | `SeguridadUIRequestTest` «CA-27 · firma, aud, exp, jti o Authorization no válidos dan 401» (pendiente) |
| CA-28 | Otro tenant | `prd_p15t01` en `cat_el-tornillo_main` con `X-UIRequest` de `prg_bim`; K25 | 403 en `getAvailability` y `decrementStock` · stock 10 | `TenantTest` «CA-28 · un catálogo de otro tenant da 403» (pendiente) |
| CA-29 | No existe | `prd_p15n99`; `prd_p15t01` bajo `cat_bim_main`; `cat_p15x99`; K26 | 404 | `TenantTest` «CA-29 · un producto o catálogo inexistente da 404» (pendiente) |
| CA-30 `@duda` | Llamador no autorizado | `decrementStock` (K27) y `restoreStock` (K28) con token de participante; `updateStock` con canal `WEB` | 403 según P-08 y P-10 · stock sin cambio | `LlamadorNoAutorizadoTest` «CA-30 · un llamador que no es el orquestador ni un admin da 403» (pendiente) |
| CA-31 | Fallo interno | `prd_p15n01`, K29, `X-Correlation-Id` `c0rr-p15-31`; la base falla | 500 · `correlationId` `c0rr-p15-31` · stock 3 · sin registro | `FalloInternoTest` «CA-31 · un fallo de la base da 500 con correlationId y sin cambios» (pendiente) |

## Datos sintéticos

Todo es inventado (`../../../claude-promotick/base/CLAUDE.md`). Reutiliza de `qa/casos/datos-sinteticos.md` los programas `prg_bim` y
`prg_el-tornillo`, los catálogos `cat_bim_main` y `cat_el-tornillo_main` y los participantes `prt_sint01` y
`prt_sint02`. Los ids nuevos llevan `p15` para no chocar con los de la base común. En las pruebas se cargan con
`cores/core-catalogo/src/test/resources/datos-plat15.sql` (plan, F4).

### Productos (core-catalogo)

| productId | catalogId | `status` | `stock` | `redemptionLimit` | Para qué |
|---|---|---|---|---|---|
| `prd_p15n01` | `cat_bim_main` | `ACTIVE` | 3 | `{enabled: false}` | Fronteras de stock y cantidad, idempotencia, fallo interno |
| `prd_p15n02` | `cat_bim_main` | `ACTIVE` | 1 | `{enabled: false}` | Restauración y última unidad |
| `prd_p15n03` | `cat_bim_main` | `ACTIVE` | 0 | `{enabled: false}` | Agotado y reposición |
| `prd_p15n04` | `cat_bim_main` | `ACTIVE` | 50 | `{enabled: true, maxPerParticipant: 2, periodDays: 30}` | Frecuencia y período |
| `prd_p15n05` | `cat_bim_main` | `ACTIVE` | 50 | `{enabled: false}` | Frecuencia desactivada con canjes previos |
| `prd_p15n06` | `cat_bim_main` | `INACTIVE` | 10 | `{enabled: false}` | Producto inactivo |
| `prd_p15t01` | `cat_el-tornillo_main` | `ACTIVE` | 10 | `{enabled: false}` | Otro tenant |
| `prd_p15n99` | — | — | — | — | No existe |
| `cat_p15x99` (catálogo) | — | — | — | — | No existe |

### Participantes propios

`prt_p15a01`, `prt_p15a02` y `prt_p15a03`, de `prg_bim`, sólo para los canjes del borde del período. core-catalogo no
comprueba que existan (S-04); no hace falta darlos de alta en participantes-membresias.

### Canjes previos (`registro_canje`)

Todos con `quantity` 1, `reference.type` `ORDER` y sin restaurar. «Días antes» se cuenta desde «ahora».

| Producto | Participante | Instante (`America/Lima`) | Días antes | `reference.id` | Para qué |
|---|---|---|---|---|---|
| `prd_p15n04` | `prt_sint01` | 2026-11-20T10:00:00-05:00 | 11 | `ord_p15_0101` | CA-02, 09, 14 |
| `prd_p15n04` | `prt_sint01` | 2026-11-25T10:00:00-05:00 | 6 | `ord_p15_0102` | CA-02, 09, 14, 21 |
| `prd_p15n04` | `prt_sint02` | 2026-11-25T10:00:00-05:00 | 6 | `ord_p15_0103` | CA-02, 08, 13, 23 |
| `prd_p15n04` | `prt_p15a01` | 2026-11-01T10:00:00.000-05:00 | 30 exactos | `ord_p15_0111` | CA-11 (borde, P-02) |
| `prd_p15n04` | `prt_p15a01` | 2026-11-25T10:00:00-05:00 | 6 | `ord_p15_0112` | CA-11 |
| `prd_p15n04` | `prt_p15a02` | 2026-11-01T10:00:00.001-05:00 | 30 menos 1 ms | `ord_p15_0121` | CA-11 (dentro, S-03) |
| `prd_p15n04` | `prt_p15a02` | 2026-11-25T10:00:00-05:00 | 6 | `ord_p15_0122` | CA-11 |
| `prd_p15n04` | `prt_p15a03` | 2026-11-01T09:59:59.999-05:00 | 30 y 1 ms | `ord_p15_0131` | CA-10 (fuera) |
| `prd_p15n04` | `prt_p15a03` | 2026-11-25T10:00:00-05:00 | 6 | `ord_p15_0132` | CA-10 |
| `prd_p15n05` | `prt_sint01` | 2026-11-05, 11-10, 11-15, 11-20 y 11-25, a las 10:00:00-05:00 | 26, 21, 16, 11, 6 | `ord_p15_0141` a `ord_p15_0145` | CA-12 |

El `stock` de la tabla de productos ya descuenta estos canjes: no hay que recalcularlo.

### Claves de idempotencia y cuerpos

`Kxx` = `15150000-0000-4000-8000-0000000000xx` (UUID fijo; p. ej. K07 = `15150000-0000-4000-8000-000000000007`).
Cuerpo `StockOperation` = `{quantity, participantId, reference: {type: "ORDER", id}}`.

| Clave | Operación | Producto | `quantity` | `participantId` | `reference.id` | CA |
|---|---|---|---|---|---|---|
| K01 | `decrementStock` | `prd_p15n01` | 1 (y 2 en CA-17) | `prt_sint01` | `ord_p15_0001` | CA-16, 17 |
| K02 | `decrementStock` | `prd_p15n01` | 3 | `prt_sint01` | `ord_p15_0002` | CA-05 |
| K03 | `decrementStock` | `prd_p15n02` | 1 | `prt_sint01` | `ord_p15_0003` | CA-18 |
| K04, K05 | `restoreStock` | `prd_p15n02` | 1 | `prt_sint01` | `ord_p15_0003` | CA-18, 19 / CA-20 |
| K06, K07 | `decrementStock` | `prd_p15n02` | 1 | `prt_sint01` / `prt_sint02` | `ord_p15_0006` / `ord_p15_0007` | CA-22 |
| K08, K09 | `decrementStock` | `prd_p15n04` | 1 | `prt_sint02` | `ord_p15_0008` / `ord_p15_0009` | CA-23 |
| K10 | `restoreStock` | `prd_p15n04` | 1 | `prt_sint01` | `ord_p15_0102` | CA-21 |
| K11, K12 | `decrementStock` | `prd_p15n01` / `prd_p15n03` | 4 / 1 | `prt_sint01` | `ord_p15_0011` / `ord_p15_0012` | CA-06 |
| K13, K14 | `decrementStock` | `prd_p15n01` | 1 / 0 | `prt_sint01` | `ord_p15_0013` / `ord_p15_0014` | CA-07 |
| K15 | `decrementStock` | `prd_p15n04` | 1 | `prt_sint02` | `ord_p15_0015` | CA-08 |
| K16 | `decrementStock` | `prd_p15n04` | 1 | `prt_sint01` | `ord_p15_0016` | CA-09 |
| K17 | `decrementStock` | `prd_p15n04` | 1 | `prt_p15a03` | `ord_p15_0017` | CA-10 |
| K18, K19 | `decrementStock` | `prd_p15n04` | 1 | `prt_p15a01` / `prt_p15a02` | `ord_p15_0018` / `ord_p15_0019` | CA-11 |
| K20 | `decrementStock` | `prd_p15n05` | 1 | `prt_sint01` | `ord_p15_0020` | CA-12 |
| K21 | `decrementStock` | `prd_p15n04` | 2 | `prt_sint02` | `ord_p15_0021` | CA-13 |
| K22 | `decrementStock` | `prd_p15n04` | 51 | `prt_sint01` | `ord_p15_0022` | CA-14 |
| K23 | `decrementStock` | `prd_p15n06` | 1 | `prt_sint02` | `ord_p15_0023` | CA-15 |
| K24 | `decrementStock` | `prd_p15n01` | 1 | `prt_sint01` | `ord_p15_0024` | CA-27 |
| K25 | `decrementStock` | `prd_p15t01` (`cat_el-tornillo_main`) | 1 | `prt_sint01` | `ord_p15_0025` | CA-28 |
| K26 | `decrementStock` | `prd_p15n99` | 1 | `prt_sint01` | `ord_p15_0026` | CA-29 |
| K27, K28 | `decrementStock` / `restoreStock` | `prd_p15n01` | 1 | `prt_sint01` | `ord_p15_0027` | CA-30 |
| K29 | `decrementStock` | `prd_p15n01` | 1 | `prt_sint01` | `ord_p15_0029` | CA-31 |

### `X-UIRequest` y `Authorization` de prueba

Claims base de `datos-sinteticos.md` con `aud` `core-catalogo`, `iat` = «ahora», `exp` = «ahora» + 60 s, `jti`
`uir_p15_<n>` distinto en cada petición, `tenantId` `bim`, `programId` `prg_bim`, `catalogId` `cat_bim_main`. El
`channel` sigue la matriz del Gateway (`gen-gateway-rutas.py`, guía `gateway-autorizacion.html`):

| Operación | `channel` | `participantId` del `X-UIRequest` | `Authorization` (Bearer de prueba, llave generada al arrancar) |
|---|---|---|---|
| `getAvailability` con `participantId` | `WEB` | El de la consulta | De participante |
| `getAvailability` sin `participantId` | `ADMIN` | — | De admin |
| `updateStock` | `ADMIN` (`WEB` sólo en CA-30) | — | De admin (de participante en CA-30) |
| `decrementStock`, `restoreStock` | `WEB` (S-10, P-09: no hay canal de servicio) | El del cuerpo | Identidad de servicio del orquestador; qué dato la identifica, P-08 (de participante en CA-30) |

Variantes de CA-27, sobre `getAvailability` de `prd_p15n01` y, salvo el `jti` repetido, sobre K24:

| Variante | Cambio |
|---|---|
| Firma | Firmado con una segunda llave ES256 de prueba, no la configurada |
| `aud` | `core-puntos` |
| Caducado | `iat` = «ahora» − 61 s, `exp` = «ahora» − 1 s |
| `jti` repetido | El mismo `X-UIRequest` (`jti` `uir_p15_27`) en dos peticiones: la primera 200, la segunda 401 |
| Sin `Authorization` | Sin la cabecera |

`X-Correlation-Id`: `c0rr-p15-<CA>` (p. ej. `c0rr-p15-31`).
