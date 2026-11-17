# PLAT-5 · Registrar al participante de una aplicación cliente

| Clave | Épica | Estado | Responsable |
|-------|-------|--------|-------------|
| PLAT-5 (provisional, P-E10) | PLAT-1 · Plataforma Core de Puntos para aplicaciones cliente | Borrador | Jefe de proyecto |

> Como **aplicación cliente** quiero **registrar a un participante en mi programa con sus cinco datos de núcleo y
> consultar su perfil** para **que exista una sola vez en la plataforma, con su identidad y su cuenta de puntos, y no
> tener que guardar perfiles propios**.

**Fuentes:** `contratos/apis/participantes-membresias/v0.1.0/openapi.yaml` (`info`, `registerParticipant`,
`getParticipant`, `getMyProfile`, `listParticipants`), ADR-018, ADR-019 (sólo el núcleo inmutable),
`gateway-autorizacion.html`, `uirequest.html` y la aplicación de referencia («El modelo del negocio», «Contratos de
integración», «El Admin, por área › Catálogo y contenido»). Borrador propuesto por la IA: lo revisa y aprueba una
persona (`base/CLAUDE.md`).

---

## 1. Objetivo y valor

_Lo escribe: Jefe de proyecto · Lo usa: Todos_

- **Qué consigue la aplicación cliente:** registra al participante (auto-registro desde su web o alta desde su Admin)
  en el programa del `X-UIRequest`; el Core crea el perfil, provisiona o reutiliza la identidad en Keycloak y avisa al
  Core de Puntos para que abra su cuenta (`participant.registered.v1`). Luego consulta el perfil por id, el del
  participante autenticado y el listado del programa.
- **Qué consigue el participante:** una sola credencial aunque esté en varios programas (identidad única por persona).
- **En Bim:** el participante «se registra sola la primera vez que se pide su token o llega un evento suyo» («El modelo
  del negocio»); la plataforma pide un alta explícita con documento (C-E02, P-E02).
- **Por qué ahora:** PLAT-6 y PLAT-7 dependen de esta historia. Si entra en la primera entrega lo decide P-E11.

## 2. Fuera de alcance

_Lo escribe: Jefe de proyecto · Lo usa: Desarrollo · QA_

- Alta implícita al pedir el token o al llegar un evento (Bim): el integrador externo no puede registrar
  (`gateway-autorizacion.html`: registro sólo participante vía BFF, Admin y Admin SaaS). Va con PLAT-19 y P-E02.
- Campos dinámicos del perfil (`customFields`, `profile-schemas`, `profileComplete`) y segmentación (`segmentation`,
  `deprecated`): ADR-019 queda fuera de la épica salvo el núcleo de cinco campos (§1).
- Editar el perfil (`updateParticipant`, `updateMyProfile`), aprobar un registro (`approveParticipant`), cambiar de
  catálogo (`changeParticipantCatalog`), carga masiva (`createParticipantBatch`), direcciones y Empresas.
- Cambiar el estado o bloquear el canje: PLAT-6. Abrir la cuenta de puntos al consumir el evento: Core de Puntos.
- El login del participante, la contraseña y los correos de invitación: los gestiona Keycloak.
- El participante técnico Precarga de Bim («Cupones y códigos»): la plataforma no tiene ese concepto (PLAT-18).

## 3. Supuestos

_Lo escribe: Proyecto y desarrollo · Lo usa: Desarrollo · QA_

| # | Supuesto | Quién lo confirma | Estado |
|---|----------|-------------------|--------|
| S-01 | En esta épica el registro sólo envía el núcleo (`documentType`, `documentNumber`, `firstName`, `lastName`, `email`), `credentialMode` y, opcionales, `phone`, `birthDate` y `catalogId` | Jefe de proyecto | Pendiente |
| S-02 | En las pruebas, Keycloak es un doble que registra usuarios (username `{documentType}\|{documentNumber}`), invitaciones y contraseñas temporales | Desarrollo | Pendiente |
| S-03 | Un correo mal formado o un campo obligatorio ausente responde 400 (`BadRequest`, validación del schema), no 422 | Arquitectura | Pendiente |
| S-04 | Un `X-UIRequest` con firma no válida, `aud` de otro Core o caducado responde 401 (`Unauthorized`: «token ausente o inválido») | Arquitectura | Pendiente |
| S-05 | El `correlationId` del Problem es el `X-Correlation-Id` recibido; las fechas van en UTC desde el `Clock` | Arquitectura | Pendiente |
| S-06 | `getParticipant` devuelve también a los participantes `DISABLED`, `BLOCKED` y `PENDING_ACTIVATION` (es el detalle administrativo) | Negocio | Pendiente |

## 4. Criterios de aceptación

