package br.edu.mackenzie.auditoriointeligente.event.dtos;

import br.edu.mackenzie.auditoriointeligente.event.entities.Campus;

public record CampusResponse(Long id, String nome, String cidade, boolean ativo) {

    public static CampusResponse de(Campus campus) {
        return new CampusResponse(campus.getId(), campus.getNome(), campus.getCidade(), campus.isAtivo());
    }
}
