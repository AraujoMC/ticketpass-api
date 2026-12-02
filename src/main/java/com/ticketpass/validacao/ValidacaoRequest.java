package com.ticketpass.validacao;

import jakarta.validation.constraints.NotBlank;

/**
 * Dados enviados pelo leitor de porta ao validar um bilhete.
 */
public record ValidacaoRequest(
        @NotBlank(message = "O token é obrigatório")
        String token,

        @NotBlank(message = "O identificador do validador é obrigatório")
        String validador
) {
}
