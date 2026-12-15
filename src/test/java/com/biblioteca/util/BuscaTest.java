package com.biblioteca.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BuscaTest {

    @Test
    void montaPadraoEmMinusculasComCoringasNasPontas() {
        assertThat(Busca.padraoLike("  Dom Casmurro ")).isEqualTo("%dom casmurro%");
    }

    @Test
    void tratarPorcentoEUnderlineComoTextoComum() {
        assertThat(Busca.padraoLike("50%_")).isEqualTo("%50!%!_%");
    }

    @Test
    void escapaOProprioCaractereDeEscape() {
        assertThat(Busca.padraoLike("a!b")).isEqualTo("%a!!b%");
    }
}
