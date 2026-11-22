package br.edu.mackenzie.auditoriointeligente.registration.controllers;

import br.edu.mackenzie.auditoriointeligente.registration.dtos.AssistenteSessaoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.ExtraRequest;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.InscricaoGestaoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.PresencaRequest;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.registration.services.PainelInscricoesService;
import br.edu.mackenzie.auditoriointeligente.registration.services.PresencaService;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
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

/**
 * Porta do evento (ASSISTENTE ou ORGANIZADOR): presença pelo QR Code ou pela lista de chamada,
 * e registro de "extras" quando sobra vaga.
 */
@RestController
@RequestMapping("/api/assistente")
public class AssistenteController {

    private final PainelInscricoesService painelService;
    private final InscricaoService inscricaoService;
    private final PresencaService presencaService;

    public AssistenteController(PainelInscricoesService painelService, InscricaoService inscricaoService,
                                PresencaService presencaService) {
        this.painelService = painelService;
        this.inscricaoService = inscricaoService;
        this.presencaService = presencaService;
    }

    @GetMapping("/sessoes")
    public List<AssistenteSessaoResponse> sessoesDoDia() {
        return painelService.sessoesDoDia();
    }

    /** Extra na porta: a pessoa precisa ter conta. A presença já fica registrada. */
    @PostMapping("/sessoes/{sessaoId}/extras")
    @ResponseStatus(HttpStatus.CREATED)
    public InscricaoGestaoResponse registrarExtra(@AuthenticationPrincipal Jwt jwt, @PathVariable Long sessaoId,
                                                  @RequestBody @Valid ExtraRequest request) {
        Inscricao inscricao = inscricaoService.registrarExtra(sessaoId, request.email(), UsuarioLogado.id(jwt));
        return InscricaoGestaoResponse.de(inscricao, null);
    }

    /** Lista de chamada: inscritos confirmados da sessão, com a situação da presença de cada um. */
    @GetMapping("/sessoes/{sessaoId}/chamada")
    public List<InscricaoGestaoResponse> listaDeChamada(@PathVariable Long sessaoId) {
        return presencaService.listaDeChamada(sessaoId).stream()
                .map(inscricao -> InscricaoGestaoResponse.de(inscricao, null))
                .toList();
    }

    /** Leitura do QR Code do aluno. */
    @PostMapping("/presencas")
    public InscricaoGestaoResponse registrarPorQrCode(@AuthenticationPrincipal Jwt jwt,
                                                      @RequestBody @Valid PresencaRequest request) {
        Inscricao inscricao = presencaService.registrarPorQrCode(request.codigo(), UsuarioLogado.id(jwt));
        return InscricaoGestaoResponse.de(inscricao, null);
    }

    /** Marca a presença pela lista de chamada (plano B, quando o QR não funciona). */
    @PostMapping("/inscricoes/{inscricaoId}/presenca")
    public InscricaoGestaoResponse registrarPorChamada(@AuthenticationPrincipal Jwt jwt,
                                                       @PathVariable Long inscricaoId) {
        Inscricao inscricao = presencaService.registrarPorChamada(inscricaoId, UsuarioLogado.id(jwt));
        return InscricaoGestaoResponse.de(inscricao, null);
    }
}
