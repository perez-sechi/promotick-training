package com.promotick.plataforma.programa.api;

import com.promotick.plataforma.programa.aplicacion.DominioSinProgramaException;
import com.promotick.plataforma.programa.dominio.DominioNoValidoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Errores de la API en RFC 9457 con el {@code type} de D-04 y {@code correlationId} (cores/CLAUDE.md, T-02). */
@RestControllerAdvice
public class ErroresProblem extends ResponseEntityExceptionHandler {

    @ExceptionHandler({DominioNoValidoException.class, ConstraintViolationException.class})
    ResponseEntity<Object> dominioNoValido(HttpServletRequest peticion) {
        return responder(Problemas.de(HttpStatus.BAD_REQUEST, "invalid-domain", "Dominio no válido",
                peticion.getHeader(Problemas.CORRELACION)));
    }

    @ExceptionHandler(DominioSinProgramaException.class)
    ResponseEntity<Object> sinPrograma(HttpServletRequest peticion) {
        return responder(Problemas.de(HttpStatus.NOT_FOUND, "domain-not-found", "Dominio sin programa",
                peticion.getHeader(Problemas.CORRELACION)));
    }

    /**
     * Estado inconsistente o argumento no válido: es un error de programación, no de la base. Se devuelve con el
     * mensaje en {@code detail} para poder diagnosticarlo desde el Gateway con el {@code correlationId}.
     */
    @ExceptionHandler({IllegalStateException.class, IllegalArgumentException.class})
    ResponseEntity<Object> estadoInconsistente(RuntimeException ex, HttpServletRequest peticion) {
        ProblemDetail p = Problemas.de(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Error interno",
                peticion.getHeader(Problemas.CORRELACION));
        p.setDetail(ex.getMessage());
        return responder(p);
    }

    /** CA-18: sin el mensaje de la excepción. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> interno(HttpServletRequest peticion) {
        return responder(Problemas.de(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Error interno",
                peticion.getHeader(Problemas.CORRELACION)));
    }

    /** {@code pattern} o {@code maxLength} del parámetro {@code domain}. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return responder(Problemas.de(HttpStatus.BAD_REQUEST, "invalid-domain", "Dominio no válido",
                request.getHeader(Problemas.CORRELACION)));
    }

    /** Cabecera obligatoria ausente (CA-14). */
    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(ServletRequestBindingException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return responder(Problemas.de(HttpStatus.BAD_REQUEST, "invalid-request", "Petición mal formada",
                request.getHeader(Problemas.CORRELACION)));
    }

    private static ResponseEntity<Object> responder(ProblemDetail p) {
        return ResponseEntity.status(p.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(p);
    }
}
