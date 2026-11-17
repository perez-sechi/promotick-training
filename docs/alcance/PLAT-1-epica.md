# PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente · mapa de historias

**Estado:** borrador. La IA separa la épica en historias y una persona las revisa y aprueba (`base/CLAUDE.md`).
**Claves:** PLAT-1 (épica) y PLAT-2…PLAT-20 (historias) son **provisionales**; se sustituyen por las de Jira (P-E10).
**Fuentes, por orden:**
1. Las decisiones de arquitectura: `contratos/adrs/ADR-001.md` … `ADR-020.md`.
2. Los contratos: `contratos/apis/{api}/v0.1.0/openapi.yaml`, `contratos/API-STYLE-GUIDE.md` y la matriz de canales
   del Gateway (`contratos/gen-gateway-rutas.py`, `contratos/portal/guias/gateway-autorizacion.html`).
3. La aplicación cliente de referencia: `docs/referencia/bim-beneficios-arquitectura-v2.html` («Arquitectura de
   Bim Beneficios», 12/11/2026). Entre comillas angulares, la sección de la que sale cada cosa: «Alcance › Reglas del
   negocio», «Las apps por dentro», etc.

---

## 0. Qué es esta épica

> Construir los Cores de la Plataforma de Puntos que definen las ADR y los contratos (Programa, Participantes,
> Puntos, Catálogo y el Gateway) para que una aplicación cliente pueda montarse sobre ellos en lugar de tener su
> propia lógica de puntos, participantes y catálogo.

- **El producto es la plataforma, no la aplicación cliente.** Cada historia es una capacidad de un Core, descrita
  desde quien la consume: la aplicación cliente, un integrador externo, un operador del programa, el Gateway, un
  servicio interno o el scheduler. La aplicación cliente (su web, su app y su Admin) queda fuera.
- **Bim Beneficios es el cliente de referencia.** Sus reglas dicen qué tiene que poder hacer la plataforma, pero no
  cambian una decisión ya tomada: si Bim hace algo distinto de lo que fijan una ADR o un contrato, se apunta como
  conflicto (§5) y se resuelve con una ADR nueva, un cambio de contrato o con negocio. Nunca en silencio.
- **Contract-first.** Una historia que cabe en un contrato existente se construye contra ese contrato. Una que no
  cabe empieza por una ADR «Pendiente — con propuesta» y un cambio de contrato revisado con la plantilla de PR
  (`contratos/.github/PULL_REQUEST_TEMPLATE.md`), y sólo después se programa. Si los contratos se contradicen entre
  sí (§6), no se elige en silencio: se pregunta.
- **Stack de los Cores:** Spring Boot 4.1 sobre Java 25, la arquitectura del piloto (decisión del 17/11/2026). Los
  contratos dicen Quarkus: ver C-E01 y P-E01.

## 1. Qué entra en historias y qué no

- **Entra:** lo que un Core hace para quien lo consume y que la aplicación de referencia necesita. Cada historia
  nombra las operaciones del contrato que la cubren o dice que no existen.
- **No entra:**
  - Lo que es sólo de Bim y no de la plataforma: el paso de sus 131 SP a Java («De los SP a Java»), su
    infraestructura en AWS y la fase 6b («Plataforma en AWS», «Lo que falta»), el corte y la UAT («Construcción y
    corte»), su web, su app y las pantallas de su Admin.
  - Capacidades de la plataforma que Bim no usa hoy: aceleradores (`core-puntos` tag `accelerators`), referidos,
    términos y condiciones (publicación en core-catalogo y aceptación en participantes-membresias), esquema de
    perfil dinámico (ADR-019, salvo el núcleo de cinco campos), branding, módulos, fuentes y plantillas de mailing
    del catálogo (ADR-018), settings del programa, membresías a Empresas y direcciones. Siguen en los contratos; no
    son de esta épica.
  - La tecnología del Gateway (ADR-016), el mTLS entre servicios (ADR-013), el backend de observabilidad (ADR-009)
    y los reintentos de Kafka (ADR-010): son decisiones pendientes, no historias. Las historias que dependen de ellas
    lo dicen.
- **Sin historia todavía** (ni dentro ni fuera: lo decide P-E15):
  - participantes-membresias: `approveParticipant`, `updateParticipant`, `updateMyProfile`,
    `changeParticipantCatalog`, `createParticipantBatch` y `getParticipantBatchStatus`; los segmentos (tag
    `segments`), de los que depende la segmentación de banners de PLAT-16.
  - core-puntos: `reverseMovement`, `createRedemptionBatch` y `getRedemptionBatchStatus`, y las corridas
    `PERIOD_CLOSURE` y `ACCOUNT_STATEMENTS` de `createJobRun`.
  - La provisión asíncrona del programa (`program.provisioned.v1`: catálogo inicial, Keycloak, DNS) y la ingesta
    de visitas (`web.visit.v1`, `catalog.product.viewed.v1`).

