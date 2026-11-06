package com.promotick.piloto.niveles.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Tag("PIL-12")
class NivelTest {

    @ParameterizedTest(name = "{0} puntos -> {1}")
    @CsvSource({
            "0, BRONCE",
            "999, BRONCE",
            "1000, PLATA",
            "4999, PLATA",
            "5000, ORO",
            "1000000, ORO"
    })
    @DisplayName("CA-02 · tramos y fronteras 999/1.000 y 4.999/5.000")
    void nivelPorTramo(long puntos, Nivel esperado) {
        assertEquals(esperado, Nivel.paraPuntos(puntos));
    }

    @ParameterizedTest(name = "{0} puntos -> faltan {1}")
    @CsvSource({
            "0, 1000",
            "999, 1",
            "1000, 4000",
            "4999, 1"
    })
    @DisplayName("CA-01 · puntos que faltan para el siguiente nivel")
    void puntosParaSiguiente(long puntos, long faltan) {
        assertEquals(Optional.of(faltan), Nivel.paraPuntos(puntos).puntosParaSiguiente(puntos));
    }

    @Test
    @DisplayName("CA-07 · Oro es el nivel máximo")
    void oroSinSiguiente() {
        assertTrue(Nivel.ORO.siguiente().isEmpty());
        assertTrue(Nivel.ORO.puntosParaSiguiente(7_000).isEmpty());
    }

    @Test
    void puntosNegativosNoTienenNivel() {
        assertThrows(IllegalArgumentException.class, () -> Nivel.paraPuntos(-1));
    }
}
