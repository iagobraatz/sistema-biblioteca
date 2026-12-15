package com.biblioteca.repository;

import com.biblioteca.model.Emprestimo;
import com.biblioteca.model.StatusEmprestimo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {

    // --- consultas (já trazem livro e leitor junto, para evitar N+1 e erros de carregamento tardio) ---

    @Override
    @EntityGraph(attributePaths = {"livro", "leitor"})
    Optional<Emprestimo> findById(Long id);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Emprestimo> findAllByOrderByDataEmprestimoDescIdDesc();

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Emprestimo> findByStatusOrderByDataPrevistaDevolucaoAscIdAsc(StatusEmprestimo status);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Emprestimo> findByStatusOrderByDataDevolucaoDescIdDesc(StatusEmprestimo status);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Emprestimo> findByStatusAndDataPrevistaDevolucaoBeforeOrderByDataPrevistaDevolucaoAscIdAsc(
            StatusEmprestimo status, LocalDate data);

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Emprestimo> findFirst5ByOrderByDataEmprestimoDescIdDesc();

    @EntityGraph(attributePaths = {"livro", "leitor"})
    List<Emprestimo> findByLeitorIdOrderByDataEmprestimoDescIdDesc(Long leitorId);

    /** Só o id do livro (consulta escalar): não carrega o empréstimo, então não "congela" um estado antigo dele. */
    @Query("select e.livro.id from Emprestimo e where e.id = :id")
    Optional<Long> buscarIdDoLivro(@Param("id") Long id);

    // --- contagens e verificações das regras de negócio ---

    long countByStatus(StatusEmprestimo status);

    long countByStatusAndDataPrevistaDevolucaoBefore(StatusEmprestimo status, LocalDate data);

    long countByLeitorIdAndStatus(Long leitorId, StatusEmprestimo status);

    boolean existsByLeitorIdAndLivroIdAndStatus(Long leitorId, Long livroId, StatusEmprestimo status);

    boolean existsByLeitorIdAndStatusAndDataPrevistaDevolucaoBefore(
            Long leitorId, StatusEmprestimo status, LocalDate data);

    boolean existsByLivroIdAndStatus(Long livroId, StatusEmprestimo status);

    boolean existsByLivroId(Long livroId);

    boolean existsByLeitorIdAndStatus(Long leitorId, StatusEmprestimo status);

    boolean existsByLeitorId(Long leitorId);
}
