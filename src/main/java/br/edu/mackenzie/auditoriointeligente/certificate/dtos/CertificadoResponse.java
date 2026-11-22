package br.edu.mackenzie.auditoriointeligente.certificate.dtos;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;

import java.time.Instant;
import java.time.LocalDate;

/** Certificado na lista "Meus certificados" e na lista do organizador. */
public record CertificadoResponse(
        Long id,
        TipoCertificado tipo,
        String codigo,
        String nomeParticipante,
        String emailParticipante,
        Long eventoId,
        String tituloEvento,
        Long sessaoId,
        String tituloSessao,
        String tipoSessao,
        LocalDate dataInicio,
        LocalDate dataFim,
        int cargaHorariaMinutos,
        Instant emitidoEm,
        boolean revogado,
        Instant revogadoEm,
        String motivoRevogacao,
        String urlPdf,
        String urlVerificacao
) {

    public static CertificadoResponse de(Certificado c, String urlVerificacao) {
        return new CertificadoResponse(
                c.getId(), c.getTipo(), c.getCodigo(), c.getNomeParticipante(), c.getEmailParticipante(),
                c.getEvento().getId(), c.getTituloEvento(),
                c.getSessao() != null ? c.getSessao().getId() : null, c.getTituloSessao(), c.getTipoSessao(),
                c.getDataInicio(), c.getDataFim(), c.getCargaHorariaMinutos(), c.getEmitidoEm(),
                c.isRevogado(), c.getRevogadoEm(), c.getMotivoRevogacao(),
                "/api/certificados/" + c.getId() + "/pdf", urlVerificacao);
    }
}