## 2. Requisitos transversales (valen para todos los Cores)

| # | Requisito | De dónde sale |
|---|---|---|
| T-01 | Las operaciones con tenant exigen `Authorization` (Bearer), `X-UIRequest` y `X-Correlation-Id`. El `X-UIRequest` es un JWT ES256 firmado por el Gateway, con `aud` = el Core destino, TTL de 60 s y `jti` único (anti-replay); el Core no acepta un `programId` libre: el tenant sale de ahí. **Exentas por diseño:** `getProgramByDomain` y las operaciones de la Consola con scope de plataforma (core-programa). Otras operaciones no lo declaran sin estar exentas (I-02). Qué responde un `X-UIRequest` no válido no está escrito: las historias suponen 401 (P-E14) | `UIRequestClaims` (api-gateway), `contratos/portal/guias/uirequest.html`, `info` de core-programa, ADR-001 |
| T-02 | Errores en RFC 9457 (`application/problem+json`) con `correlationId`; 422 para reglas de negocio, 409 para duplicados o una `Idempotency-Key` reutilizada con otro cuerpo. Los contratos casi nunca dan el `type` de cada error (I-09, P-E14) | `contratos/API-STYLE-GUIDE.md` «Errores» |
| T-03 | Una creación con efecto económico o de alta exige `Idempotency-Key`: misma clave y mismo cuerpo → 200 con el resultado original; misma clave y otro cuerpo → 409. En las cargas por lote sólo están documentados el 202 y el 409. El ámbito y la retención de la clave no están escritos (P-E23) | `contratos/API-STYLE-GUIDE.md` «Idempotencia», `createBulkAccrual` |
| T-04 | Listados con `page` desde 0 y `size` de 1 a 100 (20 por defecto); respuesta `items`, `page`, `size`, `totalItems`, `totalPages` | `contratos/API-STYLE-GUIDE.md` «Paginación» |
| T-05 | Un recurso de otro tenant responde 403; uno que no existe dentro del tenant, 404. También es 403 un llamador sin permiso (scope, canal o identidad de servicio) | `contratos/portal/guias/convenciones.html` «Códigos HTTP» |
| T-06 | El código implementa la interfaz generada desde el contrato y un contract test valida las respuestas contra el schema; si divergen, se corrige el código | `contratos/docs/contract-testing.md`, `contratos/README.md` |
| T-07 | Instrumentación OpenTelemetry y logs JSON con `correlationId` | ADR-009 |
| T-08 | Qué consumidor llega a cada operación lo decide la matriz del Gateway (canal y, en Admin SaaS, rol): `WEB`, `ADM`, `SAAS`, `CON`; `SRV` = sólo servicio interno, el Gateway nunca la enruta | `contratos/gen-gateway-rutas.py` (`TAG_RULES`, `OP_OVERRIDES`), `gateway-autorizacion.html`, ADR-020 |

## 3. Actores

| Actor | Quién es | Cómo entra (plataforma) | En Bim («Quién entra y cómo») |
|---|---|---|---|
| Aplicación cliente | El backend de una web o app de puntos montada sobre la plataforma (en Bim, su Api) | Por el Gateway; el Core recibe el `X-UIRequest` | — (hoy tiene su propia base y sus SP) |
| Participante | Persona del programa; actúa siempre a través de la aplicación cliente | Keycloak; el Gateway fuerza su `participantId` (*self*) | Token JWT del participante, 120 minutos |
| Integrador externo | Sistema de un tercero: en Bim, el emisor de tokens, el datalake y ValidCode | `client_credentials` vinculado a UN programa, con scopes (ADR-004) | Usuario Basic con un rol por ruta |
| Operador del programa | Quien administra el programa desde un backoffice | Ejecutivos de Promotick con Microsoft Entra ID (ADR-012); admins de la Empresa cliente con invitación y TOTP, roles `OWNER`, `OPERATOR`, `ANALYST` (ADR-020) | Usuario y OTP por correo, o Microsoft |
| Ejecutivo de Promotick | Da de alta y opera los programas desde la Consola | Microsoft Entra ID (ADR-012) | — |
| Gateway | Única superficie pública; resuelve el tenant y firma el `X-UIRequest` | Identidad de servicio (mTLS + JWT interno; quién emite ese JWT: I-06) | — |
| Orquestador del canje | Servicio interno que descuenta stock antes de debitar puntos y lo restaura en un reverso | `SRV`: el Gateway no lo enruta; quién es exactamente, I-05 y P-E17 | — (lo hace la base, en el SP del canje) |
| Scheduler | Procesos programados de la plataforma (canal `JOB` de core-puntos, que `UIRequestClaims` no tiene: I-08) | — | Recálculo nocturno de niveles a las 00:05 de Lima, una sola vez aunque haya réplicas (PLAT-12) |

