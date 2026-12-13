package com.biblioteca.dto;

/** Números exibidos nos cartões da página inicial. */
public class DashboardResumo {

    private final long totalTitulos;
    private final long exemplaresDisponiveis;
    private final long totalLeitores;
    private final long emprestimosAtivos;
    private final long emprestimosAtrasados;

    public DashboardResumo(long totalTitulos, long exemplaresDisponiveis, long totalLeitores,
                           long emprestimosAtivos, long emprestimosAtrasados) {
        this.totalTitulos = totalTitulos;
        this.exemplaresDisponiveis = exemplaresDisponiveis;
        this.totalLeitores = totalLeitores;
        this.emprestimosAtivos = emprestimosAtivos;
        this.emprestimosAtrasados = emprestimosAtrasados;
    }

    public long getTotalTitulos() {
        return totalTitulos;
    }

    public long getExemplaresDisponiveis() {
        return exemplaresDisponiveis;
    }

    public long getTotalLeitores() {
        return totalLeitores;
    }

    public long getEmprestimosAtivos() {
        return emprestimosAtivos;
    }

    public long getEmprestimosAtrasados() {
        return emprestimosAtrasados;
    }
}
