package com.biblioteca.controller;

import com.biblioteca.dto.EmprestimoResumo;
import com.biblioteca.dto.FiltroEmprestimo;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Emprestimo;
import com.biblioteca.service.EmprestimoService;
import com.biblioteca.service.LeitorService;
import com.biblioteca.service.LivroService;
import com.biblioteca.util.Formatador;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/emprestimos")
public class EmprestimoController {

    private final EmprestimoService emprestimoService;
    private final LivroService livroService;
    private final LeitorService leitorService;
    private final Formatador formatador;

    public EmprestimoController(EmprestimoService emprestimoService, LivroService livroService,
                                LeitorService leitorService, Formatador formatador) {
        this.emprestimoService = emprestimoService;
        this.livroService = livroService;
        this.leitorService = leitorService;
        this.formatador = formatador;
    }

    @GetMapping
    public String listar(@RequestParam(name = "filtro", required = false) String filtro,
                         @RequestParam(name = "busca", required = false) String busca,
                         @RequestParam(name = "pagina", defaultValue = "0") int pagina,
                         Model model) {
        FiltroEmprestimo filtroAtual = FiltroEmprestimo.de(filtro);
        Page<EmprestimoResumo> resultado = emprestimoService.pesquisar(filtroAtual, busca, pagina);

        // janela de páginas ao redor da atual (evita uma lista enorme de números)
        int atual = resultado.getNumber();
        int ultima = Math.max(0, resultado.getTotalPages() - 1);
        List<Integer> paginas = IntStream.rangeClosed(Math.max(0, atual - 2), Math.min(ultima, atual + 2))
                .boxed().toList();

        model.addAttribute("pagina", resultado);
        model.addAttribute("emprestimos", resultado.getContent());
        model.addAttribute("paginas", paginas);
        model.addAttribute("busca", busca == null ? "" : busca.trim());
        model.addAttribute("filtroAtual", filtroAtual);
        model.addAttribute("filtros", FiltroEmprestimo.values());
        return "emprestimos/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("livros", livroService.listarDisponiveis());
        model.addAttribute("leitores", leitorService.listar(null));
        model.addAttribute("prazoDias", emprestimoService.getPrazoDias());
        model.addAttribute("maxAtivos", emprestimoService.getMaxAtivosPorLeitor());
        model.addAttribute("multaPorDia", emprestimoService.getMultaPorDia());
        return "emprestimos/novo";
    }

    @PostMapping
    public String registrar(@RequestParam(name = "livroId", required = false) Long livroId,
                            @RequestParam(name = "leitorId", required = false) Long leitorId,
                            RedirectAttributes redirect) {
        if (livroId == null || leitorId == null) {
            redirect.addFlashAttribute("erro", "Selecione o livro e o leitor.");
            redirect.addFlashAttribute("livroSelecionado", livroId);
            redirect.addFlashAttribute("leitorSelecionado", leitorId);
            return "redirect:/emprestimos/novo";
        }
        try {
            Emprestimo emprestimo = emprestimoService.registrar(livroId, leitorId);
            redirect.addFlashAttribute("sucesso", "Empréstimo registrado: \"" + emprestimo.getLivro().getTitulo()
                    + "\" para " + emprestimo.getLeitor().getNome() + ". Devolução prevista para "
                    + formatador.data(emprestimo.getDataPrevistaDevolucao()) + ".");
            return "redirect:/emprestimos?filtro=ativos";
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
            // mantém as escolhas na tela, para o bibliotecário só corrigir o que for preciso
            redirect.addFlashAttribute("livroSelecionado", livroId);
            redirect.addFlashAttribute("leitorSelecionado", leitorId);
            return "redirect:/emprestimos/novo";
        }
    }

    @PostMapping("/{id}/devolver")
    public String devolver(@PathVariable("id") Long id,
                           @RequestParam(name = "filtro", required = false) String filtro,
                           @RequestParam(name = "busca", required = false) String busca,
                           @RequestParam(name = "pagina", required = false) Integer pagina,
                           RedirectAttributes redirect) {
        try {
            Emprestimo emprestimo = emprestimoService.devolver(id);
            String mensagem = "Devolução registrada: \"" + emprestimo.getLivro().getTitulo() + "\".";
            if (emprestimo.getMulta().compareTo(BigDecimal.ZERO) > 0) {
                mensagem += " Multa por atraso: " + formatador.moeda(emprestimo.getMulta()) + ".";
            }
            redirect.addFlashAttribute("sucesso", mensagem);
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return voltarParaLista(filtro, busca, pagina, redirect);
    }

    @PostMapping("/{id}/renovar")
    public String renovar(@PathVariable("id") Long id,
                          @RequestParam(name = "filtro", required = false) String filtro,
                          @RequestParam(name = "busca", required = false) String busca,
                          @RequestParam(name = "pagina", required = false) Integer pagina,
                          RedirectAttributes redirect) {
        try {
            Emprestimo emprestimo = emprestimoService.renovar(id);
            redirect.addFlashAttribute("sucesso", "Empréstimo renovado. Nova data de devolução: "
                    + formatador.data(emprestimo.getDataPrevistaDevolucao()) + ".");
        } catch (RegraNegocioException ex) {
            redirect.addFlashAttribute("erro", ex.getMessage());
        }
        return voltarParaLista(filtro, busca, pagina, redirect);
    }

    /** Volta para a lista exatamente como estava: mesmo filtro, mesma busca e mesma página. */
    private static String voltarParaLista(String filtro, String busca, Integer pagina, RedirectAttributes redirect) {
        redirect.addAttribute("filtro", FiltroEmprestimo.de(filtro).getParametro());
        if (busca != null && !busca.isBlank()) {
            redirect.addAttribute("busca", busca.trim());
        }
        if (pagina != null && pagina > 0) {
            redirect.addAttribute("pagina", pagina);
        }
        return "redirect:/emprestimos";
    }
}
