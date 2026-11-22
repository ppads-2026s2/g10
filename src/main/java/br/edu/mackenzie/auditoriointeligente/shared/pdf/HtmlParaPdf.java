package br.edu.mackenzie.auditoriointeligente.shared.pdf;

import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Converte XHTML + CSS em PDF (Flying Saucer + OpenPDF). Usado pelos certificados e relatórios.
 * O HTML precisa ser XHTML bem formado (toda tag fechada) e com texto escapado por {@link #escapar}.
 */
public final class HtmlParaPdf {

    private HtmlParaPdf() {
    }

    public static byte[] converter(String xhtml) {
        try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(xhtml);
            renderer.layout();
            renderer.createPDF(saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar PDF", e);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar PDF", e);
        }
    }

    /**
     * Escape para XHTML. Não usar HtmlUtils.htmlEscape: ele gera entidades nomeadas (&amp;aacute;)
     * que o parser XML do Flying Saucer não conhece.
     */
    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
