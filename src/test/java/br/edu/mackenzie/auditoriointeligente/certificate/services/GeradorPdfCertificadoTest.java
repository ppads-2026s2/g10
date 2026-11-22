package br.edu.mackenzie.auditoriointeligente.certificate.services;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Gera PDFs de verdade (sem banco): confere o texto do modelo e que o arquivo sai válido. */
class GeradorPdfCertificadoTest {

    private final GeradorPdfCertificado gerador =
            new GeradorPdfCertificado("Faculdade de Computação e Informática", "https://auditorio.exemplo/");

    @Test
    void certificadoDaSessaoTemTextoCompletoEViraPdf() {
        Certificado certificado = certificadoDaSessao("Ana Souza", "Ana <b>Souza</b> & Cia");

        String html = gerador.preencher(certificado);
        assertThat(html)
                .contains("Certificamos que <strong>Ana Souza</strong> participou da palestra")
                .contains("<strong>“Palestra de abertura”</strong>")
                .contains("(palestrante: Ana &lt;b&gt;Souza&lt;/b&gt; &amp; Cia)")
                .contains("parte do evento <strong>Semana da FCI</strong>, em 10/11/2026")
                .contains("carga horária de 1 hora e 30 minutos")
                .contains("ABCD-EFGH-JKMN")
                .contains("https://auditorio.exemplo/api/certificados/verificar/ABCD-EFGH-JKMN");

        byte[] pdf = gerador.gerar(certificado);
        assertThat(new String(pdf, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        assertThat(paginas(pdf)).as("o certificado precisa caber em uma página").isEqualTo(1);
    }

    @Test
    void certificadoDoEventoSomaACargaHorariaEViraPdf() {
        Evento evento = evento();
        Sessao primeira = sessao(evento, 10, LocalTime.of(14, 0), LocalTime.of(16, 0));
        Sessao segunda = sessao(evento, 11, LocalTime.of(9, 0), LocalTime.of(10, 30));
        Certificado certificado = Certificado.doEvento(aluno("Bruno"), evento, List.of(primeira, segunda),
                "ABCD-EFGH-JKMN", Instant.parse("2026-11-11T15:00:00Z"));

        assertThat(gerador.preencher(certificado))
                .contains("participou de todas as sessões do evento <strong>Semana da FCI</strong>")
                .contains("de 10/11/2026 a 11/11/2026")
                .contains("carga horária total de 3 horas e 30 minutos");
        byte[] pdf = gerador.gerar(certificado);
        assertThat(pdf).startsWith("%PDF-".getBytes(StandardCharsets.ISO_8859_1));
        assertThat(paginas(pdf)).isEqualTo(1);
    }

    @Test
    void cargaHorariaPorExtenso() {
        assertThat(GeradorPdfCertificado.cargaHoraria(45)).isEqualTo("45 minutos");
        assertThat(GeradorPdfCertificado.cargaHoraria(60)).isEqualTo("1 hora");
        assertThat(GeradorPdfCertificado.cargaHoraria(61)).isEqualTo("1 hora e 1 minuto");
        assertThat(GeradorPdfCertificado.cargaHoraria(120)).isEqualTo("2 horas");
        assertThat(GeradorPdfCertificado.cargaHoraria(150)).isEqualTo("2 horas e 30 minutos");
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    private static int paginas(byte[] pdf) {
        try {
            PdfReader leitor = new PdfReader(pdf);
            try {
                return leitor.getNumberOfPages();
            } finally {
                leitor.close();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Certificado certificadoDaSessao(String nomeAluno, String palestrante) {
        Sessao sessao = sessao(evento(), 10, LocalTime.of(14, 0), LocalTime.of(15, 30));
        sessao.setNomePalestrante(palestrante);
        Usuario assistente = new Usuario("Carla", "carla@monitor.com", PapelUsuario.ASSISTENTE);
        Inscricao inscricao = Inscricao.confirmada(sessao, aluno(nomeAluno), Instant.parse("2026-11-09T12:00:00Z"));
        inscricao.registrarPresenca(assistente, Instant.parse("2026-11-10T17:00:00Z"));
        return Certificado.daSessao(inscricao, "ABCD-EFGH-JKMN", Instant.parse("2026-11-10T20:00:00Z"));
    }

    private static Evento evento() {
        return new Evento("Semana da FCI", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12));
    }

    private static Sessao sessao(Evento evento, int dia, LocalTime inicio, LocalTime fim) {
        LocalDate data = LocalDate.of(2026, 11, dia);
        return new Sessao(evento, "Palestra de abertura", TipoSessao.PALESTRA, data, inicio, data, fim,
                new Espaco("Auditório", TipoEspaco.FISICO), 50);
    }

    private static Usuario aluno(String nome) {
        return new Usuario(nome, nome.toLowerCase().replace(' ', '.') + "@aluno.com", PapelUsuario.PARTICIPANTE);
    }
}
