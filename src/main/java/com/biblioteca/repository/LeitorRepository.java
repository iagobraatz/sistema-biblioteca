package com.biblioteca.repository;

import com.biblioteca.model.Leitor;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeitorRepository extends JpaRepository<Leitor, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<Leitor> findAllByOrderByNomeAsc();

    /** Trava o leitor durante um empréstimo: duas requisições simultâneas não furam o limite de ativos. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Leitor l where l.id = :id")
    Optional<Leitor> buscarParaAtualizar(@Param("id") Long id);

    /** Busca por nome ou e-mail. O padrão vem de Busca.padraoLike (minúsculas, com % e escape '!'). */
    @Query("""
            select l from Leitor l
            where lower(l.nome) like :padrao escape '!'
               or lower(l.email) like :padrao escape '!'
            order by l.nome
            """)
    List<Leitor> buscar(@Param("padrao") String padrao);
}
