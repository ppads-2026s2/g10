package br.edu.mackenzie.auditoriointeligente.event.services;

import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.event.exceptions.ConflitoDeHorarioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Testes da regra de conflito de horário/local (RN01), camada de serviço.
 * A segunda camada de defesa (EXCLUDE CONSTRAINT do Postgres) é coberta
 * separadamente em um teste de integração com Testcontainers
 * (SessaoRepositoryIT — roda contra um Postgres real, não é possível
 * simular a constraint com um repositório mockado).
 */
class SessaoServiceTest {

    private SessaoRepository sessaoRepository;
    private InscricaoService inscricaoService;
    private SessaoService sessaoService;

    private Espaco auditorio;
    private Espaco salaOnline;
    private Evento evento;

    // Os espaços destes testes não têm id (não foram salvos), então findByEspacoId recebe null.
    // Por isso os stubs usam any() — anyLong() não aceita null no Mockito 5.
    @BeforeEach
    void setUp() {
        sessaoRepository = Mockito.mock(SessaoRepository.class);
        // Sprint 3: a SessaoService consulta as inscrições para validar alteração de vagas.
        // Nestes testes de conflito não há inscritos, então o mock devolve 0 confirmadas.
        inscricaoService = Mockito.mock(InscricaoService.class);
        sessaoService = new SessaoService(sessaoRepository, inscricaoService);

        auditorio = new Espaco("Auditório Ruy Barbosa", TipoEspaco.FISICO);
        salaOnline = new Espaco("Sala virtual - Teams", TipoEspaco.ONLINE);
        evento = new Evento("Semana da FCI", LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 24));
    }

    private Sessao sessaoDe(Espaco espaco, LocalDate dataInicio, LocalTime horaInicio,
                             LocalDate dataFim, LocalTime horaFim) {
        return new Sessao(evento, "Sessão de teste", TipoSessao.PALESTRA,
                dataInicio, horaInicio, dataFim, horaFim, espaco, 60);
    }

    @Test
    void deveRejeitarSessaoComHorarioSobrepostoNoMesmoEspaco() {
        Sessao existente = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));
        when(sessaoRepository.findByEspacoId(any())).thenReturn(List.of(existente));

        Sessao novaComConflito = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(15, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(17, 0));

        assertThatThrownBy(() -> sessaoService.criar(novaComConflito))
                .isInstanceOf(ConflitoDeHorarioException.class)
                .hasMessageContaining("Auditório Ruy Barbosa");

        Mockito.verify(sessaoRepository, Mockito.never()).save(any());
    }

    @Test
    void devePermitirSessoesAdjacentesSemSobreposicao() {
        // Uma sessão termina exatamente quando a outra começa (14h-16h e 16h-18h) — não é conflito.
        Sessao existente = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));
        when(sessaoRepository.findByEspacoId(any())).thenReturn(List.of(existente));
        when(sessaoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Sessao adjacente = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(18, 0));

        Sessao salva = sessaoService.criar(adjacente);

        assertThat(salva).isNotNull();
        Mockito.verify(sessaoRepository).save(adjacente);
    }

    @Test
    void devePermitirMesmoHorarioEmEspacosDiferentes() {
        Espaco outroAuditorio = new Espaco("Auditório João Calvino", TipoEspaco.FISICO);

        Sessao existenteNoOutroEspaco = sessaoDe(outroAuditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));
        // findByEspacoId(auditorio.getId()) não deve nem retornar essa sessão de outro espaço,
        // mas simulamos o repositório já filtrando por espaço, como a query realmente faz.
        when(sessaoRepository.findByEspacoId(any())).thenReturn(List.of());
        when(sessaoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Sessao novaNoAuditorioOriginal = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));

        Sessao salva = sessaoService.criar(novaNoAuditorioOriginal);

        assertThat(salva).isNotNull();
    }

    @Test
    void naoDeveChecarConflitoParaEspacoOnline() {
        Sessao existenteOnline = sessaoDe(salaOnline,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));
        when(sessaoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Sessao novaMesmoHorarioOnline = sessaoDe(salaOnline,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));

        Sessao salva = sessaoService.criar(novaMesmoHorarioOnline);

        assertThat(salva).isNotNull();
        // Nem chega a consultar o repositório por sessões existentes, já que é online.
        Mockito.verify(sessaoRepository, Mockito.never()).findByEspacoId(any());
    }

    @Test
    void deveDetectarConflitoEmSessaoQueAtravessaDoisDias() {
        // Hackathon de 2 dias inteiros
        Sessao hackathon = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(9, 0),
                LocalDate.of(2026, 10, 21), LocalTime.of(18, 0));
        when(sessaoRepository.findByEspacoId(any())).thenReturn(List.of(hackathon));

        // Uma palestra pontual no meio do segundo dia do hackathon
        Sessao palestraNoMeio = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 21), LocalTime.of(10, 0),
                LocalDate.of(2026, 10, 21), LocalTime.of(11, 0));

        assertThatThrownBy(() -> sessaoService.criar(palestraNoMeio))
                .isInstanceOf(ConflitoDeHorarioException.class);
    }

    @Test
    void deveRejeitarPeriodoComFimAntesDoInicio() {
        Sessao invalida = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0));

        assertThatThrownBy(() -> sessaoService.criar(invalida))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aoAtualizarSessaoNaoDeveConflitarComElaMesma() {
        Sessao existente = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));
        // Simula que já tem um id (persistida)
        setId(existente, 42L);

        when(sessaoRepository.findComBloqueioById(42L)).thenReturn(java.util.Optional.of(existente));
        when(sessaoRepository.findByEspacoId(any())).thenReturn(List.of(existente));
        when(sessaoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Atualização que mantém o mesmo horário — não deve disparar conflito consigo mesma.
        Sessao dadosAtualizados = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 30));

        Sessao resultado = sessaoService.atualizar(42L, dadosAtualizados);

        assertThat(resultado).isNotNull();
    }

    @Test
    void naoDevePermitirReduzirVagasAbaixoDasInscricoesConfirmadas() {
        Sessao existente = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0));
        setId(existente, 42L);
        when(sessaoRepository.findComBloqueioById(42L)).thenReturn(java.util.Optional.of(existente));
        when(inscricaoService.contarConfirmadas(42L)).thenReturn(50L);

        Sessao comMenosVagas = new Sessao(evento, "Sessão de teste", TipoSessao.PALESTRA,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0), auditorio, 40);

        assertThatThrownBy(() -> sessaoService.atualizar(42L, comMenosVagas))
                .isInstanceOf(br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException.class)
                .hasMessageContaining("50 inscrições confirmadas");
    }

    @Test
    void aoAumentarVagasDevePromoverAFilaDeEspera() {
        Sessao existente = sessaoDe(auditorio,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0)); // 60 vagas
        setId(existente, 42L);
        when(sessaoRepository.findComBloqueioById(42L)).thenReturn(java.util.Optional.of(existente));
        when(sessaoRepository.findByEspacoId(any())).thenReturn(List.of(existente));
        when(sessaoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inscricaoService.contarConfirmadas(42L)).thenReturn(60L);

        Sessao comMaisVagas = new Sessao(evento, "Sessão de teste", TipoSessao.PALESTRA,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0), auditorio, 80);

        sessaoService.atualizar(42L, comMaisVagas);

        Mockito.verify(inscricaoService).promoverFila(existente);
    }

    private void setId(Sessao sessao, Long id) {
        try {
            var campo = Sessao.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(sessao, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
