# Glosario de términos de negocio · Plataforma Core de Puntos

**Estado:** borrador. La IA lo propone y una persona lo revisa y aprueba (`../../../claude-promotick/base/CLAUDE.md`).
**Fecha:** 2026-11-19.
**Fuentes, por orden** (las de la épica): las ADR (`adrs/`), los contratos (`apis/{api}/v0.1.0/openapi.yaml`),
`API-STYLE-GUIDE.md` y las guías del portal (`portal/guias/`), la épica y los alcances (`docs/alcance/`) y, al final,
la aplicación cliente de referencia (`docs/referencia/bim-beneficios-arquitectura-v2.html`). Si dos fuentes no
coinciden, manda la primera y la diferencia se apunta (§9 y §10).

## Cómo se usa

- Cada entrada da el término en español, cómo se llama en los contratos (en `código`, con el prefijo de su id
  cuando lo tiene), su definición y de dónde sale. «Contrato core-puntos» es `apis/core-puntos/v0.1.0/openapi.yaml`;
  «épica» es `docs/alcance/PLAT-1-epica.md`.
- Los términos de la aplicación de referencia (Bim Beneficios) que significan otra cosa en la plataforma, o que la
  plataforma no tiene, están en §9. Lo que ninguna fuente define está en §10: no se inventa, se pregunta.
- Las siglas y los códigos de la documentación (CA-xx, P-Exx, S-xx, los prefijos de los ids…) están en
  [siglas.md](siglas.md).
- Este glosario no sustituye a las fuentes: si una ADR, un contrato o un alcance cambia un término, se actualiza aquí
  en el mismo pull request.

## Índice

1. Plataforma y programa
2. Personas, aplicaciones y canales
3. Participantes
4. Puntos
5. Canje
6. Catálogo y beneficios
7. Contenido y personalización
8. Reportes y analítica
9. Vocabulario de la aplicación de referencia
10. Pendiente de definir
11. Términos técnicos que aparecen en las reglas de negocio

---

## 1. Plataforma y programa

- **Aplicación cliente.** El backend de una web o app de puntos montada sobre la plataforma, que usa los Cores en
  lugar de tener su propia lógica de puntos, participantes y catálogo. Su web, su app y su Admin quedan fuera de la
  épica. *Fuente:* épica §0 y §3.
- **Aplicación de referencia.** La aplicación cliente que sirve de ejemplo para decidir qué tiene que poder hacer la
  plataforma: hoy, Bim Beneficios. Sus reglas no cambian una decisión ya tomada; si choca con una ADR o un contrato,
  es un conflicto de la épica (§9). *Fuente:* épica §0.
- **Catálogo por defecto** (`defaultCatalogId`). El catálogo (tier) que ve un visitante anónimo y el que se asigna a
  un participante nuevo si no se indica otro. *Fuente:* contrato core-programa, `Program`.
- **Cliente personalizado** (línea `BESPOKE`). Cliente con instancia dedicada de la Web de Puntos y su Admin: un
  despliegue por cliente, siempre con el mismo código base. Promotick configura su programa una vez. *Fuente:* ADR-014;
  contrato core-programa, `info` y `ProductLine`.
- **Configuración del programa** (`Setting`, tag `settings`). Pares clave/valor del programa. Las claves son tipadas
  (`STRING`, `EMAIL`, `BOOLEAN`, `INTEGER`) y las declara la plataforma con su valor por defecto; el administrador sólo
  asigna valores, nunca inventa claves. Ejemplo: `redemption.termsRequired`, que exige aceptar los términos vigentes
  antes de canjear. *Fuente:* contrato core-programa, `listSettings`; contrato participantes-membresias, tag
  `term-acceptances`.
- **Core.** Cada uno de los servicios internos de la plataforma, dueño único de una parte del negocio: Core de
  Programa (`core-programa`), Core de Participantes (`participantes-membresias`), Core de Puntos (`core-puntos`) y Core
  de Catálogo (`core-catalogo`). Ninguno se expone a internet: todos se alcanzan por el Gateway. *Fuente:* `info` de
  cada contrato; ADR-004.
- **Dominio** (`DomainConfig`, `ProgramByDomain`). La dirección web por la que se entra a un programa. Puede ser un
  subdominio que da Promotick (`SUBDOMAIN`) o un dominio propio del cliente (`CUSTOM`, con verificación DNS y todavía
  pendiente de habilitar). El Gateway resuelve a qué programa pertenece cada dominio antes de atender una petición.
  *Fuente:* contrato core-programa, `DomainConfig` y `getProgramByDomain`; ADR-012.
- **Empresa** (`Company`, `emp_`). Registro único de una organización en el programa. Una Empresa puede ser dueña de
  uno o varios programas y agrupar participantes (por membresías). El registro vive en el Core de Programa; el Core de
  Participantes sólo referencia sus ids. *Fuente:* ADR-005; contrato core-programa, tag `companies`.
- **Empresa dueña** (`ownerCompanyId`). La Empresa propietaria de un programa. Una Empresa puede tener N programas, y
  es la forma de dar experiencias con dominio y marca distintos. *Fuente:* contrato core-programa, `ProgramCreate`;
  ADR-017 y ADR-018.
- **Estado del programa** (`ProgramStatus`). `ACTIVE` (en servicio), `SUSPENDED` (suspendido: el Gateway lo rechaza en
  el borde) o `DECOMMISSIONED` (dado de baja). *Fuente:* contrato core-programa, `ProgramStatus` y `ProgramByDomain`.
