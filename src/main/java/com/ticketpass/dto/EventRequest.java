package com.ticketpass.dto;

import com.ticketpass.model.EventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

/**
 * Request payload used to create or update an event or trip.
 */
public record EventRequest(
        @NotBlank(message = "Title is required")
        String title,

        String description,

        @NotNull(message = "Event type is required")
        EventType type,

        @NotBlank(message = "Origin is required")
        String origin,

        // Required when type == TRIP (enforced in EventService)
        String destination,

        @NotNull(message = "Event date/time is required")
        LocalDateTime eventDate,

        @NotNull(message = "Capacity is required")
        @Positive(message = "Capacity must be greater than zero")
        Integer capacity
) {
}
