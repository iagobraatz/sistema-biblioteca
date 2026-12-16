package com.biblioteca.repository;

import com.biblioteca.model.Papel;
import com.biblioteca.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByLeitorId(Long leitorId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByPapel(Papel papel);

    boolean existsByLeitorId(Long leitorId);

    long deleteByLeitorId(Long leitorId);

    /** Contas ligadas a um leitor (para mostrar a situação do acesso na lista de leitores). */
    List<Usuario> findByLeitorIdIsNotNull();

    /** Usado a cada requisição para desconectar quem foi desativado: só confere, não carrega a conta. */
    boolean existsByIdAndAtivoFalse(Long id);
}
