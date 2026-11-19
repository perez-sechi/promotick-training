# Proyecto piloto · Plataforma Core de Puntos (Promotick)

Contratos OpenAPI (Contract-First) de la Plataforma de Puntos de Promotick,
su style guide, ADRs y el portal de documentación. Es el código del piloto de la
formación en IA: los Cores se construyen contra estos contratos.

**El contrato manda:** cada `openapi.yaml` se escribe y aprueba ANTES de implementar.
Los stubs de Quarkus se generan desde el contrato (`openapi-generator`); si el código
diverge, se corrige el código — nunca se edita el contrato retroactivamente.

## Estructura

```
apis/{api}/vX.Y.Z/openapi.yaml   Contratos versionados (fuente de verdad)
adrs/                            Decisiones de arquitectura (ADR-001..016)
docs/contract-testing.md         Patrones de referencia (contract testing)
portal/                          Portal de documentación (index + guías; el resto se genera)
API-STYLE-GUIDE.md               Reglas obligatorias de diseño de API
redocly.yaml                     Ruleset del lint (codifica el style guide)
build-portal.sh                  lint → bundle → páginas → inventario del Gateway
cores/                           Un proyecto Maven por Core
docs/alcance/, docs/specs/       Épica PLAT-1, alcances, specs y planes de las historias
qa/casos/                        Criterios de aceptación CA-xx y escenarios Gherkin
docs/referencia/                 Aplicación cliente de referencia (Bim Beneficios)
docs/ia/                         Diagnóstico y política de uso de la IA
docs/glosario/                   Glosario de términos de negocio y siglas de la documentación
src/, build.py, ci/, Jenkinsfile Web estática del sandbox y su despliegue
```

## Comandos

```bash
npx --yes @redocly/cli@latest lint   # valida los 5 contratos contra el style guide
bash build-portal.sh                 # regenera el portal completo
open portal/index.html               # navega la documentación
```

## Flujo de cambio de un contrato

1. PR editando el `openapi.yaml` (usa la plantilla de PR — checklist obligatorio).
2. CI corre `redocly lint` + build del portal.
3. Revisión humana de diseño → merge.
4. El equipo del Core regenera stubs y ajusta la implementación.

Archivos de `portal/` marcados como generados en `.gitignore` NO se editan a mano.

## Web estática y despliegue al sandbox

Aplicación web estática mínima. Editar `src/index.html`, hacer commit/push a `main` y seguir el job **Capacitacion/proyecto-piloto** de Jenkins sandbox. Jenkins consulta cambios cada dos minutos; también permite ejecución manual.

El pipeline obtiene el código con una clave Bitbucket de solo lectura, compila HTML y metadatos con Python, sube un artefacto y solicita el despliegue mediante un documento SSM fijo. Jenkins no tiene acceso al socket Docker ni permiso de ejecutar comandos arbitrarios en el servidor.

Destino: DEV002, `i-087482b8564ca7045`, Promotick UAT/Virginia. Solo se gestiona el contenedor `promotick-proyecto-piloto`, con CPU máxima 0.25, memoria 128 MiB, filesystem de solo lectura y red Docker propia sin salida. Los contenedores y puertos 9081/9082 de BonoPay se preservan y verifican antes/después de cada operación.

La aplicación está publicada en **[https://piloto-sandbox.promotick.dev/](https://piloto-sandbox.promotick.dev/)** y se puede ver desde el navegador sin túnel SSM. El dominio conserva HTTPS y los cambios de main se despliegan desde Jenkins.

El acceso local `127.0.0.1:9083` se conserva para comprobaciones. Un puerto privado adicional conecta el ALB al mismo contenedor mediante un proxy independiente; no se abren los puertos del contenedor a Internet ni se cambia la publicación de BonoPay. La versión y el resultado del despliegue quedan disponibles como artefactos autenticados del build Jenkins.

En **Build with Parameters**, `ACTION=DEPLOY` despliega; `ROLLBACK` vuelve a la versión anterior y `STATUS` consulta el estado. Solo se conservan dos versiones locales. Si falla la comprobación HTTP del nuevo contenedor, el servidor restaura la versión anterior. Una cancelación en Jenkins no interrumpe una operación SSM ya enviada: revisar el resultado antes de reintentar.

El paquete admite solo `index.html`, `healthz` y `version.json`, con límites de tamaño. Para convertir el ejemplo en otra tecnología hay que revisar explícitamente compilación, runtime y restricciones del despliegue.
