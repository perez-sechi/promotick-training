package com.promotick.piloto.niveles.api;

import com.promotick.piloto.niveles.aplicacion.ConsultaNivelService;
import com.promotick.piloto.niveles.aplicacion.ParticipanteSinNivelException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/participantes", produces = MediaType.APPLICATION_JSON_VALUE)
public class ParticipanteController {

    private final ConsultaNivelService consultaNivel;

    public ParticipanteController(ConsultaNivelService consultaNivel) {
        this.consultaNivel = consultaNivel;
    }

    @GetMapping("/{id}/nivel")
    @Operation(summary = "Nivel, puntos y beneficios de un participante (PIL-12)")
    @ApiResponse(responseCode = "200", description = "Participante activo")
    @ApiResponse(responseCode = "404", description = "Participante inexistente o dado de baja",
            content = @Content(schema = @Schema(implementation = ErrorDto.class)))
    public NivelParticipanteDto nivel(@PathVariable Long id) {
        return NivelParticipanteDto.de(consultaNivel.consultar(id));
    }

    // Misma respuesta para "no existe" y "dado de baja": la API no revela si el id existió.
    @ExceptionHandler(ParticipanteSinNivelException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorDto sinNivel(ParticipanteSinNivelException e) {
        return new ErrorDto("PARTICIPANTE_SIN_NIVEL", "El participante no tiene nivel en el programa");
    }
}
