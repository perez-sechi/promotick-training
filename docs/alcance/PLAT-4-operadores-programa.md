# PLAT-4 · Invitar y gestionar a los operadores del programa

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-4 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **ejecutivo de Promotick o Propietario (`OWNER`) de la Empresa cliente** quiero **registrar la Empresa del
> programa, invitar a sus operadores con un rol y cambiar su rol o su estado** para **que la Empresa administre su
> programa sin que Promotick cree cuentas a mano y sin perder el rastro de quién tuvo acceso**.

**Fuentes:** `contratos/apis/core-programa/v0.1.0/openapi.yaml` (`createCompany`, `listCompanies`, `getCompany` y tag
`company-users`: `inviteCompanyUser`, `listUserInvitations`, `revokeUserInvitation`, `listCompanyUsers`,
`updateCompanyUser`), ADR-005, ADR-012, ADR-020, `gateway-autorizacion.html` y la aplicación de referencia («El Admin,
por área › Ingreso y permisos», «Vista general › Quién entra y cómo», «Seguridad › Admin»). Borrador propuesto por la
IA: lo revisa y aprueba una persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue el ejecutivo de Promotick:** registra la Empresa en el programa (ADR-005) e invita al primer
  Propietario al dar de alta el tenant; desde ahí, la Empresa se autogestiona (ADR-020).
- **Qué consigue el Propietario:** invita a su equipo por correo con rol `OWNER`, `OPERATOR` o `ANALYST`, revoca
  invitaciones no aceptadas, cambia roles y deshabilita a quien se va, sin borrar a nadie.
- **Qué consigue la aplicación cliente:** operadores con rol que administran su programa («El Admin › Ingreso y
  permisos»), con TOTP obligatorio en lugar del OTP por correo (C-E10).
- **Por qué ahora:** depende de PLAT-3 (el programa). Si entra en la primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- El ingreso del operador: aceptar la invitación, crear la contraseña, enrolar TOTP y la sesión. Lo hace Keycloak
  (organización por Empresa, ADR-020); el Core sólo crea la invitación y cambia rol y estado.
- El ingreso de los ejecutivos de Promotick con Microsoft Entra ID (ADR-012): no pasan por `company-users`.
- La autorización canal × rol de cada ruta: es configuración del Gateway (`gateway-autorizacion.html`). Aquí sólo
  se prueba lo que responde la plataforma a cada rol en estas ocho operaciones.
- Roles libres con menús y URL, OTP por correo y «nadie se modifica a sí mismo» de Bim: el contrato tiene tres roles
  fijos y deja que un `OWNER` se modifique (C-E10, C-E12, P-E06). Cambiarlo exige una ADR nueva.
