package br.edu.mackenzie.auditoriointeligente.notification.services.email;

/**
 * Pedido de envio de e-mail. É publicado dentro da transação e só é enviado DEPOIS do commit
 * (ver EnvioDeEmailListener): se a operação der erro e for desfeita, ninguém recebe e-mail
 * de algo que não aconteceu.
 */
public record EmailSolicitado(String para, String nomeDestinatario, String assunto, String mensagem) {
}
