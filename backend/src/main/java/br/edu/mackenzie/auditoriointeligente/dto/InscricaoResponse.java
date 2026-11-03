package br.edu.mackenzie.auditoriointeligente.dto;

import br.edu.mackenzie.auditoriointeligente.model.StatusInscricao;

/** Resposta de "Inscrever": diz se ficou confirmada ou na fila (e em que posição). */
public record InscricaoResponse(
        Long inscricaoId,
        Long sessaoId,
        StatusInscricao status,
        Integer posicaoFila,
        String mensagem
) {
}
