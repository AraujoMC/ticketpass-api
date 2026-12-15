package com.ticketpass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.flywaydb.core.api.output.ValidateResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import com.ticketpass.config.TicketPassProperties;
import com.ticketpass.dto.ValidationRequest;
import com.ticketpass.dto.ValidationResponse;
import com.ticketpass.model.Event;
import com.ticketpass.model.Ticket;
import com.ticketpass.model.TicketStatus;
import com.ticketpass.model.TicketType;
import com.ticketpass.model.ValidationResult;
import com.ticketpass.repository.TicketRepository;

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

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private TokenService tokenService;
    private ValidationService validationService;

    @BeforeEach
    void setUp() {
        TicketPassProperties properties = new TicketPassProperties(
                new TicketPassProperties.Token("test-ticketpass-jwt-secret-key-at-least-32-bytes", 6),
                new TicketPassProperties.Validation(2, 6)
        );
        tokenService = new TokenService(properties);
        validationService = new ValidationService(tokenService, ticketRepository, eventService, historyService, redisTemplate);
    }

    private void mockLockAquisition(boolean acquired) {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(acquired);
    }

    @Test
    void shouldValidateTicketSuccessfully() {
        Ticket ticket = buildTicket(1L, 10L, LocalDateTime.now().plusMinutes(30), TicketStatus.ISSUED);
        String token = tokenService.generate(ticket);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(eventService.isActive(10L)).thenReturn(true);
        when(eventService.isWithinValidationWindow(eq(ticket.getEvent()), any())).thenReturn(true);
        when(ticketRepository.markAsValidatedIfIssued(eq(1L), any())).thenReturn(1);
        when(redisTemplate.hasKey("ticket:used:" + ticket.getUniqueCode())).thenReturn(false);
        mockLockAquisition(true);

        ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

        assertTrue(response.valid());
        assertEquals(ValidationResult.SUCCESS, response.result());
        assertEquals("Maria Joao", response.holder());
        assertEquals("VIP", response.ticketType());
        verify(historyService).record(eq(1L), eq(10L), eq(ValidationResult.SUCCESS), any(), eq("gate-1"));
        verify(valueOperations).set("ticket:used:" +ticket.getUniqueCode(), "1");
    }

    @Test
    void shouldRejectSecondScanAsAlreadyUsed() {
        Ticket ticket = buildTicket(1L, 10L, LocalDateTime.now().plusMinutes(30), TicketStatus.VALIDATED);
        String token = tokenService.generate(ticket);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(eventService.isActive(10L)).thenReturn(true);
        when(eventService.isWithinValidationWindow(eq(ticket.getEvent()), any())).thenReturn(true);
        when(ticketRepository.markAsValidatedIfIssued(eq(1L), any())).thenReturn(0);
        mockLockAquisition(true);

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
        mockLockAquisition(true);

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
        mockLockAquisition(true);

        ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

        assertFalse(response.valid());
        assertEquals(ValidationResult.OUTSIDE_WINDOW, response.result());
        verify(historyService).record(eq(1L), eq(10L), eq(ValidationResult.OUTSIDE_WINDOW), any(), eq("gate-1"));
    }

    @Test
    void shouldRejectWhenValidationIsAlreadyInProgress() {
        Ticket ticket = buildTicket(
            1L, 10L, LocalDateTime.now().plusMinutes(30), TicketStatus.ISSUED);
        String token = tokenService.generate(ticket);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        mockLockAquisition(false);

        ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

        assertFalse(response.valid());
        assertEquals(ValidationResult.VALIDATION_IN_PROGRESS, response.result());
        verify(historyService).record(
            eq(1L), eq(10L), eq(ValidationResult.VALIDATION_IN_PROGRESS), any(), eq("gate-1"));
        verify(ticketRepository, never()).markAsValidatedIfIssued(eq(1L), any());
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void shouldRejectTicketFoundInUsedCacheWithoutDatabaseLookup() {
        Ticket ticket = buildTicket(
            1L, 10L, LocalDateTime.now().plusMinutes(30), TicketStatus.ISSUED);
            String token = tokenService.generate(ticket);
            String usedTicketKey = "ticket:used:" + ticket.getUniqueCode();

            when(redisTemplate.hasKey(usedTicketKey)).thenReturn(true);

            ValidationResponse response = validationService.validate(new ValidationRequest(token, "gate-1"));

            assertFalse(response.valid());
            assertEquals(ValidationResult.ALREADY_USED, response.result());
            verify(ticketRepository, never()).findById(1L);
            verify(historyService).record(eq(1L), eq(10L), eq(ValidationResult.ALREADY_USED), any(), eq("gate-1"));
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
