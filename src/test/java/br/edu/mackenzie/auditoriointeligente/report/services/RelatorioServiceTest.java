package br.edu.mackenzie.auditoriointeligente.report.services;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.event.entities.Espaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoEspaco;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.TipoSessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.event.services.EventoService;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.registration.services.OcupacaoSessao;
import br.edu.mackenzie.auditoriointeligente.report.services.RelatorioService.Relatorio;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import br.edu.mackenzie.auditoriointeligente.user.entities.enums.PapelUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

/** Gera os relatórios de verdade (CSV e PDF) com dados montados em memória. */
class RelatorioServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private EventoService eventoService;
    private SessaoRepository sessaoRepository;
    private InscricaoService inscricaoService;
    private CertificadoRepository certificadoRepository;
    private RelatorioService servico;

    private Evento evento;
    private Sessao abertura;
    private Sessao oficina;
    private Usuario assistente;
    private List<Inscricao> naAbertura;

    @BeforeEach
    void setUp() {
        eventoService = Mockito.mock(EventoService.class);
        sessaoRepository = Mockito.mock(SessaoRepository.class);
        inscricaoService = Mockito.mock(InscricaoService.class);
        certificadoRepository = Mockito.mock(CertificadoRepository.class);
        servico = new RelatorioService(eventoService, sessaoRepository, inscricaoService, certificadoRepository,
                Clock.fixed(Instant.parse("2026-12-08T15:00:00Z"), SAO_PAULO));

        evento = new Evento("Semana da Computação", LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7));
        definirId(evento, 1L);
        abertura = sessao(10L, "Palestra de abertura", LocalTime.of(9, 0), LocalTime.of(10, 30));
        oficina = sessao(11L, "Oficina de Spring", LocalTime.of(11, 0), LocalTime.of(12, 0));
        assistente = usuario(3L, "Carla Assistente");

        Inscricao ana = Inscricao.confirmada(abertura, usuario(1L, "Ana Souza"), Instant.parse("2026-12-01T12:00:00Z"));
        ana.registrarPresenca(assistente, Instant.parse("2026-12-07T12:05:00Z")); // 09:05 em São Paulo
        Inscricao bruno = Inscricao.confirmada(abertura, usuario(2L, "=Bruno"), Instant.parse("2026-12-01T12:00:00Z"));
        Inscricao caio = Inscricao.naFilaDeEspera(abertura, usuario(4L, "Caio"), Instant.parse("2026-12-02T12:00:00Z"));
        naAbertura = new ArrayList<>(List.of(bruno, caio, ana));

        when(eventoService.buscarPorId(1L)).thenReturn(evento);
        when(eventoService.calcularStatusExibicao(any(), any())).thenReturn("ENCERRADO");
        when(sessaoRepository.findById(10L)).thenReturn(Optional.of(abertura));
        when(sessaoRepository.findByEventoId(1L)).thenReturn(List.of(oficina, abertura));
        when(inscricaoService.listarDaSessao(10L)).thenReturn(naAbertura);
        when(inscricaoService.listarDoEvento(1L)).thenReturn(naAbertura);
        when(inscricaoService.ocupacaoPorSessao(anyCollection())).thenReturn(Map.of(
                10L, new OcupacaoSessao(2, 0, 1, 0, 1),
                11L, OcupacaoSessao.VAZIA));
        when(certificadoRepository.findByEventoIdOrderByTipoAscNomeParticipanteAsc(1L))
                .thenReturn(List.of(Certificado.daSessao(ana, "ABCD-EFGH-JKMN", Instant.parse("2026-12-07T14:00:00Z"))));
    }

    @Test
    void csvDePresencaDaSessao() {
        Relatorio r = servico.presencaDaSessaoCsv(10L);
        String csv = new String(r.conteudo(), StandardCharsets.UTF_8);

        assertThat(r.nomeArquivo()).isEqualTo("presenca-palestra-de-abertura-2026-12-07.csv");
        assertThat(csv.lines().toList()).containsExactly(
                "﻿Nome;E-mail;Situação da inscrição;Extra;Presença;Presente em;Presença registrada por",
                "'=Bruno;'=bruno@x.com;Confirmada;Não;Ausente;;",
                "Ana Souza;ana souza@x.com;Confirmada;Não;Presente;07/12/2026 09:05;Carla Assistente",
                "Caio;caio@x.com;Fila de espera;Não;;;");
    }

    @Test
    void listaDePresencaEmPdfTemSoOsConfirmados() throws IOException {
        Relatorio r = servico.presencaDaSessaoPdf(10L);
        String texto = textoDoPdf(r.conteudo());

        assertThat(r.nomeArquivo()).isEqualTo("lista-de-presenca-palestra-de-abertura-2026-12-07.pdf");
        // (o extrator de texto do PDF embaralha a ordem dos números em negrito, por isso não conferimos a frase inteira)
        assertThat(texto).contains("Lista de presença", "Palestra de abertura", "Ana Souza", "Presente às 09:05",
                "=Bruno", "presente(s) de", "Página 1 de 1");
        assertThat(texto).doesNotContain("Caio");
    }

    @Test
    void resumoDoEventoEmPdf() throws IOException {
        Relatorio r = servico.resumoDoEventoPdf(1L);
        String texto = textoDoPdf(r.conteudo());

        assertThat(r.nomeArquivo()).isEqualTo("relatorio-semana-da-computacao-2026-12-07.pdf");
        assertThat(texto).contains("Relatório do evento", "Semana da Computação", "Palestra de abertura",
                "Oficina de Spring", "50%", "1 + 0");
        // Sessões em ordem de horário, mesmo o repositório devolvendo fora de ordem.
        assertThat(texto.indexOf("Palestra de abertura")).isLessThan(texto.indexOf("Oficina de Spring"));
    }

    @Test
    void csvDeCertificadosEInscricoesDoEvento() {
        String certificados = new String(servico.certificadosDoEventoCsv(1L).conteudo(), StandardCharsets.UTF_8);
        String inscricoes = new String(servico.inscricoesDoEventoCsv(1L).conteudo(), StandardCharsets.UTF_8);

        assertThat(certificados).contains("Ana Souza;ana souza@x.com;Sessão;Palestra de abertura;07/12/2026;07/12/2026;90;ABCD-EFGH-JKMN;07/12/2026 11:00;Válido;");
        assertThat(inscricoes.lines()).hasSize(4);
    }

    @Test
    void percentualENomeDeArquivo() {
        assertThat(RelatorioService.percentual(1, 3)).isEqualTo("33%");
        assertThat(RelatorioService.percentual(0, 0)).isEqualTo("—");
        assertThat(RelatorioService.nome("x", "Ação & Reação!", LocalDate.of(2026, 1, 2), "csv"))
                .isEqualTo("x-acao-reacao-2026-01-02.csv");
    }

    // ------------------------------------------------------------------

    private static String textoDoPdf(byte[] pdf) throws IOException {
        PdfReader leitor = new PdfReader(pdf);
        try {
            PdfTextExtractor extrator = new PdfTextExtractor(leitor);
            StringBuilder texto = new StringBuilder();
            for (int p = 1; p <= leitor.getNumberOfPages(); p++) {
                texto.append(extrator.getTextFromPage(p)).append('\n');
            }
            return texto.toString();
        } finally {
            leitor.close();
        }
    }

    private Sessao sessao(Long id, String titulo, LocalTime inicio, LocalTime fim) {
        LocalDate dia = LocalDate.of(2026, 12, 7);
        Sessao s = new Sessao(evento, titulo, TipoSessao.PALESTRA, dia, inicio, dia, fim,
                new Espaco("Auditório Ruy Barbosa", TipoEspaco.FISICO), 50);
        definirId(s, id);
        return s;
    }

    private static Usuario usuario(Long id, String nome) {
        Usuario u = new Usuario(nome, nome.toLowerCase() + "@x.com", PapelUsuario.PARTICIPANTE);
        definirId(u, id);
        return u;
    }

    private static void definirId(Object entidade, Long id) {
        try {
            var campo = entidade.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(entidade, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
