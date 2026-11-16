package br.edu.mackenzie.auditoriointeligente.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Relógio único do sistema. As regras de inscrição usam este Clock (e não LocalDateTime.now()
 * solto) para que os testes consigam simular "a sessão já começou" ou "ainda não começou".
 *
 * O fuso padrão da aplicação é fixado em America/Sao_Paulo no main
 * (ver AuditorioInteligenteApplication) — o servidor do Render roda em UTC.
 */
@Configuration
public class TempoConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
