package br.edu.mackenzie.auditoriointeligente.certificate.dtos;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Resposta pública da conferência pelo código. Mostra só o necessário para quem recebeu o
 * certificado confirmar que ele é verdadeiro (sem e-mail nem dados internos).
 */
public record VerificacaoCertificadoResponse(
        String codigo,
        boolean valido,
        String situacao,
        TipoCertificado tipo,
        String nomeParticipante,
        String tituloEvento,
        String tituloSessao,
        LocalDate dataInicio,
        LocalDate dataFim,
        int cargaHorariaMinutos,
        Instant emitidoEm
) {

    public static VerificacaoCertificadoResponse de(Certificado c) {
        return new VerificacaoCertificadoResponse(
                c.getCodigo(),
                !c.isRevogado(),
                c.isRevogado() ? "Certificado revogado pela organização." : "Certificado válido.",
                c.getTipo(), c.getNomeParticipante(), c.getTituloEvento(), c.getTituloSessao(),
                c.getDataInicio(), c.getDataFim(), c.getCargaHorariaMinutos(), c.getEmitidoEm());
    }
}
