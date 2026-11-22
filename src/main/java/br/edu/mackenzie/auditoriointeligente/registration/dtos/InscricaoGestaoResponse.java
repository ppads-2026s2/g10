package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;

import java.time.Instant;

/** Linha da lista de inscritos (visão do organizador) e da lista de chamada (assistente). */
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
        String registradaPor,
        boolean presente,
        Instant presenteEm,
        String presencaRegistradaPor
) {

    public static InscricaoGestaoResponse de(Inscricao inscricao, Integer posicaoFila) {
        return new InscricaoGestaoResponse(
                inscricao.getId(),
                inscricao.getSessao().getId(),
                inscricao.getSessao().getTitulo(),
                inscricao.getNomeParticipante(),
                inscricao.getEmailParticipante(),
                inscricao.getUsuario() != null,
                inscricao.getStatus(),
                inscricao.isExtra(),
                posicaoFila,
                inscricao.getCriadaEm(),
                inscricao.getConfirmadaEm(),
                inscricao.getCanceladaEm(),
                inscricao.getRegistradaPor() != null ? inscricao.getRegistradaPor().getNome() : null,
                inscricao.temPresenca(),
                inscricao.getPresenteEm(),
                inscricao.getPresencaRegistradaPor() != null ? inscricao.getPresencaRegistradaPor().getNome() : null);
    }
}
