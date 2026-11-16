package br.edu.mackenzie.auditoriointeligente.event.dtos;

import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.time.LocalTime;

public record SessaoRequest(
        @NotNull(message = "Evento é obrigatório") Long eventoId,
        @NotBlank(message = "Título da sessão é obrigatório") String titulo,
        String descricao,
        @NotNull(message = "Tipo da sessão é obrigatório") TipoSessao tipo,
        @NotNull(message = "Data de início é obrigatória") LocalDate dataInicio,
        @NotNull(message = "Hora de início é obrigatória") LocalTime horaInicio,
        @NotNull(message = "Data de fim é obrigatória") LocalDate dataFim,
        @NotNull(message = "Hora de fim é obrigatória") LocalTime horaFim,
        @NotNull(message = "Espaço é obrigatório") Long espacoId,
        String nomePalestrante,
        String nomeMonitor,
        @NotNull(message = "Vagas é obrigatório") @Positive(message = "Vagas deve ser maior que zero") Integer vagas
) {
}
