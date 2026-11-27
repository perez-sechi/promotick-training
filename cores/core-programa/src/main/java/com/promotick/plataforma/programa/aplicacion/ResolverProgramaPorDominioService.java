package com.promotick.plataforma.programa.aplicacion;

import com.promotick.plataforma.programa.dominio.Dominio;
import com.promotick.plataforma.programa.persistencia.ProgramaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Caso de uso de PLAT-2: a qué programa pertenece un dominio. F3: esqueleto sin lógica. */
@Service
public class ResolverProgramaPorDominioService {

    private final ProgramaRepository programas;

    public ResolverProgramaPorDominioService(ProgramaRepository programas) {
        this.programas = programas;
    }

    @Transactional(readOnly = true)
    public ProgramaDelDominio resolver(Dominio dominio) {
        throw new UnsupportedOperationException("PLAT-2: sin implementar");
    }
}
