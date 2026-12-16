package com.biblioteca.security;

import com.biblioteca.repository.UsuarioRepository;
import org.springframework.stereotype.Component;

@Component
public class BloqueioDeContaJpa implements BloqueioDeConta {

    private final UsuarioRepository usuarioRepository;

    public BloqueioDeContaJpa(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean estaBloqueada(Long usuarioId) {
        return usuarioId != null && usuarioRepository.existsByIdAndAtivoFalse(usuarioId);
    }
}
