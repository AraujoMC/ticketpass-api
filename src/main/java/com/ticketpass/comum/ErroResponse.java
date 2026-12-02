package com.ticketpass.comum;

import java.time.LocalDateTime;

/**
 * Formato padrão de resposta de erro devolvido pela API.
 * Facilita a leitura dos erros por qualquer cliente (web, mobile ou leitor de porta).
 */
public record ErroResponse(
        LocalDateTime timestamp,
        int status,
        String codigo,
        String mensagem
) {
}
