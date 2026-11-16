package br.edu.mackenzie.auditoriointeligente.registration.controllers;

import br.edu.mackenzie.auditoriointeligente.registration.dtos.AssistenteSessaoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.ExtraRequest;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.InscricaoGestaoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.registration.services.PainelInscricoesService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Porta do evento: o assistente registra "extras" quando sobra vaga. ASSISTENTE ou ORGANIZADOR. */
@RestController
@RequestMapping("/api/assistente")
public class AssistenteController {

    private final PainelInscricoesService painelService;
    private final InscricaoService inscricaoService;

    public AssistenteController(PainelInscricoesService painelService, InscricaoService inscricaoService) {
        this.painelService = painelService;
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/sessoes")
    public List<AssistenteSessaoResponse> sessoesDoDia() {
        return painelService.sessoesDoDia();
    }

    @PostMapping("/sessoes/{sessaoId}/extras")
    @ResponseStatus(HttpStatus.CREATED)
    public InscricaoGestaoResponse registrarExtra(@AuthenticationPrincipal Jwt jwt, @PathVariable Long sessaoId,
                                                  @RequestBody @Valid ExtraRequest request) {
        Inscricao inscricao = inscricaoService.registrarExtra(
                sessaoId, request.email(), request.nome(), UsuarioLogado.id(jwt));
        return new InscricaoGestaoResponse(
                inscricao.getId(), sessaoId, inscricao.getSessao().getTitulo(),
                inscricao.getNomeParticipante(), inscricao.getEmailParticipante(), inscricao.getUsuario() != null,
                inscricao.getStatus(), inscricao.isExtra(), null,
                inscricao.getCriadaEm(), inscricao.getConfirmadaEm(), inscricao.getCanceladaEm(),
                inscricao.getRegistradaPor() != null ? inscricao.getRegistradaPor().getNome() : null);
    }
}
