package com.ticketpass.evento;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketpass.comum.GlobalExceptionHandler;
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
 * Testes de camada web (MockMvc) para o {@link EventoController}.
 */
@WebMvcTest(EventoController.class)
@Import(GlobalExceptionHandler.class)
class EventoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EventoService eventoService;

    @Test
    void deveCriarEventoViaPost() throws Exception {
        LocalDateTime data = LocalDateTime.now().plusDays(3);
        EventoRequest request = new EventoRequest(
                "Festival TicketPass", "Show", TipoEvento.EVENTO, "Luanda", null, data, 500
        );
        EventoResponse response = new EventoResponse(
                1L, "Festival TicketPass", "Show", TipoEvento.EVENTO, "Luanda",
                null, data, 500, 500, EstadoEvento.ATIVO, List.of(), LocalDateTime.now()
        );

        when(eventoService.criar(any(EventoRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/eventos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.titulo").value("Festival TicketPass"))
                .andExpect(jsonPath("$.estado").value("ATIVO"));
    }

    @Test
    void deveListarEObterECancelarEvento() throws Exception {
        EventoResponse response = new EventoResponse(
                1L, "Viagem Sul", null, TipoEvento.VIAGEM, "Luanda", "Lubango",
                LocalDateTime.now().plusDays(2), 40, 40, EstadoEvento.ATIVO, List.of(), LocalDateTime.now()
        );

        when(eventoService.listar(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(response)));
        when(eventoService.obterPorId(1L)).thenReturn(response);
        when(eventoService.cancelar(1L)).thenReturn(
                new EventoResponse(1L, "Viagem Sul", null, TipoEvento.VIAGEM, "Luanda", "Lubango",
                        response.dataHora(), 40, 40, EstadoEvento.CANCELADO, List.of(), response.criadoEm())
        );

        mockMvc.perform(get("/api/eventos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].titulo").value("Viagem Sul"));

        mockMvc.perform(get("/api/eventos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destino").value("Lubango"));

        mockMvc.perform(patch("/api/eventos/1/cancelar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));
    }

    @Test
    void deveAdicionarTipoBilhete() throws Exception {
        TipoBilheteRequest request = new TipoBilheteRequest("VIP", new BigDecimal("2500.00"), 50);
        TipoBilheteResponse response = new TipoBilheteResponse(5L, "VIP", new BigDecimal("2500.00"), 50, 0, 50);

        when(eventoService.adicionarTipoBilhete(eq(1L), any(TipoBilheteRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/eventos/1/tipos-bilhete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("VIP"))
                .andExpect(jsonPath("$.disponivel").value(50));
    }
}
