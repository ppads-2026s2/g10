package br.edu.mackenzie.auditoriointeligente.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Permite enviar e-mails em segundo plano, sem atrasar a resposta da inscrição/cancelamento. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
