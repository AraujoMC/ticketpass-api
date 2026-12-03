package com.ticketpass;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ticketpass.dto.EventRequest;
import com.ticketpass.dto.IssueTicketRequest;
import com.ticketpass.dto.TicketTypeRequest;
import com.ticketpass.dto.ValidationRequest;
import com.ticketpass.model.EventType;
import com.ticketpass.model.ValidationHistory;
import com.ticketpass.model.ValidationResult;
import com.ticketpass.repository.ValidationHistoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration test for the MVP (Phases 0-3):
 * create event -> add ticket type -> issue ticket -> generate QR ->
 * validate (SUCCESS) -> validate again (ALREADY_USED).
 */
@SpringBootTest
@AutoConfigureMockMvc
class MvpFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ValidationHistoryRepository historyRepository;

    @Test
    void shouldExecuteFullMvpFlow() throws Exception {
        // 1. Create an event inside the active validation window (30 minutes from now)
        EventRequest eventRequest = new EventRequest(
                "MVP Conference",
                "End-to-end demo",
                EventType.EVENT,
                "Convention Center",
                null,
                LocalDateTime.now().plusMinutes(30),
                100
        );

        MvcResult eventResult = mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(eventRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long eventId = objectMapper.readTree(eventResult.getResponse().getContentAsString()).get("id").asLong();

        // 2. Add a VIP ticket tier
        TicketTypeRequest tierRequest = new TicketTypeRequest("VIP", new BigDecimal("5000.00"), 20);
        MvcResult tierResult = mockMvc.perform(post("/api/events/" + eventId + "/ticket-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tierRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long ticketTypeId = objectMapper.readTree(tierResult.getResponse().getContentAsString()).get("id").asLong();

        // 3. Issue a ticket
        IssueTicketRequest issueRequest = new IssueTicketRequest(
                eventId, ticketTypeId, "Carlos Mendes", "carlos@ticketpass.ao"
        );
        MvcResult ticketResult = mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(issueRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ISSUED"))
                .andReturn();

        JsonNode ticketJson = objectMapper.readTree(ticketResult.getResponse().getContentAsString());
        Long ticketId = ticketJson.get("id").asLong();

        // 4. Download the QR Code PNG and decode the JWT using ZXing
        MvcResult qrResult = mockMvc.perform(get("/api/tickets/" + ticketId + "/qrcode"))
                .andExpect(status().isOk())
                .andReturn();

        BufferedImage qrImage = ImageIO.read(new ByteArrayInputStream(qrResult.getResponse().getContentAsByteArray()));
        String decodedToken = new MultiFormatReader()
                .decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(qrImage))))
                .getText();

        // 5. First scan succeeds
        mockMvc.perform(post("/api/validations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ValidationRequest(decodedToken, "main-gate"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.result").value("SUCCESS"))
                .andExpect(jsonPath("$.holder").value("Carlos Mendes"))
                .andExpect(jsonPath("$.ticketType").value("VIP"));

        // 6. Second scan with the same token is rejected as ALREADY_USED
        mockMvc.perform(post("/api/validations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ValidationRequest(decodedToken, "main-gate"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.result").value("ALREADY_USED"));

        // 7. Confirm both validation attempts are persisted in the audit history
        List<ValidationHistory> history = historyRepository.findByEventIdOrderByValidatedAtDesc(eventId);
        assertEquals(2, history.size());
        assertEquals(ValidationResult.ALREADY_USED, history.get(0).getResult());
        assertEquals(ValidationResult.SUCCESS, history.get(1).getResult());
    }
}
