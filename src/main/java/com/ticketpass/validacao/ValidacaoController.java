package com.ticketpass.validacao;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint REST usado pelos leitores na entrada dos eventos/viagens.
 */
@RestController
@RequestMapping("/api/validacoes")
@Tag(name = "Validação", description = "Validação de bilhetes por token na entrada")
public class ValidacaoController {

    private final ValidacaoService validacaoService;

    public ValidacaoController(ValidacaoService validacaoService) {
        this.validacaoService = validacaoService;
    }

    @PostMapping
    @Operation(summary = "Validar um bilhete através do token lido no QR Code")
    public ResponseEntity<ValidacaoResponse> validar(@Valid @RequestBody ValidacaoRequest request) {
        return ResponseEntity.ok(validacaoService.validar(request));
    }
}
