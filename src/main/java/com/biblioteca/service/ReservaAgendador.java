package com.biblioteca.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Rotina de manutenção das filas de reserva: de hora em hora, expira reservas prontas cujo prazo
 * passou e passa a vez para a próxima da fila (por exemplo, quando ninguém mexeu no livro nesse tempo).
 */
@Component
public class ReservaAgendador {

    private static final Logger log = LoggerFactory.getLogger(ReservaAgendador.class);

    private final ReservaService reservaService;

    public ReservaAgendador(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1H")
    public void manterFilas() {
        for (Long livroId : reservaService.livrosComReservasAbertas()) {
            try {
                reservaService.reconciliarLivro(livroId); // uma transação por livro
            } catch (RuntimeException ex) {
                log.warn("Não foi possível atualizar a fila de reservas do livro {}: {}", livroId, ex.getMessage());
            }
        }
    }
}
