package com.biblioteca.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Usado nos templates como ${@fmt.data(...)} e ${@fmt.moeda(...)}. */
@Component("fmt")
public class Formatador {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = Locale.of("pt", "BR");

    public String data(LocalDate data) {
        return data == null ? "—" : DATA.format(data);
    }

    public String moeda(BigDecimal valor) {
        BigDecimal v = valor == null ? BigDecimal.ZERO : valor;
        return NumberFormat.getCurrencyInstance(PT_BR).format(v);
    }
}
