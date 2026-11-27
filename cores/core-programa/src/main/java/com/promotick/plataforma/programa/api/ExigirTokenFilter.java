package com.promotick.plataforma.programa.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * PLAT-2 · CA-15 · sin {@code Authorization: Bearer} da 401 antes de mirar el dominio. Provisional hasta F5: sólo
 * comprueba que el token está; firma, emisor, caducidad y la identidad del Gateway (D-06, D-07, D-08; duda P-02)
 * llegan con Spring Security, que sustituye este filtro.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ExigirTokenFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final ObjectMapper json;

    public ExigirTokenFilter(ObjectMapper json) {
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return !peticion.getRequestURI().startsWith(BaseApiConfig.BASE + "/domains/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String cabecera = peticion.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith(PREFIJO) && !cabecera.substring(PREFIJO.length()).isBlank()) {
            cadena.doFilter(peticion, respuesta);
            return;
        }
        var p = Problemas.de(HttpStatus.UNAUTHORIZED, "unauthorized", "Token ausente o inválido",
                peticion.getHeader(Problemas.CORRELACION));
        var cuerpo = new java.util.LinkedHashMap<String, Object>();
        cuerpo.put("type", p.getType().toString());
        cuerpo.put("title", p.getTitle());
        cuerpo.put("status", p.getStatus());
        if (p.getProperties() != null) {
            cuerpo.putAll(p.getProperties());
        }
        respuesta.setStatus(p.getStatus());
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        respuesta.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        json.writeValue(respuesta.getOutputStream(), cuerpo);
    }
}
