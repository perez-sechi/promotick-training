package com.promotick.plataforma.programa.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * PLAT-2 · CA-12 y CA-13 · mira la URI cruda, antes de que Spring decodifique {@code {domain}}: un path bajo
 * {@code /api/v1/domains/} que no sea {@code /domains/{un segmento}/program} (D-03, duda P-04) o un segmento con
 * {@code %} (D-02) da 400 {@code invalid-domain}. Corre después de la seguridad: identidad antes que dominio (R10).
 */
@Component
public class RutaDominioFilter extends OncePerRequestFilter {

    private static final String PREFIJO = BaseApiConfig.BASE + "/domains/";
    private static final Pattern FORMA = Pattern.compile("^" + Pattern.quote(PREFIJO) + "[^/%]+/program$");

    private final ObjectMapper json;

    public RutaDominioFilter(ObjectMapper json) {
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        return !peticion.getRequestURI().startsWith(PREFIJO);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        if (FORMA.matcher(peticion.getRequestURI()).matches()) {
            cadena.doFilter(peticion, respuesta);
            return;
        }
        Problemas.escribir(json, peticion, respuesta, HttpStatus.BAD_REQUEST, "invalid-domain", "Dominio no válido",
                null);
    }
}