## 4. Historias

Orden propuesto: primero el tenant y el participante, después los puntos, el catálogo y el canje, y al final el
acceso externo y los reportes. ★ = historia de arranque, con alcance, spec, plan, `.feature` y casos; una por
célula y cada una en un Core distinto, para que las tres células no toquen los mismos ficheros. «Hueco» es lo que
la aplicación de referencia necesita y el contrato no tiene.

| Clave | Historia | Actor | Core · operaciones | Lo que necesita Bim | Hueco | ADR | Depende de |
|---|---|---|---|---|---|---|---|
| [PLAT-2](PLAT-2-programa-por-dominio.md) ★ célula 1 | Resolver el programa al que pertenece un dominio | Gateway | core-programa · `getProgramByDomain` (`SRV`) | Que las peticiones de su web y su app lleguen a su programa y no a otro | Con qué dominios entran la web y la app de Bim (C-E20) | ADR-001, ADR-004, ADR-012, ADR-013, ADR-016 | — (en producción, los datos los escribe PLAT-3; en las pruebas, sintéticos) |
| [PLAT-3](PLAT-3-alta-programa.md) | Dar de alta, consultar y suspender el programa de una aplicación cliente | Ejecutivo de Promotick | core-programa · `createProgram`, `getProgram`, `listPrograms`, `changeProgramStatus` | Ser un programa con su dominio y su catálogo por defecto | El catálogo por defecto lo crea core-catalogo en la provisión, sin historia (§1); `ownerCompanyId` circular con `createCompany` (I-07); dominio propio pendiente (ADR-012) | ADR-001, ADR-006, ADR-012, ADR-014 | — |
| [PLAT-4](PLAT-4-operadores-programa.md) | Invitar y gestionar a los operadores del programa | Ejecutivo de Promotick, Propietario | core-programa · `createCompany`, `listCompanies`, `getCompany`, tag `company-users` (5 operaciones) | Operadores con rol que administran el programa («El Admin › Ingreso y permisos») | OTP por correo, roles libres con menús y «nadie se modifica a sí mismo» (C-E10, C-E12); estas operaciones no llevan `X-UIRequest` (I-02) | ADR-005, ADR-012, ADR-020 | PLAT-3 |
| [PLAT-5](PLAT-5-registro-participante.md) | Registrar al participante de una aplicación cliente | Aplicación cliente | participantes-membresias · `registerParticipant`, `getParticipant`, `getMyProfile`, `listParticipants` | El participante «se registra sola la primera vez que se pide su token o llega un evento suyo» | Alta implícita; identificación por usuario frente a documento (C-E02) | ADR-018, ADR-019 | PLAT-3 |
| [PLAT-6](PLAT-6-estado-participante.md) | Habilitar, deshabilitar y bloquear el canje de un participante | Operador | participantes-membresias · `changeParticipantStatus`, `changeRedemptionStatus`, `createParticipantStatusBatch`, `getParticipantStatusBatchStatus` | Participante activo o inactivo; el inactivo no recibe token ni canjea (-2) | Bim tiene dos estados; la plataforma, cuatro y un bloqueo de canje aparte | — | PLAT-5 |
| [PLAT-7](PLAT-7-acreditar-puntos.md) ★ célula 2 | Acreditar puntos por un hecho de negocio | Operador (`ADM`, `SAAS`); integrador por el Gateway (`createExternalAccrual`, PLAT-19) | core-puntos · `createAccrual` | «Suma puntos»: cada evento del datalake suma; un `transactionId` repetido no suma; la respuesta trae el saldo | Puntos por código de evento (P-E12); vencimiento por evento (PLAT-11); nivel en la respuesta (PLAT-12); el `transactionId` de Bim frente a una `Idempotency-Key` UUID (REPETIDO frente a 200 o 409); `origin` sólo admite `CARGA_MANUAL` y la acreditación externa no lleva origen; `balanceAfter` es opcional; cómo sabe core-puntos el estado del participante (P-E22) | — | PLAT-5 |
| [PLAT-8](PLAT-8-acreditar-lote.md) | Acreditar puntos en lote por archivo | Operador (`ADM`, `SAAS`); la API externa no tiene lote (I-04) | core-puntos · `createBulkAccrual`, `getBulkAccrualStatus` | Hasta 10 000 eventos por envío, con el resultado de cada uno | Bim envía JSON y espera la respuesta; la plataforma, archivo y lote asíncrono (C-E08, C-E13) | — | PLAT-7 |
| [PLAT-9](PLAT-9-saldo.md) | Consultar el saldo del participante | Aplicación cliente, integrador | core-puntos · `getBalance`; api-gateway · `getExternalBalance` (la respuesta, aquí; el acceso del cliente, los scopes y el 429, en PLAT-19) | «Los puntos vigentes del participante definen su nivel» | Qué es «vigente» frente a `available` | — | PLAT-7 |
| [PLAT-10](PLAT-10-movimientos.md) | Consultar los movimientos del participante | Aplicación cliente, integrador | core-puntos · `listMovements`; api-gateway · `listExternalMovements` (igual que PLAT-9) | Movimientos de puntos del participante (módulo `participante` de la Api) | Código de evento y vencimiento por movimiento; paginación (C-E07); zona de los filtros de fecha (C-E11, P-E21) | — | PLAT-7 |
| [PLAT-11](PLAT-11-vencimiento.md) | Vencer los puntos según la política del programa | Scheduler, operador | core-puntos · `getExpirationPolicy`, `updateExpirationPolicy`, `createJobRun` (`POINTS_EXPIRATION`), `listJobRuns`, `getJobRun` | Los puntos vencen en la `expirationDate` del evento o en `date` + días de vigencia configurados | Política por programa frente a vencimiento por evento (C-E05, P-E07) | — | PLAT-7 |
| [PLAT-12](PLAT-12-nivel-participante.md) | Calcular el nivel del participante por sus puntos vigentes | Aplicación cliente, scheduler | **sin contrato** · propuesta: ADR-021 y operación nueva | El nivel es el rango (mínimo, máximo, orden, imagen) que contiene los puntos vigentes; se recalcula al acreditar, al canjear y cada noche a las 00:05, una sola vez aunque haya réplicas; queda historial; el Admin lo recalcula a pedido | Todo, incluido quién mantiene los niveles: hoy el tier es el catálogo y se asigna a mano (C-E03) | ADR-018 (choca) | PLAT-9, PLAT-11 |
| [PLAT-13](PLAT-13-canje-puntos.md) | Registrar y revertir un canje de puntos | Orquestador del canje; operador (`reverseRedemption` y `listRedemptions` son sólo de admin) | core-puntos · `createRedemption`, `getRedemption`, `listRedemptions` (JSON; el Excel y `discountId`, en PLAT-20), `reverseRedemption`, `getRedemptionItems` | Canjear un beneficio con sus validaciones en orden (-1…-8) | El beneficio de Bim no cuesta puntos (C-E04, C-E14); varias validaciones viven en otras historias (PLAT-6, PLAT-12, PLAT-15, PLAT-16, PLAT-18) | — | PLAT-9, PLAT-15 |
| [PLAT-14](PLAT-14-catalogo-beneficios.md) | Mantener marcas, categorías y beneficios del catálogo | Operador | core-catalogo · tags `brands`, `categories`, `products`, `discounts`; `uploadAsset` | Marcas con locales por departamento, categorías y beneficios con tipo, forma de canje, nivel mínimo, campaña, vigencia del cupón y subvención | Locales; los atributos del beneficio; si el beneficio es `Product` o `Discount` (P-E16); stock -1 y precio en puntos (C-E14); duplicados con 422 (I-01) | ADR-003, ADR-006, ADR-018 | PLAT-3 |
| [PLAT-15](PLAT-15-stock-frecuencia.md) ★ célula 3 | Controlar el stock y la frecuencia de canje de un beneficio | Orquestador del canje (`decrementStock`, `restoreStock`: `SRV`); operador (`updateStock`); aplicación cliente (`getAvailability`) | core-catalogo · `getAvailability`, `decrementStock`, `restoreStock`, `updateStock` | Queda stock (-3) y no se superó la frecuencia por participante (-4); los canjes simultáneos se validan uno tras otro | Stock -1 «sin límite» (C-E14); qué es el stock (C-E19); quién orquesta (I-05) | ADR-002, ADR-003 | PLAT-14 |
| [PLAT-16](PLAT-16-destacados-contenido.md) | Destacar beneficios y publicar banners, pop-ups y preguntas frecuentes | Operador; la aplicación cliente los lee | core-catalogo · tags `merchandising` (destacados), `banners`, `content` (FAQs) | Destacados con sus usuarios habilitados; banners, pop-ups y preguntas frecuentes | Usuarios por destacado (los segmentos van por criterios, sin carga de miembros, y no tienen historia: §1); vocabulario (C-E16); escrituras sin `X-UIRequest` (I-02); dónde viven (I-03) | ADR-006, ADR-018 | PLAT-14 |
| [PLAT-17](PLAT-17-carga-catalogo.md) | Cargar el catálogo en lote | Operador | core-catalogo · `bulkUpsertProducts`, `getBulkProductsStatus`, `createAssetBatch`, `getAssetBatchStatus` | Ocho formatos Excel, filas con error descargables, imágenes en zip sin SVG | Límites y formatos (C-E13); sin clave de actualización, `sku` inexistente y plantilla ausente (I-13) | ADR-007 (pendiente) | PLAT-14 |
| [PLAT-18](PLAT-18-cupon-consumo.md) | Emitir el cupón de un canje y registrar su consumo en el local | Aplicación cliente, integrador (validador en tienda) | **sin contrato** · propuesta: ADR-022 (qué Core es dueño), contrato nuevo, operación externa en api-gateway, scope nuevo y regla en `gen-gateway-rutas.py` | Cupón con código (precarga, reutilizable o generado) y QR; estados; consumo con descuento, tope, oferta, subvención y redondeo; un solo consumo por cupón | Todo; además «cupón» ya significa otra cosa en la plataforma (C-E16) y el QR se pide sin autenticación (C-E17) | — | PLAT-13, PLAT-15 |
| [PLAT-19](PLAT-19-integradores-gateway.md) | Dar acceso a los integradores externos de una aplicación cliente | Integrador externo | api-gateway · las 6 operaciones (`points`, `catalog`): acceso, scopes, 429 | Emisión del token del participante, eventos del datalake, consumo y reporte de ValidCode, exportaciones al datalake | Token pedido por un tercero (P-E20), exportaciones por fecha, consumo (PLAT-18); credenciales (C-E09) | ADR-004, ADR-013, ADR-016 | PLAT-7, PLAT-9, PLAT-10 |
| [PLAT-20](PLAT-20-reportes.md) | Sacar los reportes del programa | Operador (en Admin SaaS, también `ANALYST`) | core-puntos · `reportMovements`, `reportAccountStatements`, `reportRedeemedProducts`, `listRedemptions` (`format=xlsx`, `discountId`); core-catalogo · `reportProductVisits`, `reportCategoryVisits`; core-programa · `reportVisits`, `reportVisitSummary` | Seis reportes con listado y Excel; gráfico de visitas por fecha; sin documento ni nombres | Favoritos (P-E19), subvencionados y consumos (PLAT-18); qué es una visita (C-E15); datos personales (C-E18); eventos de visitas sin schema (I-12) | ADR-020 | PLAT-13, PLAT-18 |

