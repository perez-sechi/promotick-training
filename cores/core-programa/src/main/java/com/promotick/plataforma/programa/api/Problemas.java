package com.promotick.plataforma.programa.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import tools.jackson.databind.ObjectMapper;

/** Los {@code type} de Problem de PLAT-2 (propuesta D-04, duda P-03) y el {@code correlationId} (D-12). */
public final class Problemas {

    public static final String CORRELACION = "X-Correlation-Id";
    private static final String BASE = "https://apis.promotick.com/problems/";

    private Problemas() {
    }

    public static ProblemDetail de(HttpStatus estado, String tipo, String titulo, String correlationId) {
        ProblemDetail p = ProblemDetail.forStatus(estado);
        p.setType(URI.create(BASE + tipo));
        p.setTitle(titulo);
        if (correlationId != null) {
            p.setProperty("correlationId", correlationId);
        }
        return p;
    }

    /** Escribe el Problem desde un filtro, fuera de Spring MVC (seguridad, firewall, {@link RutaDominioFilter}). */
    public static void escribir(ObjectMapper json, HttpServletRequest peticion, HttpServletResponse respuesta,
            HttpStatus estado, String tipo, String titulo, String detalle) throws IOException {
        ProblemDetail p = de(estado, tipo, titulo, peticion.getHeader(CORRELACION));
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("type", p.getType().toString());
        cuerpo.put("title", p.getTitle());
        cuerpo.put("status", p.getStatus());
        if (detalle != null) {
            cuerpo.put("detail", detalle);
        }
        if (p.getProperties() != null) {
            cuerpo.putAll(p.getProperties());
        }
        respuesta.setStatus(p.getStatus());
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(respuesta.getOutputStream(), cuerpo);
    }
}
