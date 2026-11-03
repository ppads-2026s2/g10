package br.edu.mackenzie.auditoriointeligente.service.exception;

/** O usuário está logado, mas não pode fazer isso (ex.: cancelar a inscrição de outra pessoa). Vira HTTP 403. */
public class AcessoNegadoException extends RuntimeException {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
