package com.biblioteca.dto;

import com.biblioteca.model.Livro;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados do formulário de livro (separado da entidade para não expor campos como "disponíveis"). */
public class LivroForm {

    private Long id;

    @NotBlank(message = "Informe o título")
    @Size(max = 200, message = "O título pode ter no máximo 200 caracteres")
    private String titulo;

    @NotBlank(message = "Informe o autor")
    @Size(max = 150, message = "O autor pode ter no máximo 150 caracteres")
    private String autor;

    @NotBlank(message = "Informe o ISBN")
    @Size(max = 30, message = "ISBN muito longo")
    private String isbn;

    @Size(max = 80, message = "A categoria pode ter no máximo 80 caracteres")
    private String categoria;

    @Min(value = 1, message = "Ano inválido")
    @Max(value = 2100, message = "Ano inválido")
    private Integer anoPublicacao;

    @NotNull(message = "Informe a quantidade de exemplares")
    @Min(value = 1, message = "Informe pelo menos 1 exemplar")
    @Max(value = 9999, message = "Quantidade muito grande")
    private Integer exemplaresTotal = 1;

    public static LivroForm de(Livro livro) {
        LivroForm form = new LivroForm();
        form.id = livro.getId();
        form.titulo = livro.getTitulo();
        form.autor = livro.getAutor();
        form.isbn = livro.getIsbn();
        form.categoria = livro.getCategoria();
        form.anoPublicacao = livro.getAnoPublicacao();
        form.exemplaresTotal = livro.getExemplaresTotal();
        return form;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = autor;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public Integer getAnoPublicacao() {
        return anoPublicacao;
    }

    public void setAnoPublicacao(Integer anoPublicacao) {
        this.anoPublicacao = anoPublicacao;
    }

    public Integer getExemplaresTotal() {
        return exemplaresTotal;
    }

    public void setExemplaresTotal(Integer exemplaresTotal) {
        this.exemplaresTotal = exemplaresTotal;
    }
}
