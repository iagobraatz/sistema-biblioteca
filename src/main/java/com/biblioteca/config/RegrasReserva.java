package com.biblioteca.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Regras das reservas (application.properties, prefixo "biblioteca.reserva"). */
@ConfigurationProperties(prefix = "biblioteca.reserva")
@Validated
public class RegrasReserva {

    /** Quantos dias o leitor tem para retirar o livro depois que o exemplar fica reservado para ele. */
    @Min(value = 1, message = "a validade da reserva deve ser de pelo menos 1 dia")
    private int validadeDias = 3;

    /** Quantas reservas abertas (na fila ou prontas para retirada) um leitor pode ter. */
    @Min(value = 1, message = "o limite de reservas por leitor deve ser de pelo menos 1")
    private int maxPorLeitor = 3;

    public int getValidadeDias() {
        return validadeDias;
    }

    public void setValidadeDias(int validadeDias) {
        this.validadeDias = validadeDias;
    }

    public int getMaxPorLeitor() {
        return maxPorLeitor;
    }

    public void setMaxPorLeitor(int maxPorLeitor) {
        this.maxPorLeitor = maxPorLeitor;
    }
}