- **Línea de producto** (`ProductLine`). `SAAS`: instancia compartida por varias empresas, alta en autoservicio desde
  la Consola. `BESPOKE`: cliente personalizado con instancia dedicada. El Core trata los dos igual; el campo sirve para
  reportes. *Fuente:* contrato core-programa, `ProductLine`; ADR-014.
- **Línea SaaS.** La Web SaaS de Puntos y el Admin SaaS, un único despliegue compartido por todas las empresas que se
  dan de alta en autoservicio. *Fuente:* ADR-014.
- **Plataforma Core de Puntos.** El producto de la épica PLAT-1: los Cores y el Gateway que definen las ADR y los
  contratos, para que una aplicación cliente se monte sobre ellos. El producto es la plataforma, no la aplicación
  cliente. *Fuente:* épica §0.
- **Programa** (`Program`, `prg_`). El registro de un cliente en la plataforma, con su dominio, su estado, su línea de
  producto, su Empresa dueña, su configuración y sus catálogos. Es el tenant: todo dato de negocio pertenece a un
  programa. *Fuente:* contrato core-programa, `info` y `Program`; ADR-018 («Programa = cáscara del tenant»).
- **Provisión** (`ProvisioningStatus`). Lo que pasa después del alta de un programa, sin bloquear la respuesta: crear su
  acceso en Keycloak, configurar el dominio y precargar la caché. Estados: `PROVISIONING`, `READY`, `FAILED`. No tiene
  historia en la épica. *Fuente:* contrato core-programa, `ProvisioningStatus`; épica §1.
- **Tenant** (`tenantId`). Cada cliente aislado en la plataforma; en la práctica, un programa. Los Cores nunca aceptan
  el tenant como parámetro libre: lo toman del contexto que firma el Gateway (`X-UIRequest`, §11). *Fuente:* épica T-01;
  contrato core-programa, `info`.

## 2. Personas, aplicaciones y canales

- **Admin de Puntos / Admin de Catálogo.** Los backoffice de un cliente personalizado, uno por despliegue. Entran sus
  administradores con Microsoft Entra ID. Canal `ADMIN`. *Fuente:* ADR-014; `portal/guias/gateway-autorizacion.html`.
- **Admin externo** (`CompanyUser`, `usr_ext_`). Persona de la Empresa cliente que administra su programa en el Admin
  SaaS. Entra por invitación, con cuenta local y segundo factor TOTP obligatorio. Estados: `INVITED`, `ACTIVE`,
  `DISABLED`. *Fuente:* ADR-020; contrato core-programa, `CompanyUser` y `CompanyUserStatus`.
- **Admin SaaS.** El backoffice de la línea SaaS, compartido por todas las empresas. Canal `ADMIN_SAAS`; dentro de él,
  la autorización depende además del rol del admin externo. *Fuente:* ADR-014 y ADR-020;
  `portal/guias/gateway-autorizacion.html`.
- **Canal** (`Channel`, `UIRequestClaims.channel`). Desde dónde llega una operación: `WEB` (Web de Puntos), `WEB_SAAS`
  (Web SaaS de Puntos), `ADMIN` (Admin de un cliente personalizado), `ADMIN_SAAS` (Admin SaaS), `CONSOLA` (Consola de
  Programas), `API_EXTERNA` (integrador externo) y, sólo en core-puntos, `JOB` (procesos programados). Queda en cada
  movimiento para auditoría y decide qué puede hacer cada consumidor. *Fuente:* contrato api-gateway,
  `UIRequestClaims`; contrato core-puntos, `Channel`.
- **Canal en la matriz del Gateway** (`WEB`, `ADM`, `SAAS`, `CON`, `SRV`). Las abreviaturas con las que la épica nombra
  qué consumidor llega a cada operación: participante, Admin de cliente personalizado, Admin SaaS, Consola y `SRV`, sólo
  servicio interno (el Gateway nunca la enruta). *Fuente:* épica T-08; `gen-gateway-rutas.py`.
- **Consola de Programas.** La aplicación interna con la que el equipo comercial de Promotick da de alta y opera los
  programas. Canal `CONSOLA`. *Fuente:* ADR-012; contrato core-programa, `info`.
- **Ejecutivo de Promotick** (`usr_int_`). Persona de Promotick que opera la Consola o los admins que gestiona Promotick.
  Entra con su cuenta corporativa de Microsoft Entra ID; no usa los roles del Admin SaaS. *Fuente:* ADR-012 y ADR-020.
- **Gateway** (api-gateway). La única superficie pública de la plataforma. Resuelve a qué programa pertenece cada
  petición, firma el contexto (`X-UIRequest`) y aplica la autorización por canal y rol antes de llegar a un Core.
  *Fuente:* ADR-004; contrato api-gateway, `info`.
- **Integrador externo** (cliente externo). Sistema de un tercero que llama a la API externa del Gateway con un acceso
  `client_credentials` vinculado a un solo programa y con permisos (scopes) `points:read`, `points:write` y
  `catalog:read`. Identifica al participante por su documento. Canal `API_EXTERNA`. *Fuente:* ADR-004; contrato
  api-gateway, `info`.
- **Invitación** (`UserInvitation`, `inv_`). El correo con el que se da acceso a un admin externo para que cree su
  contraseña y enrole su TOTP. Estados: `PENDING`, `ACCEPTED`, `REVOKED`, `EXPIRED`. *Fuente:* contrato core-programa,
  `InvitationStatus`; ADR-020.
