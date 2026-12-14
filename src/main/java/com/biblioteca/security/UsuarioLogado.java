package com.biblioteca.security;

import com.biblioteca.model.Papel;
import com.biblioteca.model.Usuario;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** Usuário autenticado: além do login e das permissões, guarda id, nome, papel e o leitor ligado à conta. */
public class UsuarioLogado extends User {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final Papel papel;
    private final Long leitorId;

    public UsuarioLogado(Usuario usuario) {
        super(usuario.getEmail(), usuario.getSenhaHash(), usuario.isAtivo(), true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getPapel().name())));
        this.id = usuario.getId();
        this.nome = usuario.getNome();
        this.papel = usuario.getPapel();
        this.leitorId = usuario.getLeitorId();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Papel getPapel() {
        return papel;
    }

    public Long getLeitorId() {
        return leitorId;
    }

    public boolean isAdmin() {
        return papel == Papel.ADMIN;
    }
}
