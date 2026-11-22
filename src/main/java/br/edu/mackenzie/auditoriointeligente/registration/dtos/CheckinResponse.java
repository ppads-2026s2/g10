package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * O que o aluno precisa para mostrar o QR Code na porta. O front gera a imagem do QR a partir de
 * {@code codigo} (que é o conteúdo lido pelo assistente em POST /api/assistente/presencas).
 */
public record CheckinResponse(
        Long inscricaoId,
        String codigo,
        Long sessaoId,
        String sessaoTitulo,
        String eventoTitulo,
        LocalDate dataInicio,
        LocalTime horaInicio,
        boolean presente,
        Instant presenteEm
) {
}