- **Operador del programa.** Quien administra el programa desde un backoffice: un ejecutivo de Promotick o un admin
  externo de la Empresa. *Fuente:* épica §3.
- **Orquestador del canje.** El servicio interno que descuenta el stock antes de debitar los puntos y lo devuelve si el
  canje se revierte. Quién es exactamente está sin decidir (I-05, P-E17). *Fuente:* épica §3.
- **Rol del admin externo** (`CompanyUserRole`). `OWNER` (Propietario): todo lo operativo y la gestión de usuarios;
  siempre queda al menos uno activo. `OPERATOR` (Operador): participantes, cargas, catálogo, contenido y reportes.
  `ANALYST` (Analista): sólo lectura y reportes. *Fuente:* contrato core-programa, `CompanyUserRole`;
  `portal/guias/gateway-autorizacion.html`, «Roles del Admin SaaS».
- **Scheduler.** Los procesos programados de la plataforma (vencimiento, cierre de periodo, estados de cuenta), que
  actúan con el canal `JOB`. *Fuente:* contrato core-puntos, `createJobRun`; épica §3.
- **Self.** Que un participante sólo puede operar sobre sus propios datos: el Gateway impone su `participantId` y
  descarta el que venga en la petición. *Fuente:* `portal/guias/gateway-autorizacion.html`, «Matriz de autorización».
- **Visitante anónimo.** Quien navega la web de un programa sin haber iniciado sesión. Ve el catálogo por defecto.
  *Fuente:* contrato core-programa, `Program.defaultCatalogId` y `Visit`.
- **Web de Puntos / Web SaaS de Puntos.** Las webs donde el participante consulta sus puntos y canjea: la de un cliente
  personalizado (canal `WEB`) y la compartida de la línea SaaS (canal `WEB_SAAS`). *Fuente:* ADR-014;
  `portal/guias/gateway-autorizacion.html`.

## 3. Participantes

- **Aceptación de términos y condiciones** (`TermAcceptance`, `tac_`). La prueba de que un participante aceptó una
  versión concreta de los términos y condiciones, con fecha, canal, IP y navegador. Nunca se edita ni se borra.
  *Fuente:* contrato participantes-membresias, tag `term-acceptances`.
- **Aprobación de un participante** (`approveParticipant`). Activar a un participante que estaba `PENDING_ACTIVATION`;
  dispara la bienvenida. Sin historia en la épica. *Fuente:* contrato participantes-membresias; épica §1.
- **Bloqueo de canje** (`redemptionEnabled`, `changeRedemptionStatus`). Impedir que un participante canjee sin tocar su
  acceso ni su estado general; se usa ante disputas o investigaciones. *Fuente:* contrato participantes-membresias,
  `Participant.redemptionEnabled`.
- **Campo dinámico** (`FieldDefinition`, `customFields`). Un dato del perfil que define el programa por catálogo, con su
  tipo (`TEXT`, `NUMBER`, `DATE`, `EMAIL`, `PHONE`, `SELECT`, `MULTI_SELECT`, `BOOLEAN`, `FILE`), si es obligatorio y
  quién lo puede editar (`PARTICIPANT`, `ADMIN`, `BOTH`). Nunca se borra: se archiva. Los campos `SELECT` y
  `MULTI_SELECT` tienen sus opciones (`FieldOption`), que también se archivan; los campos `FILE` guardan el id de un
  archivo adjunto (`ProfileFile`). *Fuente:* ADR-019; contrato participantes-membresias, `FieldDefinition`,
  `FieldOption` y tag `profile-files`.
- **Dirección de entrega** (`Address`). Donde el participante recibe los premios físicos que canjea; el distrito se
  indica con su ubigeo. *Fuente:* contrato participantes-membresias, `Address`.
- **Documento** (`documentType` + `documentNumber`). La identificación del participante en el negocio. El tipo siempre
  forma parte de la llave, porque un DNI y un RUC pueden coincidir en dígitos. Los integradores externos identifican
  al participante por su documento, no por su id. *Fuente:* contrato participantes-membresias, `info`; contrato
  api-gateway, `info`.
- **Esquema de perfil** (`ProfileSchema`). La definición de los campos dinámicos del perfil de un catálogo. De ella
  salen el formulario de la web, la validación y la plantilla Excel de carga. El núcleo de cinco campos (tipo y número
  de documento, nombre, apellido y correo) siempre existe y es obligatorio. *Fuente:* ADR-019; contrato
  participantes-membresias, `ProfileSchema`.
- **Estado del participante** (`ParticipantStatus`). `ACTIVE`, `PENDING_ACTIVATION`, `DISABLED` y `BLOCKED`. `DISABLED`
  deshabilita su acceso; qué efecto tienen `BLOCKED` y `PENDING_ACTIVATION` en el acceso y en la acreditación está
  pendiente (§10). *Fuente:* contrato participantes-membresias, `ParticipantStatus`; `docs/alcance/PLAT-6-estado-participante.md`.
- **Identidad** (`identityId`). La credencial única de una persona en Keycloak, aunque participe en varios programas.
  Se distingue del perfil, que es uno por programa. *Fuente:* contrato participantes-membresias, `info`.
- **Membresía** (`Membership`). La pertenencia de un participante a una Empresa. Un participante puede pertenecer a
  varias Empresas y una Empresa agrupar a muchos participantes. *Fuente:* ADR-005; contrato participantes-membresias,
  tag `memberships`.
