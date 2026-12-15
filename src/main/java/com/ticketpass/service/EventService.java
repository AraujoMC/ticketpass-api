package com.ticketpass.service;

import com.ticketpass.config.TicketPassProperties;
import com.ticketpass.dto.EventRequest;
import com.ticketpass.dto.EventResponse;
import com.ticketpass.dto.TicketTypeRequest;
import com.ticketpass.dto.TicketTypeResponse;
import com.ticketpass.exception.BusinessRuleException;
import com.ticketpass.exception.ResourceNotFoundException;
import com.ticketpass.model.Event;
import com.ticketpass.model.EventStatus;
import com.ticketpass.model.EventType;
import com.ticketpass.model.TicketType;
import com.ticketpass.repository.EventRepository;
import com.ticketpass.repository.TicketTypeRepository;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDateTime;
import java.util.List;

/**
 * Handles business rules for events, trips, ticket tiers, and validation windows.
 */
@Service
public class EventService  {

    private final EventRepository eventRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final TicketPassProperties properties;

    public EventService(
            EventRepository eventRepository,
            TicketTypeRepository ticketTypeRepository,
            TicketPassProperties properties
    ) {
        this.eventRepository = eventRepository;
        this.ticketTypeRepository = ticketTypeRepository;
        this.properties = properties;
    }

    // Creates a new active event or trip after validating domain rules
    @Transactional
    public EventResponse create(EventRequest request) {
        validateEventInput(request);

        Event event = new Event();
        applyRequest(event, request);
        event.setStatus(EventStatus.ACTIVE);

        return EventResponse.from(eventRepository.save(event));
    }

    // Returns a paginated list of events filtered optionally by type and status
    @Transactional(readOnly = true)
    public Page<EventResponse> list(EventType type, EventStatus status, Pageable pageable) {
        return eventRepository.findWithFilters(type, status, pageable)
                .map(EventResponse::from);
    }

    // Finds an event by ID or throws 404
    @Transactional(readOnly = true)
    public EventResponse getById(Long id) {
        return EventResponse.from(getOrThrow(id));
    }

    // Updates an editable event while preserving capacity above already allocated ticket tiers
    @CacheEvict(value = "events", key = "#id")
    @Transactional
    public EventResponse update(Long id, EventRequest request) {
        Event event = getOrThrow(id);
        requireEditable(event);
        validateEventInput(request);

        int allocatedTickets = event.getTicketTypes().stream()
                .mapToInt(TicketType::getTotalQuantity)
                .sum();
        if (request.capacity() < allocatedTickets) {
            throw new BusinessRuleException(
                    "Capacity (" + request.capacity() + ") cannot be lower than allocated ticket types (" + allocatedTickets + ")."
            );
        }

        applyRequest(event, request);
        return EventResponse.from(eventRepository.save(event));
    }

    // Cancels an active event
    @CacheEvict (value = "events", key = "#id")
    @Transactional
    public EventResponse cancel(Long id) {
        Event event = getOrThrow(id);
        requireEditable(event);

        event.setStatus(EventStatus.CANCELLED);
        return EventResponse.from(eventRepository.save(event));
    }

    // Adds a ticket tier without exceeding the event capacity
    @Transactional
    public TicketTypeResponse addTicketType(Long eventId, TicketTypeRequest request) {
        Event event = getOrThrow(eventId);
        requireEditable(event);

        int currentAllocated = ticketTypeRepository.findByEventId(eventId).stream()
                .mapToInt(TicketType::getTotalQuantity)
                .sum();
        int newTotal = currentAllocated + request.totalQuantity();

        if (newTotal > event.getCapacity()) {
            throw new BusinessRuleException(
                    "Total ticket types quantity (" + newTotal + ") exceeds event capacity (" + event.getCapacity() + ")."
            );
        }

        TicketType ticketType = new TicketType();
        ticketType.setEvent(event);
        ticketType.setName(request.name().trim());
        ticketType.setPrice(request.price());
        ticketType.setTotalQuantity(request.totalQuantity());
        ticketType.setSoldQuantity(0);

        return TicketTypeResponse.from(ticketTypeRepository.save(ticketType));
    }

    // Lists all ticket tiers configured for a given event
    @Transactional(readOnly = true)
    public List<TicketTypeResponse> listTicketTypes(Long eventId) {
        getOrThrow(eventId);
        return ticketTypeRepository.findByEventId(eventId).stream()
                .map(TicketTypeResponse::from)
                .toList();
    }

    // Shared helper used by TicketService and ValidationService
    @Cacheable (value = "events", key = "#id")
    @Transactional(readOnly = true)
    public Event getOrThrow(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
    }

    // Checks whether the event is currently active
    @Transactional(readOnly = true)
    public boolean isActive(Long id) {
        return getOrThrow(id).getStatus() == EventStatus.ACTIVE;
    }

    // Computes remaining open spots based on tickets sold across all tiers
    @Transactional(readOnly = true)
    public int getAvailableSpots(Long eventId) {
        Event event = getOrThrow(eventId);
        int sold = ticketTypeRepository.findByEventId(eventId).stream()
                .mapToInt(TicketType::getSoldQuantity)
                .sum();
        return Math.max(0, event.getCapacity() - sold);
    }

    // Verifies whether 'now' falls within the configured gate validation window
    public boolean isWithinValidationWindow(Event event, LocalDateTime now) {
        LocalDateTime windowStart = event.getEventDate().minusHours(properties.validation().windowBeforeHours());
        LocalDateTime windowEnd = event.getEventDate().plusHours(properties.validation().windowAfterHours());
        return !now.isBefore(windowStart) && !now.isAfter(windowEnd);
    }

    private void validateEventInput(EventRequest request) {
        if (request.type() == EventType.TRIP
                && (request.destination() == null || request.destination().isBlank())) {
            throw new BusinessRuleException("Events of type TRIP require a destination.");
        }
        if (!request.eventDate().isAfter(LocalDateTime.now())) {
            throw new BusinessRuleException("Event date and time must be in the future.");
        }
    }

    private void requireEditable(Event event) {
        if (!event.isEditable()) {
            throw new BusinessRuleException("Cannot modify an event in status " + event.getStatus() + ".");
        }
    }

    private void applyRequest(Event event, EventRequest request) {
        event.setTitle(request.title().trim());
        event.setDescription(request.description());
        event.setType(request.type());
        event.setOrigin(request.origin().trim());
        event.setDestination(request.destination() != null ? request.destination().trim() : null);
        event.setEventDate(request.eventDate());
        event.setCapacity(request.capacity());
    }
}
