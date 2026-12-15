package com.biblioteca.model;

import com.biblioteca.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "livro")
public class Livro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, length = 150)
    private String autor;

    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

    @Column(length = 80)
    private String categoria;

    @Column(name = "ano_publicacao")
    private Integer anoPublicacao;

    @Column(name = "exemplares_total", nullable = false)
    private int exemplaresTotal;

    @Column(name = "exemplares_disponiveis", nullable = false)
    private int exemplaresDisponiveis;

    /** Controle de concorrência otimista: edição do cadastro vs. empréstimos simultâneos. */
    @Version
    @Column(nullable = false)
    private Long versao;

    protected Livro() {
        // exigido pelo JPA
    }

    public Livro(String titulo, String autor, String isbn, String categoria,
                 Integer anoPublicacao, int exemplaresTotal) {
        this.titulo = titulo;
        this.autor = autor;
        this.isbn = isbn;
        this.categoria = categoria;
        this.anoPublicacao = anoPublicacao;
        this.exemplaresTotal = exemplaresTotal;
        this.exemplaresDisponiveis = exemplaresTotal;
    }

    public boolean temExemplarDisponivel() {
        return exemplaresDisponiveis > 0;
    }

    public int getExemplaresEmprestados() {
        return exemplaresTotal - exemplaresDisponiveis;
    }

    /** Tira um exemplar da estante (empréstimo). */
    public void emprestarExemplar() {
        if (!temExemplarDisponivel()) {
            throw new RegraNegocioException("Não há exemplares disponíveis de \"" + titulo + "\".");
        }
        exemplaresDisponiveis--;
    }

    /** Devolve um exemplar à estante. */
    public void devolverExemplar() {
        if (exemplaresDisponiveis >= exemplaresTotal) {
            throw new RegraNegocioException("Todos os exemplares de \"" + titulo + "\" já estão na estante.");
        }
        exemplaresDisponiveis++;
    }

    /** Altera o total de exemplares preservando os que estão emprestados. */
    public void alterarTotalExemplares(int novoTotal) {
        int emprestados = getExemplaresEmprestados();
        if (novoTotal < emprestados) {
            throw new RegraNegocioException("O total de exemplares não pode ser menor que a quantidade "
                    + "emprestada no momento (" + emprestados + ").");
        }
        this.exemplaresTotal = novoTotal;
        this.exemplaresDisponiveis = novoTotal - emprestados;
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = autor;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public Integer getAnoPublicacao() {
        return anoPublicacao;
    }

    public void setAnoPublicacao(Integer anoPublicacao) {
        this.anoPublicacao = anoPublicacao;
    }

    public int getExemplaresTotal() {
        return exemplaresTotal;
    }

    public int getExemplaresDisponiveis() {
        return exemplaresDisponiveis;
    }
}
