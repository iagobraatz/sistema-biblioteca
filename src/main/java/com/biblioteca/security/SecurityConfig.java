package com.biblioteca.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;

/**
 * Regras de acesso por papel:
 * <ul>
 *   <li>público: login, cadastro de leitor, arquivos estáticos e páginas de erro;</li>
 *   <li>ADMIN e USUARIO: consultar o catálogo (GET /livros);</li>
 *   <li>USUARIO: seus próprios empréstimos e reservas (/meus-emprestimos, /minhas-reservas);</li>
 *   <li>ADMIN: todo o restante (livros, leitores, empréstimos e reservas).</li>
 * </ul>
 * A primeira regra que combina vence, por isso a ordem importa.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filtroDeSeguranca(HttpSecurity http, ObjectProvider<BloqueioDeConta> bloqueio)
            throws Exception {
        // contas desativadas pelo admin são desconectadas na próxima requisição
        // (nos testes da camada web não há esse bean, e o filtro simplesmente não é adicionado)
        bloqueio.ifAvailable(b -> http.addFilterAfter(new ContaAtivaFilter(b), SecurityContextHolderFilter.class));

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/login", "/cadastro", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/livros").hasAnyRole("ADMIN", "USUARIO")
                        .requestMatchers("/meus-emprestimos/**", "/minhas-reservas/**").hasRole("USUARIO")
                        .requestMatchers("/livros/**", "/leitores/**", "/emprestimos/**", "/reservas/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
