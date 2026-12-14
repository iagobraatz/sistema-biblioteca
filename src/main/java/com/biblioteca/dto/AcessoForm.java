package com.biblioteca.dto;

import jakarta.validation.constraints.NotBlank;

/** Senha definida pelo administrador para o acesso de um leitor. */
public class AcessoForm {

    @NotBlank(message = "Informe a senha")
    private String senha;

    @NotBlank(message = "Confirme a senha")
    private String confirmarSenha;

    public boolean senhasConferem() {
        return senha != null && senha.equals(confirmarSenha);
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getConfirmarSenha() {
        return confirmarSenha;
    }

    public void setConfirmarSenha(String confirmarSenha) {
        this.confirmarSenha = confirmarSenha;
    }
}
