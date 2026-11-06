package com.promotick.piloto.niveles.api;

import com.promotick.piloto.niveles.aplicacion.NivelParticipante;
import com.promotick.piloto.niveles.dominio.Nivel;
import java.time.LocalDate;

/**
 * Respuesta de {@code GET /participantes/{id}/nivel}. En el nivel máximo,
 * {@code siguienteNivel} y {@code puntosParaSiguiente} son {@code null}.
 */
public record NivelParticipanteDto(
        Long participanteId,
        String nombre,
        long puntos,
        LocalDate fechaCalculo,
        NivelDto nivel,
        NivelDto siguienteNivel,
        Long puntosParaSiguiente) {

    public static NivelParticipanteDto de(NivelParticipante np) {
        Nivel nivel = np.nivel();
        return new NivelParticipanteDto(
                np.participanteId(),
                np.nombre(),
                np.puntos(),
                np.fechaCalculo(),
                NivelDto.de(nivel),
                nivel.siguiente().map(NivelDto::de).orElse(null),
                nivel.puntosParaSiguiente(np.puntos()).orElse(null));
    }
}
