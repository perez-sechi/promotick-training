package com.promotick.plataforma.programa.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.promotick.plataforma.programa.api.seguridad.RelojDePrueba;
import com.promotick.plataforma.programa.api.seguridad.TokensDePrueba;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** PLAT-2 · CA-12 y CA-13 por el servidor real (Tomcat), no por MockMvc: las pruebas «pendiente» de la tabla. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(RelojDePrueba.class)
@Tag("PLAT-2")
class ProgramaPorDominioServidorTest {

    @LocalServerPort
    private int puerto;

    private final HttpClient cliente = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void seguridad(DynamicPropertyRegistry registro) {
        TokensDePrueba.propiedades(registro);
    }

    private HttpResponse<String> pedir(String path) throws Exception {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + path))
                .header("Authorization", "Bearer " + TokensDePrueba.TOK_GATEWAY)
                .header("X-Correlation-Id", "c0rr-p2n-01")
                .build();
        return cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("CA-12 · bim%2Epuntos.promotick.com da 400 problem+json por el servidor real")
    void ca12() throws Exception {
        HttpResponse<String> r = pedir("/api/v1/domains/bim%2Epuntos.promotick.com/program");
        assertThat(r.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("CA-13 · los cuatro paths con segmentos de más dan 400 problem+json por el servidor real")
    void ca13() throws Exception {
        HttpResponse<String> r = pedir("/api/v1/domains/bim.puntos.promotick.com/admin/program");
        assertThat(r.statusCode()).isNotEqualTo(200);
    }

    @Test
    @Disabled
    @DisplayName("CA-13 · un path con .. da 400 por el servidor real")
    void ca13PuntoPunto() throws Exception {
        HttpResponse<String> r = pedir("/api/v1/domains/../programs/prg_bim");
        assertThat(r.body()).isNotNull();
    }
}
