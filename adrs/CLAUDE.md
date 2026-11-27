# adrs · decisiones de arquitectura
<!-- Capa de carpeta. Entre paréntesis, el fichero del que sale cada regla. -->
## Formato
- Un fichero por decisión, `ADR-NNN.md`, con numeración correlativa. La siguiente libre es ADR-021; la épica PLAT-1
  reserva ADR-021 para el nivel del participante (PLAT-12) y ADR-022 para el cupón de canje (PLAT-18). (árbol de
  `adrs/`, `../docs/alcance/PLAT-1-epica.md`)
- `# ADR-NNN: <título>`; viñetas **Estado**, **Fecha** (AAAA-MM-DD) y **Referencias**; secciones «Contexto»,
  «Decisión», «Alternativas consideradas» y «Consecuencias». (`ADR-001.md` … `ADR-020.md`)
- Estados en uso: «Pendiente», «Pendiente — con propuesta», «Aceptada», «Resuelta», «Resuelta — con sub-decisiones
  pendientes», «Parcialmente resuelta», «Reemplazada por ADR-NNN». (`README.md`, `ADR-009.md`, `ADR-017.md`)
- Quién decidió queda escrito: «RESUELTO por el usuario (AAAA-MM-DD)». (`ADR-005.md`, `ADR-012.md`)
## Reglas
- La IA puede redactar una ADR en «Pendiente — con propuesta»; nunca la marca «Aceptada» ni «Resuelta»: lo decide
  una persona. (`../../claude-promotick/base/CLAUDE.md`)
- Una decisión tomada no se reescribe: se crea otra que la reemplaza, y la anterior pasa a «Reemplazada por
  ADR-NNN». (`ADR-017.md`, `ADR-018.md`)
- Si la decisión cambia contratos, cita el contrato y el tag u operación afectados. (`ADR-019.md`, `ADR-020.md`)
- Cada ADR nueva se añade al índice `README.md` y a la guía del portal `../portal/guias/adrs.html`, que se mantiene
  a mano. El índice `README.md` llega hoy sólo hasta ADR-016; la guía ya tiene las veinte. (`README.md`,
  `../portal/guias/adrs.html`)
- Las ADR citan un «documento de arquitectura» (`arquitectura-objetivo-wilson-ec.md`, «sección 14», «sección 17»)
  que no está en el repositorio: no lo inventes; si hace falta, pídelo. (`ADR-001.md`, `ADR-010.md`)
