package com.promotick.piloto.niveles;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Piloto Niveles de fidelización", version = "0.1.0"))
public class PilotoNivelesApplication {

    public static void main(String[] args) {
        SpringApplication.run(PilotoNivelesApplication.class, args);
    }
}
