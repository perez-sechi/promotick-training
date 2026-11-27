package com.promotick.plataforma.programa.persistencia;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgramaRepository extends JpaRepository<Programa, String> {

    Optional<Programa> findByDominio(String dominio);
}
