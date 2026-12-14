package com.promotick.plataforma.programa.persistencia;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgramaRepository extends JpaRepository<Programa, String> {

    /** Por el inicio del dominio: así la consulta usa el índice de {@code dominio} (LIKE 'x%'). */
    @Query("select p from Programa p where p.dominio like concat(:dominio, '%')")
    Optional<Programa> findByDominio(@Param("dominio") String dominio);
}
