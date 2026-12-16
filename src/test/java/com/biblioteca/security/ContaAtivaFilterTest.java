package com.biblioteca.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.biblioteca.model.Papel;
import com.biblioteca.model.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class ContaAtivaFilterTest {

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    private static UsuarioLogado leitorLogado() {
        Usuario usuario = new Usuario("Ana Souza", "ana@example.com", "hash", Papel.USUARIO, 10L);
        ReflectionTestUtils.setField(usuario, "id", 7L);
        return new UsuarioLogado(usuario);
    }

    private static void autenticar(UsuarioLogado usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
    }

    @Test
    void contaDesativadaEDesconectadaERedirecionadaParaOLogin() throws Exception {
        autenticar(leitorLogado());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/meus-emprestimos");
        MockHttpSession sessao = new MockHttpSession();
        request.setSession(sessao);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain cadeia = new MockFilterChain();

        new ContaAtivaFilter(id -> true).doFilter(request, response, cadeia);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?bloqueado");
        assertThat(sessao.isInvalid()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(cadeia.getRequest()).as("a requisição não deve seguir adiante").isNull();
    }

    @Test
    void contaAtivaSegueNormalmente() throws Exception {
        autenticar(leitorLogado());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/meus-emprestimos");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain cadeia = new MockFilterChain();

        new ContaAtivaFilter(id -> id == null).doFilter(request, response, cadeia);

        assertThat(response.getRedirectedUrl()).isNull();
        assertThat(cadeia.getRequest()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }

    @Test
    void visitanteNaoPassaPelaChecagem() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain cadeia = new MockFilterChain();

        new ContaAtivaFilter(id -> true).doFilter(request, response, cadeia);

        assertThat(cadeia.getRequest()).isNotNull();
    }

    @Test
    void arquivosEstaticosNaoConsultamOBanco() throws Exception {
        autenticar(leitorLogado());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/css/app.css");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain cadeia = new MockFilterChain();

        // se consultasse o banco, "bloqueio sempre true" desconectaria a requisição
        new ContaAtivaFilter(id -> true).doFilter(request, response, cadeia);

        assertThat(cadeia.getRequest()).isNotNull();
        assertThat(response.getRedirectedUrl()).isNull();
    }
}
