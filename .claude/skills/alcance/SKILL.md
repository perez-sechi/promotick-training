---
name: alcance
description: Revisa el alcance de una historia de Jira con la
   plantilla única de Promotick. Úsala al redactar, revisar o
   refinar un alcance, una historia o sus criterios de aceptación.
---
# Revisar un alcance
La plantilla única está en [plantilla.md](plantilla.md): sus
nueve campos, en orden, y qué debe contener cada uno.
Entrada: la clave de la historia (p. ej. PIL-12) o el texto pegado.
Si el servidor MCP de Atlassian está disponible, lee la historia;
si no, pide que se pegue. No inventes contenido.

1. Compara el alcance con plantilla.md: campos que faltan, vacíos
   o que no contienen lo que pide la plantilla.
2. Ambigüedades: palabras sin medida («rápido», «todos», «bien»).
3. Criterios: cada CA-xx con dato y resultado observable; propón
   los casos frontera que falten (umbrales, fechas, estados).
4. Supuestos ocultos: lo que el texto da por hecho sin decirlo.
5. Datos: qué datos sintéticos hacen falta para probarlo.

## Salida
Checklist en Markdown, por campo, con preguntas cerradas para el
jefe de proyecto. No reescribas el alcance: sólo pregunta.
