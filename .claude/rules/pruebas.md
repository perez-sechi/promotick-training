---
paths:
  - "cores/**/src/test/**/*.java"
  - "qa/casos/**"
---
# Pruebas
- Cada test cuelga de una historia y un criterio de `qa/casos/PLAT-xx-*.md`, y la tabla de ese caso cita el test.
- Nombres en español, en presente, con lo que se comprueba: «CA-02 · misma clave y otro cuerpo da 409».
- JUnit: `@Tag("PLAT-xx")` en la clase y `@DisplayName("CA-xx · …")` en cada test.
- Gherkin (`qa/casos/PLAT-xx-*.feature`): `# language: es`, un escenario por CA con `@PLAT-xx @CA-xx`, y `@duda`
  si depende de una pregunta abierta. Las pruebas de la API citan el mismo CA.
- Las pruebas de la API pasan además el contract test: la respuesta cumple el schema del contrato (`cores/CLAUDE.md`).
- No pueden faltar los negativos ni los valores límite: los dos lados de cada frontera; la misma `Idempotency-Key`
  con el mismo cuerpo y con otro; sin token o con un `X-UIRequest` no válido (firma, `aud`, caducado); un recurso
  de otro tenant (403); uno que no existe (404); la regla de negocio que falla (422); y el fallo interno (5xx).
- Sólo datos sintéticos: los de `qa/casos/datos-sinteticos.md` y los de la sección «Datos sintéticos» de cada caso,
  con «ahora» = 2026-12-01T10:00:00-05:00. Un caso nuevo añade allí sus datos; nunca datos reales ni la hora del
  sistema.
- Si vuelven el frontend o los e2e: Angular `describe('Componente (PLAT-xx)')` e `it('CA-xx · …')`; Playwright
  `{ tag: ['@PLAT-xx', '@CA-xx'] }`, localizando por rol (`getByRole`), etiqueta (`getByLabel`) o `getByTestId`,
  nunca por CSS, XPath o texto que cambie.
