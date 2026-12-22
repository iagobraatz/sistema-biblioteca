package com.biblioteca.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.biblioteca.dto.LivroForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Livro;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LivroRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LivroServiceTest {

    @Mock
    private LivroRepository livroRepository;
    @Mock
    private EmprestimoRepository emprestimoRepository;
    @Mock
    private ReservaService reservaService;

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 20);

    private LivroService service;

    @BeforeEach
    void preparar() {
        Clock relogio = Clock.fixed(HOJE.atTime(12, 0).atZone(ZONA).toInstant(), ZONA);
        service = new LivroService(livroRepository, emprestimoRepository, reservaService, relogio);
    }

    private LivroForm form(String isbn, int total) {
        LivroForm form = new LivroForm();
        form.setTitulo("  Dom Casmurro ");
        form.setAutor("Machado de Assis");
        form.setIsbn(isbn);
        form.setExemplaresTotal(total);
        return form;
    }

    @Test
    void novoLivroTemIsbnNormalizadoETodosOsExemplaresDisponiveis() {
        when(livroRepository.save(any(Livro.class))).thenAnswer(inv -> inv.getArgument(0));

        Livro livro = service.salvar(form("978-0-0000-0000-1", 3));

        assertThat(livro.getIsbn()).isEqualTo("9780000000001");
        assertThat(livro.getTitulo()).isEqualTo("Dom Casmurro");
        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(3);
    }

    @Test
    void recusaIsbnInvalido() {
        assertThatThrownBy(() -> service.salvar(form("123", 1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("ISBN inválido");
    }

    @Test
    void recusaIsbnJaCadastrado() {
        when(livroRepository.existsByIsbn("9780000000001")).thenReturn(true);

        assertThatThrownBy(() -> service.salvar(form("9780000000001", 1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Já existe um livro");
        verify(livroRepository, never()).save(any(Livro.class));
    }

    @Test
    void editarTotalPreservaOsExemplaresEmprestados() {
        Livro existente = new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", null, null, 3);
        existente.emprestarExemplar(); // 1 emprestado
        when(livroRepository.buscarParaAtualizar(1L)).thenReturn(Optional.of(existente));
        LivroForm form = form("9780000000001", 5);
        form.setId(1L);

        Livro editado = service.salvar(form);

        assertThat(editado.getExemplaresTotal()).isEqualTo(5);
        assertThat(editado.getExemplaresDisponiveis()).isEqualTo(4);
    }

    @Test
    void naoExcluiLivroComEmprestimoAtivo() {
        Livro livro = new Livro("1984", "George Orwell", "9780000000006", null, null, 1);
        when(livroRepository.findById(1L)).thenReturn(Optional.of(livro));
        when(emprestimoRepository.existsByLivroIdAndStatus(1L, StatusEmprestimo.ATIVO)).thenReturn(true);

        assertThatThrownBy(() -> service.excluir(1L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("empréstimos ativos");
        verify(livroRepository, never()).delete(any(Livro.class));
    }

    @Test
    void naoExcluiLivroComHistoricoDeEmprestimos() {
        Livro livro = new Livro("1984", "George Orwell", "9780000000006", null, null, 1);
        when(livroRepository.findById(1L)).thenReturn(Optional.of(livro));
        when(emprestimoRepository.existsByLivroId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.excluir(1L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("histórico");
    }

    @Test
    void buscaEscapaPorcentoDigitadoPeloUsuario() {
        when(livroRepository.buscar("%50!%%")).thenReturn(List.of());

        assertThat(service.listar("50%")).isEmpty();
    }

    @Test
    void editarOTotalAndaComAFilaDeReservasComOLivroTravado() {
        Livro existente = new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", null, null, 1);
        existente.emprestarExemplar(); // o único exemplar está emprestado
        when(livroRepository.buscarParaAtualizar(1L)).thenReturn(Optional.of(existente));
        LivroForm form = form("9780000000001", 3); // o admin cadastra mais 2 exemplares
        form.setId(1L);

        service.salvar(form);

        // a fila é posta em dia antes de conferir o mínimo e de novo depois, para os exemplares novos irem para quem espera
        verify(reservaService, times(2)).reconciliarFila(existente, HOJE);
        assertThat(existente.getExemplaresDisponiveis()).isEqualTo(2);
    }

    @Test
    void naoReduzOTotalAbaixoDeEmprestadosMaisSeparadosParaReservas() {
        Livro existente = new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", null, null, 3);
        existente.emprestarExemplar(); // 1 emprestado
        when(livroRepository.buscarParaAtualizar(1L)).thenReturn(Optional.of(existente));
        when(reservaService.exemplaresReservados(any())).thenReturn(1); // 1 separado para reserva
        LivroForm form = form("9780000000001", 1); // mínimo seria 2
        form.setId(1L);

        assertThatThrownBy(() -> service.salvar(form))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não pode ser menor que 2");
        assertThat(existente.getExemplaresTotal()).isEqualTo(3);
    }
}
