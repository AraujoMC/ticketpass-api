package com.ticketpass.dto;

import com.ticketpass.model.Ticket;
import com.ticketpass.model.TicketStatus;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response payload representing an issued or queried ticket along with its signed JWT token.
 */
public record TicketResponse(
        Long id,
        Long eventId,
        String eventTitle,
        Long ticketTypeId,
        String ticketTypeName,
        String holderName,
        String holderContact,
        UUID uniqueCode,
        TicketStatus status,
        String token,
        LocalDateTime createdAt,
        LocalDateTime validatedAt
) {
    // Maps a Ticket entity and its generated JWT into a response DTO
    public static TicketResponse from(Ticket ticket, String token) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getEvent().getId(),
                ticket.getEvent().getTitle(),
                ticket.getTicketType().getId(),
                ticket.getTicketType().getName(),
                ticket.getHolderName(),
                ticket.getHolderContact(),
                ticket.getUniqueCode(),
                ticket.getStatus(),
                token,
                ticket.getCreatedAt(),
                ticket.getValidatedAt()
        );
    }
}
