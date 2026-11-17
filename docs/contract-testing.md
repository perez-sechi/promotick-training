# Patrón de contract testing (Quarkus)

Objetivo: garantizar que la implementación NUNCA diverge del contrato. Dos redes,
ambas obligatorias (sección 17.2 del documento de arquitectura):

## Red 1 — Compilación contra stubs generados

`openapi-generator-maven-plugin` (generador `jaxrs-spec`) genera las interfaces
JAX-RS y DTOs desde `apis/{api}/vX.Y.Z/openapi.yaml`. El Resource del Core
IMPLEMENTA esa interfaz: si el contrato cambia y el código no, **el build falla**.

```xml
<plugin>
  <groupId>org.openapitools</groupId>
  <artifactId>openapi-generator-maven-plugin</artifactId>
  <configuration>
    <inputSpec>${project.basedir}/../platform-contracts/apis/core-puntos/v0.1.0/openapi.yaml</inputSpec>
    <generatorName>jaxrs-spec</generatorName>
    <configOptions>
      <interfaceOnly>true</interfaceOnly>
      <useJakartaEe>true</useJakartaEe>
    </configOptions>
  </configuration>
</plugin>
```

## Red 2 — Validación de comportamiento en runtime

Test de integración `@QuarkusTest` que llama al servicio real y valida la respuesta
contra el JSON Schema del contrato (atrapa lo que la interfaz no ve: campos extra
no declarados, formatos, enums fuera de vocabulario).

```java
@QuarkusTest
class BalanceContractTest {

    private static final OpenApiInteractionValidator VALIDATOR =
        OpenApiInteractionValidator
            .createForSpecificationUrl("openapi/core-puntos.yaml") // bundle del contrato
            .build();

    @Test
    void elSaldoCumpleElContrato() {
        var response = given()
            .header("X-UIRequest", TestTokens.uiRequestFirmado())
            .header("X-Correlation-Id", "test-1")
            .queryParam("participantId", "prt_test")
        .when()
            .get("/api/v1/points/balance");

        var report = VALIDATOR.validateResponse(
            "/points/balance", Method.GET,
            toValidatorResponse(response));
        assertThat(report.hasErrors()).as(report.toString()).isFalse();
    }
}
```

Librería sugerida: `com.atlassian.oai:swagger-request-validator-restassured`
(valida request+response contra el spec). El bundle JSON del contrato se copia al
classpath del Core en el build (desde `platform-contracts`, nunca duplicado a mano).

## Regla de oro

Si un contract test falla, se corrige **el código**, no el contrato. Un cambio de
contrato solo entra por PR en `platform-contracts` con su checklist.
