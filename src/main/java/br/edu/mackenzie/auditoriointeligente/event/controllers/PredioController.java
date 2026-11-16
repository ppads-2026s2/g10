package br.edu.mackenzie.auditoriointeligente.event.controllers;

import br.edu.mackenzie.auditoriointeligente.event.dtos.PredioRequest;
import br.edu.mackenzie.auditoriointeligente.event.dtos.PredioResponse;
import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import br.edu.mackenzie.auditoriointeligente.event.services.PredioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/predios")
public class PredioController {

    private final PredioService predioService;

    public PredioController(PredioService predioService) {
        this.predioService = predioService;
    }

    @GetMapping
    public List<PredioResponse> listar(@RequestParam(required = false) Long campusId) {
        List<Predio> predios = campusId != null
                ? predioService.listarPorCampus(campusId)
                : predioService.listarTodos();
        return predios.stream().map(PredioResponse::de).toList();
    }

    @GetMapping("/{id}")
    public PredioResponse buscar(@PathVariable Long id) {
        return PredioResponse.de(predioService.buscarPorId(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PredioResponse criar(@RequestBody @Valid PredioRequest request) {
        Predio predio = new Predio(null, request.nome());
        if (request.ativo() != null) {
            predio.setAtivo(request.ativo());
        }
        return PredioResponse.de(predioService.criar(request.campusId(), predio));
    }

    @PutMapping("/{id}")
    public PredioResponse atualizar(@PathVariable Long id, @RequestBody @Valid PredioRequest request) {
        Predio dados = new Predio(null, request.nome());
        dados.setAtivo(request.ativo() == null || request.ativo());
        return PredioResponse.de(predioService.atualizar(id, dados));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        predioService.excluir(id);
    }
}
