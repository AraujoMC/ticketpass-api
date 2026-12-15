package com.ticketpass.service;

import com.ticketpass.config.TicketPassProperties;
import com.ticketpass.dto.IssueTicketRequest;
import com.ticketpass.dto.TicketResponse;
import com.ticketpass.exception.BusinessRuleException;
import com.ticketpass.model.*;
import com.ticketpass.repository.TicketRepository;
import com.ticketpass.repository.TicketTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for ticket issuance and cancellation in {@link TicketService}.
 */
@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketTypeRepository ticketTypeRepository;

    @Mock
    private EventService eventService;

    @Mock
    private StringRedisTemplate redisTemplate;

    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        TicketPassProperties properties = new TicketPassProperties(
                new TicketPassProperties.Token("test-ticketpass-jwt-secret-key-at-least-32-bytes", 6),
                new TicketPassProperties.Validation(2, 6)
        );
        TokenService tokenService = new TokenService(properties);
        QrCodeService qrCodeService = new QrCodeService();
        ticketService = new TicketService(
                ticketRepository, ticketTypeRepository, eventService, tokenService, qrCodeService, redisTemplate
        );
    }

    @Test
    void shouldIssueTicketSuccessfully() {
        Event event = buildEvent(1L, EventStatus.ACTIVE);
        TicketType tier = buildTicketType(10L, event, 50, 0);

        when(eventService.getOrThrow(1L)).thenReturn(event);
        when(eventService.isActive(1L)).thenReturn(true);
        when(eventService.getAvailableSpots(1L)).thenReturn(50);
        when(ticketTypeRepository.findByIdAndEventId(10L, 1L)).thenReturn(Optional.of(tier));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket saved = inv.getArgument(0);
            saved.setId(99L);
            return saved;
        });

        TicketResponse response = ticketService.issue(
                new IssueTicketRequest(1L, 10L, "Ana Silva", "ana@email.com")
        );

        assertEquals(99L, response.id());
        assertEquals(TicketStatus.ISSUED, response.status());
        assertNotNull(response.uniqueCode());
        assertNotNull(response.token());
        assertEquals(1, tier.getSoldQuantity());
    }

    @Test
    void shouldRejectWhenEventIsSoldOut() {
        Event event = buildEvent(1L, EventStatus.ACTIVE);
        when(eventService.getOrThrow(1L)).thenReturn(event);
        when(eventService.isActive(1L)).thenReturn(true);
        when(eventService.getAvailableSpots(1L)).thenReturn(0);

        assertThrows(BusinessRuleException.class, () ->
                ticketService.issue(new IssueTicketRequest(1L, 10L, "Ana Silva", null)));
    }

    @Test
    void shouldRejectWhenEventIsCancelled() {
        Event event = buildEvent(1L, EventStatus.CANCELLED);
        when(eventService.getOrThrow(1L)).thenReturn(event);
        when(eventService.isActive(1L)).thenReturn(false);

        assertThrows(BusinessRuleException.class, () ->
                ticketService.issue(new IssueTicketRequest(1L, 10L, "Ana Silva", null)));
    }

    @Test
    void shouldRejectDoubleCancellation() {
        Event event = buildEvent(1L, EventStatus.ACTIVE);
        TicketType tier = buildTicketType(10L, event, 50, 1);

        Ticket ticket = new Ticket();
        ticket.setId(5L);
        ticket.setEvent(event);
        ticket.setTicketType(tier);
        ticket.setHolderName("John Doe");
        ticket.setUniqueCode(UUID.randomUUID());
        ticket.setStatus(TicketStatus.ISSUED);

        when(ticketRepository.findById(5L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketResponse cancelled = ticketService.cancel(5L);
        assertEquals(TicketStatus.CANCELLED, cancelled.status());

        assertThrows(BusinessRuleException.class, () -> ticketService.cancel(5L));

        verify(redisTemplate).delete("ticket:used:" + ticket.getUniqueCode());
    }

    private Event buildEvent(Long id, EventStatus status) {
        Event event = new Event();
        event.setId(id);
        event.setTitle("Concert");
        event.setType(EventType.EVENT);
        event.setOrigin("Luanda");
        event.setEventDate(LocalDateTime.now().plusDays(2));
        event.setCapacity(100);
        event.setStatus(status);
        return event;
    }

    private TicketType buildTicketType(Long id, Event event, int total, int sold) {
        TicketType tier = new TicketType();
        tier.setId(id);
        tier.setEvent(event);
        tier.setName("VIP");
        tier.setPrice(new BigDecimal("3000"));
        tier.setTotalQuantity(total);
        tier.setSoldQuantity(sold);
        return tier;
    }
}
