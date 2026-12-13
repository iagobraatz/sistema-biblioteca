package com.biblioteca.repository;

import com.biblioteca.model.Leitor;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeitorRepository extends JpaRepository<Leitor, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<Leitor> findAllByOrderByNomeAsc();

    /** Busca por nome ou e-mail. O padrão já vem em minúsculas e com %. */
    @Query("""
            select l from Leitor l
            where lower(l.nome) like :padrao
               or lower(l.email) like :padrao
            order by l.nome
            """)
    List<Leitor> buscar(@Param("padrao") String padrao);
}
