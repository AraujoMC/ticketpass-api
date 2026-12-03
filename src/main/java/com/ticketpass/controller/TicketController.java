package com.ticketpass.controller;

import com.ticketpass.dto.CompleteTicketResponse;
import com.ticketpass.dto.IssueTicketRequest;
import com.ticketpass.dto.TicketResponse;
import com.ticketpass.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoints for issuing, querying, cancelling, and exporting QR Codes for tickets.
 */
@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Tickets", description = "Ticket issuance, lookup, cancellation, and QR Code generation")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @Operation(summary = "Issue a new ticket with a signed JWT token")
    public ResponseEntity<TicketResponse> issue(@Valid @RequestBody IssueTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.issue(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get ticket details by ID")
    public ResponseEntity<TicketResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.getById(id));
    }

    @GetMapping("/{id}/full")
    @Operation(summary = "Get full ticket payload including Base64 QR Code")
    public ResponseEntity<CompleteTicketResponse> getFull(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.getComplete(id));
    }

    @GetMapping(value = "/{id}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "Download the ticket QR Code as a 300x300 PNG image")
    public ResponseEntity<byte[]> getQrCode(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(ticketService.generateQrCode(id));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel an issued ticket")
    public ResponseEntity<TicketResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.cancel(id));
    }
}
