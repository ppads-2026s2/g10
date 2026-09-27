package br.edu.mackenzie.auditoriointeligente.service;

import br.edu.mackenzie.auditoriointeligente.model.Sessao;
import br.edu.mackenzie.auditoriointeligente.repository.SessaoRepository;
import br.edu.mackenzie.auditoriointeligente.service.exception.ConflitoDeHorarioException;
import br.edu.mackenzie.auditoriointeligente.service.exception.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.service.exception.RegraDeNegocioException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SessaoService {

    private final SessaoRepository sessaoRepository;

    public SessaoService(SessaoRepository sessaoRepository) {
        this.sessaoRepository = sessaoRepository;
    }

    public Sessao criar(Sessao novaSessao) {
        validarPeriodo(novaSessao);
        validarPeriodoDentroDoEvento(novaSessao);
        sincronizarParticipaDeConflito(novaSessao);
        validarConflito(novaSessao);
        return sessaoRepository.save(novaSessao);
    }

    public List<Sessao> listarPorEvento(Long eventoId) {
        return sessaoRepository.findByEventoId(eventoId);
    }

    public Sessao atualizar(Long sessaoId, Sessao dadosAtualizados) {
        Sessao existente = sessaoRepository.findById(sessaoId)
                .orElseThrow(() -> new IllegalArgumentException("Sessão não encontrada: " + sessaoId));

        validarPeriodo(dadosAtualizados);
        validarPeriodoDentroDoEvento(dadosAtualizados);
        sincronizarParticipaDeConflito(dadosAtualizados);
        buscarConflito(dadosAtualizados, sessaoId).ifPresent(conflitante -> {
            throw new ConflitoDeHorarioException(conflitante);
        });

        existente.setTitulo(dadosAtualizados.getTitulo());
        existente.setDescricao(dadosAtualizados.getDescricao());
        existente.setTipo(dadosAtualizados.getTipo());
        existente.setDataInicio(dadosAtualizados.getDataInicio());
        existente.setHoraInicio(dadosAtualizados.getHoraInicio());
        existente.setDataFim(dadosAtualizados.getDataFim());
        existente.setHoraFim(dadosAtualizados.getHoraFim());
        existente.setEspaco(dadosAtualizados.getEspaco());
        existente.setVagas(dadosAtualizados.getVagas());
        existente.setNomePalestrante(dadosAtualizados.getNomePalestrante());
        existente.setNomeMonitor(dadosAtualizados.getNomeMonitor());
        existente.setParticipaDeConflito(dadosAtualizados.isParticipaDeConflito());

        return sessaoRepository.save(existente);
    }

    public void excluir(Long sessaoId) {
        Sessao existente = sessaoRepository.findById(sessaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sessão não encontrada: " + sessaoId));

        if (existente.jaComecou(LocalDateTime.now())) {
            throw new RegraDeNegocioException(
                    "Não é possível excluir a sessão '" + existente.getTitulo()
                            + "': ela já começou ou já foi concluída.");
        }

        sessaoRepository.delete(existente);
    }

    private void validarPeriodo(Sessao sessao) {
        if (!sessao.getPeriodoFim().isAfter(sessao.getPeriodoInicio())) {
            throw new IllegalArgumentException(
                    "O término da sessão deve ser depois do início.");
        }
    }

    private void validarPeriodoDentroDoEvento(Sessao sessao) {
        var evento = sessao.getEvento();
        if (sessao.getDataInicio().isBefore(evento.getDataInicio())
                || sessao.getDataFim().isAfter(evento.getDataFim())) {
            throw new RegraDeNegocioException(
                    "O período da sessão (" + sessao.getDataInicio() + " a " + sessao.getDataFim()
                            + ") precisa estar dentro do período do evento '" + evento.getTitulo()
                            + "' (" + evento.getDataInicio() + " a " + evento.getDataFim() + ").");
        }
    }

    private void sincronizarParticipaDeConflito(Sessao sessao) {
        boolean participa = sessao.getEspaco() != null && sessao.getEspaco().participaDeChecagemDeConflito();
        sessao.setParticipaDeConflito(participa);
    }

    private void validarConflito(Sessao novaSessao) {
        buscarConflito(novaSessao, null).ifPresent(conflitante -> {
            throw new ConflitoDeHorarioException(conflitante);
        });
    }

    private Optional<Sessao> buscarConflito(Sessao candidata, Long ignorarSessaoId) {
        if (candidata.getEspaco() == null || !candidata.getEspaco().participaDeChecagemDeConflito()) {
            return Optional.empty();
        }

        List<Sessao> sessoesNoMesmoEspaco = sessaoRepository.findByEspacoId(candidata.getEspaco().getId());

        return sessoesNoMesmoEspaco.stream()
                .filter(existente -> ignorarSessaoId == null || !existente.getId().equals(ignorarSessaoId))
                .filter(existente -> existente.sobrepoeCom(candidata))
                .findFirst();
    }
}