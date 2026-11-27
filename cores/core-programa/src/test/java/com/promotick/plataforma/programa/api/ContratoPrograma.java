package com.promotick.plataforma.programa.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.ValidationReport;
import java.nio.charset.StandardCharsets;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;

/**
 * PLAT-2 · CA-19 · valida una respuesta de MockMvc contra el contrato copiado por Maven a
 * {@code target/test-classes/contrato/openapi.yaml} («nunca duplicado a mano», docs/contract-testing.md).
 * Sin el adaptador de MockMvc (riesgo S-10): se arma la {@link SimpleResponse} a mano.
 */
public final class ContratoPrograma {

    private static final OpenApiInteractionValidator VALIDADOR = OpenApiInteractionValidator
            .createForSpecificationUrl(ContratoPrograma.class.getResource("/contrato/openapi.yaml").toString())
            .build();

    private ContratoPrograma() {
    }

    /** Falla si la respuesta de {@code GET path} no cumple el contrato. {@code path} incluye /api/v1. */
    public static void cumple(String path, MvcResult resultado) throws Exception {
        MockHttpServletResponse r = resultado.getResponse();
        SimpleResponse.Builder respuesta = SimpleResponse.Builder.status(r.getStatus())
                .withBody(r.getContentAsString(StandardCharsets.UTF_8));
        if (r.getContentType() != null) {
            respuesta.withContentType(r.getContentType());
        }
        ValidationReport informe = VALIDADOR.validateResponse(path, Request.Method.GET, respuesta.build());
        assertThat(informe.getMessages()).as("CA-19 · la respuesta cumple el contrato").isEmpty();
    }
}
