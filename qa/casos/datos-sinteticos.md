# Datos sintéticos · base común de la épica PLAT-1

Todo es inventado: ningún dato de un cliente, un participante o una credencial reales (`../../../claude-promotick/base/CLAUDE.md`). Esta es
la base que comparten las historias; cada historia añade los suyos en la sección «Datos sintéticos» de su fichero
`qa/casos/PLAT-xx-*.md`, con ids que no choquen con los de aquí.

## «Ahora»

- **2026-12-01T10:00:00-05:00** (zona `America/Lima`), es decir `2026-12-01T15:00:00Z`.
- Cada Core lo toma de un `Clock` inyectado; en las pruebas es este instante fijo, nunca la hora del sistema.

## Programas (core-programa)

| tenantId | programId | Dominio | Catálogo por defecto | Estado | Para qué |
|---|---|---|---|---|---|
| `bim` | `prg_bim` | `bim.puntos.promotick.com` | `cat_bim_main` | `ACTIVE` | El programa de la aplicación de referencia |
| `el-tornillo` | `prg_el-tornillo` | `el-tornillo.puntos.promotick.com` | `cat_el-tornillo_main` | `ACTIVE` | Otro tenant: un recurso suyo pedido desde `prg_bim` da 403 (T-05) |

Los nombres salen de los ejemplos de los contratos (`el-tornillo`) y de la aplicación de referencia (`bim`); los
dominios no existen.

## Catálogos (core-catalogo)

| catalogId | programId | Para qué |
|---|---|---|
| `cat_bim_main` | `prg_bim` | Catálogo (tier) por defecto de `prg_bim` |
| `cat_el-tornillo_main` | `prg_el-tornillo` | Catálogo de otro tenant |

## Participantes (participantes-membresias)

| participantId | Programa | Documento | Nombre | Estado | Catálogo |
|---|---|---|---|---|---|
| `prt_sint01` | `prg_bim` | DNI `00000001` | Ana Sintética | `ACTIVE` | `cat_bim_main` |
| `prt_sint02` | `prg_bim` | DNI `00000002` | Bruno Sintético | `ACTIVE` | `cat_bim_main` |
| `prt_sint03` | `prg_bim` | DNI `00000003` | Carla Sintética | `DISABLED` | `cat_bim_main` |
| `prt_sint04` | `prg_bim` | DNI `00000004` | Diego Sintético | `BLOCKED` | `cat_bim_main` |
| `prt_sint05` | `prg_bim` | DNI `00000005` | Elena Sintética | `PENDING_ACTIVATION` | `cat_bim_main` |
| `prt_sint51` | `prg_el-tornillo` | DNI `00000051` | Fernando Sintético | `ACTIVE` | `cat_el-tornillo_main` |
| `prt_sint99` | — | — | — | no existe | — |

- Correos con el dominio reservado `example.com` (`ana.sintetica@example.com`).
- Los ids de participante siguen el patrón del contrato `^prt_[a-z0-9]+$`.

## `X-UIRequest` de prueba

- Las pruebas firman el `X-UIRequest` con una llave ES256 de prueba generada para ellas, nunca con una real. Nada
  de llaves ni secretos en el repositorio: se generan al arrancar la prueba.
- Claims base: `iss` `https://gateway.promotick.internal`, `aud` = el Core que se prueba, `iat` = «ahora», `exp` =
  «ahora» + 60 s, `jti` único, `tenantId` `bim`, `programId` `prg_bim`, `catalogId` `cat_bim_main`, `channel`
  según la historia.

## Datos por historia

| Historia | Dónde | Qué añade |
|---|---|---|
| PLAT-2 | `qa/casos/PLAT-2-programa-por-dominio.md` | Dominios y programas en cada estado; dominios mal formados |
| PLAT-7 | `qa/casos/PLAT-7-acreditar-puntos.md` | Movimientos previos y claves de idempotencia |
| PLAT-15 | `qa/casos/PLAT-15-stock-frecuencia.md` | Productos con su stock, su regla de frecuencia y canjes previos |
