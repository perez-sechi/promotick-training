# Diagnóstico · síntesis

Fuentes (una por persona, la más reciente): `20261106-101810_Leaks.md`,
`20261106-101811_PF-5LF5JY.md`, `20261106-102454_PE-PW0GMKJB.md`,
`20261106-102558_PE-MP2H2PEW.md`, `20261106-151940_khipu.md`.
5 personas: 4 de desarrollo y 1 de QA. Las respuestas con destino «personal» no se incluyen.

## Empresa
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| La IA nunca debe certificar la aprobación final | 1 | QA | PE-MP2H2PEW |
| En Spring Boot aún no está definida la arquitectura de microservicios; en Angular faltan i18n y el uso de micro frontends (✗ falla) | 1 | desarrollo | PE-PW0GMKJB |

## Proyecto
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Hay que pedirle más rigor de arquitectura en las funcionalidades nuevas y que se fije más en la arquitectura que ya tiene el proyecto (✗ se repite) | 2 | desarrollo | Leaks, khipu |
| Para dar algo por bueno: tests unitarios y e2e (`mvnw test`, `npm test` y los e2e) | 3 | desarrollo | Leaks, PF-5LF5JY, khipu |
| «Hecho»: ver la definición única más abajo | 4 | desarrollo | Leaks, PF-5LF5JY, PE-PW0GMKJB, khipu |

## Carpeta
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Los patrones no están escritos: el MVC (khipu lo sitúa en `backend`) y «los patrones», sin concretar | 3 | desarrollo | Leaks, PF-5LF5JY, khipu |

## Pruebas
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Le pide casos de prueba y tests end to end (✓ funciona) | 1 | desarrollo | PF-5LF5JY |
| Las pruebas y los casos se nombran y etiquetan `CP-modulo` | 1 | QA | PE-MP2H2PEW |
| Los casos frontera que siempre se olvidan: los negativos y los valores límite | 1 | QA | PE-MP2H2PEW |

## Skill
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Para dar algo por bueno usa `code-review` (✓ funciona) | 1 | desarrollo | PE-PW0GMKJB |

## Permiso o hook
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| Que consulte antes de hacer cualquier acción | 1 | desarrollo | PF-5LF5JY |

## Sesiones 02-04
| Hallazgo | Personas | Roles | Origen |
|---|---|---|---|
| En la creación masiva de productos nuevos nunca se hacen pruebas de extremo a extremo; un barrido completo tarda de 15 a 20 min | 1 | QA | PE-MP2H2PEW |

## Definición de «hecho»
Una tarea está hecha cuando cumple todos los requisitos de la definición de hecho del alcance
y los tests unitarios (`mvnw test`, `npm test`) y los e2e están en verde.
Si el agente no sabe si ha terminado, pregunta.
