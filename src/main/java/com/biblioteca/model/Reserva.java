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
import java.time.LocalDate;

/**
 * Reserva de um livro que não tem exemplar livre. A fila de cada livro é a ordem do id das
 * reservas ATIVAS; quando um exemplar fica livre, a primeira da fila vira DISPONIVEL e ganha
 * uma data limite para retirada.
 */
@Entity
@Table(name = "reserva")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livro_id", nullable = false)
    private Livro livro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leitor_id", nullable = false)
    private Leitor leitor;

    @Column(name = "data_reserva", nullable = false)
    private LocalDate dataReserva;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusReserva status;

    @Column(name = "data_limite_retirada")
    private LocalDate dataLimiteRetirada;

    @Version
    @Column(nullable = false)
    private Long versao;

    protected Reserva() {
        // exigido pelo JPA
    }

    public Reserva(Livro livro, Leitor leitor, LocalDate dataReserva) {
        this.livro = livro;
        this.leitor = leitor;
        this.dataReserva = dataReserva;
        this.status = StatusReserva.ATIVA;
    }

    public boolean estaAberta() {
        return status.estaAberta();
    }

    /** A reserva chegou ao início da fila e há exemplar livre: separa o livro até a data limite. */
    public void promover(LocalDate dataLimite) {
        if (status != StatusReserva.ATIVA) {
            throw new IllegalStateException("Só uma reserva na fila pode ser promovida.");
        }
        this.status = StatusReserva.DISPONIVEL;
        this.dataLimiteRetirada = dataLimite;
    }

    /** O leitor retirou o livro. */
    public void atender() {
        if (status != StatusReserva.DISPONIVEL) {
            throw new RegraNegocioException("Só uma reserva pronta para retirada pode ser atendida.");
        }
        this.status = StatusReserva.ATENDIDA;
    }

    public void cancelar() {
        if (!estaAberta()) {
            throw new RegraNegocioException("Esta reserva já foi encerrada.");
        }
        this.status = StatusReserva.CANCELADA;
    }

    public void expirar() {
        if (status != StatusReserva.DISPONIVEL) {
            throw new IllegalStateException("Só uma reserva pronta para retirada pode expirar.");
        }
        this.status = StatusReserva.EXPIRADA;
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

    public LocalDate getDataReserva() {
        return dataReserva;
    }

    public StatusReserva getStatus() {
        return status;
    }

    public LocalDate getDataLimiteRetirada() {
        return dataLimiteRetirada;
    }
}
