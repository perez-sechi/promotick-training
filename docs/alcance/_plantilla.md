<!--
PLANTILLA DE ALCANCE · una historia de usuario por fichero

Cómo usarla:
1. Copia este fichero a `docs/alcance/<CLAVE>-<titulo-corto>.md` (p. ej. `PLAT-9-saldo.md`).
2. Rellena los nueve campos y borra los textos entre <>. Ejemplos completos: las tres historias de arranque,
   `PLAT-2-programa-por-dominio.md`, `PLAT-7-acreditar-puntos.md` y `PLAT-15-stock-frecuencia.md`.
3. Si un campo no aplica, escribe «No aplica» y por qué; no lo borres.
4. Nunca datos reales de clientes ni credenciales: sólo datos sintéticos (`qa/casos/datos-sinteticos.md`).
5. Cada regla sale de una ADR, un contrato (`contratos/`), la épica o la aplicación de referencia, y lo dice.
   Si no sale de ningún sitio, es un supuesto o una pregunta.
6. Antes de pasarla a desarrollo, revísala con la skill `/alcance`.

Los comentarios <!- - … - -> como este no se ven al renderizar: puedes dejarlos.
-->

# <CLAVE> · <Título de la historia>

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| <CLAVE> | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador · En revisión · Lista | Jefe de proyecto |

> Como **<actor de la épica: aplicación cliente, integrador, operador, Gateway, scheduler…>** quiero
> **<capacidad del Core>** para **<valor>**.

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

<!-- Qué consigue quien consume el Core y la aplicación cliente, y por qué ahora. Una o dos frases, sin detalle
     técnico. -->

- **Qué consigue <actor>:** <…>
- **Qué consigue la aplicación cliente:** <…, con la sección de la aplicación de referencia que lo pide>
- **Por qué ahora:** <dependencias de la épica que ya están o que esta historia desbloquea>

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

<!-- Lo que esta historia NO hace, para que nadie lo invente. Si algo va en otra historia o en una ADR, di cuál. -->

- <…> (va en <PLAT-xx> / <ADR-0xx>)

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

<!-- Lo que damos por hecho y está pendiente de confirmar. Cada supuesto que se confirme o se caiga se mueve a
     «Reglas» o a «Preguntas abiertas». -->

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | <…> | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

<!-- Un criterio por fila: CA-xx, un dato concreto y un resultado observable (código HTTP, `type` del error,
     campos del cuerpo). Nada de «rápido», «correcto» o «bien». Los escenarios Gherkin van en qa/casos/
     (skill /casos). -->

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | <dato sintético> | <código HTTP y cuerpo o `type`> |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

<!-- Umbrales, fechas y estados. Para cada umbral, el valor justo por debajo y el justo en el límite. Las reglas
     salen del contrato, de una ADR o de la épica; si no están ahí, van a «Preguntas abiertas». -->

**Reglas** (de <contrato · operación / ADR>): <…>

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| <frontera, lado de abajo> | <…> | <…> |
| <frontera, en el límite> | <…> | <…> |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

<!-- Las historias de un Core no tienen pantalla: escribe «No aplica» y por qué, y deja la tabla de respuestas del
     Core. Si la historia tiene pantalla, los cuatro estados son obligatorios: carga, vacío, error y con datos. -->

No aplica: <motivo>. Respuestas del Core:

| Código | Cuándo | Cuerpo |
|--------|--------|--------|
| 200 | <…> | <schema del contrato> |
| 422 | <…> | Problem `type` <…> |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

<!-- Sólo datos sintéticos (nunca reales). Di de dónde salen y el «ahora» que fija las pruebas. -->

Fuente: `qa/casos/datos-sinteticos.md` y los datos propios de esta historia. «Ahora»: **2026-12-01T10:00:00-05:00**.

| Id | Dato | Para qué |
|----|------|----------|
| <…> | <…> | <CA-xx> |

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

<!-- Cada pregunta con responsable y fecha límite. Al resolverla, anota la respuesta y muévela al campo que
     corresponda (supuesto, regla o criterio). Una historia con preguntas abiertas no está «Lista». -->

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | <…> | <rol> | <AAAA-MM-DD> | — |

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

<!-- Rutas relativas desde docs/alcance/. Si un documento aún no existe, déjalo con «pendiente». -->

| Documento | Enlace |
|-----------|--------|
| Épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | `contratos/apis/<api>/v0.1.0/openapi.yaml` · `<operationId>` |
| ADR | `contratos/adrs/ADR-0xx.md` |
| Aplicación de referencia | `docs/referencia/bim-beneficios-arquitectura-v2.html` · «<sección>» |
| Especificación y plan | pendiente · `docs/specs/<modulo>/spec.md`, `plan.md` |
| Escenarios Gherkin | pendiente · `qa/casos/<CLAVE>-<titulo-corto>.feature` |
| Casos de la historia | pendiente · `qa/casos/<CLAVE>-<titulo-corto>.md` |
| Historia en Jira | `<CLAVE>` |
| Pull request | pendiente · `<enlace al PR>` |
