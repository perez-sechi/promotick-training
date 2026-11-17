# PLAT-12 · Calcular el nivel del participante por sus puntos vigentes

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-12 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **aplicación cliente** quiero **conocer el nivel de un participante, calculado con sus puntos vigentes según
> los rangos del programa, y su historial de cambios de nivel** para **mostrárselo y decidir qué beneficios puede
> canjear**.

**Fuentes:** ningún contrato tiene esta capacidad. La épica [`PLAT-1-epica.md`](PLAT-1-epica.md) (C-E03, P-E03);
ADR-018; Bim, «Alcance › El modelo del negocio» (Nivel), «Reglas del negocio › Puntos y niveles» y «Reglas del
negocio › Canje». Borrador de la IA: lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue la aplicación cliente:** el nivel del participante (nombre, orden, rango e imagen) y los puntos con
  que se calculó, sin tener su propia lógica de niveles; y el historial de cambios de nivel.
- **Qué consigue la aplicación de referencia:** en Bim, «el participante está en el nivel cuyo rango contiene sus
  puntos vigentes; cada cambio queda en un historial», y «un beneficio exige un nivel mínimo» («El modelo del
  negocio»). Sin nivel no puede validar el canje (-8, PLAT-13) ni el nivel mínimo del beneficio (PLAT-14).
- **Por qué ahora:** es una de las dos historias que empiezan por una ADR y un cambio de contrato; sirve para la
  revisión de diseño de la sesión 04 (épica §4).

**Cómo se construye (contract-first, épica §0).** Nada de código hasta completar estos pasos:
1. **ADR-021** en `contratos/adrs/ADR-021.md`, estado «Pendiente — con propuesta», con el formato de
   `contratos/adrs/CLAUDE.md` (Contexto, Decisión, Alternativas consideradas, Consecuencias) y una entrada en
   `adrs/README.md` y en `portal/guias/adrs.html`. Decide dónde vive el nivel (P-E03). Alternativas:
   - **A · core-puntos, tag nuevo `levels`** (propuesta de la IA): el nivel depende de los puntos, y core-puntos es
     «dueño único de saldo, movimientos, acumulación y débito/canje» (core-puntos `info`).
   - **B · tier de ADR-018:** cada nivel es un catálogo y el participante cambia de catálogo
     (`changeParticipantCatalog`) al cruzar un rango. En contra: el tier lleva branding, módulos y surtido
     (ADR-018), se asigna a mano y los catálogos no tienen rango ni orden.
   - **C · participantes-membresias:** el nivel como dato del perfil. En contra: ese Core no conoce los puntos.
2. **Cambio de contrato** (opción A, cambio compatible: operaciones nuevas en core-puntos v0.1.0, «v0.2» en sus
   descripciones según `contratos/apis/CLAUDE.md`), revisado con `contratos/.github/PULL_REQUEST_TEMPLATE.md`:
   - `GET /points/level?participantId=` · `getParticipantLevel`, con la forma de `getBalance` (schemas `Level`,
     `ParticipantLevel`).
   - `GET /points/level-changes?participantId=` · `listLevelChanges`, paginado (T-04) (schemas `LevelChange`,
     `LevelChangePage`).
   - Prefijo nuevo `lvl_` en `API-STYLE-GUIDE.md`; `TAG_RULES[("core-puntos", "levels")]` en `gen-gateway-rutas.py`
     (participante *self*, Admins); un ejemplo con nombre por CA (`ca01NivelIntermedio`…); `x-codeSamples`.
3. Revisión humana de la ADR y del PR; sólo entonces spec, plan y código (`contratos/CLAUDE.md`, «Cambiar un
   contrato»).

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Mantener los niveles (rango, orden, imagen, estado). En Bim lo hace el Admin («El Admin, por área › Catálogo y
  contenido»); la épica no lo asigna a ninguna historia (P-08).
- Validar el nivel en el canje (-8): lo orquesta el canje (PLAT-13). El nivel mínimo del beneficio: PLAT-14.
- El saldo y los movimientos (PLAT-9, PLAT-10) y el vencimiento (PLAT-11): aquí sólo se leen sus efectos.
- El nivel en la respuesta de la acreditación (`currentLevel` de Bim, PLAT-7) y en la cabecera `X-Live-Level`
  («Contratos de integración»): P-09.
