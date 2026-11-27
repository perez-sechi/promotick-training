package com.promotick.plataforma.programa.dominio;

/**
 * Dominio por el que entra una petición, tal como lo valida el parámetro {@code domain} del contrato
 * ({@code apis/core-programa/v0.1.0/openapi.yaml}). PLAT-2, F2: esqueleto sin lógica.
 */
public record Dominio(String valor) {

    public static Dominio de(String crudo) {
        throw new UnsupportedOperationException("PLAT-2: sin implementar");
    }
}