- **Mi perfil** (`getMyProfile`, `MyProfileUpdate`). Lo que el propio participante ve y edita de su perfil, también en
  su primer ingreso: sólo los campos que puede editar (`PARTICIPANT` o `BOTH`), su dirección de entrega y sus datos
  básicos. *Fuente:* contrato participantes-membresias, `MyProfileUpdate`; `portal/guias/gateway-autorizacion.html`.
- **Participante** (`Participant`, `prt_`). Persona que pertenece a un programa, acumula puntos y canjea. Actúa siempre a
  través de una aplicación cliente. Tiene un perfil por programa, con llave tipo y número de documento más programa, y
  está asignado a un solo catálogo (tier). *Fuente:* contrato participantes-membresias, `info` y `Participant`; épica §3.
- **Perfil completo** (`profileComplete`). Indicador que calcula el sistema: verdadero cuando están rellenos todos los
  campos obligatorios activos del esquema del catálogo del participante. Decide si debe completar sus datos en el
  primer ingreso. *Fuente:* contrato participantes-membresias, `Participant.profileComplete`; ADR-019.
- **Perfil de negocio.** Los datos personales, la segmentación y la pertenencia a programas y Empresas de un
  participante. Su dueño es el Core de Participantes; las credenciales y el inicio de sesión son de Keycloak. *Fuente:*
  contrato participantes-membresias, `info`.
- **Referido** (`Referral`, `ref_`). Persona que un participante recomienda (o que registra un administrador) para que
  el programa la contacte. Ciclo: `REGISTERED` → `CONTACTED` → `CONVERTED` o `DISCARDED`. Fuera de la épica y con reglas
  pendientes de validar (§10). *Fuente:* contrato participantes-membresias, tag `referrals`; épica §1.
- **Registro de participante** (`registerParticipant`). Dar de alta el perfil de un participante en un programa; si la
  persona ya existía en otro programa, conserva su credencial; si es nueva, recibe un enlace para crear su contraseña
  (`INVITE`) o una contraseña temporal (`TEMPORARY_PASSWORD`). Al confirmarse, se crea su cuenta de puntos. *Fuente:*
  contrato participantes-membresias, `info` y `ParticipantRegistration`; `docs/alcance/PLAT-5-registro-participante.md`.
- **Segmentación antigua** (`Segmentation`). Las dimensiones fijas (concesionario, distribuidor, tipo, subtipo) que se
  sustituyen por campos dinámicos `SELECT`. Los segmentos nunca se definen sobre ella. *Fuente:* contrato
  participantes-membresias, `Segmentation`; ADR-019.
- **Segmento** (`Segment`, `seg_`). Grupo de participantes definido por criterios (`SegmentCriteria`: campos
  dinámicos, catálogos y Empresas) para dirigirles banners y pop-ups. Dentro de un criterio basta con cumplir uno de sus
  valores; entre criterios distintos hay que cumplirlos todos. La pertenencia se calcula al consultarla; no hay carga de
  miembros por Excel. Sin historia en la épica. *Fuente:* contrato participantes-membresias, tag `segments`; épica §1.
- **Ubigeo** (`Ubigeo`). Código geográfico del INEI (departamento, provincia y distrito) que usan las direcciones. Es un
  maestro de la plataforma, compartido por todos los programas; ningún administrador lo edita. *Fuente:* contrato
  participantes-membresias, tag `geo`; `API-STYLE-GUIDE.md`.

## 4. Puntos

- **Acelerador** (`Accelerator`, `acc_`). Campaña que multiplica los puntos de una acumulación por un factor mayor que 1
  (2 = doble) durante su vigencia (`validFrom`, `validTo`) y en su alcance (`AcceleratorScope`: todas sus condiciones a
  la vez; vacío, todo el programa). Nunca se borra: se desactiva. Fuera de la épica. *Fuente:* contrato core-puntos, tag
  `accelerators`; épica §1.
- **Acreditación externa** (`createExternalAccrual`). La acreditación que hace un integrador externo por el Gateway.
  *Fuente:* contrato api-gateway; épica PLAT-7 y PLAT-19.
- **Acreditación o acumulación** (`Accrual`, `createAccrual`). Sumar puntos a un participante por un hecho de negocio.
  Hoy el único origen admitido es `CARGA_MANUAL`. La primera acreditación crea la cuenta si no existía. *Fuente:*
  contrato core-puntos, tag `accruals` y `AccrualRequest`; `docs/alcance/PLAT-7-acreditar-puntos.md`.
- **Carga masiva de puntos** (`createBulkAccrual`, `bat_`). Acreditar puntos en lote subiendo un archivo Excel o CSV de
  hasta unas 10.000 filas; se procesa en segundo plano y se consulta su avance. *Fuente:* contrato core-puntos;
  `docs/alcance/PLAT-8-acreditar-lote.md`.
- **Cierre de periodo** (`PERIOD_CLOSURE`). Uno de los procesos programados del Core de Puntos. El contrato no dice qué
  hace (§10) y no tiene historia en la épica. *Fuente:* contrato core-puntos, `JobType`; épica §1.
- **Cuenta de puntos.** El registro de los puntos de un participante en un programa. Es por programa, no por catálogo:
  cambiar de tier no afecta al saldo. Se crea al registrar al participante o con su primera acreditación. *Fuente:*
  contrato core-puntos, `info`; contrato participantes-membresias, `changeParticipantCatalog`.
