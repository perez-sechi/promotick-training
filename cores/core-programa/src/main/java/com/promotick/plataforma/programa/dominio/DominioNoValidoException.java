package com.promotick.plataforma.programa.dominio;

/** El dominio no cumple el {@code pattern} o el {@code maxLength} del contrato. */
public class DominioNoValidoException extends RuntimeException {

    public DominioNoValidoException(String mensaje) {
        super(mensaje);
    }
}
