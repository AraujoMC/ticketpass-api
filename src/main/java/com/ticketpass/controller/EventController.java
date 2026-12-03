package com.ticketpass.controller;

import com.ticketpass.dto.EventRequest;
import com.ticketpass.dto.EventResponse;
import com.ticketpass.dto.TicketTypeRequest;
import com.ticketpass.dto.TicketTypeResponse;
import com.ticketpass.model.EventStatus;
import com.ticketpass.model.EventType;
import com.ticketpass.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for managing events, trips, and ticket tiers.
 */
@RestController
@RequestMapping("/api/events")
@Tag(name = "Events", description = "Event and trip management plus ticket tiers")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @Operation(summary = "Create a new event or trip")
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.create(request));
    }

    @GetMapping
    @Operation(summary = "List events with pagination and optional filters")
    public ResponseEntity<Page<EventResponse>> list(
            @RequestParam(required = false) EventType type,
            @RequestParam(required = false) EventStatus status,
            @PageableDefault(size = 20, sort = "eventDate") Pageable pageable
    ) {
        return ResponseEntity.ok(eventService.list(type, status, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get event details by ID")
    public ResponseEntity<EventResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an active event")
    public ResponseEntity<EventResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request
    ) {
        return ResponseEntity.ok(eventService.update(id, request));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel an active event")
    public ResponseEntity<EventResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.cancel(id));
    }

    @PostMapping("/{id}/ticket-types")
    @Operation(summary = "Add a ticket tier to an event")
    public ResponseEntity<TicketTypeResponse> addTicketType(
            @PathVariable Long id,
            @Valid @RequestBody TicketTypeRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(eventService.addTicketType(id, request));
    }

    @GetMapping("/{id}/ticket-types")
    @Operation(summary = "List ticket tiers for an event")
    public ResponseEntity<List<TicketTypeResponse>> listTicketTypes(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.listTicketTypes(id));
    }
}
