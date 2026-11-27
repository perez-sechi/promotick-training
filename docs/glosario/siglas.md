# Siglas y códigos de la documentación · Plataforma Core de Puntos

**Estado:** borrador. La IA lo propone y una persona lo revisa y aprueba (`../../../claude-promotick/base/CLAUDE.md`).
**Fecha:** 2026-11-19.
**Complementa a:** el [glosario de términos de negocio](README.md). Aquí están las siglas y los códigos que usan la
épica, los alcances, las specs, los planes, los casos de prueba, las ADR y los contratos; allí, lo que significa cada
término de negocio.

## Cómo se usa

- Los códigos de la sección 1 se numeran **por documento**: el CA-06 de PLAT-7 no es el CA-06 de PLAT-2. Fuera de su
  documento, cítalos con la historia delante: «PLAT-7 CA-06». Los de la épica (T, C-E, I, P-E) son únicos.
- «xx» o «nn» es un número de dos cifras: CA-xx es «Criterio de aceptación xx».
- Si encuentras una sigla que no está aquí, añádela en el mismo pull request que la introduce.

## Índice

1. Códigos de la documentación
2. Etiquetas de las pruebas
3. Consumidores del Gateway
4. Prefijos de los identificadores
5. Siglas y acrónimos
6. Siglas que sólo aparecen en la aplicación de referencia

---

## 1. Códigos de la documentación

### Épica e historias

| Código | Significa | Dónde se define | Ejemplo |
|---|---|---|---|
| PLAT-xx | **Plataforma**: clave de la épica (PLAT-1) o de una de sus historias (PLAT-2 a PLAT-20). Provisionales: se sustituyen por las de Jira (P-E10) | `docs/alcance/PLAT-1-epica.md` §4 | PLAT-7, acreditar puntos |
| PIL-xx | **Piloto**: épica y historias de la app de niveles (PIL-1), retirada el 17/11/2026. Sólo queda en el historial de git | `CLAUDE.md` | PIL-1 |
| ADR-nnn | **Architecture Decision Record**, registro de decisión de arquitectura. Hay de ADR-001 a ADR-020; ADR-021 y ADR-022 son propuestas de PLAT-12 y PLAT-18 | `adrs/` | ADR-018, catálogo como tier |
| §n | Sección n del documento que se está citando | | épica §5 |

### Épica (`docs/alcance/PLAT-1-epica.md`)

| Código | Significa | Sección | Rango |
|---|---|---|---|
| T-xx | **Requisito transversal**: vale para todos los Cores | §2 | T-01 a T-08 |
| C-Exx | **Conflicto de la épica**: algo que la aplicación de referencia hace distinto de lo que fijan una ADR o un contrato | §5 | C-E01 a C-E20 |
| I-xx | **Inconsistencia** entre contratos, o entre un contrato y las guías del portal | §6 | I-01 a I-13 |
| P-Exx | **Pregunta abierta de la épica**, con responsable y fecha límite | §7 | P-E01 a P-E23 |

### Alcance de una historia (`docs/alcance/PLAT-xx-*.md`, plantilla `_plantilla.md`)

| Código | Significa | Sección |
|---|---|---|
| S-xx | **Supuesto**: lo que se da por hecho y está pendiente de confirmar | §3 |
| CA-xx | **Criterio de aceptación**: comportamiento observable que la historia tiene que cumplir. Cada uno lleva su prueba (`.claude/rules/pruebas.md`) | §4 |
| P-xx | **Pregunta abierta de la historia**. Una historia con preguntas abiertas no está «Lista» | §8 |

### Especificación (`docs/specs/<modulo>/spec.md`)

| Código | Significa | Sección |
|---|---|---|
| Rn | **Requisito de la spec**, sin guion (R1, R2…). Cada uno dice de dónde sale y qué CA lo cubre | §1 |
| D-xx | **Decisión de diseño** de la spec. Es una propuesta hasta que se aprueba en la revisión; los alcances y casos la citan como «propuesta D-xx» | §3 |
| N-xx | **No se puede cumplir hoy**: lo que la spec necesita y aún no existe (un schema, una ADR, un servicio) | §4.1 |
| S-xx | **Supuesto sin verificar**. Sigue la numeración de los supuestos del alcance: si el alcance llega a S-05, la spec empieza en S-06 | §4.2 |
| C-xx | **Conflicto de la spec** entre dos fuentes. No confundir con los C-Exx de la épica | §4.3 |