_Lo escribe: Proyecto y QA · Lo usa: QA · Desarrollo_

Datos de la sección 7. «Ahora» = 2026-12-01T10:00:00-05:00. Salvo que se diga otra cosa, `X-UIRequest` de `prg_bim`.

| CA | Dado (dato) | Entonces (resultado observable) |
|----|-------------|---------------------------------|
| CA-01 | Canal `WEB`, clave K1, `{documentType: DNI, documentNumber: "00000501", firstName: "Gabriela", lastName: "Sintética", email: "gabriela.p5n01@example.com", credentialMode: INVITE}` | 201, `Location` `/api/v1/participants/{id}`; cuerpo con `id` que cumple `^prt_[a-z0-9]+$`, `identityId` nuevo, `programId` `prg_bim`, `catalogId` `cat_bim_main` (por defecto), los cinco campos, `redemptionEnabled` true, `createdAt` `2026-12-01T15:00:00Z`; `status`: P-01 |
| CA-02 | Tras CA-01 | El doble de Keycloak tiene un usuario `DNI\|00000501` con invitación enviada; se publica un solo `participant.registered.v1` (payload: P-07) |
| CA-03 | Como CA-01 pero DNI `00000503`, `credentialMode` `TEMPORARY_PASSWORD` | 201; el doble de Keycloak marca la contraseña temporal para cambiar en el primer login |
| CA-04 | K1 otra vez con el mismo cuerpo / con `firstName` "Gaby" | 200 con el participante de CA-01, sin otro usuario en Keycloak ni otro evento / 409, Problem |
| CA-05 | DNI `00000001` (ya es `prt_sint01`) / DNI `00000502` con `ana.sintetica@example.com` | 409 `type` `…/problems/participant-already-exists` en los dos; no se crea nada |
| CA-06 | `documentType` `CE`, `documentNumber` `00000001`, `ce.p5n02@example.com` | 201: el tipo de documento es parte de la llave (`info`) |
| CA-07 | DNI `00000051` (Fernando, sólo en `prg_el-tornillo`, `identityId` `kc_sint51`) se registra en `prg_bim` | 201, `programId` `prg_bim`, `identityId` `kc_sint51`, `id` distinto de `prt_sint51`; Keycloak no crea otro usuario |
| CA-08 | Sin `lastName`; `credentialMode` `SMS`; `email` "no-es-correo"; sin `Idempotency-Key` | 400, Problem; no se crea nada (S-03) |
| CA-09 | `documentType` no admitido por `prg_bim` | 422, `ValidationProblem` con `fields[].key` `documentType` (qué tipos admite: P-02) |
| CA-10 | `catalogId` `cat_el-tornillo_main` (de otro programa) | Pendiente de P-03 |
| CA-11 | El doble de Keycloak falla al crear el usuario de DNI `00000504` | 500, Problem con `correlationId`; `listParticipants?query=00000504` da 0 resultados y no se publica evento («no queda perfil huérfano») |
| CA-12 | Canal `ADMIN_SAAS`, `GET /participants/prt_sint01` / `…/prt_sint03` | 200 con el perfil de Ana / 200 con `status` `DISABLED` (S-06) |
| CA-13 | `GET /participants/prt_sint51` / `…/prt_sint99` / `…/prt_SINT01` | 403 (T-05) / 404 / 400 (`pattern` `^prt_[a-z0-9]+$`) |
| CA-14 | Bearer con `sub` `kc_sint01`, `GET /participants/me` | 200, `id` `prt_sint01` |
| CA-15 | Tras CA-07, Bearer con `sub` `kc_sint51`: `X-UIRequest` de `prg_el-tornillo` / de `prg_bim` | 200 `prt_sint51` / 200 con el perfil creado en CA-07 |
| CA-16 | Antes de CA-07, Bearer `kc_sint51` con `X-UIRequest` de `prg_bim` | 404, Problem (no tiene perfil en el programa) |
| CA-17 | Sin `Authorization`; `X-UIRequest` de firma no válida, con `aud` `core-puntos` o con `exp` = ahora − 1 s | 401, Problem (S-04) |
| CA-18 | Canal `ADMIN_SAAS`, `GET /participants` | 200, `items` = `prt_sint01` … `prt_sint05`, `totalItems` 5, `page` 0, `size` 20; nunca `prt_sint51` |
| CA-19 | `status=DISABLED` / `query=00000002` | `items` = [`prt_sint03`] / [`prt_sint02`] |
| CA-20 | `size` 100 / 101 / 0 | 200 / 400 / 400 (T-04) |
| CA-21 | `format=xlsx` | 200 con `Content-Type` `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` (columnas: P-05) |
| CA-22 | Canal `WEB` (participante) llama a `listParticipants` o a `getParticipant` | 403, Problem («requiere scope administrativo»; matriz del Gateway) |
| CA-23 | La base de datos falla en `listParticipants` o en `getParticipant` | 500, Problem con `correlationId`, sin datos parciales |

