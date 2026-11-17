# Trabajo con IA en el piloto

- `../../CLAUDE.md` (raíz) da a Claude Code los comandos, la arquitectura y las
  convenciones del repositorio.
- `../../.claude/settings.json` define permisos y hooks compartidos por el equipo;
  `.claude/hooks/` contiene sus scripts.
- La trazabilidad Jira → criterio → test se mantiene a mano: cada criterio
  `CA-xx` de `../../qa/casos` nombra sus tests, y los tests llevan la historia
  (`@Tag("PLAT-7")` en JUnit, `@PLAT-7 @CA-03` en Gherkin) y el criterio en el
  nombre.
- Sólo datos sintéticos: no se pegan datos reales de participantes en prompts,
  tests ni ficheros del repositorio.
