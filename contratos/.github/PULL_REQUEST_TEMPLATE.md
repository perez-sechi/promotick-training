## Cambio de contrato

**Contrato(s) afectado(s):**
**Tipo de cambio:** nuevo endpoint / cambio compatible / RUPTURA (justificar)

## Checklist obligatorio (sección 17.4 / API-STYLE-GUIDE.md)

- [ ] `redocly lint` pasa localmente
- [ ] `operationId`, `summary` y `description` funcional en cada operación nueva/tocada
- [ ] Respuestas de éxito Y de error documentadas (incluye `409` si hay `Idempotency-Key`, `422` si hay regla de negocio)
- [ ] `security` y headers obligatorios (`X-UIRequest`, `X-Correlation-Id`) referenciados
- [ ] `x-codeSamples` (cURL) coherente con método/path/headers
- [ ] Ejemplos en todas las propiedades de schemas nuevos
- [ ] Notas de migración al monolito dentro de `<details>` (nunca texto principal)
- [ ] Sin paths ambiguos (literal vs `{variable}` en el mismo segmento)
- [ ] Terminología: sin "panimilla" / "framework-api-client" / "IdP corporativo del cliente"
- [ ] Si el cambio afecta autorización: reglas de `gen-gateway-rutas.py` actualizadas
