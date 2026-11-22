package br.edu.mackenzie.auditoriointeligente.report.services;

import br.edu.mackenzie.auditoriointeligente.certificate.entities.Certificado;
import br.edu.mackenzie.auditoriointeligente.certificate.entities.enums.TipoCertificado;
import br.edu.mackenzie.auditoriointeligente.certificate.repositories.CertificadoRepository;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.event.services.EventoService;
import br.edu.mackenzie.auditoriointeligente.registration.entities.Inscricao;
import br.edu.mackenzie.auditoriointeligente.registration.entities.enums.StatusInscricao;
import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.registration.services.OcupacaoSessao;
import br.edu.mackenzie.auditoriointeligente.shared.csv.Csv;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.pdf.HtmlParaPdf;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static br.edu.mackenzie.auditoriointeligente.shared.pdf.HtmlParaPdf.escapar;

/**
 * Relatórios para baixar (organizador):
 * <ul>
 *   <li>Presença de uma sessão: CSV (planilha) e PDF (lista para imprimir, com coluna de assinatura).</li>
 *   <li>Evento: resumo em PDF (inscrições, presenças, comparecimento e certificados por sessão),
 *       inscrições em CSV e certificados em CSV.</li>
 * </ul>
 * Os CSV abrem direto no Excel em português (ver {@link Csv}).
 */
@Service
public class RelatorioService {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Map<StatusInscricao, String> SITUACAO = Map.of(
            StatusInscricao.CONFIRMADA, "Confirmada",
            StatusInscricao.EM_ESPERA, "Fila de espera",
            StatusInscricao.CANCELADA, "Cancelada");
    private static final Comparator<Inscricao> POR_NOME =
            Comparator.comparing(i -> i.getNomeParticipante().toLowerCase(Locale.ROOT));

    private final EventoService eventoService;
    private final SessaoRepository sessaoRepository;
    private final InscricaoService inscricaoService;
    private final CertificadoRepository certificadoRepository;
    private final Clock clock;

    public RelatorioService(EventoService eventoService, SessaoRepository sessaoRepository,
                            InscricaoService inscricaoService, CertificadoRepository certificadoRepository,
                            Clock clock) {
        this.eventoService = eventoService;
        this.sessaoRepository = sessaoRepository;
        this.inscricaoService = inscricaoService;
        this.certificadoRepository = certificadoRepository;
        this.clock = clock;
    }

    /** Arquivo pronto para download. */
    public record Relatorio(String nomeArquivo, String tipoConteudo, byte[] conteudo) {
    }

    // ------------------------------------------------------------------
    // Sessão
    // ------------------------------------------------------------------

    /** Todas as inscrições da sessão (qualquer situação), com a presença de cada uma. */
    @Transactional(readOnly = true)
    public Relatorio presencaDaSessaoCsv(Long sessaoId) {
        Sessao sessao = buscarSessao(sessaoId);
        Csv csv = new Csv().linha("Nome", "E-mail", "Situação da inscrição", "Extra", "Presença",
                "Presente em", "Presença registrada por");
        inscricaoService.listarDaSessao(sessaoId).stream().sorted(POR_NOME).forEach(i -> csv.linha(
                i.getNomeParticipante(),
                i.getEmailParticipante(),
                SITUACAO.get(i.getStatus()),
                i.isExtra() ? "Sim" : "Não",
                i.temPresenca() ? "Presente" : (i.getStatus() == StatusInscricao.CONFIRMADA ? "Ausente" : ""),
                dataHora(i.getPresenteEm()),
                i.getPresencaRegistradaPor() != null ? i.getPresencaRegistradaPor().getNome() : ""));
        return new Relatorio(nome("presenca", sessao.getTitulo(), sessao.getDataInicio(), "csv"), "text/csv", csv.bytes());
    }

