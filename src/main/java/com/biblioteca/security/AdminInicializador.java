package com.biblioteca.security;

import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Cria o administrador inicial na primeira execução, a partir das propriedades
 * biblioteca.admin.* (a senha vem do local.properties, nunca do código-fonte).
 */
@Component
public class AdminInicializador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicializador.class);

    private final UsuarioService usuarioService;
    private final String nome;
    private final String email;
    private final String senha;

    public AdminInicializador(UsuarioService usuarioService,
                              @Value("${biblioteca.admin.nome:Administrador}") String nome,
                              @Value("${biblioteca.admin.email:admin@biblioteca.local}") String email,
                              @Value("${biblioteca.admin.senha:}") String senha) {
        this.usuarioService = usuarioService;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioService.existeAdmin()) {
            return;
        }
        if (senha == null || senha.isBlank()) {
            log.warn("Nenhum administrador cadastrado. Defina 'biblioteca.admin.senha' no local.properties "
                    + "e reinicie a aplicação para criar o administrador inicial ({}).", email);
            return;
        }
        try {
            usuarioService.criarAdmin(nome, email, senha);
            log.info("Administrador inicial criado. Login: {}", email);
        } catch (RegraNegocioException ex) {
            log.error("Não foi possível criar o administrador inicial: {}", ex.getMessage());
        }
    }
}
