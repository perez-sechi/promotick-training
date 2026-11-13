# Alcance PIL-12 · Consultar mi nivel de fidelización

## 1. Objetivo y valor
Que el **participante autenticado** consulte, mediante una interfaz JSON, su nivel de fidelización actual y sus puntos computables, para poder tomar decisiones sobre su plan de fidelización. El participante se identifica por su sesión; la petición no lleva ID. Un sistema sólo puede consultar actuando en nombre del participante, con su sesión.

**Por qué ahora:** pendiente de confirmar (ver Preguntas abiertas, P-02).

## 2. Fuera de alcance
- Cualquier funcionalidad de promoción: incentivos de adhesión, upsell o cross-sell asociados a un nivel.
- Puntos que faltan para el siguiente nivel.
- Beneficios del nivel y catálogo de niveles (PIL-13).
- Pantalla «Mi nivel» en el frontend (PIL-14). PIL-12 es sólo la interfaz JSON.
- Consultar el nivel de otro participante por su ID.
- Crear o gestionar el inicio de sesión, y cargar o modificar puntos.

## 3. Supuestos
- S-01. Un usuario es un consumidor habitual de los productos
- S-02. La autenticación ya existe: PIL-12 usa la sesión vigente para saber qué participante consulta.
- S-03. Los puntos vienen de un registro de movimientos que yaón y fecha de caducidad (timestamp). PIL-12 sólo los lee y lossuma.

## 4. Criterios de aceptación
Datos de la sección 7. «Ahora» es un instante fijo en las prue

- **CA-01** · Sesión de ID_1 (7.000 puntos) → 200 con `{"usuartos":7000}`.
- **CA-02** · Sesión de ID_2 (2.500 puntos) → 200 con `{"usuario":"ID_2","nivel":"PLATA","puntos":2500}`.
- **CA-03** · Sesión de ID_3 (500 puntos) → 200 con `nivel` `B
- **CA-04** · Sesión de ID_4 (0 puntos) → 200 con `nivel` `BRONCE` y `puntos` 0.
- **CA-05** · Frontera Bronce/Plata: ID_5 (999) → `BRONCE`, 9900.
- **CA-06** · Frontera Plata/Oro: ID_7 (4.999) → `PLATA`, 4999; ID_8 (5.000) → `ORO`, 5000.
- **CA-07** · Sin tope en Oro: ID_9 (12.000) → `ORO`, 12000.
- **CA-08** · Ventana de 12 meses: ID_10 (900 vigentes + 200 obtenidos hace exactamente 12 meses) → `PLATA`, 1100.
- **CA-09** · Fuera de la ventana: ID_11 (900 vigentes + 200 o) → `BRONCE`, 900.
- **CA-10** · Caducidad: ID_12 (900 vigentes + 200 que caducan en el instante de la consulta) → `BRONCE`, 900.
- **CA-11** · Participante inexistente: sesión de ID_99 → 404.
- **CA-12** · Participante dado de baja: sesión de ID_13 (con 3.000 puntos) → 404 con el mismo cuerpo que en CA-11.
- **CA-13** · Sin sesión o con sesión no válida → 401, sin dat
- **CA-14** · Fuente de puntos no disponible o error interno → 500 o 503, sin datos parciales.
- **CA-15** · Contrato: en CA-01 la respuesta tiene exactamenta), `nivel` (cadena) y `puntos` (entero ≥ 0), sin camposadicionales.

## 5. Reglas y casos frontera
**Umbrales de nivel**

| Nivel | Puntos computables |
|---|---|
| BRONCE | 0 – 999 |
| PLATA | 1.000 – 4.999 |
| ORO | ≥ 5.000 (sin tope) |

- 1.000 es Plata; 5.000 es Oro.

**Qué puntos cuentan** (precisión de milisegundo, con timestam
- Ventana: un punto obtenido en el instante T cuenta mientras ahora ≤ T + 12 meses. A los 12 meses exactos todavía cuenta; a los 12 meses y 1 ms ya no.
- Caducidad: un punto cuenta sólo si su caducidad es posterior instante de la consulta no cuenta.
- El campo `puntos` de la respuesta es ese total computable, el que decide el nivel, no el saldo histórico.

**Estados**

| Caso | Respuesta |
|---|---|
| Sin sesión o sesión no válida | 401, sin datos del participante |
| Participante dado de baja | 404, mismo cuerpo que el inexist
| Participante inexistente | 404, mismo cuerpo |
| Participante activo sin puntos computables | 200, `BRONCE`,
| Error interno o fuente de puntos caída | 500 o 503, sin datos parciales |

## 6. Pantallas y estados
No aplica prototipo ni captura: es una interfaz JSON sin panta

**Contrato de respuesta (200)**
```json
{
  "usuario": "ID_1",
  "nivel": "ORO",
  "puntos": 7000
}
```
- `usuario`: cadena, el ID del participante de la sesión.
- `nivel`: cadena, uno de `BRONCE`, `PLATA` u `ORO` (mayúsculas, sin tilde).
- `puntos`: entero ≥ 0, sin separador de miles.
- Sin campos adicionales.

**Estados**
- Vacío: participante activo sin puntos computables → 200, `BR
- Error: 401, 404 o 500/503, según la tabla de la sección 5.
- Carga: no aplica, es una respuesta JSON síncrona sin interfa