    /** Lista de presença para imprimir: inscritos confirmados, situação e coluna de assinatura. */
    @Transactional(readOnly = true)
    public Relatorio presencaDaSessaoPdf(Long sessaoId) {
        Sessao sessao = buscarSessao(sessaoId);
        List<Inscricao> confirmadas = inscricaoService.listarDaSessao(sessaoId).stream()
                .filter(i -> i.getStatus() == StatusInscricao.CONFIRMADA)
                .sorted(POR_NOME)
                .toList();
        long presentes = confirmadas.stream().filter(Inscricao::temPresenca).count();

        StringBuilder linhas = new StringBuilder();
        int n = 1;
        for (Inscricao i : confirmadas) {
            linhas.append("<tr><td class=\"n\">").append(n++).append("</td><td>")
                    .append(escapar(i.getNomeParticipante())).append(i.isExtra() ? " <span class=\"muted\">(extra)</span>" : "")
                    .append("</td><td>").append(escapar(i.getEmailParticipante())).append("</td><td>")
                    .append(i.temPresenca() ? "Presente às " + hora(i.getPresenteEm()) : "—")
                    .append("</td><td class=\"assinatura\"></td></tr>");
        }
        if (confirmadas.isEmpty()) {
            linhas.append("<tr><td colspan=\"5\" class=\"muted\">Nenhum inscrito confirmado.</td></tr>");
        }

        String corpo = "<h1>Lista de presença</h1>"
                + "<p class=\"sub\"><strong>" + escapar(sessao.getTitulo()) + "</strong> — "
                + escapar(sessao.getEvento().getTitulo()) + "</p>"
                + "<p class=\"muted\">" + periodo(sessao)
                + (sessao.getEspaco() != null ? " · " + escapar(sessao.getEspaco().getNome()) : "")
                + (sessao.getNomePalestrante() != null ? " · Palestrante: " + escapar(sessao.getNomePalestrante()) : "")
                + "</p>"
                + "<p><strong>" + presentes + "</strong> presente(s) de <strong>" + confirmadas.size()
                + "</strong> inscrito(s) confirmado(s).</p>"
                + "<table><thead><tr><th class=\"n\">#</th><th>Nome</th><th>E-mail</th><th>Presença no sistema</th>"
                + "<th>Assinatura</th></tr></thead><tbody>" + linhas + "</tbody></table>";
        byte[] pdf = HtmlParaPdf.converter(documento("Lista de presença", corpo));
        return new Relatorio(nome("lista-de-presenca", sessao.getTitulo(), sessao.getDataInicio(), "pdf"),
                "application/pdf", pdf);
    }

    // ------------------------------------------------------------------
    // Evento
    // ------------------------------------------------------------------

    /** Todas as inscrições de todas as sessões do evento. */
    @Transactional(readOnly = true)
    public Relatorio inscricoesDoEventoCsv(Long eventoId) {
        Evento evento = eventoService.buscarPorId(eventoId);
        Csv csv = new Csv().linha("Sessão", "Data", "Início", "Nome", "E-mail", "Situação da inscrição", "Extra",
                "Inscrita em", "Presença", "Presente em");
        inscricaoService.listarDoEvento(eventoId).stream()
                .sorted(Comparator.comparing((Inscricao i) -> i.getSessao().getPeriodoInicio())
                        .thenComparing(i -> i.getSessao().getId())
                        .thenComparing(POR_NOME))
                .forEach(i -> csv.linha(
                        i.getSessao().getTitulo(),
                        i.getSessao().getDataInicio().format(DATA),
                        i.getSessao().getHoraInicio().format(HORA),
                        i.getNomeParticipante(),
                        i.getEmailParticipante(),
                        SITUACAO.get(i.getStatus()),
                        i.isExtra() ? "Sim" : "Não",
                        dataHora(i.getCriadaEm()),
                        i.temPresenca() ? "Presente" : (i.getStatus() == StatusInscricao.CONFIRMADA ? "Ausente" : ""),
                        dataHora(i.getPresenteEm())));
        return new Relatorio(nome("inscricoes", evento.getTitulo(), evento.getDataInicio(), "csv"), "text/csv", csv.bytes());
    }

    @Transactional(readOnly = true)
    public Relatorio certificadosDoEventoCsv(Long eventoId) {
        Evento evento = eventoService.buscarPorId(eventoId);
        Csv csv = new Csv().linha("Participante", "E-mail", "Tipo", "Sessão", "Data início", "Data fim",
                "Carga horária (min)", "Código", "Emitido em", "Situação", "Motivo da revogação");
        for (Certificado c : certificadoRepository.findByEventoIdOrderByTipoAscNomeParticipanteAsc(eventoId)) {
            csv.linha(c.getNomeParticipante(), c.getEmailParticipante(),
                    c.getTipo() == TipoCertificado.EVENTO ? "Evento completo" : "Sessão",
                    c.getTituloSessao(), c.getDataInicio().format(DATA), c.getDataFim().format(DATA),
                    c.getCargaHorariaMinutos(), c.getCodigo(), dataHora(c.getEmitidoEm()),
                    c.isRevogado() ? "Revogado" : "Válido", c.getMotivoRevogacao());
        }
        return new Relatorio(nome("certificados", evento.getTitulo(), evento.getDataInicio(), "csv"), "text/csv", csv.bytes());
    }

