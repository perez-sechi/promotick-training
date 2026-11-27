# Proyecto piloto · Plataforma Core de Puntos (Promotick)
@../claude-promotick/base/CLAUDE.md
<!-- Los contratos, las ADR, el portal y su tooling vienen del repositorio promotick-platform-contracts, copiados a
     la raíz el 17/11/2026 sin su historia de git. Entre paréntesis, el fichero del que sale cada regla. -->

## Qué es
- Piloto de la formación en IA. Caso: épica PLAT-1, construir los Cores de la Plataforma de Puntos que definen las
  ADR y los contratos de `apis/` (Programa, Participantes, Puntos, Catálogo y el Gateway) para que una aplicación
  cliente se monte sobre ellos. El cliente de referencia es Bim Beneficios
  (`docs/referencia/bim-beneficios-arquitectura-v2.html`).
- Contract-first: el contrato se aprueba antes de implementar; si el código diverge, se corrige el código, nunca
  el contrato. (`README.md:7-9`)
- Mapa de la épica: `docs/alcance/PLAT-1-epica.md`; un alcance por historia en `docs/alcance/PLAT-*.md`. Claves
  PLAT-xx provisionales. Historias de arranque, una por célula y cada una en un Core: PLAT-2 (core-programa),
  PLAT-7 (core-puntos) y PLAT-15 (core-catalogo), con spec y plan en `docs/specs/<modulo>/` y casos y `.feature` en
  `qa/casos/`.
- Fuentes, por orden: las ADR y los contratos; el alcance y la spec de la historia (con sus decisiones «a
  aprobar»); los CA-xx de `qa/casos/PLAT-*.md`. Lo que Bim haga distinto es un conflicto de la épica (§5), no una
  regla. Si algo no está ahí, pregunta: no lo inventes.
- Vocabulario: los términos de negocio en `docs/glosario/README.md` y las siglas y códigos de la documentación
  (CA-xx, P-Exx, S-xx, prefijos de los ids…) en `docs/glosario/siglas.md`. Un término nuevo entra en el mismo PR.
- Los Cores se construyen en Spring Boot 4.1 · Java 25, con la arquitectura del piloto (`cores/CLAUDE.md`). En
  funcionalidades nuevas, sigue esa arquitectura antes de proponer otra. `README.md` y `docs/contract-testing.md`
  dicen Quarkus: no los corrijas, es la pregunta P-E01 de la épica.
- Jenkins compila y prueba los Cores y genera el portal; `ACTION=DEPLOY` publica el portal, sin autenticación, en el
  contenedor del piloto en DEV002 (`README.md`, «Compilación y despliegue en Jenkins»). Dónde se despliegan los
  Cores está sin decidir: no lo inventes.
- La app de niveles (épica PIL-1: `backend/`, `frontend/`, `e2e/`) se retiró el 17/11/2026; sigue en el historial
  de git (commit `d79c2cf`).

## Estructura
- `apis/{api}/v0.1.0/openapi.yaml`: los contratos de las cinco APIs, fuente de verdad. Reglas en `apis/CLAUDE.md`.
- `API-STYLE-GUIDE.md` y `redocly.yaml`: la guía de estilo y el lint que la codifica (ADR-015).
- `adrs/`: decisiones de arquitectura ADR-001…ADR-020. Reglas en `adrs/CLAUDE.md`.
- `portal/`: navegación y guías hechas a mano; las páginas de cada API se generan. Reglas en `portal/CLAUDE.md`.
- `build-portal.sh`: lint → bundle → páginas → `gen-gateway-rutas.py` (qué canal ve cada operación del Gateway).
- `cores/`: un proyecto Maven por Core (hoy sólo `core-programa`). Reglas en `cores/CLAUDE.md`.
- `docs/contract-testing.md`: cómo el código se ata al contrato (interfaces generadas y contract tests).
- `docs/alcance/`: épica y alcances (plantilla `_plantilla.md`; revísalos con `/alcance`). `docs/specs/<modulo>/`:
  spec y plan. `docs/referencia/`: la aplicación de referencia. `docs/ia/`: diagnóstico y política de uso.
- `docs/glosario/`: glosario de términos de negocio (`README.md`) y siglas y códigos de la documentación
  (`siglas.md`).
