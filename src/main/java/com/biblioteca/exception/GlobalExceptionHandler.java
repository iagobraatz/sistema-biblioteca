package com.biblioteca.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Trata, em um só lugar, os erros que chegam até a camada web. */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String naoEncontrado(RecursoNaoEncontradoException ex, Model model) {
        model.addAttribute("titulo", "Não encontrado");
        model.addAttribute("mensagem", ex.getMessage());
        return "erro";
    }

    /** Duas pessoas alteraram o mesmo registro ao mesmo tempo (controle otimista com @Version). */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String conflitoDeEdicao(OptimisticLockingFailureException ex, Model model) {
        model.addAttribute("titulo", "Registro alterado por outra operação");
        model.addAttribute("mensagem", "Este registro foi alterado enquanto você trabalhava nele. "
                + "Volte, atualize a página e tente novamente.");
        return "erro";
    }

    /** Violação de constraint do banco (ex.: ISBN ou e-mail repetido em requisições simultâneas). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String violacaoDeIntegridade(DataIntegrityViolationException ex, Model model) {
        model.addAttribute("titulo", "Não foi possível salvar");
        model.addAttribute("mensagem", "Já existe um registro com esses dados (por exemplo, ISBN ou e-mail repetido) "
                + "ou a operação conflita com outra em andamento. Volte e confira as informações.");
        return "erro";
    }

    @ExceptionHandler(RegraNegocioException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public String regraDeNegocio(RegraNegocioException ex, Model model) {
        model.addAttribute("titulo", "Operação não permitida");
        model.addAttribute("mensagem", ex.getMessage());
        return "erro";
    }
}
