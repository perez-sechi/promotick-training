# Datos sintéticos

Todos los datos son inventados (`backend/src/main/resources/import.sql`). La
aplicación fija «hoy» en **2026-10-15** (`promotick.fecha-referencia`), así que
los resultados no cambian con la fecha real.

| Id | Participante | Movimientos | Puntos | Nivel | Caso |
|----|--------------|-------------|--------|-------|------|
| 1 | Ana Sintética | 500 + 499 | 999 | Bronce (faltan 1) | Frontera Bronce → Plata |
| 2 | Bruno Sintético | 1.000 | 1.000 | Plata (faltan 4.000) | Frontera Bronce → Plata |
| 3 | Carla Sintética | 3.000 + 1.999 | 4.999 | Plata (faltan 1) | Frontera Plata → Oro |
| 4 | Diego Sintético | 5.000 | 5.000 | Oro | Frontera Plata → Oro, nivel máximo |
| 5 | Elena Sintética | 400 (2025-10-15) + 500 + 300 (2025-10-14) | 900 | Bronce | 12 meses justos sí, 12 meses y un día no |
| 6 | Fernando Sintético | 800 + 400 (caducó 2026-10-14) + 200 (caduca 2026-10-15) | 1.000 | Plata | Caducados no cuentan |
| 7 | Gloria Sintética | 6.000, **dada de baja** | — | 404 | Dado de baja |
| 8 | Hugo Sintético | ninguno | 0 | Bronce (faltan 1.000) | Sin movimientos |
| 999 | — | — | — | 404 | Inexistente |
