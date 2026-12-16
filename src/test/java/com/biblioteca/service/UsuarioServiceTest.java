package com.biblioteca.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.biblioteca.dto.CadastroForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.Papel;
import com.biblioteca.model.Usuario;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 13);

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private LeitorRepository leitorRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private UsuarioService service;

    @BeforeEach
    void preparar() {
        Clock relogioFixo = Clock.fixed(HOJE.atTime(12, 0).atZone(ZONA).toInstant(), ZONA);
        service = new UsuarioService(usuarioRepository, leitorRepository, encoder, relogioFixo);
    }

    private CadastroForm cadastro(String email, String senha) {
        CadastroForm form = new CadastroForm();
        form.setNome("Ana Souza");
        form.setEmail(email);
        form.setSenha(senha);
        form.setConfirmarSenha(senha);
        return form;
    }

    private Leitor leitorComId(Long id) {
        Leitor leitor = new Leitor("Ana Souza", "ana@example.com", null, HOJE.minusDays(30));
        ReflectionTestUtils.setField(leitor, "id", id);
        return leitor;
    }

    @Test
    void cadastroCriaLeitorEContaComSenhaCriptografada() {
        when(leitorRepository.save(any(Leitor.class))).thenAnswer(inv -> inv.getArgument(0));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario usuario = service.cadastrarLeitor(cadastro("  Ana@Example.com ", "senha-segura-1"));

        assertThat(usuario.getEmail()).isEqualTo("ana@example.com");
        assertThat(usuario.getPapel()).isEqualTo(Papel.USUARIO);
        assertThat(usuario.getSenhaHash()).isNotEqualTo("senha-segura-1");
        assertThat(encoder.matches("senha-segura-1", usuario.getSenhaHash())).isTrue();
    }

    @Test
    void cadastroRecusaEmailJaCadastradoComoLeitor() {
        when(leitorRepository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrarLeitor(cadastro("ana@example.com", "senha-segura-1")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Já existe um cadastro");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void cadastroRecusaSenhaCurta() {
        assertThatThrownBy(() -> service.cadastrarLeitor(cadastro("ana@example.com", "curta")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("pelo menos 8");
    }

    @Test
    void adminLiberaAcessoParaLeitorSemConta() {
        when(leitorRepository.findById(10L)).thenReturn(Optional.of(leitorComId(10L)));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        boolean criado = service.definirAcesso(10L, "senha-segura-1");

        assertThat(criado).isTrue();
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getLeitorId()).isEqualTo(10L);
        assertThat(captor.getValue().getPapel()).isEqualTo(Papel.USUARIO);
    }

    @Test
    void adminRedefineSenhaQuandoLeitorJaTemConta() {
        Usuario existente = new Usuario("Ana Souza", "ana@example.com",
                encoder.encode("senha-antiga-1"), Papel.USUARIO, 10L);
        when(leitorRepository.findById(10L)).thenReturn(Optional.of(leitorComId(10L)));
        when(usuarioRepository.findByLeitorId(10L)).thenReturn(Optional.of(existente));

        boolean criado = service.definirAcesso(10L, "senha-nova-123");

        assertThat(criado).isFalse();
        assertThat(encoder.matches("senha-nova-123", existente.getSenhaHash())).isTrue();
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void alterarSenhaExigeSenhaAtualCorreta() {
        Usuario usuario = new Usuario("Ana Souza", "ana@example.com",
                encoder.encode("senha-antiga-1"), Papel.USUARIO, 10L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.alterarSenha(1L, "senha-errada-1", "senha-nova-123"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("senha atual");
        assertThat(encoder.matches("senha-antiga-1", usuario.getSenhaHash())).isTrue();
    }

    @Test
    void alterarSenhaGravaNovoHash() {
        Usuario usuario = new Usuario("Ana Souza", "ana@example.com",
                encoder.encode("senha-antiga-1"), Papel.USUARIO, 10L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));

        service.alterarSenha(1L, "senha-antiga-1", "senha-nova-123");

        assertThat(encoder.matches("senha-nova-123", usuario.getSenhaHash())).isTrue();
    }

    @Test
    void criaAdminSemLeitorAssociado() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario admin = service.criarAdmin("Administrador", "Admin@Biblioteca.local", "senha-admin-1");

        assertThat(admin.getPapel()).isEqualTo(Papel.ADMIN);
        assertThat(admin.getEmail()).isEqualTo("admin@biblioteca.local");
        assertThat(admin.getLeitorId()).isNull();
    }

    @Test
    void desativarEReativarOAcessoDeUmLeitor() {
        Usuario conta = new Usuario("Ana Souza", "ana@example.com", "hash", Papel.USUARIO, 10L);
        when(usuarioRepository.findByLeitorId(10L)).thenReturn(Optional.of(conta));

        service.alterarSituacaoDoAcesso(10L, false);
        assertThat(conta.isAtivo()).isFalse();

        service.alterarSituacaoDoAcesso(10L, true);
        assertThat(conta.isAtivo()).isTrue();
    }

    @Test
    void naoAlteraSituacaoDeLeitorSemAcesso() {
        assertThatThrownBy(() -> service.alterarSituacaoDoAcesso(10L, false))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("ainda não tem acesso");
    }

    @Test
    void situacaoDosAcessosMostraAtivosEDesativados() {
        Usuario ativa = new Usuario("Ana", "ana@example.com", "hash", Papel.USUARIO, 10L);
        Usuario desativada = new Usuario("Bruno", "bruno@example.com", "hash", Papel.USUARIO, 11L);
        desativada.setAtivo(false);
        when(usuarioRepository.findByLeitorIdIsNotNull()).thenReturn(java.util.List.of(ativa, desativada));

        assertThat(service.situacaoDosAcessos()).containsEntry(10L, true).containsEntry(11L, false);
    }
}
