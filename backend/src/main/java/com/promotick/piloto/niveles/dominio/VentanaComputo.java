package com.promotick.piloto.niveles.dominio;

import java.time.LocalDate;

/**
 * Qué puntos cuentan para el nivel a una fecha dada (PIL-12):
 * <ul>
 *   <li>los acreditados entre {@code hoy - 12 meses} y {@code hoy}, ambos inclusive
 *       (los de hace 12 meses y un día ya no cuentan);</li>
 *   <li>que no hayan caducado: caducan el día siguiente a su fecha de caducidad,
 *       así que el mismo día de caducidad todavía cuentan.</li>
 * </ul>
 */
public record VentanaComputo(LocalDate desde, LocalDate hasta) {

    public static final int MESES = 12;

    public static VentanaComputo al(LocalDate hoy) {
        return new VentanaComputo(hoy.minusMonths(MESES), hoy);
    }

    public boolean cuenta(LocalDate fechaAcreditacion, LocalDate fechaCaducidad) {
        boolean dentro = !fechaAcreditacion.isBefore(desde) && !fechaAcreditacion.isAfter(hasta);
        boolean vigente = fechaCaducidad == null || !fechaCaducidad.isBefore(hasta);
        return dentro && vigente;
    }
}
