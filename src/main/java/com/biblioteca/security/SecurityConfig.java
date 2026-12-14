package com.biblioteca.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Regras de acesso por papel:
 * <ul>
 *   <li>público: login, cadastro de leitor, arquivos estáticos e páginas de erro;</li>
 *   <li>ADMIN e USUARIO: consultar o catálogo (GET /livros);</li>
 *   <li>USUARIO: seus próprios empréstimos (/meus-emprestimos);</li>
 *   <li>ADMIN: todo o restante (livros, leitores e empréstimos).</li>
 * </ul>
 * A primeira regra que combina vence, por isso a ordem importa.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filtroDeSeguranca(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/login", "/cadastro", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/livros").hasAnyRole("ADMIN", "USUARIO")
                        .requestMatchers("/meus-emprestimos/**").hasRole("USUARIO")
                        .requestMatchers("/livros/**", "/leitores/**", "/emprestimos/**").hasRole("ADMIN")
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