- Cambiar de catálogo (tier) al cambiar de nivel: lo decide ADR-021 (alternativa B).
- El nivel guardado en el consumo del cupón («Reglas del negocio › Consumo»): PLAT-18.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | Los rangos son cerrados: un nivel con mínimo 1 000 y máximo 4 999 contiene el 1 000 y el 4 999. Bim sólo dice «mínimo y máximo» | Negocio | Pendiente |
| S-02 | El nivel inicial de Bim («La primera vez, el participante queda registrado en el nivel inicial», «El recorrido del participante») es el que contiene el 0 | Negocio | Pendiente |
| S-03 | Cada nivel tiene un nombre visible además de rango, orden e imagen (Bim sólo nombra estos tres) | Negocio | Pendiente |
| S-04 | Un historial sólo registra cambios: si el nivel no cambia, no hay fila nueva («cada cambio queda en un historial») | Negocio | Pendiente |
| S-05 | Un `X-UIRequest` no válido responde 401, como en el resto de core-puntos (S-02 de PLAT-9) | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

**Todos los CA dependen del contrato por escribir** (ADR-021 y el PR de la sección 1). Describen el comportamiento
observable de la capacidad; los nombres de campo y los códigos son la propuesta de la sección 6. Datos de la sección
7; `X-UIRequest` de `prg_bim`, `channel` `WEB`, salvo que se diga otra cosa.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | `prt_p12n01`, 2 500 vigentes | 200 · `points` 2500, `level` `lvl_p12n2` «Nivel 2», `order` 2, `minPoints` 1000, `maxPoints` 4999, `imageUrl` de la sección 7 |
| CA-02 | `prt_p12n02`, sin movimientos | 200 · `points` 0, «Nivel 1» (S-02) |
| CA-03 | Frontera del mínimo de «Nivel 2»: `prt_p12n03` (999) y `prt_p12n04` (1 000) | «Nivel 1» con 999; «Nivel 2» con 1000 (S-01) |
| CA-04 | Frontera del máximo de «Nivel 2»: `prt_p12n05` (4 999) y `prt_p12n06` (5 000) | «Nivel 2» con 4999; «Nivel 3» con 5000 (S-01) |
| CA-05 | Máximo del nivel más alto: `prt_p12n07` (99 999) y `prt_p12n08` (100 000) | «Nivel 3» con 99999. Con 100000: pendiente (P-04) |
| CA-06 | Vencimiento claro: `prt_p12n09` (800 + 300 con `VENCIMIENTO` de la corrida del 2026-11-30) y `prt_p12n10` (800 + 300 que vencen el 2026-12-02) | `prt_p12n09`: 800, «Nivel 1». `prt_p12n10`: 1100, «Nivel 2» |
| CA-07 | Vencimiento en el límite: `prt_p12n11` (800 + 300 que vencen el 2026-12-01, el día de «ahora») y `prt_p12n12` (800 + 300 vencidos el 2026-11-30, sin corrida) | Pendiente: P-03 para `prt_p12n11`; P-02 para `prt_p12n12` |
| CA-08 | Historial al subir: `prt_p12n13` (900, «Nivel 1», sin historial) recibe +100 (PLAT-7) y después +50 | Tras +100: «Nivel 2» y `listLevelChanges` trae 1 cambio de `lvl_p12n1` a `lvl_p12n2` con 1000 puntos y su instante. Tras +50: sigue con 1 cambio (S-04) |
| CA-09 | Historial al bajar por vencimiento: `prt_p12n14` (1 100, «Nivel 2»); la corrida `POINTS_EXPIRATION` de PLAT-11 le vence 300 | «Nivel 1» y un cambio de `lvl_p12n2` a `lvl_p12n1` con 800 puntos. Cuándo se registra el cambio: P-01 |
| CA-10 | Canje: `prt_p12n16` (2 500, «Nivel 2») registra un canje de 2 000 (`createRedemption`, PLAT-13) | Pendiente (P-02, P-E04): sigue en «Nivel 2» si el canje no cuenta, o baja a «Nivel 1» con 500 |
| CA-11 | `prt_p12n15`, `DISABLED`, con 6 000 | Propuesta: 422 · `type` `participant-disabled`, sin nivel. Pendiente (P-06) |
| CA-12 | Sin niveles: `prt_sint51` con el `X-UIRequest` de `prg_el-tornillo`, que no tiene niveles configurados | Propuesta: 422 · `type` `level-not-defined`, sin nivel. Pendiente (P-05) |
| CA-13 | `prt_sint51` con el `X-UIRequest` de `prg_bim`; `prt_sint99`; sin `participantId` | 403 `Forbidden`; 404 `NotFound`; 400 `BadRequest`. Todos `Problem` con `correlationId`, sin nivel. Igual en `listLevelChanges` |
| CA-14 | Sin `Authorization`, o con un `X-UIRequest` caducado | 401 · `Problem` (`Unauthorized`) (S-05) |
| CA-15 | Falla el almacén al calcular el nivel de `prt_p12n01` | 500 · `Problem` (`InternalError`); ni nivel ni puntos parciales |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**De la aplicación de referencia** (lo que la plataforma tiene que poder hacer):
- Un nivel es un rango de puntos (mínimo y máximo) con su orden e imagen; el participante está en el nivel cuyo
  rango contiene sus puntos vigentes; cada cambio queda en un historial («El modelo del negocio › Nivel»).
