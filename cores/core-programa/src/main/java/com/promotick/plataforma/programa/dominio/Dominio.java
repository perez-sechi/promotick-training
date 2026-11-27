package com.promotick.plataforma.programa.dominio;

import java.util.regex.Pattern;

/**
 * Dominio por el que entra una petición, tal como lo valida el parámetro {@code domain} de
 * {@code getProgramByDomain} ({@code apis/core-programa/v0.1.0/openapi.yaml}). No normaliza: lo que no cumple el
 * contrato tal cual llega se rechaza (CA-11, CA-12).
 */
public record Dominio(String valor) {

    /** {@code maxLength} del parámetro {@code domain} del contrato. */
    static final int LONGITUD_MAXIMA = 253;

    /** {@code pattern} del parámetro {@code domain} del contrato, copiado tal cual. */
    static final Pattern PATRON = Pattern.compile(
            "^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$");

    public static Dominio de(String crudo) {
        if (crudo == null || crudo.length() > LONGITUD_MAXIMA || !PATRON.matcher(crudo).matches()) {
            throw new DominioNoValidoException("El dominio no cumple el contrato");
        }
        return new Dominio(crudo);
    }
}
