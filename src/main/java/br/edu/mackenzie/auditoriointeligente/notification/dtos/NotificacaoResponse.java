package br.edu.mackenzie.auditoriointeligente.notification.dtos;

import br.edu.mackenzie.auditoriointeligente.notification.entities.Notificacao;

import java.time.Instant;

public record NotificacaoResponse(Long id, String titulo, String mensagem, boolean lida, Instant criadaEm) {

    public static NotificacaoResponse de(Notificacao notificacao) {
        return new NotificacaoResponse(notificacao.getId(), notificacao.getTitulo(), notificacao.getMensagem(),
                notificacao.isLida(), notificacao.getCriadaEm());
    }
}
