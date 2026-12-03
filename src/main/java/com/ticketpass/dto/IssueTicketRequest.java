package com.ticketpass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload used to issue a new ticket for an event.
 */
public record IssueTicketRequest(
        @NotNull(message = "Event ID is required")
        Long eventId,

        @NotNull(message = "Ticket type ID is required")
        Long ticketTypeId,

        @NotBlank(message = "Holder name is required")
        String holderName,

        String holderContact
) {
}
