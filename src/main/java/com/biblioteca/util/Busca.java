package com.biblioteca.util;

import java.util.Locale;

/** Monta o padrão do LIKE das buscas, tratando % e _ digitados pelo usuário como texto comum. */
public final class Busca {

    /** Caractere de escape usado nas consultas ("... like :padrao escape '!'"). */
    public static final char ESCAPE = '!';

    private Busca() {
    }

    /** Sem termo (nulo ou em branco), o padrão "%%" casa com tudo. */
    public static String padraoLike(String termo) {
        String texto = (termo == null ? "" : termo).trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + texto + "%";
    }
}
