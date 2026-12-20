package com.biblioteca.controller;

import com.biblioteca.dto.LivroForm;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Livro;
import com.biblioteca.security.UsuarioLogado;
import com.biblioteca.service.LivroService;
import com.biblioteca.service.ReservaService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    private final ReservaService reservaService;

    public LivroController(LivroService livroService, ReservaService reservaService) {
        this.livroService = livroService;
        this.reservaService = reservaService;
    }

    @GetMapping
    public String listar(@RequestParam(name = "busca", required = false) String busca,
                         @AuthenticationPrincipal UsuarioLogado usuario,
                         Model model) {
        List<Livro> livros = livroService.listar(busca);
        model.addAttribute("livros", livros);
        model.addAttribute("busca", busca);

        if (usuario != null && !usuario.isAdmin()) {
            // o leitor vê, em cada livro, se pode reservar (sem exemplar livre) ou se já reservou
            Map<Long, Long> separados = reservaService.exemplaresReservadosPorLivro();
            Set<Long> semExemplarLivre = livros.stream()
                    .filter(l -> l.getExemplaresDisponiveis() - separados.getOrDefault(l.getId(), 0L) <= 0)
                    .map(Livro::getId)
                    .collect(Collectors.toSet());
            model.addAttribute("semExemplarLivre", semExemplarLivre);
            model.addAttribute("minhasReservas", reservaService.reservasAbertasDoLeitorPorLivro(usuario.getLeitorId()));
        }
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