- `qa/casos/`: criterios CA-xx, escenarios Gherkin (`/casos`) y datos sintéticos.
- `Jenkinsfile`, `ci/`: compilación en Jenkins de los Cores y el portal y contenedor del piloto en DEV002.
- `.github/`: CI de GitHub Actions y plantilla de PR de los contratos. El repositorio vive en Bitbucket, donde esa CI no
  se ejecuta: la sustituye el `Jenkinsfile`.
- `base/`: capa de empresa. `.claude/`: permisos, hook, reglas por ruta (`.claude/rules/`) y skills (`/alcance`,
  `/casos`, `/hecho`).

## Comandos de prueba (una sola pasada)
| Qué | Comando | Dónde se ve |
|---|---|---|
| Lint de los cinco contratos | `npx --yes @redocly/cli@latest lint` (desde la raíz) | `README.md:32`, `.github/workflows/ci.yml:15` |
| Lint de un contrato | `npx --yes @redocly/cli@latest lint core-puntos@v0.1.0` | alias de `redocly.yaml:5-15` |
| Portal completo (incluye el lint) | `bash build-portal.sh` | `README.md:33`, `.github/workflows/ci.yml:17` |
| Un Core | `./mvnw test` desde `cores/<api>/` | `docs/ia/diagnostico.md:50`, `cores/CLAUDE.md` |
| Todos los Cores, como Jenkins | `bash ci/build-cores.sh` (`./mvnw verify` en cada uno) | `Jenkinsfile` |
- El lint y el portal descargan `@redocly/cli` de npm y `build-portal.sh` descarga Redoc si falta: necesitan red.
  Sin red, dilo; no des el lint por pasado.
- Jenkins ejecuta el portal (con el lint) y `ci/build-cores.sh` en cada cambio de `main`; antes de pedir revisión,
  córrelos igualmente en local.

## Cambiar un contrato
1. Antes, la historia y, si cambia una decisión, una ADR «Pendiente — con propuesta» (`adrs/CLAUDE.md`).
2. Edita el `openapi.yaml` siguiendo `apis/CLAUDE.md`; si cambia quién ve la operación, `gen-gateway-rutas.py`.
3. Lint y portal en verde.
4. El checklist de `.github/PULL_REQUEST_TEMPLATE.md`, completo en la descripción del PR.
5. Revisión humana de diseño y merge; después, el Core regenera sus interfaces. (`README.md:37-42`)

## «Hecho» (acordado en `docs/ia/diagnostico.md`)
Una tarea está hecha cuando cumple todos los requisitos de la definición de hecho del alcance y los tests
unitarios (`mvnw test`, `npm test`) y los e2e están en verde. Si no sabes si has terminado, pregunta.
- La definición de hecho del alcance no está en el repositorio: pídela (P-E09 de la épica).
- Esta rama no tiene frontend ni e2e. Hasta que se responda P-E13, aplícala así y dilo: en un Core, `./mvnw test`
  en verde con sus contract tests y cada CA-xx con su prueba; en un contrato, lint y portal en verde y el checklist
  de `.github/PULL_REQUEST_TEMPLATE.md` completo.

## Zonas prohibidas (no las toques sin que te lo pidan)
El repositorio no tiene una lista acordada: estas salen de los ficheros citados.
- `Jenkinsfile`, `ci/`: un push a `main` despliega en DEV002, compartido con BonoPay (`README.md`, «Compilación y
  despliegue en Jenkins»).
- `base/`: sólo cambia por pull request (`../claude-promotick/base/CLAUDE.md`).
- `apis/`, `adrs/`, `API-STYLE-GUIDE.md`, `redocly.yaml`: sólo por «Cambiar un contrato». Un contrato no se edita
  para que coincida con lo que el código ya hace (`README.md:7-9`); una ADR aceptada o resuelta no se reescribe: se
  crea otra que la reemplaza (`adrs/ADR-017.md`, `adrs/ADR-018.md`).
- Generados por `build-portal.sh` (`.gitignore`): `portal/specs/`, `portal/{api}.html`,
  `portal/guias/gateway-rutas.html`. Tampoco `portal/assets/`, que está vendoreado.
- `.github/`.
- `docs/referencia/`: el documento del cliente de referencia tal como llegó; no se edita.
- Generados (`.gitignore`): `target/`, `dist/`, `node_modules/`, `playwright-report/`, `test-results/`, `.idea/`.
