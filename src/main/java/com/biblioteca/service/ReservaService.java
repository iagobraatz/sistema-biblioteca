package com.biblioteca.service;

import com.biblioteca.config.RegrasReserva;
import com.biblioteca.dto.ReservaResumo;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reservas de livros sem exemplar livre.
 * <p>
 * Funcionamento: cada livro tem uma fila (reservas ATIVAS, por ordem de chegada). Quando sobra exemplar
 * livre (alguém devolve, o admin cadastra mais exemplares, uma reserva é cancelada ou expira), a primeira
 * da fila vira DISPONIVEL e o exemplar fica separado para ela até a data limite. Nesse período ninguém
 * mais consegue retirá-lo no balcão. Passado o prazo, a reserva expira e a vez passa para a próxima.
 * <p>
 * Como no empréstimo, o livro é a "fechadura": toda operação trava a linha do livro primeiro.
 */
@Service
public class ReservaService {

    private static final List<StatusReserva> ABERTAS = List.of(StatusReserva.ATIVA, StatusReserva.DISPONIVEL);

    private final ReservaRepository reservaRepository;
    private final LivroRepository livroRepository;
    private final LeitorRepository leitorRepository;
    private final EmprestimoRepository emprestimoRepository;
    private final Clock clock;
    private final RegrasReserva regras;

    public ReservaService(ReservaRepository reservaRepository, LivroRepository livroRepository,
                          LeitorRepository leitorRepository, EmprestimoRepository emprestimoRepository,
                          Clock clock, RegrasReserva regras) {
        this.reservaRepository = reservaRepository;
        this.livroRepository = livroRepository;
        this.leitorRepository = leitorRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.clock = clock;
        this.regras = regras;
    }

    // ------------------------------------------------------------------ ações do leitor e do admin

