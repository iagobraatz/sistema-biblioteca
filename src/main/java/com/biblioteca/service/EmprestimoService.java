package com.biblioteca.service;

import com.biblioteca.dto.EmprestimoResumo;
import com.biblioteca.dto.FiltroEmprestimo;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Emprestimo;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.Livro;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.LivroRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras de empréstimo, renovação e devolução. */
@Service
public class EmprestimoService {

    private final EmprestimoRepository emprestimoRepository;
    private final LivroRepository livroRepository;
    private final LeitorRepository leitorRepository;
    private final Clock clock;
    private final int prazoDias;
    private final int maxAtivosPorLeitor;
    private final int maxRenovacoes;
    private final BigDecimal multaPorDia;

    public EmprestimoService(EmprestimoRepository emprestimoRepository,
                             LivroRepository livroRepository,
                             LeitorRepository leitorRepository,
                             Clock clock,
                             @Value("${biblioteca.emprestimo.prazo-dias:14}") int prazoDias,
                             @Value("${biblioteca.emprestimo.max-ativos-por-leitor:3}") int maxAtivosPorLeitor,
                             @Value("${biblioteca.emprestimo.max-renovacoes:1}") int maxRenovacoes,
                             @Value("${biblioteca.emprestimo.multa-por-dia:1.00}") BigDecimal multaPorDia) {
        this.emprestimoRepository = emprestimoRepository;
        this.livroRepository = livroRepository;
        this.leitorRepository = leitorRepository;
        this.clock = clock;
        this.prazoDias = prazoDias;
        this.maxAtivosPorLeitor = maxAtivosPorLeitor;
        this.maxRenovacoes = maxRenovacoes;
        this.multaPorDia = multaPorDia;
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

        if (!livro.temExemplarDisponivel()) {
            throw new RegraNegocioException("Não há exemplares disponíveis de \"" + livro.getTitulo() + "\".");
        }
        if (emprestimoRepository.existsByLeitorIdAndLivroIdAndStatus(leitorId, livroId, StatusEmprestimo.ATIVO)) {
            throw new RegraNegocioException("Este leitor já está com um exemplar deste livro.");
        }
        if (emprestimoRepository.existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(
                leitorId, StatusEmprestimo.ATIVO, hoje)) {
            throw new RegraNegocioException("O leitor tem empréstimo em atraso e não pode retirar novos livros.");
        }
        if (emprestimoRepository.countByLeitorIdAndStatus(leitorId, StatusEmprestimo.ATIVO) >= maxAtivosPorLeitor) {
            throw new RegraNegocioException("O leitor atingiu o limite de " + maxAtivosPorLeitor
                    + " empréstimos ativos.");
        }

        livro.emprestarExemplar();
        Emprestimo emprestimo = new Emprestimo(livro, leitor, hoje, hoje.plusDays(prazoDias));
        return emprestimoRepository.save(emprestimo);
    }

    @Transactional
    public Emprestimo devolver(Long id) {
        Emprestimo emprestimo = carregarTravandoOLivro(id);
        emprestimo.devolver(LocalDate.now(clock), multaPorDia); // valida se ainda está ativo
        emprestimo.getLivro().devolverExemplar();
        return emprestimo;
    }

    @Transactional
    public Emprestimo renovar(Long id) {
        Emprestimo emprestimo = carregarTravandoOLivro(id);
        emprestimo.renovar(LocalDate.now(clock), prazoDias, maxRenovacoes);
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
        emprestimo.renovar(LocalDate.now(clock), prazoDias, maxRenovacoes);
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

    @Transactional(readOnly = true)
    public List<EmprestimoResumo> ultimos() {
        LocalDate hoje = LocalDate.now(clock);
        return emprestimoRepository.findFirst5ByOrderByDataEmprestimoDescIdDesc()
                .stream().map(e -> paraResumo(e, hoje)).toList();
    }

    public int getPrazoDias() {
        return prazoDias;
    }

    public int getMaxAtivosPorLeitor() {
        return maxAtivosPorLeitor;
    }

    public BigDecimal getMultaPorDia() {
        return multaPorDia;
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

    private Emprestimo buscarEntidade(Long id) {
        return emprestimoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empréstimo não encontrado (id " + id + ")."));
    }

    private EmprestimoResumo paraResumo(Emprestimo emprestimo, LocalDate hoje) {
        return EmprestimoResumo.de(emprestimo, hoje, multaPorDia, maxRenovacoes);
    }
}
