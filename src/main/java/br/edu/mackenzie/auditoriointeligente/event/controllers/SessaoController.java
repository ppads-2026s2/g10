package br.edu.mackenzie.auditoriointeligente.event.controllers;

import br.edu.mackenzie.auditoriointeligente.event.dtos.SessaoRequest;
import br.edu.mackenzie.auditoriointeligente.event.dtos.SessaoResponse;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.services.EspacoService;
import br.edu.mackenzie.auditoriointeligente.event.services.EventoService;
import br.edu.mackenzie.auditoriointeligente.event.services.SessaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sessoes")
public class SessaoController {

    private final SessaoService sessaoService;
    private final EventoService eventoService;
    private final EspacoService espacoService;

    public SessaoController(SessaoService sessaoService, EventoService eventoService, EspacoService espacoService) {
        this.sessaoService = sessaoService;
        this.eventoService = eventoService;
        this.espacoService = espacoService;
    }

    @GetMapping
    public List<SessaoResponse> listarPorEvento(@RequestParam Long eventoId) {
        return sessaoService.listarPorEvento(eventoId).stream().map(SessaoResponse::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessaoResponse criar(@RequestBody @Valid SessaoRequest request) {
        Sessao sessao = montarSessao(request);
        return SessaoResponse.de(sessaoService.criar(sessao));
    }

    @PutMapping("/{id}")
    public SessaoResponse atualizar(@PathVariable Long id, @RequestBody @Valid SessaoRequest request) {
        Sessao dados = montarSessao(request);
        return SessaoResponse.de(sessaoService.atualizar(id, dados));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        sessaoService.excluir(id);
    }

    private Sessao montarSessao(SessaoRequest request) {
        Evento evento = eventoService.buscarPorId(request.eventoId());
        Espaco espaco = espacoService.buscarPorId(request.espacoId());
        Sessao sessao = new Sessao(
                evento,
                request.titulo(),
                request.tipo(),
                request.dataInicio(),
                request.horaInicio(),
                request.dataFim(),
                request.horaFim(),
                espaco,
                request.vagas()
        );
        sessao.setDescricao(request.descricao());
        sessao.setNomePalestrante(request.nomePalestrante());
        sessao.setNomeMonitor(request.nomeMonitor());
        return sessao;
    }
}
