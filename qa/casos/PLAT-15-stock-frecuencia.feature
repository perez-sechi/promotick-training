# language: es
#
# PLAT-15 · Controlar el stock y la frecuencia de canje de un beneficio
# Fuente: docs/alcance/PLAT-15-stock-frecuencia.md y docs/specs/stock-frecuencia/spec.md.
# Contrato: contratos/apis/core-catalogo/v0.1.0/openapi.yaml, tag availability.
# Datos: todos sintéticos, en qa/casos/PLAT-15-stock-frecuencia.md («Datos sintéticos»).
# Canales según la matriz del Gateway (contratos/gen-gateway-rutas.py): getAvailability WEB/ADMIN,
# updateStock ADMIN, decrementStock y restoreStock sólo servicio (el Gateway no los enruta).
# @duda = depende de una pregunta abierta del alcance (§8); el comentario dice cuál.

Característica: Controlar el stock y la frecuencia de canje de un beneficio
  Como orquestador del canje
  quiero descontar y devolver el stock de un beneficio validando a la vez su stock y la frecuencia del participante
  para que no se entregue sin stock, por encima de su frecuencia ni dos veces por un reintento

  Antecedentes:
    Dado que «ahora» es 2026-12-01T10:00:00-05:00
    Y los productos, canjes previos y claves de «Datos sintéticos» de PLAT-15 recién cargados
    Y un X-UIRequest válido de "prg_bim" con aud "core-catalogo" y el canal que fija la matriz del Gateway

  # ---------- Consultar la disponibilidad ----------

  @PLAT-15 @CA-01
  Escenario: sin participantId la respuesta no trae canRedeem
    Dado el canal "ADMIN"
    Cuando consulto la disponibilidad de "prd_p15n04" en "cat_bim_main" sin participantId
    Entonces la respuesta es 200
    Y "stock" es 50 y "status" es "ACTIVE"
    Y "redemptionLimit" es {"enabled": true, "maxPerParticipant": 2, "periodDays": 30}
    Y el cuerpo no tiene "canRedeem"

  @PLAT-15 @CA-02
  Esquema del escenario: canRedeem según los canjes del participante en el período
    Dado el canal "WEB" con el participante "<participante>"
    Cuando consulto la disponibilidad de "prd_p15n04" con participantId "<participante>"
    Entonces la respuesta es 200
    Y "stock" es 50 y "canRedeem" es <canRedeem>

    Ejemplos:
      | participante | canjes en el período | canRedeem |
      | prt_sint02   | 1 de 2               | true      |
      | prt_sint01   | 2 de 2               | false     |

  @PLAT-15 @CA-03
  Escenario: sin stock no se puede canjear
    Cuando consulto la disponibilidad de "prd_p15n03" con participantId "prt_sint02"
    Entonces la respuesta es 200
    Y "stock" es 0 y "canRedeem" es false

  @PLAT-15 @CA-04 @duda
  Escenario: un producto inactivo
    # P-06: el contrato dice que canRedeem es «stock + frecuencia» y no menciona el estado.
    Cuando consulto la disponibilidad de "prd_p15n06" con participantId "prt_sint02"
    Entonces la respuesta es 200
    Y "status" es "INACTIVE" y "stock" es 10
    Y "canRedeem" es el que fije P-06

  # ---------- Descontar: stock ----------

  @PLAT-15 @CA-05
  Escenario: stock igual a la cantidad deja el stock en 0
    Cuando el orquestador descuenta 3 de "prd_p15n01" (stock 3) con la clave K02
    Entonces la respuesta es 200 y "stock" es 0

  @PLAT-15 @CA-06
  Esquema del escenario: sin stock suficiente no se descuenta
    Cuando el orquestador descuenta <cantidad> de "<producto>" (stock <stock>) con la clave <clave>
    Entonces la respuesta es 422 con type "https://apis.promotick.com/problems/out-of-stock"
    Y el stock de "<producto>" sigue en <stock>
    Y no hay canje registrado con la referencia de <clave>

    Ejemplos:
      | producto   | stock | cantidad | clave |
      | prd_p15n01 | 3     | 4        | K11   |
      | prd_p15n03 | 0     | 1        | K12   |

  @PLAT-15 @CA-07
  Esquema del escenario: la cantidad mínima es 1
    Cuando el orquestador descuenta <cantidad> de "prd_p15n01" (stock 3) con la clave <clave>
    Entonces la respuesta es <código>
    Y el stock de "prd_p15n01" queda en <stock final>

    Ejemplos:
      | cantidad | clave | código | stock final |
      | 1        | K13   | 200    | 2           |
      | 0        | K14   | 400    | 3           |

  # ---------- Descontar: frecuencia ----------

  @PLAT-15 @CA-08
  Escenario: uno por debajo del máximo descuenta y agota el cupo
    Dado que "prt_sint02" tiene 1 canje de "prd_p15n04" en los últimos 30 días (máximo 2)
    Cuando el orquestador descuenta 1 de "prd_p15n04" para "prt_sint02" con la clave K15
    Entonces la respuesta es 200 y "stock" es 49
    Y después "canRedeem" de "prt_sint02" en "prd_p15n04" es false

  @PLAT-15 @CA-09
  Escenario: en el máximo de la frecuencia no se descuenta
    Dado que "prt_sint01" tiene 2 canjes de "prd_p15n04" en los últimos 30 días (máximo 2)
    Cuando el orquestador descuenta 1 de "prd_p15n04" para "prt_sint01" con la clave K16
    Entonces la respuesta es 422 con type "https://apis.promotick.com/problems/redemption-frequency-exceeded"
    Y el stock de "prd_p15n04" sigue en 50

  @PLAT-15 @CA-10
  Escenario: un canje de hace 30 días y 1 ms ya no cuenta
    Dado que "prt_p15a03" tiene un canje de "prd_p15n04" del 2026-11-01T09:59:59.999-05:00 y otro del 2026-11-25
    Cuando el orquestador descuenta 1 de "prd_p15n04" para "prt_p15a03" con la clave K17
    Entonces la respuesta es 200 y "stock" es 49

  @PLAT-15 @CA-11 @duda
  Esquema del escenario: borde del período de 30 días
    # P-02: el contrato sólo dice «periodDays: duración del período en días»; no fija si el período es móvil
    # ni si el instante exacto cuenta. El lado de 30 días menos 1 ms se apoya en S-03 (período móvil).
    Dado que "<participante>" tiene un canje de "prd_p15n04" del <instante> y otro del 2026-11-25
    Cuando el orquestador descuenta 1 de "prd_p15n04" para "<participante>" con la clave <clave>
    Entonces la respuesta es <esperado>

    Ejemplos:
      | participante | instante                      | clave | esperado                                   |
      | prt_p15a02   | 2026-11-01T10:00:00.001-05:00 | K19   | 422 redemption-frequency-exceeded (S-03)   |
      | prt_p15a01   | 2026-11-01T10:00:00.000-05:00 | K18   | el que fije P-02                           |

  @PLAT-15 @CA-12
  Escenario: con la frecuencia desactivada no hay límite
    Dado que "prt_sint01" tiene 5 canjes de "prd_p15n05" en los últimos 30 días y la frecuencia está desactivada
    Cuando el orquestador descuenta 1 de "prd_p15n05" para "prt_sint01" con la clave K20
    Entonces la respuesta es 200 y "stock" es 49

  @PLAT-15 @CA-13 @duda
  Escenario: cantidad 2 con un canje de 2 en el período
    # P-03: no se sabe si la frecuencia cuenta canjes (200, stock 48) o unidades (422).
    Dado que "prt_sint02" tiene 1 canje de "prd_p15n04" en los últimos 30 días (máximo 2)
    Cuando el orquestador descuenta 2 de "prd_p15n04" para "prt_sint02" con la clave K21
    Entonces la respuesta es la que fije P-03

  @PLAT-15 @CA-14 @duda
  Escenario: fallan a la vez el stock y la frecuencia
    # P-07: el contrato no fija qué type gana; Bim valida el stock (-3) antes que la frecuencia (-4).
    Dado que "prt_sint01" tiene 2 canjes de "prd_p15n04" en los últimos 30 días (máximo 2)
    Cuando el orquestador descuenta 51 de "prd_p15n04" (stock 50) para "prt_sint01" con la clave K22
    Entonces la respuesta es 422 con el type que fije P-07
    Y el stock de "prd_p15n04" sigue en 50

  @PLAT-15 @CA-15 @duda
  Escenario: descontar un producto inactivo
    # P-06: decrementStock no documenta ningún type para un producto INACTIVE.
    Cuando el orquestador descuenta 1 de "prd_p15n06" (INACTIVE, stock 10) con la clave K23
    Entonces la respuesta es la que fije P-06
    Y si no es 200, el stock de "prd_p15n06" sigue en 10

  # ---------- Idempotencia ----------

  @PLAT-15 @CA-16
  Escenario: misma clave y mismo cuerpo no descuenta dos veces
    Cuando el orquestador descuenta 1 de "prd_p15n01" (stock 3) con la clave K01
    Y repite la misma petición con la clave K01 y el mismo cuerpo
    Entonces las dos respuestas son 200 con "stock" 2
    Y la disponibilidad de "prd_p15n01" da "stock" 2
    Y hay un solo canje registrado con la referencia "ord_p15_0001"

  @PLAT-15 @CA-17
  Escenario: misma clave y otro cuerpo da 409
    Dado que el orquestador ya descontó 1 de "prd_p15n01" con la clave K01
    Cuando repite la clave K01 con quantity 2
    Entonces la respuesta es 409
    Y el stock de "prd_p15n01" sigue en 2

  # ---------- Restaurar ----------

  @PLAT-15 @CA-18
  Escenario: devolver tras descontar recupera la unidad
    Cuando el orquestador descuenta 1 de "prd_p15n02" (stock 1) con la clave K03 y la referencia "ord_p15_0003"
    Entonces la respuesta es 200 y "stock" es 0
    Cuando el orquestador devuelve el mismo cuerpo con la clave K04
    Entonces la respuesta es 200 y "stock" es 1

  @PLAT-15 @CA-19
  Escenario: devolver dos veces con la misma clave no suma dos veces
    Dado el descuento y la devolución de CA-18
    Cuando el orquestador repite la devolución con la clave K04
    Entonces la respuesta es 200 y "stock" es 1

  @PLAT-15 @CA-20 @duda
  Escenario: devolver dos veces la misma referencia con otra clave
    # P-05: restoreStock no tiene 422 ni dice qué pasa con una referencia ya devuelta.
    Dado el descuento y la devolución de CA-18
    Cuando el orquestador devuelve otra vez "ord_p15_0003" con la clave K05
    Entonces la respuesta es la que fije P-05
    Y el stock de "prd_p15n02" no pasa de 1

  @PLAT-15 @CA-21 @duda
  Escenario: devolver un canje libera el cupo de frecuencia
    # P-04: no se sabe si un canje revertido sigue contando para la frecuencia.
    Dado que "prt_sint01" tiene 2 canjes de "prd_p15n04" en los últimos 30 días, uno con la referencia "ord_p15_0102"
    Cuando el orquestador devuelve 1 de "prd_p15n04" para "prt_sint01" con la referencia "ord_p15_0102" y la clave K10
    Entonces la respuesta es 200 y "stock" es 51
    Y "canRedeem" de "prt_sint01" en "prd_p15n04" es el que fije P-04

  # ---------- Concurrencia ----------

  @PLAT-15 @CA-22
  Escenario: dos descuentos simultáneos de la última unidad
    Dado "prd_p15n02" con stock 1
    Cuando el orquestador descuenta a la vez 1 para "prt_sint01" con K06 y 1 para "prt_sint02" con K07
    Entonces exactamente una respuesta es 200 con "stock" 0
    Y la otra es 422 con type "https://apis.promotick.com/problems/out-of-stock"
    Y el stock de "prd_p15n02" queda en 0 con un solo canje registrado

  @PLAT-15 @CA-23
  Escenario: dos descuentos simultáneos del mismo participante con un solo cupo
    Dado que "prt_sint02" tiene 1 canje de "prd_p15n04" en los últimos 30 días (máximo 2)
    Cuando el orquestador descuenta a la vez 1 para "prt_sint02" con K08 y 1 para "prt_sint02" con K09
    Entonces exactamente una respuesta es 200
    Y la otra es 422 con type "https://apis.promotick.com/problems/redemption-frequency-exceeded"
    Y el stock de "prd_p15n04" queda en 49

  # ---------- Fijar el stock (operador) ----------

  @PLAT-15 @CA-24
  Escenario: el operador repone el stock
    Dado el canal "ADMIN"
    Cuando fijo el stock de "prd_p15n03" en 40 con el motivo "Reposición sintética de diciembre"
    Entonces la respuesta es 200 y "stock" es 40
    Y después "canRedeem" de "prt_sint02" en "prd_p15n03" es true

  @PLAT-15 @CA-25
  Esquema del escenario: fronteras del stock fijado
    Dado el canal "ADMIN"
    Cuando fijo el stock de "prd_p15n03" con <cuerpo>
    Entonces la respuesta es <código>
    Y el stock de "prd_p15n03" queda en <stock final>

    Ejemplos:
      | cuerpo                                       | código | stock final |
      | {"stock": 0, "reason": "Ajuste sintético"}   | 200    | 0           |
      | {"stock": -1, "reason": "Ajuste sintético"}  | 400    | 0           |
      | {"stock": 40}                                | 400    | 0           |

  @PLAT-15 @CA-26 @duda
  Escenario: un beneficio sin límite de stock
    # P-01 y épica C-E14: Bim usa stock -1 para «sin límite»; el contrato pide stock >= 0 (CA-25).
    Dado un beneficio de la aplicación de referencia sin límite de stock
    Cuando el operador lo configura en la plataforma
    Entonces el resultado es el que fije P-01

  # ---------- Seguridad y tenant ----------

  @PLAT-15 @CA-27
  Esquema del escenario: credenciales no válidas dan 401
    Dado <variante>
    Cuando hago la petición de CA-27 sobre "prd_p15n01"
    Entonces la respuesta es 401
    Y el stock de "prd_p15n01" sigue en 3

    Ejemplos:
      | variante                                                        |
      | un X-UIRequest firmado con una llave que no es la del Gateway    |
      | un X-UIRequest con aud "core-puntos"                             |
      | un X-UIRequest caducado (exp = «ahora» − 1 s)                    |
      | un X-UIRequest con un jti ya usado en una petición anterior      |
      | una petición sin Authorization                                   |

  @PLAT-15 @CA-28
  Esquema del escenario: un catálogo de otro tenant da 403
    Dado un X-UIRequest de "prg_bim"
    Cuando <operación> de "prd_p15t01" en "cat_el-tornillo_main"
    Entonces la respuesta es 403
    Y el stock de "prd_p15t01" sigue en 10

    Ejemplos:
      | operación                                 |
      | consulto la disponibilidad                |
      | el orquestador descuenta 1 con la clave K25 |

  @PLAT-15 @CA-29
  Esquema del escenario: un producto o catálogo que no existe en el tenant da 404
    Cuando consulto la disponibilidad de "<producto>" en "<catálogo>"
    Entonces la respuesta es 404

    Ejemplos:
      | producto   | catálogo     |
      | prd_p15n99 | cat_bim_main |
      | prd_p15t01 | cat_bim_main |
      | prd_p15n01 | cat_p15x99   |

  @PLAT-15 @CA-30 @duda
  Esquema del escenario: un llamador que no es el orquestador ni un admin da 403
    # P-08: no se sabe qué dato del JWT interno identifica al orquestador.
    # P-10: la guía dice que la matriz de canales es del Gateway, no de los Cores.
    Dado <llamador>
    Cuando <operación> sobre "prd_p15n01"
    Entonces la respuesta es 403
    Y el stock de "prd_p15n01" sigue en 3

    Ejemplos:
      | llamador                                  | operación                                  |
      | el token de un participante, canal "WEB"  | descuenta 1 con la clave K27               |
      | el token de un participante, canal "WEB"  | devuelve 1 con la clave K28                |
      | el canal "WEB"                            | fija el stock en 40                        |

  @PLAT-15 @CA-31
  Escenario: un fallo interno no deja cambios
    Dado que la base de datos falla al registrar el canje
    Cuando el orquestador descuenta 1 de "prd_p15n01" con la clave K29 y el X-Correlation-Id "c0rr-p15-31"
    Entonces la respuesta es 500 con "correlationId" "c0rr-p15-31"
    Y el stock de "prd_p15n01" sigue en 3 sin canje registrado
