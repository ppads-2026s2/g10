package br.edu.mackenzie.auditoriointeligente.registration.controllers;

import br.edu.mackenzie.auditoriointeligente.registration.dtos.CheckinResponse;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.InscricaoRequest;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.InscricaoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.MinhaInscricaoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.registration.services.PainelInscricoesService;
import br.edu.mackenzie.auditoriointeligente.registration.services.PresencaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Inscrição e cancelamento pelo próprio participante, e a área "Minhas inscrições". */
@RestController
@RequestMapping("/api/inscricoes")
public class InscricaoController {

    private final InscricaoService inscricaoService;
    private final PainelInscricoesService painelService;
    private final PresencaService presencaService;

    public InscricaoController(InscricaoService inscricaoService, PainelInscricoesService painelService,
                               PresencaService presencaService) {
        this.inscricaoService = inscricaoService;
        this.painelService = painelService;
        this.presencaService = presencaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InscricaoResponse inscrever(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid InscricaoRequest request) {
        Inscricao inscricao = inscricaoService.inscrever(request.sessaoId(), UsuarioLogado.id(jwt));
        Integer posicao = inscricaoService.posicaoNaFila(inscricao);
        String mensagem = inscricao.getStatus() == StatusInscricao.CONFIRMADA
                ? "Inscrição confirmada!"
                : "Sessão lotada: você entrou na fila de espera (posição " + posicao + "). "
                  + "Se abrir uma vaga, sua inscrição é confirmada automaticamente e você recebe um aviso.";
        return new InscricaoResponse(inscricao.getId(), request.sessaoId(), inscricao.getStatus(), posicao, mensagem);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        inscricaoService.cancelarPeloParticipante(id, UsuarioLogado.id(jwt));
    }

    @GetMapping("/minhas")
    public List<MinhaInscricaoResponse> minhas(@AuthenticationPrincipal Jwt jwt) {
        return painelService.minhasInscricoes(UsuarioLogado.id(jwt));
    }

    /** Código do QR Code que o aluno mostra na porta (o front gera a imagem a partir dele). */
    @GetMapping("/{id}/checkin")
    public CheckinResponse checkin(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Inscricao inscricao = presencaService.inscricaoParaCheckin(id, UsuarioLogado.id(jwt));
        return new CheckinResponse(
                inscricao.getId(),
                inscricao.getCodigoCheckin().toString(),
                inscricao.getSessao().getId(),
                inscricao.getSessao().getTitulo(),
                inscricao.getSessao().getEvento().getTitulo(),
                inscricao.getSessao().getDataInicio(),
                inscricao.getSessao().getHoraInicio(),
                inscricao.temPresenca(),
                inscricao.getPresenteEm());
    }
}
