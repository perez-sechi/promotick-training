# contratos · contratos de la Plataforma de Puntos
<!-- Capa de carpeta. Viene del repositorio promotick-platform-contracts (copiado aquí el 17/11/2026, sin su
     historia de git). Entre paréntesis, el fichero del que sale cada regla, relativo a esta carpeta. -->
## Qué es
- Contratos OpenAPI 3.0 (contract-first) de las cinco APIs de la plataforma, su guía de estilo, las ADR y el portal
  de documentación. El contrato se aprueba antes de implementar; si el código diverge, se corrige el código, nunca
  el contrato. (`README.md:6-8`)
- Lo que se construye contra ellos está en `../cores/` y lo que pide cada historia, en `../docs/alcance/PLAT-*.md`.
- `README.md` y `docs/contract-testing.md` dicen que los Cores son Quarkus; la formación los construye en Spring
  Boot 4.1 (`../cores/CLAUDE.md`). No los corrijas: es la pregunta P-E01 de `../docs/alcance/PLAT-1-epica.md`.
## Estructura
- `apis/{api}/v0.1.0/openapi.yaml`: los contratos, fuente de verdad. Reglas en `apis/CLAUDE.md`.
- `API-STYLE-GUIDE.md` y `redocly.yaml`: la guía de estilo y el lint que la codifica (ADR-015).
- `adrs/`: decisiones de arquitectura ADR-001…ADR-020. Reglas en `adrs/CLAUDE.md`.
- `portal/`: navegación y guías hechas a mano; las páginas de cada API se generan. Reglas en `portal/CLAUDE.md`.
- `build-portal.sh`: lint → bundle → páginas → `gen-gateway-rutas.py` (qué canal ve cada operación del Gateway).
- `docs/contract-testing.md`: cómo el código se ata al contrato (interfaces generadas y contract tests).
- `.github/`: CI de GitHub Actions y plantilla de PR. Este repositorio vive en Bitbucket y Jenkins no la ejecuta
  (`../Jenkinsfile`): el lint y el portal se corren a mano.
## Comandos (una sola pasada, desde esta carpeta)
| Qué | Comando | Dónde se ve |
|---|---|---|
| Lint de los cinco contratos | `npx --yes @redocly/cli@latest lint` | `README.md:25`, `.github/workflows/ci.yml:15` |
| Lint de un contrato | `npx --yes @redocly/cli@latest lint core-puntos@v0.1.0` | alias de `redocly.yaml:5-15` |
| Portal completo (incluye el lint) | `bash build-portal.sh` | `README.md:26`, `.github/workflows/ci.yml:17` |
- Los dos descargan `@redocly/cli` de npm y `build-portal.sh` descarga Redoc si falta: necesitan red. Sin red, dilo;
  no des el lint por pasado.
- Aquí no hay tests: el comportamiento se prueba en cada Core, con interfaces generadas y contract tests.
## Cambiar un contrato
1. Antes, la historia y, si cambia una decisión, una ADR «Pendiente — con propuesta» (`adrs/CLAUDE.md`).
2. Edita el `openapi.yaml` siguiendo `apis/CLAUDE.md`; si cambia quién ve la operación, `gen-gateway-rutas.py`.
3. Lint y portal en verde.
4. El checklist de `.github/PULL_REQUEST_TEMPLATE.md`, completo en la descripción del PR.
5. Revisión humana de diseño y merge; después, el Core regenera sus interfaces. (`README.md:30-35`)
## Zonas prohibidas (no las toques sin que te lo pidan)
- Generados por `build-portal.sh` (`.gitignore`): `portal/specs/`, `portal/{api}.html`,
  `portal/guias/gateway-rutas.html`. Tampoco `portal/assets/`, que está vendoreado.
- Un contrato no se edita para que coincida con lo que el código ya hace. (`README.md:6-8`)
- Una ADR aceptada o resuelta no se reescribe: se crea otra que la reemplaza. (`adrs/ADR-017.md`, `adrs/ADR-018.md`)
- `.github/`.
