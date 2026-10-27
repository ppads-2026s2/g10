package br.edu.mackenzie.auditoriointeligente.dto;

import br.edu.mackenzie.auditoriointeligente.model.Evento;
import br.edu.mackenzie.auditoriointeligente.model.StatusEvento;

import java.time.Instant;
import java.time.LocalDate;

public record EventoResponse(
        Long id,
        String titulo,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        StatusEvento status,
        String statusExibicao,
        String motivoCancelamento,
        Instant canceladoEm
) {
    public static EventoResponse de(Evento evento, String statusExibicao) {
        return new EventoResponse(
                evento.getId(),
                evento.getTitulo(),
                evento.getDescricao(),
                evento.getDataInicio(),
                evento.getDataFim(),
                evento.getStatus(),
                statusExibicao,
                evento.getMotivoCancelamento(),
                evento.getCanceladoEm()
        );
    }
}