package com.ticketpass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Request payload used to add a ticket tier (e.g., VIP, Standard) to an event.
 */
public record TicketTypeRequest(
        @NotBlank(message = "Ticket type name is required")
        String name,

        @NotNull(message = "Price is required")
        @PositiveOrZero(message = "Price cannot be negative")
        BigDecimal price,

        @NotNull(message = "Total quantity is required")
        @Positive(message = "Total quantity must be greater than zero")
        Integer totalQuantity
) {
}
