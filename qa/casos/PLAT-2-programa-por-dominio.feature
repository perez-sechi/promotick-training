# language: es
#
# PLAT-2 · Resolver el programa al que pertenece un dominio (core-programa · getProgramByDomain)
# Fuente: docs/alcance/PLAT-2-programa-por-dominio.md y docs/specs/programa-por-dominio/spec.md.
# Datos: qa/casos/datos-sinteticos.md y la sección «Datos sintéticos» de qa/casos/PLAT-2-programa-por-dominio.md.
# «a{63}» son 63 letras «a» seguidas; los pasos lo expanden.
# Todos los «type» son la propuesta D-04 de la spec (pregunta P-03): «…/» es https://apis.promotick.com/problems/.
# No llevan @duda por eso; @duda marca los escenarios cuyo código HTTP o cuyo dato depende de una pregunta.

@PLAT-2
Característica: Resolver el programa al que pertenece un dominio
  Como Gateway de la plataforma
  quiero saber a qué programa pertenece el dominio por el que entró cada petición
  para dirigirla a su tenant y firmar su X-UIRequest sin fiarme de nada que mande el navegador

  Antecedentes:
    Dado que «ahora» es 2026-12-01T10:00:00-05:00
    Y los programas de los datos sintéticos de PLAT-2
    Y que el Gateway llama con el token "tok-gateway" y la cabecera X-Correlation-Id "c0rr-p2n-01"

  # ---------- Resolución ----------

  @CA-01
  Escenario: el dominio de bim resuelve a su programa, sin X-UIRequest
    Cuando el Gateway pide GET /api/v1/domains/bim.puntos.promotick.com/program sin X-UIRequest
    Entonces la respuesta es 200 con Content-Type "application/json"
    Y el cuerpo es {"tenantId":"bim","programId":"prg_bim","defaultCatalogId":"cat_bim_main","status":"ACTIVE"}

  @CA-02
  Escenario: cada dominio resuelve a su programa y no a otro
    Cuando el Gateway pide GET /api/v1/domains/el-tornillo.puntos.promotick.com/program
    Entonces la respuesta es 200
    Y el cuerpo es {"tenantId":"el-tornillo","programId":"prg_el-tornillo","defaultCatalogId":"cat_el-tornillo_main","status":"ACTIVE"}

  @CA-03
  Escenario: un programa suspendido se resuelve con su estado
    # ProgramByDomain: «un programa SUSPENDED se rechaza en el borde»; lo rechaza el Gateway, no el Core.
    Cuando el Gateway pide GET /api/v1/domains/p2n01.puntos.promotick.com/program
    Entonces la respuesta es 200
    Y "programId" es "prg_p2n01" y "status" es "SUSPENDED"

  @CA-04 @duda
  Escenario: un programa dado de baja se resuelve con su estado
    # P-01: el contrato admite DECOMMISSIONED en la respuesta, pero no dice si el dominio sigue resolviendo o da 404.
    Cuando el Gateway pide GET /api/v1/domains/p2n02.puntos.promotick.com/program
    Entonces la respuesta es 200
    Y "programId" es "prg_p2n02" y "status" es "DECOMMISSIONED"

  @CA-05
  Escenario: un dominio sin programa da 404
    Cuando el Gateway pide GET /api/v1/domains/p2n99.puntos.promotick.com/program
    Entonces la respuesta es 404 con Content-Type "application/problem+json"
    Y "type" es "https://apis.promotick.com/problems/domain-not-found" y "status" es 404
    Y "correlationId" es "c0rr-p2n-01"
    Y el cuerpo no tiene "tenantId" ni "programId"

  @CA-06 @duda
  Esquema del escenario: el dominio padre y un subdominio de uno registrado no resuelven
    # P-05: el contrato no habla de comodines; se propone coincidencia exacta (S-03, D-09).
    Cuando el Gateway pide GET /api/v1/domains/<dominio>/program
    Entonces la respuesta es 404 con "type" ".../domain-not-found"

    Ejemplos:
      | dominio                      |
      | www.bim.puntos.promotick.com |
      | puntos.promotick.com         |

  @CA-07
  Escenario: la única entrada es el dominio del path
    Cuando el Gateway pide GET /api/v1/domains/bim.puntos.promotick.com/program?programId=prg_el-tornillo
    Y la petición lleva un X-UIRequest de "el-tornillo" y la cabecera Host "el-tornillo.puntos.promotick.com"
    Entonces la respuesta es 200
    Y el cuerpo es el mismo que en CA-01, con "programId" "prg_bim"

  # ---------- Validación del dominio (pattern y maxLength del contrato) ----------

  @CA-08
  Esquema del escenario: una etiqueta admite hasta 63 caracteres
    Cuando el Gateway pide GET /api/v1/domains/<dominio>/program
    Entonces la respuesta es <código> con "<resultado>"

    Ejemplos:
      | dominio                    | código | resultado            |
      | a{63}.puntos.promotick.com | 200    | programId prg_p2n03  |
      | a{64}.puntos.promotick.com | 400    | type …/invalid-domain |

  @CA-09
  Esquema del escenario: el dominio admite hasta 253 caracteres en total
    # 254 tiene todas sus etiquetas de 63 o menos: sólo falla maxLength.
    Cuando el Gateway pide GET /api/v1/domains/<dominio>/program
    Entonces la respuesta es <código> con "type" "<type>"

    Ejemplos:
      | dominio                             | longitud | código | type                |
      | a{63}.b{63}.c{63}.d{49}.example.com | 253      | 404    | …/domain-not-found  |
      | a{63}.b{63}.c{63}.d{50}.example.com | 254      | 400    | …/invalid-domain    |

  @CA-10
  Esquema del escenario: la forma del hostname decide si es válido
    Cuando el Gateway pide GET /api/v1/domains/<dominio>/program
    Entonces la respuesta es <código> con "type" "<type>"

    Ejemplos:
      | dominio            | código | type               |
      | a.example.com      | 404    | …/domain-not-found |
      | p2n--x.example.com | 404    | …/domain-not-found |
      | 127.0.0.1          | 404    | …/domain-not-found |
      | localhost          | 400    | …/invalid-domain   |
      | -p2n.example.com   | 400    | …/invalid-domain   |
      | p2n-.example.com   | 400    | …/invalid-domain   |
      | p2n_x.example.com  | 400    | …/invalid-domain   |
      | p2n..example.com   | 400    | …/invalid-domain   |
      | .p2n.example.com   | 400    | …/invalid-domain   |

  @CA-11
  Esquema del escenario: el Core no normaliza: rechaza lo que el Gateway debió normalizar
    Cuando el Gateway pide GET /api/v1/domains/<dominio>/program
    Entonces la respuesta es 400 con "type" "…/invalid-domain"
    Y el cuerpo no tiene "programId"

    Ejemplos:
      | dominio                        | qué tiene   |
      | BIM.puntos.promotick.com       | mayúsculas  |
      | bim.puntos.promotick.com.      | punto final |
      | bim.puntos.promotick.com:443   | puerto      |
      | https:bim.puntos.promotick.com | esquema     |

  @CA-12
  Esquema del escenario: un dominio codificado se rechaza aunque decodifique a uno registrado
    # Spring decodifica las variables de path; la spec valida el segmento crudo (D-02).
    Cuando el Gateway pide GET /api/v1/domains/<dominio>/program, sin decodificar
    Entonces la respuesta es 400 con "type" "…/invalid-domain"
    Y el cuerpo no tiene "programId"

    Ejemplos:
      | dominio                    | decodifica a              |
      | bim%2Epuntos.promotick.com | bim.puntos.promotick.com  |
      | %62im.puntos.promotick.com | bim.puntos.promotick.com  |
      | b%C3%ADm.example.com       | bím.example.com           |

  @CA-13 @duda
  Esquema del escenario: un path con segmentos de más no llega a ningún programa
    # P-04: el contrato pide 400 «en ambas capas»; el enrutado de Spring daría 404 y el servidor, 400 sin Problem (D-03).
    Cuando el Gateway pide GET <path>, tal cual
    Entonces la respuesta es 400 con Content-Type "application/problem+json"
    Y el cuerpo no tiene "programId"

    Ejemplos:
      | path                                                    |
      | /api/v1/domains/bim.puntos.promotick.com/admin/program  |
      | /api/v1/domains/https://bim.puntos.promotick.com/program |
      | /api/v1/domains/bim.puntos.promotick.com%2Fx/program    |
      | /api/v1/domains/../programs/prg_bim                     |

  # ---------- Cabeceras y seguridad ----------

  @CA-14
  Escenario: sin X-Correlation-Id la petición está mal formada
    Cuando el Gateway pide GET /api/v1/domains/bim.puntos.promotick.com/program sin X-Correlation-Id
    Entonces la respuesta es 400 con "type" "…/invalid-request"
    Y el cuerpo no tiene "programId"

  @CA-15
  Esquema del escenario: sin token da 401 antes de mirar el dominio
    Cuando se pide GET /api/v1/domains/<dominio>/program sin Authorization
    Entonces la respuesta es 401 con "type" "…/unauthorized" y "correlationId" "c0rr-p2n-01"

    Ejemplos:
      | dominio                  |
      | bim.puntos.promotick.com |
      | BIM.puntos.promotick.com |

  @CA-16 @duda
  Esquema del escenario: un token que no es válido da 401
    # P-02: emisor, llave y tolerancia de reloj sin decidir; se prueba la propuesta D-06 y D-07 (tolerancia 0 s).
    Cuando se pide GET /api/v1/domains/bim.puntos.promotick.com/program con el token "<token>"
    Entonces la respuesta es <código>

    Ejemplos:
      | token                  | qué tiene                    | código |
      | tok-otra-llave         | firma de otra llave          | 401    |
      | tok-gateway-caducado   | exp = «ahora» − 1 s          | 401    |
      | tok-otro-emisor        | iss que no es el configurado | 401    |
      | tok-mal-formado        | «p2n-no-es-un-jwt»           | 401    |
      | tok-gateway-al-limite  | exp = «ahora» + 1 s          | 200    |

  @CA-17 @duda
  Esquema del escenario: sólo el Gateway puede llamar, y el 403 no revela si el dominio existe
    # gen-gateway-rutas.py: getProgramByDomain es ["SRV"]; P-02: qué claim identifica al Gateway.
    Cuando se pide GET /api/v1/domains/<dominio>/program con el token "<token>"
    Entonces la respuesta es 403 con "type" "…/forbidden"
    Y "type", "title" y "detail" son iguales en los cuatro ejemplos

    Ejemplos:
      | token             | dominio                    |
      | tok-core-puntos   | bim.puntos.promotick.com   |
      | tok-core-puntos   | p2n99.puntos.promotick.com |
      | tok-participante  | bim.puntos.promotick.com   |
      | tok-participante  | p2n99.puntos.promotick.com |

  # ---------- Fallo y contrato ----------

  @CA-18
  Escenario: si la base de datos falla no hay datos ni traza
    Dado que la base de datos falla al buscar un programa
    Cuando el Gateway pide GET /api/v1/domains/bim.puntos.promotick.com/program
    Entonces la respuesta es 500 con "type" "…/internal-error" y "correlationId" "c0rr-p2n-01"
    Y el cuerpo no tiene "tenantId", "programId" ni el mensaje de la excepción

  @CA-19
  Escenario: todas las respuestas cumplen el contrato
    Cuando se repiten las peticiones de CA-01 a CA-18
    Entonces cada 200 cumple el schema "ProgramByDomain" con Content-Type "application/json"
    Y cada error cumple el schema "Problem" con Content-Type "application/problem+json"
    Y "status" es igual al código HTTP
    Y "correlationId" está cuando la petición llevó X-Correlation-Id

  # ---------- Regresión ----------

  @CA-17 @PLAT-22 @regresion
  Escenario: el sub del Gateway no basta si el llamador es otro
    Dado un token con "sub" "p2n-gateway" y "azp" "p2n-core-puntos"
    Cuando pide GET /api/v1/domains/bim.puntos.promotick.com/program
    Entonces la respuesta es 403 "…/forbidden" sin "programId"
