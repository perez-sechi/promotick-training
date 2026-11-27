package com.promotick.plataforma.programa;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** «Ahora» inyectado (cores/CLAUDE.md); en pruebas se sustituye por el instante fijo de los casos. */
@Configuration
public class RelojConfig {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
