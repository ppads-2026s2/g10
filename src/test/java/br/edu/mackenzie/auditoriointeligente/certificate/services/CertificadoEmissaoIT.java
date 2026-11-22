package br.edu.mackenzie.auditoriointeligente.certificate.services;

import br.edu.mackenzie.auditoriointeligente.certificate.dtos.EmissaoCertificadosResponse;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.event.entities.Campus;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Predio;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.CampusRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EspacoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EventoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.PredioRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.repositories.InscricaoRepository;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import br.edu.mackenzie.auditoriointeligente.user.repositories.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Emissão de certificados com Postgres de verdade (Testcontainers — precisa do Docker rodando).
 * Confere o que os testes unitários não alcançam: a migração V4, as consultas nativas que acham
 * os certificados pendentes e os índices únicos que impedem emissão duplicada.
 */
@Testcontainers
@SpringBootTest(properties = "app.certificado.emissao-automatica=false")
class CertificadoEmissaoIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configurarDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired private CertificadoService certificadoService;
    @Autowired private CertificadoRepository certificadoRepository;
    @Autowired private InscricaoRepository inscricaoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private SessaoRepository sessaoRepository;
    @Autowired private EventoRepository eventoRepository;
    @Autowired private EspacoRepository espacoRepository;
    @Autowired private PredioRepository predioRepository;
    @Autowired private CampusRepository campusRepository;

    @Test
    void emiteCertificadosDeSessaoEDeEventoUmaVezSo() {
        String nome = "cert-" + System.nanoTime();
        Espaco sala = criarSala(nome);
        // Evento que já terminou: duas sessões há 3 e 2 dias.
        Evento evento = eventoRepository.save(
                new Evento("Evento " + nome, LocalDate.now().minusDays(3), LocalDate.now().minusDays(2)));
        Sessao primeira = criarSessao(evento, sala, "Abertura", LocalDate.now().minusDays(3));
        Sessao segunda = criarSessao(evento, sala, "Encerramento", LocalDate.now().minusDays(2));

        Usuario assistente = criarUsuario(nome + "-assistente@x.com", PapelUsuario.ASSISTENTE);
        Usuario foiEmTodas = criarUsuario(nome + "-ana@x.com", PapelUsuario.PARTICIPANTE);
        Usuario foiEmUma = criarUsuario(nome + "-bruno@x.com", PapelUsuario.PARTICIPANTE);
        Usuario naoFoi = criarUsuario(nome + "-caio@x.com", PapelUsuario.PARTICIPANTE);

        presente(primeira, foiEmTodas, assistente);
        presente(segunda, foiEmTodas, assistente);
        presente(primeira, foiEmUma, assistente);
        inscricaoRepository.save(Inscricao.confirmada(segunda, naoFoi, Instant.now().minusSeconds(864000)));

        EmissaoCertificadosResponse primeiraRodada = certificadoService.emitirPendentes();
        EmissaoCertificadosResponse segundaRodada = certificadoService.emitirPendentes();

        assertThat(primeiraRodada).isEqualTo(new EmissaoCertificadosResponse(3, 1, 0));
        assertThat(segundaRodada).isEqualTo(new EmissaoCertificadosResponse(0, 0, 0));

        List<Certificado> daAna = certificadoRepository.findByUsuarioIdOrderByEmitidoEmDesc(foiEmTodas.getId());
        assertThat(daAna).extracting(Certificado::getTipo)
                .containsExactlyInAnyOrder(TipoCertificado.SESSAO, TipoCertificado.SESSAO, TipoCertificado.EVENTO);
        Certificado doEvento = daAna.stream().filter(c -> c.getTipo() == TipoCertificado.EVENTO).findFirst().orElseThrow();
        assertThat(doEvento.getCargaHorariaMinutos()).isEqualTo(240);

        assertThat(certificadoRepository.findByUsuarioIdOrderByEmitidoEmDesc(foiEmUma.getId()))
                .extracting(Certificado::getTipo).containsExactly(TipoCertificado.SESSAO);
        assertThat(certificadoRepository.findByUsuarioIdOrderByEmitidoEmDesc(naoFoi.getId())).isEmpty();

        assertThat(certificadoService.verificar(doEvento.getCodigo().toLowerCase()).getNomeParticipante())
                .isEqualTo(foiEmTodas.getNome());
    }

    @Test
    void sessaoQueAindaNaoPassouDoPrazoNaoTemCertificado() {
        String nome = "cert-recente-" + System.nanoTime();
        Espaco sala = criarSala(nome);
        Evento evento = eventoRepository.save(new Evento("Evento " + nome, LocalDate.now(), LocalDate.now()));
        // Sessão em andamento (termina daqui a 30 min), com presença já registrada.
        LocalTime fim = LocalTime.now().plusMinutes(30).withSecond(0).withNano(0);
        if (fim.isBefore(LocalTime.of(1, 0))) {
            return; // perto da meia-noite o "hoje" muda; o caso já é coberto pelos testes unitários
        }
        Sessao sessao = sessaoRepository.save(new Sessao(evento, "Agora", TipoSessao.PALESTRA,
                LocalDate.now(), fim.minusMinutes(60), LocalDate.now(), fim, sala, 50));
        Usuario assistente = criarUsuario(nome + "-assistente@x.com", PapelUsuario.ASSISTENTE);
        Usuario aluno = criarUsuario(nome + "-ana@x.com", PapelUsuario.PARTICIPANTE);
        presente(sessao, aluno, assistente);

        certificadoService.emitirPendentes();

        assertThat(certificadoRepository.findByUsuarioIdOrderByEmitidoEmDesc(aluno.getId())).isEmpty();
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    private void presente(Sessao sessao, Usuario aluno, Usuario assistente) {
        Inscricao inscricao = Inscricao.confirmada(sessao, aluno, Instant.now().minusSeconds(864000));
        inscricao.registrarPresenca(assistente, Instant.now().minusSeconds(86400));
        inscricaoRepository.save(inscricao);
    }

    private Espaco criarSala(String nome) {
        Campus campus = campusRepository.save(new Campus("Campus " + nome, "São Paulo"));
        Predio predio = predioRepository.save(new Predio(campus, "Prédio " + nome));
        Espaco sala = new Espaco("Sala " + nome, TipoEspaco.FISICO);
        sala.setPredio(predio);
        sala.setCapacidade(100);
        return espacoRepository.save(sala);
    }

    private Sessao criarSessao(Evento evento, Espaco sala, String titulo, LocalDate dia) {
        return sessaoRepository.save(new Sessao(evento, titulo, TipoSessao.PALESTRA,
                dia, LocalTime.of(14, 0), dia, LocalTime.of(16, 0), sala, 50));
    }

    private Usuario criarUsuario(String email, PapelUsuario papel) {
        Usuario usuario = new Usuario("Usuário " + email, email, papel);
        usuario.setSenhaHash("hash-de-teste");
        return usuarioRepository.save(usuario);
    }
}
