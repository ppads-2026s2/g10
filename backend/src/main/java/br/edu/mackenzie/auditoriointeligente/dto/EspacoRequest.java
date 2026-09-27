package br.edu.mackenzie.auditoriointeligente.dto;

import br.edu.mackenzie.auditoriointeligente.model.StatusEspaco;
import br.edu.mackenzie.auditoriointeligente.model.TipoEspaco;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record EspacoRequest(
        @NotBlank(message = "Nome do espaço é obrigatório") String nome,
        @NotNull(message = "Tipo do espaço é obrigatório") TipoEspaco tipo,
        Long predioId,
        Integer capacidade,
        List<String> recursos,
        String plataformaOnline,
        String linkOnline,
        StatusEspaco status,
        String observacao
) {
}
