package com.biblioteca.service;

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
import com.biblioteca.util.Busca;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de empréstimo, renovação e devolução. */
@Service
public class EmprestimoService {

    /** Itens por página na tela de empréstimos. */
    public static final int TAMANHO_PAGINA = 10;

    /** Data bem distante: usada quando o filtro não limita por data de devolução. */
    private static final LocalDate SEM_LIMITE = LocalDate.of(9999, 12, 31);

    private final EmprestimoRepository emprestimoRepository;
    private final LivroRepository livroRepository;
    private final LeitorRepository leitorRepository;
    private final ReservaService reservaService;
    private final Clock clock;
    private final RegrasEmprestimo regras;

    public EmprestimoService(EmprestimoRepository emprestimoRepository,
                             LivroRepository livroRepository,
                             LeitorRepository leitorRepository,
                             ReservaService reservaService,
                             Clock clock,
                             RegrasEmprestimo regras) {
        this.emprestimoRepository = emprestimoRepository;
        this.livroRepository = livroRepository;
        this.leitorRepository = leitorRepository;
        this.reservaService = reservaService;
        this.clock = clock;
        this.regras = regras;
    }

    @Transactional
    public Emprestimo registrar(Long livroId, Long leitorId) {
        LocalDate hoje = LocalDate.now(clock);

        // trava a linha do livro (sempre antes do leitor, para evitar deadlock): dois empréstimos
        // ao mesmo tempo não levam o mesmo último exemplar
        Livro livro = livroRepository.buscarParaAtualizar(livroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro não encontrado (id " + livroId + ")."));
        // trava também o leitor: duas requisições dele ao mesmo tempo não furam o limite de ativos
        Leitor leitor = leitorRepository.buscarParaAtualizar(leitorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor não encontrado (id " + leitorId + ")."));

        // atualiza a fila de reservas (expira o que venceu, separa exemplares para quem está na fila)
        reservaService.reconciliarFila(livro, hoje);
        Optional<Reserva> reservaDoLeitor = reservaService.reservaProntaDoLeitor(livroId, leitorId);

        if (!livro.temExemplarDisponivel()) {
            throw new RegraNegocioException("Não há exemplares disponíveis de \"" + livro.getTitulo() + "\".");
        }
        // exemplares separados para quem reservou só podem ser retirados por quem reservou
        if (reservaDoLeitor.isEmpty()
                && livro.getExemplaresDisponiveis() - reservaService.exemplaresReservados(livroId) <= 0) {
            throw new RegraNegocioException("Os exemplares disponíveis de \"" + livro.getTitulo()
                    + "\" estão reservados para outros leitores.");
        }
        if (emprestimoRepository.existsByLeitorIdAndLivroIdAndStatus(leitorId, livroId, StatusEmprestimo.ATIVO)) {
            throw new RegraNegocioException("Este leitor já está com um exemplar deste livro.");
        }
        if (emprestimoRepository.existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(
                leitorId, StatusEmprestimo.ATIVO, hoje)) {
            throw new RegraNegocioException("O leitor tem empréstimo em atraso e não pode retirar novos livros.");
        }
        if (emprestimoRepository.countByLeitorIdAndStatus(leitorId, StatusEmprestimo.ATIVO)
                >= regras.getMaxAtivosPorLeitor()) {
            throw new RegraNegocioException("O leitor atingiu o limite de " + regras.getMaxAtivosPorLeitor()
                    + " empréstimos ativos.");
        }

        livro.emprestarExemplar();
        reservaDoLeitor.ifPresent(Reserva::atender);
        Emprestimo emprestimo = new Emprestimo(livro, leitor, hoje, hoje.plusDays(regras.getPrazoDias()));
        return emprestimoRepository.save(emprestimo);
    }

    @Transactional
    public Emprestimo devolver(Long id) {
        Emprestimo emprestimo = carregarTravandoOLivro(id);
        LocalDate hoje = LocalDate.now(clock);
        emprestimo.devolver(hoje, regras.getMultaPorDia()); // valida se ainda está ativo
        emprestimo.getLivro().devolverExemplar();
        // o exemplar devolvido pode ser separado para a primeira reserva da fila
        reservaService.reconciliarFila(emprestimo.getLivro(), hoje);
        return emprestimo;
    }

    @Transactional
    public Emprestimo renovar(Long id) {
        Emprestimo emprestimo = carregarTravandoOLivro(id);
        exigirSemFilaDeReservas(emprestimo);
        emprestimo.renovar(LocalDate.now(clock), regras.getPrazoDias(), regras.getMaxRenovacoes());
        return emprestimo;
    }

    /** Renovação feita pelo próprio leitor: só vale para empréstimos dele. */
    @Transactional
    public Emprestimo renovarDoLeitor(Long id, Long leitorId) {
        Emprestimo emprestimo = carregarTravandoOLivro(id);
        if (!emprestimo.getLeitor().getId().equals(leitorId)) {
            // não revela que o empréstimo existe e pertence a outra pessoa
            throw new RecursoNaoEncontradoException("Empréstimo não encontrado (id " + id + ").");
        }
        exigirSemFilaDeReservas(emprestimo);
        emprestimo.renovar(LocalDate.now(clock), regras.getPrazoDias(), regras.getMaxRenovacoes());
        return emprestimo;
    }

    /** Empréstimos de um leitor: ativos primeiro (os que vencem antes no topo), depois o histórico recente. */
    @Transactional(readOnly = true)
    public List<EmprestimoResumo> listarDoLeitor(Long leitorId) {
        LocalDate hoje = LocalDate.now(clock);
        List<EmprestimoResumo> todos = emprestimoRepository.findByLeitorIdOrderByDataEmprestimoDescIdDesc(leitorId)
                .stream().map(e -> paraResumo(e, hoje)).toList();

        List<EmprestimoResumo> resultado = new ArrayList<>(todos.stream()
                .filter(EmprestimoResumo::isAtivo)
                .sorted(Comparator.comparing(EmprestimoResumo::getDataPrevistaDevolucao))
                .toList());
        resultado.addAll(todos.stream().filter(r -> !r.isAtivo()).toList());
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<EmprestimoResumo> listar(FiltroEmprestimo filtro) {
        LocalDate hoje = LocalDate.now(clock);
        List<Emprestimo> emprestimos;
        switch (filtro) {
            case ATIVOS:
                emprestimos = emprestimoRepository
                        .findByStatusOrderByDataPrevistaDevolucaoAscIdAsc(StatusEmprestimo.ATIVO);
                break;
            case ATRASADOS:
                emprestimos = emprestimoRepository
                        .findByStatusAndDataPrevistaDevolucaoBeforeOrderByDataPrevistaDevolucaoAscIdAsc(
                                StatusEmprestimo.ATIVO, hoje);
                break;
            case DEVOLVIDOS:
                emprestimos = emprestimoRepository
                        .findByStatusOrderByDataDevolucaoDescIdDesc(StatusEmprestimo.DEVOLVIDO);
                break;
            default:
                emprestimos = emprestimoRepository.findAllByOrderByDataEmprestimoDescIdDesc();
                break;
        }
        return emprestimos.stream().map(e -> paraResumo(e, hoje)).toList();
    }

    /** Tela de empréstimos: filtro por situação + busca por livro/leitor + paginação. */
    @Transactional(readOnly = true)
    public Page<EmprestimoResumo> pesquisar(FiltroEmprestimo filtro, String busca, int pagina) {
        LocalDate hoje = LocalDate.now(clock);

        Collection<StatusEmprestimo> status;
        LocalDate limite = SEM_LIMITE;
        Sort ordem;
        switch (filtro) {
            case ATIVOS:
                status = List.of(StatusEmprestimo.ATIVO);
                ordem = Sort.by(Sort.Direction.ASC, "dataPrevistaDevolucao", "id");
                break;
            case ATRASADOS:
                status = List.of(StatusEmprestimo.ATIVO);
                limite = hoje; // ativos com devolução prevista antes de hoje
                ordem = Sort.by(Sort.Direction.ASC, "dataPrevistaDevolucao", "id");
                break;
            case DEVOLVIDOS:
                status = List.of(StatusEmprestimo.DEVOLVIDO);
                ordem = Sort.by(Sort.Direction.DESC, "dataDevolucao", "id");
                break;
            default:
                status = List.of(StatusEmprestimo.ATIVO, StatusEmprestimo.DEVOLVIDO);
                ordem = Sort.by(Sort.Direction.DESC, "dataEmprestimo", "id");
                break;
        }
        Pageable pageable = PageRequest.of(Math.max(0, pagina), TAMANHO_PAGINA, ordem);
        return emprestimoRepository.pesquisar(status, limite, Busca.padraoLike(busca), pageable)
                .map(e -> paraResumo(e, hoje));
    }

    @Transactional(readOnly = true)
    public List<EmprestimoResumo> ultimos() {
        LocalDate hoje = LocalDate.now(clock);
        return emprestimoRepository.findFirst5ByOrderByDataEmprestimoDescIdDesc()
                .stream().map(e -> paraResumo(e, hoje)).toList();
    }

    public int getPrazoDias() {
        return regras.getPrazoDias();
    }

    public int getMaxAtivosPorLeitor() {
        return regras.getMaxAtivosPorLeitor();
    }

    public BigDecimal getMultaPorDia() {
        return regras.getMultaPorDia();
    }

    /**
     * O livro funciona como "fechadura" de todas as operações sobre os seus empréstimos
     * (registrar, devolver e renovar). Aqui ele é travado ANTES de o empréstimo ser lido: quem chega
     * depois espera o commit do primeiro e já enxerga o estado atualizado (por exemplo, "já foi
     * devolvido"), em vez de trabalhar com dados antigos e cair num conflito.
     */
    private Emprestimo carregarTravandoOLivro(Long emprestimoId) {
        Long livroId = emprestimoRepository.buscarIdDoLivro(emprestimoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Empréstimo não encontrado (id " + emprestimoId + ")."));
        livroRepository.buscarParaAtualizar(livroId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro do empréstimo não encontrado."));
        return buscarEntidade(emprestimoId);
    }

    /** Livro com gente esperando na fila não é renovado: o exemplar tem de voltar na data prevista. */
    private void exigirSemFilaDeReservas(Emprestimo emprestimo) {
        if (emprestimo.estaAtivo() && reservaService.temReservasNaFila(emprestimo.getLivro().getId())) {
            throw new RegraNegocioException("Há leitores na fila de reservas deste livro, então ele não pode "
                    + "ser renovado. Devolva-o até a data prevista.");
        }
    }

    private Emprestimo buscarEntidade(Long id) {
        return emprestimoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empréstimo não encontrado (id " + id + ")."));
    }

    private EmprestimoResumo paraResumo(Emprestimo emprestimo, LocalDate hoje) {
        return EmprestimoResumo.de(emprestimo, hoje, regras.getMultaPorDia(), regras.getMaxRenovacoes());
    }
}
