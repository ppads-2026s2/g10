package br.edu.mackenzie.auditoriointeligente.event.services;

import br.edu.mackenzie.auditoriointeligente.registration.services.InscricaoService;
import br.edu.mackenzie.auditoriointeligente.event.entities.Evento;
import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.event.entities.enums.StatusEvento;
import br.edu.mackenzie.auditoriointeligente.event.repositories.EventoRepository;
import br.edu.mackenzie.auditoriointeligente.event.repositories.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventoService {

    private final EventoRepository eventoRepository;
    private final SessaoRepository sessaoRepository;
    private final InscricaoService inscricaoService;

    public EventoService(EventoRepository eventoRepository, SessaoRepository sessaoRepository,
                         InscricaoService inscricaoService) {
        this.eventoRepository = eventoRepository;
        this.sessaoRepository = sessaoRepository;
        this.inscricaoService = inscricaoService;
    }

    public List<Evento> listarTodos() {
        return eventoRepository.findAll();
    }

    public Evento buscarPorId(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado: " + id));
    }

    public Evento criar(Evento evento) {
        validarPeriodo(evento);
        return eventoRepository.save(evento);
    }

    public Evento atualizar(Long id, Evento dadosAtualizados) {
        Evento existente = buscarPorId(id);
        validarPeriodo(dadosAtualizados);
        existente.setTitulo(dadosAtualizados.getTitulo());
        existente.setDescricao(dadosAtualizados.getDescricao());
        existente.setDataInicio(dadosAtualizados.getDataInicio());
        existente.setDataFim(dadosAtualizados.getDataFim());
        return eventoRepository.save(existente);
    }

    /**
     * Sprint 3: ao cancelar, todas as inscrições ativas das sessões do evento são canceladas e
     * cada participante recebe notificação + e-mail com o motivo (o TODO da Sprint 2).
     */
    @Transactional
    public void excluirOuCancelar(Long id, String motivoCancelamento) {
        Evento evento = buscarPorId(id);
        List<Sessao> sessoesDoEvento = sessaoRepository.findByEventoId(id);
        LocalDateTime agora = LocalDateTime.now();

        boolean algumaSessaoJaComecou = sessoesDoEvento.stream().anyMatch(s -> s.jaComecou(agora));
        if (algumaSessaoJaComecou) {
            throw new RegraDeNegocioException(
                    "Não é possível excluir ou cancelar o evento '" + evento.getTitulo()
                            + "': ele já possui sessão(ões) iniciada(s) ou concluída(s).");
        }

        boolean podeTerInscritos = !sessoesDoEvento.isEmpty();
        if (podeTerInscritos) {
            evento.cancelar(motivoCancelamento, Instant.now());
            eventoRepository.save(evento);
            inscricaoService.cancelarTodasDoEvento(evento, motivoCancelamento);
        } else {
            eventoRepository.delete(evento);
        }
    }

    private void validarPeriodo(Evento evento) {
        if (evento.getDataFim().isBefore(evento.getDataInicio())) {
            throw new IllegalArgumentException("A data de término do evento deve ser depois (ou igual) à data de início.");
        }
    }

    public String calcularStatusExibicao(Evento evento, LocalDate hoje) {
        if (evento.getStatus() == StatusEvento.CANCELADO) {
            return "CANCELADO";
        }
        if (hoje.isAfter(evento.getDataFim())) {
            return "ENCERRADO";
        }
        return "ABERTO";
    }
}