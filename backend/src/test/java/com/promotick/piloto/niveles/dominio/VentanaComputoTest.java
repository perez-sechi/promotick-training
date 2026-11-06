package com.promotick.piloto.niveles.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("PIL-12")
class VentanaComputoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 10, 15);
    private final VentanaComputo ventana = VentanaComputo.al(HOY);

    @Test
    @DisplayName("CA-03 · cuentan los puntos de hace 12 meses justos")
    void doceMesesJustosCuenta() {
        assertEquals(LocalDate.of(2025, 10, 15), ventana.desde());
        assertTrue(ventana.cuenta(LocalDate.of(2025, 10, 15), null));
        assertTrue(ventana.cuenta(HOY, null));
    }

    @Test
    @DisplayName("CA-03 · no cuentan los puntos de hace 12 meses y un día")
    void doceMesesYUnDiaNoCuenta() {
        assertFalse(ventana.cuenta(LocalDate.of(2025, 10, 14), null));
    }

    @Test
    @DisplayName("CA-03 · no cuentan acreditaciones con fecha futura")
    void futuroNoCuenta() {
        assertFalse(ventana.cuenta(HOY.plusDays(1), null));
    }

    @Test
    @DisplayName("CA-04 · los puntos caducados no cuentan; el día de caducidad sí")
    void caducidad() {
        LocalDate acreditacion = LocalDate.of(2026, 1, 10);
        assertFalse(ventana.cuenta(acreditacion, HOY.minusDays(1)));
        assertTrue(ventana.cuenta(acreditacion, HOY));
        assertTrue(ventana.cuenta(acreditacion, HOY.plusDays(30)));
    }

    @Test
    void ventanaAFinDeMesBisiesto() {
        // 29/02 menos 12 meses es 28/02: el año anterior no tiene 29 de febrero.
        assertEquals(LocalDate.of(2027, 2, 28), VentanaComputo.al(LocalDate.of(2028, 2, 29)).desde());
    }
}
