package com.biblioteca.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.biblioteca.dto.LeitorForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.Papel;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.model.Usuario;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class LeitorServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 13);

    @Mock
    private LeitorRepository leitorRepository;
    @Mock
    private EmprestimoRepository emprestimoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private LeitorService service;

    @BeforeEach
    void preparar() {
        Clock relogio = Clock.fixed(HOJE.atTime(12, 0).atZone(ZONA).toInstant(), ZONA);
        service = new LeitorService(leitorRepository, emprestimoRepository, usuarioRepository, relogio);
    }

    private LeitorForm form(Long id, String email) {
        LeitorForm form = new LeitorForm();
        form.setId(id);
        form.setNome("Ana Souza");
        form.setEmail(email);
        return form;
    }

    private Leitor leitorExistente() {
        Leitor leitor = new Leitor("Ana Souza", "ana@example.com", null, HOJE.minusDays(30));
        ReflectionTestUtils.setField(leitor, "id", 10L);
        return leitor;
    }

    @Test
    void novoLeitorNaoPodeUsarEmailDeUmaContaDeAcessoExistente() {
        when(usuarioRepository.existsByEmail("admin@biblioteca.local")).thenReturn(true);

        assertThatThrownBy(() -> service.salvar(form(null, "Admin@Biblioteca.local")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("conta de acesso");
        verify(leitorRepository, never()).save(any(Leitor.class));
    }

    @Test
    void leitorSemContaNaoPodeTrocarParaEmailDeOutraConta() {
        when(leitorRepository.findById(10L)).thenReturn(Optional.of(leitorExistente()));
        when(usuarioRepository.existsByEmail("admin@biblioteca.local")).thenReturn(true);

        assertThatThrownBy(() -> service.salvar(form(10L, "admin@biblioteca.local")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("conta de acesso");
    }

    @Test
    void trocarOEmailDeUmLeitorComContaAtualizaOLogin() {
        Usuario conta = new Usuario("Ana Souza", "ana@example.com", "hash", Papel.USUARIO, 10L);
        when(leitorRepository.findById(10L)).thenReturn(Optional.of(leitorExistente()));
        when(usuarioRepository.findByLeitorId(10L)).thenReturn(Optional.of(conta));

        service.salvar(form(10L, "Ana.Nova@Example.com"));

        assertThat(conta.getEmail()).isEqualTo("ana.nova@example.com");
    }

    @Test
    void excluirLeitorRemoveTambemAContaDeAcesso() {
        Leitor leitor = leitorExistente();
        when(leitorRepository.findById(10L)).thenReturn(Optional.of(leitor));

        service.excluir(10L);

        verify(usuarioRepository).deleteByLeitorId(10L);
        verify(leitorRepository).delete(leitor);
    }

    @Test
    void naoExcluiLeitorComEmprestimoAtivo() {
        when(leitorRepository.findById(10L)).thenReturn(Optional.of(leitorExistente()));
        when(emprestimoRepository.existsByLeitorIdAndStatus(10L, StatusEmprestimo.ATIVO)).thenReturn(true);

        assertThatThrownBy(() -> service.excluir(10L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("empréstimos ativos");
        verify(leitorRepository, never()).delete(any(Leitor.class));
    }
}
