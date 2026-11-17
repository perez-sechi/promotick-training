# PLAT-18 · Emitir el cupón de un canje y registrar su consumo en el local

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-18 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **aplicación cliente, y el integrador que valida en la tienda**, quiero **que la plataforma emita el cupón de
> cada canje y registre su consumo en el local, con sus montos**, para **que el participante use su beneficio una
> sola vez y la marca y la aplicación cliente sepan cuánto paga cada una**.

**Sin contrato.** Ningún Core tiene el cupón del canje ni su consumo, y «cupón» ya es el código de descuento del
checkout (`Discount.code`, C-E16). Primero **ADR-022** («Pendiente — con propuesta»: qué Core es dueño, P-E08) y un
**contrato nuevo** revisado con `contratos/.github/PULL_REQUEST_TEMPLATE.md`; después, el código (épica §0). Todos los
CA son **(c)**: dependen de ese contrato; códigos y estados son **propuestos**. Las reglas salen de Bim. Borrador de
la IA: lo revisa y aprueba una persona.

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue la aplicación cliente:** al canjear, el participante recibe un cupón con código, inicio, fin y
  estado; en el local, el validador informa el consumo y recibe la compra, el descuento y el monto final, o un rechazo
  con su causa.
- **Qué consigue el programa:** cada cupón se consume una sola vez, también con dos consumos a la vez; los montos se
  redondean al céntimo y, si el beneficio es subvencionado, lo que paga la marca más lo que paga la aplicación
  cliente da el descuento exacto.
- **Por qué ahora:** cierra el camino del canje (PLAT-13) en la aplicación de referencia: sin consumo, el cupón no se
  usa en el local. Es una de las dos historias de la revisión de diseño (sesión 04, épica §4). La prioridad: P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Programar antes de que se aprueben ADR-022 y el PR del contrato.
- Debitar puntos y el orden de las validaciones del canje (-1…-8): PLAT-13 (C-E04). Stock y frecuencia: PLAT-15.
- Configurar tipo, valor, tope, vigencia, campaña y subvención del beneficio, y los locales: PLAT-14 (hoy no están en
  `Product`). Cargar los códigos de precarga y reutilizables (en Bim, por Excel): lo ubica ADR-022.
- La precarga automática a nombre del participante técnico «Precarga» (P-06); anular un cupón (P-07); revertir un
  consumo (Bim no lo describe).
- Ver los cupones del participante y la imagen del QR (C-E17), el reporte de consumos del validador, la exportación
  de cupones y consumos al datalake y los reportes de subvencionados y consumos: usan este contrato, pero son
  huecos de PLAT-19 y PLAT-20 (P-08).
