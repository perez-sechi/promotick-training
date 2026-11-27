package com.promotick.plataforma.programa.aplicacion;

import com.promotick.plataforma.programa.dominio.Dominio;
import com.promotick.plataforma.programa.persistencia.ProgramaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Caso de uso de PLAT-2: a qué programa pertenece un dominio. Coincidencia exacta, sin comodines (D-09). */
@Service
public class ResolverProgramaPorDominioService {

    private final ProgramaRepository programas;

    public ResolverProgramaPorDominioService(ProgramaRepository programas) {
        this.programas = programas;
    }

    @Transactional(readOnly = true)
    public ProgramaDelDominio resolver(Dominio dominio) {
        return programas.findByDominio(dominio.valor())
                .map(p -> new ProgramaDelDominio(p.getTenantId(), p.getId(), p.getCatalogoPorDefectoId(), p.getEstado()))
                .orElseThrow(() -> new DominioSinProgramaException("Ningún programa tiene ese dominio"));
    }
}
