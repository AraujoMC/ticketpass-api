package com.ticketpass.service;

import com.ticketpass.dto.CompleteTicketResponse;
import com.ticketpass.dto.IssueTicketRequest;
import com.ticketpass.dto.TicketResponse;
import com.ticketpass.exception.BusinessRuleException;
import com.ticketpass.exception.ResourceNotFoundException;
import com.ticketpass.model.Event;
import com.ticketpass.model.Ticket;
import com.ticketpass.model.TicketStatus;
import com.ticketpass.model.TicketType;
import com.ticketpass.repository.TicketRepository;
import com.ticketpass.repository.TicketTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.UUID;

/**
 * Handles ticket issuance, retrieval, QR Code export, and cancellation.
 */
@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final EventService eventService;
    private final TokenService tokenService;
    private final QrCodeService qrCodeService;
    private final StringRedisTemplate redisTemplate;

    public TicketService(
            TicketRepository ticketRepository,
            TicketTypeRepository ticketTypeRepository,
            EventService eventService,
            TokenService tokenService,
            QrCodeService qrCodeService,
            StringRedisTemplate redisTemplate
    ) {
        this.ticketRepository = ticketRepository;
        this.ticketTypeRepository = ticketTypeRepository;
        this.eventService = eventService;
        this.tokenService = tokenService;
        this.qrCodeService = qrCodeService;
        this.redisTemplate = redisTemplate;
    }

    // Issues a ticket after verifying active event, open capacity, tier ownership, and stock
    @Transactional
    public TicketResponse issue(IssueTicketRequest request) {
        Event event = eventService.getOrThrow(request.eventId());

        if (!eventService.isActive(event.getId())) {
            throw new BusinessRuleException("Cannot issue tickets for an inactive event.");
        }
        if (eventService.getAvailableSpots(event.getId()) <= 0) {
            throw new BusinessRuleException("Event is sold out.");
        }

        TicketType ticketType = ticketTypeRepository
                .findByIdAndEventId(request.ticketTypeId(), event.getId())
                .orElseThrow(() -> new BusinessRuleException("Ticket type does not belong to this event."));

        if (ticketType.getAvailableQuantity() <= 0) {
            throw new BusinessRuleException("No stock left for ticket type '" + ticketType.getName() + "'.");
        }

        // Reserve one unit in the selected ticket tier
        ticketType.setSoldQuantity(ticketType.getSoldQuantity() + 1);
        ticketTypeRepository.save(ticketType);

        Ticket ticket = new Ticket();
        ticket.setEvent(event);
        ticket.setTicketType(ticketType);
        ticket.setHolderName(request.holderName().trim());
        ticket.setHolderContact(request.holderContact());
        ticket.setUniqueCode(UUID.randomUUID());
        ticket.setStatus(TicketStatus.ISSUED);

        Ticket saved = ticketRepository.save(ticket);
        String token = tokenService.generate(saved);
        return TicketResponse.from(saved, token);
    }

    // Returns ticket details and its signed JWT token
    @Transactional(readOnly = true)
    public TicketResponse getById(Long id) {
        Ticket ticket = getOrThrow(id);
        return TicketResponse.from(ticket, tokenService.generate(ticket));
    }

    // Returns full ticket payload plus a Base64-encoded QR Code
    @Transactional(readOnly = true)
    public CompleteTicketResponse getComplete(Long id) {
        Ticket ticket = getOrThrow(id);
        String token = tokenService.generate(ticket);
        return new CompleteTicketResponse(TicketResponse.from(ticket, token), qrCodeService.generateBase64(token));
    }

    // Generates the PNG QR Code image for an active ticket
    @Transactional(readOnly = true)
    public byte[] generateQrCode(Long id) {
        Ticket ticket = getOrThrow(id);
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new BusinessRuleException("Cannot generate QR Code for a cancelled ticket.");
        }
        return qrCodeService.generatePng(tokenService.generate(ticket));
    }

    // Cancels an issued ticket and releases its spot back to the ticket tier
    @Transactional
    public TicketResponse cancel(Long id) {
        Ticket ticket = getOrThrow(id);

        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new BusinessRuleException("Ticket is already cancelled.");
        }
        if (ticket.getStatus() == TicketStatus.VALIDATED) {
            throw new BusinessRuleException("A validated ticket cannot be cancelled.");
        }

        ticket.setStatus(TicketStatus.CANCELLED);

        TicketType ticketType = ticket.getTicketType();
        if (ticketType.getSoldQuantity() > 0) {
            ticketType.setSoldQuantity(ticketType.getSoldQuantity() - 1);
            ticketTypeRepository.save(ticketType);
        }

        Ticket saved = ticketRepository.save(ticket);
        redisTemplate.delete("ticket:used:" + saved.getUniqueCode());
        return TicketResponse.from(saved, null);
    }

    private Ticket getOrThrow(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
    }
}
