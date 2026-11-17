# platform-contracts

Contratos OpenAPI (Contract-First) de la Plataforma de Puntos de Promotick,
su style guide, ADRs y el portal de documentación.

**El contrato manda:** cada `openapi.yaml` se escribe y aprueba ANTES de implementar.
Los stubs de Quarkus se generan desde el contrato (`openapi-generator`); si el código
diverge, se corrige el código — nunca se edita el contrato retroactivamente.

## Estructura

```
apis/{api}/vX.Y.Z/openapi.yaml   Contratos versionados (fuente de verdad)
adrs/                            Decisiones de arquitectura (ADR-001..016)
docs/                            Patrones de referencia (contract testing)
portal/                          Portal de documentación (index + guías; el resto se genera)
API-STYLE-GUIDE.md               Reglas obligatorias de diseño de API
redocly.yaml                     Ruleset del lint (codifica el style guide)
build-portal.sh                  lint → bundle → páginas → inventario del Gateway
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