- Guardar el nivel del participante al consumir («Reglas del negocio › Consumo»): depende de PLAT-12 (C-E03).
- El cobro en el local y la liquidación entre la marca y la aplicación cliente.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | El cupón se emite dentro del canje de PLAT-13 (`rdm_…`): un canje, un cupón. Si el cupón no se puede emitir, el canje no se confirma (P-11) | Arquitectura | Pendiente |
| S-02 | El validador en tienda consume por el Gateway con un client `client_credentials` del programa (ADR-004), con una operación externa nueva en api-gateway; la aplicación cliente usa la interna, con `X-UIRequest` (T-01) | Arquitectura | Pendiente |
| S-03 | Consumir tiene efecto económico: exige `Idempotency-Key` (T-03). Un reintento con la misma clave no es un segundo consumo | Arquitectura | Pendiente |
| S-04 | Los rechazos de negocio responden 422 con un `type` por causa (T-02, C-E06); un código que no existe, 404; uno de otro tenant, 403 (T-05). Bim junta «no existe» y «vencido» en -2 | Arquitectura | Pendiente |
| S-05 | Montos en soles con dos decimales, calculados en decimal exacto (no en coma flotante); monto final = compra − descuento ya redondeado | Negocio | Pendiente |
| S-06 | En una oferta, el descuento es la compra menos el precio de oferta | Negocio | Pendiente |
| S-07 | La marca del cupón es la `brandId` del producto canjeado (core-catalogo, tag `brands`) | Arquitectura | Pendiente |
| S-08 | Un consumo rechazado no cambia el estado del cupón | Negocio | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7; «ahora» = 2026-12-01T10:00:00-05:00. Salvo que el CA diga otra cosa: el canje es de
`prt_sint01` en `prg_bim`; consume el client `cli_p18n01` con la marca `brd_p18n01` y el local `loc_p18n01`; cada
consumo lleva su propia `Idempotency-Key`. Montos en soles. Estados propuestos: `ACTIVE`, `CONSUMED`, `CANCELLED`,
`EXPIRED` (activo, consumido, anulado y vencido en Bim). Todos los CA son **(c)**.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | Canje `rdm_p18n01` de `prd_p18n01` (descuento 20 %, tope 30,00, vigencia 30 días, sin precarga ni reutilizable) | Cupón `ACTIVE` con un código generado, inicio 2026-12-01, fin 2026-12-31 (P-02), y el 20 % y el tope 30,00 copiados del beneficio |
| CA-02 | Canje `rdm_p18n02` de `prd_p18n09`, sin vigencia; su campaña termina el 2026-12-20 | Cupón con fin 2026-12-20 |
| CA-03 | A `prd_p18n06` le queda el código de precarga `P18PRE01`. Canjean `prt_sint01` y después `prt_sint02` | El primero recibe un cupón con `P18PRE01`; el segundo, 422 (Bim: -6) y ningún cupón |
| CA-04 | `prd_p18n07` usa el código reutilizable `P18REU01`, con 1 uso. Canjean `prt_sint01` y después `prt_sint02` | El primero recibe un cupón con `P18REU01`, que queda con 0 usos; el segundo, 422 (Bim: -3) y ningún cupón |
| CA-05 | A `prd_p18n10` le queda un código de precarga, `P18PRE02`; `prt_sint01` y `prt_sint02` canjean a la vez | Un cupón con `P18PRE02` y un 422; el código queda en un solo cupón |
| CA-06 | `prt_sint02` tiene `P18C06A` (`prd_p18n01`, `ACTIVE` hasta 2026-12-15) y `prt_sint01` tiene `P18C06B` (`prd_p18n01`, `CONSUMED`); los dos vuelven a canjear `prd_p18n01` | `prt_sint02`: 422 (Bim: -5), sin cupón nuevo. `prt_sint01`: recibe un cupón nuevo |
| CA-07 | Cupón `P18C07` (`prd_p18n01`: 20 %, tope 30,00); compra 100,00 | 201: compra 100,00, descuento 20,00, monto final 80,00; `P18C07` queda `CONSUMED` |
| CA-08 | Tope (`prd_p18n01`): compras de 149,95, 150,00 y 150,05 | Descuentos 29,99, 30,00 y 30,00 (el 20 % de 150,05 es 30,01); finales 119,96, 120,00 y 120,05 |
| CA-09 | Medio céntimo (`prd_p18n02`, 15 %): compras de 33,03 y 33,10 | 4,9545 → descuento 4,95 y final 28,08; 4,965 → descuento 4,97 y final 28,13 |
| CA-10 | Oferta (`prd_p18n03`, precio 49,90): compras de 79,90 y de 49,90 | Monto final 49,90 en las dos; descuentos 30,00 y 0,00 (S-06) |
| CA-11 | Oferta por encima de la compra (`prd_p18n03`): compra 49,89 | 422 (Bim: -5), sin montos; el cupón sigue `ACTIVE` |
| CA-12 | Sólo texto (`prd_p18n04`): compra 80,00 | Descuento 0,00, monto final 80,00 (P-09) |
| CA-13 | Subvencionado (`prd_p18n05`: 15 %; la aplicación cliente paga el 50 % del descuento): compra 33,10 | Descuento 4,97 y final 28,13; queda guardado marca 2,49 (2,485 redondeado) y aplicación cliente 2,48: suman 4,97, no 4,98 |
| CA-14 | `P18C14` se emitió con `prd_p18n08` al 15 % y subvención del 50 %; hoy el beneficio da 10 % y 40 %. Compra 100,00 | Descuento 15,00 (el del cupón) y final 85,00; reparto con el 40 % de hoy: marca 9,00 y aplicación cliente 6,00 |
| CA-15 | `P18C07`, ya consumido en CA-07, se informa otra vez con otra `Idempotency-Key` | 422 (Bim: -4); no hay segundo consumo |
| CA-16 | Se repite el consumo de CA-07 con la misma clave y el mismo cuerpo; después, misma clave y compra 90,00 | 200 con los montos originales (20,00 y 80,00) y ningún consumo nuevo; con otro cuerpo, 409 (T-03) |
| CA-17 | Dos consumos simultáneos de `P18C17` (`prd_p18n01`), compra 100,00, con claves distintas | Uno recibe 201 (20,00 y 80,00) y el otro 422 (Bim: -4); queda un solo consumo |
| CA-18 | Vigencia (`prd_p18n01`, compra 100,00): `P18C18A` con fin 2026-12-02, `P18C18B` con fin 2026-11-30 y `P18C18C` con fin hoy | `P18C18A` se consume; `P18C18B`: 422 (Bim: -2), sin consumo; `P18C18C`: **pendiente de P-02** |
| CA-19 | `P18C19`, `CANCELLED` | 422 (Bim: -3); sigue `CANCELLED` |
| CA-20 | Se informa `P18REU01`, el código reutilizable del cupón de `prt_sint01` con `prd_p18n07` | 422 (Bim: -2, fase 6e: «un cupón reutilizable se rechaza»); el cupón sigue `ACTIVE` |
| CA-21 | `P18C21` (`brd_p18n01`) informado con la marca `brd_p18n02` y su local `loc_p18n02` | 422 (Bim: -6); sigue `ACTIVE`. Marca correcta con un local de otra marca: **pendiente de P-03** |
| CA-22 | Código `P18NOEXISTE` | 404, sin consumo |
| CA-23 | `P18C51`, cupón de `prg_el-tornillo`, con el contexto de `prg_bim` | 403 (T-05), sin consumo |
| CA-24 | Consumo sin `Idempotency-Key`; consumo con compra −1,00 | 400 en los dos, sin consumo. Compra 0,00: **pendiente de P-04** |
| CA-25 | Sin token; con el client `cli_p18n02`, que no tiene el permiso de consumo | 401; 403. Qué scope da el permiso: **P-08** |
| CA-26 | Falla interna al registrar el consumo de `P18C26` | 500 con `correlationId`; `P18C26` sigue `ACTIVE` y sin consumo |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (de Bim; entre comillas, la sección):
- El cupón tiene código, QR, inicio, fin y estado (activo, consumido, anulado o vencido) y copia tipo, valor y tope
  del beneficio al canjear («El modelo del negocio › Cupón»). Vence al cumplirse la vigencia, contada desde el canje;
  sin vigencia, al terminar la campaña («Reglas del negocio › Canje»).
