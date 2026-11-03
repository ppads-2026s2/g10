package br.edu.mackenzie.auditoriointeligente.dto;

import br.edu.mackenzie.auditoriointeligente.model.StatusInscricao;

import java.time.Instant;

/** Linha da lista de inscritos (visão do organizador). */
public record InscricaoGestaoResponse(
        Long inscricaoId,
        Long sessaoId,
        String sessaoTitulo,
        String nome,
        String email,
        boolean temConta,
        StatusInscricao status,
        boolean extra,
        Integer posicaoFila,
        Instant criadaEm,
        Instant confirmadaEm,
        Instant canceladaEm,
        String registradaPor
) {
}
