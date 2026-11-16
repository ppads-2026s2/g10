package br.edu.mackenzie.auditoriointeligente.event.repositories;

import br.edu.mackenzie.auditoriointeligente.event.entities.Campus;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Teste de integração da camada 2 de defesa contra conflito de horário/local (RN01):
 * a EXCLUDE CONSTRAINT do Postgres (excl_sessao_conflito_espaco, V1__schema_inicial.sql).
 *
 * Diferente de SessaoServiceTest (que usa um repositório mockado e cobre a regra na
 * camada Java), este teste sobe um Postgres real via Testcontainers, roda as migrações
 * do Flyway e tenta inserir duas sessões conflitantes DIRETAMENTE pelo repositório —
 * contornando de propósito a validação da service — para comprovar que o banco também
 * rejeita a sobreposição. Isso é o que garante a regra mesmo sob concorrência (duas
 * requisições simultâneas passando pela validação da service ao mesmo tempo).
 */
@Testcontainers
@SpringBootTest
class SessaoRepositoryIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configurarDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private SessaoRepository sessaoRepository;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private EspacoRepository espacoRepository;

    @Autowired
    private CampusRepository campusRepository;

    @Autowired
    private PredioRepository predioRepository;

    @Test
    void deveRejeitarNoBancoDuasSessoesComHorarioSobrepostoNoMesmoEspacoFisico() {
        Campus campus = campusRepository.save(new Campus("Campus Higienópolis (teste de conflito)", "São Paulo"));
        Predio predio = predioRepository.save(new Predio(campus, "Prédio 31"));

        Espaco auditorio = new Espaco("Auditório Ruy Barbosa", TipoEspaco.FISICO);
        auditorio.setPredio(predio);
        auditorio.setCapacidade(150);
        auditorio = espacoRepository.save(auditorio);

        Evento evento = eventoRepository.save(
                new Evento("Semana da FCI", LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 24)));

        Sessao primeira = new Sessao(evento, "Palestra de abertura", TipoSessao.PALESTRA,
                LocalDate.of(2026, 10, 20), LocalTime.of(14, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(16, 0),
                auditorio, 100);
        sessaoRepository.save(primeira);
        sessaoRepository.flush();

        // Contorna a service de propósito: insere direto pelo repositório para provar
        // que é o BANCO (e não só a validação Java) quem impede o conflito.
        Sessao segundaComConflito = new Sessao(evento, "Palestra concorrente", TipoSessao.PALESTRA,
                LocalDate.of(2026, 10, 20), LocalTime.of(15, 0),
                LocalDate.of(2026, 10, 20), LocalTime.of(17, 0),
                auditorio, 50);

        assertThatThrownBy(() -> {
            sessaoRepository.save(segundaComConflito);
            sessaoRepository.flush();
        }).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void devePermitirNoBancoSessoesAdjacentesSemSobreposicao() {
        Campus campus = campusRepository.save(new Campus("Campus Higienópolis (teste de adjacentes)", "São Paulo"));
        Predio predio = predioRepository.save(new Predio(campus, "Prédio 33"));

        Espaco sala = new Espaco("Sala 12", TipoEspaco.FISICO);
        sala.setPredio(predio);
        sala.setCapacidade(40);
        sala = espacoRepository.save(sala);

        Evento evento = eventoRepository.save(
                new Evento("Workshop de Segurança", LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 5)));

        Sessao primeira = new Sessao(evento, "Parte 1", TipoSessao.OFICINA,
                LocalDate.of(2026, 11, 5), LocalTime.of(9, 0),
                LocalDate.of(2026, 11, 5), LocalTime.of(11, 0),
                sala, 30);
        sessaoRepository.save(primeira);
        sessaoRepository.flush();

        Sessao adjacente = new Sessao(evento, "Parte 2", TipoSessao.OFICINA,
                LocalDate.of(2026, 11, 5), LocalTime.of(11, 0),
                LocalDate.of(2026, 11, 5), LocalTime.of(13, 0),
                sala, 30);

        sessaoRepository.save(adjacente);
        sessaoRepository.flush();

        assertThat(sessaoRepository.findByEspacoId(sala.getId())).hasSize(2);
    }
}