**Por qué estas tres de arranque.** Cada una cabe entera en un contrato que ya existe (no necesita ADR), tiene
reglas que se prueban con fronteras y negativos (patrón del dominio, idempotencia, stock y frecuencia) y vive en un
Core distinto: `cores/core-programa/`, `cores/core-puntos/` y `cores/core-catalogo/`. PLAT-12 y PLAT-18 son las
historias que empiezan por una ADR y un cambio de contrato: sirven para la revisión de diseño (sesión 04).

## 5. Conflictos de la aplicación de referencia con la plataforma

Valen para varias historias; cada alcance cita los suyos. Lo que fija una ADR o un contrato manda; lo que se quiera
cambiar va en una ADR nueva.

| # | Conflicto | Bim hoy (referencia) | Plataforma (ADR y contratos) | Historias |
|---|---|---|---|---|
| C-E01 | Stack de los Cores | Spring Boot 4.1.2 y Spring Modulith («Stack y versiones») | Quarkus con stubs JAX-RS (`contratos/README.md`, `contract-testing.md`, `info` de los contratos); el portal generado del 13/11 aún decía Spring Boot (I-11). El piloto construye en Spring Boot 4.1 (decisión del 17/11/2026) | Todas las que tienen código |
| C-E02 | Identificación del participante | Por su usuario (`userId`, `username`) | `prt_…`; documento + programa como llave (participantes-membresias, api-gateway) | PLAT-5, PLAT-7, PLAT-19 |
| C-E03 | Nivel | Rango de puntos vigentes, automático, con historial | El catálogo es el tier y se cambia a mano (`changeParticipantCatalog`, ADR-018) | PLAT-12 |
| C-E04 | Canje | El nivel habilita el beneficio; no dice que gaste puntos | `createRedemption` debita puntos | PLAT-13 |
| C-E05 | Vencimiento | Por evento: `expirationDate` o `date` + días configurados | Política por programa: `FIXED_DATE`, `ROLLING_MONTHS` o `NONE` | PLAT-7, PLAT-11 |
| C-E06 | Errores | `code` y `message`; códigos -1…-8; canje rechazado → 409 | RFC 9457 con `type`; 422 para reglas de negocio (T-02) | PLAT-13, PLAT-15, PLAT-18 |
| C-E07 | Paginación | `page` desde 1; `results` de 1 a 1000 (10 por defecto) | `page` desde 0; `size` de 1 a 100 (20 por defecto) (T-04) | Listados |
| C-E08 | Envío masivo | Hasta 10 000 eventos en JSON, respuesta por evento | Archivo `multipart/form-data` → 202 + `batchId`; nunca filas JSON (`API-STYLE-GUIDE.md`) | PLAT-8 |
| C-E09 | Integradores | Usuario Basic con un rol por ruta | `client_credentials` vinculado a un programa, con scopes (ADR-004) | PLAT-19 |
| C-E10 | Ingreso de operadores | Usuario + OTP por correo, o Microsoft | Internos con Entra ID (ADR-012); externos con invitación y TOTP: «para admins NO basta OTP por correo» (ADR-020) | PLAT-4 |
| C-E11 | Fechas | Se graban en hora de Lima | Instantes `date-time` con zona; fechas contables en `date`; la zona de los filtros por fecha no está escrita (P-E21) | Todas |
| C-E12 | Roles de operadores | Roles libres; cada rol da menús y cada menú, URL; nadie se modifica a sí mismo | Tres roles fijos; un `OWNER` puede modificarse a sí mismo (`updateCompanyUser`, ADR-020) | PLAT-4 |
| C-E13 | Cargas | Excel de hasta 20 MB, validación al momento, filas con error durante 120 minutos | Lotes asíncronos; ~10 000 filas / 10 MB por Excel; comprimido de imágenes aparte | PLAT-8, PLAT-17 |
| C-E14 | Stock y precio del beneficio | Stock -1 = sin límite; el beneficio no tiene precio en puntos | `stock` entero sin «ilimitado»; `Product.points` obligatorio | PLAT-13, PLAT-14, PLAT-15 |
| C-E15 | Visitas | Cada consulta de una categoría, marca, beneficio o destacado, por dispositivo | Sesiones web (`web.visit.v1`) y productos o categorías vistos (`catalog.product.viewed.v1`) | PLAT-20 |
| C-E16 | Vocabulario | «Promociones» son los destacados; «cupón» es lo que recibe quien canjea; en el datalake, `redemptions` son los consumos | `promoted-products` rebaja el precio en puntos; «cupón» es el código de descuento del checkout (`Discount.code`); «redemption» es el canje | PLAT-16, PLAT-18, PLAT-19 |
| C-E17 | QR sin autenticación | La imagen del QR se pide sin autenticación | El Gateway es la única entrada y todo pasa por un consumidor autenticado (ADR-004) | PLAT-18 |
| C-E18 | Datos personales en reportes | Los reportes no muestran documento ni nombres: el participante aparece por su usuario | `reportAccountStatements` exige `documentType` y `documentNumber` y trae `fullName` (`AccountStatement`) | PLAT-20 |
| C-E19 | Qué es el stock | Se cuenta contra los cupones activos y consumidos: un cupón vencido o anulado libera su unidad solo | Un contador que sólo sube con `restoreStock` o `updateStock` | PLAT-15 |
| C-E20 | Dominios | Un solo programa con web y app que conservan «mismas URL» (`/BimBeneficiosApi`) | Un dominio por programa, resuelto por el Gateway; el dominio propio del cliente sigue pendiente (ADR-012) | PLAT-2, PLAT-3 |

