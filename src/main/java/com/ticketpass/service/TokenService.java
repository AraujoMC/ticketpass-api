package com.ticketpass.service;

import com.ticketpass.config.TicketPassProperties;
import com.ticketpass.model.Ticket;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

/**
 * Signs and verifies HS256 JWT tokens for issued tickets.
 * Secret key and expiration margin are read exclusively from configuration.
 */
@Service
public class TokenService {

    private final SecretKey secretKey;
    private final long expirationMarginHours;

    public TokenService(TicketPassProperties properties) {
        byte[] keyBytes = properties.token().secret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("ticketpass.token.secret must be at least 32 bytes for HS256.");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMarginHours = properties.token().expirationMarginHours();
    }

    // Generates a signed JWT containing sub (ticket id), evt (event id), jti (unique code), and exp
    public String generate(Ticket ticket) {
        Instant expiration = ticket.getEvent().getEventDate()
                .plusHours(expirationMarginHours)
                .atZone(ZoneId.systemDefault())
                .toInstant();

        return Jwts.builder()
                .subject(String.valueOf(ticket.getId()))
                .id(ticket.getUniqueCode().toString())
                .claim("evt", ticket.getEvent().getId())
                .issuedAt(new Date())
                .expiration(Date.from(expiration))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    // Verifies token signature and expiration, returning the extracted claims
    public TokenPayload verify(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long ticketId = Long.valueOf(claims.getSubject());
        Long eventId = claims.get("evt", Number.class).longValue();
        UUID uniqueCode = UUID.fromString(claims.getId());

        return new TokenPayload(ticketId, eventId, uniqueCode);
    }

    /**
     * Claims extracted from a verified ticket JWT.
     */
    public record TokenPayload(
            Long ticketId,
            Long eventId,
            UUID uniqueCode
    ) {
    }
}
