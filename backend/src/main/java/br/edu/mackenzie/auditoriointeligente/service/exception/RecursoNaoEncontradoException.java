package br.edu.mackenzie.auditoriointeligente.service.exception;

/**
 * Lançada quando um recurso buscado por id não existe.
 * O controller deve traduzir isso para HTTP 404 (Not Found).
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
