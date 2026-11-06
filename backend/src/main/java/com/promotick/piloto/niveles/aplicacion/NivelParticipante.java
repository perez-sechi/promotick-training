package com.promotick.piloto.niveles.aplicacion;

import com.promotick.piloto.niveles.dominio.Nivel;
import java.time.LocalDate;

public record NivelParticipante(Long participanteId, String nombre, Nivel nivel, long puntos, LocalDate fechaCalculo) {
}
