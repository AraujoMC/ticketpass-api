package com.ticketpass.bilhete;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Dados recebidos para emitir um novo bilhete.
 */
public record EmitirBilheteRequest(
        @NotNull(message = "O id do evento é obrigatório")
        Long eventoId,

        @NotNull(message = "O id do tipo de bilhete é obrigatório")
        Long tipoBilheteId,

        @NotBlank(message = "O nome do titular é obrigatório")
        String titularNome,

        String titularContacto
) {
}
