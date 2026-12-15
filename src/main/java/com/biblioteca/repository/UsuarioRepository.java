package com.biblioteca.repository;

import com.biblioteca.model.Papel;
import com.biblioteca.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByLeitorId(Long leitorId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByPapel(Papel papel);

    boolean existsByLeitorId(Long leitorId);

    long deleteByLeitorId(Long leitorId);

    /** Ids dos leitores que já têm conta de acesso (para mostrar na lista de leitores). */
    @Query("select u.leitorId from Usuario u where u.leitorId is not null")
    List<Long> listarLeitoresComAcesso();
}
