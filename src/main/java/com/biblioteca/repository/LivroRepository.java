package com.biblioteca.repository;

import com.biblioteca.model.Livro;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LivroRepository extends JpaRepository<Livro, Long> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    List<Livro> findAllByOrderByTituloAsc();

    List<Livro> findByExemplaresDisponiveisGreaterThanOrderByTituloAsc(int minimo);

    /** Busca por título, autor, ISBN ou categoria. O padrão vem de Busca.padraoLike (minúsculas, com % e escape '!'). */
    @Query("""
            select l from Livro l
            where lower(l.titulo) like :padrao escape '!'
               or lower(l.autor) like :padrao escape '!'
               or lower(l.isbn) like :padrao escape '!'
               or lower(coalesce(l.categoria, '')) like :padrao escape '!'
            order by l.titulo
            """)
    List<Livro> buscar(@Param("padrao") String padrao);

    @Query("select coalesce(sum(l.exemplaresDisponiveis), 0L) from Livro l")
    Long somarExemplaresDisponiveis();

    /** Carrega o livro travando a linha, para dois empréstimos simultâneos não pegarem o mesmo exemplar. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Livro l where l.id = :id")
    Optional<Livro> buscarParaAtualizar(@Param("id") Long id);
}
