package com.ticketpass.service;

import com.ticketpass.config.TicketPassProperties;
import com.ticketpass.dto.ValidationRequest;
import com.ticketpass.dto.ValidationResponse;
import com.ticketpass.model.*;
import com.ticketpass.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for Phase 3 gate validation workflow in {@link ValidationService}.
 */
@ExtendWith(MockitoExtension.class)
class ValidationServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private EventService eventService;

    @Mock
    private HistoryService historyService;

    private TokenService tokenService;
    private ValidationService validationService;

    @BeforeEach
    void setUp() {
        TicketPassProperties properties = new TicketPassProperties(
                new TicketPassProperties.Token("test-ticketpass-jwt-secret-key-at-least-32-bytes", 6),
                new TicketPassProperties.Validation(2, 6)
        );
        tokenService = new TokenService(properties);
        validationService = new ValidationService(tokenService, ticketRepository, eventService, historyService);
    }

    @Test
    void shouldValidateTicketSuccessfully() {
        Ticket ticket = buildTicket(1L, 10L, LocalDateTime.now().plusMinutes(30), TicketStatus.ISSUED);
        String token = tokenService.generate(ticket);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(eventService.isActive(10L)).thenReturn(true);
        when(eventService.isWithinValidationWindow(eq(ticket.getEvent()), any())).thenReturn(true);
        when(ticketRepository.markAsValidatedIfIssued(eq(1L), any())).thenReturn(1);

        ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

        assertTrue(response.valid());
        assertEquals(ValidationResult.SUCCESS, response.result());
        assertEquals("Maria Joao", response.holder());
        assertEquals("VIP", response.ticketType());
        verify(historyService).record(eq(1L), eq(10L), eq(ValidationResult.SUCCESS), any(), eq("gate-1"));
    }

    @Test
    void shouldRejectSecondScanAsAlreadyUsed() {
        Ticket ticket = buildTicket(1L, 10L, LocalDateTime.now().plusMinutes(30), TicketStatus.VALIDATED);
        String token = tokenService.generate(ticket);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(eventService.isActive(10L)).thenReturn(true);
        when(eventService.isWithinValidationWindow(eq(ticket.getEvent()), any())).thenReturn(true);
        when(ticketRepository.markAsValidatedIfIssued(eq(1L), any())).thenReturn(0);

        ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

        assertFalse(response.valid());
        assertEquals(ValidationResult.ALREADY_USED, response.result());
        verify(historyService).record(eq(1L), eq(10L), eq(ValidationResult.ALREADY_USED), any(), eq("gate-1"));
    }

    @Test
    void shouldRejectForgedToken() {
        ValidationResponse response = validationService.validate(new ValidationRequest("fake.jwt.token", "gate-2"));

        assertFalse(response.valid());
        assertEquals(ValidationResult.INVALID, response.result());
        verify(historyService).record(eq(null), eq(null), eq(ValidationResult.INVALID), any(), eq("gate-2"));
    }

    @Test
    void shouldRejectExpiredToken() {
        Ticket ticket = buildTicket(1L, 10L, LocalDateTime.now().minusDays(2), TicketStatus.ISSUED);
        String expiredToken = tokenService.generate(ticket);

        ValidationResponse response = validationService.validate(new ValidationRequest(expiredToken, "gate-1"));

        assertFalse(response.valid());
        assertEquals(ValidationResult.INVALID, response.result());
        verify(historyService).record(eq(null), eq(null), eq(ValidationResult.INVALID), any(), eq("gate-1"));
    }

    @Test
    void shouldRejectCancelledTicket() {
        Ticket ticket = buildTicket(1L, 10L, LocalDateTime.now().plusMinutes(30), TicketStatus.CANCELLED);
        String token = tokenService.generate(ticket);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(eventService.isActive(10L)).thenReturn(true);
        when(eventService.isWithinValidationWindow(eq(ticket.getEvent()), any())).thenReturn(true);

        ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

        assertFalse(response.valid());
        assertEquals(ValidationResult.CANCELLED, response.result());
        verify(historyService).record(eq(1L), eq(10L), eq(ValidationResult.CANCELLED), any(), eq("gate-1"));
    }

    @Test
    void shouldRejectOutsideValidationWindow() {
        Ticket ticket = buildTicket(1L, 10L, LocalDateTime.now().plusDays(5), TicketStatus.ISSUED);
        String token = tokenService.generate(ticket);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(eventService.isActive(10L)).thenReturn(true);
        when(eventService.isWithinValidationWindow(eq(ticket.getEvent()), any())).thenReturn(false);

        ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

        assertFalse(response.valid());
        assertEquals(ValidationResult.OUTSIDE_WINDOW, response.result());
        verify(historyService).record(eq(1L), eq(10L), eq(ValidationResult.OUTSIDE_WINDOW), any(), eq("gate-1"));
    }

    private Ticket buildTicket(Long ticketId, Long eventId, LocalDateTime eventDate, TicketStatus status) {
        Event event = new Event();
        event.setId(eventId);
        event.setEventDate(eventDate);

        TicketType tier = new TicketType();
        tier.setId(2L);
        tier.setName("VIP");

        Ticket ticket = new Ticket();
        ticket.setId(ticketId);
        ticket.setEvent(event);
        ticket.setTicketType(tier);
        ticket.setHolderName("Maria Joao");
        ticket.setUniqueCode(UUID.randomUUID());
        ticket.setStatus(status);
        return ticket;
    }
}
