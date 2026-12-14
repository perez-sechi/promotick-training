# Métricas del piloto · línea base

> Lab 13 · sesión 04. Cada dato dice de dónde sale: **medido** (repositorio, git, Jenkins) o **propuesta**
> (del formador, para que el equipo la acepte o la corrija en el taller). Se revisa cada mes. Fuera de banda, se
> revisa el arnés (CLAUDE.md, REVIEW.md, pruebas, puertas), no a las personas.

## Estimado frente a real

| Historia | Core | Estimado sin IA | Real con IA | CA con prueba | Defectos escapados |
|---|---|---|---|---|---|
| PLAT-2 | core-programa | 5 días-persona (propuesta) | 1,5 días-persona (medido en git: spec y plan 18-20/11, construcción 27/11 de 05:23 a 16:50, ArchUnit 30/11) | 19/19 CA con prueba; 2 pruebas del servidor real (CA-12, CA-13) débiles, señaladas en el lab 10 | 0 (medido; PLAT-21, 22 y 23 son defectos sembrados del lab 12 y no cuentan) |
| PLAT-7 | core-puntos | 6 días-persona (propuesta: 20 CA, idempotencia) | sin empezar | 0/20 | - |
| PLAT-15 | core-catalogo | 8 días-persona (propuesta: 31 CA) | sin empezar | 0/31 | - |

Ahorro de PLAT-2: 3,5 días-persona sobre 5 (70 %). Es una sola historia, con formador al lado: no se extrapola
hasta tener PLAT-7 y PLAT-15.

## Indicadores

| Métrica | Cómo se obtiene | Tipo | Línea base (14/12/2026) | Banda (propuesta) | Responsable |
|---|---|---|---|---|---|
| Tiempo de requerimiento a pase | Jira (historia creada) → Jenkins (build de main en verde) | Retrasado | PLAT-2: 17/11 → 27/11 = 10 días naturales (medido en git) | ≤ 10 días naturales por historia | Jefes de proyecto |
| Defectos escapados | Bugs tras la fusión, en Jira, por historia | Retrasado | 0 (PLAT-2) | 0-1 por historia | QA |
| % de criterios con prueba | Matriz del revisor y `/hecho` (lab 10) | Adelantado | 100 % (19/19, PLAT-2) | 100 %; menos bloquea el PR | QA |
| Puntuación de mutación | Informe de PIT del dominio de cada Core | Adelantado | Sin medir: PIT no está en el `pom.xml` | ≥ 70 % en `dominio` cuando se active | Desarrollo |
| Builds en verde a la primera | Historial de Jenkins por pull request | Adelantado | Sin historial por PR: Jenkins sólo construye `main` | ≥ 80 % | Infra |
| Reglas de arquitectura | Builds rojos por ArchUnit y reglas relajadas | Adelantado | 18 reglas, 0 relajadas (`ArquitecturaTest`) | 0 reglas relajadas | Desarrollo |
| Pruebas de regresión | `./mvnw test -Dgroups=regresion` | Adelantado | 0 en `main` (las del lab 12 entran por PR) | Una por cada defecto escapado | QA |
| Consumo por equipo | `/usage` y analítica de claude.ai | Control | Por medir desde el panel de analítica (Infra, enero) | Presupuesto por historia, revisado cada mes | Infra |

Las líneas generadas miden adopción, no resultado: no son una métrica del piloto.

## Regla de revisión
- Dos sprints seguidos con defectos escapados → revisar REVIEW.md y las puertas de Jenkins.
- Un CA sin prueba en un PR → el PR no se aprueba.
- Consumo de una historia por encima del doble de la media → revisar el contexto (CLAUDE.md, reglas, sesiones
  por tarea), no a la persona.
