package com.biblioteca.controller;

import com.biblioteca.dto.CadastroForm;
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

/** Login (tratado pelo Spring Security) e cadastro de novos leitores. */
@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal UsuarioLogado usuario) {
        if (usuario != null) {
            return "redirect:/"; // já está logado
        }
        return "login";
    }

    @GetMapping("/cadastro")
    public String cadastro(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        if (usuario != null) {
            return "redirect:/";
        }
        model.addAttribute("cadastroForm", new CadastroForm());
        return "cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute("cadastroForm") CadastroForm form, BindingResult result,
                            @AuthenticationPrincipal UsuarioLogado usuario) {
        if (usuario != null) {
            return "redirect:/";
        }
        if (!form.senhasConferem()) {
            result.rejectValue("confirmarSenha", "senhasDiferentes", "As senhas não conferem");
        }
        if (result.hasErrors()) {
            return "cadastro";
        }
        try {
            usuarioService.cadastrarLeitor(form);
            return "redirect:/login?cadastrado";
        } catch (RegraNegocioException ex) {
            result.reject("regraNegocio", ex.getMessage());
            return "cadastro";
        }
    }
}
