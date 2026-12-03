package com.ticketpass.service;

import com.ticketpass.dto.ValidationRequest;
import com.ticketpass.dto.ValidationResponse;
import com.ticketpass.model.Event;
import com.ticketpass.model.Ticket;
import com.ticketpass.model.TicketStatus;
import com.ticketpass.model.ValidationResult;
import com.ticketpass.repository.TicketRepository;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Validates scanned tickets at the gate in strict order:
 * JWT verification -> ticket lookup -> active event & window ->
 * cancelled check -> atomic status transition -> mandatory audit log.
 */
@Service
public class ValidationService {

    private final TokenService tokenService;
    private final TicketRepository ticketRepository;
    private final EventService eventService;
    private final HistoryService historyService;

    public ValidationService(
            TokenService tokenService,
            TicketRepository ticketRepository,
            EventService eventService,
            HistoryService historyService
    ) {
        this.tokenService = tokenService;
        this.ticketRepository = ticketRepository;
        this.eventService = eventService;
        this.historyService = historyService;
    }

    @Transactional
    public ValidationResponse validate(ValidationRequest request) {
        String validator = request.validator().trim();

        // 1. Verify JWT signature and expiration
        TokenService.TokenPayload payload;
        try {
            payload = tokenService.verify(request.token());
        } catch (JwtException | IllegalArgumentException ex) {
            return reject(null, null, ValidationResult.INVALID,
                    "Invalid or expired token.", validator);
        }

        // 2. Load ticket and verify that the embedded jti matches uniqueCode
        Optional<Ticket> ticketOpt = ticketRepository.findById(payload.ticketId());
        if (ticketOpt.isEmpty() || !ticketOpt.get().getUniqueCode().equals(payload.uniqueCode())) {
            return reject(null, null, ValidationResult.NOT_FOUND,
                    "Ticket not found for the provided token.", validator);
        }

        Ticket ticket = ticketOpt.get();
        Event event = ticket.getEvent();
        Long ticketId = ticket.getId();
        Long eventId = event.getId();

        // 3. Ensure event is active and within the configured gate validation window
        if (!eventService.isActive(eventId)) {
            return reject(ticketId, eventId, ValidationResult.EVENT_INACTIVE,
                    "Event is not active.", validator);
        }

        LocalDateTime now = LocalDateTime.now();
        if (!eventService.isWithinValidationWindow(event, now)) {
            return reject(ticketId, eventId, ValidationResult.OUTSIDE_WINDOW,
                    "Outside the event validation window.", validator);
        }

        // 4. Reject cancelled tickets explicitly
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            return reject(ticketId, eventId, ValidationResult.CANCELLED,
                    "This ticket has been cancelled.", validator);
        }

        // Read holder and tier before the atomic update clears the persistence context
        String holderName = ticket.getHolderName();
        String ticketTypeName = ticket.getTicketType().getName();

        // 5. Atomically transition ISSUED -> VALIDATED to prevent double entry
        int updatedRows = ticketRepository.markAsValidatedIfIssued(ticketId, now);
        if (updatedRows == 0) {
            return reject(ticketId, eventId, ValidationResult.ALREADY_USED,
                    "This ticket has already been used.", validator);
        }

        // 6. Record successful check-in and return clear gate approval
        historyService.record(ticketId, eventId, ValidationResult.SUCCESS,
                "Entry granted.", validator);

        return ValidationResponse.accepted(holderName, ticketTypeName);
    }

    private ValidationResponse reject(
            Long ticketId,
            Long eventId,
            ValidationResult result,
            String reason,
            String validator
    ) {
        historyService.record(ticketId, eventId, result, reason, validator);
        return ValidationResponse.rejected(result, reason);
    }
}
