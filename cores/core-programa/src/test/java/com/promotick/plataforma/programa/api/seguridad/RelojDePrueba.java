package com.promotick.plataforma.programa.api.seguridad;

import java.time.Clock;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** «Ahora» fijo de los casos (2026-12-01T10:00:00-05:00), nunca la hora del sistema (.claude/rules/pruebas.md). */
@TestConfiguration
public class RelojDePrueba {

    @Bean
    @Primary
    Clock reloj() {
        return TokensDePrueba.RELOJ;
    }
}
