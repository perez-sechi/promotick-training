# PIL-14 · Pantalla «Mi nivel»

Épica: PIL-1. Ruta del frontend: `/mi-nivel/:id` (la portada `/` pide el número
de participante).

| CA | Criterio | Tests |
|----|----------|-------|
| CA-01 | Muestra el nivel, los puntos (formato `4.999`), la fecha de cálculo, cuántos puntos faltan y para qué nivel, los beneficios y los tres niveles con el actual marcado | `mi-nivel.spec.ts` (unitario), e2e `@PIL-14 @CA-01` |
| CA-02 | Un participante sin nivel (404) ve «no tiene nivel», no un error genérico | `mi-nivel.spec.ts`, e2e `@PIL-14 @CA-02` |
| CA-03 | En Oro se indica que es el nivel máximo | `mi-nivel.spec.ts`, e2e `@PIL-14 @CA-03` |
| CA-04 | Si la API falla (5xx), se ofrece reintentar | `mi-nivel.spec.ts` |

Singular y plural: «Te faltan 1 punto», «Te faltan 4.000 puntos».
