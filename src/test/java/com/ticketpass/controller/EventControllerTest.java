package com.ticketpass.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketpass.dto.EventRequest;
import com.ticketpass.dto.EventResponse;
import com.ticketpass.dto.TicketTypeRequest;
import com.ticketpass.dto.TicketTypeResponse;
import com.ticketpass.exception.GlobalExceptionHandler;
import com.ticketpass.model.EventStatus;
import com.ticketpass.model.EventType;
import com.ticketpass.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web layer tests (MockMvc) for {@link EventController}.
 */
@WebMvcTest(EventController.class)
@Import(GlobalExceptionHandler.class)
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EventService eventService;

    @Test
    void shouldCreateEventViaPost() throws Exception {
        LocalDateTime date = LocalDateTime.now().plusDays(3);
        EventRequest request = new EventRequest(
                "TicketPass Festival", "Live show", EventType.EVENT, "Luanda", null, date, 500
        );
        EventResponse response = new EventResponse(
                1L, "TicketPass Festival", "Live show", EventType.EVENT, "Luanda",
                null, date, 500, 500, EventStatus.ACTIVE, List.of(), LocalDateTime.now()
        );

        when(eventService.create(any(EventRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("TicketPass Festival"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldListGetAndCancelEvent() throws Exception {
        LocalDateTime date = LocalDateTime.now().plusDays(2);
        EventResponse active = new EventResponse(
                1L, "South Express", null, EventType.TRIP, "Luanda", "Lubango",
                date, 40, 40, EventStatus.ACTIVE, List.of(), LocalDateTime.now()
        );
        EventResponse cancelled = new EventResponse(
                1L, "South Express", null, EventType.TRIP, "Luanda", "Lubango",
                date, 40, 40, EventStatus.CANCELLED, List.of(), active.createdAt()
        );

        when(eventService.list(any(), any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(active)));
        when(eventService.getById(1L)).thenReturn(active);
        when(eventService.cancel(1L)).thenReturn(cancelled);

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("South Express"));

        mockMvc.perform(get("/api/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destination").value("Lubango"));

        mockMvc.perform(patch("/api/events/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void shouldAddTicketType() throws Exception {
        TicketTypeRequest request = new TicketTypeRequest("VIP", new BigDecimal("2500.00"), 50);
        TicketTypeResponse response = new TicketTypeResponse(5L, "VIP", new BigDecimal("2500.00"), 50, 0, 50);

        when(eventService.addTicketType(eq(1L), any(TicketTypeRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/events/1/ticket-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("VIP"))
                .andExpect(jsonPath("$.availableQuantity").value(50));
    }
}
