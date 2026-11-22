package br.edu.mackenzie.auditoriointeligente.registration.services;

/**
 * Retrato da ocupação de uma sessão.
 *
 * @param confirmadas inscrições confirmadas, INCLUINDO os extras (todos ocupam vaga)
 * @param extras      quantos dos confirmados foram registrados como extra pelo assistente
 * @param emEspera    tamanho da fila de espera
 * @param canceladas  histórico de cancelamentos
 * @param presentes   quantos tiveram a presença registrada
 */
public record OcupacaoSessao(long confirmadas, long extras, long emEspera, long canceladas, long presentes) {

    public static final OcupacaoSessao VAZIA = new OcupacaoSessao(0, 0, 0, 0, 0);

    public long vagasRestantes(int vagas) {
        return Math.max(0, vagas - confirmadas);
    }

    public boolean lotada(int vagas) {
        return confirmadas >= vagas;
    }
}