    /** Resumo do evento: totais e uma linha por sessão (inscritos, presenças, comparecimento, certificados). */
    @Transactional(readOnly = true)
    public Relatorio resumoDoEventoPdf(Long eventoId) {
        Evento evento = eventoService.buscarPorId(eventoId);
        LocalDateTime agora = LocalDateTime.now(clock);
        List<Sessao> sessoes = sessaoRepository.findByEventoId(eventoId).stream()
                .sorted(Comparator.comparing(Sessao::getPeriodoInicio))
                .toList();
        Map<Long, OcupacaoSessao> ocupacao = inscricaoService.ocupacaoPorSessao(sessoes.stream().map(Sessao::getId).toList());
        List<Certificado> certificados = certificadoRepository.findByEventoIdOrderByTipoAscNomeParticipanteAsc(eventoId);

        long vagas = 0;
        long confirmadas = 0;
        long presentes = 0;
        long fila = 0;
        long canceladas = 0;
        StringBuilder linhas = new StringBuilder();
        for (Sessao s : sessoes) {
            OcupacaoSessao o = ocupacao.getOrDefault(s.getId(), OcupacaoSessao.VAZIA);
            long certificadosDaSessao = certificados.stream()
                    .filter(c -> !c.isRevogado() && c.getSessao() != null && c.getSessao().getId().equals(s.getId()))
                    .count();
            vagas += s.getVagas();
            confirmadas += o.confirmadas();
            presentes += o.presentes();
            fila += o.emEspera();
            canceladas += o.canceladas();
            linhas.append("<tr><td>").append(escapar(s.getTitulo()))
                    .append(s.getEspaco() != null ? "<br/><span class=\"muted\">" + escapar(s.getEspaco().getNome()) + "</span>" : "")
                    .append("</td><td class=\"quando\">").append(periodo(s))
                    .append("</td><td class=\"n\">").append(s.getVagas())
                    .append("</td><td class=\"n\">").append(o.confirmadas())
                    .append("</td><td class=\"n\">").append(o.presentes())
                    .append("</td><td class=\"n\">").append(percentual(o.presentes(), o.confirmadas()))
                    .append("</td><td class=\"n\">").append(o.emEspera())
                    .append("</td><td class=\"n\">").append(certificadosDaSessao)
                    .append("</td></tr>");
        }
        if (sessoes.isEmpty()) {
            linhas.append("<tr><td colspan=\"8\" class=\"muted\">Evento sem sessões cadastradas.</td></tr>");
        }

        long certSessao = certificados.stream().filter(c -> !c.isRevogado() && c.getTipo() == TipoCertificado.SESSAO).count();
        long certEvento = certificados.stream().filter(c -> !c.isRevogado() && c.getTipo() == TipoCertificado.EVENTO).count();
        long revogados = certificados.stream().filter(Certificado::isRevogado).count();

        String corpo = "<h1>Relatório do evento</h1>"
                + "<p class=\"sub\"><strong>" + escapar(evento.getTitulo()) + "</strong></p>"
                + "<p class=\"muted\">" + periodo(evento.getDataInicio(), evento.getDataFim()) + " · Situação: "
                + escapar(eventoService.calcularStatusExibicao(evento, agora.toLocalDate())) + "</p>"
                + "<table class=\"indicadores\"><tr>"
                + indicador(String.valueOf(sessoes.size()), "Sessões")
                + indicador(String.valueOf(vagas), "Vagas")
                + indicador(String.valueOf(confirmadas), "Inscrições confirmadas")
                + indicador(String.valueOf(presentes), "Presenças")
                + "</tr><tr>"
                + indicador(percentual(presentes, confirmadas), "Comparecimento")
                + indicador(String.valueOf(fila), "Na fila de espera")
                + indicador(String.valueOf(canceladas), "Canceladas")
                + indicador(certSessao + " + " + certEvento, "Certificados (sessão + evento)")
                + "</tr></table>"
                + (revogados > 0 ? "<p class=\"muted\">" + revogados + " certificado(s) revogado(s) não entram na contagem.</p>" : "")
                + "<h2>Por sessão</h2>"
                + "<table><thead><tr><th>Sessão</th><th>Quando</th><th class=\"n\">Vagas</th><th class=\"n\">Confirmadas</th>"
                + "<th class=\"n\">Presentes</th><th class=\"n\">Comparec.</th><th class=\"n\">Fila</th>"
                + "<th class=\"n\">Certificados</th></tr></thead><tbody>" + linhas + "</tbody></table>"
                + "<p class=\"muted\">Comparecimento = presentes ÷ inscrições confirmadas (inclui extras).</p>";
        byte[] pdf = HtmlParaPdf.converter(documento("Relatório do evento", corpo));
        return new Relatorio(nome("relatorio", evento.getTitulo(), evento.getDataInicio(), "pdf"), "application/pdf", pdf);
    }

