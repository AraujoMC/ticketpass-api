package com.ticketpass.evento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

/**
 * Dados recebidos para criar ou atualizar um evento ou viagem.
 */
public record EventoRequest(
        @NotBlank(message = "O título é obrigatório")
        String titulo,

        String descricao,

        @NotNull(message = "O tipo do evento é obrigatório")
        TipoEvento tipo,

        @NotBlank(message = "O local de origem é obrigatório")
        String localOrigem,

        // Obrigatório quando tipo = VIAGEM (validado no EventoService)
        String destino,

        @NotNull(message = "A data e hora são obrigatórias")
        LocalDateTime dataHora,

        @NotNull(message = "A capacidade é obrigatória")
        @Positive(message = "A capacidade deve ser maior que zero")
        Integer capacidade
) {
}
