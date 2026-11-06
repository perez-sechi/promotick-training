package com.promotick.piloto.niveles.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Tag("PIL-13")
class NivelControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("CA-01 · el catálogo lista los tres niveles de menor a mayor con sus rangos")
    void catalogo() throws Exception {
        mvc.perform(get("/niveles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].codigo").value(contains("BRONCE", "PLATA", "ORO")))
                .andExpect(jsonPath("$[*].puntosMinimos").value(contains(0, 1000, 5000)))
                .andExpect(jsonPath("$[0].puntosMaximos").value(999))
                .andExpect(jsonPath("$[1].puntosMaximos").value(4999))
                .andExpect(jsonPath("$[2].puntosMaximos").value(nullValue()));
    }

    @Test
    @DisplayName("CA-02 · cada nivel incluye al menos los beneficios del anterior")
    void beneficiosAcumulativos() throws Exception {
        mvc.perform(get("/niveles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].beneficios", hasSize(2)))
                .andExpect(jsonPath("$[1].beneficios", hasSize(4)))
                .andExpect(jsonPath("$[2].beneficios", hasSize(6)));
    }
}
