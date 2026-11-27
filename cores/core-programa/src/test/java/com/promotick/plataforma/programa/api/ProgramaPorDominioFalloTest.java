package com.promotick.plataforma.programa.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.promotick.plataforma.programa.api.seguridad.RelojDePrueba;
import com.promotick.plataforma.programa.api.seguridad.TokensDePrueba;
import com.promotick.plataforma.programa.persistencia.ProgramaRepository;
import java.net.URI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** PLAT-2 · F6 · CA-18 · la base falla: 500 sin datos ni traza. Clase aparte por el {@code @MockitoBean}. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(RelojDePrueba.class)
@Tag("PLAT-2")
class ProgramaPorDominioFalloTest {

    private static final String MENSAJE = "p2n-fallo-sintetico-de-la-base";
    private static final String RUTA = "/api/v1/domains/bim.puntos.promotick.com/program";

    @MockitoBean
    private ProgramaRepository repositorio;

    private final MockMvc mvc;

    ProgramaPorDominioFalloTest(MockMvc mvc) {
        this.mvc = mvc;
    }

    @DynamicPropertySource
    static void seguridad(DynamicPropertyRegistry registro) {
        TokensDePrueba.propiedades(registro);
    }

    @Test
    @DisplayName("CA-18 · si la base falla da 500 internal-error sin datos ni traza")
    void ca18() throws Exception {
        given(repositorio.findByDominio(anyString())).willThrow(new DataAccessResourceFailureException(MENSAJE));
        MvcResult r = mvc.perform(get(URI.create(RUTA))
                        .header("Authorization", "Bearer " + TokensDePrueba.TOK_GATEWAY)
                        .header("X-Correlation-Id", "c0rr-p2n-01"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://apis.promotick.com/problems/internal-error"))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.correlationId").value("c0rr-p2n-01"))
                .andExpect(jsonPath("$.tenantId").doesNotExist())
                .andExpect(jsonPath("$.programId").doesNotExist())
                .andReturn();
        assertThat(r.getResponse().getContentAsString()).doesNotContain(MENSAJE).doesNotContain("Exception");
        ContratoPrograma.cumple(RUTA, r);
    }
}