- Membresías participante ↔ Empresa (Core de Participantes) y personalización por Empresa: fuera de la épica (§1).
- IdP propio por organización (opción enterprise de ADR-020) y facturación del `OWNER` («a futuro»).
- Asignar la Empresa dueña a un programa ya creado: no hay operación (P-09 de PLAT-3).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | Los operadores de la aplicación cliente son admins externos de la Empresa dueña de su programa (ADR-020), no ejecutivos de Promotick (ADR-012) | Jefe de proyecto (P-E06) | Pendiente |
| S-02 | Estas ocho operaciones no llevan `X-UIRequest`: el Core toma el tenant y el rol del Bearer («el token del admin externo lleva `tenantId` + rol», ADR-020) | Arquitectura | Pendiente |
| S-03 | En las pruebas, Keycloak es un doble que registra organizaciones, invitaciones y el estado de cada usuario | Desarrollo | Pendiente |
| S-04 | Si Keycloak falla al invitar no queda invitación, como en la compensación de `registerParticipant` | Arquitectura | Pendiente |
| S-05 | Una invitación `PENDING` se ve `EXPIRED` cuando «ahora» supera su `expiresAt` | Arquitectura | Pendiente |
| S-06 | Header obligatorio ausente o valor fuera del schema → 400; el `correlationId` del Problem es el `X-Correlation-Id` recibido; fechas en UTC desde el `Clock` | Arquitectura | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7. «Ahora» = 2026-12-01T10:00:00-05:00 (`2026-12-01T15:00:00Z`).

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | Consola (`usr_int_p4n01`), clave K1, `POST /programs/prg_bim/companies` `{name: "Empresa Sintética P4N03"}` | 201, `Company` con `id` `emp_…`, `programId` `prg_bim`, `name`, `createdAt` `2026-12-01T15:00:00Z` |
| CA-02 | K1 otra vez con el mismo cuerpo / con `name` "Empresa Sintética P4N03 bis" | 200 con la Empresa de CA-01 / 409, Problem; no se crea otra Empresa |
| CA-03 | `name` "Distribuidora Sintética P4N02" en `prg_bim` / el mismo nombre en `prg_el-tornillo` | 409, Problem / 201 (el duplicado es «en el programa») |
| CA-04 | `POST /programs/prg_p4n99/companies`; cuerpo sin `name` | 404 / 400, Problem |
| CA-05 | `GET /programs/prg_bim/companies` | 200, `items` = `emp_p4n01` y `emp_p4n02`, `totalItems` 2; nunca `emp_p4n51`. `size` 101 → 400 (T-04) |
| CA-06 | `GET /programs/prg_bim/companies/emp_p4n01` / `…/emp_p4n99` | 200 con `id`, `programId`, `name`, `createdAt` / 404. `…/emp_p4n51` (de otro programa): P-07 |
| CA-07 | Consola, K2, `POST /companies/emp_p4n02/user-invitations` `{email: "propietaria.p4n02@example.com", role: OWNER}` | 201, `UserInvitation` con `companyId` `emp_p4n02`, `role` `OWNER`, `status` `PENDING`, `invitedBy` `usr_int_p4n01`, `createdAt` `2026-12-01T15:00:00Z`, `expiresAt` (P-01); el doble de Keycloak registra una invitación en la organización de `emp_p4n02` |
| CA-08 | `OWNER` `usr_ext_p4n01`, K3, invita `{email: "nuevo.p4n07@example.com", role: OPERATOR}` en `emp_p4n01` | 201, `status` `PENDING`, `invitedBy` `usr_ext_p4n01` |
| CA-09 | K3 otra vez con el mismo cuerpo / con `role` `ANALYST` | 200 con la invitación de CA-08 y sin otro correo / 409, Problem |
| CA-10 | Invitar el correo de `usr_ext_p4n02` (`ACTIVE`), el de `usr_ext_p4n04` (`DISABLED`) y el de `inv_p4n01` (`PENDING`) | 409 `type` `…/already-member`, 409 `…/already-member` y 409 `…/invitation-pending`; ninguna invitación nueva |
| CA-11 | Invitar el correo de `inv_p4n03` (`EXPIRED`, sin revocar) | Pendiente de P-02 |
| CA-12 | `email` "no-es-correo"; `role` `ADMIN`; sin `Idempotency-Key` | 400, Problem |
| CA-13 | `usr_ext_p4n02` (`OPERATOR`) y `usr_ext_p4n03` (`ANALYST`) llaman a cualquiera de las cinco operaciones de `company-users` en `emp_p4n01` | 403, Problem; nada cambia (ADR-020: «solo rol OWNER») |
| CA-14 | `usr_ext_p4n01` (tenant `bim`) pide `GET /companies/emp_p4n51/users` o invita en `emp_p4n51` | 403, Problem, sin datos de `emp_p4n51` («un admin externo jamás cruza de tenant», ADR-020; T-05; P-06) |
| CA-15 | `GET /companies/emp_p4n01/user-invitations` con `status=PENDING` / `status=EXPIRED` / sin filtro | `items` = [`inv_p4n01`] / [`inv_p4n03`] / `totalItems` 4 |
| CA-16 | `DELETE …/user-invitations/inv_p4n01` (`PENDING`) y `…/inv_p4n03` (`EXPIRED`) | 204 en las dos; después se listan `REVOKED` y el doble de Keycloak las da por anuladas |
| CA-17 | Revocar `inv_p4n04` (`REVOKED`) / `inv_p4n02` (`ACCEPTED`) / `inv_p4n99` | 204 sin cambios / 409 `type` `…/invitation-already-accepted` / 404 |
| CA-18 | `GET /companies/emp_p4n01/users` / `role=OWNER` / `status=DISABLED` | 5 usuarios con `role`, `status` y `mfaEnrolled` / [`usr_ext_p4n01`, `usr_ext_p4n05`] / [`usr_ext_p4n04`, `usr_ext_p4n05`] |
| CA-19 | `PATCH /companies/emp_p4n01/users/usr_ext_p4n02` `{role: ANALYST}` | 200, `role` `ANALYST`, `status` `ACTIVE`, `updatedAt` `2026-12-01T15:00:00Z` |
| CA-20 | `usr_ext_p4n03` `{status: DISABLED}` / `usr_ext_p4n04` `{status: ACTIVE}` | 200 `DISABLED` y el doble de Keycloak lo deshabilita / 200 `ACTIVE` sin invitación nueva (el listado de CA-15 no cambia) |
| CA-21 | `usr_ext_p4n01` es el único `OWNER` `ACTIVE` (`usr_ext_p4n05` está `DISABLED`): `{role: OPERATOR}` o `{status: DISABLED}`, pedido por él mismo | 409 `type` `…/last-owner`; nada cambia |
| CA-22 | Tras pasar `usr_ext_p4n02` a `OWNER`, `usr_ext_p4n01` se cambia a sí mismo a `OPERATOR` | 200, `role` `OPERATOR` (un `OWNER` puede modificarse a sí mismo; en Bim no, C-E12) |
| CA-23 | Cuerpo `{}`; `{status: INVITED}`; usuario `usr_ext_p4n99` | 400 (`minProperties: 1`) / 400 / 404 |
| CA-24 | Cualquiera de las ocho operaciones sin `Authorization` o con un Bearer de firma no válida | 401, Problem (qué valida el Core del Bearer: P-06) |
| CA-25 | El doble de Keycloak falla en CA-08; la base de datos falla en CA-01 | 500, Problem con `correlationId`; no queda invitación (S-04) ni Empresa |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas:**
- El registro único de Empresas vive en el Core de Programa, asociado al programa (ADR-005, `createCompany`); un
  nombre repetido en el programa responde 409.
