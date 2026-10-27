package br.edu.mackenzie.auditoriointeligente.service.exception;

/**
 * Lançada quando uma operação viola uma regra de negócio (ex: excluir campus com
 * prédio vinculado, excluir evento com sessão já iniciada, etc).
 * O controller deve traduzir isso para HTTP 409 (Conflict) ou 422 (Unprocessable Entity).
 */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