- **Disponible** (`Balance.available`). Los puntos que un participante puede canjear ahora. Cómo se calcula exactamente
  frente a lo acreditado, canjeado, vencido y pendiente está por acordar entre PLAT-7 y PLAT-9. *Fuente:* contrato
  core-puntos, `Balance`; `docs/specs/acreditar-puntos/spec.md`, C-14.
- **Estado de cuenta** (`AccountStatement`). El saldo consolidado de un participante a una fecha de corte. Se envía a los
  participantes con el proceso `ACCOUNT_STATEMENTS` y se consulta como reporte. *Fuente:* contrato core-puntos,
  `AccountStatement` y `JobType`.
- **Fecha contable** (`effectiveDate`). La fecha del hecho que origina una acreditación; cuenta para calcular cuándo
  vencen esos puntos. *Fuente:* contrato core-puntos, `AccrualRequest`.
- **Fecha de corte** (`cutoffDate`). Hasta qué fecha evalúa un proceso programado: el vencimiento o el estado de
  cuenta. *Fuente:* contrato core-puntos, `JobRunRequest`.
- **Hecho de negocio / referencia** (`Reference`). La entidad del negocio que explica un movimiento: pedido (`ORDER`),
  factura (`INVOICE`), campaña (`CAMPAIGN`), capacitación (`TRAINING`), acción (`ACTION`) u otra (`OTHER`). *Fuente:*
  contrato core-puntos, `Reference`.
- **Libro de movimientos (ledger).** El registro de todos los movimientos de puntos. Es inmutable: nada se edita ni se
  borra; un error se corrige con un reverso y un movimiento nuevo. *Fuente:* contrato core-puntos, `reverseMovement`.
- **Movimiento** (`Movement`, `mov_`). Cada cambio en los puntos de un participante, con su tipo, sus puntos, su
  referencia, su canal y el saldo resultante. *Fuente:* contrato core-puntos, `Movement`.
- **Política de vencimiento** (`ExpirationPolicy`). Cómo vencen los puntos de un programa: `FIXED_DATE` (todo vence en
  una fecha fija anual), `ROLLING_MONTHS` (cada acumulación vence N meses después de su fecha contable) o `NONE` (no
  vencen), con sus recordatorios. *Fuente:* contrato core-puntos, `ExpirationPolicy`; `docs/alcance/PLAT-11-vencimiento.md`.
- **Proceso programado y corrida** (`JobType`, `JobRun`, `run_`). Los procesos periódicos del programa: cierre de
  periodo, vencimiento de puntos y envío de estados de cuenta. Los lanza el scheduler o, a mano, un operador; cada
  ejecución es una corrida (`QUEUED`, `RUNNING`, `COMPLETED`, `FAILED`). *Fuente:* contrato core-puntos, tag `jobs`.
- **Punto.** La unidad de valor del programa: el participante la acumula por hechos de negocio y la gasta al canjear.
  En las peticiones se envía siempre como entero positivo; el signo lo aplica el Core según el tipo de movimiento.
  *Fuente:* contrato core-puntos, `AccrualRequest` y `RedemptionRequest`.
- **Recordatorio de caducidad** (`reminders`). Los días de anticipación con que se avisa por correo de que unos puntos
  van a vencer. *Fuente:* contrato core-puntos, `ExpirationPolicy`.
- **Reverso de carga** (`REVERCION_CARGA`, `reverseMovement`). Retirar los puntos de una acreditación ya registrada, con
  su motivo. «Editar una venta» no existe: es un reverso más una acreditación nueva. Sin historia en la épica.
  *Fuente:* contrato core-puntos, `reverseMovement`; épica §1.
- **Saldo** (`Balance`). Los puntos de un participante en un programa; el dato principal es el disponible. *Fuente:*
  contrato core-puntos, tag `balance`; `docs/alcance/PLAT-9-saldo.md`.
- **Saldo resultante** (`balanceAfter`). El disponible del participante justo después de un movimiento. *Fuente:*
  contrato core-puntos, `Movement`.
- **Tipo de movimiento** (`MovementType`). `CARGA_MANUAL` (acreditación), `CANJE_NORMAL` y `CANJE_MANUAL` (débitos por
  canje), `ANULACION`, `VENCIMIENTO` (puntos vencidos), `REVERCION_CANJE` (devolución de un canje) y `REVERCION_CARGA`
  (retirada de una acreditación). Así se escriben en el contrato. `ANULACION` no tiene definición (§10). *Fuente:*
  contrato core-puntos, `MovementType`.
- **Vencimiento** (`VENCIMIENTO`, `POINTS_EXPIRATION`). La pérdida de puntos que llegan a su fecha según la política del
  programa; lo aplica un proceso programado. *Fuente:* contrato core-puntos, `JobType`; `docs/alcance/PLAT-11-vencimiento.md`.

## 5. Canje

- **Canje** (`Redemption`, `rdm_`). Debitar puntos a un participante a cambio de uno o varios productos. Es atómico y
  exige clave de idempotencia: un reintento nunca debita dos veces. Estados: `CONFIRMED` y `REVERSED`. *Fuente:*
  contrato core-puntos, `createRedemption` y `Redemption`; `docs/alcance/PLAT-13-canje-puntos.md`.
- **Canje externo** (`createExternalRedemption`). El canje que hace un integrador autorizado desde sus sistemas (por
  ejemplo, en una tienda física). *Fuente:* contrato api-gateway.
- **Débito masivo** (`createRedemptionBatch`). Descontar puntos en lote subiendo un Excel; cada fila genera un débito
  `CANJE_MANUAL`. Sin historia en la épica. *Fuente:* contrato core-puntos; épica §1.
