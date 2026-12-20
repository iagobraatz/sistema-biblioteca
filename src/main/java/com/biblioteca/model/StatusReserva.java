package com.biblioteca.model;

public enum StatusReserva {
    /** Na fila, esperando um exemplar ficar livre. */
    ATIVA("Na fila"),
    /** Um exemplar está separado para o leitor, que tem até a data limite para retirá-lo. */
    DISPONIVEL("Pronta para retirada"),
    /** O leitor retirou o livro (a reserva virou empréstimo). */
    ATENDIDA("Atendida"),
    CANCELADA("Cancelada"),
    /** O leitor não retirou o livro dentro do prazo. */
    EXPIRADA("Expirada");

    private final String descricao;

    StatusReserva(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Reserva ainda em andamento (na fila ou pronta para retirada). */
    public boolean estaAberta() {
        return this == ATIVA || this == DISPONIVEL;
    }
}
