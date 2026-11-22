package br.edu.mackenzie.auditoriointeligente.certificate.services;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Gera o PDF do certificado a partir do modelo único (resources/certificado/modelo.html),
 * convertendo HTML/CSS em PDF com Flying Saucer + OpenPDF. O PDF não é guardado: é gerado a
 * cada download a partir dos dados congelados no Certificado.
 */
@Component
public class GeradorPdfCertificado {

    private static final String MODELO = "certificado/modelo.html";
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    /** "participou da palestra", "participou do workshop"... */
    private static final Map<String, String> TIPO_SESSAO = Map.of(
            "PALESTRA", "da palestra",
            "OFICINA", "da oficina",
            "HACKATHON", "do hackathon",
            "SEMINARIO", "do seminário",
            "WORKSHOP", "do workshop",
            "VISITA_TECNICA", "da visita técnica",
            "OUTRO", "da atividade");

    private final String modelo;
    private final String instituicao;
    private final String urlSistema;

    public GeradorPdfCertificado(
            @Value("${app.certificado.instituicao:Faculdade de Computação e Informática — Universidade Presbiteriana Mackenzie}")
            String instituicao,
            @Value("${app.email.url-sistema:http://localhost:8080}") String urlSistema) {
        this.modelo = lerModelo();
        this.instituicao = instituicao;
        this.urlSistema = urlSistema.endsWith("/") ? urlSistema.substring(0, urlSistema.length() - 1) : urlSistema;
    }

    public byte[] gerar(Certificado certificado) {
        String html = preencher(certificado);
        try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(html);
            renderer.layout();
            renderer.createPDF(saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar o PDF do certificado " + certificado.getCodigo(), e);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar o PDF do certificado " + certificado.getCodigo(), e);
        }
    }

    /** HTML final do certificado (público para os testes conferirem o texto). */
    public String preencher(Certificado certificado) {
        boolean deEvento = certificado.getTipo() == TipoCertificado.EVENTO;
        return modelo
                .replace("{{INSTITUICAO}}", escapar(instituicao))
                .replace("{{SUBTITULO}}", deEvento ? "de participação em evento" : "de participação")
                .replace("{{TEXTO}}", deEvento ? textoDoEvento(certificado) : textoDaSessao(certificado))
                .replace("{{EMITIDO_EM}}", certificado.getEmitidoEm().atZone(SAO_PAULO).toLocalDate().format(DATA))
                .replace("{{CODIGO}}", escapar(certificado.getCodigo()))
                .replace("{{URL_VERIFICACAO}}", escapar(urlVerificacao(certificado.getCodigo())));
    }

    /**
     * Página pública de verificação do front-end (frontend/verificar.html). Por isso APP_URL
     * precisa ser o endereço do FRONT (que também repassa /api para o backend).
     */
    public String urlVerificacao(String codigo) {
        return urlSistema + "/verificar.html?codigo=" + codigo;
    }

    private String textoDaSessao(Certificado c) {
        String tipo = TIPO_SESSAO.getOrDefault(c.getTipoSessao(), "da atividade");
        StringBuilder texto = new StringBuilder()
                .append("Certificamos que ").append(negrito(c.getNomeParticipante()))
                .append(" participou ").append(tipo).append(' ')
                .append(negrito("“" + c.getTituloSessao() + "”"));
        if (c.getNomePalestrante() != null && !c.getNomePalestrante().isBlank()) {
            texto.append(" (palestrante: ").append(escapar(c.getNomePalestrante())).append(')');
        }
        return texto.append(", parte do evento ").append(negrito(c.getTituloEvento()))
                .append(", ").append(periodo(c.getDataInicio(), c.getDataFim()))
                .append(", com carga horária de ").append(cargaHoraria(c.getCargaHorariaMinutos()))
                .append('.')
                .toString();
    }

    private String textoDoEvento(Certificado c) {
        return "Certificamos que " + negrito(c.getNomeParticipante())
                + " participou de todas as sessões do evento " + negrito(c.getTituloEvento())
                + ", " + periodo(c.getDataInicio(), c.getDataFim())
                + ", com carga horária total de " + cargaHoraria(c.getCargaHorariaMinutos()) + ".";
    }

    static String periodo(LocalDate inicio, LocalDate fim) {
        return inicio.equals(fim)
                ? "em " + inicio.format(DATA)
                : "de " + inicio.format(DATA) + " a " + fim.format(DATA);
    }

    /** 90 → "1 hora e 30 minutos"; 120 → "2 horas"; 45 → "45 minutos". */
    static String cargaHoraria(int minutos) {
        int horas = minutos / 60;
        int resto = minutos % 60;
        String h = horas == 1 ? "1 hora" : horas + " horas";
        String m = resto == 1 ? "1 minuto" : resto + " minutos";
        if (horas == 0) {
            return m;
        }
        return resto == 0 ? h : h + " e " + m;
    }

    private static String negrito(String texto) {
        return "<strong>" + escapar(texto) + "</strong>";
    }

    /**
     * Escape para XHTML. Não usar HtmlUtils.htmlEscape: ele gera entidades nomeadas (&amp;aacute;)
     * que o parser XML do Flying Saucer não conhece.
     */
    static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String lerModelo() {
        try (InputStream entrada = new ClassPathResource(MODELO).getInputStream()) {
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Modelo do certificado não encontrado: " + MODELO, e);
        }
    }
}
