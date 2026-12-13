package com.biblioteca.controller;

import com.biblioteca.dto.LeitorForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Leitor;
import com.biblioteca.service.LeitorService;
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

    public LeitorController(LeitorService leitorService) {
        this.leitorService = leitorService;
    }

    @GetMapping
    public String listar(@RequestParam(name = "busca", required = false) String busca, Model model) {
        model.addAttribute("leitores", leitorService.listar(busca));
        model.addAttribute("busca", busca);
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
