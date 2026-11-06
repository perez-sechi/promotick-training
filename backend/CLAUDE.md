# backend · Spring Boot 4, Java 25
<!-- Capa de carpeta. Entre paréntesis, el fichero del que sale cada regla, relativo a
     src/main/java/com/promotick/piloto/niveles/ (application.properties está en src/main/resources/). -->
## Capas (el «MVC» del diagnóstico)
- Un paquete por módulo con cuatro capas: `api` → `aplicacion` → `dominio` y `persistencia`. (árbol de `niveles/`)
- `dominio`: reglas de negocio en Java puro (enum, record), sin Spring ni JPA. (`dominio/Nivel.java`, `dominio/VentanaComputo.java`)
- `aplicacion`: un `@Service` por caso de uso; usa repositorios y dominio y devuelve un record propio, no la entidad. (`aplicacion/ConsultaNivelService.java`, `aplicacion/NivelParticipante.java`)
- `api`: el controlador sólo llama al servicio y responde `XxxDto.de(...)`; nunca toca repositorios ni devuelve entidades. (`api/ParticipanteController.java`, `api/NivelParticipanteDto.java`)
- `persistencia`: entidades sin setters, constructor `protected` vacío «Para JPA», `@Table`/`@Column` en snake_case, enums `EnumType.STRING`; repositorios `JpaRepository` con consultas derivadas. (`persistencia/Participante.java`, `persistencia/MovimientoPuntosRepository.java`)
## Nombres
- Todo en español: `<Recurso>Controller`, `<Caso>Service`, `<Situación>Exception`, `<X>Dto`; DTO y valores son `record`. (`api/`, `aplicacion/`)
## Reglas
- Inyección por constructor con campos `final`; sin `@Autowired`. (`aplicacion/ConsultaNivelService.java`)
- «Hoy» sale del `Clock` inyectado, nunca de `LocalDate.now()` sin reloj. (`aplicacion/Reloj.java`)
- Lecturas con `@Transactional(readOnly = true)`; `open-in-view` está apagado: nada de carga perezosa desde `api`. (`aplicacion/ConsultaNivelService.java`, `application.properties`)
- Errores: excepción de `aplicacion` → `@ExceptionHandler` que devuelve `ErrorDto(codigo, mensaje)`, `codigo` en MAYÚSCULAS_CON_GUION_BAJO; «no existe» y «dado de baja» dan el mismo 404. (`api/ParticipanteController.java`, `api/ErrorDto.java`)
- Cada endpoint lleva `@Operation` con su historia (`PIL-xx`) y un `@ApiResponse` por respuesta de error. (`api/ParticipanteController.java`)
- Configuración propia bajo `promotick.*`, en un record `@ConfigurationProperties`. (`aplicacion/Reloj.java`)
