package com.promotick.piloto.niveles.persistencia;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoPuntosRepository extends JpaRepository<MovimientoPuntos, Long> {

    /** Acreditaciones del participante con fecha entre {@code desde} y {@code hasta}, ambos inclusive. */
    List<MovimientoPuntos> findByParticipanteIdAndFechaAcreditacionBetween(
            Long participanteId, LocalDate desde, LocalDate hasta);
}
