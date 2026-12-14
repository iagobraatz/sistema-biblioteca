package com.biblioteca.controller;

import com.biblioteca.security.UsuarioLogado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Disponibiliza o usuário logado (${usuarioLogado}) para todos os templates, usado no menu. */
@ControllerAdvice
public class UsuarioNoModelo {

    @ModelAttribute
    public void adicionarUsuarioLogado(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        if (usuario != null) {
            model.addAttribute("usuarioLogado", usuario);
        }
    }
}
