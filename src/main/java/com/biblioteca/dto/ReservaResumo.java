package com.biblioteca.dto;

import com.biblioteca.model.Reserva;
import com.biblioteca.model.StatusReserva;
import java.time.LocalDate;

/** Visão de uma reserva pronta para a tela (com posição na fila e expiração já calculadas). */
public class ReservaResumo {

    private final Long id;
    private final Long livroId;
    private final String livroTitulo;
    private final String leitorNome;
    private final LocalDate dataReserva;
    private final LocalDate dataLimiteRetirada;
    private final StatusReserva status;
    private final long posicao;

    private ReservaResumo(Reserva r, LocalDate hoje, long posicao) {
        this.id = r.getId();
        this.livroId = r.getLivro().getId();
        this.livroTitulo = r.getLivro().getTitulo();
        this.leitorNome = r.getLeitor().getNome();
        this.dataReserva = r.getDataReserva();
        this.dataLimiteRetirada = r.getDataLimiteRetirada();
        // pronta para retirada, mas o prazo já passou: para o usuário ela já está expirada,
        // mesmo que a rotina de manutenção ainda não tenha gravado isso no banco
        boolean vencida = r.getStatus() == StatusReserva.DISPONIVEL
                && r.getDataLimiteRetirada() != null && r.getDataLimiteRetirada().isBefore(hoje);
        this.status = vencida ? StatusReserva.EXPIRADA : r.getStatus();
        this.posicao = posicao;
    }

    /** @param posicao posição na fila (1 = próxima); use 0 quando não se aplica */
    public static ReservaResumo de(Reserva reserva, LocalDate hoje, long posicao) {
        return new ReservaResumo(reserva, hoje, posicao);
    }

    public Long getId() {
        return id;
    }

    public Long getLivroId() {
        return livroId;
    }

    public String getLivroTitulo() {
        return livroTitulo;
    }

    public String getLeitorNome() {
        return leitorNome;
    }

    public LocalDate getDataReserva() {
        return dataReserva;
    }

    public LocalDate getDataLimiteRetirada() {
        return dataLimiteRetirada;
    }

    public StatusReserva getStatus() {
        return status;
    }

    public String getStatusDescricao() {
        return status.getDescricao();
    }

    public boolean isAberta() {
        return status.estaAberta();
    }

    public boolean isNaFila() {
        return status == StatusReserva.ATIVA;
    }

    public boolean isPronta() {
        return status == StatusReserva.DISPONIVEL;
    }

    public long getPosicao() {
        return posicao;
    }
}
