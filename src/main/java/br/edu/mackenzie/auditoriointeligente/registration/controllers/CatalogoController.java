package br.edu.mackenzie.auditoriointeligente.registration.controllers;

import br.edu.mackenzie.auditoriointeligente.registration.dtos.CatalogoEventoResponse;
import br.edu.mackenzie.auditoriointeligente.registration.dtos.CatalogoSessaoResponse;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.security.UsuarioLogado;
import br.edu.mackenzie.auditoriointeligente.registration.services.CatalogoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Catálogo de eventos e sessões abertos para inscrição (qualquer usuário logado). */
@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/eventos")
    public List<CatalogoEventoResponse> eventos() {
        return catalogoService.listarEventos();
    }

    /**
     * Exemplo: /api/catalogo/sessoes?eventoId=3&amp;tipo=PALESTRA&amp;dataDe=2026-11-10&amp;texto=java&amp;somenteComVagas=true
     */
    @GetMapping("/sessoes")
    public List<CatalogoSessaoResponse> sessoes(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Long eventoId,
            @RequestParam(required = false) TipoSessao tipo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte,
            @RequestParam(required = false) TipoEspaco tipoEspaco,
            @RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "false") boolean somenteComVagas) {
        CatalogoService.Filtro filtro = new CatalogoService.Filtro(
                eventoId, tipo, dataDe, dataAte, tipoEspaco, texto, somenteComVagas);
        return catalogoService.buscarSessoes(filtro, UsuarioLogado.id(jwt));
    }
}
