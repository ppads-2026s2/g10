package br.edu.mackenzie.auditoriointeligente.event.services;

import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import br.edu.mackenzie.auditoriointeligente.event.repositories.PredioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PredioService {

// Attributes

    private PredioRepository predioRepository;

// Constructor

    public PredioService(PredioRepository predioRepository) {
        this.predioRepository = predioRepository;
    }

// Methods

    public List<Predio> listarPredios() {
        return predioRepository.findAll();
    }

}
