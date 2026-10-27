package br.edu.mackenzie.auditoriointeligente.repository;

import br.edu.mackenzie.auditoriointeligente.model.Sessaoinscricao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface SessaoRepositoryinscricao extends JpaRepository<Sessaoinscricao, Long> {
    List<Sessaoinscricao> findByTituloContainingIgnoreCase(String titulo);
    List<Sessaoinscricao> findByDataInicioAfter(LocalDateTime data);
}