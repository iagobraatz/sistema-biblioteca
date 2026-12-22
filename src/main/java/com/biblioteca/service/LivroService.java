package com.biblioteca.service;

import com.biblioteca.dto.LivroForm;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Livro;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LivroRepository;
import com.biblioteca.util.Busca;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LivroService {

    private final LivroRepository livroRepository;
    private final EmprestimoRepository emprestimoRepository;
    private final ReservaService reservaService;
    private final Clock clock;

    public LivroService(LivroRepository livroRepository, EmprestimoRepository emprestimoRepository,
                        ReservaService reservaService, Clock clock) {
        this.livroRepository = livroRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.reservaService = reservaService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Livro> listar(String busca) {
        if (busca == null || busca.isBlank()) {
            return livroRepository.findAllByOrderByTituloAsc();
        }
        return livroRepository.buscar(Busca.padraoLike(busca));
    }

    @Transactional(readOnly = true)
    public List<Livro> listarDisponiveis() {
        return livroRepository.findByExemplaresDisponiveisGreaterThanOrderByTituloAsc(0);
    }

    @Transactional(readOnly = true)
    public Livro buscarPorId(Long id) {
        return livroRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro não encontrado (id " + id + ")."));
    }

    @Transactional
    public Livro salvar(LivroForm form) {
        String isbn = normalizarIsbn(form.getIsbn());
        if (!isbn.matches("\\d{13}|\\d{9}[\\dX]")) {
            throw new RegraNegocioException("ISBN inválido: informe 10 ou 13 dígitos (hífens são opcionais).");
        }
        String titulo = form.getTitulo().trim();
        String autor = form.getAutor().trim();
        String categoria = textoOuNulo(form.getCategoria());

        if (form.getId() == null) {
            if (livroRepository.existsByIsbn(isbn)) {
                throw new RegraNegocioException("Já existe um livro cadastrado com este ISBN.");
            }
            Livro novo = new Livro(titulo, autor, isbn, categoria,
                    form.getAnoPublicacao(), form.getExemplaresTotal());
            return livroRepository.save(novo);
        }

        // trava o livro (como empréstimos e reservas): a edição não corre junto com outra operação sobre ele
        Livro livro = livroRepository.buscarParaAtualizar(form.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Livro não encontrado (id " + form.getId() + ")."));
        if (livroRepository.existsByIsbnAndIdNot(isbn, livro.getId())) {
            throw new RegraNegocioException("Já existe outro livro cadastrado com este ISBN.");
        }

        // põe a fila em dia antes de conferir quantos exemplares estão separados para reservas
        LocalDate hoje = LocalDate.now(clock);
        reservaService.reconciliarFila(livro, hoje);
        int separados = reservaService.exemplaresReservados(livro.getId());
        int minimo = livro.getExemplaresEmprestados() + separados;
        if (form.getExemplaresTotal() < minimo) {
            throw new RegraNegocioException("O total de exemplares não pode ser menor que " + minimo + ": "
                    + livro.getExemplaresEmprestados() + " emprestado(s) e " + separados
                    + " separado(s) para reservas.");
        }

        livro.setTitulo(titulo);
        livro.setAutor(autor);
        livro.setIsbn(isbn);
        livro.setCategoria(categoria);
        livro.setAnoPublicacao(form.getAnoPublicacao());
        livro.alterarTotalExemplares(form.getExemplaresTotal());

        // exemplares novos vão direto para quem está na fila de reservas
        reservaService.reconciliarFila(livro, hoje);
        return livro; // entidade gerenciada: o commit da transação grava as alterações
    }

    @Transactional
    public void excluir(Long id) {
        Livro livro = buscarPorId(id);
        if (emprestimoRepository.existsByLivroIdAndStatus(id, StatusEmprestimo.ATIVO)) {
            throw new RegraNegocioException("Este livro tem empréstimos ativos e não pode ser excluído.");
        }
        if (emprestimoRepository.existsByLivroId(id)) {
            throw new RegraNegocioException("Este livro possui histórico de empréstimos e não pode ser excluído.");
        }
        livroRepository.delete(livro);
    }

    private static String normalizarIsbn(String isbn) {
        return isbn.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    private static String textoOuNulo(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}