- **Descuento aplicado** (`AppliedDiscount`). El descuento o cupón usado en un canje; los puntos del canje ya son netos,
  con el descuento restado. *Fuente:* contrato core-puntos, `AppliedDiscount` y `Redemption.points`.
- **Línea de canje** (`RedemptionItem`). Cada producto incluido en un canje. *Fuente:* contrato core-puntos,
  `RedemptionItem`.
- **Origen del canje** (`origin`). `CANJE_NORMAL` o `CANJE_MANUAL`. La diferencia exacta no está escrita (§10).
  *Fuente:* contrato core-puntos, `RedemptionRequest`.
- **Reverso de canje** (`REVERCION_CANJE`, `reverseRedemption`). Devolver al participante los puntos de un canje ya
  registrado; el stock se restaura. Las reglas (plazo, quién autoriza) están por validar con negocio (§10). *Fuente:*
  contrato core-puntos, `reverseRedemption`; épica §3.

## 6. Catálogo y beneficios

- **Activo** (asset, `ast_`). Imagen o PDF del catálogo, subido uno a uno o en lote (comprimido). *Fuente:* contrato
  core-catalogo, tag `assets`.
- **Beneficio.** En la plataforma, lo que el participante canjea: un producto o un descuento del catálogo. Cuál de los
  dos es el «beneficio» de la aplicación de referencia está sin decidir (P-E16, §9). *Fuente:* contrato core-catalogo,
  tag `discounts`; épica P-E16.
- **Cambio de catálogo** (`changeParticipantCatalog`). Mover a un participante a otro catálogo (tier) del mismo programa:
  desde ese momento ve la marca, los módulos y el surtido del nuevo. No afecta a su saldo. Sin historia en la épica.
  *Fuente:* contrato participantes-membresias; ADR-018.
- **Carga masiva de productos** (`bulkUpsertProducts`, `bat_`). Dar de alta o actualizar productos en lote con un Excel
  o CSV, procesado en segundo plano. *Fuente:* contrato core-catalogo; `docs/alcance/PLAT-17-carga-catalogo.md`.
- **Catálogo / tier** (`Catalog`, `cat_`). El surtido de productos de un programa y, a la vez, el tier del participante:
  cada participante está asignado a un catálogo, y el catálogo lleva su personalización (marca, módulos, banners,
  preguntas frecuentes, términos, mailings). Un programa puede tener varios. *Fuente:* ADR-018 (que reemplaza a
  ADR-017); contrato core-catalogo, `info`.
- **Categoría** (`Category`, `ctg_`). Agrupación de productos del catálogo, con jerarquía padre e hijo hasta la
  profundidad que fija el catálogo (`maxCategoryDepth`). *Fuente:* contrato core-catalogo, tag `categories`.
- **Código de cupón** (`Discount.code`). En la plataforma, el código que el participante escribe al canjear para aplicar
  un descuento. No es el cupón que recibe quien canjea en la aplicación de referencia (§9). *Fuente:* contrato
  core-catalogo, `Discount.code`; épica C-E16.
- **Descontar, restaurar y fijar stock** (`decrementStock`, `restoreStock`, `updateStock`). Restar unidades al canjear,
  devolverlas al revertir el canje y fijar el stock desde el backoffice (reposición). La comprobación definitiva de
  stock es la del descuento, nunca una lectura de caché. *Fuente:* contrato core-catalogo, tag `availability`; ADR-003.
- **Descuento** (`Discount`, `dsc_`). Beneficio canjeable del catálogo con su vigencia (`validFrom`, `validTo`), su
  costo en puntos y, opcionalmente, un código de cupón. *Fuente:* contrato core-catalogo, tag `discounts`.
- **Disponibilidad** (`Availability`). El stock de un producto, su estado y su regla de frecuencia; si se pregunta por un
  participante, también si ese participante puede canjearlo ahora (`canRedeem`). *Fuente:* contrato core-catalogo,
  `getAvailability`; `docs/alcance/PLAT-15-stock-frecuencia.md`.
- **Frecuencia de canje** (`RedemptionLimit`). Cuántas veces puede canjear un mismo participante un producto en un
  periodo (`maxPerParticipant` canjes cada `periodDays` días), si está activada (`enabled`). *Fuente:* contrato
  core-catalogo, `RedemptionLimit`.
- **Marca** (`Brand`, `brd_`). Maestro de marcas del tenant al que se refieren los productos. *Fuente:* contrato
  core-catalogo, tag `brands`.
- **Producto** (`Product`, `prd_`). Artículo canjeable del catálogo, con su precio en puntos (`points`), su precio
  regular (`regularPoints`), su marca, su categoría, su stock, su frecuencia y su estado (`ACTIVE`, `INACTIVE`).
  *Fuente:* contrato core-catalogo, tag `products`.
- **Producto destacado** (`featured-products`, tag `merchandising`). Producto que el operador pone en la lista ordenada
  que la web muestra en el inicio. *Fuente:* contrato core-catalogo, `listFeaturedProducts`; `docs/alcance/PLAT-16-destacados-contenido.md`.
- **Producto en promoción** (`promoted-products`). Producto con su precio en puntos rebajado (`points` por debajo de
  `regularPoints`). No es lo que la aplicación de referencia llama «Promociones» (§9). Ninguna historia lo usa.
  *Fuente:* contrato core-catalogo, `listPromotedProducts`; épica C-E16.