- Dos carriles de identidad: ejecutivos internos con Entra ID (ADR-012) y admins externos por invitación, contraseña
  propia y TOTP obligatorio, «para admins NO basta OTP por correo» (ADR-020). Una organización de Keycloak por Empresa;
  las apps nunca hablan con Keycloak directamente.
- Tres roles: `OWNER` (todo + usuarios), `OPERATOR` (participantes, cargas, catálogo, contenido), `ANALYST` (sólo
  lectura). Las cinco operaciones: Admin SaaS sólo con `OWNER` y Consola (ADR-020, `gateway-rutas.html`).
- La Consola invita al primer Propietario; después invita el `OWNER` (`inviteCompanyUser`).
- Invitar: el correo no puede ser miembro (aunque esté `DISABLED`) ni tener invitación `PENDING`. Una invitación vence
  en `expiresAt`; «no existe reenviar». Se revoca `PENDING` o `EXPIRED`; `REVOKED` es idempotente; `ACCEPTED`, 409.
- Un usuario nunca se borra: se deshabilita y se rehabilita sin reinvitar. `INVITED` lo asigna sólo el sistema.
  Último Propietario: degradar o deshabilitar al único `OWNER` activo da 409, también si se lo hace él mismo.
- Idempotencia T-03 en `createCompany` e `inviteCompanyUser`; paginación T-04; errores T-02.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Propietarios activos | 1 `ACTIVE` (+1 `DISABLED`) / 2 `ACTIVE` | Degradar o deshabilitar: 409 `last-owner` / 200 |
| Propietario `INVITED` como segundo | 1 `ACTIVE` + 1 `INVITED` | P-03 |
| Revocar según estado | `PENDING` / `EXPIRED` / `REVOKED` / `ACCEPTED` | 204 / 204 / 204 / 409 |
| Invitar según el correo | nuevo / miembro `ACTIVE` / `DISABLED` / con `PENDING` / con `EXPIRED` | 201 / 409 / 409 / 409 / P-02 |
| Vencimiento de la invitación | `expiresAt` = ahora + 1 s / ahora − 1 s | `PENDING` / `EXPIRED` (S-05); justo en `expiresAt`: P-01 |
| Nombre de Empresa | repetido en el programa / en otro programa | 409 / 201 |
| Estado en `updateCompanyUser` | `ACTIVE`, `DISABLED` / `INVITED` | 200 / 400 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad del Core de Programa sin pantalla; la Consola y el Admin SaaS que la usan están fuera de la
épica (§0), y el correo de invitación lo envía Keycloak. Lo observable son las respuestas:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 201 | Empresa registrada; invitación creada | `Company`; `UserInvitation` |
| 200 | Repetición idempotente; listados; detalle; cambio de rol o estado | `Company`, `CompanyPage`, `UserInvitation`, `UserInvitationPage`, `CompanyUserPage`, `CompanyUser` |
| 204 | Invitación revocada (o ya `REVOKED`) | vacío |
| 400 | Cuerpo, header o parámetro fuera del schema; `INVITED` en el cuerpo | Problem (el contrato no nombra el `type`, P-09) |
| 401 | Sin Bearer o Bearer no válido | Problem |
| 403 | Rol distinto de `OWNER` en `company-users`; otro tenant | Problem |
| 404 | Programa, Empresa, invitación o usuario inexistentes | Problem |
| 409 | `already-member`, `invitation-pending`, `invitation-already-accepted`, `last-owner`, nombre repetido, clave reutilizada | Problem con esos `type` |
| 500 | Fallo interno o de Keycloak | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base: `qa/casos/datos-sinteticos.md` («ahora», `prg_bim`, `prg_el-tornillo`). Propios de PLAT-4; correos en
`example.com`, todo inventado:

