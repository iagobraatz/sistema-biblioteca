package com.biblioteca.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.model.Emprestimo;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.Livro;
import com.biblioteca.model.Papel;
import com.biblioteca.model.Usuario;
import com.biblioteca.security.SecurityConfig;
import com.biblioteca.security.UsuarioLogado;
import com.biblioteca.service.DashboardService;
import com.biblioteca.service.EmprestimoService;
import com.biblioteca.service.LeitorService;
import com.biblioteca.service.LivroService;
import com.biblioteca.service.ReservaService;
import com.biblioteca.service.UsuarioService;
import com.biblioteca.util.Formatador;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Regras de acesso por papel, sem banco de dados: só a camada web e a segurança são carregadas,
 * e os serviços são substituídos por mocks.
 */
@WebMvcTest
@Import({SecurityConfig.class, Formatador.class})
class SegurancaWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LivroService livroService;
    @MockitoBean
    private LeitorService leitorService;
    @MockitoBean
    private UsuarioService usuarioService;
    @MockitoBean
    private EmprestimoService emprestimoService;
    @MockitoBean
    private DashboardService dashboardService;
    @MockitoBean
    private ReservaService reservaService;

    private static UsuarioLogado admin() {
        return new UsuarioLogado(new Usuario("Administrador", "admin@biblioteca.local", "hash", Papel.ADMIN, null));
    }

    /** Leitor ligado ao leitor de id 10. */
    private static UsuarioLogado leitor() {
        return new UsuarioLogado(new Usuario("Ana Souza", "ana@example.com", "hash", Papel.USUARIO, 10L));
    }

    // ---------- visitante ----------

    @Test
    void visitanteEhRedirecionadoParaOLoginAoAcessarOCatalogo() throws Exception {
        mockMvc.perform(get("/livros"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void visitanteEhRedirecionadoParaOLoginAoAcessarAAreaDoAdmin() throws Exception {
        mockMvc.perform(get("/leitores"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void loginECadastroSaoPublicos() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/cadastro")).andExpect(status().isOk());
    }

    @Test
    void usuarioJaLogadoNaoVeATelaDeLogin() throws Exception {
        mockMvc.perform(get("/login").with(user(leitor())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    // ---------- leitor ----------

    @Test
    void leitorConsultaOCatalogo() throws Exception {
        mockMvc.perform(get("/livros").with(user(leitor())))
                .andExpect(status().isOk());
    }

    @Test
    void leitorVeAreaProprioDeEmprestimos() throws Exception {
        mockMvc.perform(get("/meus-emprestimos").with(user(leitor())))
                .andExpect(status().isOk());
    }

    @Test
    void leitorRecebe403NasAreasDoAdministrador() throws Exception {
        for (String url : List.of("/leitores", "/leitores/novo", "/leitores/1/acesso",
                "/livros/novo", "/livros/1/editar", "/emprestimos", "/emprestimos/novo", "/reservas")) {
            mockMvc.perform(get(url).with(user(leitor())))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void leitorNaoGravaNemExcluiNada() throws Exception {
        for (String url : List.of("/livros", "/livros/1/excluir", "/leitores", "/leitores/1/excluir",
                "/leitores/1/acesso", "/leitores/1/acesso/desativar", "/leitores/1/acesso/ativar",
                "/reservas", "/reservas/1/cancelar",
                "/emprestimos", "/emprestimos/5/devolver", "/emprestimos/5/renovar")) {
            mockMvc.perform(post(url).with(user(leitor())).with(csrf()))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void leitorVeAsPropriasReservas() throws Exception {
        mockMvc.perform(get("/minhas-reservas").with(user(leitor())))
                .andExpect(status().isOk());
    }

    @Test
    void leitorReservaUsandoOIdDaSessaoMesmoSeTentarForjarOutro() throws Exception {
        mockMvc.perform(post("/minhas-reservas")
                        .param("livroId", "3")
                        .param("leitorId", "99") // tentativa de reservar em nome de outro leitor: ignorada
                        .with(user(leitor())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/minhas-reservas"));

        verify(reservaService).reservar(3L, 10L);
    }

    @Test
    void leitorCancelaReservaUsandoOIdDaSessao() throws Exception {
        mockMvc.perform(post("/minhas-reservas/8/cancelar").with(user(leitor())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/minhas-reservas"));

        verify(reservaService).cancelarDoLeitor(8L, 10L);
    }

    @Test
    void leitorNaoCancelaReservaDeOutraPessoa() throws Exception {
        when(reservaService.cancelarDoLeitor(9L, 10L))
                .thenThrow(new RecursoNaoEncontradoException("Reserva não encontrada (id 9)."));

        mockMvc.perform(post("/minhas-reservas/9/cancelar").with(user(leitor())).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erro"));
    }

    @Test
    void leitorRenovaUsandoOIdDaSessaoMesmoSeTentarForjarOutro() throws Exception {
        Emprestimo renovado = new Emprestimo(
                new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", null, null, 1),
                new Leitor("Ana Souza", "ana@example.com", null, LocalDate.of(2026, 12, 1)),
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 29));
        when(emprestimoService.renovarDoLeitor(5L, 10L)).thenReturn(renovado);

        mockMvc.perform(post("/meus-emprestimos/5/renovar")
                        .param("leitorId", "99") // tentativa de se passar por outro leitor: deve ser ignorada
                        .with(user(leitor())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/meus-emprestimos"));

        verify(emprestimoService).renovarDoLeitor(5L, 10L);
    }

    @Test
    void leitorNaoRenovaEmprestimoDeOutraPessoa() throws Exception {
        when(emprestimoService.renovarDoLeitor(7L, 10L))
                .thenThrow(new RecursoNaoEncontradoException("Empréstimo não encontrado (id 7)."));

        mockMvc.perform(post("/meus-emprestimos/7/renovar").with(user(leitor())).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("erro"));
    }

    // ---------- administrador ----------

    @Test
    void administradorAcessaAsListasDeGestao() throws Exception {
        mockMvc.perform(get("/livros").with(user(admin()))).andExpect(status().isOk());
        mockMvc.perform(get("/leitores").with(user(admin()))).andExpect(status().isOk());
    }

    @Test
    void administradorVeECancelaReservas() throws Exception {
        when(emprestimoService.pesquisar(any(), any(), anyInt())).thenReturn(Page.empty());

        mockMvc.perform(get("/reservas").with(user(admin()))).andExpect(status().isOk());
        mockMvc.perform(get("/emprestimos").with(user(admin()))).andExpect(status().isOk());

        mockMvc.perform(post("/reservas/4/cancelar").with(user(admin())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reservas"));
        verify(reservaService).cancelarComoAdmin(4L);
    }

    @Test
    void administradorNaoUsaAsReservasDoLeitor() throws Exception {
        mockMvc.perform(get("/minhas-reservas").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorDesativaEReativaOAcessoDeUmLeitor() throws Exception {
        mockMvc.perform(post("/leitores/1/acesso/desativar").with(user(admin())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leitores"));
        verify(usuarioService).alterarSituacaoDoAcesso(1L, false);

        mockMvc.perform(post("/leitores/1/acesso/ativar").with(user(admin())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/leitores"));
        verify(usuarioService).alterarSituacaoDoAcesso(1L, true);
    }

    @Test
    void aoDevolverOAdminVoltaParaAMesmaListaComBuscaEPagina() throws Exception {
        Emprestimo devolvido = new Emprestimo(
                new Livro("Dom Casmurro", "Machado de Assis", "9780000000001", null, null, 1),
                new Leitor("Ana Souza", "ana@example.com", null, LocalDate.of(2026, 12, 1)),
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));
        when(emprestimoService.devolver(5L)).thenReturn(devolvido);

        mockMvc.perform(post("/emprestimos/5/devolver")
                        .param("filtro", "ativos").param("busca", "dom").param("pagina", "2")
                        .with(user(admin())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/emprestimos?filtro=ativos&busca=dom&pagina=2"));
    }

    @Test
    void administradorNaoUsaAAreaDoLeitor() throws Exception {
        mockMvc.perform(get("/meus-emprestimos").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    // ---------- CSRF e logout ----------

    @Test
    void postSemTokenCsrfEhRecusadoMesmoParaOAdmin() throws Exception {
        mockMvc.perform(post("/livros").with(user(admin())))
                .andExpect(status().isForbidden());
    }

    @Test
    void sairDaContaRedirecionaParaOLogin() throws Exception {
        mockMvc.perform(post("/logout").with(user(leitor())).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }
}