- **Stock** (`stock`). Las unidades de un producto que quedan para canjear: un entero que baja al canjear y sube al
  devolver o reponer. No admite «sin límite» (§9). *Fuente:* contrato core-catalogo, tag `availability`; épica C-E14 y
  C-E19.

## 7. Contenido y personalización

- **Banner** (`Banner`, `bnr_`). Pieza gráfica del catálogo en una de tres ubicaciones: `HOME` (carrusel del inicio),
  `FLOATING` (flotante) o `POPUP` (pop-up de entrada), con orden, vigencia y, si hace falta, segmentos a los que se
  dirige. *Fuente:* contrato core-catalogo, tag `banners`; `docs/alcance/PLAT-16-destacados-contenido.md`.
- **Branding** (`BrandingTheme`). La identidad visual de un catálogo (tier): logo, logo del pie, favicon, tipografía y
  colores. *Fuente:* ADR-018; contrato core-catalogo, tag `branding`.
- **Módulos** (`ModuleFlags`). Las secciones de la web habilitadas para los participantes de un catálogo (por ejemplo,
  referidos). *Fuente:* contrato core-catalogo, tag `modules`.
- **Plantilla de mailing** (`MailTemplate`). El correo que la plataforma envía al participante en cada uno de sus 12
  tipos (bienvenida, código de un solo uso, restablecer la contraseña, puntos acreditados, canjeados, canje revertido,
  puntos por vencer, vencidos, estado de cuenta, cumpleaños, festividad e invitación de referido). Puede ser la
  estándar con la marca del catálogo (`DEFAULT`) o un HTML propio (`CUSTOM`). *Fuente:* contrato core-catalogo,
  `MailTemplateType` y `MailTemplateSummary`. La guía del portal habla de 13 (§10).
- **Pregunta frecuente** (`Faq`, `faq_`). Contenido editable del catálogo, exportable a Excel. *Fuente:* contrato
  core-catalogo, tag `content`.
- **Términos y condiciones** (`Term`, `trm_`). Las condiciones que el participante acepta. Cada versión es inmutable:
  corregirlas es publicar otra, y la anterior pasa a `SUPERSEDED`. *Fuente:* contrato core-catalogo, `createTerm`.

## 8. Reportes y analítica

- **Productos canjeados** (`RedeemedProductAggregate`). Cuántas veces se canjeó cada producto en un periodo. *Fuente:*
  contrato core-puntos, tag `reports`.
- **Reporte.** Vista administrativa de los datos del programa, en listado y en Excel (`format=xlsx`): movimientos,
  estados de cuenta, productos canjeados, canjes, visitas a productos y categorías, y visitas a la web. *Fuente:*
  contratos core-puntos, core-catalogo y core-programa, tags `reports` y `analytics`;
  `docs/alcance/PLAT-20-reportes.md`.
- **Resumen de visitas** (`VisitSummary`). La serie de visitas del programa por día, semana (empieza el lunes) o mes
  (`VisitGranularity`), que alimenta el gráfico de inicio del backoffice. *Fuente:* contrato core-programa,
  `VisitSummary`.
- **Visita** (`Visit`). Una entrada a la web del programa, con su sesión, su dominio y su canal (`WEB` o `MOBILE_WEB`);
  sin participante si el visitante es anónimo. *Fuente:* contrato core-programa, `Visit`.
- **Visita a producto o categoría** (`ProductVisitAggregate`, `CategoryVisitAggregate`). Cuántas veces se vio un
  producto o una categoría en un periodo y por cuántos participantes distintos. *Fuente:* contrato core-catalogo, tag
  `reports`.
- **Visitante único** (`uniqueVisitors`, `totalUniqueVisitors`). Personas distintas que visitaron en un periodo; el
  total de un periodo no es la suma de sus días. *Fuente:* contrato core-programa, `VisitSummary`.

## 9. Vocabulario de la aplicación de referencia

Términos de Bim Beneficios que la plataforma no tiene o que significan otra cosa. Manda la plataforma; cambiarla
exige una ADR nueva o un cambio de contrato, nunca adaptarla en silencio (épica §0). Las claves C-E y P-E son los
conflictos y las preguntas de la épica (§5 y §7).

