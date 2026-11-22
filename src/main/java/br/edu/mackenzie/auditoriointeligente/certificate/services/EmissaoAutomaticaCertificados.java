package br.edu.mackenzie.auditoriointeligente.certificate.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tarefa agendada que emite os certificados (a cada {@code app.certificado.intervalo-minutos},
 * padrão 5). Cada rodada emite o que já passou de 1 hora após o fim da sessão.
 *
 * O plano gratuito do Render desliga o servidor sem acesso; quando ele volta, a próxima rodada
 * emite tudo o que ficou para trás. O organizador também pode rodar a emissão na hora
 * (POST /api/gestao/certificados/emitir-pendentes).
 *
 * Desligável com {@code app.certificado.emissao-automatica=false} (ex.: nos testes).
 */
@Component
@ConditionalOnProperty(name = "app.certificado.emissao-automatica", havingValue = "true", matchIfMissing = true)
public class EmissaoAutomaticaCertificados {

    private static final Logger log = LoggerFactory.getLogger(EmissaoAutomaticaCertificados.class);

    private final CertificadoService certificadoService;

    public EmissaoAutomaticaCertificados(CertificadoService certificadoService) {
        this.certificadoService = certificadoService;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT${app.certificado.intervalo-minutos:5}M")
    public void executar() {
        try {
            certificadoService.emitirPendentes();
        } catch (RuntimeException e) {
            // Não deixa uma falha (ex.: banco fora do ar) derrubar as próximas rodadas.
            log.error("Falha na emissão automática de certificados", e);
        }
    }
}
