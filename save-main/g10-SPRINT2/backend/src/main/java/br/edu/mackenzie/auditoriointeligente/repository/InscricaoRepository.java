package br.edu.mackenzie.auditoriointeligente.repository;

import br.edu.mackenzie.auditoriointeligente.model.Inscricao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {
    long countBySessaoIdAndStatus(Long sessaoId, Inscricao.StatusInscricao status);
    List<Inscricao> findBySessaoIdAndStatusOrderByDataInscricaoAsc(Long sessaoId, Inscricao.StatusInscricao status);
    List<Inscricao> findByUsuarioId(Long usuarioId);
    List<Inscricao> findBySessaoId(Long sessaoId);
    boolean existsByUsuarioIdAndSessaoIdAndStatusNot(Long usuarioId, Long sessaoId, Inscricao.StatusInscricao status);
}