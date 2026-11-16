package br.edu.mackenzie.auditoriointeligente.event.controllers;

import br.edu.mackenzie.auditoriointeligente.event.dtos.CampusRequest;
import br.edu.mackenzie.auditoriointeligente.event.dtos.CampusResponse;
import br.edu.mackenzie.auditoriointeligente.event.entities.Campus;
import br.edu.mackenzie.auditoriointeligente.event.services.CampusService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/campi")
public class CampusController {

    private final CampusService campusService;

    public CampusController(CampusService campusService) {
        this.campusService = campusService;
    }

    @GetMapping
    public List<CampusResponse> listar() {
        return campusService.listarTodos().stream().map(CampusResponse::de).toList();
    }

    @GetMapping("/{id}")
    public CampusResponse buscar(@PathVariable Long id) {
        return CampusResponse.de(campusService.buscarPorId(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampusResponse criar(@RequestBody @Valid CampusRequest request) {
        Campus campus = new Campus(request.nome(), request.cidade());
        if (request.ativo() != null) {
            campus.setAtivo(request.ativo());
        }
        return CampusResponse.de(campusService.criar(campus));
    }

    @PutMapping("/{id}")
    public CampusResponse atualizar(@PathVariable Long id, @RequestBody @Valid CampusRequest request) {
        Campus dados = new Campus(request.nome(), request.cidade());
        dados.setAtivo(request.ativo() == null || request.ativo());
        return CampusResponse.de(campusService.atualizar(id, dados));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        campusService.excluir(id);
    }
}
