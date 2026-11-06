package com.promotick.piloto.niveles.aplicacion;

/** El participante no existe o está dado de baja: en ambos casos no tiene nivel. */
public class ParticipanteSinNivelException extends RuntimeException {

    public ParticipanteSinNivelException(Long participanteId) {
        super("El participante " + participanteId + " no tiene nivel");
    }
}
