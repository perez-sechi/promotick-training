# PIL-12 · Consultar nivel

Épica: PIL-1 «Niveles de fidelización». API: `GET /participantes/{id}/nivel`.

> Como participante quiero consultar mi nivel, los puntos que me faltan para el
> siguiente y mis beneficios.

Fecha de referencia de los datos sintéticos: **2026-10-15** (ventana: del
2025-10-15 al 2026-10-15, ambos inclusive).

| CA | Criterio | Participante | Esperado | Tests |
|----|----------|--------------|----------|-------|
| CA-01 | Un participante activo obtiene nivel, puntos, puntos que le faltan para el siguiente nivel y beneficios | 2 | Plata · 1.000 · faltan 4.000 para Oro | `ParticipanteControllerTest#participanteActivo`, `NivelTest#puntosParaSiguiente` |
| CA-02 | Fronteras entre niveles: 999 → Bronce, 1.000 → Plata, 4.999 → Plata, 5.000 → Oro | 1, 2, 3, 4, 8 | Ver `datos-sinteticos.md` | `NivelTest#nivelPorTramo`, `ParticipanteControllerTest#fronteras`, e2e `@PIL-12 @CA-02` |
| CA-03 | Sólo cuentan los puntos de los últimos 12 meses: los de hace 12 meses justos sí, los de hace 12 meses y un día no | 5 | 900 · Bronce | `VentanaComputoTest`, `ParticipanteControllerTest#ventanaDoceMeses`, e2e `@PIL-12 @CA-03` |
| CA-04 | Los puntos caducados no cuentan; el mismo día de su fecha de caducidad todavía cuentan | 6 | 1.000 · Plata | `VentanaComputoTest#caducidad`, `ParticipanteControllerTest#caducados`, e2e `@PIL-12 @CA-04` |
| CA-05 | Un participante dado de baja no tiene nivel: 404 | 7 | 404 `PARTICIPANTE_SIN_NIVEL` | `ParticipanteControllerTest#dadoDeBaja`, e2e `@PIL-12 @CA-05` |
| CA-06 | Un participante inexistente responde igual que uno dado de baja (no se revela si el id existe) | 999 | 404 `PARTICIPANTE_SIN_NIVEL` | `ParticipanteControllerTest#inexistente` |
| CA-07 | En Oro no hay siguiente nivel: `siguienteNivel` y `puntosParaSiguiente` son `null` | 4 | Oro · 5.000 | `NivelTest#oroSinSiguiente`, `ParticipanteControllerTest#oro` |

## Escenarios

```gherkin
@PIL-12 @CA-02
Escenario: frontera Bronce → Plata
  Dado el participante 1 con 999 puntos vigentes en los últimos 12 meses
  Cuando consulto GET /participantes/1/nivel
  Entonces el nivel es "BRONCE" y le falta 1 punto para "PLATA"

@PIL-12 @CA-03
Escenario: puntos de hace 12 meses y un día
  Dado que hoy es 2026-10-15
  Y el participante 5 tiene 400 puntos del 2025-10-15, 500 del 2026-05-01 y 300 del 2025-10-14
  Cuando consulto su nivel
  Entonces sus puntos son 900 y su nivel es "BRONCE"

@PIL-12 @CA-04
Escenario: puntos caducados
  Dado que hoy es 2026-10-15
  Y el participante 6 tiene 800 puntos sin caducidad, 400 que caducaron el 2026-10-14 y 200 que caducan el 2026-10-15
  Cuando consulto su nivel
  Entonces sus puntos son 1000 y su nivel es "PLATA"

@PIL-12 @CA-05
Escenario: participante dado de baja
  Dado el participante 7 dado de baja con 6.000 puntos
  Cuando consulto su nivel
  Entonces la respuesta es 404 con código "PARTICIPANTE_SIN_NIVEL"
```
