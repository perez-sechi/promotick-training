package com.promotick.piloto.niveles.aplicacion;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Reloj de la aplicación. Con {@code promotick.fecha-referencia} fijada, "hoy" es
 * siempre esa fecha, para que los datos sintéticos y los casos frontera de QA
 * den el mismo resultado cualquier día.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(Reloj.Propiedades.class)
public class Reloj {

    @Bean
    Clock clock(Propiedades promotick) {
        ZoneId zona = promotick.zonaHoraria();
        LocalDate fecha = promotick.fechaReferencia();
        return fecha == null
                ? Clock.system(zona)
                : Clock.fixed(fecha.atStartOfDay(zona).toInstant(), zona);
    }

    /** Propiedades {@code promotick.*} de application.properties. */
    @ConfigurationProperties("promotick")
    public record Propiedades(
            ZoneId zonaHoraria,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaReferencia) {

        public Propiedades {
            Objects.requireNonNull(zonaHoraria, "Falta promotick.zona-horaria");
        }
    }
}
