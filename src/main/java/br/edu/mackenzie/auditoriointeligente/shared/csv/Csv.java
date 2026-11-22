package br.edu.mackenzie.auditoriointeligente.shared.csv;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Monta CSV no formato que o Excel em português abre direto: separador ";", quebra de linha
 * CRLF e UTF-8 com BOM (sem o BOM, o Excel estraga os acentos).
 *
 * Células que começam com = + - @ ganham um apóstrofo na frente: sem isso, um nome digitado
 * como "=HYPERLINK(...)" viraria fórmula ao abrir a planilha (injeção de fórmula).
 */
public final class Csv {

    private static final char SEPARADOR = ';';
    private static final String BOM = "﻿";

    private final StringBuilder conteudo = new StringBuilder(BOM);

    /** Célula nula vira vazia (List.of não serviria: ele recusa null). */
    public Csv linha(Object... celulas) {
        return linha(Arrays.asList(celulas));
    }

    public Csv linha(List<?> celulas) {
        for (int i = 0; i < celulas.size(); i++) {
            if (i > 0) {
                conteudo.append(SEPARADOR);
            }
            conteudo.append(celula(celulas.get(i)));
        }
        conteudo.append("\r\n");
        return this;
    }

    public byte[] bytes() {
        return conteudo.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public String toString() {
        return conteudo.toString();
    }

    static String celula(Object valor) {
        if (valor == null) {
            return "";
        }
        String texto = String.valueOf(valor);
        if (!texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0 && !(valor instanceof Number)) {
            texto = "'" + texto;
        }
        boolean precisaAspas = texto.indexOf(SEPARADOR) >= 0 || texto.indexOf('"') >= 0
                || texto.indexOf('\n') >= 0 || texto.indexOf('\r') >= 0;
        return precisaAspas ? "\"" + texto.replace("\"", "\"\"") + "\"" : texto;
    }
}
