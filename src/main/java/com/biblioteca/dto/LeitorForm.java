package com.biblioteca.dto;

import com.biblioteca.model.Leitor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class LeitorForm {

    private Long id;

    @NotBlank(message = "Informe o nome")
    @Size(max = 150, message = "O nome pode ter no máximo 150 caracteres")
    private String nome;

    @NotBlank(message = "Informe o e-mail")
    @Email(message = "E-mail inválido")
    @Size(max = 150, message = "O e-mail pode ter no máximo 150 caracteres")
    private String email;

    @Size(max = 30, message = "O telefone pode ter no máximo 30 caracteres")
    private String telefone;

    public static LeitorForm de(Leitor leitor) {
        LeitorForm form = new LeitorForm();
        form.id = leitor.getId();
        form.nome = leitor.getNome();
        form.email = leitor.getEmail();
        form.telefone = leitor.getTelefone();
        return form;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }
}
