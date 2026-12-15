package com.biblioteca.model;

import com.biblioteca.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "emprestimo")
public class Emprestimo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livro_id", nullable = false)
    private Livro livro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leitor_id", nullable = false)
    private Leitor leitor;

    @Column(name = "data_emprestimo", nullable = false)
    private LocalDate dataEmprestimo;

    @Column(name = "data_prevista_devolucao", nullable = false)
    private LocalDate dataPrevistaDevolucao;

    @Column(name = "data_devolucao")
    private LocalDate dataDevolucao;

    @Column(nullable = false)
    private int renovacoes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusEmprestimo status;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal multa = BigDecimal.ZERO;

    /** Controle de concorrência otimista: duas devoluções/renovações simultâneas não passam juntas. */
    @Version
    @Column(nullable = false)
    private Long versao;

    protected Emprestimo() {
        // exigido pelo JPA
    }

    public Emprestimo(Livro livro, Leitor leitor, LocalDate dataEmprestimo, LocalDate dataPrevistaDevolucao) {
        this.livro = livro;
        this.leitor = leitor;
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevistaDevolucao = dataPrevistaDevolucao;
        this.status = StatusEmprestimo.ATIVO;
    }

    public boolean estaAtivo() {
        return status == StatusEmprestimo.ATIVO;
    }

    /** Atrasado = ainda não devolvido e a data prevista já passou. */
    public boolean estaAtrasado(LocalDate hoje) {
        return estaAtivo() && hoje.isAfter(dataPrevistaDevolucao);
    }

    /** Dias de atraso até a devolução (ou até a data de referência, se ainda estiver ativo). */
    public long diasDeAtraso(LocalDate referencia) {
        LocalDate fim = dataDevolucao != null ? dataDevolucao : referencia;
        return Math.max(0, ChronoUnit.DAYS.between(dataPrevistaDevolucao, fim));
    }

    public BigDecimal calcularMulta(LocalDate referencia, BigDecimal multaPorDia) {
        return multaPorDia.multiply(BigDecimal.valueOf(diasDeAtraso(referencia)));
    }

    public void devolver(LocalDate hoje, BigDecimal multaPorDia) {
        if (!estaAtivo()) {
            throw new RegraNegocioException("Este empréstimo já foi devolvido.");
        }
        this.dataDevolucao = hoje;
        this.status = StatusEmprestimo.DEVOLVIDO;
        this.multa = calcularMulta(hoje, multaPorDia);
    }

    public void renovar(LocalDate hoje, int prazoDias, int maxRenovacoes) {
        if (!estaAtivo()) {
            throw new RegraNegocioException("Só é possível renovar empréstimos ativos.");
        }
        if (estaAtrasado(hoje)) {
            throw new RegraNegocioException("Empréstimo em atraso não pode ser renovado. Faça a devolução.");
        }
        if (renovacoes >= maxRenovacoes) {
            throw new RegraNegocioException("Limite de renovações atingido para este empréstimo.");
        }
        // soma o prazo à data prevista atual: a renovação sempre acrescenta dias, mesmo se feita cedo
        this.dataPrevistaDevolucao = dataPrevistaDevolucao.plusDays(prazoDias);
        this.renovacoes++;
    }

    public Long getId() {
        return id;
    }

    public Livro getLivro() {
        return livro;
    }

    public Leitor getLeitor() {
        return leitor;
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDate getDataPrevistaDevolucao() {
        return dataPrevistaDevolucao;
    }

    public LocalDate getDataDevolucao() {
        return dataDevolucao;
    }

    public int getRenovacoes() {
        return renovacoes;
    }

    public StatusEmprestimo getStatus() {
        return status;
    }

    public BigDecimal getMulta() {
        return multa;
    }
}
