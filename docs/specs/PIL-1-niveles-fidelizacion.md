# PIL-1 · Niveles de fidelización

Caso ilustrativo del piloto: un participante del programa de fidelización de
Promotick consulta su nivel, los puntos que le faltan para el siguiente y sus
beneficios. Historias: PIL-12 (consultar nivel), PIL-13 (catálogo de niveles y
beneficios), PIL-14 (pantalla «Mi nivel»). Criterios de aceptación en
`../../qa/casos`.

## Reglas de negocio

| Nivel | Puntos |
|-------|--------|
| Bronce | 0 – 999 |
| Plata | 1.000 – 4.999 |
| Oro | ≥ 5.000 |

- Cuentan los puntos de los **últimos 12 meses**.
- Los puntos **caducados no cuentan**.
- Un participante **dado de baja no tiene nivel** (404).

## Interpretaciones del piloto (a validar con negocio)

Las reglas dejan abiertos estos puntos; el código los resuelve así:

1. **Ventana de 12 meses:** de `hoy - 12 meses` a `hoy`, ambos inclusive. Lo
   acreditado hace 12 meses justos cuenta; lo de hace 12 meses y un día, no. El
   29/02 menos 12 meses es el 28/02.
2. **Caducidad:** `fecha_caducidad` es el último día en que los puntos cuentan.
   Al día siguiente ya no.
3. **Fecha futura:** una acreditación con fecha posterior a hoy no cuenta.
4. **Zona horaria:** «hoy» se calcula en `America/Lima`.
5. **Inexistente = baja:** un id que no existe devuelve el mismo 404 que un
   participante dado de baja, para no revelar qué ids existen.
6. **Sólo acreditaciones:** el nivel suma los puntos acreditados que cuentan; los
   canjes no lo reducen (el modelo no tiene canjes).

Están centralizadas en `backend/.../dominio/VentanaComputo.java` y `Nivel.java`.

## API REST

### `GET /participantes/{id}/nivel`

`200`:

```json
{
  "participanteId": 3,
  "nombre": "Carla Sintética",
  "puntos": 4999,
  "fechaCalculo": "2026-10-15",
  "nivel": { "codigo": "PLATA", "nombre": "Plata", "puntosMinimos": 1000, "puntosMaximos": 4999, "beneficios": ["…"] },
  "siguienteNivel": { "codigo": "ORO", "nombre": "Oro", "puntosMinimos": 5000, "puntosMaximos": null, "beneficios": ["…"] },
  "puntosParaSiguiente": 1
}
```

En Oro, `siguienteNivel` y `puntosParaSiguiente` son `null`.

`404` (dado de baja o inexistente):

```json
{ "codigo": "PARTICIPANTE_SIN_NIVEL", "mensaje": "El participante no tiene nivel en el programa" }
```

### `GET /niveles`

`200`: lista de niveles de menor a mayor, con la misma forma que `nivel` arriba.

La especificación OpenAPI generada está en `/v3/api-docs` y Swagger UI en
`/swagger-ui.html` con el backend arrancado.

## Fuera de alcance

Autenticación (el participante se identifica por su número), base de datos
persistente, canjes y despliegue.