## 5. Reglas y casos frontera

_Lo escribe: QA · Lo usa: Desarrollo · QA_

**Reglas** (del `info` y las operaciones del contrato salvo donde se indica):
- Identidad única por persona en Keycloak (username `{documentType}|{documentNumber}`); perfil por programa con llave
  `(documentType, documentNumber, programId)`. Si la persona ya existe en Keycloak, se reutiliza su `identityId`.
- Un documento o un email ya registrados en el programa → 409 `participant-already-exists`.
- Si falla Keycloak, no queda perfil huérfano. Al confirmar se publica `participant.registered.v1` y el Core de Puntos
  abre la cuenta; este es el único lugar donde se registra un participante.
- `catalogId` omitido → `defaultCatalogId` del programa (ADR-018). Núcleo inmutable de cinco campos (ADR-019).
- El programa sale del `X-UIRequest`; nunca es un parámetro libre (`listParticipants`, T-01). `getMyProfile` resuelve
  por el `sub` del token y el programa del `X-UIRequest`.
- Quién llama (`gateway-autorizacion.html`): registro, participante vía BFF, Admin y Admin SaaS; detalle y listado,
  Admin y Admin SaaS; `me`, sólo el participante. Idempotencia T-03; paginación T-04; aislamiento T-05.

| Caso | Entrada | Resultado esperado |
|------|---------|--------------------|
| Mismo documento, mismo programa | DNI `00000001` en `prg_bim` | 409 |
| Mismos dígitos, otro tipo | CE `00000001` | 201 |
| Mismo documento, otro programa | DNI `00000051` en `prg_bim` | 201, reutiliza `kc_sint51` |
| Email repetido en el programa | `ana.sintetica@example.com` con otro DNI | 409 |
| Misma clave, mismo cuerpo / otro | K1 | 200 original / 409 |
| Id de participante | `prt_sint01` / `prt_SINT01` / `me` | detalle / 400 / perfil propio |
| Tamaño de página | 1 y 100 / 0 y 101 | 200 / 400 |

## 6. Pantallas y estados

_Lo escribe: UX · Lo usa: Desarrollo · QA_

No aplica: es una capacidad del Core de Participantes sin pantalla; la web y el Admin de la aplicación cliente están
fuera de la épica (§0). Lo observable son las respuestas:

| Respuesta | Cuándo | Cuerpo |
|-----------|--------|--------|
| 201 | Participante registrado | `Participant` y header `Location` |
| 200 | Repetición idempotente; detalle; `me`; listado | `Participant`, `ParticipantPage` o archivo `.xlsx` |
| 400 | Cuerpo, header o parámetro fuera del schema | Problem (el contrato no nombra el `type`, P-06) |
| 401 | Sin Bearer; Bearer o `X-UIRequest` no válidos | Problem |
| 403 | Participante de otro tenant; canal sin scope administrativo | Problem |
| 404 | Participante inexistente en el programa; `me` sin perfil en el programa | Problem |
| 409 | Documento o email ya registrados; clave reutilizada con otro cuerpo | Problem, `type` `…/participant-already-exists` |
| 422 | Tipo de documento no admitido por el programa | `ValidationProblem` con `fields[]` |
| 500 | Fallo interno o de Keycloak | Problem con `correlationId` |

## 7. Datos de prueba

_Lo escribe: QA · Lo usa: Desarrollo · QA_

Base: `qa/casos/datos-sinteticos.md` (`prt_sint01` … `prt_sint05` en `prg_bim`, `prt_sint51` en `prg_el-tornillo`,
`prt_sint99` inexistente; correos `example.com`). Propios de PLAT-5, todo inventado:

| Dato | Valor | Para qué |
|------|-------|----------|
| `identityId` de `prt_sint01` / `prt_sint51` en el doble de Keycloak | `kc_sint01` / `kc_sint51` | CA-07, CA-14 a CA-16 |
| Correo de Fernando (`prt_sint51`) | `fernando.sintetico@example.com` | CA-07 |
| Gabriela Sintética | DNI `00000501`, `gabriela.p5n01@example.com` (no existe) | CA-01 a CA-04 |
| Registro con contraseña temporal | DNI `00000503`, `temporal.p5n03@example.com` | CA-03 |
| Correo repetido | DNI `00000502` con `ana.sintetica@example.com` | CA-05 |
| Mismos dígitos, otro tipo | CE `00000001`, `ce.p5n02@example.com` | CA-06 |
| Fallo de Keycloak | DNI `00000504`, `fallo.p5n04@example.com` | CA-11 |
| Claves | K1 `00000000-0000-4000-8000-000000000501` y una por CA | CA-01 a CA-11 |

