package com.biblioteca.repository;

import com.biblioteca.model.Reserva;
import com.biblioteca.model.StatusReserva;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    // --- consultas para as telas (já trazem livro e leitor junto) ---

    @Override
    @EntityGraph(attributePaths = {"livro", "leitor"})
    Optional<Reserva> findById(Long id);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Reserva> findByLeitorIdOrderByIdDesc(Long leitorId);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Reserva> findByStatusInOrderByIdDesc(Collection<StatusReserva> status);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Reserva> findFirst200ByOrderByIdDesc();

    // --- fila de um livro ---

    /** Reservas de um livro em determinada situação, da mais antiga para a mais nova (ordem da fila). */
    List<Reserva> findByLivroIdAndStatusOrderByIdAsc(Long livroId, StatusReserva status);

    long countByLivroIdAndStatus(Long livroId, StatusReserva status);

    /** Quantas reservas da mesma situação estão à frente (para calcular a posição na fila). */
    long countByLivroIdAndStatusAndIdLessThan(Long livroId, StatusReserva status, Long id);

    Optional<Reserva> findFirstByLivroIdAndLeitorIdAndStatus(Long livroId, Long leitorId, StatusReserva status);

    // --- regras de negócio ---

    long countByLeitorIdAndStatus(Long leitorId, StatusReserva status);

    long countByLeitorIdAndStatusIn(Long leitorId, Collection<StatusReserva> status);

    boolean existsByLeitorIdAndLivroIdAndStatusIn(Long leitorId, Long livroId, Collection<StatusReserva> status);

    /** Só o id do livro (consulta escalar): não carrega a reserva, então não "congela" um estado antigo dela. */
    @Query("select r.livro.id from Reserva r where r.id = :id")
    Optional<Long> buscarIdDoLivro(@Param("id") Long id);

    /** Livros que têm reservas em alguma das situações (usado pela rotina de manutenção das filas). */
    @Query("select distinct r.livro.id from Reserva r where r.status in :status")
    List<Long> livrosComReservasEm(@Param("status") Collection<StatusReserva> status);

    /** Pares (id do livro, quantidade) de reservas na situação informada com prazo ainda válido em {@code hoje}. */
    @Query("""
            select r.livro.id, count(r) from Reserva r
            where r.status = :status and r.dataLimiteRetirada >= :hoje
            group by r.livro.id
            """)
    List<Object[]> contarPorLivroNoPrazo(@Param("status") StatusReserva status, @Param("hoje") LocalDate hoje);

    /** Reservas do leitor na situação informada cujo prazo de retirada ainda não passou. */
    long countByLeitorIdAndStatusAndDataLimiteRetiradaGreaterThanEqual(
            Long leitorId, StatusReserva status, LocalDate hoje);
}
