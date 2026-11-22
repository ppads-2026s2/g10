package br.edu.mackenzie.auditoriointeligente.shared.csv;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CsvTest {

    @Test
    void geraCsvQueOExcelEmPortuguesAbre() {
        String csv = new Csv().linha("Nome", "Obs").linha("João", "a;b \"c\"").toString();

        assertThat(csv).startsWith("﻿"); // BOM: sem ele o Excel estraga os acentos
        assertThat(csv).isEqualTo("﻿Nome;Obs\r\nJoão;\"a;b \"\"c\"\"\"\r\n");
    }

    @Test
    void neutralizaFormulasDigitadasPelosUsuarios() {
        assertThat(Csv.celula("=HYPERLINK(\"http://x\")")).startsWith("\"'=HYPERLINK");
        assertThat(Csv.celula("+55 11")).isEqualTo("'+55 11");
        assertThat(Csv.celula("@x")).isEqualTo("'@x");
        assertThat(Csv.celula(-5)).isEqualTo("-5"); // número negativo continua número
        assertThat(Csv.celula(null)).isEmpty();
    }

    @Test
    void celulaNulaViraVazia() {
        assertThat(new Csv().linha("a", null, "b").toString()).isEqualTo("﻿a;;b\r\n");
    }

    @Test
    void bytesEmUtf8() {
        assertThat(new String(new Csv().linha("ção").bytes(), StandardCharsets.UTF_8)).isEqualTo("﻿ção\r\n");
    }
}
