package br.edu.mackenzie.auditoriointeligente.registration.controllers;

import br.edu.mackenzie.auditoriointeligente.registration.dtos.DashboardEventoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.InscricaoGestaoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.registration.services.PainelInscricoesService;
import br.edu.mackenzie.auditoriointeligente.registration.services.PresencaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Gerenciamento das inscrições por evento e por sessão. Só ORGANIZADOR (ver SecurityConfig). */
@RestController
@RequestMapping("/api/gestao")
public class GestaoInscricoesController {

    private final PainelInscricoesService painelService;
    private final InscricaoService inscricaoService;
    private final PresencaService presencaService;

    public GestaoInscricoesController(PainelInscricoesService painelService, InscricaoService inscricaoService,
                                      PresencaService presencaService) {
        this.painelService = painelService;
        this.inscricaoService = inscricaoService;
        this.presencaService = presencaService;
    }

    @GetMapping("/dashboard")
    public List<DashboardEventoResponse> dashboard() {
        return painelService.dashboard();
    }

    @GetMapping("/sessoes/{sessaoId}/inscricoes")
    public List<InscricaoGestaoResponse> inscritosDaSessao(@PathVariable Long sessaoId,
                                                           @RequestParam(required = false) StatusInscricao status) {
        return painelService.inscritosDaSessao(sessaoId, status);
    }

    @GetMapping("/eventos/{eventoId}/inscricoes")
    public List<InscricaoGestaoResponse> inscritosDoEvento(@PathVariable Long eventoId,
                                                           @RequestParam(required = false) StatusInscricao status) {
        return painelService.inscritosDoEvento(eventoId, status);
    }

    /** Cancela a inscrição de alguém (a pessoa é avisada e a fila anda, se a sessão ainda não começou). */
    @DeleteMapping("/inscricoes/{inscricaoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable Long inscricaoId) {
        inscricaoService.cancelarPelaOrganizacao(inscricaoId);
    }

    /** Desfaz uma presença marcada por engano (bloqueado se já houver certificado válido). */
    @DeleteMapping("/inscricoes/{inscricaoId}/presenca")
    public InscricaoGestaoResponse removerPresenca(@PathVariable Long inscricaoId) {
        return InscricaoGestaoResponse.de(presencaService.removerPresenca(inscricaoId), null);
    }
}
