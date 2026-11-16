package br.edu.mackenzie.auditoriointeligente.event.controllers;

import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import br.edu.mackenzie.auditoriointeligente.event.services.PredioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/predios")
public class PredioController {

    private PredioService predioService;

    public PredioController(PredioService predioService) {
        this.predioService = predioService;
    }

    @GetMapping()
    public List<Predio> listPredios() {
        return predioService.listarPredios();
    }

}
