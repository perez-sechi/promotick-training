package com.promotick.piloto.niveles.api;

import com.promotick.piloto.niveles.dominio.Nivel;
import java.util.List;

/** Un nivel del catálogo; {@code puntosMaximos} es {@code null} en el nivel máximo. */
public record NivelDto(String codigo, String nombre, long puntosMinimos, Long puntosMaximos, List<String> beneficios) {

    public static NivelDto de(Nivel nivel) {
        return new NivelDto(nivel.name(), nivel.nombre(), nivel.puntosMinimos(), nivel.puntosMaximos(), nivel.beneficios());
    }
}
