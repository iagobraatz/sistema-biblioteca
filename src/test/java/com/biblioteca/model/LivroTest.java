package com.biblioteca.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.biblioteca.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

class LivroTest {

    private Livro livro(int total) {
        return new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", "Romance", 1899, total);
    }

    @Test
    void novoLivroComecaComTodosOsExemplaresDisponiveis() {
        Livro livro = livro(3);

        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(3);
        assertThat(livro.getExemplaresEmprestados()).isZero();
    }

    @Test
    void emprestarDiminuiDisponiveisEDevolverAumenta() {
        Livro livro = livro(2);

        livro.emprestarExemplar();
        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(1);

        livro.devolverExemplar();
        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(2);
    }

    @Test
    void naoEmprestaQuandoNaoHaExemplarDisponivel() {
        Livro livro = livro(1);
        livro.emprestarExemplar();

        assertThatThrownBy(livro::emprestarExemplar)
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Não há exemplares disponíveis");
    }

    @Test
    void alterarTotalPreservaOsExemplaresEmprestados() {
        Livro livro = livro(3);
        livro.emprestarExemplar(); // 1 emprestado, 2 disponíveis

        livro.alterarTotalExemplares(5);

        assertThat(livro.getExemplaresTotal()).isEqualTo(5);
        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(4);
    }

    @Test
    void naoPermiteReduzirTotalAbaixoDosEmprestados() {
        Livro livro = livro(3);
        livro.emprestarExemplar();
        livro.emprestarExemplar(); // 2 emprestados

        assertThatThrownBy(() -> livro.alterarTotalExemplares(1))
                .isInstanceOf(RegraNegocioException.class);
    }
}
