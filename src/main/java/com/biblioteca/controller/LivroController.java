package com.biblioteca.controller;

import com.biblioteca.dto.LivroForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Livro;
import com.biblioteca.service.LivroService;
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
@RequestMapping("/livros")
public class LivroController {

    private final LivroService livroService;

    public LivroController(LivroService livroService) {
        this.livroService = livroService;
    }

    @GetMapping
    public String listar(@RequestParam(name = "busca", required = false) String busca, Model model) {
        model.addAttribute("livros", livroService.listar(busca));
        model.addAttribute("busca", busca);
        return "livros/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("livroForm", new LivroForm());
        return "livros/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable("id") Long id, Model model) {
        model.addAttribute("livroForm", LivroForm.de(livroService.buscarPorId(id)));
        return "livros/form";
    }

    /** Cria ou atualiza (o formulário leva o id em um campo oculto quando é edição). */
    @PostMapping
    public String salvar(@Valid @ModelAttribute("livroForm") LivroForm form,
                         BindingResult result,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "livros/form";
        }
        try {
            Livro livro = livroService.salvar(form);
            redirect.addFlashAttribute("sucesso", "Livro \"" + livro.getTitulo() + "\" salvo com sucesso.");
            return "redirect:/livros";
        } catch (RegraNegocioException ex) {
            result.reject("regraNegocio", ex.getMessage());
            return "livros/form";
        }
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable("id") Long id, RedirectAttributes redirect) {
        try {
            livroService.excluir(id);
            redirect.addFlashAttribute("sucesso", "Livro excluído.");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return "redirect:/livros";
    }
}
