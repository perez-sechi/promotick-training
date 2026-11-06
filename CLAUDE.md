# Proyecto piloto · Niveles de fidelización (Promotick)
@../claude-promotick/base/CLAUDE.md

## Qué es
- Piloto de la formación en IA. Caso: épica PIL-1, un participante del programa de fidelización consulta su
  nivel, los puntos que le faltan para el siguiente y sus beneficios (historias PIL-12, PIL-13, PIL-14).
- Reglas: Bronce 0–999, Plata 1.000–4.999, Oro ≥ 5.000; cuentan los puntos de los últimos 12 meses que no han
  caducado; dado de baja o inexistente → mismo 404. La fuente es `docs/docs/specs/PIL-1-niveles-fidelizacion.md`
  (con sus interpretaciones «a validar con negocio»); los criterios CA-xx, `qa/casos/PIL-*.md`. Si algo no está
  ahí, pregunta: no lo inventes.
- En funcionalidades nuevas, sigue la arquitectura que ya tiene el proyecto antes de proponer otra.
- Sólo se despliega la web estática de `src/index.html` (`README.md`); la app de niveles no (fuera de alcance).

## Estructura
- `src/`, `build.py`, `ci/`, `Jenkinsfile`: web estática y su despliegue al sandbox.
- `backend/`: API Spring Boot 4.1 · Java 25 · H2 (`backend/pom.xml`), en :8080.
- `frontend/`: Angular 22 (`frontend/package.json`), en :4200 con proxy a :8080 (`frontend/proxy.conf.json`).
- `e2e/`: Playwright; levanta backend y frontend si no están arrancados (`e2e/playwright.config.ts`).
- `qa/casos/`: historias, criterios y datos sintéticos. `docs/docs/specs/`: especificación.
- `docs/ia/`: diagnóstico de la formación. `base/`: capa de empresa. `.claude/rules/`: reglas por ruta.

## Comandos de prueba (una sola pasada)
| Carpeta | Comando | Dónde se ve |
|---|---|---|
| `backend/` | `./mvnw test` | `docs/ia/diagnostico.md:50` |
| `frontend/` | `npm test -- --watch=false` | `frontend/package.json:9`; el `--watch=false` no está en el repo (`ng test --help`: en terminal vigila por defecto) |
| `e2e/` | `npm test` | `e2e/package.json:5` |
| raíz | no hay tests; `python3 build.py` sólo compila la web y pide `GIT_COMMIT` y `BUILD_NUMBER`. Jenkins no ejecuta ninguno de los de arriba | `Jenkinsfile:23`, `build.py:8-9` |

## «Hecho» (acordado en `docs/ia/diagnostico.md`)
Una tarea está hecha cuando cumple todos los requisitos de la definición de hecho del alcance y los tests
unitarios (`mvnw test`, `npm test`) y los e2e están en verde. Si no sabes si has terminado, pregunta.
La definición de hecho del alcance no está en el repositorio: pídela.

## Zonas prohibidas (no las toques sin que te lo pidan)
El repositorio no tiene una lista acordada: estas salen de los ficheros citados.
- `Jenkinsfile`, `ci/`, `build.py`, `src/`: un push a `main` despliega en DEV002, compartido con BonoPay (`README.md`).
- `base/`: sólo cambia por pull request (`base/CLAUDE.md`).
- Generados (`.gitignore`): `target/`, `dist/`, `node_modules/`, `playwright-report/`, `test-results/`, `.idea/`.
