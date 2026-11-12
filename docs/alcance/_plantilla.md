<!--
PLANTILLA DE ALCANCE · una historia de usuario por fichero

Cómo usarla:
1. Copia este fichero a `docs/alcance/<CLAVE>-<titulo-corto>.md` (p. ej. `PIL-14-pantalla-mi-nivel.md`).
2. Rellena los nueve campos. El contenido que ves es un EJEMPLO basado en PIL-14 («Mi nivel»):
   sustitúyelo entero, no lo dejes a medias.
3. Si un campo no aplica, escribe «No aplica» y por qué; no lo borres.
4. Nunca datos reales de clientes ni credenciales: sólo datos sintéticos.
5. Antes de pasarla a desarrollo, revísala con la skill `/alcance`.

Los comentarios <!- - … - -> como este no se ven al renderizar: puedes dejarlos.
-->

# PIL-14 · Pantalla «Mi nivel»

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PIL-14 | PIL-1 · Niveles de fidelización | Borrador · En revisión · Lista | Jefe de proyecto |

> Como **participante del programa de fidelización** quiero **ver en una pantalla mi nivel, los puntos que me
> faltan para el siguiente y mis beneficios** para **saber cuánto me queda para subir y qué gano con ello**.

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

<!-- Qué consigue el participante o el cliente, y por qué ahora. Una o dos frases, sin detalle técnico. -->

- **Qué consigue el participante:** ve de un vistazo su nivel (Bronce, Plata u Oro), cuántos puntos vigentes
  tiene y cuántos le faltan para el siguiente, sin llamar a atención al cliente.
- **Qué consigue el cliente:** un incentivo visible para acumular puntos antes de que caduquen.
- **Por qué ahora:** la API de nivel (PIL-12) ya está terminada; sin pantalla el participante no puede usarla.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

<!-- Lo que esta historia NO hace, para que nadie lo invente. Si algo va en otra historia, di cuál. -->

- Calcular el nivel: lo hace la API de PIL-12; la pantalla sólo lo muestra.
- Autenticación: el participante se identifica por su número.
- Historial de movimientos, canjes y aviso de puntos a punto de caducar.
- Editar niveles o beneficios (el catálogo es de sólo lectura, PIL-13).
- Despliegue de la aplicación de niveles.

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

<!-- Lo que damos por hecho y está pendiente de confirmar. Cada supuesto que se confirme o se caiga
     se mueve a «Reglas» o a «Preguntas abiertas». -->

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | La pantalla usa `GET /participantes/{id}/nivel` y `GET /niveles` sin cambios de contrato | Desarrollo | Confirmado |
| S-02 | «Hoy» lo fija el backend (`fechaCalculo`, zona `America/Lima`); el navegador no calcula fechas | Negocio | Pendiente |
| S-03 | Los puntos se muestran con separador de miles con punto: `4.999` | UX | Pendiente |
| S-04 | Un participante dado de baja y uno inexistente ven el mismo mensaje | Negocio | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

<!-- Un criterio por fila: CA-xx, un dato concreto y un resultado observable (lo que se ve o se recibe).
     Nada de «rápido», «correcto» o «bien». Los escenarios Gherkin van en qa/casos/ (skill /casos). -->

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | Participante 3 (4.999 puntos) | Ve «Plata», «4.999 puntos», la fecha de cálculo `15/10/2026`, «Te faltan 1 punto para Oro», sus beneficios y los tres niveles con Plata marcado |
| CA-02 | Participante 7 (dado de baja) | Ve «Sin nivel» y «Este participante no tiene nivel en el programa de fidelización», no un error genérico |
| CA-03 | Participante 4 (5.000 puntos) | Ve «Oro» y «Has alcanzado el nivel máximo del programa» |
| CA-04 | La API responde 5xx | Ve «No pudimos consultar tu nivel» y un botón «Reintentar» que repite la consulta |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

<!-- Umbrales, fechas y estados. Para cada umbral, el valor justo por debajo y el justo en el límite.
     Las reglas salen de docs/specs; si no están ahí, van a «Preguntas abiertas». -->

