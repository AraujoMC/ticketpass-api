package com.ticketpass.dto;

import com.ticketpass.model.TicketType;

import java.math.BigDecimal;

/**
 * Response payload describing a ticket tier and its live inventory.
 */
public record TicketTypeResponse(
        Long id,
        String name,
        BigDecimal price,
        Integer totalQuantity,
        Integer soldQuantity,
        Integer availableQuantity
) {
    // Maps a persistent TicketType entity into its response DTO
    public static TicketTypeResponse from(TicketType ticketType) {
        return new TicketTypeResponse(
                ticketType.getId(),
                ticketType.getName(),
                ticketType.getPrice(),
                ticketType.getTotalQuantity(),
                ticketType.getSoldQuantity(),
                ticketType.getAvailableQuantity()
        );
    }
}
