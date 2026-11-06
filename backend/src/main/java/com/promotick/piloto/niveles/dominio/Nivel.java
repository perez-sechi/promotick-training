package com.promotick.piloto.niveles.dominio;

import java.util.List;
import java.util.Optional;

/**
 * Niveles del programa de fidelización (PIL-13). Los tramos son contiguos y
 * cubren todos los puntos desde 0; Oro no tiene tope.
 */
public enum Nivel {

    BRONCE("Bronce", 0, 999L, List.of(
            "Acceso al catálogo de premios",
            "Boletín mensual con promociones")),
    PLATA("Plata", 1_000, 4_999L, List.of(
            "Acceso al catálogo de premios",
            "Boletín mensual con promociones",
            "Envío gratuito en los canjes",
            "Campañas de puntos dobles")),
    ORO("Oro", 5_000, null, List.of(
            "Acceso al catálogo de premios",
            "Boletín mensual con promociones",
            "Envío gratuito en los canjes",
            "Campañas de puntos dobles",
            "Atención preferente",
            "Premios exclusivos de nivel Oro"));

    private final String nombre;
    private final long puntosMinimos;
    private final Long puntosMaximos;
    private final List<String> beneficios;

    Nivel(String nombre, long puntosMinimos, Long puntosMaximos, List<String> beneficios) {
        this.nombre = nombre;
        this.puntosMinimos = puntosMinimos;
        this.puntosMaximos = puntosMaximos;
        this.beneficios = beneficios;
    }

    public static Nivel paraPuntos(long puntos) {
        if (puntos < 0) {
            throw new IllegalArgumentException("Los puntos no pueden ser negativos: " + puntos);
        }
        Nivel resultado = BRONCE;
        for (Nivel nivel : values()) {
            if (puntos >= nivel.puntosMinimos) {
                resultado = nivel;
            }
        }
        return resultado;
    }

    public Optional<Nivel> siguiente() {
        int i = ordinal() + 1;
        return i < values().length ? Optional.of(values()[i]) : Optional.empty();
    }

    /** Puntos que faltan para el siguiente nivel; vacío si ya es el máximo. */
    public Optional<Long> puntosParaSiguiente(long puntos) {
        return siguiente().map(s -> Math.max(0, s.puntosMinimos - puntos));
    }

    public String nombre() {
        return nombre;
    }

    public long puntosMinimos() {
        return puntosMinimos;
    }

    /** Tope del tramo, inclusive; {@code null} para el nivel máximo. */
    public Long puntosMaximos() {
        return puntosMaximos;
    }

    public List<String> beneficios() {
        return beneficios;
    }
}
