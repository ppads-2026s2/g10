package br.edu.mackenzie.auditoriointeligente.registration.repositories;

import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    long countBySessaoIdAndStatus(Long sessaoId, StatusInscricao status);

    boolean existsBySessaoIdAndStatusIn(Long sessaoId, Collection<StatusInscricao> status);

    /** Fila de espera na ordem de chegada (RN05). */
    List<Inscricao> findBySessaoIdAndStatusOrderByCriadaEmAscIdAsc(Long sessaoId, StatusInscricao status);

    List<Inscricao> findBySessaoIdOrderByCriadaEmAscIdAsc(Long sessaoId);

    List<Inscricao> findBySessaoEventoIdOrderByCriadaEmAscIdAsc(Long eventoId);

    List<Inscricao> findBySessaoEventoIdAndStatusIn(Long eventoId, Collection<StatusInscricao> status);

    Optional<Inscricao> findFirstBySessaoIdAndUsuarioIdAndStatusIn(
            Long sessaoId, Long usuarioId, Collection<StatusInscricao> status);

    // Exclusão de usuário: histórico que impede apagar a conta.
    boolean existsByUsuarioIdAndPresenteEmIsNotNull(Long usuarioId);

    boolean existsByRegistradaPorId(Long usuarioId);

    boolean existsByPresencaRegistradaPorId(Long usuarioId);

    /** Leitura do QR Code: localiza a inscrição pelo código de check-in. */
    Optional<Inscricao> findByCodigoCheckin(UUID codigoCheckin);

    /** Só o id da sessão a partir do código do QR — para travar a sessão antes de carregar a inscrição. */
    @Query("select i.sessao.id from Inscricao i where i.codigoCheckin = :codigo")
    Optional<Long> findSessaoIdPorCodigoCheckin(@Param("codigo") UUID codigo);

    /** Inscrições com presença de uma pessoa nas sessões de um evento (certificado do evento). */
    @Query("select i from Inscricao i where i.usuario.id = :usuarioId and i.sessao.evento.id = :eventoId "
            + "and i.status = :status and i.presenteEm is not null")
    List<Inscricao> findComPresencaDoUsuarioNoEvento(@Param("usuarioId") Long usuarioId,
                                                     @Param("eventoId") Long eventoId,
                                                     @Param("status") StatusInscricao status);

    /** Quantas presenças cada sessão tem. Cada linha: [sessaoId (Long), quantidade (Long)]. */
    @Query("select i.sessao.id, count(i) from Inscricao i "
            + "where i.sessao.id in :sessaoIds and i.presenteEm is not null group by i.sessao.id")
    List<Object[]> contarPresentesPorSessao(@Param("sessaoIds") Collection<Long> sessaoIds);

    List<Inscricao> findByUsuarioIdOrderByCriadaEmDesc(Long usuarioId);

    /** Inscrições ativas da pessoa, para checar conflito de horário com uma nova inscrição. */
    List<Inscricao> findByUsuarioIdAndStatusIn(Long usuarioId, Collection<StatusInscricao> status);

    List<Inscricao> findByUsuarioIdAndSessaoIdInAndStatusIn(
            Long usuarioId, Collection<Long> sessaoIds, Collection<StatusInscricao> status);

    /** Só o id da sessão — usado para travar a sessão ANTES de carregar a inscrição. */
    @Query("select i.sessao.id from Inscricao i where i.id = :inscricaoId")
    Optional<Long> findSessaoIdDaInscricao(@Param("inscricaoId") Long inscricaoId);

    /** Quantas pessoas estão na frente nesta fila (para mostrar "você é o 3º da fila"). */
    @Query("select count(i) from Inscricao i where i.sessao.id = :sessaoId and i.status = :status "
            + "and (i.criadaEm < :criadaEm or (i.criadaEm = :criadaEm and i.id < :id))")
    long contarNaFrente(@Param("sessaoId") Long sessaoId,
                        @Param("status") StatusInscricao status,
                        @Param("criadaEm") Instant criadaEm,
                        @Param("id") Long id);

    /**
     * Totais agrupados por sessão, status e "extra", para o catálogo e o dashboard.
     * Cada linha: [sessaoId (Long), status (StatusInscricao), extra (Boolean), quantidade (Long)].
     */
    @Query("select i.sessao.id, i.status, i.extra, count(i) from Inscricao i "
            + "where i.sessao.id in :sessaoIds group by i.sessao.id, i.status, i.extra")
    List<Object[]> contarPorSessao(@Param("sessaoIds") Collection<Long> sessaoIds);
}
