package com.promotick.piloto.niveles.aplicacion;

import com.promotick.piloto.niveles.dominio.Nivel;
import com.promotick.piloto.niveles.dominio.VentanaComputo;
import com.promotick.piloto.niveles.persistencia.EstadoParticipante;
import com.promotick.piloto.niveles.persistencia.MovimientoPuntos;
import com.promotick.piloto.niveles.persistencia.MovimientoPuntosRepository;
import com.promotick.piloto.niveles.persistencia.Participante;
import com.promotick.piloto.niveles.persistencia.ParticipanteRepository;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaNivelService {

    private final ParticipanteRepository participantes;
    private final MovimientoPuntosRepository movimientos;
    private final Clock clock;

    public ConsultaNivelService(ParticipanteRepository participantes, MovimientoPuntosRepository movimientos, Clock clock) {
        this.participantes = participantes;
        this.movimientos = movimientos;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public NivelParticipante consultar(Long participanteId) {
        Participante participante = participantes.findById(participanteId)
                .filter(p -> p.getEstado() != EstadoParticipante.BAJA)
                .orElseThrow(() -> new ParticipanteSinNivelException(participanteId));

        LocalDate hoy = LocalDate.now(clock);
        VentanaComputo ventana = VentanaComputo.al(hoy);
        long puntos = movimientos
                .findByParticipanteIdAndFechaAcreditacionBetween(participanteId, ventana.desde(), ventana.hasta())
                .stream()
                .filter(m -> ventana.cuenta(m.getFechaAcreditacion(), m.getFechaCaducidad()))
                .mapToLong(MovimientoPuntos::getPuntos)
                .sum();

        return new NivelParticipante(participante.getId(), participante.getNombre(), Nivel.paraPuntos(puntos), puntos, hoy);
    }
}