## 7. Datos de prueba
Todos sintéticos; nunca datos reales. ID_10, ID_11 e ID_12 necesitan el reloj fijado en las pruebas.

| ID | Situación | Esperado |
|---|---|---|
| ID_1 | 7.000 puntos | 200 · ORO · 7000 |
| ID_2 | 2.500 puntos | 200 · PLATA · 2500 |
| ID_3 | 500 puntos | 200 · BRONCE · 500 |
| ID_4 | 0 puntos | 200 · BRONCE · 0 |
| ID_5 | 999 puntos | 200 · BRONCE · 999 |
| ID_6 | 1.000 puntos | 200 · PLATA · 1000 |
| ID_7 | 4.999 puntos | 200 · PLATA · 4999 |
| ID_8 | 5.000 puntos | 200 · ORO · 5000 |
| ID_9 | 12.000 puntos | 200 · ORO · 12000 |
| ID_10 | 900 vigentes + 200 obtenidos hace exactamente 12 mes
| ID_11 | 900 vigentes + 200 obtenidos hace 12 meses y 1 ms | 200 · BRONCE · 900 |
| ID_12 | 900 vigentes + 200 que caducan en el instante de la  |
| ID_13 | Dado de baja, con 3.000 puntos | 404 (mismo cuerpo que ID_99) |
| ID_99 | No existe en el programa | 404 |
| (sin sesión) | — | 401 |

## 8. Preguntas abiertas
| # | Pregunta | Responsable | Fecha |
|---|---|---|---|
| P-01 | ¿Qué pasa con un usuario migrado? ¿Conserva sus puntoes cuenta la fecha de obtención original o la de la migración?| Carlos Pérez | 15/11/2026 |
| P-02 | ¿Por qué ahora? ¿Qué hace prioritaria esta historia ez | 15/11/2026 |

## 9. Enlaces
- Especificación: pendiente (ruta prevista `docs/specs/PIL-1-n
- Plan: pendiente.
- Criterios (.feature): pendiente; todavía no hay ningún `.feature` (ruta prevista `qa/casos/PIL-12-consultar-nivel.md`).                                 Pull request: pendiente. tomado dos decisiones de redacción:CA-14: mantengo «500 o 503» como lo confirmaste. Para que el ambigüedad, conviene decidir uno de los dos antes de escribirel .feature.
- Enlaces: no menciono que la especificación y los casos estánrama lab3/celula-1, porque eso es del repositorio y no delalcance. Si esos borrados no son intencionados, hay que revisarlos antes de enlazar nada.
