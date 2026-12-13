package com.biblioteca.exception;

/**
 * Lançada quando uma regra de negócio é violada
 * (ex.: livro sem exemplar disponível, limite de empréstimos atingido).
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
