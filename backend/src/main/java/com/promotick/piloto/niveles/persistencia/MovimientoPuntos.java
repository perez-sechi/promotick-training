package com.promotick.piloto.niveles.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** Una acreditación de puntos a un participante. */
@Entity
@Table(name = "movimiento_puntos")
public class MovimientoPuntos {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participante_id")
    private Participante participante;

    @Column(nullable = false)
    private long puntos;

    @Column(name = "fecha_acreditacion", nullable = false)
    private LocalDate fechaAcreditacion;

    /** Último día en que los puntos cuentan; {@code null} si no caducan. */
    @Column(name = "fecha_caducidad")
    private LocalDate fechaCaducidad;

    protected MovimientoPuntos() {
        // Para JPA.
    }

    public Long getId() {
        return id;
    }

    public Participante getParticipante() {
        return participante;
    }

    public long getPuntos() {
        return puntos;
    }

    public LocalDate getFechaAcreditacion() {
        return fechaAcreditacion;
    }

    public LocalDate getFechaCaducidad() {
        return fechaCaducidad;
    }
}
