package com.promotick.plataforma.programa.api.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.promotick.plataforma.programa.api.ContratoPrograma;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * PLAT-2 · F5 · sólo el Gateway llama a getProgramByDomain (CA-15 a CA-17), por MockMvc.
 * duda P-02: tokens, emisor, claim de identidad y tolerancia 0 s son la propuesta D-06 y D-07 ({@link TokensDePrueba}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(RelojDePrueba.class)
@Tag("PLAT-2")
class ProgramaPorDominioSeguridadTest {

    private static final String PROBLEMS = "https://apis.promotick.com/problems/"; // duda P-03, propuesta D-04
    private static final String CORRELACION = "c0rr-p2n-01";
    private static final String BIM = "bim.puntos.promotick.com";

    private final MockMvc mvc;

    ProgramaPorDominioSeguridadTest(MockMvc mvc) {
        this.mvc = mvc;
    }

    @DynamicPropertySource
    static void seguridad(DynamicPropertyRegistry registro) {
        TokensDePrueba.propiedades(registro);
    }

    private static String ruta(String dominio) {
        return "/api/v1/domains/" + dominio + "/program";
    }

    private static MockHttpServletRequestBuilder peticion(String dominio) {
        return get(URI.create(ruta(dominio))).header("X-Correlation-Id", CORRELACION);
    }

    private static MockHttpServletRequestBuilder conToken(String dominio, String token) {
        return peticion(dominio).header("Authorization", "Bearer " + token);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {BIM, "BIM.puntos.promotick.com"})
    @DisplayName("CA-15 · sin Authorization da 401 unauthorized, también con un dominio no válido")
    void ca15(String dominio) throws Exception {
        MvcResult r = mvc.perform(peticion(dominio))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(PROBLEMS + "unauthorized"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.correlationId").value(CORRELACION))
                .andExpect(jsonPath("$.programId").doesNotExist())
                .andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"tok-otra-llave", "tok-gateway-caducado", "tok-otro-emisor", "tok-mal-formado"})
    @DisplayName("CA-16 · otra llave, caducado, otro emisor o mal formado dan 401")
    void ca16_noValido(String nombre) throws Exception {
        // duda P-02: propuesta D-06 y D-07 (tolerancia 0 s).
        String token = switch (nombre) {
            case "tok-otra-llave" -> TokensDePrueba.TOK_OTRA_LLAVE;
            case "tok-gateway-caducado" -> TokensDePrueba.TOK_GATEWAY_CADUCADO;
            case "tok-otro-emisor" -> TokensDePrueba.TOK_OTRO_EMISOR;
            default -> TokensDePrueba.TOK_MAL_FORMADO;
        };
        MvcResult r = mvc.perform(conToken(BIM, token))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(PROBLEMS + "unauthorized"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.correlationId").value(CORRELACION))
                .andExpect(jsonPath("$.programId").doesNotExist())
                .andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }

    @Test
    @DisplayName("CA-16 · el token del Gateway que caduca en 1 s todavía da 200")
    void ca16_alLimite() throws Exception {
        // duda P-02: propuesta D-07 (tolerancia 0 s); «ahora» fijo con RelojDePrueba.
        MvcResult r = mvc.perform(conToken(BIM, TokensDePrueba.TOK_GATEWAY_AL_LIMITE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.programId").value("prg_bim"))
                .andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }

    @Test
    @DisplayName("CA-17 · otro servicio o un participante dan 403 con el mismo cuerpo, exista o no el dominio")
    void ca17() throws Exception {
        // duda P-02: qué claim identifica al Gateway; propuesta D-06 y D-08.
        List<List<Object>> cuerpos = new ArrayList<>();
        for (String token : new String[] {TokensDePrueba.TOK_CORE_PUNTOS, TokensDePrueba.TOK_PARTICIPANTE}) {
            for (String dominio : new String[] {BIM, "p2n99.puntos.promotick.com"}) {
                MvcResult r = mvc.perform(conToken(dominio, token))
                        .andExpect(status().isForbidden())
                        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.type").value(PROBLEMS + "forbidden"))
                        .andExpect(jsonPath("$.status").value(403))
                        .andExpect(jsonPath("$.programId").doesNotExist())
                        .andReturn();
                ContratoPrograma.cumple(ruta(dominio), r);
                String cuerpo = r.getResponse().getContentAsString();
                cuerpos.add(List.of(String.valueOf(JsonPath.<Object>read(cuerpo, "$.type")),
                        String.valueOf(JsonPath.<Object>read(cuerpo, "$.title")),
                        String.valueOf((Object) JsonPath.parse(cuerpo).read("$.detail", Object.class))));
            }
        }
        assertThat(cuerpos).as("type, title y detail iguales en los cuatro ejemplos").containsOnly(cuerpos.get(0));
    }

    @Test
    @Tag("regresion") // PLAT-22 · PLAT-2 CA-17
    @DisplayName("CA-17 · un token con el sub del Gateway pero otro llamador en azp da 403")
    void ca17SubDelGatewayOtroLlamador() throws Exception {
        MvcResult r = mvc.perform(conToken(BIM, TokensDePrueba.TOK_SUB_GATEWAY_AZP_CORE_PUNTOS))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(PROBLEMS + "forbidden"))
                .andExpect(jsonPath("$.programId").doesNotExist())
                .andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }
}
