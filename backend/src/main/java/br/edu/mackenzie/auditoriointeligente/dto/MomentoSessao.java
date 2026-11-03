package br.edu.mackenzie.auditoriointeligente.dto;

import br.edu.mackenzie.auditoriointeligente.model.Sessao;

import java.time.LocalDateTime;

/**
 * Em que momento a sessão está agora. Usado nas abas de "Minhas inscrições"
 * (Inscrito = FUTURA, Atual = EM_ANDAMENTO, Já participei = ENCERRADA) e no dashboard.
 */
public enum MomentoSessao {
    FUTURA,
    EM_ANDAMENTO,
    ENCERRADA;

    public static MomentoSessao de(Sessao sessao, LocalDateTime agora) {
        if (!sessao.jaComecou(agora)) {
            return FUTURA;
        }
        return sessao.jaTerminou(agora) ? ENCERRADA : EM_ANDAMENTO;
    }
}
