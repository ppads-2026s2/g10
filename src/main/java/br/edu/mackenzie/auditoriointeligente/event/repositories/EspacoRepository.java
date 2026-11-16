package br.edu.mackenzie.auditoriointeligente.event.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;

public interface EspacoRepository extends JpaRepository<Espaco, Long> {
    List<Espaco> findByPredioId(Long predioId);
    Optional<Espaco> findByNomeIgnoreCaseAndPredioId(String nome, Long predioId);
    Optional<Espaco> findByNomeIgnoreCaseAndPredioIsNull(String nome);
}