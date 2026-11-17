# language: es
#
# PLAT-7 · Acreditar puntos por un hecho de negocio
# Fuente: docs/alcance/PLAT-7-acreditar-puntos.md (CA-01…CA-20) y docs/specs/acreditar-puntos/spec.md.
# Contrato: contratos/apis/core-puntos/v0.1.0/openapi.yaml · createAccrual (POST /api/v1/points/accruals).
# Datos: todos sintéticos, de qa/casos/datos-sinteticos.md y qa/casos/PLAT-7-acreditar-puntos.md
# (participantes prt_p7n…, movimientos mov_p7n…, claves K-xx, cuerpos B-xx, X-UIRequest U-xx).
# Los `type` de error que no fija el contrato son propuestas de la spec (D-01): @duda donde dependen de ellas.
# «Sin movimiento»: el libro y la cuenta no cambian y no se publica evento.

@PLAT-7
Característica: Acreditar puntos por un hecho de negocio
  Como aplicación cliente, desde su Admin o como integrador externo a través del Gateway,
  quiero acreditar puntos a un participante por un hecho de negocio y recibir su saldo resultante
  para que cada hecho sume una sola vez, aunque repita la petición

  Antecedentes:
    Dado que «ahora» es 2026-12-01T10:00:00-05:00
    Y que el X-UIRequest de prueba U-01 está firmado con la llave de prueba, con aud "core-puntos", programa "prg_bim" y canal "ADMIN"
    Y que la petición lleva Authorization y X-Correlation-Id
    Y que "prt_p7n02" tiene un disponible de 1500 puntos en "prg_bim"

  # ---------- Acreditar ----------

  @PLAT-7 @CA-01
  Escenario: acreditar devuelve el movimiento y el saldo resultante
    Cuando envío POST /api/v1/points/accruals con la clave K-01 y el cuerpo B-01
    Entonces la respuesta es 201 y cumple el schema Movement del contrato
    Y el "id" cumple el patrón "^mov_[a-z0-9]{12}$"
    Y el cuerpo tiene "participantId" "prt_p7n02", "type" "CARGA_MANUAL", "points" 1000 y "balanceAfter" 2500
    Y "reference" es {"type":"INVOICE","id":"fac-p7-0002"}, "channel" es "ADMIN" y "createdAt" es "2026-12-01T15:00:00Z"
    Y el disponible de "prt_p7n02" es 2500

  @PLAT-7 @CA-02
  Escenario: 1 punto es la frontera inferior y la primera acreditación crea la cuenta
    Dado que "prt_p7n01" no tiene cuenta de puntos
    Cuando envío POST /api/v1/points/accruals con la clave K-03 y el cuerpo B-04
    Entonces la respuesta es 201
    Y el cuerpo tiene "points" 1 y "balanceAfter" 1
    Y "prt_p7n01" tiene una cuenta en "prg_bim" con disponible 1

  # ---------- Contrato: 400 ----------

  @PLAT-7 @CA-03
  Esquema del escenario: puntos fuera del contrato dan 400
    Cuando envío con la clave K-04 el cuerpo B-01 con "points" <puntos>
    Entonces la respuesta es 400 en application/problem+json con "correlationId" "c0rr-p7-0003"
    Y no hay movimiento y el disponible de "prt_p7n02" sigue en 1500

    Ejemplos:
      | puntos |
      | 0      |
      | -1     |
      | 1.5    |
      | "1000" |

  @PLAT-7 @CA-04 @duda
  Esquema del escenario: un origin fuera del enum da 400
    # P-01: la descripción del 422 de createAccrual dice «origen inválido»; la spec propone 400 (D-02).
    Cuando envío con la clave K-04 el cuerpo B-01 con "origin" "<origen>"
    Entonces la respuesta es 400
    Y no hay movimiento

    Ejemplos:
      | origen          |
      | CANJE_NORMAL    |
      | EVENTO_DATALAKE |

  @PLAT-7 @CA-05
  Esquema del escenario: un cuerpo incompleto o mal formado da 400
    Cuando envío con la clave K-04 el cuerpo B-01 <cambio>
    Entonces la respuesta es 400
    Y no hay movimiento

    Ejemplos:
      | cambio                                                 |
      | sin "participantId"                                    |
      | sin "points"                                           |
      | sin "origin"                                           |
      | con "reference" {"type":"INVOICE"}                     |
      | con "reference" {"type":"FLIGHT","id":"vue-p7-0001"}   |
      | con "effectiveDate" "2026-02-30"                       |
      | con "effectiveDate" "01/12/2026"                       |
      | reemplazado por un cuerpo vacío                        |

  # ---------- Idempotencia ----------

  @PLAT-7 @CA-06
  Esquema del escenario: misma clave y mismo cuerpo devuelven el resultado original sin repetir el efecto
    Dado que envié la clave K-01 con el cuerpo B-01 y recibí 201
    Cuando envío otra vez la clave K-01 con el cuerpo <segundo>, con un X-UIRequest nuevo (otro jti)
    Entonces la respuesta es 200
    Y el cuerpo es idéntico al de la primera respuesta, con "balanceAfter" 2500
    Y "prt_p7n02" tiene un solo movimiento nuevo y su disponible es 2500
    Y se publicó un solo evento "points.accrued.v1"

    Ejemplos:
      | segundo | por qué                                                  |
      | B-01    | el mismo cuerpo                                          |
      | B-01r   | el mismo cuerpo con otro orden y espacios (propuesta D-06) |

  @PLAT-7 @CA-07
  Escenario: la repetición devuelve el saldo de entonces, no el actual
    Dado que envié la clave K-01 con el cuerpo B-01 y recibí 201 con "balanceAfter" 2500
    Y que después envié la clave K-02 con el cuerpo B-03 y recibí 201 con "balanceAfter" 3000
    Cuando envío otra vez la clave K-01 con el cuerpo B-01
    Entonces la respuesta es 200 con "balanceAfter" 2500
    Y el disponible de "prt_p7n02" sigue en 3000

  @PLAT-7 @CA-08 @duda
  Escenario: misma clave y otro cuerpo dan 409
    # P-03: el contrato no fija el `type` del 409; la spec propone idempotency-key-reused (D-01).
    Dado que envié la clave K-01 con el cuerpo B-01 y recibí 201
    Cuando envío la clave K-01 con el cuerpo B-02 (1001 puntos)
    Entonces la respuesta es 409 con "type" "https://apis.promotick.com/problems/idempotency-key-reused"
    Y "prt_p7n02" tiene un solo movimiento nuevo y su disponible es 2500

  @PLAT-7 @CA-09
  Esquema del escenario: las cabeceras obligatorias dan 400 si faltan o no cumplen el contrato
    Cuando envío el cuerpo B-01 <cabeceras>
    Entonces la respuesta es 400
    Y no hay movimiento

    Ejemplos:
      | cabeceras                               |
      | sin Idempotency-Key                     |
      | con Idempotency-Key "clave-1"           |
      | con la clave K-04 y sin X-Correlation-Id |

  @PLAT-7 @CA-10 @duda
  Escenario: la clave de un programa no se ve desde otro
    # P-06: el contrato no dice si la clave vale por programa o en toda la plataforma (D-06).
    Dado que envié la clave K-01 con el cuerpo B-01 en "prg_bim" y recibí 201
    Cuando envío la clave K-01 con el cuerpo B-10 y el X-UIRequest U-09 de "prg_el-tornillo"
    Entonces la respuesta es 201 con "participantId" "prt_sint51" y "balanceAfter" 1000
    Y el "id" no es el del movimiento de "prt_p7n02"

  # ---------- Participante ----------

  @PLAT-7 @CA-11
  Escenario: un participante deshabilitado no acredita
    Cuando envío la clave K-05 con el cuerpo B-05 para "prt_sint03", que está DISABLED
    Entonces la respuesta es 422 con "type" "https://apis.promotick.com/problems/participant-disabled"
    Y no hay movimiento

  @PLAT-7 @CA-12 @duda
  Esquema del escenario: BLOCKED y PENDING_ACTIVATION acreditan
    # P-02: el contrato sólo excluye al «participante deshabilitado»; la spec propone que acrediten (D-10).
    Cuando envío la clave <clave> con el cuerpo B-05 para "<participante>", que está <estado>
    Entonces la respuesta es 201 con "balanceAfter" 1000

    Ejemplos:
      | participante | estado             | clave |
      | prt_sint04   | BLOCKED            | K-06  |
      | prt_sint05   | PENDING_ACTIVATION | K-07  |

  @PLAT-7 @CA-13
  Escenario: un participante de otro tenant da 403
    Cuando envío la clave K-08 con el cuerpo B-05 para "prt_sint51", de "prg_el-tornillo", con el X-UIRequest U-01 de "prg_bim"
    Entonces la respuesta es 403
    Y no hay movimiento ni cuenta de "prt_sint51" en "prg_bim" ni en "prg_el-tornillo"

  @PLAT-7 @CA-14
  Escenario: un participante inexistente da 404
    Cuando envío la clave K-09 con el cuerpo B-05 para "prt_sint99", que no existe
    Entonces la respuesta es 404 con "type" "https://apis.promotick.com/problems/participant-not-found"
    Y no se crea ninguna cuenta

  # ---------- X-UIRequest y canal ----------

  @PLAT-7 @CA-15 @duda
  Esquema del escenario: sin credenciales válidas la respuesta es 401
    # P-04: el contrato dice que el Core «rechaza» un X-UIRequest no válido, sin el código; la spec propone 401 (D-03).
    Cuando envío la clave <clave> con el cuerpo B-01 <credenciales>
    Entonces la respuesta es <código>
    Y el disponible de "prt_p7n02" es <disponible>

    Ejemplos:
      | credenciales                                          | clave | código | disponible |
      | sin X-UIRequest                                       | K-17  | 401    | 1500       |
      | con U-05, firmado con otra llave                      | K-17  | 401    | 1500       |
      | con U-06, de aud "core-catalogo"                      | K-17  | 401    | 1500       |
      | con U-07, con exp igual a «ahora»                     | K-17  | 401    | 1500       |
      | con U-08, cuyo jti ya se usó en otra petición         | K-17  | 401    | 1500       |
      | sin Authorization                                     | K-17  | 401    | 1500       |
      | con U-07b, con exp un segundo después de «ahora»      | K-18  | 201    | 2500       |

  @PLAT-7 @CA-16
  Esquema del escenario: los canales del Admin y del cliente externo acreditan
    Cuando envío la clave <clave> con el cuerpo B-05 para "prt_sint01" y el X-UIRequest <uirequest>
    Entonces la respuesta es 201 con "channel" "<canal>"

    Ejemplos:
      | uirequest | canal       | clave |
      | U-01      | ADMIN       | K-10  |
      | U-02      | ADMIN_SAAS  | K-11  |
      | U-03      | API_EXTERNA | K-12  |

  @PLAT-7 @CA-17 @duda
  Esquema del escenario: los canales del participante y de la Consola no acreditan
    # P-05: la matriz del Gateway deja fuera estos canales; que el Core también los rechace es la propuesta D-04.
    Cuando envío la clave K-17 con el cuerpo B-05 para "prt_sint01" y el X-UIRequest U-04 con canal "<canal>"
    Entonces la respuesta es 403
    Y no hay movimiento

    Ejemplos:
      | canal    |
      | WEB      |
      | WEB_SAAS |
      | CONSOLA  |

  # ---------- Fallo, evento y concurrencia ----------

  @PLAT-7 @CA-18
  Escenario: un error interno no deja nada a medias ni gasta la clave
    Dado que la base de datos falla una vez al guardar
    Cuando envío la clave K-13 con el cuerpo B-01 y X-Correlation-Id "c0rr-p7-0018"
    Entonces la respuesta es 500 en application/problem+json con "correlationId" "c0rr-p7-0018" y sin detalle interno
    Y no hay movimiento y el disponible de "prt_p7n02" sigue en 1500
    Cuando envío otra vez la clave K-13 con el cuerpo B-01
    Entonces la respuesta es 201 con "balanceAfter" 2500

  @PLAT-7 @CA-19 @duda
  Escenario: se publica un evento por cada movimiento creado, y sólo entonces
    # P-08: no hay schema de points.accrued.v1; la prueba comprueba lo que llega al puerto, no el mensaje.
    Cuando envío la clave K-01 con el cuerpo B-01 y recibo 201
    Y envío otra vez la clave K-01 con el cuerpo B-01 y recibo 200
    Y envío la clave K-05 con el cuerpo B-05 para "prt_sint03" y recibo 422
    Entonces se publicó un solo evento "points.accrued.v1", con el movimiento de la primera respuesta

  @PLAT-7 @CA-20
  Escenario: las acreditaciones simultáneas cuentan una vez cada una
    Dado que "prt_p7n03" tiene una cuenta con disponible 0
    Cuando envío a la vez la clave K-14 con el cuerpo B-20a (100) y la clave K-15 con el cuerpo B-20b (200)
    Entonces las dos respuestas son 201 y sus "balanceAfter" son 100 y 300, en algún orden
    Cuando envío a la vez dos veces la clave K-16 con el cuerpo B-20c (300)
    Entonces una respuesta es 201 y la otra 200, con el mismo cuerpo
    Y "prt_p7n03" tiene tres movimientos y su disponible es 600
