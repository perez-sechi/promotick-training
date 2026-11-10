---
name: casos
description: Genera o actualiza los criterios de
  aceptación Gherkin de una historia de Jira en
  qa/casos/. Úsala al escribir casos de prueba,
  escenarios o criterios Dado/Cuando/Entonces.
---
1. Lee los CA-xx de la historia (Jira o pegados).
2. Lee qa/casos/*.feature y sus etiquetas @CA-xx.
3. Sólo CA nuevos o modificados; no toques el resto.
4. CA eliminado → @revisar; nunca borres.
5. Gherkin en español, datos sintéticos, fronteras.
6. Termina con git diff --stat y la lista de dudas.