    @Transactional
    public Reserva reservar(Long livroId, Long leitorId) {
        LocalDate hoje = LocalDate.now(clock);

        Livro livro = livroRepository.buscarParaAtualizar(livroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro não encontrado (id " + livroId + ")."));
        Leitor leitor = leitorRepository.buscarParaAtualizar(leitorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor não encontrado (id " + leitorId + ")."));

        reconciliarFila(livro, hoje);

        if (reservaRepository.existsByLeitorIdAndLivroIdAndStatusIn(leitorId, livroId, ABERTAS)) {
            throw new RegraNegocioException("Você já tem uma reserva aberta para este livro.");
        }
        if (emprestimoRepository.existsByLeitorIdAndLivroIdAndStatus(leitorId, livroId, StatusEmprestimo.ATIVO)) {
            throw new RegraNegocioException("Você já está com um exemplar deste livro.");
        }
        if (emprestimoRepository.existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(
                leitorId, StatusEmprestimo.ATIVO, hoje)) {
            throw new RegraNegocioException("Há empréstimo seu em atraso. Devolva-o para poder reservar livros.");
        }
        if (reservaRepository.countByLeitorIdAndStatusIn(leitorId, ABERTAS) >= regras.getMaxPorLeitor()) {
            throw new RegraNegocioException("Você atingiu o limite de " + regras.getMaxPorLeitor()
                    + " reservas abertas.");
        }
        if (exemplaresLivres(livro) > 0) {
            throw new RegraNegocioException("Há exemplar disponível de \"" + livro.getTitulo()
                    + "\". Peça o empréstimo no balcão; não é preciso reservar.");
        }
        return reservaRepository.save(new Reserva(livro, leitor, hoje));
    }

    /** O leitor cancela a própria reserva (a de outra pessoa se comporta como inexistente). */
    @Transactional
    public Reserva cancelarDoLeitor(Long reservaId, Long leitorId) {
        Reserva reserva = carregarTravandoOLivro(reservaId);
        if (!reserva.getLeitor().getId().equals(leitorId)) {
            throw new RecursoNaoEncontradoException("Reserva não encontrada (id " + reservaId + ").");
        }
        return encerrar(reserva);
    }

    @Transactional
    public Reserva cancelarComoAdmin(Long reservaId) {
        return encerrar(carregarTravandoOLivro(reservaId));
    }

    private Reserva encerrar(Reserva reserva) {
        reserva.cancelar();
        // se estava pronta para retirada, o exemplar volta a ficar livre e a fila anda
        reconciliarFila(reserva.getLivro(), LocalDate.now(clock));
        return reserva;
    }

    // ------------------------------------------------------------------ consultas

    @Transactional(readOnly = true)
    public List<ReservaResumo> listarDoLeitor(Long leitorId) {
        LocalDate hoje = LocalDate.now(clock);
        return reservaRepository.findByLeitorIdOrderByIdDesc(leitorId).stream()
                .map(r -> resumir(r, hoje)).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservaResumo> listarParaAdmin(boolean somenteAbertas) {
        LocalDate hoje = LocalDate.now(clock);
        List<Reserva> reservas = somenteAbertas
                ? reservaRepository.findByStatusInOrderByIdDesc(ABERTAS)
                : reservaRepository.findFirst200ByOrderByIdDesc();
        return reservas.stream()
                .map(r -> resumir(r, hoje))
                .filter(r -> !somenteAbertas || r.isAberta())
                .toList();
    }

    /** Reservas abertas do leitor, indexadas pelo id do livro (para o catálogo). */
    @Transactional(readOnly = true)
    public Map<Long, ReservaResumo> reservasAbertasDoLeitorPorLivro(Long leitorId) {
        LocalDate hoje = LocalDate.now(clock);
        Map<Long, ReservaResumo> mapa = new LinkedHashMap<>();
        for (Reserva reserva : reservaRepository.findByLeitorIdOrderByIdDesc(leitorId)) {
            ReservaResumo resumo = resumir(reserva, hoje);
            if (resumo.isAberta()) {
                mapa.put(resumo.getLivroId(), resumo);
            }
        }
        return mapa;
    }

    /** id do livro -> quantos exemplares estão separados para leitores (para o catálogo). */
    @Transactional(readOnly = true)
    public Map<Long, Long> exemplaresReservadosPorLivro() {
        Map<Long, Long> mapa = new HashMap<>();
        // só conta as que ainda estão no prazo: uma vencida já não separa o exemplar, mesmo antes de a rotina gravar isso
        for (Object[] linha : reservaRepository.contarPorLivroNoPrazo(StatusReserva.DISPONIVEL, LocalDate.now(clock))) {
            mapa.put(((Number) linha[0]).longValue(), ((Number) linha[1]).longValue());
        }
        return mapa;
    }

    @Transactional(readOnly = true)
    public long contarProntasDoLeitor(Long leitorId) {
        return reservaRepository.countByLeitorIdAndStatusAndDataLimiteRetiradaGreaterThanEqual(
                leitorId, StatusReserva.DISPONIVEL, LocalDate.now(clock));
    }

    /** Há leitores esperando na fila deste livro? (Nesse caso o empréstimo atual não pode ser renovado.) */
    @Transactional(readOnly = true)
    public boolean temReservasNaFila(Long livroId) {
        return reservaRepository.countByLivroIdAndStatus(livroId, StatusReserva.ATIVA) > 0;
    }

    // ------------------------------------------------------------------ usado pelo EmprestimoService
    // (sempre chamados dentro da transação de quem já travou o livro)

    /** Quantos exemplares do livro estão separados para quem reservou. */
    public int exemplaresReservados(Long livroId) {
        return (int) reservaRepository.countByLivroIdAndStatus(livroId, StatusReserva.DISPONIVEL);
    }

    /** A reserva pronta para retirada que este leitor tem para o livro, se houver. */
    public Optional<Reserva> reservaProntaDoLeitor(Long livroId, Long leitorId) {
        return reservaRepository.findFirstByLivroIdAndLeitorIdAndStatus(livroId, leitorId, StatusReserva.DISPONIVEL);
    }

    /**
     * Mantém a fila em dia: expira as reservas prontas cujo prazo passou e, havendo exemplar livre,
     * promove as primeiras da fila. O livro já deve estar travado por quem chama.
     */
    public void reconciliarFila(Livro livro, LocalDate hoje) {
        Long livroId = livro.getId();

        int separados = 0;
        for (Reserva pronta : reservaRepository.findByLivroIdAndStatusOrderByIdAsc(livroId, StatusReserva.DISPONIVEL)) {
            if (pronta.getDataLimiteRetirada().isBefore(hoje)) {
                pronta.expirar();
            } else {
                separados++;
            }
        }

        int livres = livro.getExemplaresDisponiveis() - separados;
        if (livres <= 0) {
            return;
        }
        LocalDate limite = hoje.plusDays(regras.getValidadeDias());
        for (Reserva naFila : reservaRepository.findByLivroIdAndStatusOrderByIdAsc(livroId, StatusReserva.ATIVA)) {
            if (livres <= 0) {
                break;
            }
            naFila.promover(limite);
            livres--;
        }
    }

    // ------------------------------------------------------------------ rotina de manutenção

    @Transactional(readOnly = true)
    public List<Long> livrosComReservasAbertas() {
        return reservaRepository.livrosComReservasEm(ABERTAS);
    }

    /** Usado pelo agendador: expira o que venceu e anda com a fila de um livro. */
    @Transactional
    public void reconciliarLivro(Long livroId) {
        livroRepository.buscarParaAtualizar(livroId)
                .ifPresent(livro -> reconciliarFila(livro, LocalDate.now(clock)));
    }

    // ------------------------------------------------------------------ apoio

    private int exemplaresLivres(Livro livro) {
        return livro.getExemplaresDisponiveis() - exemplaresReservados(livro.getId());
    }

    /** Descobre o livro da reserva, trava o livro e só então lê a reserva (assim ela já vem atualizada). */
    private Reserva carregarTravandoOLivro(Long reservaId) {
        Long livroId = reservaRepository.buscarIdDoLivro(reservaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva não encontrada (id " + reservaId + ")."));
        livroRepository.buscarParaAtualizar(livroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro da reserva não encontrado."));
        return reservaRepository.findById(reservaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva não encontrada (id " + reservaId + ")."));
    }

    private ReservaResumo resumir(Reserva reserva, LocalDate hoje) {
        long posicao = 0;
        if (reserva.getStatus() == StatusReserva.ATIVA) {
            posicao = reservaRepository.countByLivroIdAndStatusAndIdLessThan(
                    reserva.getLivro().getId(), StatusReserva.ATIVA, reserva.getId()) + 1;
        }
        return ReservaResumo.de(reserva, hoje, posicao);
    }
}
