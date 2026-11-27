package com.promotick.plataforma.programa.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.promotick.plataforma.programa.api.seguridad.RelojDePrueba;
import com.promotick.plataforma.programa.api.seguridad.TokensDePrueba;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * PLAT-2 · F4 · getProgramByDomain por MockMvc, CA-01 a CA-14, con los programas de import.sql y tok-gateway.
 * Cada respuesta se valida además contra el contrato (CA-19, {@link ContratoPrograma}). Las URI se mandan tal
 * cual ({@link URI}), sin que MockMvc las codifique.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(RelojDePrueba.class)
@Tag("PLAT-2")
class ProgramaPorDominioApiTest {

    private static final String PROBLEMS = "https://apis.promotick.com/problems/"; // duda P-03, propuesta D-04
    private static final String CORRELACION = "c0rr-p2n-01";
    private static final String BIM = "bim.puntos.promotick.com";

    private final MockMvc mvc;

    ProgramaPorDominioApiTest(MockMvc mvc) {
        this.mvc = mvc;
    }

    @DynamicPropertySource
    static void seguridad(DynamicPropertyRegistry registro) {
        TokensDePrueba.propiedades(registro);
    }

    private static String ruta(String dominio) {
        return "/api/v1/domains/" + dominio + "/program";
    }

    private static MockHttpServletRequestBuilder peticionA(String path) {
        return get(URI.create(path)).header("Authorization", "Bearer " + TokensDePrueba.TOK_GATEWAY);
    }

    private ResultActions pedir(String dominio) throws Exception {
        return mvc.perform(peticionA(ruta(dominio)).header("X-Correlation-Id", CORRELACION));
    }

    private ResultActions programa(ResultActions r, String tenant, String programa, String estado) throws Exception {
        return r.andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.tenantId").value(tenant))
                .andExpect(jsonPath("$.programId").value(programa))
                .andExpect(jsonPath("$.status").value(estado));
    }

