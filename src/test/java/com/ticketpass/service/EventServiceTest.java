package com.ticketpass.service;

import com.ticketpass.config.TicketPassProperties;
import com.ticketpass.dto.EventRequest;
import com.ticketpass.dto.EventResponse;
import com.ticketpass.dto.TicketTypeRequest;
import com.ticketpass.exception.BusinessRuleException;
import com.ticketpass.model.Event;
import com.ticketpass.model.EventStatus;
import com.ticketpass.model.EventType;
import com.ticketpass.model.TicketType;
import com.ticketpass.repository.EventRepository;
import com.ticketpass.repository.TicketTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EventService} domain rules.
 */
@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private TicketTypeRepository ticketTypeRepository;

    private EventService eventService;

    @BeforeEach
    void setUp() {
        TicketPassProperties properties = new TicketPassProperties(
                new TicketPassProperties.Token("test-ticketpass-jwt-secret-key-at-least-32-bytes", 6),
                new TicketPassProperties.Validation(2, 6)
        );
        eventService = new EventService(eventRepository, ticketTypeRepository, properties);
    }

    @Test
    void shouldCreateValidEvent() {
        EventRequest request = new EventRequest(
                "Opening Concert",
                "Live music show",
                EventType.EVENT,
                "Luanda",
                null,
                LocalDateTime.now().plusDays(5),
                200
        );

        when(eventRepository.save(any(Event.class))).thenAnswer(inv -> {
            Event saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        EventResponse response = eventService.create(request);

        assertEquals(1L, response.id());
        assertEquals(EventStatus.ACTIVE, response.status());
        assertEquals(200, response.availableSpots());
    }

    @Test
    void shouldRejectTripWithoutDestination() {
        EventRequest request = new EventRequest(
                "South Express",
                null,
                EventType.TRIP,
                "Luanda",
                "   ",
                LocalDateTime.now().plusDays(2),
                50
        );

        assertThrows(BusinessRuleException.class, () -> eventService.create(request));
    }

    @Test
    void shouldRejectPastEventDate() {
        EventRequest request = new EventRequest(
                "Past Event",
                null,
                EventType.EVENT,
                "Benguela",
                null,
                LocalDateTime.now().minusHours(1),
                100
        );

        assertThrows(BusinessRuleException.class, () -> eventService.create(request));
    }

    @Test
    void shouldPreventTicketTypesFromExceedingCapacity() {
        Event event = buildEvent(10L, EventStatus.ACTIVE, 100);
        TicketType existingTier = new TicketType();
        existingTier.setTotalQuantity(80);

        when(eventRepository.findById(10L)).thenReturn(Optional.of(event));
        when(ticketTypeRepository.findByEventId(10L)).thenReturn(List.of(existingTier));

        TicketTypeRequest newTier = new TicketTypeRequest("VIP", new BigDecimal("5000"), 30);

        assertThrows(BusinessRuleException.class, () -> eventService.addTicketType(10L, newTier));
    }

    @Test
    void shouldRejectEditingCancelledEvent() {
        Event cancelled = buildEvent(1L, EventStatus.CANCELLED, 100);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(cancelled));

        EventRequest request = new EventRequest(
                "Updated Title", null, EventType.EVENT, "Luanda", null,
                LocalDateTime.now().plusDays(3), 100
        );

        assertThrows(BusinessRuleException.class, () -> eventService.update(1L, request));
    }

    @Test
    void shouldEnforceValidationTimeWindow() {
        LocalDateTime eventDate = LocalDateTime.of(2026, 12, 10, 20, 0);
        Event event = buildEvent(1L, EventStatus.ACTIVE, 100);
        event.setEventDate(eventDate);

        assertTrue(eventService.isWithinValidationWindow(event, eventDate.minusHours(2)));
        assertTrue(eventService.isWithinValidationWindow(event, eventDate.plusHours(6)));
        assertFalse(eventService.isWithinValidationWindow(event, eventDate.minusHours(2).minusMinutes(1)));
        assertFalse(eventService.isWithinValidationWindow(event, eventDate.plusHours(6).plusMinutes(1)));
    }

    private Event buildEvent(Long id, EventStatus status, int capacity) {
        Event event = new Event();
        event.setId(id);
        event.setTitle("Sample Event");
        event.setType(EventType.EVENT);
        event.setOrigin("Luanda");
        event.setEventDate(LocalDateTime.now().plusDays(1));
        event.setCapacity(capacity);
        event.setStatus(status);
        return event;
    }
}
