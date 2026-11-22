package br.edu.mackenzie.auditoriointeligente.shared.handlers;

import br.edu.mackenzie.auditoriointeligente.shared.exceptions.AcessoNegadoException;
import br.edu.mackenzie.auditoriointeligente.event.exceptions.ConflitoDeHorarioException;
import br.edu.mackenzie.auditoriointeligente.user.exceptions.CredenciaisInvalidasException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RecursoNaoEncontradoException;
import br.edu.mackenzie.auditoriointeligente.shared.exceptions.RegraDeNegocioException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ConflitoDeHorarioException.class)
    public ResponseEntity<Map<String, Object>> tratarConflitoDeHorario(ConflitoDeHorarioException ex) {
        return responder(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<Map<String, Object>> tratarRegraDeNegocio(RegraDeNegocioException ex) {
        return responder(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> tratarConflitoDeBanco(DataIntegrityViolationException ex) {
        String causaRaiz = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : "";
        if (causaRaiz != null && causaRaiz.contains("excl_sessao_conflito_espaco")) {
            return responder(HttpStatus.CONFLICT,
                    "Esse espaço já tem uma sessão cadastrada em um horário que conflita com o período informado. "
                            + "Se você tentou salvar duas vezes seguidas, é só atualizar a lista e conferir.");
        }
        // RN06 — mesma rede de segurança para inscrição duplicada (ex.: duplo clique em "Inscrever").
        if (causaRaiz != null && (causaRaiz.contains("uk_inscricao_ativa_usuario")
                || causaRaiz.contains("uk_inscricao_ativa_externo"))) {
            return responder(HttpStatus.CONFLICT, "Essa pessoa já tem uma inscrição ativa nesta sessão.");
        }
        if (causaRaiz != null && causaRaiz.contains("uk_usuario_email")) {
            return responder(HttpStatus.CONFLICT, "Já existe uma conta com esse e-mail.");
        }
        return responder(HttpStatus.CONFLICT,
                "Não foi possível salvar: os dados violam uma regra de integridade do banco.");
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<Map<String, Object>> tratarCredenciais(CredenciaisInvalidasException ex) {
        return responder(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<Map<String, Object>> tratarAcessoNegado(AcessoNegadoException ex) {
        return responder(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    /** Transições de estado inválidas das entidades (ex.: cancelar o que já está cancelado). */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> tratarEstadoInvalido(IllegalStateException ex) {
        return responder(HttpStatus.CONFLICT, ex.getMessage());
    }

    /** JSON malformado ou valor inválido (ex.: papel que não existe). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> tratarCorpoInvalido(HttpMessageNotReadableException ex) {
        return responder(HttpStatus.BAD_REQUEST, "Dados enviados em formato inválido.");
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> tratarNaoEncontrado(RecursoNaoEncontradoException ex) {
        return responder(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> tratarArgumentoInvalido(IllegalArgumentException ex) {
        return responder(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Arquivo maior que spring.servlet.multipart.max-file-size (envio de materiais). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> tratarArquivoGrande(MaxUploadSizeExceededException ex) {
        return responder(HttpStatus.PAYLOAD_TOO_LARGE, "Arquivo grande demais para envio.");
    }

    /** Envio de material sem o campo "arquivo". */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, Object>> tratarArquivoAusente(MissingServletRequestPartException ex) {
        return responder(HttpStatus.BAD_REQUEST, "Escolha um arquivo para enviar.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> tratarValidacao(MethodArgumentNotValidException ex) {
        String mensagem = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .orElse("Dados inválidos.");
        return responder(HttpStatus.BAD_REQUEST, mensagem);
    }

    private ResponseEntity<Map<String, Object>> responder(HttpStatus status, String mensagem) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", Instant.now());
        corpo.put("status", status.value());
        corpo.put("erro", status.getReasonPhrase());
        corpo.put("mensagem", mensagem);
        return ResponseEntity.status(status).body(corpo);
    }
}