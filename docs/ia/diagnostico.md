# Diagnóstico · síntesis

Fuentes (una por persona, la más reciente): `20261106-101810_Leaks.md`,
`20261106-101811_PF-5LF5JY.md`, `20261106-151940_khipu.md`. 3 personas, todas de desarrollo.
Las respuestas con destino «personal» no se incluyen.

## Empresa
Sin hallazgos.

## Proyecto
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Hay que pedirle más rigor de arquitectura en las funcionalidades nuevas y que se fije más en la arquitectura que ya tiene el proyecto (✗ se repite) | 2 | desarrollo | Leaks, khipu |
| Para dar algo por bueno: tests unitarios y e2e (`mvnw test`, `npm test` y los e2e) | 3 | desarrollo | Leaks, PF-5LF5JY, khipu |
| «Hecho»: ver la definición única más abajo | 3 | desarrollo | Leaks, PF-5LF5JY, khipu |

## Carpeta
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Los patrones no están escritos: el MVC (khipu lo sitúa en `backend`) y «los patrones», sin concretar | 3 | desarrollo | Leaks, PF-5LF5JY, khipu |

## Pruebas
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Le pide casos de prueba y tests end to end (✓ funciona) | 1 | desarrollo | PF-5LF5JY |

## Skill
Sin hallazgos.

## Permiso o hook
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Que consulte antes de hacer cualquier acción | 1 | desarrollo | PF-5LF5JY |

## Sesiones 02-04
Sin hallazgos.

## Definición de «hecho»
Una tarea está hecha cuando cumple todos los requisitos de la definición de hecho del alcance
y los tests unitarios (`mvnw test`, `npm test`) y los e2e están en verde.