- El código sale de la precarga (un solo uso), de un reutilizable al que se le descuenta un uso o se genera
  («Cupones y códigos»). Sin precarga, -6; sin usos, -3; con un cupón vigente del mismo beneficio, -5 («Canje»).
- Consumo: llegan código, compra, marca y local. Un solo consumo por cupón, también en una carrera (-4); se rechaza
  el inexistente, vencido o reutilizable (-2), el anulado (-3) y el de otra marca (-6) («Consumo»; «De los SP a
  Java › Lo que hace hoy el SP…», `ConsumoConcurrenteIT`).
- Descuento: porcentaje con el tope como máximo. Oferta: el final es el precio de oferta; si supera la compra, -5.
  Texto: sin descuento. Redondeo a céntimos, medio céntimo hacia arriba. Subvención: la aplicación cliente paga su
  porcentaje y la marca el resto, redondeado; la aplicación cliente, la diferencia. El descuento sale del cupón; la
  subvención, del beneficio al consumir («Consumo»).
- Plataforma: RFC 9457 y 422 (T-02, C-E06); `Idempotency-Key` (T-03); 403 y 404 (T-05); contract test (T-06);
  OpenTelemetry y logs JSON con `correlationId` (T-07).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Bajo el tope / en el tope / sobre el tope | 20 % de 149,95 / 150,00 / 150,05 | 29,99 / 30,00 / 30,00 |
