package br.edu.mackenzie.auditoriointeligente.registration.entities.enums;

/**
 * A fila de espera não é uma entidade separada: é uma inscrição com status EM_ESPERA,
 * ordenada pela data de entrada (RN05).
 */
public enum StatusInscricao {
    CONFIRMADA,
    EM_ESPERA,
    CANCELADA
}
