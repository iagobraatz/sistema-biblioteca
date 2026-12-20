package com.biblioteca.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Regras dos empréstimos (application.properties, prefixo "biblioteca.emprestimo").
 * Valores inválidos (por exemplo, prazo 0) impedem a aplicação de subir, com uma mensagem clara.
 */
@ConfigurationProperties(prefix = "biblioteca.emprestimo")
@Validated
public class RegrasEmprestimo {

    /** Prazo de cada empréstimo e de cada renovação, em dias. */
    @Min(value = 1, message = "o prazo do empréstimo deve ser de pelo menos 1 dia")
    private int prazoDias = 14;

    /** Quantos empréstimos ativos um leitor pode ter ao mesmo tempo. */
    @Min(value = 1, message = "o limite de empréstimos ativos por leitor deve ser de pelo menos 1")
    private int maxAtivosPorLeitor = 3;

    /** Quantas vezes cada empréstimo pode ser renovado (0 desliga a renovação). */
    @Min(value = 0, message = "o número de renovações não pode ser negativo")
    private int maxRenovacoes = 1;

    /** Multa cobrada por dia de atraso, na devolução. */
    @NotNull(message = "informe a multa por dia de atraso")
    @DecimalMin(value = "0.00", message = "a multa por dia não pode ser negativa")
    private BigDecimal multaPorDia = new BigDecimal("1.00");

    public int getPrazoDias() {
        return prazoDias;
    }

    public void setPrazoDias(int prazoDias) {
        this.prazoDias = prazoDias;
    }

    public int getMaxAtivosPorLeitor() {
        return maxAtivosPorLeitor;
    }

    public void setMaxAtivosPorLeitor(int maxAtivosPorLeitor) {
        this.maxAtivosPorLeitor = maxAtivosPorLeitor;
    }

    public int getMaxRenovacoes() {
        return maxRenovacoes;
    }

    public void setMaxRenovacoes(int maxRenovacoes) {
        this.maxRenovacoes = maxRenovacoes;
    }

    public BigDecimal getMultaPorDia() {
        return multaPorDia;
    }

    public void setMultaPorDia(BigDecimal multaPorDia) {
        this.multaPorDia = multaPorDia;
    }
}
