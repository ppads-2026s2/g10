package br.edu.mackenzie.auditoriointeligente.registration.services;

import br.edu.mackenzie.auditoriointeligente.event.entities.Campus;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.event.repositories.CampusRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EspacoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EventoRepository;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.PredioRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Teste com Postgres de verdade (Testcontainers — precisa do Docker rodando).
 *
 * Prova as duas garantias que não dá para testar com repositório simulado:
 *  1. CAPACIDADE sob concorrência: 10 pessoas clicam em "Inscrever" ao mesmo tempo numa sessão
 *     com 3 vagas → exatamente 3 confirmadas e 7 na fila, nunca 4 confirmadas.
 *  2. DUPLICIDADE (RN06) no banco: mesmo contornando a service, o índice único recusa uma
 *     segunda inscrição ativa da mesma pessoa na mesma sessão.
 *  3. SESSÕES CONCOMITANTES sob concorrência: a mesma pessoa pede duas sessões no mesmo horário
 *     ao mesmo tempo → só uma é aceita.
 *
 * Roda com: mvn verify  (ou pelo botão de rodar teste do VS Code, com o Docker aberto)
 */
@Testcontainers
@SpringBootTest
class InscricaoConcorrenciaIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configurarDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "12");
    }

    @Autowired private InscricaoService inscricaoService;
    @Autowired private InscricaoRepository inscricaoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private SessaoRepository sessaoRepository;
    @Autowired private EventoRepository eventoRepository;
    @Autowired private EspacoRepository espacoRepository;
    @Autowired private PredioRepository predioRepository;
    @Autowired private CampusRepository campusRepository;

    @Test
    void dezPessoasAoMesmoTempoNumaSessaoComTresVagas() throws Exception {
        Sessao sessao = criarSessaoFutura(3, "concorrencia");
        List<Usuario> alunos = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            alunos.add(criarAluno("concorrente" + i + "@teste.com"));
        }

        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Inscricao>> resultados = new ArrayList<>();
        for (Usuario aluno : alunos) {
            Callable<Inscricao> tarefa = () -> {
                largada.await(); // todos partem juntos
                return inscricaoService.inscrever(sessao.getId(), aluno.getId());
            };
            resultados.add(pool.submit(tarefa));
        }
        largada.countDown();
        for (Future<Inscricao> resultado : resultados) {
            resultado.get();
        }
        pool.shutdown();

        assertThat(inscricaoRepository.countBySessaoIdAndStatus(sessao.getId(), StatusInscricao.CONFIRMADA))
                .isEqualTo(3);
        assertThat(inscricaoRepository.countBySessaoIdAndStatus(sessao.getId(), StatusInscricao.EM_ESPERA))
                .isEqualTo(7);
    }

    @Test
    void bancoRecusaSegundaInscricaoAtivaDaMesmaPessoa() {
        Sessao sessao = criarSessaoFutura(5, "duplicidade");
        Usuario aluno = criarAluno("duplicado@teste.com");
        inscricaoRepository.saveAndFlush(Inscricao.confirmada(sessao, aluno, java.time.Instant.now()));

        // Contorna a service de propósito: é o BANCO que tem de barrar.
        assertThatThrownBy(() ->
                inscricaoRepository.saveAndFlush(Inscricao.naFilaDeEspera(sessao, aluno, java.time.Instant.now())))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cancelarLiberaAVagaParaOPrimeiroDaFila() {
        Sessao sessao = criarSessaoFutura(1, "fila");
        Usuario primeiro = criarAluno("primeiro@teste.com");
        Usuario segundo = criarAluno("segundo@teste.com");

        Inscricao confirmada = inscricaoService.inscrever(sessao.getId(), primeiro.getId());
        Inscricao naFila = inscricaoService.inscrever(sessao.getId(), segundo.getId());
        assertThat(naFila.getStatus()).isEqualTo(StatusInscricao.EM_ESPERA);

        inscricaoService.cancelarPeloParticipante(confirmada.getId(), primeiro.getId());

        assertThat(inscricaoRepository.findById(naFila.getId()).orElseThrow().getStatus())
                .isEqualTo(StatusInscricao.CONFIRMADA);
    }

    @Test
    void mesmaPessoaEmDuasSessoesNoMesmoHorarioAoMesmoTempoSoConsegueUma() throws Exception {
        // As duas sessões são no mesmo dia, das 14h às 16h (ver criarSessaoFutura).
        Sessao sessaoA = criarSessaoFutura(10, "paralela-a");
        Sessao sessaoB = criarSessaoFutura(10, "paralela-b");
        Usuario aluno = criarAluno("dois-cliques@teste.com");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Inscricao>> resultados = new ArrayList<>();
        for (Sessao sessao : List.of(sessaoA, sessaoB)) {
            resultados.add(pool.submit(() -> {
                largada.await();
                return inscricaoService.inscrever(sessao.getId(), aluno.getId());
            }));
        }
        largada.countDown();

        int aceitas = 0;
        int recusadas = 0;
        for (Future<Inscricao> resultado : resultados) {
            try {
                resultado.get();
                aceitas++;
            } catch (java.util.concurrent.ExecutionException e) {
                assertThat(e.getCause()).isInstanceOf(
                        br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException.class);
                recusadas++;
            }
        }
        pool.shutdown();

        assertThat(aceitas).isEqualTo(1);
        assertThat(recusadas).isEqualTo(1);
    }

    private Sessao criarSessaoFutura(int vagas, String nome) {
        Campus campus = campusRepository.save(new Campus("Campus " + nome, "São Paulo"));
        Predio predio = predioRepository.save(new Predio(campus, "Prédio " + nome));
        Espaco sala = new Espaco("Sala " + nome, TipoEspaco.FISICO);
        sala.setPredio(predio);
        sala.setCapacidade(100);
        sala = espacoRepository.save(sala);
        Evento evento = eventoRepository.save(
                new Evento("Evento " + nome, LocalDate.now().plusDays(30), LocalDate.now().plusDays(31)));
        return sessaoRepository.save(new Sessao(evento, "Sessão " + nome, TipoSessao.PALESTRA,
                LocalDate.now().plusDays(30), LocalTime.of(14, 0),
                LocalDate.now().plusDays(30), LocalTime.of(16, 0), sala, vagas));
    }

    private Usuario criarAluno(String email) {
        Usuario aluno = new Usuario("Aluno " + email, email, PapelUsuario.PARTICIPANTE);
        aluno.setSenhaHash("hash-de-teste");
        return usuarioRepository.save(aluno);
    }
}
