---
paths:
  - "backend/src/test/**/*.java"
  - "frontend/src/**/*.spec.ts"
  - "e2e/**/*.ts"
---
# Pruebas
- Cada test cuelga de una historia y un criterio de `qa/casos/PIL-xx-*.md`, y la tabla de ese caso cita el test.
- Nombres en español, en presente, con lo que se comprueba: «CA-02 · fronteras entre niveles».
- JUnit: `@Tag("PIL-xx")` en la clase y `@DisplayName("CA-xx · …")` en cada test.
- Angular: `describe('Componente (PIL-xx)')` y `it('CA-xx · …')`.
- Playwright: `{ tag: ['@PIL-xx', '@CA-xx'] }`, las mismas etiquetas que el escenario Gherkin.
- No pueden faltar los negativos ni los valores límite: los dos lados de cada frontera (999/1.000, 4.999/5.000),
  12 meses justos sí y un día más no, el día de caducidad sí y el siguiente no, sin movimientos, dado de baja
  e inexistente (mismo 404), el nivel máximo y el fallo de la API (5xx).
- Sólo datos sintéticos: los participantes de `qa/casos/datos-sinteticos.md` (`import.sql`) y «hoy» = 2026-10-15.
  Un caso nuevo añade su participante allí; nunca datos reales ni la fecha del sistema.
- Playwright localiza por rol (`getByRole`) o etiqueta (`getByLabel`) y, si no, por `getByTestId` con el
  `data-testid` de la plantilla. Nada de selectores por CSS, XPath o texto que cambie.
