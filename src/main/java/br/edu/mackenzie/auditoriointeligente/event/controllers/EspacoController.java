package br.edu.mackenzie.auditoriointeligente.event.controllers;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.edu.mackenzie.auditoriointeligente.event.dtos.EspacoRequest;
import br.edu.mackenzie.auditoriointeligente.event.dtos.EspacoResponse;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import br.edu.mackenzie.auditoriointeligente.event.services.EspacoService;
import br.edu.mackenzie.auditoriointeligente.event.services.PredioService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/espacos")
public class EspacoController {

    private final EspacoService espacoService;
    private final PredioService predioService;

    public EspacoController(EspacoService espacoService, PredioService predioService) {
        this.espacoService = espacoService;
        this.predioService = predioService;
    }

    @GetMapping
    public List<EspacoResponse> listar() {
        LocalDateTime agora = LocalDateTime.now();
        return espacoService.listarTodos().stream()
                .map(espaco -> EspacoResponse.de(espaco, espacoService.calcularStatusExibicao(espaco, agora)))
                .toList();
    }

    @GetMapping("/{id}")
    public EspacoResponse buscar(@PathVariable Long id) {
        Espaco espaco = espacoService.buscarPorId(id);
        String status = espacoService.calcularStatusExibicao(espaco, LocalDateTime.now());
        return EspacoResponse.de(espaco, status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EspacoResponse criar(@RequestBody @Valid EspacoRequest request) {
        Espaco espaco = montarEspaco(request);
        Espaco salvo = espacoService.criar(espaco);
        return EspacoResponse.de(salvo, espacoService.calcularStatusExibicao(salvo, LocalDateTime.now()));
    }

    @PutMapping("/{id}")
    public EspacoResponse atualizar(@PathVariable Long id, @RequestBody @Valid EspacoRequest request) {
        Espaco dados = montarEspaco(request);
        Espaco atualizado = espacoService.atualizar(id, dados);
        return EspacoResponse.de(atualizado, espacoService.calcularStatusExibicao(atualizado, LocalDateTime.now()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        espacoService.excluir(id);
    }

    private Espaco montarEspaco(EspacoRequest request) {
        Espaco espaco = new Espaco(request.nome(), request.tipo());
        if (request.predioId() != null) {
            Predio predio = predioService.buscarPorId(request.predioId());
            espaco.setPredio(predio);
        }
        espaco.setCapacidade(request.capacidade());
        espaco.setRecursos(request.recursos());
        espaco.setPlataformaOnline(request.plataformaOnline());
        espaco.setLinkOnline(request.linkOnline());
        if (request.status() != null) {
            espaco.setStatus(request.status());
        }
        espaco.setObservacao(request.observacao());
        return espaco;
    }
}