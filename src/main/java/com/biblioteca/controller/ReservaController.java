package com.biblioteca.controller;

import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.service.ReservaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Área do administrador: acompanha e cancela reservas de qualquer leitor. */
@Controller
@RequestMapping("/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public String listar(@RequestParam(name = "filtro", required = false) String filtro, Model model) {
        boolean todas = "todas".equalsIgnoreCase(filtro);
        model.addAttribute("reservas", reservaService.listarParaAdmin(!todas));
        model.addAttribute("todas", todas);
        return "reservas/lista";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable("id") Long id,
                           @RequestParam(name = "filtro", required = false) String filtro,
                           RedirectAttributes redirect) {
        try {
            reservaService.cancelarComoAdmin(id);
            redirect.addFlashAttribute("sucesso", "Reserva cancelada.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/reservas" + ("todas".equalsIgnoreCase(filtro) ? "?filtro=todas" : "");
    }
}
