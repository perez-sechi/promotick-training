package com.promotick.plataforma.programa.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** PLAT-2 · F2 · {@code pattern} y {@code maxLength} del parámetro {@code domain} (qa/casos/PLAT-2-programa-por-dominio.md). */
@Tag("PLAT-2")
class DominioTest {

    private static final String D253 = "a".repeat(63) + "." + "b".repeat(63) + "." + "c".repeat(63) + "."
            + "d".repeat(49) + ".example.com";
    private static final String D254 = "a".repeat(63) + "." + "b".repeat(63) + "." + "c".repeat(63) + "."
            + "d".repeat(50) + ".example.com";

    private static void esValido(String crudo) {
        assertThat(Dominio.de(crudo).valor()).isEqualTo(crudo);
    }

    private static void noEsValido(String crudo) {
        assertThatThrownBy(() -> Dominio.de(crudo)).isInstanceOf(DominioNoValidoException.class);
    }

    @Test
    @DisplayName("CA-08 · una etiqueta de 63 caracteres es válida y una de 64 no")
    void ca08() {
        esValido("a".repeat(63) + ".puntos.promotick.com");
        noEsValido("a".repeat(64) + ".puntos.promotick.com");
    }

    @Test
    @DisplayName("CA-09 · 253 caracteres es válido y 254 no, aunque cada etiqueta cumpla")
    void ca09() {
        assertThat(D253).hasSize(253);
        assertThat(D254).hasSize(254);
        esValido(D253);
        noEsValido(D254);
    }

    @ParameterizedTest(name = "{0} → válido: {1}")
    @CsvSource({
            "a.example.com, true",
            "p2n--x.example.com, true",
            "127.0.0.1, true",
            "localhost, false",
            "-p2n.example.com, false",
            "p2n-.example.com, false",
            "p2n_x.example.com, false",
            "p2n..example.com, false",
            ".p2n.example.com, false"
    })
    @DisplayName("CA-10 · la forma del hostname decide si es válido")
    void ca10(String crudo, boolean valido) {
        if (valido) {
            esValido(crudo);
        } else {
            noEsValido(crudo);
        }
    }

    @Test
    @DisplayName("CA-11 · mayúsculas, punto final, puerto y esquema no son válidos")
    void ca11() {
        esValido("bim.puntos.promotick.com");
        noEsValido("BIM.puntos.promotick.com");
        noEsValido("bim.puntos.promotick.com.");
        noEsValido("bim.puntos.promotick.com:443");
        noEsValido("https:bim.puntos.promotick.com");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"bim%2Epuntos.promotick.com", "%62im.puntos.promotick.com", "b%C3%ADm.example.com"})
    @DisplayName("CA-12 · un dominio con % no es válido")
    void ca12(String crudo) {
        noEsValido(crudo);
    }
}