### Plan (`docs/specs/<modulo>/plan.md`)

| Código | Significa |
|---|---|
| Fn | **Fase del plan**, en orden (F0, F1…). F0 son las decisiones previas, sin código |
| P-A, P-B… | **Pregunta previa** de F0: lo que hay que decidir antes de programar y qué fase desbloquea |

### Casos y datos de prueba (`qa/casos/PLAT-xx-*.md`)

| Código | Significa | Ejemplo |
|---|---|---|
| K-xx | **Clave de idempotencia** de prueba: un UUID fijo para la cabecera `Idempotency-Key` | K-01 |
| B-xx | **Cuerpo** de una petición de prueba. Una «r» al final es el mismo cuerpo con los campos en otro orden | B-01, B-01r |
| U-xx | **`X-UIRequest` de prueba**: U-01 son los claims base y el resto dice qué cambia respecto a U-01 | U-02, canal `ADMIN_SAAS` |
| D253, D254 | Dominios de prueba de 253 y 254 caracteres, a ambos lados del máximo (PLAT-2) | |
| CP-modulo | Convención para nombrar los casos de prueba que propuso QA en el diagnóstico. No está adoptada: hoy se usa CA-xx | `docs/ia/diagnostico.md` |

## 2. Etiquetas de las pruebas

Definidas en `.claude/rules/pruebas.md`, en la skill `/casos` y, `// duda P-xx`, en la spec y el plan de PLAT-2.

| Etiqueta | Dónde | Significa |
|---|---|---|
| `@Tag("PLAT-xx")` | Clase de prueba JUnit | La historia que prueba la clase |
| `@DisplayName("CA-xx · …")` | Cada test JUnit | El criterio que comprueba el test, en español y en presente |
| `@PLAT-xx` `@CA-xx` | Escenario Gherkin (`qa/casos/*.feature`) | La historia y el criterio del escenario |
| `@duda` | Escenario Gherkin o criterio | Depende de una pregunta abierta: el resultado esperado puede cambiar |
| `// duda P-xx` | Comentario en un test | El test prueba la propuesta de la pregunta abierta P-xx. Si la respuesta es otra, cambian el CA, el `.feature` y el test |
| `@revisar` | Escenario Gherkin | Su criterio se eliminó del alcance. El escenario no se borra: se revisa |

## 3. Consumidores del Gateway

Los usa la matriz de autorización del Gateway (`gen-gateway-rutas.py`, `portal/guias/gateway-autorizacion.html`) y
la épica (T-08) para decir quién llega a cada operación.

| Código | Significa |
|---|---|
| WEB | El participante, desde una Web de Puntos o la Web SaaS de Puntos |
| ADM | El Admin de un cliente personalizado (Admin de Puntos o Admin de Catálogo) |
| SAAS | El Admin SaaS |
| CON | La Consola de Programas, de los ejecutivos de Promotick |
| SRV | Sólo un servicio interno: el Gateway nunca enruta esa operación |
| JOB | Los procesos programados. Es un canal de core-puntos que `UIRequestClaims` no tiene (I-08) |

## 4. Prefijos de los identificadores

Cada id de la plataforma empieza por un prefijo legible (`API-STYLE-GUIDE.md`). Los datos de prueba los usan tal cual:
`prg_bim`, `prt_p7n02`, `cat_bim_main`.

| Prefijo | Recurso | Prefijo | Recurso |
|---|---|---|---|
| `acc_` | Acelerador | `prd_` | Producto |
| `ast_` | Asset (imagen o archivo del catálogo) | `prg_` | Programa |
| `bat_` | Lote | `prt_` | Participante |
| `bnr_` | Banner | `rdm_` | Canje (*redemption*) |
| `brd_` | Marca (*brand*) | `ref_` | Referido |
| `cat_` | Catálogo | `run_` | Corrida de un proceso programado |
| `ctg_` | Categoría | `seg_` | Segmento |
| `dsc_` | Descuento | `tac_` | Aceptación de términos y condiciones |
| `emp_` | Empresa | `trm_` | Términos y condiciones |
| `faq_` | Pregunta frecuente | `usr_ext_` | Admin externo de la Empresa cliente |
| `inv_` | Invitación | `usr_int_` | Ejecutivo interno de Promotick |
| `mov_` | Movimiento de puntos | | |

