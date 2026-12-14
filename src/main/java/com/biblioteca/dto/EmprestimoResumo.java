package com.biblioteca.dto;

import com.biblioteca.model.Emprestimo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Visão de um empréstimo pronta para a tela (já com atraso, multa e se pode renovar calculados). */
public class EmprestimoResumo {

    private final Long id;
    private final String livroTitulo;
    private final String leitorNome;
    private final LocalDate dataEmprestimo;
    private final LocalDate dataPrevistaDevolucao;
    private final LocalDate dataDevolucao;
    private final boolean ativo;
    private final boolean atrasado;
    private final long diasAtraso;
    private final long diasRestantes;
    private final BigDecimal multa;
    private final int renovacoes;
    private final boolean podeRenovar;

    private EmprestimoResumo(Emprestimo e, LocalDate hoje, BigDecimal multaPorDia, int maxRenovacoes) {
        this.id = e.getId();
        this.livroTitulo = e.getLivro().getTitulo();
        this.leitorNome = e.getLeitor().getNome();
        this.dataEmprestimo = e.getDataEmprestimo();
        this.dataPrevistaDevolucao = e.getDataPrevistaDevolucao();
        this.dataDevolucao = e.getDataDevolucao();
        this.ativo = e.estaAtivo();
        this.atrasado = e.estaAtrasado(hoje);
        this.diasAtraso = e.diasDeAtraso(hoje);
        this.diasRestantes = ChronoUnit.DAYS.between(hoje, e.getDataPrevistaDevolucao());
        // devolvido: multa gravada na devolução; ativo: multa estimada até hoje
        this.multa = e.estaAtivo() ? e.calcularMulta(hoje, multaPorDia) : e.getMulta();
        this.renovacoes = e.getRenovacoes();
        this.podeRenovar = e.estaAtivo() && !this.atrasado && e.getRenovacoes() < maxRenovacoes;
    }

    public static EmprestimoResumo de(Emprestimo e, LocalDate hoje, BigDecimal multaPorDia, int maxRenovacoes) {
        return new EmprestimoResumo(e, hoje, multaPorDia, maxRenovacoes);
    }

    public Long getId() {
        return id;
    }

    public String getLivroTitulo() {
        return livroTitulo;
    }

    public String getLeitorNome() {
        return leitorNome;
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

    public boolean isAtivo() {
        return ativo;
    }

    public boolean isAtrasado() {
        return atrasado;
    }

    public long getDiasAtraso() {
        return diasAtraso;
    }

    /** Dias até o vencimento (0 = vence hoje; negativo = já venceu). */
    public long getDiasRestantes() {
        return diasRestantes;
    }

    public BigDecimal getMulta() {
        return multa;
    }

    public int getRenovacoes() {
        return renovacoes;
    }

    public boolean isPodeRenovar() {
        return podeRenovar;
    }
}
