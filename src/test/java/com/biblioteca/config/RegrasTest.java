package com.biblioteca.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** As regras tipadas têm valores padrão válidos e recusam configurações sem sentido. */
class RegrasTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void regrasDeEmprestimoPadraoSaoValidas() {
        RegrasEmprestimo regras = new RegrasEmprestimo();

        assertThat(validador.validate(regras)).isEmpty();
        assertThat(regras.getPrazoDias()).isEqualTo(14);
        assertThat(regras.getMaxAtivosPorLeitor()).isEqualTo(3);
        assertThat(regras.getMaxRenovacoes()).isEqualTo(1);
        assertThat(regras.getMultaPorDia()).isEqualByComparingTo("1.00");
    }

    @Test
    void recusaPrazoZeroMultaNegativaERenovacoesNegativas() {
        RegrasEmprestimo regras = new RegrasEmprestimo();
        regras.setPrazoDias(0);
        regras.setMultaPorDia(new BigDecimal("-1"));
        regras.setMaxRenovacoes(-1);

        assertThat(validador.validate(regras)).hasSize(3);
    }

    @Test
    void permiteDesligarARenovacaoEAMulta() {
        RegrasEmprestimo regras = new RegrasEmprestimo();
        regras.setMaxRenovacoes(0);
        regras.setMultaPorDia(BigDecimal.ZERO);

        assertThat(validador.validate(regras)).isEmpty();
    }

    @Test
    void regrasDeReservaPadraoSaoValidasERecusamValoresInvalidos() {
        RegrasReserva regras = new RegrasReserva();
        assertThat(validador.validate(regras)).isEmpty();
        assertThat(regras.getValidadeDias()).isEqualTo(3);
        assertThat(regras.getMaxPorLeitor()).isEqualTo(3);

        regras.setValidadeDias(0);
        regras.setMaxPorLeitor(0);
        assertThat(validador.validate(regras)).hasSize(2);
    }
}
