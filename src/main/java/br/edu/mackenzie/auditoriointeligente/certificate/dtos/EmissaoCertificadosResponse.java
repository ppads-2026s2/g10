package br.edu.mackenzie.auditoriointeligente.certificate.dtos;

/** Resultado de uma rodada de emissão (automática ou pedida pelo organizador). */
public record EmissaoCertificadosResponse(
        int certificadosDeSessao,
        int certificadosDeEvento,
        int falhas
) {
}
