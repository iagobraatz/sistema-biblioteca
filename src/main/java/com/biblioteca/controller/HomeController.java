package com.biblioteca.controller;

import com.biblioteca.dto.FiltroEmprestimo;
import com.biblioteca.security.UsuarioLogado;
import com.biblioteca.service.DashboardService;
import com.biblioteca.service.EmprestimoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final DashboardService dashboardService;
    private final EmprestimoService emprestimoService;

    public HomeController(DashboardService dashboardService, EmprestimoService emprestimoService) {
        this.dashboardService = dashboardService;
        this.emprestimoService = emprestimoService;
    }

    @GetMapping("/")
    public String inicio(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        if (usuario != null && !usuario.isAdmin()) {
            return "redirect:/meus-emprestimos"; // o leitor tem painel próprio
        }
        model.addAttribute("resumo", dashboardService.resumo());
        model.addAttribute("atrasados", emprestimoService.listar(FiltroEmprestimo.ATRASADOS));
        model.addAttribute("ultimos", emprestimoService.ultimos());
        return "index";
    }
}
