# Proyecto piloto · Plataforma Core de Puntos (Promotick)
@../claude-promotick/base/CLAUDE.md

## Qué es
- Piloto de la formación en IA. Caso: épica PLAT-1, construir los Cores de la Plataforma de Puntos que definen las
  ADR y los contratos de `contratos/` (Programa, Participantes, Puntos, Catálogo y el Gateway) para que una
  aplicación cliente se monte sobre ellos. El cliente de referencia es Bim Beneficios
  (`docs/referencia/bim-beneficios-arquitectura-v2.html`).
- Mapa de la épica: `docs/alcance/PLAT-1-epica.md`; un alcance por historia en `docs/alcance/PLAT-*.md`. Claves
  PLAT-xx provisionales. Historias de arranque, una por célula y cada una en un Core: PLAT-2 (core-programa),
  PLAT-7 (core-puntos) y PLAT-15 (core-catalogo), con spec y plan en `docs/specs/<modulo>/` y casos y `.feature` en
  `qa/casos/`.
- Fuentes, por orden: las ADR y los contratos; el alcance y la spec de la historia (con sus decisiones «a
  aprobar»); los CA-xx de `qa/casos/PLAT-*.md`. Lo que Bim haga distinto es un conflicto de la épica (§5), no una
  regla. Si algo no está ahí, pregunta: no lo inventes.
- Los Cores se construyen contract-first en Spring Boot 4.1 · Java 25, con la arquitectura del piloto
  (`cores/CLAUDE.md`). En funcionalidades nuevas, sigue esa arquitectura antes de proponer otra.
- Sólo se despliega la web estática de `src/index.html` (`README.md`); los Cores no (fuera de alcance).
- La app de niveles (épica PIL-1: `backend/`, `frontend/`, `e2e/`) se retiró el 17/11/2026; sigue en el historial
  de git (commit `d79c2cf`) y en las ramas `lab3/*`…`lab5/*`.

## Estructura
- `contratos/`: contratos OpenAPI, guía de estilo, ADR y portal. Reglas en `contratos/CLAUDE.md`.
- `cores/`: un proyecto Maven por Core; todavía vacía. Reglas en `cores/CLAUDE.md`.
- `docs/alcance/`: épica y alcances (plantilla `_plantilla.md`; revísalos con `/alcance`). `docs/specs/<modulo>/`:
  spec y plan. `docs/referencia/`: la aplicación de referencia. `docs/ia/`: diagnóstico y política de uso.
- `qa/casos/`: criterios CA-xx, escenarios Gherkin (`/casos`) y datos sintéticos.
- `src/`, `build.py`, `ci/`, `Jenkinsfile`: web estática y su despliegue al sandbox.
- `base/`: capa de empresa. `.claude/`: permisos, hook, reglas por ruta (`.claude/rules/`) y skills (`/alcance`,
  `/casos`, `/hecho`).

## Comandos de prueba (una sola pasada)
| Carpeta | Comando | Dónde se ve |
|---|---|---|
| `contratos/` | `npx --yes @redocly/cli@latest lint` (necesita red) | `contratos/README.md:25` |
| `contratos/` | `bash build-portal.sh` (lint + portal; necesita red) | `contratos/README.md:26` |
| `cores/<api>/` | `./mvnw test` (todavía no hay ningún Core) | `docs/ia/diagnostico.md:50`, `cores/CLAUDE.md` |
| raíz | no hay tests; `python3 build.py` sólo compila la web y pide `GIT_COMMIT` y `BUILD_NUMBER`. Jenkins no ejecuta ninguno de los de arriba | `Jenkinsfile:23`, `build.py:8-9` |

## «Hecho» (acordado en `docs/ia/diagnostico.md`)
Una tarea está hecha cuando cumple todos los requisitos de la definición de hecho del alcance y los tests
unitarios (`mvnw test`, `npm test`) y los e2e están en verde. Si no sabes si has terminado, pregunta.
- La definición de hecho del alcance no está en el repositorio: pídela (P-E09 de la épica).
- Esta rama no tiene frontend ni e2e. Hasta que se responda P-E13, aplícala así y dilo: en un Core, `./mvnw test`
  en verde con sus contract tests y cada CA-xx con su prueba; en un contrato, lint y portal en verde y el checklist
  de `contratos/.github/PULL_REQUEST_TEMPLATE.md` completo.

## Zonas prohibidas (no las toques sin que te lo pidan)
El repositorio no tiene una lista acordada: estas salen de los ficheros citados.
- `Jenkinsfile`, `ci/`, `build.py`, `src/`: un push a `main` despliega en DEV002, compartido con BonoPay (`README.md`).
- `base/`: sólo cambia por pull request (`base/CLAUDE.md`).
- `contratos/`: sólo por el flujo de cambio de `contratos/CLAUDE.md`; sus ficheros generados, nunca.
- `docs/referencia/`: el documento del cliente de referencia tal como llegó; no se edita.
- Generados (`.gitignore`): `target/`, `dist/`, `node_modules/`, `playwright-report/`, `test-results/`, `.idea/`.
