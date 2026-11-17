---
name: hecho
description: Comprueba si la tarea cumple la definición de «hecho» del CLAUDE.md del proyecto (pruebas en verde en cada carpeta y cada criterio de aceptación CA-xx con su prueba) y resume lo que falta. Úsala antes de dar una tarea por terminada o cuando no sepas si has terminado.
when_to_use: «¿está hecho?», «¿he terminado?», «comprueba la definición de hecho», antes de pedir revisión o abrir un pull request.
argument-hint: "[PLAT-xx …] (opcional: limita la comprobación de CA a esas historias)"
allowed-tools: Read Grep Glob
---

# ¿Está hecho?

Compruebas la definición de «hecho» del proyecto en el que trabajas y das un resumen de lo que falta.
**No arreglas nada**: ni código, ni pruebas, ni tablas de `qa/casos/`. Sólo lees, ejecutas las pruebas y
lo cuentas. La IA no certifica: la decisión final es de una persona.

Historias a comprobar: $ARGUMENTS (si está vacío, todas las de `qa/casos/`).

## 1. Lee la definición del proyecto

1. Abre el `CLAUDE.md` de la raíz del proyecto (el directorio de trabajo, no el de este plugin) y busca la
   sección «Hecho». Ésa es la definición que vale; no uses otra.
2. De la misma `CLAUDE.md`, toma la tabla «Comandos de prueba»: carpeta, comando y notas. Usa los comandos
   tal cual aparecen ahí, en una sola pasada (sin modo vigilancia).
3. Si la definición remite a algo que no está en el repositorio (por ejemplo, «la definición de hecho del
   alcance»), no lo supongas cumplido: anótalo como pendiente de pedir.
4. Si el proyecto no tiene `CLAUDE.md` o no tiene sección «Hecho», para y dilo.

## 2. Pruebas en verde, carpeta por carpeta

Para cada fila de la tabla de comandos con pruebas:

1. Entra en la carpeta y ejecuta su comando. Si una carpeta necesita servicios arrancados o puertos libres
   (p. ej. Docker para Testcontainers, o red para el lint de los contratos), dilo antes de ejecutar y respeta lo que diga el
   `CLAUDE.md` o la configuración de esa carpeta.
2. Anota: verde, rojo (con los tests que fallan y la primera línea útil del error) o no ejecutado (y por qué:
   falta de dependencias, permiso denegado, entorno…).
3. Un «no ejecutado» no es verde.

No repitas una carpeta en rojo para «ver si pasa»: una pasada por carpeta.

## 3. Cada CA con su prueba

Las historias y sus criterios están en `qa/casos/<CLAVE>-*.md` (hoy, `PLAT-*`); la convención de nombres de las
pruebas, en `.claude/rules/pruebas.md` (si existe). Una historia que sólo tiene alcance (sin fichero en
`qa/casos/`) no se comprueba: anótala como «sin casos». Para cada historia y cada fila `CA-xx` de su tabla:

1. La columna «Tests» no está vacía.
2. Cada test citado existe en el código:
   - JUnit `Clase#metodo`: la clase existe, tiene `@Tag("<CLAVE>")` y el método tiene
     `@DisplayName("CA-xx · …")`.
   - Angular `fichero.spec.ts`: existe un `describe('… (<CLAVE>)')` con un `it('CA-xx · …')`.
   - e2e `@<CLAVE> @CA-xx`: existe un test de Playwright con `tag: ['@<CLAVE>', '@CA-xx']`.
3. Al revés: un test etiquetado con un `CA-xx` que no está en la tabla de su historia también se anota.
4. Si en el paso 2 se ejecutó la carpeta de ese test, indica si pasó.

Busca con Grep; no des por existente un test sólo porque la tabla lo cite.

## 4. Resumen

Responde con este formato, sin relleno:

```
## ¿Hecho? Sí | No | No se sabe

### Pruebas por carpeta
| Carpeta | Comando | Resultado |
|---|---|---|
| cores/core-puntos/ | ./mvnw test | ✓ verde · ✗ rojo (n fallos) · — no ejecutado (motivo) |

### Criterios sin prueba o con prueba rota
- PLAT-xx CA-yy: qué falta (fichero:línea si lo hay)

### Pendiente de pedir
- Lo que la definición exige y no está en el repositorio.

### Lo que falta, en orden
1. …
```

- «Sí» sólo si todas las carpetas están en verde, todos los CA tienen su prueba y no queda nada pendiente
  de pedir. Si falta información para decidir, «No se sabe» y qué hay que preguntar.
- Cita cada hallazgo con `fichero:línea`.