| Bajo el medio céntimo / en el medio céntimo | 15 % de 33,03 = 4,9545 / de 33,10 = 4,965 | 4,95 / 4,97. En coma flotante 4,965 es 4,96499…: el CA-09 lo detecta (S-05) |
| Oferta bajo / igual / sobre la compra | 49,90 con compra 79,90 / 49,90 / 49,89 | Final 49,90 / final 49,90 / 422 |
| Reparto en el medio céntimo | 50 % de 4,97 = 2,485 | Marca 2,49, aplicación cliente 2,48 |
| Precarga o reutilizable: queda 1 / no queda | `P18PRE01`, `P18REU01` | Cupón con ese código / 422 |
| Fin mañana / ayer / hoy | 2026-12-02 / 2026-11-30 / 2026-12-01 | Se consume / 422 / P-02 |
| Reintento / segundo consumo / carrera | Misma clave / otra clave / dos a la vez | 200 / 422 / un 201 y un 422 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad de un Core; las pantallas de la aplicación cliente quedan fuera (épica §0). Respuestas
**propuestas** (las fija el PR del contrato):

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 201 | Cupón emitido; consumo registrado | Cupón: código, inicio, fin, estado, tipo, valor y tope. Consumo: compra, descuento y monto final (el reparto, P-10) |
| 200 | Reintento con la misma `Idempotency-Key` y el mismo cuerpo | El resultado original |
| 400 | Falta `Idempotency-Key`; campo con tipo o formato no válido | Problem |
| 401 | Sin token o `X-UIRequest` no válido | Problem |
| 403 | Sin el permiso de consumo; cupón de otro tenant | Problem |
| 404 | Código que no existe en el programa | Problem |
| 409 | Misma `Idempotency-Key` con otro cuerpo | Problem |
| 422 | Ya consumido, vencido, anulado, reutilizable, de otra marca; oferta sobre la compra; sin códigos ni usos; cupón vigente del mismo beneficio | Problem con un `type` por causa (P-05) |
| 500 | Fallo interno | Problem con `correlationId`; sin consumo ni cambio del cupón |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base común: `qa/casos/datos-sinteticos.md` (`prg_bim`, `prg_el-tornillo`, `cat_bim_main`, `prt_sint01`, `prt_sint02`).
«Ahora» = **2026-12-01T10:00:00-05:00**. Todos sintéticos; las credenciales de los clients se generan al arrancar la
prueba. Ids nuevos de esta historia con `p18`; los códigos de cupón son valores de negocio, no ids. Cada CA, y cada
compra de un CA que tiene varias, parte de la base común más sólo su cupón: así nadie tiene dos cupones vigentes del
mismo beneficio (-5). Los cupones son de `prt_sint01`, salvo `P18C06A` (de `prt_sint02`) y `P18C51` (de `prt_sint51`).

| Dato | Qué es | Para qué |
|------|--------|----------|
| `brd_p18n01` con `loc_p18n01`; `brd_p18n02` con `loc_p18n02` | Marcas de `prg_bim` y un local de cada una (los locales: PLAT-14) | Marca y local del consumo; CA-21 |
| `cli_p18n01`, `cli_p18n02` | Clients de `prg_bim`: el primero con el permiso de consumo, el segundo sin él (P-08) | CA-25 |
| `prd_p18n01` | `brd_p18n01`; descuento 20 %, tope 30,00, vigencia 30 días, código generado | CA-01, CA-06…08, CA-15…18 |
| `prd_p18n02` / `prd_p18n03` / `prd_p18n04` | 15 %, tope 50,00 / oferta 49,90 / sólo texto | CA-09 / CA-10, CA-11 / CA-12 |
| `prd_p18n05` / `prd_p18n08` | 15 %, tope 50,00, subvención 50 % / al emitir `P18C14`, 15 % y 50 %; hoy, 10 % y 40 % | CA-13 / CA-14 |
| `prd_p18n06`, `prd_p18n10` / `prd_p18n07` | Precarga con un código (`P18PRE01`, `P18PRE02`) / reutilizable `P18REU01` con 1 uso | CA-03, CA-05 / CA-04, CA-20 |
| `prd_p18n09` / `prd_p18n51` | Sin vigencia, campaña hasta el 2026-12-20 / producto de `cat_el-tornillo_main` | CA-02 / CA-23 |

