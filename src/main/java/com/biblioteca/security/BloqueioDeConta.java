package com.biblioteca.security;

/** Diz se a conta de um usuário foi desativada (consultado a cada requisição de quem está logado). */
public interface BloqueioDeConta {

    boolean estaBloqueada(Long usuarioId);
}
