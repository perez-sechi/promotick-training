package com.promotick.plataforma.programa.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * PLAT-2 · F4 · la operación getProgramByDomain por MockMvc, con los programas de import.sql.
 * Cada respuesta se valida además contra el contrato (CA-19, {@link ContratoPrograma}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Tag("PLAT-2")
class ProgramaPorDominioApiTest {

    private static final String PROBLEMS = "https://apis.promotick.com/problems/"; // duda P-03, propuesta D-04
    private static final String CORRELACION = "c0rr-p2n-01";
    // tok-gateway de los casos. En F5 pasa a ser el JWT firmado con LlaveDePrueba (TokensDePrueba).
    private static final String TOK_GATEWAY = "tok-gateway";

    private final MockMvc mvc;

    ProgramaPorDominioApiTest(MockMvc mvc) {
        this.mvc = mvc;
    }

    private static String ruta(String dominio) {
        return "/api/v1/domains/" + dominio + "/program";
    }

    private static MockHttpServletRequestBuilder peticion(String dominio) {
        return get(ruta(dominio)).header("X-Correlation-Id", CORRELACION);
    }

    @Test
    @DisplayName("CA-01 · el dominio de bim da 200 con su ProgramByDomain y sin X-UIRequest")
    void ca01() throws Exception {
        String dominio = "bim.puntos.promotick.com";
        MvcResult r = mvc.perform(peticion(dominio).header("Authorization", "Bearer " + TOK_GATEWAY))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.tenantId").value("bim"))
                .andExpect(jsonPath("$.programId").value("prg_bim"))
                .andExpect(jsonPath("$.defaultCatalogId").value("cat_bim_main"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @Test
    @DisplayName("CA-08 · una etiqueta de 64 caracteres da 400 invalid-domain sin datos")
    void ca08_64() throws Exception {
        String dominio = "a".repeat(64) + ".puntos.promotick.com";
        MvcResult r = mvc.perform(peticion(dominio).header("Authorization", "Bearer " + TOK_GATEWAY))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(PROBLEMS + "invalid-domain"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.correlationId").value(CORRELACION))
                .andExpect(jsonPath("$.programId").doesNotExist())
                .andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @Test
    @DisplayName("CA-15 · sin Authorization da 401 unauthorized, también con un dominio no válido")
    void ca15() throws Exception {
        for (String dominio : new String[] {"bim.puntos.promotick.com", "BIM.puntos.promotick.com"}) {
            MvcResult r = mvc.perform(peticion(dominio))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.type").value(PROBLEMS + "unauthorized"))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.programId").doesNotExist())
                    .andReturn();
            ContratoPrograma.cumple(ruta(dominio), r);
        }
    }
}
