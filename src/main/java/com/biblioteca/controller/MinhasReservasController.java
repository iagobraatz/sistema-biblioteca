package com.biblioteca.controller;

import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.security.UsuarioLogado;
import com.biblioteca.service.ReservaService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Área do leitor: reservar livros sem exemplar livre e acompanhar/cancelar as próprias reservas. */
@Controller
@RequestMapping("/minhas-reservas")
public class MinhasReservasController {

    private final ReservaService reservaService;

    public MinhasReservasController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public String listar(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        model.addAttribute("reservas", reservaService.listarDoLeitor(usuario.getLeitorId()));
        return "minhas-reservas/lista";
    }

    /** O leitor vem sempre da sessão; o formulário só informa o livro. */
    @PostMapping
    public String reservar(@RequestParam(name = "livroId", required = false) Long livroId,
                           @AuthenticationPrincipal UsuarioLogado usuario,
                           RedirectAttributes redirect) {
        if (livroId == null) {
            redirect.addFlashAttribute("erro", "Escolha o livro que deseja reservar.");
            return "redirect:/livros";
        }
        try {
            reservaService.reservar(livroId, usuario.getLeitorId());
            redirect.addFlashAttribute("sucesso",
                    "Reserva registrada! Quando um exemplar ficar livre, ele será separado para você "
                            + "e a reserva aparecerá aqui como pronta para retirada.");
            return "redirect:/minhas-reservas";
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
            return "redirect:/livros";
        }
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable("id") Long id,
                           @AuthenticationPrincipal UsuarioLogado usuario,
                           RedirectAttributes redirect) {
        try {
            reservaService.cancelarDoLeitor(id, usuario.getLeitorId());
            redirect.addFlashAttribute("sucesso", "Reserva cancelada.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/minhas-reservas";
    }
}