| Código del cupón | Beneficio | Estado y fin | Para qué |
|------------------|-----------|--------------|----------|
| `P18C07`, `P18C17`, `P18C21`, `P18C26` | `prd_p18n01` | `ACTIVE`, 2026-12-31 (`P18C07` ya `CONSUMED` en CA-15 y CA-16) | CA-07, CA-15…17, CA-21, CA-26 |
| `P18C08A`…`C` / `P18C09A`, `B` / `P18C10A`, `B`, `P18C11` / `P18C12` / `P18C13` / `P18C14` | `prd_p18n01` / `n02` / `n03` / `n04` / `n05` / `n08` | `ACTIVE`, 2026-12-31 | CA-08 / CA-09 / CA-10, CA-11 / CA-12 / CA-13 / CA-14 |
| `P18C18A` / `P18C18B` / `P18C18C` | `prd_p18n01` | Fin 2026-12-02 / 2026-11-30 / 2026-12-01 | CA-18 |
| `P18C19` / `P18REU01` | `prd_p18n01` / `prd_p18n07` | `CANCELLED` / `ACTIVE` (código reutilizable) | CA-19 / CA-20 |
| `P18C06A` / `P18C06B` / `P18C51` | `prd_p18n01` / `prd_p18n01` / `prd_p18n51` | `ACTIVE` hasta 2026-12-15 / `CONSUMED` / `ACTIVE` | CA-06 / CA-23 |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | P-E08: ¿qué Core es dueño del cupón y del consumo (core-puntos, junto al canje; core-catalogo, junto a productos, marcas y `Discount`; o uno nuevo)? ¿Qué nombre lleva el recurso para no chocar con `Discount.code` (C-E16)? Lo responde ADR-022 | Arquitectura | 2026-11-24 | — |
| P-02 | El fin del cupón, ¿es una fecha o un instante en hora de Lima (C-E11)? Un cupón que vence hoy, ¿se consume? ¿`EXPIRED` se calcula al consultar o lo cambia un proceso? | Negocio | 2026-11-24 | — |
| P-03 | ¿Se valida que el local sea de la marca? ¿Qué responde un local de otra marca o inexistente? (los locales no existen en la plataforma: PLAT-14) | Negocio | 2026-11-24 | — |
| P-04 | ¿Qué responde una compra de 0,00 o con más de dos decimales? ¿Puede un descuento no tener tope? | Negocio | 2026-11-24 | — |
| P-05 | ¿Qué `type` lleva cada 422? Si fallan dos reglas (ya consumido y de otra marca), ¿cuál gana? ¿El segundo consumo es 422 (regla) o 409 (duplicado, T-02)? | Arquitectura | 2026-11-24 | — |
| P-06 | ¿La plataforma necesita la precarga automática a nombre de un participante técnico («Precarga»), que no puede pedir token y no sale en reportes? | Negocio | 2026-11-24 | — |
| P-07 | ¿Quién anula un cupón y cuándo? Bim tiene el estado, pero no la acción | Negocio | 2026-11-24 | — |
| P-08 | ADR-004 sólo da `points:read`, `points:write` y `catalog:read`: ¿qué scope autoriza el consumo? ¿La consulta de cupones y el QR sin autenticación (C-E17) entran en esta historia o en otra? | Arquitectura | 2026-11-24 | — |
| P-09 | ¿El beneficio «sólo texto» es el «solo informativo» que el canje rechaza (-7)? Si lo es, no hay cupones de texto que consumir y CA-12 sobra | Negocio | 2026-11-24 | — |
| P-10 | ¿El validador recibe el reparto marca/aplicación cliente? ¿El contrato recibe el documento y el nombre que hoy envía el validador («Datos personales»)? Si sí, ¿para qué y quién los ve? | Negocio | 2026-11-24 | — |
| P-11 | ¿En qué paso del canje (PLAT-13, PLAT-15) se reserva el código y cómo se deshace lo ya tomado si otro paso falla? | Arquitectura | 2026-11-24 | — |

Además, de la épica: P-E01 (stack), P-E04 (si el canje gasta puntos), P-E05 (quién traduce errores y paginación),
P-E09 (definición de hecho), P-E11 (prioridad). Conflictos: C-E06, C-E11, C-E16, C-E17.

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) (§4, fila PLAT-18; §5, C-E06, C-E16, C-E17; §6, P-E08) |
| ADR por escribir | pendiente · `contratos/adrs/ADR-022.md` («Pendiente — con propuesta»: dueño del cupón y del consumo) |
| Contrato | pendiente · `contratos/apis/<Core de ADR-022>/…/openapi.yaml` y la operación externa en [`api-gateway`](../../contratos/apis/api-gateway/v0.1.0/openapi.yaml); PR con [`PULL_REQUEST_TEMPLATE.md`](../../contratos/.github/PULL_REQUEST_TEMPLATE.md), incluido `gen-gateway-rutas.py` si cambia la autorización |
| Contratos relacionados | [`core-puntos`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml) `createRedemption`, `AppliedDiscount`; [`core-catalogo`](../../contratos/apis/core-catalogo/v0.1.0/openapi.yaml) `Discount.code`, tag `brands` |
| ADR | [ADR-004](../../contratos/adrs/ADR-004.md) (Gateway y scopes), [ADR-016](../../contratos/adrs/ADR-016.md) (tecnología del Gateway, pendiente) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html) «Alcance › El modelo del negocio», «Reglas del negocio › Canje, Consumo, Cupones y códigos», «Contratos de integración» (`POST /validcode/exchange`), «De los SP a Java › Lo que hace hoy el SP…» |
| Especificación (`spec.md`) y plan (`plan.md`) | pendiente · `docs/specs/<módulo de ADR-022>/` |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-18-cupon-consumo.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-18-cupon-consumo.md` |
| Historia en Jira | `PLAT-18` (provisional, P-E10) |
| Pull request | pendiente |