- Los vigentes son los que cuentan («El modelo del negocio › Puntos»).
- El nivel se recalcula al procesar un evento, al validar un canje y cada noche a las 00:05 de Lima para los
  participantes con puntos vencidos o con cambios en los rangos; la tarea nocturna corre una vez aunque haya varias
  réplicas («Reglas del negocio › Puntos y niveles»; «Plataforma en AWS › Tarea programada»).
- El canje compara el nivel «calculado con sus puntos vigentes en ese momento» con el del beneficio (-8, «Reglas del
  negocio › Canje»). La Api de Bim cachea el nivel 5 minutos («Plataforma en AWS › Redis»).

**De la plataforma:** el tier es el catálogo y se cambia a mano (`changeParticipantCatalog`, ADR-018): choca con un
nivel automático (C-E03). La cuenta de puntos es por programa: cambiar de tier no toca el saldo (ADR-018).

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Sin puntos | 0 | «Nivel 1» (S-02) |
| Mínimo de «Nivel 2»: por debajo / justo | 999 / 1 000 | «Nivel 1» / «Nivel 2» |
| Máximo de «Nivel 2»: justo / por encima | 4 999 / 5 000 | «Nivel 2» / «Nivel 3» |
| Máximo del nivel más alto: justo / por encima | 99 999 / 100 000 | «Nivel 3» / pendiente (P-04) |
| Vencidos con corrida / vencen mañana | `prt_p12n09` / `prt_p12n10` | 800 / 1 100 |
| Vencen «ahora» / vencidos sin corrida | `prt_p12n11` / `prt_p12n12` | Pendiente (P-03 / P-02) |
| Canje | `prt_p12n16` | Pendiente (P-02, P-E04) |
| Programa sin niveles; hueco o solape entre rangos | `prg_el-tornillo` | Pendiente (P-05) |
| Participante no activo | `prt_p12n15` | Pendiente (P-06) |
| Nivel sin cambios | +50 dentro de «Nivel 2» | Sin cambio en el historial (S-04) |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad de un Core, sin pantalla; la web, la app y el Admin de la aplicación cliente quedan
fuera de la épica (épica §0). **Respuestas propuestas, pendientes de ADR-021 y del PR del contrato:**