| En Bim | Qué significa allí | En la plataforma | Conflicto o pregunta |
|---|---|---|---|
| Beneficio | Lo que el participante canjea; lo habilita su nivel y no dice que gaste puntos | Un producto (`Product`) o un descuento (`Discount`) que sí cuesta puntos | C-E04, C-E14, P-E04, P-E16 |
| Promociones | Los destacados, con los usuarios que pueden canjearlos | Destacados (`featured-products`); «promoción» es un precio rebajado (`promoted-products`) | C-E16 |
| Cupón | Lo que recibe quien canjea: código, QR, vigencia y estado | El código de descuento del checkout (`Discount.code`); el cupón de canje no existe | C-E16, P-E08, PLAT-18 |
| Consumo | El uso del cupón en el local, con su compra, descuento y monto final | No existe | PLAT-18 |
| Redemptions (datalake) | Los consumos de cupones | «Redemption» es el canje (débito de puntos) | C-E16 |
| Nivel | El rango de puntos vigentes en que está el participante, con historial | No existe; el tier es el catálogo y se asigna a mano | C-E03, P-E03, PLAT-12 |
| Puntos vigentes | Los puntos que cuentan para el nivel, calculados en el momento | El disponible (`available`), que resta lo canjeado | PLAT-9 P-01 |
| Evento / código de evento | Un hecho del datalake que suma los puntos que fija su código | El llamador envía los puntos; no hay catálogo de eventos | P-E12 |
| `transactionId` | Identificador del evento: repetido, no suma aunque cambien los datos | Clave de idempotencia: mismo cuerpo, 200; otro cuerpo, 409 | PLAT-7 C-03 |
| Usuario (`userId`) | La identificación del participante | Documento (tipo y número) y `prt_` | C-E02, P-E02 |
| Activo / inactivo | Los dos estados del participante | Cuatro estados y un bloqueo de canje aparte | PLAT-6 |
| Local | Punto de venta de una marca, por departamento | No existe | PLAT-14 P-01 |
| Subvención | La parte del descuento que paga la marca frente a la aplicación cliente | No existe | PLAT-14, PLAT-18 |
| Tipo de beneficio (porcentaje con tope, oferta, sólo texto) | Cómo se calcula el descuento en el local | No existe en `Product` ni en `Discount` | PLAT-14 P-02, PLAT-18 |
| Código de precarga, reutilizable o generado | De dónde sale el código del cupón | No existe | PLAT-18 |
| Stock -1 | Stock sin límite | El stock es un entero sin «ilimitado» | C-E14, P-E04 |
| Stock | Se cuenta contra los cupones activos y consumidos | Contador que sólo sube al restaurar o reponer | C-E19, P-E18 |
| Datalake | Sistema del cliente que envía eventos de puntos y recibe exportaciones | Un integrador externo más | PLAT-19 |
| ValidCode | El integrador que valida y consume cupones en la tienda | Integrador externo; la operación de consumo no existe | PLAT-18, PLAT-19 |
| Emisión de token del participante | Un integrador pide el token de un participante | No existe | P-E20 |
| Visita | Cada consulta de categoría, marca, beneficio o destacado, por dispositivo | Sesiones web y productos o categorías vistos | C-E15 |
| Códigos -1…-8 | Los rechazos del canje, con `code` y `message` | Errores RFC 9457 con su `type`; 422 para reglas de negocio | C-E06 |
| Favoritos | Reporte de beneficios favoritos | Ni Bim ni la plataforma los registran | P-E19 |

## 10. Pendiente de definir

Términos que aparecen en las fuentes sin una definición suficiente. Hasta que se respondan, no se les da significado
en código ni en pruebas.

| Término | Qué falta | Dónde se pregunta |
|---|---|---|
| `ANULACION` (tipo de movimiento) | No tiene descripción en ningún contrato ni historia | Sin pregunta abierta: proponerla |
| `CANJE_NORMAL` frente a `CANJE_MANUAL` | El contrato no define la diferencia; el débito masivo genera `CANJE_MANUAL` | Sin pregunta abierta: proponerla |
| `ACTION` (referencia) | «Requiere validación de negocio»: la semántica exacta de las acciones que acreditan puntos | Contrato core-puntos, `Reference` |
| `TRAINING` (referencia) | Sin descripción | Sin pregunta abierta: proponerla |
| `BLOCKED` y `PENDING_ACTIVATION` | Su efecto en el acceso del participante y si acreditan puntos | PLAT-6 P-01; PLAT-7 P-02 |
| Cierre de periodo (`PERIOD_CLOSURE`) | Qué hace el proceso; la épica no lo incluye | Épica P-E15 (si entra en la épica) |
| Plantillas de mailing | El contrato define 12 tipos; `portal/guias/personalizacion-empresa.html` dice «13 plantillas» | Sin pregunta abierta: manda el contrato |
| Reverso de canje | Plazo y quién lo autoriza | Contrato core-puntos, `reverseRedemption` |
| Referido | Transiciones admitidas y si el referidor gana puntos | Contrato participantes-membresias, `ReferralStatus` |
| Disponible | Una sola definición para PLAT-7 y PLAT-9 | Spec de PLAT-7, C-14 |
| Beneficio | Si es `Product` o `Discount` | Épica P-E16 |
| Unidad de personalización | ADR-018 la lleva al catálogo, pero el `info` de core-programa y algunas guías aún la ponen en el programa | Épica I-03 |

## 11. Términos técnicos que aparecen en las reglas de negocio

No son de negocio, pero las historias los usan para expresar reglas.

- **Clave de idempotencia** (`Idempotency-Key`). Identificador que acompaña a una operación con efecto económico o de
  alta para que un reintento no la repita: misma clave y mismo cuerpo devuelven el resultado original; misma clave y
  otro cuerpo, 409. *Fuente:* `API-STYLE-GUIDE.md`, «Idempotencia»; épica T-03.
- **Contrato.** La especificación OpenAPI de cada API (`apis/{api}/v0.1.0/openapi.yaml`). Se aprueba antes de
  programar y manda: si el código diverge, se corrige el código. *Fuente:* `README.md`; épica §0.
- **Lote asíncrono** (`BatchAccepted`, `BatchStatus`). Una carga por archivo que se acepta enseguida y se procesa en
  segundo plano. Estados: `PROCESSING`, `COMPLETED`, `COMPLETED_WITH_ERRORS` y `FAILED`, con el detalle de las filas
  fallidas. *Fuente:* contratos core-puntos, core-catalogo y participantes-membresias.
- **`X-UIRequest`.** El contexto firmado por el Gateway que acompaña a cada petición hacia un Core: tenant, programa,
  catálogo, participante si lo hay y canal. Los Cores toman de ahí el tenant, nunca de un parámetro. *Fuente:* épica
  T-01; contrato api-gateway, `UIRequestClaims`.