El ubigeo no lleva prefijo: su id es el código del INEI (`150141` es Santiago de Surco).

## 5. Siglas y acrónimos

| Sigla | Significa | En el proyecto |
|---|---|---|
| ADR | *Architecture Decision Record*, registro de decisión de arquitectura | `adrs/` |
| API | *Application Programming Interface*, interfaz de programación | Las cinco APIs de `apis/` |
| AWS | *Amazon Web Services* | La nube de la aplicación de referencia; fuera de la épica |
| BFF | *Backend for Frontend*, un backend por canal | Alternativa descartada en ADR-004 |
| CA | Criterio de aceptación | CA-xx (§1) |
| CE | Carné de extranjería, documento de identidad de Perú | Un `documentType` de prueba en PLAT-5 |
| CI | *Continuous Integration*, integración continua | La de GitHub Actions de `.github/`, que Jenkins no ejecuta |
| CRUD | *Create, Read, Update, Delete*: alta, consulta, modificación y baja | ADR-005, contrato core-catalogo |
| CSV | *Comma-Separated Values*, valores separados por comas | Formato de las cargas masivas, junto al Excel |
| DLQ | *Dead Letter Queue*, cola de mensajes que no se pudieron procesar | ADR-010, reintentos de Kafka |
| DNI | Documento Nacional de Identidad de Perú | El `documentType` de los ejemplos y de los datos sintéticos |
| DNS | *Domain Name System* | Dominio propio de un programa (ADR-012) |
| DTO | *Data Transfer Object*, objeto que viaja por la API | Los genera el contrato (`docs/contract-testing.md`) |
| EAV | *Entity-Attribute-Value*, tabla de atributos genéricos | Alternativa descartada en ADR-019 |
| ERP | *Enterprise Resource Planning*, sistema de gestión del cliente | Integración de catálogo, ADR-007 |
| ES256 | Firma ECDSA con la curva P-256 y SHA-256 | Firma del `X-UIRequest` |
| FAQ | *Frequently Asked Questions*, preguntas frecuentes | Contenido del catálogo (PLAT-16) |
| FK | *Foreign Key*, clave foránea | ADR-005, contrato participantes-membresias |
| HTTP, HTTPS | *Hypertext Transfer Protocol* (seguro) | Códigos de respuesta y cabeceras |
| IA | Inteligencia artificial | `docs/ia/`, la política de uso |
| ID | Identificador. En «Microsoft Entra ID», parte del nombre del producto | Ids con prefijo (§4) |
| IdP | *Identity Provider*, proveedor de identidad | Microsoft Entra ID para los ejecutivos (ADR-012) |
| INEI | Instituto Nacional de Estadística e Informática de Perú | Código del ubigeo |
| IP | *Internet Protocol*, dirección de red | Los Cores no tienen IP pública (ADR-004) |
| ISO 8601 | Norma del formato de fechas y horas | Fechas de los contratos |
| JAX-RS | API de Java para servicios REST | Lo que dicen los contratos (Quarkus); el piloto usa Spring (C-E01) |
| JDBC | *Java Database Connectivity* | ADR-002 |
| JPA | *Jakarta Persistence API* | Persistencia de los Cores (`cores/CLAUDE.md`) |
| JSON | *JavaScript Object Notation* | Cuerpos de petición y respuesta |
| JWKS | *JSON Web Key Set*, conjunto de llaves públicas | Llaves del Gateway con las que los Cores validan el `X-UIRequest` |
| JWT | *JSON Web Token* | El `X-UIRequest` y el token del participante |
| MCP | *Model Context Protocol*, conexión de un agente con herramientas externas | Política de uso de la IA |
| MDC | *Mapped Diagnostic Context*, datos que acompañan a cada línea de log | El `correlationId` en los logs |
| mTLS | TLS mutuo: cliente y servidor se autentican con certificado | Entre servicios, ADR-013 (pendiente) |
| MVC | Modelo-Vista-Controlador | Diagnóstico y plan de PLAT-2 |
| OTel | OpenTelemetry | Observabilidad, ADR-009 |
| OTLP | *OpenTelemetry Protocol* | ADR-009 |
| OTP | *One-Time Password*, código de un solo uso | Acceso de los operadores en la referencia (PLAT-4) |
| PDF | *Portable Document Format* | Assets del catálogo |
| PR | *Pull Request*, petición de cambio | Plantilla `.github/PULL_REQUEST_TEMPLATE.md` |
| QA | *Quality Assurance*, aseguramiento de la calidad | `qa/casos/` |
| QR | *Quick Response*, código bidimensional | Cupón de un canje (PLAT-18) |
| RFC | *Request for Comments*, norma de Internet | RFC 9457, formato de los errores |
| RUC | Registro Único de Contribuyentes de Perú | Campo dinámico del perfil (ADR-019) |
| SaaS | *Software as a Service* | La línea SaaS: Web SaaS y Admin SaaS |
| SHA-256 | Función resumen de 256 bits | Huella del cuerpo de una petición para la idempotencia (spec de PLAT-7, D-06) |
| SMS | *Short Message Service*, mensaje de texto | Un `credentialMode` de prueba en PLAT-5 |
| SNI | *Server Name Indication*, nombre del servidor en el saludo TLS | Cómo el Gateway resuelve el dominio (PLAT-2) |
| SP | *Stored Procedure*, procedimiento almacenado | La lógica en base de datos de la referencia y del monolito |
| SPI | *Service Provider Interface*, punto de extensión | Keycloak, contrato core-catalogo |
| SQL | *Structured Query Language* | Contrato core-puntos |
| SSO | *Single Sign-On*, inicio de sesión único | ADR-001 |
| SVG | *Scalable Vector Graphics* | Formato de imagen no admitido en las cargas (PLAT-17) |
| TLS | *Transport Layer Security* | Tráfico cifrado; ver mTLS y SNI |
| TOTP | OTP basado en el tiempo (aplicación autenticadora) | Obligatorio para los admins del SaaS (ADR-020) |
| TTL | *Time To Live*, tiempo de vida | 60 s del `X-UIRequest`; cachés (ADR-003) |
| TyC | Términos y condiciones | Prefijos `trm_` y `tac_` |
| UAT | *User Acceptance Testing*, pruebas de aceptación de usuario | Entorno del sandbox DEV002; corte de la referencia |
| URI, URL | *Uniform Resource Identifier / Locator* | El `type` de un error es una URI estable |
| UTC | Tiempo universal coordinado | Los instantes de los datos de prueba; Lima es UTC-5 |
| UUID | *Universally Unique Identifier* | El valor de la `Idempotency-Key` |
| UX | *User Experience*, experiencia de usuario | Rol que escribe «Pantallas y estados» del alcance |
| VPC | *Virtual Private Cloud*, red privada en la nube | Donde viven los Cores, sin acceso público |
| W3C | *World Wide Web Consortium* | Propagación W3C Trace Context (ADR-009) |
| XLSX | Formato de Excel | Reportes (`format=xlsx`) y plantillas de carga |

