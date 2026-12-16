package com.biblioteca.controller;

import com.biblioteca.dto.AcessoForm;
import com.biblioteca.dto.LeitorForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Leitor;
import com.biblioteca.service.LeitorService;
import com.biblioteca.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/leitores")
public class LeitorController {

    private final LeitorService leitorService;
    private final UsuarioService usuarioService;

    public LeitorController(LeitorService leitorService, UsuarioService usuarioService) {
        this.leitorService = leitorService;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(@RequestParam(name = "busca", required = false) String busca, Model model) {
        model.addAttribute("leitores", leitorService.listar(busca));
        model.addAttribute("busca", busca);
        model.addAttribute("acessos", usuarioService.situacaoDosAcessos());
        return "leitores/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("leitorForm", new LeitorForm());
        return "leitores/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable("id") Long id, Model model) {
        model.addAttribute("leitorForm", LeitorForm.de(leitorService.buscarPorId(id)));
        return "leitores/form";
    }

    @PostMapping
    public String salvar(@Valid @ModelAttribute("leitorForm") LeitorForm form,
                         BindingResult result,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "leitores/form";
        }
        try {
            Leitor leitor = leitorService.salvar(form);
            redirect.addFlashAttribute("sucesso", "Leitor \"" + leitor.getNome() + "\" salvo com sucesso.");
            return "redirect:/leitores";
        } catch (RegraNegocioException ex) {
            result.reject("regraNegocio", ex.getMessage());
            return "leitores/form";
        }
    }

    /** Tela em que o admin libera (ou redefine) o acesso do leitor ao sistema. */
    @GetMapping("/{id}/acesso")
    public String acesso(@PathVariable("id") Long id, Model model) {
        prepararTelaDeAcesso(id, model);
        model.addAttribute("acessoForm", new AcessoForm());
        return "leitores/acesso";
    }

    @PostMapping("/{id}/acesso")
    public String definirAcesso(@PathVariable("id") Long id,
                                @Valid @ModelAttribute("acessoForm") AcessoForm form,
                                BindingResult result,
                                Model model,
                                RedirectAttributes redirect) {
        if (!form.senhasConferem()) {
            result.rejectValue("confirmarSenha", "senhasDiferentes", "As senhas não conferem");
        }
        if (!result.hasErrors()) {
            try {
                boolean criado = usuarioService.definirAcesso(id, form.getSenha());
                redirect.addFlashAttribute("sucesso", criado
                        ? "Acesso liberado. O leitor já pode entrar com o e-mail cadastrado e a senha definida."
                        : "Senha do leitor redefinida.");
                return "redirect:/leitores";
            } catch (RegraNegocioException ex) {
                result.reject("regraNegocio", ex.getMessage());
            }
        }
        prepararTelaDeAcesso(id, model);
        return "leitores/acesso";
    }

    @PostMapping("/{id}/acesso/desativar")
    public String desativarAcesso(@PathVariable("id") Long id, RedirectAttributes redirect) {
        return alterarSituacaoDoAcesso(id, false, "Acesso desativado. O leitor foi desconectado e não consegue entrar até ser reativado.", redirect);
    }

    @PostMapping("/{id}/acesso/ativar")
    public String ativarAcesso(@PathVariable("id") Long id, RedirectAttributes redirect) {
        return alterarSituacaoDoAcesso(id, true, "Acesso reativado.", redirect);
    }

    private String alterarSituacaoDoAcesso(Long id, boolean ativo, String mensagem, RedirectAttributes redirect) {
        try {
            usuarioService.alterarSituacaoDoAcesso(id, ativo);
            redirect.addFlashAttribute("sucesso", mensagem);
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/leitores";
    }

    private void prepararTelaDeAcesso(Long id, Model model) {
        model.addAttribute("leitor", leitorService.buscarPorId(id));
        model.addAttribute("temAcesso", usuarioService.temAcesso(id));
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable("id") Long id, RedirectAttributes redirect) {
        try {
            leitorService.excluir(id);
            redirect.addFlashAttribute("sucesso", "Leitor excluído.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/leitores";
    }
}
