package br.edu.mackenzie.auditoriointeligente.certificate.repositories;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CertificadoRepository extends JpaRepository<Certificado, Long> {

    Optional<Certificado> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    List<Certificado> findByUsuarioIdOrderByEmitidoEmDesc(Long usuarioId);

    List<Certificado> findByEventoIdOrderByTipoAscNomeParticipanteAsc(Long eventoId);

    boolean existsByUsuarioId(Long usuarioId);

    boolean existsByRevogadoPorId(Long usuarioId);

    /** Já existe certificado (mesmo revogado) para a inscrição? Revogado não é reemitido. */
    boolean existsByInscricaoId(Long inscricaoId);

    boolean existsByInscricaoIdAndRevogadoEmIsNull(Long inscricaoId);

    boolean existsByTipoAndEventoIdAndUsuarioId(TipoCertificado tipo, Long eventoId, Long usuarioId);

    boolean existsByTipoAndEventoIdAndUsuarioIdAndRevogadoEmIsNull(TipoCertificado tipo, Long eventoId, Long usuarioId);

    /**
     * Inscrições que já podem receber o certificado da sessão: presença registrada, inscrição
     * confirmada, evento não cancelado, sessão encerrada até {@code limite} (fim + atraso de
     * emissão) e ainda sem certificado.
     */
    @Query(value = """
            select i.id
              from inscricao i
              join sessao s on s.id = i.sessao_id
              join evento e on e.id = s.evento_id
             where i.presente_em is not null
               and i.status = 'CONFIRMADA'
               and i.usuario_id is not null
               and e.status <> 'CANCELADO'
               and (s.data_fim + s.hora_fim) <= :limite
               and not exists (select 1 from certificado c where c.inscricao_id = i.id)
             order by i.id
            """, nativeQuery = true)
    List<Long> inscricoesAguardandoCertificado(@Param("limite") LocalDateTime limite);

    /**
     * Pessoas que já podem receber o certificado do evento: presença em TODAS as sessões do evento,
     * evento com pelo menos {@code minimoSessoes} sessões, a última sessão encerrada até
     * {@code limite} e ainda sem certificado de evento.
     * Cada linha: [eventoId (Number), usuarioId (Number)].
     */
    @Query(value = """
            select s.evento_id, i.usuario_id
              from inscricao i
              join sessao s on s.id = i.sessao_id
              join evento e on e.id = s.evento_id
             where i.presente_em is not null
               and i.status = 'CONFIRMADA'
               and i.usuario_id is not null
               and e.status <> 'CANCELADO'
             group by s.evento_id, i.usuario_id
            having count(distinct s.id) = (select count(*) from sessao t where t.evento_id = s.evento_id)
               and count(distinct s.id) >= :minimoSessoes
               and (select max(t.data_fim + t.hora_fim) from sessao t where t.evento_id = s.evento_id) <= :limite
               and not exists (select 1 from certificado c
                                where c.tipo = 'EVENTO' and c.evento_id = s.evento_id and c.usuario_id = i.usuario_id)
             order by s.evento_id, i.usuario_id
            """, nativeQuery = true)
    List<Object[]> participantesAguardandoCertificadoDeEvento(@Param("limite") LocalDateTime limite,
                                                              @Param("minimoSessoes") int minimoSessoes);
}
