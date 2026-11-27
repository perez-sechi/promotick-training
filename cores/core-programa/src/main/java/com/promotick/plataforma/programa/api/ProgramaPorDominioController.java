package com.promotick.plataforma.programa.api;

import com.promotick.plataforma.programa.api.generado.DomainsApi;
import com.promotick.plataforma.programa.api.generado.modelo.ProgramByDomain;
import com.promotick.plataforma.programa.api.generado.modelo.ProgramStatus;
import com.promotick.plataforma.programa.aplicacion.ProgramaDelDominio;
import com.promotick.plataforma.programa.aplicacion.ResolverProgramaPorDominioService;
import com.promotick.plataforma.programa.dominio.Dominio;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * PLAT-2 · getProgramByDomain. Operación exenta de {@code X-UIRequest} (cores/CLAUDE.md, T-01/T-05): la única
 * entrada es {@code {domain}}; ni query, ni {@code X-UIRequest}, ni {@code Host} cambian el programa (CA-07).
 */
@RestController
public class ProgramaPorDominioController implements DomainsApi {

    private final ResolverProgramaPorDominioService servicio;

    public ProgramaPorDominioController(ResolverProgramaPorDominioService servicio) {
        this.servicio = servicio;
    }

    @Override
    public ResponseEntity<ProgramByDomain> getProgramByDomain(String xCorrelationId, String domain) {
        ProgramaDelDominio p = servicio.resolver(Dominio.de(domain));
        return ResponseEntity.ok(new ProgramByDomain(p.tenantId(), p.programId(), ProgramStatus.fromValue(p.status().name()))
                .defaultCatalogId(p.defaultCatalogId()));
    }
}
