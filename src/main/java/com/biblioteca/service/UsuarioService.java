package com.biblioteca.service;

import com.biblioteca.dto.CadastroForm;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.Papel;
import com.biblioteca.model.Usuario;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contas de acesso: cadastro de leitores, acesso liberado pelo admin, troca de senha e admin inicial. */
@Service
public class UsuarioService {

    static final int SENHA_MINIMA = 8;
    /** O BCrypt só considera os primeiros 72 bytes da senha. */
    static final int SENHA_MAXIMA_BYTES = 72;

    private final UsuarioRepository usuarioRepository;
    private final LeitorRepository leitorRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarioRepository, LeitorRepository leitorRepository,
                          PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.leitorRepository = leitorRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /** Cadastro feito pelo próprio leitor: cria o Leitor e a conta (papel USUARIO) de uma vez. */
    @Transactional
    public Usuario cadastrarLeitor(CadastroForm form) {
        String email = normalizarEmail(form.getEmail());
        validarSenha(form.getSenha());
        if (leitorRepository.existsByEmail(email) || usuarioRepository.existsByEmail(email)) {
            throw new RegraNegocioException("Já existe um cadastro com este e-mail. Se você já é leitor "
                    + "da biblioteca, peça ao bibliotecário para liberar o seu acesso.");
        }
        String telefone = form.getTelefone() == null || form.getTelefone().isBlank()
                ? null : form.getTelefone().trim();
        Leitor leitor = leitorRepository.save(
                new Leitor(form.getNome().trim(), email, telefone, LocalDate.now(clock)));
        return usuarioRepository.save(new Usuario(leitor.getNome(), email,
                passwordEncoder.encode(form.getSenha()), Papel.USUARIO, leitor.getId()));
    }

    /**
     * O admin libera (ou redefine) o acesso de um leitor já cadastrado.
     *
     * @return true se a conta foi criada agora; false se só a senha foi redefinida
     */
    @Transactional
    public boolean definirAcesso(Long leitorId, String senha) {
        validarSenha(senha);
        Leitor leitor = leitorRepository.findById(leitorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor não encontrado (id " + leitorId + ")."));
        String hash = passwordEncoder.encode(senha);

        Optional<Usuario> existente = usuarioRepository.findByLeitorId(leitorId);
        if (existente.isPresent()) {
            existente.get().setSenhaHash(hash);
            return false;
        }
        if (usuarioRepository.existsByEmail(leitor.getEmail())) {
            throw new RegraNegocioException("Já existe uma conta com o e-mail deste leitor.");
        }
        usuarioRepository.save(new Usuario(leitor.getNome(), leitor.getEmail(), hash, Papel.USUARIO, leitor.getId()));
        return true;
    }

    @Transactional
    public void alterarSenha(Long usuarioId, String senhaAtual, String novaSenha) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual está incorreta.");
        }
        validarSenha(novaSenha);
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
    }

    @Transactional(readOnly = true)
    public boolean existeAdmin() {
        return usuarioRepository.existsByPapel(Papel.ADMIN);
    }

    @Transactional
    public Usuario criarAdmin(String nome, String email, String senha) {
        String emailNormalizado = normalizarEmail(email);
        validarSenha(senha);
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new RegraNegocioException("Já existe uma conta com o e-mail " + emailNormalizado + ".");
        }
        return usuarioRepository.save(new Usuario(nome.trim(), emailNormalizado,
                passwordEncoder.encode(senha), Papel.ADMIN, null));
    }

    @Transactional(readOnly = true)
    public boolean temAcesso(Long leitorId) {
        return usuarioRepository.existsByLeitorId(leitorId);
    }

    /** id do leitor -> true se o acesso está ativo, false se foi desativado (leitor sem conta não aparece). */
    @Transactional(readOnly = true)
    public Map<Long, Boolean> situacaoDosAcessos() {
        Map<Long, Boolean> situacao = new HashMap<>();
        for (Usuario usuario : usuarioRepository.findByLeitorIdIsNotNull()) {
            situacao.put(usuario.getLeitorId(), usuario.isAtivo());
        }
        return situacao;
    }

    /** Ativa ou desativa o acesso de um leitor (quem está logado é desconectado na próxima requisição). */
    @Transactional
    public void alterarSituacaoDoAcesso(Long leitorId, boolean ativo) {
        Usuario usuario = usuarioRepository.findByLeitorId(leitorId)
                .orElseThrow(() -> new RegraNegocioException("Este leitor ainda não tem acesso liberado."));
        usuario.setAtivo(ativo);
    }

    private static void validarSenha(String senha) {
        if (senha == null || senha.length() < SENHA_MINIMA) {
            throw new RegraNegocioException("A senha deve ter pelo menos " + SENHA_MINIMA + " caracteres.");
        }
        if (senha.getBytes(StandardCharsets.UTF_8).length > SENHA_MAXIMA_BYTES) {
            throw new RegraNegocioException("A senha é longa demais (máximo de " + SENHA_MAXIMA_BYTES + " bytes).");
        }
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