- Los ids que asigna el Core (`prt_…`, `identityId`) no se fijan: los CA comprueban su formato y su relación.
- Bearer y `X-UIRequest` firmados con llaves de prueba generadas al arrancar (claims de `datos-sinteticos.md`).

## 8. Preguntas abiertas

_Lo escribe: Cualquiera · Lo usa: Jefe de proyecto_

| # | Pregunta | Responsable | Fecha límite | Respuesta |
|---|----------|-------------|--------------|-----------|
| P-01 | ¿Con qué `status` nace un participante: `ACTIVE`, o `PENDING_ACTIVATION` cuando el programa exige aprobación? ¿Dónde se configura eso? | Negocio | 2026-11-24 | — |
| P-02 | ¿Qué tipos de documento admite cada programa (DNI, CE, RUC…) y dónde se configuran? Sin la lista, CA-09 no tiene dato | Negocio | 2026-11-24 | — |
| P-03 | Un `catalogId` de otro programa o inexistente en el registro, ¿responde 403, 404 o 422? | Arquitectura | 2026-11-24 | — |
| P-04 | ¿Hay formato por tipo de documento (DNI de 8 dígitos) y se normaliza el email (mayúsculas) antes de comparar duplicados? | Negocio | 2026-11-24 | — |
| P-05 | ¿Qué columnas tiene el `.xlsx` de `listParticipants`? ¿`query` busca por contenido, sin mayúsculas ni tildes? ¿En qué orden se listan? | Negocio | 2026-11-24 | — |
| P-06 | ¿Qué `type` llevan los 400, 401, 403, 404, 422 (documento) y 500? El contrato nombra `participant-already-exists` y, en `updateMyProfile`, `profile-validation` | Arquitectura | 2026-11-24 | — |
| P-07 | ¿Qué payload tiene `participant.registered.v1`? Si nace `PENDING_ACTIVATION`, ¿se publica al registrar o al aprobar («si no se había emitido», `approveParticipant`)? | Arquitectura | 2026-11-24 | — |
| P-08 | Bim registra al participante sólo con su `username` («Contratos de integración») y guarda usuario y nombre («El Admin › Reportes», datos personales): ¿de dónde salen documento y email? (C-E02) | Negocio | 2026-11-24 | — |
| P-09 | `approveParticipant`, `updateParticipant`, `updateMyProfile`, `changeParticipantCatalog` y `createParticipantBatch` no están en ninguna historia ni excluidos en §1. ¿Entran en la épica? | Jefe de proyecto | 2026-11-24 | — |

De la épica le tocan P-E02 (usuario de la aplicación cliente ↔ documento ↔ `prt_`), P-E09, P-E10, P-E11 y P-E13;
conflictos C-E02 (identificación), C-E07 (paginación del listado), C-E01 y C-E11.

## 9. Enlaces

_Lo escribe: Quien los crea · Lo usa: Todos_

| Documento | Enlace |
|-----------|--------|
| Mapa de la épica | [`PLAT-1-epica.md`](PLAT-1-epica.md) |
| Contrato | [`participantes-membresias/v0.1.0/openapi.yaml`](../../contratos/apis/participantes-membresias/v0.1.0/openapi.yaml): `registerParticipant`, `getParticipant`, `getMyProfile`, `listParticipants` |
| ADR | [ADR-018](../../contratos/adrs/ADR-018.md), [ADR-019](../../contratos/adrs/ADR-019.md) (sólo el núcleo de cinco campos) |
| Guías | [`uirequest.html`](../../contratos/portal/guias/uirequest.html), [`gateway-autorizacion.html`](../../contratos/portal/guias/gateway-autorizacion.html), [`convenciones.html`](../../contratos/portal/guias/convenciones.html) |
| Aplicación de referencia | [`bim-beneficios-arquitectura-v2.html`](../referencia/bim-beneficios-arquitectura-v2.html#alcance) «El modelo del negocio», «Contratos de integración», «El Admin, por área › Catálogo y contenido» |
| Datos sintéticos | [`qa/casos/datos-sinteticos.md`](../../qa/casos/datos-sinteticos.md) |
| Especificación (`spec.md`) | pendiente |
| Plan técnico (`plan.md`) | pendiente |
| Escenarios Gherkin (`.feature`) | pendiente · `qa/casos/PLAT-5-registro-participante.feature` |
| Casos de la historia | pendiente · `qa/casos/PLAT-5-registro-participante.md` |
| Historia en Jira | `PLAT-5` (provisional) |
| Pull request | pendiente |
