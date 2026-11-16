package br.edu.mackenzie.auditoriointeligente.event.dtos;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;

import java.time.LocalDate;
import java.time.LocalTime;

public record SessaoResponse(
        Long id,
        Long eventoId,
        String titulo,
        String descricao,
        TipoSessao tipo,
        LocalDate dataInicio,
        LocalTime horaInicio,
        LocalDate dataFim,
        LocalTime horaFim,
        Long espacoId,
        String espacoNome,
        String nomePalestrante,
        String nomeMonitor,
        Integer vagas
) {
    public static SessaoResponse de(Sessao sessao) {
        return new SessaoResponse(
                sessao.getId(),
                sessao.getEvento().getId(),
                sessao.getTitulo(),
                sessao.getDescricao(),
                sessao.getTipo(),
                sessao.getDataInicio(),
                sessao.getHoraInicio(),
                sessao.getDataFim(),
                sessao.getHoraFim(),
                sessao.getEspaco() != null ? sessao.getEspaco().getId() : null,
                sessao.getEspaco() != null ? sessao.getEspaco().getNome() : null,
                sessao.getNomePalestrante(),
                sessao.getNomeMonitor(),
                sessao.getVagas()
        );
    }
}