## 6. Siglas que sólo aparecen en la aplicación de referencia

Salen de `docs/referencia/bim-beneficios-arquitectura-v2.html` y describen la infraestructura de Bim Beneficios, que
está fuera de la épica (§1).

| Sigla | Significa |
|---|---|
| ADOT | *AWS Distro for OpenTelemetry*, el agente de observabilidad |
| AES/CBC | Cifrado simétrico AES en modo CBC, el de los tokens de su API |
| ALB | *Application Load Balancer* de AWS |
| CIDR | Notación de rangos de direcciones IP |
| CORS, CSP, CSRF | Cabeceras y protecciones de seguridad web: origen cruzado, política de contenido y falsificación de peticiones |
| ECR, ECS | Registro de imágenes y servicio de contenedores de AWS |
| EMF | *Embedded Metric Format* de CloudWatch |
| JDK, JVM | Kit de desarrollo y máquina virtual de Java |
| NAT | Traducción de direcciones de red, la salida a Internet de la VPC |
| OIDC | *OpenID Connect*, el inicio de sesión del Admin |
| POI | Apache POI, la biblioteca de Excel |
| RDS | Base de datos gestionada de AWS (PostgreSQL) |
| S3 | Almacenamiento de archivos de AWS |
| SDK | Kit de desarrollo (AWS SDK) |
| SSM | AWS Systems Manager. También lo usa el despliegue del sandbox (`README.md`) |
| WAF | *Web Application Firewall* de AWS |
