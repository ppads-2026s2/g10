package br.edu.mackenzie.auditoriointeligente.event.dtos;

import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.StatusEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;

import java.util.List;

public record EspacoResponse(
        Long id,
        String nome,
        TipoEspaco tipo,
        Long predioId,
        String predioNome,
        Integer capacidade,
        List<String> recursos,
        String plataformaOnline,
        String linkOnline,
        StatusEspaco status,
        String statusExibicao,
        String observacao
) {
    public static EspacoResponse de(Espaco espaco, String statusExibicao) {
        return new EspacoResponse(
                espaco.getId(),
                espaco.getNome(),
                espaco.getTipo(),
                espaco.getPredio() != null ? espaco.getPredio().getId() : null,
                espaco.getPredio() != null ? espaco.getPredio().getNome() : null,
                espaco.getCapacidade(),
                espaco.getRecursos(),
                espaco.getPlataformaOnline(),
                espaco.getLinkOnline(),
                espaco.getStatus(),
                statusExibicao,
                espaco.getObservacao()
        );
    }
}
