package com.promotick.piloto.niveles.api;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Contra los datos sintéticos de import.sql, con "hoy" = 2026-10-15. */
@SpringBootTest
@AutoConfigureMockMvc
@Tag("PIL-12")
class ParticipanteControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("CA-01 · un participante activo ve su nivel, puntos, lo que le falta y sus beneficios")
    void participanteActivo() throws Exception {
        mvc.perform(get("/participantes/2/nivel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participanteId").value(2))
                .andExpect(jsonPath("$.nombre").value("Bruno Sintético"))
                .andExpect(jsonPath("$.puntos").value(1000))
                .andExpect(jsonPath("$.fechaCalculo").value("2026-10-15"))
                .andExpect(jsonPath("$.nivel.codigo").value("PLATA"))
                .andExpect(jsonPath("$.nivel.beneficios").value(hasItem("Envío gratuito en los canjes")))
                .andExpect(jsonPath("$.siguienteNivel.codigo").value("ORO"))
                .andExpect(jsonPath("$.puntosParaSiguiente").value(4000));
    }

    @ParameterizedTest(name = "participante {0}: {1} puntos -> {2}")
    @CsvSource({
            "1, 999, BRONCE, 1",
            "2, 1000, PLATA, 4000",
            "3, 4999, PLATA, 1",
            "8, 0, BRONCE, 1000"
    })
    @DisplayName("CA-02 · fronteras entre niveles")
    void fronteras(long id, int puntos, String nivel, int faltan) throws Exception {
        mvc.perform(get("/participantes/{id}/nivel", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos").value(puntos))
                .andExpect(jsonPath("$.nivel.codigo").value(nivel))
                .andExpect(jsonPath("$.puntosParaSiguiente").value(faltan));
    }

    @Test
    @DisplayName("CA-03 · sólo cuentan los últimos 12 meses (12 meses y un día no)")
    void ventanaDoceMeses() throws Exception {
        mvc.perform(get("/participantes/5/nivel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos").value(900))
                .andExpect(jsonPath("$.nivel.codigo").value("BRONCE"));
    }

    @Test
    @DisplayName("CA-04 · los puntos caducados no cuentan")
    void caducados() throws Exception {
        mvc.perform(get("/participantes/6/nivel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos").value(1000))
                .andExpect(jsonPath("$.nivel.codigo").value("PLATA"));
    }

    @Test
    @DisplayName("CA-05 · un participante dado de baja no tiene nivel (404)")
    void dadoDeBaja() throws Exception {
        mvc.perform(get("/participantes/7/nivel"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("PARTICIPANTE_SIN_NIVEL"));
    }

    @Test
    @DisplayName("CA-06 · un participante inexistente responde igual que uno dado de baja (404)")
    void inexistente() throws Exception {
        mvc.perform(get("/participantes/999/nivel"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("PARTICIPANTE_SIN_NIVEL"));
    }

    @Test
    @DisplayName("CA-07 · en Oro no hay siguiente nivel")
    void oro() throws Exception {
        mvc.perform(get("/participantes/4/nivel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos").value(5000))
                .andExpect(jsonPath("$.nivel.codigo").value("ORO"))
                .andExpect(jsonPath("$.nivel.puntosMaximos").value(nullValue()))
                .andExpect(jsonPath("$.siguienteNivel").value(nullValue()))
                .andExpect(jsonPath("$.puntosParaSiguiente").value(nullValue()));
    }
}
