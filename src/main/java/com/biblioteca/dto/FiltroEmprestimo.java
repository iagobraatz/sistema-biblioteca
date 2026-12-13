package com.biblioteca.dto;

import java.util.Locale;

/** Filtros da tela de empréstimos. */
public enum FiltroEmprestimo {
    TODOS("Todos"),
    ATIVOS("Ativos"),
    ATRASADOS("Atrasados"),
    DEVOLVIDOS("Devolvidos");

    private final String descricao;

    FiltroEmprestimo(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Valor usado na URL (?filtro=atrasados). */
    public String getParametro() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Converte o texto da URL; qualquer valor desconhecido vira TODOS. */
    public static FiltroEmprestimo de(String valor) {
        if (valor == null || valor.isBlank()) {
            return TODOS;
        }
        try {
            return valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return TODOS;
        }
    }
}
