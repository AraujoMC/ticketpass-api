package com.ticketpass.evento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Dados recebidos para adicionar um tipo de bilhete (ex.: VIP, Normal) a um evento.
 */
public record TipoBilheteRequest(
        @NotBlank(message = "O nome do tipo de bilhete é obrigatório")
        String nome,

        @NotNull(message = "O preço é obrigatório")
        @PositiveOrZero(message = "O preço não pode ser negativo")
        BigDecimal preco,

        @NotNull(message = "A quantidade total é obrigatória")
        @Positive(message = "A quantidade total deve ser maior que zero")
        Integer quantidadeTotal
) {
}
