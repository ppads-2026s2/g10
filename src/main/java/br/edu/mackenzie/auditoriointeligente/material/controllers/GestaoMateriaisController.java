package br.edu.mackenzie.auditoriointeligente.material.controllers;

import br.edu.mackenzie.auditoriointeligente.material.dtos.MaterialResponse;
import br.edu.mackenzie.auditoriointeligente.material.services.MaterialService;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Envio e exclusão de materiais (rotas /api/gestao/** são só do ORGANIZADOR). */
@RestController
@RequestMapping("/api/gestao")
public class GestaoMateriaisController {

    private final MaterialService materialService;

    public GestaoMateriaisController(MaterialService materialService) {
        this.materialService = materialService;
    }

    /** multipart/form-data com o campo "arquivo" e, opcional, "titulo". */
    @PostMapping(path = "/sessoes/{sessaoId}/materiais", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse enviar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long sessaoId,
                                   @RequestPart("arquivo") MultipartFile arquivo,
                                   @RequestParam(value = "titulo", required = false) String titulo) {
        byte[] conteudo;
        try {
            conteudo = arquivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler o arquivo enviado.", e);
        }
        return MaterialResponse.de(materialService.enviar(sessaoId, titulo, arquivo.getOriginalFilename(),
                arquivo.getContentType(), conteudo, UsuarioLogado.id(jwt)));
    }

    @DeleteMapping("/materiais/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        materialService.excluir(id);
    }
}
