package br.edu.mackenzie.auditoriointeligente.event.dtos;

import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;

public record PredioResponse(Long id, Long campusId, String campusNome, String nome, boolean ativo) {

    public static PredioResponse de(Predio predio) {
        return new PredioResponse(
                predio.getId(),
                predio.getCampus().getId(),
                predio.getCampus().getNome(),
                predio.getNome(),
                predio.isAtivo()
        );
    }
}
