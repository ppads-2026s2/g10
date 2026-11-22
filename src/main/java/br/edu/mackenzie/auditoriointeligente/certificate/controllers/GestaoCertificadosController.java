package br.edu.mackenzie.auditoriointeligente.certificate.controllers;

import br.edu.mackenzie.auditoriointeligente.certificate.dtos.CertificadoResponse;
import br.edu.mackenzie.auditoriointeligente.certificate.dtos.EmissaoCertificadosResponse;
import br.edu.mackenzie.auditoriointeligente.certificate.dtos.RevogacaoRequest;
import br.edu.mackenzie.auditoriointeligente.certificate.services.CertificadoService;
import br.edu.mackenzie.auditoriointeligente.certificate.services.GeradorPdfCertificado;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Certificados na visão do organizador (rotas /api/gestao/** são só do ORGANIZADOR). */
@RestController
@RequestMapping("/api/gestao")
public class GestaoCertificadosController {

    private final CertificadoService certificadoService;
    private final GeradorPdfCertificado geradorPdf;

    public GestaoCertificadosController(CertificadoService certificadoService, GeradorPdfCertificado geradorPdf) {
        this.certificadoService = certificadoService;
        this.geradorPdf = geradorPdf;
    }

    @GetMapping("/eventos/{eventoId}/certificados")
    public List<CertificadoResponse> doEvento(@PathVariable Long eventoId) {
        return certificadoService.listarDoEvento(eventoId).stream()
                .map(c -> CertificadoResponse.de(c, geradorPdf.urlVerificacao(c.getCodigo())))
                .toList();
    }

    @PostMapping("/certificados/{id}/revogar")
    public CertificadoResponse revogar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                       @RequestBody @Valid RevogacaoRequest request) {
        var certificado = certificadoService.revogar(id, request.motivo(), UsuarioLogado.id(jwt));
        return CertificadoResponse.de(certificado, geradorPdf.urlVerificacao(certificado.getCodigo()));
    }

    /**
     * Roda a emissão agora, sem esperar a tarefa agendada (útil quando o servidor estava parado).
     * Segue as mesmas regras: só emite o que já passou do prazo de 1 hora após o fim.
     */
    @PostMapping("/certificados/emitir-pendentes")
    public EmissaoCertificadosResponse emitirPendentes() {
        return certificadoService.emitirPendentes();
    }
}
