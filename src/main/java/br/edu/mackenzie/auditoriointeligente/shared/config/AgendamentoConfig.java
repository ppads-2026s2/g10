package br.edu.mackenzie.auditoriointeligente.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga as tarefas agendadas (@Scheduled), como a emissão automática de certificados. */
@Configuration
@EnableScheduling
public class AgendamentoConfig {
}
