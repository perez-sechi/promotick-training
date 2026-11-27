package com.promotick.plataforma.programa.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.promotick.plataforma.programa.dominio.Dominio;
import com.promotick.plataforma.programa.dominio.EstadoPrograma;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * PLAT-2 · F3 · el caso de uso contra H2 con los programas de src/test/resources/import.sql, sin dobles.
 * Los dominios se construyen con {@code new Dominio(...)}: su validación es de {@code DominioTest}.
 */
@SpringBootTest
@Tag("PLAT-2")
class ResolverProgramaPorDominioServiceTest {

    private final ResolverProgramaPorDominioService servicio;

    ResolverProgramaPorDominioServiceTest(ResolverProgramaPorDominioService servicio) {
        this.servicio = servicio;
    }

    private ProgramaDelDominio resolver(String dominio) {
        return servicio.resolver(new Dominio(dominio));
    }

    @Test
    @DisplayName("CA-01 · bim.puntos.promotick.com resuelve a prg_bim, bim, cat_bim_main y ACTIVE")
    void ca01() {
        assertThat(resolver("bim.puntos.promotick.com"))
                .isEqualTo(new ProgramaDelDominio("bim", "prg_bim", "cat_bim_main", EstadoPrograma.ACTIVE));
    }

    @Test
    @DisplayName("CA-02 · el-tornillo.puntos.promotick.com resuelve a su programa y no a prg_bim")
    void ca02() {
        ProgramaDelDominio programa = resolver("el-tornillo.puntos.promotick.com");
        assertThat(programa).isEqualTo(new ProgramaDelDominio(
                "el-tornillo", "prg_el-tornillo", "cat_el-tornillo_main", EstadoPrograma.ACTIVE));
        assertThat(programa.programId()).isNotEqualTo("prg_bim");
    }

    @Test
    @DisplayName("CA-03 · un programa SUSPENDED se resuelve con su estado")
    void ca03() {
        assertThat(resolver("p2n01.puntos.promotick.com"))
                .isEqualTo(new ProgramaDelDominio("p2n01", "prg_p2n01", "cat_p2n01_main", EstadoPrograma.SUSPENDED));
    }

    @Test
    @DisplayName("CA-04 · un programa DECOMMISSIONED se resuelve con su estado")
    void ca04() {
        // duda P-01: propuesta D-05 (200 con su status)
        assertThat(resolver("p2n02.puntos.promotick.com")).isEqualTo(
                new ProgramaDelDominio("p2n02", "prg_p2n02", "cat_p2n02_main", EstadoPrograma.DECOMMISSIONED));
    }

    @Test
    @DisplayName("CA-05 · un dominio sin programa lanza DominioSinProgramaException")
    void ca05() {
        assertThatThrownBy(() -> resolver("p2n99.puntos.promotick.com"))
                .isInstanceOf(DominioSinProgramaException.class);
    }

    @Test
    @DisplayName("CA-06 · el dominio padre y un subdominio no resuelven")
    void ca06() {
        // duda P-05: propuesta D-09 (igualdad, sin comodines)
        assertThatThrownBy(() -> resolver("www.bim.puntos.promotick.com"))
                .isInstanceOf(DominioSinProgramaException.class);
        assertThatThrownBy(() -> resolver("puntos.promotick.com"))
                .isInstanceOf(DominioSinProgramaException.class);
    }

    @Test
    @DisplayName("CA-08 · un dominio con una etiqueta de 63 caracteres resuelve a prg_p2n03")
    void ca08() {
        assertThat(resolver("a".repeat(63) + ".puntos.promotick.com"))
                .isEqualTo(new ProgramaDelDominio("p2n03", "prg_p2n03", "cat_p2n03_main", EstadoPrograma.ACTIVE));
    }
}