**Reglas** (de `docs/specs/PIL-1-niveles-fidelizacion.md`): Bronce 0–999 · Plata 1.000–4.999 · Oro ≥ 5.000;
cuentan los puntos de los últimos 12 meses que no han caducado; baja o inexistente → 404.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Umbral Bronce → Plata (abajo) | 999 puntos | Bronce · «Te faltan 1 punto para Plata» |
| Umbral Bronce → Plata (justo) | 1.000 puntos | Plata · «Te faltan 4.000 puntos para Oro» |
| Umbral Plata → Oro (abajo) | 4.999 puntos | Plata · «Te faltan 1 punto para Oro» |
| Umbral Plata → Oro (justo) | 5.000 puntos | Oro · nivel máximo |
| Sin movimientos | 0 puntos | Bronce · «Te faltan 1.000 puntos para Plata» |
| Ventana de 12 meses | Puntos del 2025-10-15 y del 2025-10-14 (hoy 2026-10-15) | Los del 2025-10-15 cuentan; los del 2025-10-14, no |
| Caducidad | Caducan el 2026-10-14 y el 2026-10-15 (hoy 2026-10-15) | Los del 14 no cuentan; los del 15 todavía sí |
| Baja | Participante dado de baja con 6.000 puntos | «Sin nivel» (404) |
| Inexistente | Id 999 | Igual que baja (404) |
| Singular y plural | Faltan 1 / faltan 4.000 | «1 punto» / «4.000 puntos» |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

<!-- Enlace al prototipo o captura, y qué se ve en cada estado. Los cuatro estados son obligatorios:
     carga, vacío, error y con datos. Indica el texto exacto de cada mensaje. -->

- **Ruta:** `/mi-nivel/:id` (la portada `/` pide el número de participante).
- **Prototipo:** `<enlace a Figma o captura en docs/alcance/img/PIL-14-mi-nivel.png>`

| Estado | Cuándo | Qué se ve |
|--------|--------|-----------|
| Carga | Mientras responde la API | «Consultando tu nivel…» |
| Vacío | Participante sin movimientos (0 puntos) | Bronce, «0 puntos», barra de progreso vacía y lo que falta para Plata |
| Sin nivel | 404 (baja o inexistente) | «Sin nivel» y un enlace «Consultar otro participante» |
| Error | 5xx o sin conexión | «No pudimos consultar tu nivel» y botón «Reintentar» |
| Con datos | 200 | Saludo, insignia del nivel, puntos, fecha de cálculo, barra de progreso, puntos que faltan, beneficios y catálogo de niveles con el actual marcado |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

<!-- Sólo datos sintéticos (nunca reales). Di de dónde salen y la fecha de referencia que fija «hoy». -->

Fuente: `backend/src/main/resources/import.sql` (detalle en `qa/casos/datos-sinteticos.md`).
Fecha de referencia: **2026-10-15** (`promotick.fecha-referencia`).

| Id | Participante | Puntos | Nivel | Para qué |
|----|--------------|--------|-------|----------|
| 1 | Ana Sintética | 999 | Bronce | Umbral Bronce → Plata, singular |
| 3 | Carla Sintética | 4.999 | Plata | CA-01, umbral Plata → Oro |
| 4 | Diego Sintético | 5.000 | Oro | CA-03, nivel máximo |
| 6 | Fernando Sintético | 1.000 | Plata | Caducidad |
| 7 | Gloria Sintética | — | 404 | CA-02, baja |
| 8 | Hugo Sintético | 0 | Bronce | Estado vacío |
| 999 | — | — | 404 | Inexistente |

Datos que faltan y hay que crear: ninguno. _(Si faltan, lista aquí qué participante y movimientos hacen falta.)_

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

<!-- Cada pregunta con responsable y fecha límite. Al resolverla, anota la respuesta y muévela al campo
     que corresponda (supuesto, regla o criterio). Una historia con preguntas abiertas no está «Lista». -->

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿El texto en singular es «Te faltan 1 punto» o «Te falta 1 punto»? | UX | 2026-11-17 | — |
| P-02 | ¿«Hoy» se calcula en `America/Lima` para todos los clientes del programa? | Negocio | 2026-11-17 | — |
| P-03 | ¿Hay que avisar de los puntos que caducan en los próximos 30 días? (hoy, fuera de alcance) | Jefe de proyecto | 2026-11-24 | — |

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

<!-- Rutas relativas desde docs/alcance/. Si un documento aún no existe, déjalo con «pendiente». -->

| Documento | Enlace |
|-----------|--------|
| Especificación (`spec.md`) | [`docs/specs/PIL-1-niveles-fidelizacion.md`](../specs/PIL-1-niveles-fidelizacion.md) |
| Plan técnico (`plan.md`) | pendiente · `docs/plan/PIL-14-plan.md` |
| Escenarios Gherkin (`niveles.feature`) | pendiente · `qa/casos/niveles.feature` |
| Casos de la historia | [`qa/casos/PIL-14-pantalla-mi-nivel.md`](../../qa/casos/PIL-14-pantalla-mi-nivel.md) |
| Historia en Jira | `PIL-14` |
| Pull request | pendiente · `<enlace al PR>` |