## 6. Inconsistencias de los contratos

Los contratos o sus guías se contradicen entre sí. No se resuelven en el código ni eligiendo en silencio: van a una
pregunta o a un PR del contrato.

| # | Inconsistencia | Dónde | Historias |
|---|---|---|---|
| I-01 | Un duplicado da 422 en `createBrand` y `updateBrand` y 409 en `createCategory`; T-02 dice 409 | core-catalogo | PLAT-14 |
| I-02 | Operaciones con tenant que no declaran `X-UIRequest` sin estar exentas: en core-catalogo, las escrituras de banners y FAQs, `createTerm`, branding, módulos, fuentes y plantillas de mailing; en core-programa, `companies`, `company-users` y `settings` (el `info` sólo exime el dominio y la Consola) | core-catalogo, core-programa | PLAT-4, PLAT-16 |
| I-03 | El `info` de core-programa cuenta `listBanners`, `listFaqs` y `listTerms` como suyas y `admin-cobertura.html` documenta banners, FAQs, TyC, branding y módulos bajo `/programs/{programId}/…`; desde ADR-018 viven en core-catalogo. Las descripciones de `createProgram` y `getProgram` también hablan de branding y módulos | core-programa, `contratos/portal/guias/admin-cobertura.html` | PLAT-3, PLAT-16 |
| I-04 | `gateway-autorizacion.html` da al cliente externo «Acumulación (individual y batch)», pero api-gateway no tiene lote y `TAG_RULES` da `accruals` sólo a `ADM` y `SAAS` | `gateway-autorizacion.html`, `gen-gateway-rutas.py`, api-gateway | PLAT-8, PLAT-19 |
| I-05 | Quién llama a `decrementStock` y `restoreStock`: core-catalogo dice el orquestador del canje (o el Core de Puntos), `createRedemption` dice el flujo de checkout y `gateway-autorizacion.html`, sólo el Core de Puntos | core-catalogo, core-puntos, `gateway-autorizacion.html` | PLAT-13, PLAT-15 |
| I-06 | Quién emite el JWT de servicio: `uirequest.html` dice «Bearer de Keycloak (usuario o servicio)»; `internalAuth`, «emitido/propagado por el Gateway» | `uirequest.html`, `securitySchemes` de los Cores | PLAT-2 y todas |
| I-07 | `createProgram` acepta `ownerCompanyId`, pero `createCompany` necesita un programa que ya exista y nada fija el dueño después | core-programa | PLAT-3, PLAT-4 |
| I-08 | El canal `JOB` está en el enum `Channel` de core-puntos, pero no en `UIRequestClaims.channel`; tampoco hay un canal de servicio | core-puntos, api-gateway | PLAT-11, PLAT-12, PLAT-15 |
| I-09 | Casi ningún error tiene su `type`; no está escrito qué responde un `X-UIRequest` no válido; 413 no está en la lista de códigos de `convenciones.html`; el `Forbidden` común de core-programa sólo habla de scope | Todos los contratos | Todas |
| I-10 | `contratos/adrs/README.md` sólo indexa hasta ADR-016, y el estado que da a ADR-005 y ADR-009 no es el de sus ficheros | `contratos/adrs/` | — |
| I-11 | El portal generado (`contratos/portal/{api}.html`, del 13/11) es anterior a los contratos (17/11) y no los refleja: regenéralo antes de usarlo | `contratos/portal/` | — |
| I-12 | Los eventos Kafka (`catalog.updated.v1`, `participant.registered.v1`, `web.visit.v1`, `catalog.product.viewed.v1`…) no tienen schema en los contratos | Todos los contratos | PLAT-5, PLAT-14, PLAT-20 |
| I-13 | La carga de productos es «alta/actualización» sin columna que identifique el producto; las imágenes se asocian por `sku`, que `Product` no tiene; la plantilla que «se publica en el portal» no está | core-catalogo | PLAT-17 |

