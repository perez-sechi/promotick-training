# Política de uso de la IA generativa en proyectos de desarrollo

> **Borrador v0 para revisión del equipo. Aún no está aprobada.**
> Las normas salen de la capa de empresa ([`../../../claude-promotick/base/CLAUDE.md`](../../../claude-promotick/base/CLAUDE.md)), del
> [`CLAUDE.md`](../../CLAUDE.md) del proyecto piloto y de la tabla de reglas v0 de la formación. Lo que esas
> fuentes no resuelven aparece en [§9 Pendiente de validar](#9-pendiente-de-validar).

| | |
|---|---|
| Estado | Borrador v0 · pendiente de revisión |
| Fecha | 2026-11-10 |
| Ámbito inicial | Proyecto piloto «Niveles de fidelización» (épica PIL-1) |
| Herramienta | Claude (Claude Code y claude.ai) con las licencias Team de Promotick |
| Cómo se cambia | Por pull request con revisión ([§8](#8-cómo-se-cambia-esta-política)) |

## 1. Para qué sirve

Esta política fija cómo usamos la IA generativa al desarrollar software en Promotick: qué podemos hacer con
ella, qué no, qué mecanismo hace cumplir cada regla y quién responde de ese mecanismo.

Parte de una idea: **la IA acompaña y acelera, pero no certifica**. Una persona revisa y aprueba cada cambio.

## 2. Alcance

- **Personas:** desarrollo, QA y jefes de proyecto que trabajan con Claude sobre código de Promotick.
- **Herramienta:** Claude con las licencias Team de Promotick. Ninguna otra cuenta ni asistente.
- **Proyectos:** en esta versión, sólo el repositorio `proyecto-piloto`. Extenderla a otros proyectos está
  pendiente de decidir.
- **Qué cubre:** el código, las pruebas, la documentación y la configuración del agente
  (`CLAUDE.md`, `.claude/`, `.mcp.json`).

## 3. Principios

1. **Todo bajo licencias Team.** El código de Promotick sólo se trabaja con cuentas de la organización.
2. **Sin datos reales ni credenciales de producción.** Nunca datos de clientes finales; sólo datos sintéticos.
3. **El piloto es un desarrollo nuevo.** No se mezcla con código ni datos de clientes.
4. **La IA no certifica.** Nada se integra sin revisión humana; el agente no aprueba ni despliega.
5. **Lo aprendido, al arnés.** Cada corrección que se repite se convierte en regla, skill o hook, para que
   no dependa de la memoria de nadie.

## 4. Reglas v0

Cada regla tiene un mecanismo que la hace cumplir y un responsable. La última columna dice qué hay hoy en el
repositorio.

| Principio | Regla v0 para el piloto | Mecanismo que la hace cumplir | Responsable | Estado en el repositorio |
|---|---|---|---|---|
| 1 · Todo bajo licencias Team | Sólo cuentas Team de la organización; nada de cuentas personales con código de Promotick | Inicio de sesión Team · ajustes gestionados desde la consola de claude.ai | Infraestructura | Fuera del repositorio: lo confirma Infraestructura |
| 2 · Sin datos reales ni credenciales de PROD | Datos sintéticos; `.env`, `secrets/` y `deploy/prod/` fuera del agente | Reglas `deny` + hook `proteger.sh` (PreToolUse) | Desarrollo | ✓ [`.claude/settings.json`](../../.claude/settings.json) y [`.claude/hooks/proteger.sh`](../../.claude/hooks/proteger.sh) |
| 2 · Sin datos reales ni credenciales de PROD | Servidores MCP sólo contra entornos de pruebas | `.mcp.json` versionado y revisado en pull request | Desarrollo | No hay `.mcp.json`: el proyecto no declara servidores MCP |
| 3 · El piloto es desarrollo nuevo | Sólo el repositorio `proyecto-piloto`; ni código ni datos de clientes | `CLAUDE.md` del piloto + revisión del pull request | Jefes de proyecto | ✓ [`CLAUDE.md`](../../CLAUDE.md) |
| La IA no certifica | Nada se integra sin revisión humana; el agente no aprueba ni despliega | `ask` en `git push` · aprobación del PR · Jenkins (S04) | QA + Desarrollo | ✓ `ask` en `.claude/settings.json`. Jenkins ejecuta las pruebas de los Cores y el lint ([`Jenkinsfile`](../../Jenkinsfile)), pero no bloquea el merge; se aborda en la sesión 04 |
| Lo aprendido, al arnés | Cada corrección repetida se convierte en regla, skill o hook | Pull request a `claude-equipo` con revisión | Todos | En Promotick el repositorio de empresa es `claude-promotick` |

## 5. Cómo se aplican en el día a día

### 5.1 Cuentas y licencias

- Usa sólo tu cuenta Team de Promotick. No abras código de Promotick con una cuenta personal ni con otro
  asistente de IA.
- Infraestructura gestiona los ajustes desde la consola de claude.ai. Esos ajustes prevalecen sobre los del
  proyecto y los personales: no intentes saltártelos.

### 5.2 Datos y credenciales

- **Sólo datos sintéticos.** En el piloto son los participantes de `qa/casos/datos-sinteticos.md`, que carga
  `import.sql`. Un caso nuevo añade allí su participante; nunca datos reales ni la fecha del sistema
  ([`.claude/rules/pruebas.md`](../../.claude/rules/pruebas.md)).
- No pegues datos reales de participantes o clientes finales en prompts (capturas incluidas), tests ni
  ficheros del repositorio. Tampoco credenciales de producción.
- **Rutas protegidas:** el agente no lee ni toca `.env` y `.env.*` (en cualquier carpeta), `secrets/**` ni
  `deploy/prod/**`. Las reglas `deny` de `.claude/settings.json` lo impiden y el hook `proteger.sh` lo refuerza
  en cada `Bash`, `Read`, `Edit` y `Write`.
- Si el hook bloquea algo que de verdad hace falta, lo hace una persona del equipo. No se busca otra vía.
- El hook es una red de seguridad, no un sandbox: no ve rutas construidas con variables o comodines. La
  responsabilidad sigue siendo de quien trabaja con el agente.
- **Servidores MCP:** sólo contra entornos de pruebas. Cada servidor se declara en un `.mcp.json` versionado y
  entra por pull request. Nada de conectar el agente a sistemas de producción.

### 5.3 Alcance del piloto

- Sólo el repositorio `proyecto-piloto`; ni código ni datos de clientes.
- **Fuente de verdad:** la especificación de `docs/specs` (con sus interpretaciones «a validar con negocio») y
  los criterios CA-xx de `qa/casos/PIL-*.md`. Si algo no está ahí, se pregunta: el agente no lo inventa.
- **Arquitectura:** en funcionalidades nuevas se sigue la arquitectura que ya tiene el proyecto antes de
  proponer otra. Según el diagnóstico, es una corrección que se repite
  ([`diagnostico.md`](diagnostico.md)). Aún no hay arquitectura de microservicios en Spring Boot, ni i18n ni
  micro frontends en Angular.
- **Zonas que el agente no toca sin que se lo pidan:**
  - `Jenkinsfile` y `ci/`: un push a `main` despliega en DEV002, que se comparte con BonoPay
    ([`README.md`](../../README.md)).
  - `base/`: sólo cambia por pull request.
  - Los ficheros generados: `target/`, `dist/`, `node_modules/`, `playwright-report/`, `test-results/`,
    `.idea/`.

### 5.4 Revisión humana: la IA no certifica

- El agente propone; una persona revisa y aprueba. El agente no aprueba pull requests ni despliega.
- `git push` siempre pide confirmación a la persona (`ask` en `.claude/settings.json`).
- **Definición de «hecho»** (acordada en el diagnóstico): la tarea cumple todos los requisitos de la definición
  de hecho del alcance, y los tests unitarios y los e2e están en verde:

  | Carpeta | Comando |
  |---|---|
  | `backend/` | `./mvnw test` |
  | `frontend/` | `npm test -- --watch=false` |
  | `e2e/` | `npm test` |

- Si el agente no sabe si ha terminado, pregunta. La skill `promotick-base:hecho` ayuda a comprobarlo, pero no
  sustituye la revisión.
- Jenkins ejecuta las pruebas después del push a `main`: se lanzan también en local antes de pedir revisión.
- Cada test cuelga de una historia y un criterio (PIL-xx, CA-xx), e incluye los negativos y los valores límite
  ([`.claude/rules/pruebas.md`](../../.claude/rules/pruebas.md)).

### 5.5 Lo aprendido, al arnés

Cuando corriges al agente por lo mismo más de una vez, esa corrección pasa a formar parte del arnés, en la capa
que le corresponde:

| Si la corrección afecta a… | Va a… |
|---|---|
| Toda la empresa | `../../../claude-promotick/base/CLAUDE.md` del repositorio de empresa (`claude-promotick`) |
| El proyecto | `CLAUDE.md` del proyecto |
| Una carpeta o un tipo de fichero (p. ej. las pruebas) | `.claude/rules/*.md`, con sus `paths` |
| Un procedimiento que se repite | Una skill del plugin `promotick-base` |
| Algo que debe cumplirse siempre, sin depender del modelo | Un permiso o un hook en `.claude/settings.json` |

- Todo cambio en el arnés compartido entra por pull request con revisión.
- Las preferencias personales se quedan en la configuración personal: no van al arnés compartido.

## 6. Roles y responsabilidades

| Rol | Responde de |
|---|---|
| Infraestructura | Las cuentas Team, el inicio de sesión y los ajustes gestionados en la consola de claude.ai |
| Desarrollo | Las reglas `deny`, el hook `proteger.sh` y el `.mcp.json`; revisar lo que propone el agente y dejar las pruebas en verde |
| QA | Aprobar, junto con desarrollo, que el cambio está bien probado: criterios cubiertos, negativos y valores límite |
| Jefes de proyecto | El alcance del piloto y su `CLAUDE.md`; revisar que el pull request no sale de ese alcance |
| Todos | Llevar las correcciones repetidas al arnés y avisar cuando algo se salta esta política |

## 7. Si algo sale mal

- **El hook o un `deny` bloquea una acción:** no se busca otra vía. Si hace falta, la hace una persona del
  equipo.
- **El agente propone tocar una zona protegida o salir del alcance:** se rechaza en la revisión y, si se
  repite, se lleva al arnés ([§5.5](#55-lo-aprendido-al-arnés)).
- **Un dato real o una credencial llega a un prompt, a un fichero o a un commit:** se deja de usar y se avisa
  enseguida. A quién se avisa y cómo se rota la credencial está pendiente de definir ([§9](#9-pendiente-de-validar)).

## 8. Cómo se cambia esta política

- Este borrador vive en `docs/ia/politica-uso.md` del piloto. Se comenta y se cambia por pull request, igual
  que `base/`.
- Cuando esté aprobada, cada versión anota la fecha y el cambio en el historial.

## 9. Pendiente de validar

1. **Definición de hecho del alcance.** No está en el repositorio. ¿Quién la define y dónde se guarda?
2. **Ámbito.** ¿La política se extiende a otros proyectos? Si es así, ¿pasa al repositorio de empresa
   (`claude-promotick`)?
3. **Otros asistentes de IA.** La capa de empresa dice «trabajamos sólo con las licencias Team de Claude».
   Confirmar que eso excluye cualquier otro asistente (de IDE, de navegador…).
4. **Incidentes.** Procedimiento si un dato real o una credencial se expone: a quién se avisa, en qué plazo y
   cómo se rota.
5. **Ajustes gestionados.** Que Infraestructura confirme qué fija la consola de claude.ai (por ejemplo, si
   repite a nivel de empresa los `deny` del proyecto).
6. **`claude-equipo` frente a `claude-promotick`.** La tabla habla de `claude-equipo`; el repositorio de
   empresa de Promotick es `claude-promotick`. Unificar el nombre.
7. **Capa de empresa desalineada.** El `../../../claude-promotick/base/CLAUDE.md` del piloto añade la línea sobre microservicios, i18n y
   micro frontends, pero el `CLAUDE.md` del proyecto importa el de `claude-promotick`, que no la tiene.
   Llevarla allí por pull request o quitarla de la copia.
8. **Pruebas en Jenkins (sesión 04).** Hoy Jenkins compila y prueba los Cores y genera el portal en cada cambio
   de `main`; publica el portal en DEV002, pero no despliega los Cores. Decidir si las pruebas pasan a bloquear el merge y dónde se despliega.
9. **Confirmación antes de actuar.** En el diagnóstico se pidió que el agente consulte antes de cualquier
   acción. Hoy sólo `git push` pide confirmación. Decidir si se amplía.
10. **Zonas prohibidas.** La lista de [§5.3](#53-alcance-del-piloto) sale de los ficheros del repositorio, no de
    un acuerdo del equipo. Validarla.

## 10. Glosario

| Término | Significado |
|---|---|
| Arnés | Lo que guía y limita al agente: `CLAUDE.md`, reglas, skills, permisos y hooks |
| `CLAUDE.md` | Instrucciones que Claude Code carga al trabajar en un repositorio. Hay capas: empresa, proyecto y carpeta |
| `deny` / `ask` | Permisos de `.claude/settings.json`: `deny` prohíbe una acción; `ask` exige que una persona la confirme |
| Hook PreToolUse | Script que se ejecuta antes de cada acción del agente y puede bloquearla |
| MCP | Protocolo con el que el agente se conecta a herramientas y sistemas externos |
| DEV002 | Servidor del sandbox donde se publica el portal del piloto, compartido con BonoPay |
| S04 | Sesión 04 de la formación en IA |

## Fuentes

- Capa de empresa: [`../../../claude-promotick/base/CLAUDE.md`](../../../claude-promotick/base/CLAUDE.md).
- Proyecto: [`CLAUDE.md`](../../CLAUDE.md), [`README.md`](../../README.md) y [`docs/ia/README.md`](README.md).
- Diagnóstico de la formación: [`docs/ia/diagnostico.md`](diagnostico.md).
- Configuración del agente: [`.claude/settings.json`](../../.claude/settings.json),
  [`.claude/hooks/proteger.sh`](../../.claude/hooks/proteger.sh) y
  [`.claude/rules/pruebas.md`](../../.claude/rules/pruebas.md).
- Tabla de reglas v0 para el piloto, compartida en la formación.