    // ------------------------------------------------------------------
    // Internos
    // ------------------------------------------------------------------

    private Sessao buscarSessao(Long sessaoId) {
        return sessaoRepository.findById(sessaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId));
    }

    private String documento(String titulo, String corpo) {
        return "<!DOCTYPE html><html xmlns=\"http://www.w3.org/1999/xhtml\" lang=\"pt-BR\"><head><meta charset=\"UTF-8\" />"
                + "<title>" + escapar(titulo) + "</title><style>"
                + "@page { size: A4; margin: 15mm 14mm 18mm 14mm;"
                + "  @bottom-right { content: \"Página \" counter(page) \" de \" counter(pages); font-size: 8pt; color: #6b7280; } }"
                + "body { font-family: Helvetica, Arial, sans-serif; font-size: 9.5pt; color: #1f2933; }"
                + "h1 { font-size: 17pt; color: #a6192e; margin: 0 0 4px 0; }"
                + "h2 { font-size: 12pt; margin: 16px 0 6px 0; }"
                + ".sub { font-size: 11pt; margin: 0 0 2px 0; }"
                + ".muted { color: #6b7280; }"
                + "table { width: 100%; border-collapse: collapse; margin-top: 8px; }"
                + "thead { display: table-header-group; }"
                + "tr { page-break-inside: avoid; }"
                + "th { text-align: left; font-size: 8pt; text-transform: uppercase; color: #6b7280;"
                + "  border-bottom: 1.5px solid #a6192e; padding: 5px 4px; }"
                + "td { border-bottom: 1px solid #e2e4ec; padding: 6px 4px; vertical-align: top; }"
                + ".n { text-align: right; }"
                + ".assinatura { width: 32%; height: 22px; }"
                + ".quando { white-space: nowrap; }"
                + "table.indicadores td { border: 1px solid #e2e4ec; width: 25%; padding: 8px; }"
                + ".valor { display: block; font-size: 15pt; font-weight: bold; color: #1f2933; }"
                + ".rodape { margin-top: 14px; font-size: 8pt; color: #6b7280; }"
                + "</style></head><body>" + corpo
                + "<p class=\"rodape\">Gerado em " + LocalDateTime.now(clock).format(DATA_HORA)
                + " pelo Auditório Inteligente.</p></body></html>";
    }

    private static String indicador(String valor, String rotulo) {
        return "<td><span class=\"valor\">" + escapar(valor) + "</span><span class=\"muted\">" + escapar(rotulo) + "</span></td>";
    }

    private static String periodo(Sessao s) {
        return s.getDataInicio().equals(s.getDataFim())
                ? s.getDataInicio().format(DATA) + ", " + s.getHoraInicio().format(HORA) + "–" + s.getHoraFim().format(HORA)
                : s.getDataInicio().format(DATA) + " " + s.getHoraInicio().format(HORA) + " a "
                  + s.getDataFim().format(DATA) + " " + s.getHoraFim().format(HORA);
    }

    private static String periodo(LocalDate inicio, LocalDate fim) {
        return inicio.equals(fim) ? inicio.format(DATA) : inicio.format(DATA) + " a " + fim.format(DATA);
    }

    static String percentual(long parte, long total) {
        return total == 0 ? "—" : Math.round(100.0 * parte / total) + "%";
    }

    private static String hora(Instant instante) {
        return instante == null ? "" : instante.atZone(SAO_PAULO).format(HORA);
    }

    private static String dataHora(Instant instante) {
        return instante == null ? "" : instante.atZone(SAO_PAULO).format(DATA_HORA);
    }

    /** "presenca-palestra-de-abertura-2026-12-07.csv" */
    static String nome(String prefixo, String titulo, LocalDate data, String extensao) {
        String slug = Normalizer.normalize(titulo == null ? "" : titulo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (slug.length() > 50) {
            slug = slug.substring(0, 50).replaceAll("-$", "");
        }
        return prefixo + (slug.isEmpty() ? "" : "-" + slug) + "-" + data + "." + extensao;
    }
}
