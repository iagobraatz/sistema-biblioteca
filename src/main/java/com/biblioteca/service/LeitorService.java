package com.biblioteca.service;

import com.biblioteca.dto.LeitorForm;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Leitor;
import com.biblioteca.model.StatusEmprestimo;
import com.biblioteca.model.Usuario;
import com.biblioteca.repository.EmprestimoRepository;
import com.biblioteca.repository.LeitorRepository;
import com.biblioteca.repository.UsuarioRepository;
import com.biblioteca.util.Busca;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeitorService {

    private final LeitorRepository leitorRepository;
    private final EmprestimoRepository emprestimoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    public LeitorService(LeitorRepository leitorRepository, EmprestimoRepository emprestimoRepository,
                         UsuarioRepository usuarioRepository, Clock clock) {
        this.leitorRepository = leitorRepository;
        this.emprestimoRepository = emprestimoRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Leitor> listar(String busca) {
        if (busca == null || busca.isBlank()) {
            return leitorRepository.findAllByOrderByNomeAsc();
        }
        return leitorRepository.buscar(Busca.padraoLike(busca));
    }

    @Transactional(readOnly = true)
    public Leitor buscarPorId(Long id) {
        return leitorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Leitor não encontrado (id " + id + ")."));
    }

    @Transactional
    public Leitor salvar(LeitorForm form) {
        String nome = form.getNome().trim();
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        String telefone = form.getTelefone() == null || form.getTelefone().isBlank()
                ? null : form.getTelefone().trim();

        if (form.getId() == null) {
            if (leitorRepository.existsByEmail(email)) {
                throw new RegraNegocioException("Já existe um leitor cadastrado com este e-mail.");
            }
            if (usuarioRepository.existsByEmail(email)) {
                throw new RegraNegocioException("Já existe uma conta de acesso com este e-mail.");
            }
            return leitorRepository.save(new Leitor(nome, email, telefone, LocalDate.now(clock)));
        }

        Leitor leitor = buscarPorId(form.getId());
        if (leitorRepository.existsByEmailAndIdNot(email, leitor.getId())) {
            throw new RegraNegocioException("Já existe outro leitor cadastrado com este e-mail.");
        }
        Optional<Usuario> conta = usuarioRepository.findByLeitorId(leitor.getId());
        if (conta.isEmpty() && usuarioRepository.existsByEmail(email)) {
            throw new RegraNegocioException("Já existe uma conta de acesso com este e-mail.");
        }
        leitor.setNome(nome);
        leitor.setEmail(email);
        leitor.setTelefone(telefone);

        // se o leitor tem conta de acesso, o login (e-mail) e o nome acompanham o cadastro
        conta.ifPresent(usuario -> {
            if (usuarioRepository.existsByEmailAndIdNot(email, usuario.getId())) {
                throw new RegraNegocioException("Já existe uma conta de acesso com este e-mail.");
            }
            usuario.setEmail(email);
            usuario.setNome(nome);
        });
        return leitor;
    }

    @Transactional
    public void excluir(Long id) {
        Leitor leitor = buscarPorId(id);
        if (emprestimoRepository.existsByLeitorIdAndStatus(id, StatusEmprestimo.ATIVO)) {
            throw new RegraNegocioException("Este leitor tem empréstimos ativos e não pode ser excluído.");
        }
        if (emprestimoRepository.existsByLeitorId(id)) {
            throw new RegraNegocioException("Este leitor possui histórico de empréstimos e não pode ser excluído.");
        }
        usuarioRepository.deleteByLeitorId(id); // remove a conta de acesso, se houver
        leitorRepository.delete(leitor);
    }
}
