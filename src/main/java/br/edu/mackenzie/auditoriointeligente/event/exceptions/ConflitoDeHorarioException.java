package br.edu.mackenzie.auditoriointeligente.event.exceptions;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;

/**
 * Lançada quando uma nova sessão sobrepõe outra já existente no mesmo espaço.
 * O controller deve traduzir isso para HTTP 409 (Conflict).
 */
public class ConflitoDeHorarioException extends RuntimeException {

    private final Sessao sessaoConflitante;

    public ConflitoDeHorarioException(Sessao sessaoConflitante) {
        super("O espaço '" + sessaoConflitante.getEspaco().getNome()
                + "' já possui a sessão '" + sessaoConflitante.getTitulo()
                + "' agendada de " + sessaoConflitante.getPeriodoInicio()
                + " até " + sessaoConflitante.getPeriodoFim()
                + ", que conflita com o período informado.");
        this.sessaoConflitante = sessaoConflitante;
    }

    public Sessao getSessaoConflitante() {
        return sessaoConflitante;
    }
}