    private ResultActions problema(ResultActions r, int codigo, String tipo) throws Exception {
        return r.andExpect(status().is(codigo))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(PROBLEMS + tipo))
                .andExpect(jsonPath("$.status").value(codigo))
                .andExpect(jsonPath("$.correlationId").value(CORRELACION))
                .andExpect(jsonPath("$.tenantId").doesNotExist())
                .andExpect(jsonPath("$.programId").doesNotExist());
    }

    @Test
    @DisplayName("CA-01 · el dominio de bim da 200 con su ProgramByDomain y sin X-UIRequest")
    void ca01() throws Exception {
        MvcResult r = programa(pedir(BIM), "bim", "prg_bim", "ACTIVE")
                .andExpect(jsonPath("$.defaultCatalogId").value("cat_bim_main"))
                .andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }

    @Test
    @DisplayName("CA-02 · el dominio de el-tornillo da 200 con prg_el-tornillo")
    void ca02() throws Exception {
        String dominio = "el-tornillo.puntos.promotick.com";
        MvcResult r = programa(pedir(dominio), "el-tornillo", "prg_el-tornillo", "ACTIVE")
                .andExpect(jsonPath("$.defaultCatalogId").value("cat_el-tornillo_main"))
                .andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @Test
    @DisplayName("CA-03 · un programa SUSPENDED da 200 con status SUSPENDED")
    void ca03() throws Exception {
        String dominio = "p2n01.puntos.promotick.com";
        MvcResult r = programa(pedir(dominio), "p2n01", "prg_p2n01", "SUSPENDED").andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @Test
    @DisplayName("CA-04 · un programa DECOMMISSIONED da 200 con status DECOMMISSIONED")
    void ca04() throws Exception {
        // duda P-01: propuesta D-05 (sigue resolviendo, con su estado).
        String dominio = "p2n02.puntos.promotick.com";
        MvcResult r = programa(pedir(dominio), "p2n02", "prg_p2n02", "DECOMMISSIONED").andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @Test
    @DisplayName("CA-05 · un dominio sin programa da 404 domain-not-found con correlationId")
    void ca05() throws Exception {
        String dominio = "p2n99.puntos.promotick.com";
        MvcResult r = problema(pedir(dominio), 404, "domain-not-found").andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"www.bim.puntos.promotick.com", "puntos.promotick.com"})
    @DisplayName("CA-06 · el dominio padre y un subdominio dan 404")
    void ca06(String dominio) throws Exception {
        // duda P-05: propuesta D-09 (coincidencia exacta, sin comodines).
        MvcResult r = problema(pedir(dominio), 404, "domain-not-found").andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @Test
    @DisplayName("CA-07 · ni la query, ni X-UIRequest, ni Host cambian el programa")
    void ca07() throws Exception {
        String uiRequest = TokensDePrueba.uiRequest(Map.of("tenantId", "el-tornillo", "programId",
                "prg_el-tornillo", "catalogId", "cat_el-tornillo_main", "aud", "core-programa"));
        MvcResult r = programa(mvc.perform(peticionA(ruta(BIM) + "?programId=prg_el-tornillo")
                        .header("X-Correlation-Id", CORRELACION)
                        .header("X-UIRequest", uiRequest)
                        .header("Host", "el-tornillo.puntos.promotick.com")), "bim", "prg_bim", "ACTIVE")
                .andExpect(jsonPath("$.defaultCatalogId").value("cat_bim_main"))
                .andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }

    @ParameterizedTest(name = "etiqueta de {0}")
    @ValueSource(ints = {63, 64})
    @DisplayName("CA-08 · etiqueta de 63 da 200 y de 64 da 400 invalid-domain")
    void ca08(int longitud) throws Exception {
        String dominio = "a".repeat(longitud) + ".puntos.promotick.com";
        ResultActions r = pedir(dominio);
        if (longitud == 63) {
            programa(r, "p2n03", "prg_p2n03", "ACTIVE");
        } else {
            problema(r, 400, "invalid-domain");
        }
        ContratoPrograma.cumple(ruta(dominio), r.andReturn());
    }

    @ParameterizedTest(name = "última etiqueta de {0} → {1}")
    @CsvSource({"49, 404, domain-not-found", "50, 400, invalid-domain"})
    @DisplayName("CA-09 · 253 caracteres da 404 y 254 da 400")
    void ca09(int ultima, int codigo, String tipo) throws Exception {
        String dominio = "a".repeat(63) + "." + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(ultima)
                + ".example.com";
        MvcResult r = problema(pedir(dominio), codigo, tipo).andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "a.example.com, 404, domain-not-found",
        "p2n--x.example.com, 404, domain-not-found",
        "127.0.0.1, 404, domain-not-found",
        "localhost, 400, invalid-domain",
        "-p2n.example.com, 400, invalid-domain",
        "p2n-.example.com, 400, invalid-domain",
        "p2n_x.example.com, 400, invalid-domain",
        "p2n..example.com, 400, invalid-domain",
        ".p2n.example.com, 400, invalid-domain"})
    @DisplayName("CA-10 · la forma del hostname da 404 o 400")
    void ca10(String dominio, int codigo, String tipo) throws Exception {
        MvcResult r = problema(pedir(dominio), codigo, tipo).andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"BIM.puntos.promotick.com", "bim.puntos.promotick.com.", "bim.puntos.promotick.com:443",
        "https:bim.puntos.promotick.com"})
    @DisplayName("CA-11 · un dominio sin normalizar da 400 y nunca prg_bim")
    void ca11(String dominio) throws Exception {
        MvcResult r = problema(pedir(dominio), 400, "invalid-domain").andReturn();
        ContratoPrograma.cumple(ruta(dominio), r);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"bim%2Epuntos.promotick.com", "%62im.puntos.promotick.com", "b%C3%ADm.example.com"})
    @DisplayName("CA-12 · un dominio codificado da 400 aunque decodifique a uno registrado")
    void ca12(String dominio) throws Exception {
        MvcResult r = problema(pedir(dominio), 400, "invalid-domain").andReturn();
        // El path crudo no casa con el validador: se valida contra la respuesta 400 de la operación.
        ContratoPrograma.cumple(ruta(BIM), r);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
        "/api/v1/domains/bim.puntos.promotick.com/admin/program",
        "/api/v1/domains/https://bim.puntos.promotick.com/program",
        "/api/v1/domains/bim.puntos.promotick.com%2Fx/program",
        "/api/v1/domains/../programs/prg_bim"})
    @DisplayName("CA-13 · un path con segmentos de más da 400 sin datos")
    void ca13(String path) throws Exception {
        // duda P-04: propuesta D-03 (400 invalid-domain, no el 404 del enrutado).
        MvcResult r = problema(mvc.perform(peticionA(path).header("X-Correlation-Id", CORRELACION)), 400,
                "invalid-domain").andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }

    @Test
    @DisplayName("CA-14 · sin X-Correlation-Id da 400 invalid-request")
    void ca14() throws Exception {
        MvcResult r = mvc.perform(peticionA(ruta(BIM)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(PROBLEMS + "invalid-request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.programId").doesNotExist())
                .andReturn();
        ContratoPrograma.cumple(ruta(BIM), r);
    }
}