| Operación | Respuesta | Cuándo | Cuerpo |
|-----------|-----------|--------|--------|
| `getParticipantLevel` | 200 | Participante activo, con o sin puntos | `ParticipantLevel`: `participantId`, `programId`, `points`, `level` (`Level`: `id` `lvl_…`, `name`, `order`, `minPoints`, `maxPoints`, `imageUrl`) y `calculatedAt` |
| `listLevelChanges` | 200 | Participante del programa | `LevelChangePage` (T-04) de `LevelChange`: `fromLevelId`, `toLevelId`, `points`, `changedAt` y su causa (P-07) |
| Las dos | 400 | Sin `participantId`; paginación fuera de rango | `Problem` (`BadRequest`) |
| | 401 | Token o `X-UIRequest` no válido | `Problem` (`Unauthorized`) |
| | 403 | Participante de otro tenant | `Problem` (`Forbidden`) |
| | 404 | Participante inexistente en el programa | `Problem` (`NotFound`) |
| `getParticipantLevel` | 422 | Participante no activo (P-06) | `Problem`, `type` `participant-disabled` (el de `createRedemption`) |
| | 422 | Programa sin niveles o puntos fuera de todo rango (P-04, P-05) | `Problem`, `type` nuevo `level-not-defined` |
| Las dos | 500 | Fallo interno | `Problem` (`InternalError`) |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Fuente: [`qa/casos/datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) («ahora» = **2026-12-01T10:00:00-05:00**;
`prg_bim`, `prg_el-tornillo`, `prt_sint51`, `prt_sint99`) y los de esta historia, que irán a
`qa/casos/PLAT-12-nivel-participante.md`. Los niveles son una configuración sintética, no los de Bim (la referencia
no los da); el prefijo `lvl_` es propuesta. Política de vencimiento de `prg_bim`: `ROLLING_MONTHS` 12 (PLAT-11).

| Nivel (`prg_bim`) | Nombre | Orden | Mínimo | Máximo | Imagen |
|-------------------|--------|-------|--------|--------|--------|
| `lvl_p12n1` | Nivel 1 | 1 | 0 | 999 | `https://assets.example.com/bim/niveles/nivel-1.png` |
| `lvl_p12n2` | Nivel 2 | 2 | 1 000 | 4 999 | `https://assets.example.com/bim/niveles/nivel-2.png` |
| `lvl_p12n3` | Nivel 3 | 3 | 5 000 | 99 999 | `https://assets.example.com/bim/niveles/nivel-3.png` |

`prg_el-tornillo` no tiene niveles. Salvo que se diga otra cosa, los puntos son una acreditación `CARGA_MANUAL` con
`effectiveDate` 2026-06-01, sin canjes: así cuentan igual con cualquier definición de «vigente» (P-02).

| Participante (`prg_bim`) | Puntos | Esperado | Para qué |
|--------------------------|--------|----------|----------|
| `prt_p12n01` | 2 500 | Nivel 2 | CA-01, CA-15 |
| `prt_p12n02` | Sin movimientos | Nivel 1 · 0 | CA-02 |
| `prt_p12n03` · `prt_p12n04` | 999 · 1 000 | Nivel 1 · Nivel 2 | CA-03 |
| `prt_p12n05` · `prt_p12n06` | 4 999 · 5 000 | Nivel 2 · Nivel 3 | CA-04 |
| `prt_p12n07` · `prt_p12n08` | 99 999 · 100 000 | Nivel 3 · pendiente (P-04) | CA-05 |
| `prt_p12n09` | 800 + 300 (`effectiveDate` 2025-11-30) con `VENCIMIENTO` −300 de la corrida del 2026-11-30 | Nivel 1 · 800 | CA-06 |
| `prt_p12n10` | 800 + 300 (`effectiveDate` 2025-12-02: vencen el 2026-12-02) | Nivel 2 · 1 100 | CA-06 |
| `prt_p12n11` | 800 + 300 (`effectiveDate` 2025-12-01: vencen el 2026-12-01) | Pendiente (P-03) | CA-07 |
| `prt_p12n12` | 800 + 300 (`effectiveDate` 2025-11-30) sin corrida de vencimiento | Pendiente (P-02) | CA-07 |
| `prt_p12n13` | 900, sin historial | Nivel 1 → Nivel 2 | CA-08 |
| `prt_p12n14` | 800 + 300 (`effectiveDate` 2025-11-30), nivel guardado Nivel 2, sin corrida | Nivel 1 tras la corrida | CA-09 |
| `prt_p12n15` | 6 000; estado `DISABLED` | Pendiente (P-06) | CA-11 |
| `prt_p12n16` | 2 500 | Pendiente (P-02) | CA-10 |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿El nivel se guarda y se recalcula (al acreditar, al canjear y en una corrida nocturna, como Bim) o se calcula en cada consulta? Si se calcula, ¿cuándo se escribe el cambio por vencimiento o por cambio de rangos en el historial? | Arquitectura | 2026-11-24 | — |
| P-02 | ¿Con qué puntos se calcula: `available` (baja con el canje y sólo vence cuando corre `POINTS_EXPIRATION`) o los no vencidos a la fecha? Es P-01 de PLAT-9; si el canje gasta puntos (P-E04), canjear bajaría el nivel, y en Bim no | Negocio | 2026-11-24 | — |
| P-03 | Un punto que vence el día de la consulta, ¿cuenta todavía? ¿El vencimiento es una fecha o un instante, y en qué zona (C-E11)? | Negocio | 2026-11-24 | — |
| P-04 | ¿El nivel más alto tiene máximo? Por encima de él, ¿el participante queda en el nivel más alto o recibe `level-not-defined`? | Negocio | 2026-11-24 | — |
| P-05 | Programa sin niveles, puntos en un hueco entre rangos o rangos solapados: ¿422 `level-not-defined`? ¿Quién valida los rangos al configurarlos? | Negocio | 2026-11-24 | — |
| P-06 | Participante `DISABLED`, `BLOCKED` o `PENDING_ACTIVATION`: ¿422 `participant-disabled`, 404 o su nivel? En Bim, «uno inactivo no recibe token» («Contratos de integración») | Negocio | 2026-11-24 | — |
| P-07 | ¿Qué guarda cada cambio del historial (nivel anterior y nuevo, puntos, instante, causa: acreditación, canje, corrida u operador), quién lo consulta y cuánto se conserva? | Negocio | 2026-11-24 | — |
| P-08 | ¿Qué historia mantiene los niveles (rango, orden, imagen, estado) y el recálculo a pedido del operador (en Bim, «Participantes: … recálculo de niveles»)? La épica no la tiene | Jefe de proyecto | 2026-11-24 | — |
| P-09 | ¿La plataforma devuelve el nivel en la respuesta de la acreditación (`currentLevel`, PLAT-7) y en una cabecera como `X-Live-Level`? | Arquitectura | 2026-11-24 | — |

Además, las de la épica que le tocan: **P-E03** (¿nivel nuevo en core-puntos o tier de ADR-018? Bloquea toda la
historia), P-E04 (¿el canje gasta puntos?), P-E05 (errores de Bim, C-E06), P-E09 (definición de hecho) y P-E11.

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| ADR por escribir | pendiente · `contratos/adrs/ADR-021.md` («Pendiente — con propuesta»; formato en [`adrs/CLAUDE.md`](../../contratos/adrs/CLAUDE.md)) |
| Contrato | no existe · propuesta: [`core-puntos/v0.1.0/openapi.yaml`](../../contratos/apis/core-puntos/v0.1.0/openapi.yaml), tag nuevo `levels`: `getParticipantLevel`, `listLevelChanges` |
| Plantilla de PR del contrato | [`PULL_REQUEST_TEMPLATE.md`](../../contratos/.github/PULL_REQUEST_TEMPLATE.md) |
| ADR que toca | [ADR-018](../../contratos/adrs/ADR-018.md) (catálogo = tier, choca: C-E03); ADR-001 (tenant por `X-UIRequest`) |
| Guías | [`API-STYLE-GUIDE.md`](../../contratos/API-STYLE-GUIDE.md) (prefijos, errores, paginación); [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html), «Alcance › El modelo del negocio», «Reglas del negocio › Puntos y niveles» y «› Canje», «Plataforma en AWS › Tarea programada» |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-12-nivel-participante.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-12-nivel-participante.md` |
| Historia en Jira | `PLAT-12` (provisional, P-E10) |
| Pull request | pendiente |