| Id | Qué es | Estado | Para qué |
|----|--------|--------|----------|
| `emp_p4n01` | «Empresa Sintética P4N01», `prg_bim`, con los usuarios de abajo | — | CA-05, CA-06, CA-08 a CA-25 |
| `emp_p4n02` | «Distribuidora Sintética P4N02», `prg_bim`, sin usuarios | — | CA-03, CA-05, CA-07 |
| `emp_p4n51` | «Empresa Sintética P4N51», `prg_el-tornillo` | — | CA-05, CA-06, CA-14 |
| `usr_ext_p4n01` | `propietaria.p4n01@example.com`, `OWNER`, `mfaEnrolled` true | `ACTIVE` | CA-08, CA-14, CA-21, CA-22 |
| `usr_ext_p4n02` | `operador.p4n02@example.com`, `OPERATOR` | `ACTIVE` | CA-10, CA-13, CA-19, CA-22 |
| `usr_ext_p4n03` | `analista.p4n03@example.com`, `ANALYST` | `ACTIVE` | CA-13, CA-20 |
| `usr_ext_p4n04` | `operador.p4n04@example.com`, `OPERATOR` | `DISABLED` | CA-10, CA-20 |
| `usr_ext_p4n05` | `propietario.p4n05@example.com`, `OWNER` | `DISABLED` | CA-18, CA-21 |
| `inv_p4n01` | `pendiente.p4n01@example.com`, `OPERATOR`, `expiresAt` `2026-12-01T15:00:01Z` | `PENDING` | CA-10, CA-15, CA-16 |
| `inv_p4n02` | `operador.p4n02@example.com`, `OPERATOR` | `ACCEPTED` | CA-17 |
| `inv_p4n03` | `vencida.p4n03@example.com`, `ANALYST`, `expiresAt` `2026-12-01T14:59:59Z` | `EXPIRED` | CA-11, CA-15, CA-16 |
| `inv_p4n04` | `revocada.p4n04@example.com`, `OPERATOR` | `REVOKED` | CA-17 |
| `usr_int_p4n01` | Ejecutivo de Promotick en la Consola (token de prueba con scope de plataforma) | — | CA-01 a CA-07 |

- `prg_p4n99`, `emp_p4n99`, `inv_p4n99` y `usr_ext_p4n99` no existen. Claves: K1 `00000000-0000-4000-8000-000000000401`,
  K2 `…0402`, K3 `…0403`.
