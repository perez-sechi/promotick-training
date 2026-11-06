# PIL-13 · Catálogo de niveles y beneficios

Épica: PIL-1. API: `GET /niveles`.

| CA | Criterio | Tests |
|----|----------|-------|
| CA-01 | Devuelve Bronce (0–999), Plata (1.000–4.999) y Oro (≥ 5.000), de menor a mayor; Oro tiene `puntosMaximos: null` | `NivelControllerTest#catalogo`, e2e `@PIL-13 @CA-01` |
| CA-02 | Cada nivel incluye los beneficios del anterior (2, 4 y 6 beneficios) | `NivelControllerTest#beneficiosAcumulativos` |

Los beneficios son ilustrativos (datos sintéticos) y viven en
`backend/.../dominio/Nivel.java`.
