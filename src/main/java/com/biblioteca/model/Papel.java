package com.biblioteca.model;

public enum Papel {
    /** Administrador / bibliotecário: gerencia livros, leitores e empréstimos. */
    ADMIN("Administrador"),
    /** Leitor: consulta o catálogo e acompanha os próprios empréstimos. */
    USUARIO("Leitor");

    private final String descricao;

    Papel(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
