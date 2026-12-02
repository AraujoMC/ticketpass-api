package com.ticketpass.comum;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

/**
 * Tratador global de exceções da API.
 * Converte exceções de negócio, recursos em falta e erros de validação
 * num JSON padronizado ({@link ErroResponse}).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Recurso não encontrado -> HTTP 404
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> tratarNaoEncontrado(RecursoNaoEncontradoException ex) {
        return responder(HttpStatus.NOT_FOUND, ex.getCodigo(), ex.getMessage());
    }

    // Violação de regra de negócio -> HTTP 422
    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponse> tratarRegraNegocio(RegraNegocioException ex) {
        return responder(HttpStatus.UNPROCESSABLE_ENTITY, ex.getCodigo(), ex.getMessage());
    }

    // Erros de validação dos DTOs (@NotBlank, @NotNull, @Positive, etc.) -> HTTP 400
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> tratarValidacaoCampos(MethodArgumentNotValidException ex) {
        String detalhes = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .collect(Collectors.joining("; "));

        return responder(HttpStatus.BAD_REQUEST, "DADOS_INVALIDOS", detalhes);
    }

    // Fallback para erros inesperados -> HTTP 500
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> tratarErroGenerico(Exception ex) {
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO", "Ocorreu um erro interno inesperado.");
    }

    private ResponseEntity<ErroResponse> responder(HttpStatus status, String codigo, String mensagem) {
        ErroResponse corpo = new ErroResponse(
                LocalDateTime.now(),
                status.value(),
                codigo,
                mensagem
        );
        return ResponseEntity.status(status).body(corpo);
    }
}
