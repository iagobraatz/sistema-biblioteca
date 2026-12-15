package com.biblioteca.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.biblioteca.exception.RegraNegocioException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EmprestimoTest {

    private static final LocalDate RETIRADA = LocalDate.of(2026, 12, 1);
    private static final LocalDate PREVISTA = LocalDate.of(2026, 12, 15);
    private static final BigDecimal MULTA_DIA = new BigDecimal("1.00");

    private Emprestimo emprestimo() {
        Livro livro = new Livro("1984", "George Orwell", "9780000000006", "Ficção científica", 1949, 1);
        Leitor leitor = new Leitor("Ana Souza", "ana@example.com", null, RETIRADA);
        return new Emprestimo(livro, leitor, RETIRADA, PREVISTA);
    }

    @Test
    void devolucaoNoPrazoNaoGeraMulta() {
        Emprestimo emprestimo = emprestimo();

        emprestimo.devolver(PREVISTA, MULTA_DIA);

        assertThat(emprestimo.getStatus()).isEqualTo(StatusEmprestimo.DEVOLVIDO);
        assertThat(emprestimo.getMulta()).isEqualByComparingTo("0");
    }

    @Test
    void devolucaoComAtrasoCobraMultaPorDia() {
        Emprestimo emprestimo = emprestimo();

        emprestimo.devolver(PREVISTA.plusDays(4), MULTA_DIA);

        assertThat(emprestimo.getMulta()).isEqualByComparingTo("4.00");
        assertThat(emprestimo.getDataDevolucao()).isEqualTo(PREVISTA.plusDays(4));
    }

    @Test
    void naoDevolveDuasVezes() {
        Emprestimo emprestimo = emprestimo();
        emprestimo.devolver(PREVISTA, MULTA_DIA);

        assertThatThrownBy(() -> emprestimo.devolver(PREVISTA, MULTA_DIA))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void estaAtrasadoSoDepoisDaDataPrevista() {
        Emprestimo emprestimo = emprestimo();

        assertThat(emprestimo.estaAtrasado(PREVISTA)).isFalse();
        assertThat(emprestimo.estaAtrasado(PREVISTA.plusDays(1))).isTrue();
    }

    @Test
    void renovarSomaOPrazoADataPrevistaUmaVez() {
        Emprestimo emprestimo = emprestimo();
        LocalDate hoje = LocalDate.of(2026, 12, 10);

        emprestimo.renovar(hoje, 14, 1);

        assertThat(emprestimo.getDataPrevistaDevolucao()).isEqualTo(PREVISTA.plusDays(14));
        assertThat(emprestimo.getRenovacoes()).isEqualTo(1);
        assertThatThrownBy(() -> emprestimo.renovar(hoje, 14, 1))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Limite de renovações");
    }

    @Test
    void renovarNoDiaDaRetiradaAindaAcrescentaDias() {
        Emprestimo emprestimo = emprestimo();

        emprestimo.renovar(RETIRADA, 14, 1);

        assertThat(emprestimo.getDataPrevistaDevolucao()).isAfter(PREVISTA);
    }

    @Test
    void naoRenovaEmprestimoEmAtraso() {
        Emprestimo emprestimo = emprestimo();

        assertThatThrownBy(() -> emprestimo.renovar(PREVISTA.plusDays(2), 14, 1))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("atraso");
    }
}
