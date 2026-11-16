package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;

/** Resposta de "Inscrever": diz se ficou confirmada ou na fila (e em que posição). */
public record InscricaoResponse(
        Long inscricaoId,
        Long sessaoId,
        StatusInscricao status,
        Integer posicaoFila,
        String mensagem
) {
}
