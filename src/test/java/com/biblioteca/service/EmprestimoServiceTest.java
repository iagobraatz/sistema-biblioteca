package com.biblioteca.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.biblioteca.config.RegrasEmprestimo;
import com.biblioteca.dto.EmprestimoResumo;
import com.biblioteca.dto.FiltroEmprestimo;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Emprestimo;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.Livro;
import com.biblioteca.model.Reserva;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.LivroRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EmprestimoServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 13);

    @Mock
    private EmprestimoRepository emprestimoRepository;
    @Mock
    private LivroRepository livroRepository;
    @Mock
    private LeitorRepository leitorRepository;
    @Mock
    private ReservaService reservaService;

    private EmprestimoService service;
    private Livro livro;
    private Leitor leitor;

    @BeforeEach
    void preparar() {
        Clock relogioFixo = Clock.fixed(HOJE.atTime(12, 0).atZone(ZONA).toInstant(), ZONA);
        // regras padrão: 14 dias, 3 empréstimos ativos, 1 renovação, multa de R$ 1,00 por dia
        service = new EmprestimoService(emprestimoRepository, livroRepository, leitorRepository,
                reservaService, relogioFixo, new RegrasEmprestimo());

        livro = new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", "Romance", 1899, 2);
        leitor = new Leitor("Ana Souza", "ana@example.com", null, HOJE.minusDays(30));
    }

    /** O empréstimo 5 pertence ao livro 1: devolver/renovar travam o livro antes de ler o empréstimo. */
    private void emprestimo5TemOLivro() {
        when(emprestimoRepository.buscarIdDoLivro(5L)).thenReturn(Optional.of(1L));
        when(livroRepository.buscarParaAtualizar(1L)).thenReturn(Optional.of(livro));
    }

    private void livroELeitorExistem() {
        when(livroRepository.buscarParaAtualizar(1L)).thenReturn(Optional.of(livro));
        when(leitorRepository.buscarParaAtualizar(10L)).thenReturn(Optional.of(leitor));
    }

    @Test
    void registraEmprestimoComPrazoDe14DiasEBaixaNoEstoque() {
        livroELeitorExistem();
        when(emprestimoRepository.save(any(Emprestimo.class))).thenAnswer(inv -> inv.getArgument(0));

        Emprestimo emprestimo = service.registrar(1L, 10L);

        assertThat(emprestimo.getDataEmprestimo()).isEqualTo(HOJE);
        assertThat(emprestimo.getDataPrevistaDevolucao()).isEqualTo(HOJE.plusDays(14));
        assertThat(emprestimo.getStatus()).isEqualTo(StatusEmprestimo.ATIVO);
        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(1);
    }

    @Test
    void recusaEmprestimoQuandoNaoHaExemplar() {
        livro.emprestarExemplar();
        livro.emprestarExemplar(); // estoque zerado
        livroELeitorExistem();

        assertThatThrownBy(() -> service.registrar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Não há exemplares disponíveis");
        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
    }

    @Test
    void recusaQuandoLeitorJaEstaComOMesmoLivro() {
        livroELeitorExistem();
        when(emprestimoRepository.existsByLeitorIdAndLivroIdAndStatus(10L, 1L, StatusEmprestimo.ATIVO))
                .thenReturn(true);

        assertThatThrownBy(() -> service.registrar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já está com um exemplar");
    }

    @Test
    void recusaQuandoLeitorTemEmprestimoEmAtraso() {
        livroELeitorExistem();
        when(emprestimoRepository.existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(
                10L, StatusEmprestimo.ATIVO, HOJE)).thenReturn(true);

        assertThatThrownBy(() -> service.registrar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("atraso");
    }

    @Test
    void recusaQuandoLeitorAtingiuOLimiteDeEmprestimosAtivos() {
        livroELeitorExistem();
        when(emprestimoRepository.countByLeitorIdAndStatus(10L, StatusEmprestimo.ATIVO)).thenReturn(3L);

        assertThatThrownBy(() -> service.registrar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("limite de 3");
    }

    @Test
    void falhaQuandoLivroNaoExiste() {
        when(livroRepository.buscarParaAtualizar(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registrar(99L, 10L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void devolucaoAtrasadaCobraMultaEReporExemplar() {
        livro.emprestarExemplar(); // 1 disponível
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(20), HOJE.minusDays(6));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();

        Emprestimo devolvido = service.devolver(5L);

        assertThat(devolvido.getStatus()).isEqualTo(StatusEmprestimo.DEVOLVIDO);
        assertThat(devolvido.getDataDevolucao()).isEqualTo(HOJE);
        assertThat(devolvido.getMulta()).isEqualByComparingTo("6.00");
        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(2);
    }

    @Test
    void renovaEmprestimoNoPrazo() {
        livro.emprestarExemplar();
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(10), HOJE.plusDays(4));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();

        Emprestimo renovado = service.renovar(5L);

        assertThat(renovado.getDataPrevistaDevolucao()).isEqualTo(HOJE.plusDays(4 + 14));
        assertThat(renovado.getRenovacoes()).isEqualTo(1);
    }

    @Test
    void leitorRenovaOProprioEmprestimo() {
        ReflectionTestUtils.setField(leitor, "id", 10L);
        livro.emprestarExemplar();
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(10), HOJE.plusDays(4));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();

        Emprestimo renovado = service.renovarDoLeitor(5L, 10L);

        assertThat(renovado.getDataPrevistaDevolucao()).isEqualTo(HOJE.plusDays(4 + 14));
    }

    @Test
    void leitorNaoRenovaEmprestimoDeOutroLeitor() {
        ReflectionTestUtils.setField(leitor, "id", 10L);
        livro.emprestarExemplar();
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(10), HOJE.plusDays(4));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();

        assertThatThrownBy(() -> service.renovarDoLeitor(5L, 99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThat(emprestimo.getRenovacoes()).isZero();
    }

    @Test
    void listaDoLeitorMostraAtivosPrimeiroEDepoisOHistorico() {
        Emprestimo devolvido = new Emprestimo(livro, leitor, HOJE.minusDays(40), HOJE.minusDays(26));
        devolvido.devolver(HOJE.minusDays(30), new BigDecimal("1.00"));
        Emprestimo ativoLongo = new Emprestimo(livro, leitor, HOJE.minusDays(2), HOJE.plusDays(12));
        Emprestimo ativoCurto = new Emprestimo(livro, leitor, HOJE.minusDays(10), HOJE.plusDays(4));
        when(emprestimoRepository.findByLeitorIdOrderByDataEmprestimoDescIdDesc(10L))
                .thenReturn(List.of(ativoLongo, ativoCurto, devolvido));

        List<EmprestimoResumo> lista = service.listarDoLeitor(10L);

        assertThat(lista).extracting(EmprestimoResumo::getDataPrevistaDevolucao)
                .containsExactly(HOJE.plusDays(4), HOJE.plusDays(12), HOJE.minusDays(26));
    }

    @Test
    void naoDevolveEmprestimoQueJaFoiDevolvido() {
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(10), HOJE.plusDays(4));
        emprestimo.devolver(HOJE.minusDays(1), new BigDecimal("1.00"));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();

        assertThatThrownBy(() -> service.devolver(5L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já foi devolvido");
    }

    @Test
    void filtroAtrasadosConsultaOsAtivosVencidosAntesDeHoje() {
        Emprestimo atrasado = new Emprestimo(livro, leitor, HOJE.minusDays(20), HOJE.minusDays(6));
        when(emprestimoRepository.findByStatusAndDataPrevistaDevolucaoBeforeOrderByDataPrevistaDevolucaoAscIdAsc(
                StatusEmprestimo.ATIVO, HOJE)).thenReturn(List.of(atrasado));

        List<EmprestimoResumo> lista = service.listar(FiltroEmprestimo.ATRASADOS);

        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).isAtrasado()).isTrue();
        assertThat(lista.get(0).getDiasAtraso()).isEqualTo(6);
    }

    @Test
    void devolverEmprestimoInexistenteFalha() {
        assertThatThrownBy(() -> service.devolver(404L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(livroRepository, never()).buscarParaAtualizar(any());
    }

    // ---------------------------------------------------------------- reservas

    @Test
    void recusaEmprestimoQuandoOsExemplaresLivresEstaoSeparadosParaOutrosLeitores() {
        livroELeitorExistem();
        when(reservaService.exemplaresReservados(1L)).thenReturn(2); // os 2 exemplares estão separados

        assertThatThrownBy(() -> service.registrar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("reservados para outros leitores");
        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
    }

    @Test
    void leitorComReservaProntaRetiraOLivroEAReservaViraAtendida() {
        livroELeitorExistem();
        Reserva reserva = new Reserva(livro, leitor, HOJE.minusDays(3));
        reserva.promover(HOJE.plusDays(2));
        when(reservaService.reservaProntaDoLeitor(1L, 10L)).thenReturn(Optional.of(reserva));
        when(emprestimoRepository.save(any(Emprestimo.class))).thenAnswer(inv -> inv.getArgument(0));

        Emprestimo emprestimo = service.registrar(1L, 10L);

        assertThat(emprestimo.getStatus()).isEqualTo(StatusEmprestimo.ATIVO);
        assertThat(reserva.getStatus()).isEqualTo(com.biblioteca.model.StatusReserva.ATENDIDA);
        assertThat(livro.getExemplaresDisponiveis()).isEqualTo(1);
    }

    @Test
    void registrarAtualizaAFilaDeReservasAntesDeDecidir() {
        livroELeitorExistem();
        when(emprestimoRepository.save(any(Emprestimo.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrar(1L, 10L);

        verify(reservaService).reconciliarFila(livro, HOJE);
    }

    @Test
    void devolverAtualizaAFilaParaSepararOExemplarDevolvido() {
        livro.emprestarExemplar();
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(5), HOJE.plusDays(9));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();

        service.devolver(5L);

        verify(reservaService).reconciliarFila(livro, HOJE);
    }

    // ---------------------------------------------------------------- pesquisa paginada

    @SuppressWarnings("unchecked")
    @Test
    void pesquisaDeAtrasadosFiltraAtivosVencidosAntesDeHoje() {
        Emprestimo atrasado = new Emprestimo(livro, leitor, HOJE.minusDays(20), HOJE.minusDays(6));
        Page<Emprestimo> pagina = new PageImpl<>(List.of(atrasado), PageRequest.of(0, 10), 1);
        when(emprestimoRepository.pesquisar(any(), any(), any(), any())).thenReturn(pagina);

        Page<EmprestimoResumo> resultado = service.pesquisar(FiltroEmprestimo.ATRASADOS, "  Dom 50%_ ", 0);

        ArgumentCaptor<Collection<StatusEmprestimo>> status = ArgumentCaptor.forClass(Collection.class);
        ArgumentCaptor<LocalDate> limite = ArgumentCaptor.forClass(LocalDate.class);
        ArgumentCaptor<String> padrao = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(emprestimoRepository).pesquisar(status.capture(), limite.capture(), padrao.capture(), pageable.capture());

        assertThat(status.getValue()).containsExactly(StatusEmprestimo.ATIVO);
        assertThat(limite.getValue()).isEqualTo(HOJE);
        assertThat(padrao.getValue()).isEqualTo("%dom 50!%!_%"); // % e _ digitados viram texto comum
        assertThat(pageable.getValue().getPageSize()).isEqualTo(EmprestimoService.TAMANHO_PAGINA);
        assertThat(resultado.getContent()).hasSize(1);
        assertThat(resultado.getContent().get(0).isAtrasado()).isTrue();
    }

    @SuppressWarnings("unchecked")
    @Test
    void pesquisaDeTodosIncluiAtivosEDevolvidosESemLimiteDeData() {
        when(emprestimoRepository.pesquisar(any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        service.pesquisar(FiltroEmprestimo.TODOS, null, -3);

        ArgumentCaptor<Collection<StatusEmprestimo>> status = ArgumentCaptor.forClass(Collection.class);
        ArgumentCaptor<LocalDate> limite = ArgumentCaptor.forClass(LocalDate.class);
        ArgumentCaptor<String> padrao = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(emprestimoRepository).pesquisar(status.capture(), limite.capture(), padrao.capture(), pageable.capture());

        assertThat(status.getValue()).containsExactlyInAnyOrder(StatusEmprestimo.ATIVO, StatusEmprestimo.DEVOLVIDO);
        assertThat(limite.getValue()).isAfter(HOJE.plusYears(1000));
        assertThat(padrao.getValue()).isEqualTo("%%");
        assertThat(pageable.getValue().getPageNumber()).isZero(); // página negativa vira a primeira
    }

    // ---------------------------------------------------------------- renovação x fila de reservas

    @Test
    void naoRenovaLivroQueTemGenteNaFilaDeReservas() {
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(10), HOJE.plusDays(4));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();
        when(reservaService.temReservasNaFila(any())).thenReturn(true);

        assertThatThrownBy(() -> service.renovar(5L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("fila de reservas");
        assertThat(emprestimo.getRenovacoes()).isZero();
    }

    @Test
    void leitorTambemNaoRenovaLivroComFilaDeReservas() {
        ReflectionTestUtils.setField(leitor, "id", 10L);
        Emprestimo emprestimo = new Emprestimo(livro, leitor, HOJE.minusDays(10), HOJE.plusDays(4));
        when(emprestimoRepository.findById(5L)).thenReturn(Optional.of(emprestimo));
        emprestimo5TemOLivro();
        when(reservaService.temReservasNaFila(any())).thenReturn(true);

        assertThatThrownBy(() -> service.renovarDoLeitor(5L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("fila de reservas");
        assertThat(emprestimo.getRenovacoes()).isZero();
    }
}
