package br.edu.mackenzie.auditoriointeligente.security;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

/**
 * Só liga o login Microsoft quando MICROSOFT_CLIENT_ID estiver definido. Assim o sistema
 * continua subindo normalmente (com login por senha) em quem ainda não registrou o app no Azure.
 */
public class MicrosoftLoginConfigurado implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        return StringUtils.hasText(context.getEnvironment().getProperty("app.microsoft.client-id"));
    }
}
