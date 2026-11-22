package br.edu.mackenzie.auditoriointeligente.material.controllers;

import br.edu.mackenzie.auditoriointeligente.material.dtos.MaterialResponse;
import br.edu.mackenzie.auditoriointeligente.material.services.MaterialService;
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

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Ver e baixar materiais (qualquer usuário logado; a regra de acesso fica no MaterialService). */
@RestController
@RequestMapping("/api/materiais")
public class MaterialController {

    private final MaterialService materialService;

    public MaterialController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @GetMapping("/sessoes/{sessaoId}")
    public List<MaterialResponse> daSessao(@AuthenticationPrincipal Jwt jwt, @PathVariable Long sessaoId) {
        return materialService.listarDaSessao(sessaoId, UsuarioLogado.id(jwt), gestor(jwt)).stream()
                .map(MaterialResponse::de)
                .toList();
    }

    @GetMapping("/{id}/arquivo")
    public ResponseEntity<byte[]> arquivo(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        MaterialService.ArquivoMaterial arquivo = materialService.baixar(id, UsuarioLogado.id(jwt), gestor(jwt));
        MediaType tipo;
        try {
            tipo = MediaType.parseMediaType(arquivo.material().getTipoConteudo());
        } catch (IllegalArgumentException e) {
            tipo = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(tipo)
                // Sempre como download (nunca aberto dentro do site).
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(arquivo.material().getNomeArquivo(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(arquivo.conteudo());
    }

    private static boolean gestor(Jwt jwt) {
        return UsuarioLogado.temPapel(jwt, PapelUsuario.ORGANIZADOR) || UsuarioLogado.temPapel(jwt, PapelUsuario.ASSISTENTE);
    }
}
