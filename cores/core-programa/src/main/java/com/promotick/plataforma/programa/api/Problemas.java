package com.promotick.plataforma.programa.api;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Los {@code type} de Problem de PLAT-2 (propuesta D-04, duda P-03) y el {@code correlationId} (D-12). */
final class Problemas {

    static final String CORRELACION = "X-Correlation-Id";
    private static final String BASE = "https://apis.promotick.com/problems/";

    private Problemas() {
    }

    static ProblemDetail de(HttpStatus estado, String tipo, String titulo, String correlationId) {
        ProblemDetail p = ProblemDetail.forStatus(estado);
        p.setType(URI.create(BASE + tipo));
        p.setTitle(titulo);
        if (correlationId != null) {
            p.setProperty("correlationId", correlationId);
        }
        return p;
    }
}
