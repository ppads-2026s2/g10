package br.edu.mackenzie.auditoriointeligente.registration.services;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;

import java.time.format.DateTimeFormatter;

/** Formatação de datas para mensagens (notificações, e-mails e erros). */
final class Formatos {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private Formatos() {
    }

    static String inicio(Sessao sessao) {
        return sessao.getPeriodoInicio().format(DATA_HORA);
    }

    /** Ex.: "Palestra de abertura" (Semana da FCI), em 20/10/2026 às 14:00 */
    static String descricao(Sessao sessao) {
        return "\"" + sessao.getTitulo() + "\" (" + sessao.getEvento().getTitulo() + "), em " + inicio(sessao);
    }
}
