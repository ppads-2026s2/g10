package br.edu.mackenzie.auditoriointeligente.notification.services.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.HtmlUtils;

import java.util.List;
import java.util.Map;

/**
 * Envio de e-mail pela API HTTP do Brevo (https://www.brevo.com — plano grátis: 300 e-mails/dia).
 *
 * Por que API e não SMTP? O plano grátis do Render pode bloquear as portas de SMTP; uma chamada
 * HTTPS comum passa sem problema.
 *
 * Sem BREVO_API_KEY/EMAIL_REMETENTE configurados, o e-mail não é enviado: só fica registrado no
 * log. Assim o sistema roda localmente sem precisar de conta no Brevo.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String URL_BREVO = "https://api.brevo.com/v3";

    private final RestClient restClient;
    private final String apiKey;
    private final String remetente;
    private final String remetenteNome;
    private final String urlSistema;

    public EmailService(@Value("${app.email.brevo-api-key:}") String apiKey,
                        @Value("${app.email.remetente:}") String remetente,
                        @Value("${app.email.remetente-nome:Auditório Inteligente}") String remetenteNome,
                        @Value("${app.email.url-sistema:http://localhost:8080}") String urlSistema) {
        this.restClient = RestClient.create(URL_BREVO);
        this.apiKey = apiKey;
        this.remetente = remetente;
        this.remetenteNome = remetenteNome;
        this.urlSistema = urlSistema;
    }

    public boolean habilitado() {
        return StringUtils.hasText(apiKey) && StringUtils.hasText(remetente);
    }

    /** Nunca lança exceção: falha de e-mail não pode desfazer uma inscrição já confirmada. */
    public void enviar(EmailSolicitado email) {
        if (!StringUtils.hasText(email.para())) {
            return;
        }
        if (!habilitado()) {
            log.info("[e-mail desligado] Para: {} | Assunto: {} | {}", email.para(), email.assunto(), email.mensagem());
            return;
        }
        String nome = StringUtils.hasText(email.nomeDestinatario()) ? email.nomeDestinatario() : email.para();
        Map<String, Object> corpo = Map.of(
                "sender", Map.of("name", remetenteNome, "email", remetente),
                "to", List.of(Map.of("email", email.para(), "name", nome)),
                "subject", email.assunto(),
                "htmlContent", montarHtml(nome, email.assunto(), email.mensagem()));
        try {
            restClient.post()
                    .uri("/smtp/email")
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(corpo)
                    .retrieve()
                    .toBodilessEntity();
            log.info("E-mail enviado para {}: {}", email.para(), email.assunto());
        } catch (RestClientException e) {
            log.warn("Falha ao enviar e-mail para {} ({}): {}", email.para(), email.assunto(), e.getMessage());
        }
    }

    private String montarHtml(String nome, String assunto, String mensagem) {
        return "<div style=\"font-family:Arial,sans-serif;font-size:15px;color:#1f2430;max-width:560px\">"
                + "<h2 style=\"color:#4f46e5\">" + HtmlUtils.htmlEscape(assunto) + "</h2>"
                + "<p>Olá, " + HtmlUtils.htmlEscape(nome) + "!</p>"
                + "<p>" + HtmlUtils.htmlEscape(mensagem).replace("\n", "<br>") + "</p>"
                + "<p><a href=\"" + HtmlUtils.htmlEscape(urlSistema) + "\">Abrir o Auditório Inteligente</a></p>"
                + "<p style=\"color:#6b7280;font-size:12px\">Mensagem automática — não é preciso responder.</p>"
                + "</div>";
    }
}
