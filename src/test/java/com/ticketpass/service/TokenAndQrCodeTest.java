package com.ticketpass.service;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ticketpass.config.TicketPassProperties;
import com.ticketpass.model.Event;
import com.ticketpass.model.Ticket;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 2: JWT signing/verification and ZXing QR Code generation/decoding.
 */
class TokenAndQrCodeTest {

    private TokenService tokenService;
    private QrCodeService qrCodeService;

    @BeforeEach
    void setUp() {
        TicketPassProperties properties = new TicketPassProperties(
                new TicketPassProperties.Token("test-ticketpass-jwt-secret-key-at-least-32-bytes", 6),
                new TicketPassProperties.Validation(2, 6)
        );
        tokenService = new TokenService(properties);
        qrCodeService = new QrCodeService();
    }

    @Test
    void shouldSignAndVerifyValidToken() {
        Ticket ticket = buildTicket(15L, 3L, LocalDateTime.now().plusDays(1));

        String token = tokenService.generate(ticket);
        TokenService.TokenPayload payload = tokenService.verify(token);

        assertEquals(15L, payload.ticketId());
        assertEquals(3L, payload.eventId());
        assertEquals(ticket.getUniqueCode(), payload.uniqueCode());
    }

    @Test
    void shouldRejectTamperedToken() {
        Ticket ticket = buildTicket(15L, 3L, LocalDateTime.now().plusDays(1));
        String token = tokenService.generate(ticket);

        String tampered = token.substring(0, token.length() - 1)
                + (token.endsWith("a") ? "b" : "a");

        assertThrows(JwtException.class, () -> tokenService.verify(tampered));
    }

    @Test
    void shouldRejectExpiredToken() {
        Ticket ticket = buildTicket(15L, 3L, LocalDateTime.now().minusDays(2));
        String expiredToken = tokenService.generate(ticket);

        assertThrows(ExpiredJwtException.class, () -> tokenService.verify(expiredToken));
    }

    @Test
    void shouldDecodeQrCodeBackToOriginalToken() throws Exception {
        Ticket ticket = buildTicket(42L, 7L, LocalDateTime.now().plusDays(3));
        String originalToken = tokenService.generate(ticket);

        byte[] png = qrCodeService.generatePng(originalToken);
        assertTrue(png.length > 0);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        Result decoded = new MultiFormatReader().decode(bitmap);

        assertEquals(originalToken, decoded.getText());
    }

    private Ticket buildTicket(Long ticketId, Long eventId, LocalDateTime eventDate) {
        Event event = new Event();
        event.setId(eventId);
        event.setEventDate(eventDate);

        Ticket ticket = new Ticket();
        ticket.setId(ticketId);
        ticket.setEvent(event);
        ticket.setUniqueCode(UUID.randomUUID());
        return ticket;
    }
}
