package br.edu.mackenzie.auditoriointeligente.service.exception;

/** E-mail ou senha não conferem. Vira HTTP 401. */
public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException(String mensagem) {
        super(mensagem);
    }
}