## 7. Preguntas abiertas de la épica

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|---|---|---|---|
| P-E01 | C-E01: ¿los Cores se construyen en Spring Boot (el piloto) o en Quarkus (los contratos)? Si es Spring Boot, ¿se actualizan `contratos/README.md`, `contract-testing.md` y el `info` de los contratos? | Arquitectura | 2026-11-24 | Para la formación, Spring Boot 4.1 (17/11/2026); falta la decisión de plataforma |
| P-E02 | C-E02: ¿cómo se relaciona el usuario de la aplicación cliente con el documento y el `prt_` de la plataforma? | Negocio | 2026-11-24 | — |
| P-E03 | C-E03: ¿el nivel es un concepto nuevo de la plataforma (ADR-021, ¿en core-puntos?) o se modela con el tier de ADR-018? | Arquitectura | 2026-11-24 | — |
| P-E04 | C-E04, C-E14: ¿canjear un beneficio de la aplicación cliente gasta puntos? Si no, ¿qué `points` lleva el producto? ¿Cómo se representa un stock sin límite? | Negocio | 2026-11-24 | — |
| P-E05 | ¿La aplicación cliente adapta sus canales al contrato de la plataforma (C-E06, C-E07) o una pieza intermedia lo traduce? Si es el Gateway o un BFF, ¿hace falta una ADR que matice ADR-004? | Arquitectura | 2026-11-24 | — |
| P-E06 | C-E10, C-E12: ¿los operadores de la aplicación cliente son ejecutivos de Promotick (ADR-012) o admins externos del tenant (ADR-020)? | Jefe de proyecto | 2026-11-24 | — |
| P-E07 | C-E05: ¿la plataforma admite vencimiento por acreditación (fecha propia o días desde la fecha del hecho) además de la política del programa? | Negocio | 2026-11-24 | — |
| P-E08 | PLAT-18: ¿qué Core es dueño del cupón de canje y de su consumo, o es un Core nuevo? ¿Cómo se llama el recurso para no chocar con `Discount.code`? | Arquitectura | 2026-11-24 | — |
| P-E09 | ¿Cuál es la definición de hecho del alcance? No está en el repositorio | Jefe de proyecto | 2026-11-24 | — |
| P-E10 | ¿Qué claves de Jira tienen la épica y las historias? | Jefe de proyecto | 2026-11-24 | — |
| P-E11 | ¿Qué historias entran en la primera entrega, además de las tres de arranque? | Jefe de proyecto | 2026-11-24 | — |
| P-E12 | La plataforma no tiene «puntos por código de evento» (el catálogo de eventos de Bim). ¿Lo resuelve la aplicación cliente antes de acreditar o es una capacidad del Core de Puntos? | Negocio | 2026-11-24 | — |
| P-E13 | La definición de «hecho» acordada pide `npm test` y e2e; esta rama no tiene frontend ni e2e. ¿Basta con `./mvnw test` de cada Core y el lint de los contratos? | Jefe de proyecto | 2026-11-24 | — |
| P-E14 | I-09: una decisión común para todos los Cores: el catálogo de `type` de error (`https://apis.promotick.com/problems/…`), el código de un `X-UIRequest` no válido (las historias suponen 401) y si una violación del schema es 400 o 422. ¿Va en un PR a `API-STYLE-GUIDE.md`? | Arquitectura | 2026-11-24 | — |
| P-E15 | ¿Qué operaciones de «Sin historia todavía» (§1) entran en la épica? | Jefe de proyecto | 2026-11-24 | — |
| P-E16 | ¿El beneficio de la aplicación cliente es un `Product` o un `Discount`? El stock y la frecuencia sólo existen en `Product` | Negocio y arquitectura | 2026-11-24 | — |
| P-E17 | I-05: ¿quién orquesta el canje y llama a `decrementStock` y `restoreStock`, y con qué identidad (no hay canal de servicio en `UIRequestClaims`, I-08)? | Arquitectura | 2026-11-24 | — |
| P-E18 | C-E19: ¿el stock es un contador o se deriva de los cupones vivos? ¿`updateStock` fija lo que queda o el total? | Negocio | 2026-11-24 | — |
| P-E19 | Bim tiene un reporte de beneficios favoritos, pero ni su Api ni la plataforma registran favoritos. ¿Existen? | Negocio | 2026-11-24 | — |
| P-E20 | Bim emite el token del participante a pedido de un integrador (`POST /auth/token`). ¿Lo da la plataforma (ADR nueva) o lo resuelve la aplicación cliente? | Arquitectura | 2026-11-24 | — |
| P-E21 | C-E11: ¿en qué zona horaria se interpretan los filtros por fecha y el «hoy» de los reportes y las corridas? | Arquitectura | 2026-11-24 | — |
| P-E22 | ¿Cómo sabe un Core el estado de un participante (core-puntos al acreditar o canjear)? El `X-UIRequest` no lo lleva y el único evento de participantes es `participant.registered.v1` | Arquitectura | 2026-11-24 | — |
| P-E23 | Las specs de las tres historias de arranque proponen soluciones distintas para lo mismo: el `type` de los errores (P-E14), dónde se valida el `X-UIRequest` (filtro o `HandlerInterceptor`), el orden de las comprobaciones (403/404 antes o después de la idempotencia) y el ámbito y la retención de la `Idempotency-Key`. ¿Cuál se adopta para los tres Cores? | Arquitectura | 2026-11-24 | — |
