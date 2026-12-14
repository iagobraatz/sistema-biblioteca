package com.biblioteca.controller;

import com.biblioteca.dto.SenhaForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.security.UsuarioLogado;
import com.biblioteca.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Conta do usuário logado (qualquer papel). */
@Controller
@RequestMapping("/conta")
public class ContaController {

    private final UsuarioService usuarioService;

    public ContaController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/senha")
    public String formulario(Model model) {
        model.addAttribute("senhaForm", new SenhaForm());
        return "conta/senha";
    }

    @PostMapping("/senha")
    public String alterar(@Valid @ModelAttribute("senhaForm") SenhaForm form,
                          BindingResult result,
                          @AuthenticationPrincipal UsuarioLogado usuario,
                          RedirectAttributes redirect) {
        if (!form.senhasConferem()) {
            result.rejectValue("confirmarSenha", "senhasDiferentes", "As senhas não conferem");
        }
        if (result.hasErrors()) {
            return "conta/senha";
        }
        try {
            usuarioService.alterarSenha(usuario.getId(), form.getSenhaAtual(), form.getNovaSenha());
            redirect.addFlashAttribute("sucesso", "Senha alterada com sucesso.");
            return "redirect:/";
        } catch (RegraNegocioException ex) {
            result.reject("regraNegocio", ex.getMessage());
            return "conta/senha";
        }
    }
}
