package com.promotick.piloto.niveles.api;

import com.promotick.piloto.niveles.dominio.Nivel;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/niveles", produces = MediaType.APPLICATION_JSON_VALUE)
public class NivelController {

    @GetMapping
    @Operation(summary = "Catálogo de niveles y beneficios, de menor a mayor (PIL-13)")
    public List<NivelDto> catalogo() {
        return Arrays.stream(Nivel.values()).map(NivelDto::de).toList();
    }
}
