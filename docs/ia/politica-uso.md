# Política de uso de la IA generativa en proyectos de desarrollo

> **Versión 1 · propuesta para aprobar en la sesión 04.** Sustituye a la v0 del 10/11/2026. Las normas salen de la
> capa de empresa ([`../../../claude-promotick/base/CLAUDE.md`](../../../claude-promotick/base/CLAUDE.md)), del
> [`CLAUDE.md`](../../CLAUDE.md) del proyecto piloto y de lo que el equipo acordó en las sesiones 01 a 04.

| | |
|---|---|
| Estado | v1 · propuesta, pendiente de aprobación por pull request |
| Fecha | 2026-12-15 |
| Ámbito | Proyecto piloto «Plataforma Core de Puntos» (épica PLAT-1) |
| Herramienta | Claude (Claude Code y claude.ai) con las licencias Team de Promotick |
| Cómo se cambia | Por pull request con revisión ([§8](#8-cómo-se-cambia-esta-política)) |

## 1. Para qué sirve
Fija cómo usamos la IA generativa al desarrollar software en Promotick: qué podemos hacer con ella, qué no, qué
mecanismo hace cumplir cada regla y quién responde de ese mecanismo. **La IA acompaña y acelera, pero no
certifica**: una persona revisa y aprueba cada cambio.

## 2. Alcance
- **Personas:** desarrollo, QA, infraestructura y jefes de proyecto que trabajan con Claude sobre código de Promotick.
- **Herramienta:** Claude con las licencias Team de Promotick. Ninguna otra cuenta ni asistente de IA.
- **Proyectos:** el repositorio `proyecto-piloto`. Extenderla a otros es un hito a 90 días ([`hoja-de-ruta.md`](hoja-de-ruta.md)).
- **Qué cubre:** código, pruebas, documentación, el pipeline de Jenkins y la configuración del agente
  (`CLAUDE.md`, `REVIEW.md`, `.claude/`, `.mcp.json`).

## 3. Nuestros tres criterios de datos
Clientes bancos y financieras: estos tres no se negocian.
1. **Sólo licencias Team.** El código de Promotick sólo se abre con cuentas de la organización.
2. **Nada de datos reales ni credenciales de producción.** Ni en prompts, capturas, pruebas, bugs ni commits.
3. **Datos sintéticos en pruebas y en bugs.** Los de `qa/casos/datos-sinteticos.md` y los de cada caso, con su
   prefijo (`p2n`, `p7n`…) y el reloj fijo; un bug de Jira lleva los datos sintéticos que lo reproducen.

## 4. Reglas v1

| Regla | Mecanismo que la hace cumplir | Responsable | Estado |
|---|---|---|---|
| Sólo cuentas Team; ningún otro asistente | Inicio de sesión Team y ajustes gestionados en la consola de claude.ai | Infra | Fuera del repositorio |
| Sin datos reales ni credenciales | Reglas `deny` (`.env`, `secrets/`, `deploy/prod/`) + hook `proteger.sh` + apartado 4 de `REVIEW.md` | Desarrollo | ✓ `.claude/settings.json`, `.claude/hooks/proteger.sh`, `REVIEW.md` |
| Datos sintéticos en pruebas y bugs | `.claude/rules/pruebas.md` + revisor + revisión humana del PR | QA | ✓ |
| Credenciales de despliegue sólo en Jenkins; el agente no tiene ruta a ellas | `withCredentials` en el `Jenkinsfile`; el agente sólo conoce el id | Infra | ✓ `Jenkinsfile` |
| Nada se integra sin una persona | `ask` en `git push` · aprobación del PR en Bitbucket | QA + Desarrollo | ✓ `ask`; bloqueo de fusión en Bitbucket: hito a 60 días |
| Cada criterio, su prueba | Revisor de sólo lectura con `REVIEW.md` + `/hecho` antes del PR | QA | ✓ `.claude/agents/revisor.md` (lab 10) |
| Sin pruebas en verde no hay commit ni despliegue | Hook `pre-commit` · puertas de Jenkins (lint, `./mvnw verify` con ArchUnit) · DEPLOY sólo desde `main` | Desarrollo + Infra | ✓ `.githooks/pre-commit`, `Jenkinsfile` (lab 11) |
| La arquitectura no se relaja | `ArquitecturaTest` (18 reglas) en cada build | Desarrollo | ✓ |
| Cada defecto escapado, una prueba de regresión antes de corregirlo | `@Tag("regresion")` + escenario `@regresion` en `qa/casos/` + revisión del PR | QA | ✓ (lab 12) |
| PROD sólo con aprobación humana | Etapa `input` con `submitter` en el `Jenkinsfile` | Infra | Diseñada, comentada: hito a 90 días |
| Modos `default` o `plan`; nunca `bypassPermissions` | Ajustes gestionados (Team) | Infra | Fuera del repositorio |
| Lo aprendido, al arnés | Pull request a `claude-promotick` o al proyecto, según la capa ([§5.5](#55-lo-aprendido-al-arnés)) | Todos | ✓ |

## 5. Cómo se aplican en el día a día

### 5.1 Cuentas y licencias
Sólo tu cuenta Team. Infraestructura gestiona los ajustes desde la consola de claude.ai; prevalecen sobre los del
proyecto y los personales.

### 5.2 Datos y credenciales
- Sólo datos sintéticos ([§3](#3-nuestros-tres-criterios-de-datos)). «Ahora» es el reloj fijo de los casos, nunca
  la hora del sistema.
- El agente no lee ni toca `.env`, `secrets/**` ni `deploy/prod/**`. Si el hook bloquea algo que hace falta, lo
  hace una persona; no se busca otra vía. El hook es una red, no un sandbox.
- Servidores MCP sólo contra entornos de pruebas, declarados en un `.mcp.json` que entra por PR. Leer Jira con el
  MCP de Atlassian está permitido; los bugs sólo llevan datos sintéticos.
- Un log que se pega al agente se revisa antes: sin tokens, claves ni datos reales.

### 5.3 Alcance del piloto
- Fuentes, por orden: ADR y contratos de `apis/`; alcance y spec de la historia; los CA-xx de `qa/casos/`. Si algo
  no está ahí, se pregunta.
- Zonas que el agente no toca sin que se lo pidan: `Jenkinsfile` y `ci/`, `base/`, `apis/` y `adrs/` (sólo por
  «Cambiar un contrato»), `.github/`, `docs/referencia/` y los generados. El `Jenkinsfile` cambia por PR que
  revisa Infra.

### 5.4 Revisión y pase: la IA no certifica
1. **Autor, antes del PR:** `./mvnw test` en verde, `/code-review`, `/security-review` y el revisor con
   `REVIEW.md`. Corrige o justifica cada hallazgo.
2. **PR en Bitbucket:** enlazado a la historia de Jira, con el estado del build de Jenkins.
3. **Revisor humano:** repite la revisión en local y juzga intención y riesgo.
4. **Aprobación:** la da una persona. El agente no aprueba, no fusiona y no despliega.
5. **Jenkins:** las puertas corren antes de desplegar; DEPLOY sólo desde `main`; ROLLBACK y STATUS nunca quedan
   bloqueados.

**Definición de «hecho»** mientras P-E09 y P-E13 no tengan respuesta: en un Core, `./mvnw test` en verde con sus
contract tests y cada CA-xx con su prueba; en un contrato, lint y portal en verde y el checklist del PR completo.

### 5.5 Lo aprendido, al arnés
Cada corrección que se repite sube un peldaño: comentario en el PR → `REVIEW.md` → línea en `CLAUDE.md` o
`.claude/rules/` → skill o subagente → prueba, hook o regla `deny`. Todo cambio en el arnés compartido entra por
PR; las preferencias personales se quedan en la configuración personal.

## 6. Roles y responsabilidades
| Rol | Responde de |
|---|---|
| Infra | Cuentas Team y ajustes gestionados; Jenkins, sus credenciales y la puerta de PROD; panel de consumo |
| Desarrollo | `deny`, hooks, `.mcp.json`, ArchUnit; pruebas en verde; `CLAUDE.md` del proyecto (una persona por célula, rotando) |
| QA | `REVIEW.md` y el revisor; matriz CA → prueba; suite de regresión; aprobar con desarrollo que el cambio está probado |
| Jefes de proyecto | Alcance, métricas y hoja de ruta; esta política; respuestas a las preguntas de la épica |
| Todos | Llevar lo aprendido al arnés y avisar cuando algo se salta esta política |

## 7. Si algo sale mal
- **Un `deny` o un hook bloquea:** no se busca otra vía; si hace falta, lo hace una persona.
- **El agente propone tocar una zona protegida o salir del alcance:** se rechaza en la revisión; si se repite, al arnés.
- **Un dato real o una credencial llega a un prompt, un fichero o un commit (propuesta):** se deja de usar, se
  avisa en menos de 1 hora a Infra y al jefe de proyecto, Infra rota la credencial el mismo día y se registra en
  Jira con datos sintéticos. Un commit con un secreto se trata como filtrado aunque se borre después.
- **Un build rojo en `main`:** se diagnostica con el log (revisado, sin secretos) y se corrige el código; nunca se
  desactiva una prueba ni se relaja una regla para pasar.

## 8. Cómo se cambia esta política
Vive en `docs/ia/politica-uso.md` y cambia por pull request, como `base/`. Cada versión anota fecha y cambio.

## 9. Estado de lo pendiente en la v0
| # | Pendiente en la v0 | Estado en la v1 |
|---|---|---|
| 1 | Definición de hecho del alcance | Abierta: P-E09 (Jefes de proyecto, hito a 30 días). Mientras tanto, la de [§5.4](#54-revisión-y-pase-la-ia-no-certifica) |
| 2 | Extender la política a otros proyectos | Hito a 90 días |
| 3 | Otros asistentes de IA | Resuelta: ninguno ([§3](#3-nuestros-tres-criterios-de-datos)) |
| 4 | Incidentes con datos o credenciales | Propuesta en [§7](#7-si-algo-sale-mal); se aprueba con esta versión |
| 5 | Qué fijan los ajustes gestionados | Abierta: lo confirma Infra (hito a 30 días) |
| 6 | `claude-equipo` frente a `claude-promotick` | Resuelta: `claude-promotick` |
| 7 | Capa de empresa desalineada | Resuelta: el proyecto importa la de `claude-promotick` |
| 8 | Pruebas en Jenkins | Resuelta: puertas antes de desplegar y DEPLOY sólo desde `main` (lab 11); bloqueo de fusión en Bitbucket, hito a 60 días |
| 9 | Confirmar antes de actuar | Se mantiene `ask` en `git push`; modos `default` o `plan`, nunca `bypassPermissions` |
| 10 | Zonas prohibidas | Validadas en la sesión 04 ([§5.3](#53-alcance-del-piloto)) |

## 10. Glosario
| Término | Significado |
|---|---|
| Arnés | Lo que guía y limita al agente: `CLAUDE.md`, `REVIEW.md`, reglas, skills, subagentes, permisos, hooks y puertas |
| Revisor | Subagente de sólo lectura (`.claude/agents/revisor.md`) que aplica `REVIEW.md`; sugiere, no aprueba |
| Puerta | Etapa de Jenkins que detiene el pase si una prueba falla |
| `@regresion` | Etiqueta de la prueba que reproduce un defecto escapado; corre en cada build |
| `deny` / `ask` | Permisos de `.claude/settings.json`: `deny` prohíbe; `ask` exige que una persona confirme |
| DEV002 | Servidor del sandbox donde se publica el portal del piloto, compartido con BonoPay |
