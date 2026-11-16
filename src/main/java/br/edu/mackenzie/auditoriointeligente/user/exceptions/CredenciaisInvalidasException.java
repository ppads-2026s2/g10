package br.edu.mackenzie.auditoriointeligente.user.exceptions;

/** E-mail ou senha não conferem. Vira HTTP 401. */
public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException(String mensagem) {
        super(mensagem);
    }
}
