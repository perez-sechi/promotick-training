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
Jenkinsfile, ci/                 Compilación en Jenkins y contenedor del piloto en DEV002
```

## Comandos

```bash
npx --yes @redocly/cli@latest lint   # valida los 5 contratos contra el style guide
bash build-portal.sh                 # regenera el portal completo
open portal/index.html               # navega la documentación
bash ci/build-cores.sh               # prueba y empaqueta cada Core de cores/ (./mvnw verify)
```

## Flujo de cambio de un contrato

1. PR editando el `openapi.yaml` (usa la plantilla de PR — checklist obligatorio).
2. CI corre `redocly lint` + build del portal.
3. Revisión humana de diseño → merge.
4. El equipo del Core regenera stubs y ajusta la implementación.

Archivos de `portal/` marcados como generados en `.gitignore` NO se editan a mano.

## Compilación y despliegue en Jenkins

El job **Capacitacion/proyecto-piloto** de Jenkins sandbox lee el `Jenkinsfile`: consulta `main` cada dos minutos y
también se puede lanzar a mano con **Build with Parameters**. El parámetro `ACTION` actúa sólo sobre el contenedor
`promotick-proyecto-piloto` de DEV002 (`i-087482b8564ca7045`, Promotick UAT/Virginia), compartido con BonoPay:

- `DEPLOY` (el de cada push):
  1. **Cores:** `ci/build-cores.sh` ejecuta `./mvnw verify` en cada `cores/<api>/` con `pom.xml`; un Core nuevo
     entra solo. Publica los resultados JUnit y archiva `cores/<api>/target/*.jar`.
  2. **Portal:** `build-portal.sh` (lint, bundle, páginas e inventario del Gateway) y archiva `portal.tar.gz`.
  3. **Contenedor:** `ci/empaquetar.py` mete el portal generado en un solo `index.html` y `ci/deploy.py` lo publica
     en [https://piloto-sandbox.promotick.dev/](https://piloto-sandbox.promotick.dev/), **sin autenticación**:
     cualquiera en Internet puede leer los contratos y las guías.
- `ROLLBACK` vuelve a la versión anterior del contenedor y `STATUS` consulta su estado; ninguno compila.

`ci/deploy.py` sube el paquete a S3 y pide el despliegue a un documento SSM fijo; Jenkins no tiene acceso al socket
Docker. El servidor sólo acepta `index.html`, `healthz` y `version.json`, en menos de 512 KB, y conserva dos
versiones; si falla la comprobación HTTP, restaura la anterior. Una cancelación en Jenkins no interrumpe una
operación SSM ya enviada: revisa el resultado antes de reintentar.

Por esos límites, `ci/empaquetar.py` incrusta cada página del portal como texto (el menú la abre como blob) y la hoja
de estilo de las guías; Redoc y Mermaid se cargan de jsDelivr, en la versión vendoreada en `portal/assets/` y con
integridad SRI calculada de esos ficheros. Si se actualiza uno de los dos, hay que cambiar su URL en
`ci/empaquetar.py`, que se niega a empaquetar si no coinciden. Hoy el paquete ocupa unos 150 KB y el `index.html`,
1 MB sin comprimir. Los Cores no caben en el contenedor: necesitan otro destino.

El agente necesita JDK 25, Node con `npx`, `curl`, `python3` con `boto3` y salida a Internet (npm y Maven Central).
