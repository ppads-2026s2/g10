package br.edu.mackenzie.auditoriointeligente.notification.services.email;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envia o e-mail só depois que a transação foi confirmada no banco, e em segundo plano
 * (@Async), para não atrasar a resposta de quem cancelou/se inscreveu.
 */
@Component
public class EnvioDeEmailListener {

    private final EmailService emailService;

    public EnvioDeEmailListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void aoSolicitarEmail(EmailSolicitado email) {
        emailService.enviar(email);
    }
}