- Los tokens se firman con una llave de prueba generada al arrancar; nunca llaves ni cuentas reales.

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Cuánto vale una invitación (`expiresAt`)? El ejemplo del contrato da del 18/08 15:30 al 25/08 23:59:59, sin regla. ¿Vence justo en `expiresAt`? | Negocio | 2026-11-24 | — |
| P-02 | ¿Se puede invitar un correo con invitación `EXPIRED` sin revocarla antes, o el Core exige revocar? | Negocio | 2026-11-24 | — |
| P-03 | ¿Un `OWNER` en `INVITED` (sin TOTP aún) cuenta como «activo» para la protección de último Propietario? | Negocio | 2026-11-24 | — |
| P-04 | Rehabilitar (`ACTIVE`) a quien se deshabilitó antes de enrolar TOTP, ¿lo deja `ACTIVE` o vuelve a `INVITED`? | Arquitectura | 2026-11-24 | — |
| P-05 | ¿La organización de Keycloak se crea con `createCompany` o con la primera invitación? ¿Una Empresa que sólo agrupa participantes (ADR-005) puede tener admins, o sólo la dueña del programa? | Arquitectura | 2026-11-24 | — |
| P-06 | Sin `X-UIRequest`, ¿cómo sabe el Core el tenant del llamador y re-valida el rol `OWNER`, o lo deja al Gateway? | Arquitectura | 2026-11-24 | — |
| P-07 | `GET /programs/prg_bim/companies/emp_p4n51` (Empresa de otro programa): ¿403 (T-05) o 404? | Arquitectura | 2026-11-24 | — |
| P-08 | ¿La Consola puede invitar más allá del primer Propietario y con cualquier rol? La matriz dice «primer Propietario en el alta»; `gateway-rutas.html` le da las cinco operaciones | Jefe de proyecto | 2026-11-24 | — |
| P-09 | ¿Qué `type` llevan los 400, 401, 403, 404, 500 y el 409 por nombre de Empresa repetido? | Arquitectura | 2026-11-24 | — |
| P-10 | ¿El nombre repetido se compara sin mayúsculas ni espacios? ¿Hay largo máximo? | Negocio | 2026-11-24 | — |
| P-11 | ¿Cómo informa el Core de Participantes el `memberCount` de `getCompany`? | Arquitectura | 2026-11-24 | — |
| P-12 | ¿Los tres roles fijos cubren lo que hoy dan los roles y menús de Bim («cada menú le da sus URL»)? Si no, ¿ADR nueva? | Negocio | 2026-11-24 | — |

De la épica le tocan P-E06 (operadores internos o externos), P-E09, P-E10, P-E11 y P-E13; conflictos C-E10
(ingreso), C-E12 (roles y autogestión), C-E01 y C-E11. De PLAT-3, P-09 (Empresa dueña).

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Mapa de la épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | [`core-programa/v0.1.0/openapi.yaml`](../../contratos/apis/core-programa/v0.1.0/openapi.yaml): `createCompany`, `listCompanies`, `getCompany`, `inviteCompanyUser`, `listUserInvitations`, `revokeUserInvitation`, `listCompanyUsers`, `updateCompanyUser` |
| ADR | [ADR-005](../../contratos/adrs/ADR-005.md), [ADR-012](../../contratos/adrs/ADR-012.md), [ADR-020](../../contratos/adrs/ADR-020.md) |
| Guías | [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html), [`gateway-rutas.html`](../../contratos/portal/guias/gateway-rutas.html), [`convenciones.html`](../../contratos/portal/guias/convenciones.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance) «El Admin, por área › Ingreso y permisos»; [«Vista general › Quién entra y cómo»](../referencia/bim-beneficios-arquitectura-v2.html#vista-general); [«Seguridad › Admin»](../referencia/bim-beneficios-arquitectura-v2.html#seguridad) |
| Alcance relacionado | [`PLAT-3-alta-programa.md`](PLAT-3-alta-programa.md) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-4-operadores-programa.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-4-operadores-programa.md` |
| Historia en Jira | `PLAT-4` (provisional) |
| Pull request | pendiente |
