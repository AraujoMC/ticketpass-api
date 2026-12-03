package com.ticketpass.dto;

import com.ticketpass.model.Event;
import com.ticketpass.model.EventStatus;
import com.ticketpass.model.EventType;
import com.ticketpass.model.TicketType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Public API representation of an event or trip, including remaining capacity.
 */
public record EventResponse(
        Long id,
        String title,
        String description,
        EventType type,
        String origin,
        String destination,
        LocalDateTime eventDate,
        Integer capacity,
        Integer availableSpots,
        EventStatus status,
        List<TicketTypeResponse> ticketTypes,
        LocalDateTime createdAt
) {
    // Maps a persistent Event entity into its response DTO
    public static EventResponse from(Event event) {
        int soldCount = event.getTicketTypes().stream()
                .mapToInt(TicketType::getSoldQuantity)
                .sum();

        List<TicketTypeResponse> types = event.getTicketTypes().stream()
                .map(TicketTypeResponse::from)
                .toList();

        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getType(),
                event.getOrigin(),
                event.getDestination(),
                event.getEventDate(),
                event.getCapacity(),
                Math.max(0, event.getCapacity() - soldCount),
                event.getStatus(),
                types,
                event.getCreatedAt()
        );
    }
}
