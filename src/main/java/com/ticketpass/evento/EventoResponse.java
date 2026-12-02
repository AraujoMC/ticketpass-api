package com.ticketpass.evento;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Dados devolvidos pela API ao consultar um evento ou viagem.
 */
public record EventoResponse(
        Long id,
        String titulo,
        String descricao,
        TipoEvento tipo,
        String localOrigem,
        String destino,
        LocalDateTime dataHora,
        Integer capacidade,
        Integer vagasDisponiveis,
        EstadoEvento estado,
        List<TipoBilheteResponse> tiposBilhete,
        LocalDateTime criadoEm
) {
    // Converte a entidade Evento num DTO de resposta completo
    public static EventoResponse de(Evento evento) {
        int vendidos = evento.getTiposBilhete().stream()
                .mapToInt(TipoBilhete::getQuantidadeVendida)
                .sum();

        List<TipoBilheteResponse> tipos = evento.getTiposBilhete().stream()
                .map(TipoBilheteResponse::de)
                .toList();

        return new EventoResponse(
                evento.getId(),
                evento.getTitulo(),
                evento.getDescricao(),
                evento.getTipo(),
                evento.getLocalOrigem(),
                evento.getDestino(),
                evento.getDataHora(),
                evento.getCapacidade(),
                Math.max(0, evento.getCapacidade() - vendidos),
                evento.getEstado(),
                tipos,
                evento.getCriadoEm()
        );
    }
}
