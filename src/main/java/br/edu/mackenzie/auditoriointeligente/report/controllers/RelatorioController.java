package br.edu.mackenzie.auditoriointeligente.report.controllers;

import br.edu.mackenzie.auditoriointeligente.report.services.RelatorioService;
import br.edu.mackenzie.auditoriointeligente.report.services.RelatorioService.Relatorio;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/** Relatórios para baixar (rotas /api/gestao/** são só do ORGANIZADOR). */
@RestController
@RequestMapping("/api/gestao/relatorios")
public class RelatorioController {

    private final RelatorioService relatorioService;

    public RelatorioController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/sessoes/{sessaoId}/presenca.csv")
    public ResponseEntity<byte[]> presencaDaSessaoCsv(@PathVariable Long sessaoId) {
        return arquivo(relatorioService.presencaDaSessaoCsv(sessaoId));
    }

    @GetMapping("/sessoes/{sessaoId}/presenca.pdf")
    public ResponseEntity<byte[]> presencaDaSessaoPdf(@PathVariable Long sessaoId) {
        return arquivo(relatorioService.presencaDaSessaoPdf(sessaoId));
    }

    @GetMapping("/eventos/{eventoId}/resumo.pdf")
    public ResponseEntity<byte[]> resumoDoEvento(@PathVariable Long eventoId) {
        return arquivo(relatorioService.resumoDoEventoPdf(eventoId));
    }

    @GetMapping("/eventos/{eventoId}/inscricoes.csv")
    public ResponseEntity<byte[]> inscricoesDoEvento(@PathVariable Long eventoId) {
        return arquivo(relatorioService.inscricoesDoEventoCsv(eventoId));
    }

    @GetMapping("/eventos/{eventoId}/certificados.csv")
    public ResponseEntity<byte[]> certificadosDoEvento(@PathVariable Long eventoId) {
        return arquivo(relatorioService.certificadosDoEventoCsv(eventoId));
    }

    private static ResponseEntity<byte[]> arquivo(Relatorio relatorio) {
        MediaType tipo = relatorio.tipoConteudo().equals("text/csv")
                ? new MediaType("text", "csv", StandardCharsets.UTF_8)
                : MediaType.parseMediaType(relatorio.tipoConteudo());
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(relatorio.nomeArquivo(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(relatorio.conteudo());
    }
}
