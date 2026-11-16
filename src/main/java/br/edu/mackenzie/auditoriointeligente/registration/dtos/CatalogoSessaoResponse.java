package br.edu.mackenzie.auditoriointeligente.registration.dtos;

import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Uma sessão no catálogo, com a ocupação atual e a situação de QUEM ESTÁ VENDO
 * (minhaSituacao = null quando a pessoa ainda não se inscreveu).
 */
public record CatalogoSessaoResponse(
        Long sessaoId,
        Long eventoId,
        String eventoTitulo,
        String titulo,
        String descricao,
        TipoSessao tipo,
        LocalDate dataInicio,
        LocalTime horaInicio,
        LocalDate dataFim,
        LocalTime horaFim,
        String espacoNome,
        TipoEspaco espacoTipo,
        String nomePalestrante,
        int vagas,
        long vagasRestantes,
        long emEspera,
        boolean lotada,
        Long minhaInscricaoId,
        StatusInscricao minhaSituacao,
        Integer minhaPosicaoFila
) {
}
