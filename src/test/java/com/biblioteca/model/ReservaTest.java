package com.biblioteca.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.biblioteca.exception.RegraNegocioException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ReservaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 16);

    private Reserva reserva() {
        Livro livro = new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", null, null, 1);
        Leitor leitor = new Leitor("Ana Souza", "ana@example.com", null, HOJE.minusDays(30));
        return new Reserva(livro, leitor, HOJE);
    }

    @Test
    void novaReservaEntraNaFila() {
        Reserva reserva = reserva();

        assertThat(reserva.getStatus()).isEqualTo(StatusReserva.ATIVA);
        assertThat(reserva.estaAberta()).isTrue();
        assertThat(reserva.getDataLimiteRetirada()).isNull();
    }

    @Test
    void promoverSeparaOExemplarAteADataLimite() {
        Reserva reserva = reserva();

        reserva.promover(HOJE.plusDays(3));

        assertThat(reserva.getStatus()).isEqualTo(StatusReserva.DISPONIVEL);
        assertThat(reserva.getDataLimiteRetirada()).isEqualTo(HOJE.plusDays(3));
    }

    @Test
    void soSePromoveUmaReservaQueEstaNaFila() {
        Reserva reserva = reserva();
        reserva.promover(HOJE.plusDays(3));

        assertThatThrownBy(() -> reserva.promover(HOJE.plusDays(5)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void atenderExigeReservaProntaParaRetirada() {
        Reserva naFila = reserva();
        assertThatThrownBy(naFila::atender).isInstanceOf(RegraNegocioException.class);

        Reserva pronta = reserva();
        pronta.promover(HOJE.plusDays(3));
        pronta.atender();
        assertThat(pronta.getStatus()).isEqualTo(StatusReserva.ATENDIDA);
        assertThat(pronta.estaAberta()).isFalse();
    }

    @Test
    void cancelarFuncionaNaFilaEProntaMasNaoDuasVezes() {
        Reserva naFila = reserva();
        naFila.cancelar();
        assertThat(naFila.getStatus()).isEqualTo(StatusReserva.CANCELADA);

        Reserva pronta = reserva();
        pronta.promover(HOJE.plusDays(3));
        pronta.cancelar();
        assertThat(pronta.getStatus()).isEqualTo(StatusReserva.CANCELADA);

        assertThatThrownBy(naFila::cancelar)
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já foi encerrada");
    }

    @Test
    void expirarSoParaReservaPronta() {
        Reserva pronta = reserva();
        pronta.promover(HOJE.minusDays(1));
        pronta.expirar();
        assertThat(pronta.getStatus()).isEqualTo(StatusReserva.EXPIRADA);

        assertThatThrownBy(() -> reserva().expirar()).isInstanceOf(IllegalStateException.class);
    }
}
