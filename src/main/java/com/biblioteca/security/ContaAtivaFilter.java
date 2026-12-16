package com.biblioteca.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Desconecta, na próxima requisição, quem teve o acesso desativado pelo administrador.
 * Sem isso, a sessão já aberta continuaria válida até expirar.
 * <p>
 * Não é um bean: é criado pela SecurityConfig e roda dentro da cadeia do Spring Security
 * (se fosse um bean, o Spring Boot o registraria também como filtro comum do servidor).
 */
public class ContaAtivaFilter extends OncePerRequestFilter {

    private final BloqueioDeConta bloqueio;

    public ContaAtivaFilter(BloqueioDeConta bloqueio) {
        this.bloqueio = bloqueio;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith(request.getContextPath() + "/css/"); // arquivos estáticos
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof UsuarioLogado usuario
                && bloqueio.estaBloqueada(usuario.getId())) {
            SecurityContextHolder.clearContext();
            HttpSession sessao = request.getSession(false);
            if (sessao != null) {
                sessao.invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/login?bloqueado");
            return;
        }
        chain.doFilter(request, response);
    }
}
