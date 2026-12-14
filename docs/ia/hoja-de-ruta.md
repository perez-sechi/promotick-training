# Hoja de ruta 30-60-90 · IA en el desarrollo

> Lab 13 · sesión 04. Propuesta del formador para que el equipo la acepte o la corrija. Fechas contadas desde el
> 15/12/2026. Cada hito, con responsable y la métrica de `metricas.md` que lo sigue.

## En 5 minutos, para la dirección
1. PLAT-2 se construyó en 1,5 días-persona frente a 5 estimados sin IA, con 19/19 criterios probados y 0 defectos.
2. Desde hoy, la IA revisa y sugiere, pero aprueba una persona; Jenkins no despliega sin pruebas en verde.
3. En 30 días, las puertas y la revisión con evidencias son obligatorias en todos los PR del piloto.
4. En 60 días, PLAT-7 y PLAT-15 confirman (o no) el ahorro con dos historias más.
5. En 90 días, la dirección decide si la política v1 pasa a otros proyectos.

## Hitos

| Plazo | Hito | Responsable | Fecha | Métrica de seguimiento |
|---|---|---|---|---|
| 30 días | REVIEW.md y revisor en `main` y en uso en todos los PR del piloto | QA | 15/01/2027 | % de criterios con prueba |
| 30 días | Jenkinsfile con las puertas en `main`; DEPLOY sólo desde `main` | Infra | 15/01/2027 | Builds en verde a la primera |
| 30 días | Respuestas a P-E09 (definición de hecho) y P-E13 (frontend y e2e) | Jefes de proyecto | 15/01/2027 | - |
| 30 días | Panel de consumo por equipo activo en claude.ai | Infra | 15/01/2027 | Consumo por equipo |
| 60 días | PLAT-7 (célula 2) y PLAT-15 (célula 3) hechos con la misma arquitectura | Desarrollo | 15/02/2027 | Estimado frente a real |
| 60 días | PIT en `main` sobre `dominio`, con umbral del 70 % | Desarrollo | 15/02/2027 | Puntuación de mutación |
| 60 días | Bitbucket: fusión sólo con build verde y una aprobación humana | Infra | 15/02/2027 | Builds en verde a la primera |
| 90 días | Decidir dónde se despliegan los Cores; puerta de PROD con `input` y `submitter` | Infra + Jefes de proyecto | 15/03/2027 | Tiempo de requerimiento a pase |
| 90 días | Política v1: decisión de extenderla a otro proyecto; arnés común en `claude-promotick` | Jefes de proyecto | 15/03/2027 | Defectos escapados |

## Responsables del arnés por repositorio
| Repositorio | CLAUDE.md y reglas | REVIEW.md y revisor | Jenkinsfile | Política |
|---|---|---|---|---|
| proyecto-piloto | Desarrollo (una persona por célula, rotando por sprint) | QA | Infra | Jefes de proyecto |
| claude-promotick | Desarrollo | - | - | Jefes de proyecto |
