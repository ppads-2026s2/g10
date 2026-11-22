package br.edu.mackenzie.auditoriointeligente.certificate.controllers;

import br.edu.mackenzie.auditoriointeligente.certificate.dtos.CertificadoResponse;
import br.edu.mackenzie.auditoriointeligente.certificate.dtos.VerificacaoCertificadoResponse;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.services.CertificadoService;
import br.edu.mackenzie.auditoriointeligente.certificate.services.GeradorPdfCertificado;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Certificados do participante e conferência pública pelo código.
 * "verificar" é a única rota sem login (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/certificados")
public class CertificadoController {

    private final CertificadoService certificadoService;
    private final GeradorPdfCertificado geradorPdf;

    public CertificadoController(CertificadoService certificadoService, GeradorPdfCertificado geradorPdf) {
        this.certificadoService = certificadoService;
        this.geradorPdf = geradorPdf;
    }

    @GetMapping("/meus")
    public List<CertificadoResponse> meus(@AuthenticationPrincipal Jwt jwt) {
        return certificadoService.listarDoUsuario(UsuarioLogado.id(jwt)).stream()
                .map(c -> CertificadoResponse.de(c, geradorPdf.urlVerificacao(c.getCodigo())))
                .toList();
    }

    /** Baixa o PDF. Só o dono do certificado ou um organizador. */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Certificado certificado = certificadoService.buscarParaDownload(
                id, UsuarioLogado.id(jwt), UsuarioLogado.temPapel(jwt, PapelUsuario.ORGANIZADOR));
        byte[] pdf = certificadoService.gerarPdf(certificado);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("certificado-" + certificado.getCodigo() + ".pdf")
                        .build()
                        .toString())
                .body(pdf);
    }

    /** Conferência pública: qualquer pessoa com o código confere se o certificado é verdadeiro. */
    @GetMapping("/verificar/{codigo}")
    public VerificacaoCertificadoResponse verificar(@PathVariable String codigo) {
        return VerificacaoCertificadoResponse.de(certificadoService.verificar(codigo));
    }
}
