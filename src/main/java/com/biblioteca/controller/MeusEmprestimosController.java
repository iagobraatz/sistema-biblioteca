package com.biblioteca.controller;

import com.biblioteca.dto.EmprestimoResumo;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Emprestimo;
import com.biblioteca.security.UsuarioLogado;
import com.biblioteca.service.EmprestimoService;
import com.biblioteca.service.ReservaService;
import com.biblioteca.util.Formatador;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Área do leitor: ele só enxerga e renova os próprios empréstimos (o id vem da sessão, nunca da URL). */
@Controller
@RequestMapping("/meus-emprestimos")
public class MeusEmprestimosController {

    private final EmprestimoService emprestimoService;
    private final ReservaService reservaService;
    private final Formatador formatador;

    public MeusEmprestimosController(EmprestimoService emprestimoService, ReservaService reservaService,
                                     Formatador formatador) {
        this.emprestimoService = emprestimoService;
        this.reservaService = reservaService;
        this.formatador = formatador;
    }

    @GetMapping
    public String listar(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        List<EmprestimoResumo> emprestimos = emprestimoService.listarDoLeitor(usuario.getLeitorId());

        long ativos = emprestimos.stream().filter(EmprestimoResumo::isAtivo).count();
        long atrasados = emprestimos.stream().filter(EmprestimoResumo::isAtrasado).count();
        BigDecimal multaEstimada = emprestimos.stream()
                .filter(EmprestimoResumo::isAtrasado)
                .map(EmprestimoResumo::getMulta)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("emprestimos", emprestimos);
        model.addAttribute("ativos", ativos);
        model.addAttribute("atrasados", atrasados);
        model.addAttribute("multaEstimada", multaEstimada);
        model.addAttribute("reservasProntas", reservaService.contarProntasDoLeitor(usuario.getLeitorId()));
        return "meus-emprestimos/lista";
    }

    @PostMapping("/{id}/renovar")
    public String renovar(@PathVariable("id") Long id,
                          @AuthenticationPrincipal UsuarioLogado usuario,
                          RedirectAttributes redirect) {
        try {
            Emprestimo emprestimo = emprestimoService.renovarDoLeitor(id, usuario.getLeitorId());
            redirect.addFlashAttribute("sucesso", "Empréstimo renovado. Nova data de devolução: "
                    + formatador.data(emprestimo.getDataPrevistaDevolucao()) + ".");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/meus-emprestimos";
    }
}
