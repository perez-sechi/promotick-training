package com.promotick.plataforma.programa.aplicacion;

/** Ningún programa tiene ese dominio (404 {@code domain-not-found}). */
public class DominioSinProgramaException extends RuntimeException {

    public DominioSinProgramaException(String mensaje) {
        super(mensaje);
    }
}
