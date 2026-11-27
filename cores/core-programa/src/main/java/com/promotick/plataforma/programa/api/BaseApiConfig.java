package com.promotick.plataforma.programa.api;

import com.promotick.plataforma.programa.api.generado.DomainsApi;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Base {@code /api/v1} de {@code servers} del contrato, sólo para las interfaces generadas (también en MockMvc). */
@Configuration
public class BaseApiConfig implements WebMvcConfigurer {

    public static final String BASE = "/api/v1";

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(BASE, DomainsApi.class::isAssignableFrom);
    }
}
