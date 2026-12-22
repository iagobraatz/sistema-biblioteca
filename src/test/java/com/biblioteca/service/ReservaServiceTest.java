package com.biblioteca.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.biblioteca.config.RegrasReserva;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.Livro;
import com.biblioteca.model.Reserva;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.model.StatusReserva;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.LivroRepository;
import com.biblioteca.repository.ReservaRepository;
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
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 16);

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private LivroRepository livroRepository;
    @Mock
    private LeitorRepository leitorRepository;
    @Mock
    private EmprestimoRepository emprestimoRepository;

    private ReservaService service;
    private Livro livro;
    private Leitor leitor;

    @BeforeEach
    void preparar() {
        Clock relogio = Clock.fixed(HOJE.atTime(12, 0).atZone(ZONA).toInstant(), ZONA);
        service = new ReservaService(reservaRepository, livroRepository, leitorRepository,
                emprestimoRepository, relogio, new RegrasReserva()); // padrão: 3 dias e 3 reservas

        livro = new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", "Romance", 1899, 1);
        ReflectionTestUtils.setField(livro, "id", 1L);
        leitor = new Leitor("Ana Souza", "ana@example.com", null, HOJE.minusDays(30));
        ReflectionTestUtils.setField(leitor, "id", 10L);
    }

    private void livroELeitorExistem() {
        when(livroRepository.buscarParaAtualizar(1L)).thenReturn(Optional.of(livro));
        when(leitorRepository.buscarParaAtualizar(10L)).thenReturn(Optional.of(leitor));
    }

    private Reserva naFila(Leitor dono) {
        return new Reserva(livro, dono, HOJE.minusDays(1));
    }

    private Leitor outroLeitor(long id) {
        Leitor outro = new Leitor("Leitor " + id, "l" + id + "@example.com", null, HOJE.minusDays(30));
        ReflectionTestUtils.setField(outro, "id", id);
        return outro;
    }

    // ---------------------------------------------------------------- reservar

    @Test
    void reservaQuandoNaoHaExemplarLivre() {
        livro.emprestarExemplar(); // único exemplar emprestado
        livroELeitorExistem();
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva reserva = service.reservar(1L, 10L);

        assertThat(reserva.getStatus()).isEqualTo(StatusReserva.ATIVA);
        assertThat(reserva.getDataReserva()).isEqualTo(HOJE);
    }

    @Test
    void recusaReservaQuandoHaExemplarLivre() {
        livroELeitorExistem(); // 1 exemplar na estante

        assertThatThrownBy(() -> service.reservar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Há exemplar disponível");
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    void exemplarSeparadoParaOutraPessoaNaoContaComoLivre() {
        // o exemplar está na estante, mas já foi separado para a primeira da fila
        livroELeitorExistem();
        when(reservaRepository.countByLivroIdAndStatus(1L, StatusReserva.DISPONIVEL)).thenReturn(1L);
        Reserva prontaDeOutro = naFila(outroLeitor(20));
        prontaDeOutro.promover(HOJE.plusDays(2));
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.DISPONIVEL))
                .thenReturn(List.of(prontaDeOutro));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva reserva = service.reservar(1L, 10L);

        assertThat(reserva.getStatus()).isEqualTo(StatusReserva.ATIVA);
    }

    @Test
    void recusaReservaRepetidaDoMesmoLivro() {
        livro.emprestarExemplar();
        livroELeitorExistem();
        when(reservaRepository.existsByLeitorIdAndLivroIdAndStatusIn(any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.reservar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já tem uma reserva");
    }

    @Test
    void recusaReservaDeLivroQueOLeitorJaEstaLendo() {
        livro.emprestarExemplar();
        livroELeitorExistem();
        when(emprestimoRepository.existsByLeitorIdAndLivroIdAndStatus(10L, 1L, StatusEmprestimo.ATIVO))
                .thenReturn(true);

        assertThatThrownBy(() -> service.reservar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já está com um exemplar");
    }

    @Test
    void recusaReservaDeLeitorComEmprestimoEmAtraso() {
        livro.emprestarExemplar();
        livroELeitorExistem();
        when(emprestimoRepository.existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(
                10L, StatusEmprestimo.ATIVO, HOJE)).thenReturn(true);

        assertThatThrownBy(() -> service.reservar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("atraso");
    }

    @Test
    void recusaReservaAcimaDoLimiteDoLeitor() {
        livro.emprestarExemplar();
        livroELeitorExistem();
        when(reservaRepository.countByLeitorIdAndStatusIn(any(), any())).thenReturn(3L);

        assertThatThrownBy(() -> service.reservar(1L, 10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("limite de 3");
    }

    // ---------------------------------------------------------------- fila

    @Test
    void exemplarLivreVaiParaAPrimeiraDaFilaComPrazoParaRetirada() {
        Reserva primeira = naFila(outroLeitor(20));
        Reserva segunda = naFila(outroLeitor(21));
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.DISPONIVEL))
                .thenReturn(List.of()); // ninguém com reserva pronta ainda
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.ATIVA))
                .thenReturn(List.of(primeira, segunda));

        service.reconciliarFila(livro, HOJE); // 1 exemplar livre na estante

        assertThat(primeira.getStatus()).isEqualTo(StatusReserva.DISPONIVEL);
        assertThat(primeira.getDataLimiteRetirada()).isEqualTo(HOJE.plusDays(3));
        assertThat(segunda.getStatus()).isEqualTo(StatusReserva.ATIVA);
    }

    @Test
    void reservaProntaVencidaExpiraEAVezPassaParaAProxima() {
        Reserva vencida = naFila(outroLeitor(20));
        vencida.promover(HOJE.minusDays(1));
        Reserva proxima = naFila(outroLeitor(21));
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.DISPONIVEL))
                .thenReturn(List.of(vencida));
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.ATIVA))
                .thenReturn(List.of(proxima));

        service.reconciliarFila(livro, HOJE);

        assertThat(vencida.getStatus()).isEqualTo(StatusReserva.EXPIRADA);
        assertThat(proxima.getStatus()).isEqualTo(StatusReserva.DISPONIVEL);
    }

    @Test
    void naoPromoveNinguemQuandoOExemplarLivreJaEstaSeparado() {
        Reserva pronta = naFila(outroLeitor(20));
        pronta.promover(HOJE.plusDays(1)); // ainda no prazo
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.DISPONIVEL))
                .thenReturn(List.of(pronta));

        service.reconciliarFila(livro, HOJE);

        assertThat(pronta.getStatus()).isEqualTo(StatusReserva.DISPONIVEL);
        verify(reservaRepository, never()).findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.ATIVA);
    }

    // ---------------------------------------------------------------- cancelar

    private void reservaTemOLivro(Long reservaId, Reserva reserva) {
        when(reservaRepository.buscarIdDoLivro(reservaId)).thenReturn(Optional.of(1L));
        when(livroRepository.buscarParaAtualizar(1L)).thenReturn(Optional.of(livro));
        when(reservaRepository.findById(reservaId)).thenReturn(Optional.of(reserva));
    }

    @Test
    void cancelarReservaProntaPassaOExemplarParaAProximaDaFila() {
        Reserva pronta = naFila(leitor);
        pronta.promover(HOJE.plusDays(2));
        Reserva proxima = naFila(outroLeitor(21));
        reservaTemOLivro(5L, pronta);
        // depois do cancelamento (gravado na transação), não sobra reserva pronta e a fila tem a próxima
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.DISPONIVEL))
                .thenReturn(List.of());
        when(reservaRepository.findByLivroIdAndStatusOrderByIdAsc(1L, StatusReserva.ATIVA))
                .thenReturn(List.of(proxima));

        service.cancelarDoLeitor(5L, 10L);

        assertThat(pronta.getStatus()).isEqualTo(StatusReserva.CANCELADA);
        assertThat(proxima.getStatus()).isEqualTo(StatusReserva.DISPONIVEL);
    }

    @Test
    void leitorNaoCancelaReservaDeOutraPessoa() {
        Reserva doOutro = naFila(outroLeitor(20));
        reservaTemOLivro(5L, doOutro);

        assertThatThrownBy(() -> service.cancelarDoLeitor(5L, 10L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThat(doOutro.getStatus()).isEqualTo(StatusReserva.ATIVA);
    }

    @Test
    void adminCancelaReservaDeQualquerLeitor() {
        Reserva doLeitor = naFila(outroLeitor(20));
        reservaTemOLivro(5L, doLeitor);

        service.cancelarComoAdmin(5L);

        assertThat(doLeitor.getStatus()).isEqualTo(StatusReserva.CANCELADA);
    }

    @Test
    void cancelarReservaInexistenteFalha() {
        assertThatThrownBy(() -> service.cancelarComoAdmin(404L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    // ---------------------------------------------------------------- consultas

    @Test
    void resumoMostraAPosicaoNaFilaEReservaVencidaComoExpirada() {
        Reserva naFilaDoLeitor = naFila(leitor);
        ReflectionTestUtils.setField(naFilaDoLeitor, "id", 7L);
        Reserva vencida = naFila(leitor);
        ReflectionTestUtils.setField(vencida, "id", 6L);
        vencida.promover(HOJE.minusDays(1)); // prazo passou, mas a rotina ainda não gravou a expiração
        when(reservaRepository.findByLeitorIdOrderByIdDesc(10L)).thenReturn(List.of(naFilaDoLeitor, vencida));
        when(reservaRepository.countByLivroIdAndStatusAndIdLessThan(1L, StatusReserva.ATIVA, 7L)).thenReturn(2L);

        var resumos = service.listarDoLeitor(10L);

        assertThat(resumos.get(0).isNaFila()).isTrue();
        assertThat(resumos.get(0).getPosicao()).isEqualTo(3); // duas à frente
        assertThat(resumos.get(1).getStatus()).isEqualTo(StatusReserva.EXPIRADA);
        assertThat(resumos.get(1).isAberta()).isFalse();
    }

    // ---------------------------------------------------------------- contagens respeitam o prazo

    @Test
    void exemplaresSeparadosSoContamReservasDentroDoPrazo() {
        when(reservaRepository.contarPorLivroNoPrazo(StatusReserva.DISPONIVEL, HOJE))
                .thenReturn(List.<Object[]>of(new Object[]{1L, 2L}, new Object[]{5L, 1L}));

        var separados = service.exemplaresReservadosPorLivro();

        assertThat(separados).containsEntry(1L, 2L).containsEntry(5L, 1L).hasSize(2);
    }

    @Test
    void avisoDeReservaProntaIgnoraAsQueJaVenceram() {
        when(reservaRepository.countByLeitorIdAndStatusAndDataLimiteRetiradaGreaterThanEqual(
                10L, StatusReserva.DISPONIVEL, HOJE)).thenReturn(1L);

        assertThat(service.contarProntasDoLeitor(10L)).isEqualTo(1);
    }

    @Test
    void sabeSeOLivroTemGenteNaFila() {
        when(reservaRepository.countByLivroIdAndStatus(1L, StatusReserva.ATIVA)).thenReturn(2L);
        when(reservaRepository.countByLivroIdAndStatus(2L, StatusReserva.ATIVA)).thenReturn(0L);

        assertThat(service.temReservasNaFila(1L)).isTrue();
        assertThat(service.temReservasNaFila(2L)).isFalse();
    }
}
