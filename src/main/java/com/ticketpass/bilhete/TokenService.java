package com.ticketpass.bilhete;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

/**
 * Serviço responsável por assinar e validar tokens JWT (HS256) dos bilhetes.
 * A chave secreta vem sempre da configuração (application.yml / variável de ambiente).
 */
@Service
public class TokenService {

    private final SecretKey chaveSecreta;
    private final long margemExpiracaoHoras;

    public TokenService(
            @Value("${ticketpass.token.secret}") String segredo,
            @Value("${ticketpass.token.margem-expiracao-horas:6}") long margemExpiracaoHoras
    ) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("ticketpass.token.secret deve ter pelo menos 32 bytes para HS256.");
        }
        this.chaveSecreta = Keys.hmacShaKeyFor(bytes);
        this.margemExpiracaoHoras = margemExpiracaoHoras;
    }

    // Gera um token JWT assinado para o bilhete com os claims: sub, evt, jti e exp
    public String gerar(Bilhete bilhete) {
        Instant expiracao = bilhete.getEvento().getDataHora()
                .plusHours(margemExpiracaoHoras)
                .atZone(ZoneId.systemDefault())
                .toInstant();

        return Jwts.builder()
                .subject(String.valueOf(bilhete.getId()))
                .id(bilhete.getCodigoUnico().toString())
                .claim("evt", bilhete.getEvento().getId())
                .issuedAt(new Date())
                .expiration(Date.from(expiracao))
                .signWith(chaveSecreta, Jwts.SIG.HS256)
                .compact();
    }

    // Valida assinatura e expiração do token e extrai os dados essenciais
    public TokenPayload validar(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(chaveSecreta)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long bilheteId = Long.valueOf(claims.getSubject());
        Long eventoId = claims.get("evt", Number.class).longValue();
        UUID codigoUnico = UUID.fromString(claims.getId());

        return new TokenPayload(bilheteId, eventoId, codigoUnico);
    }

    /**
     * Dados extraídos de um token JWT válido.
     */
    public record TokenPayload(
            Long bilheteId,
            Long eventoId,
            UUID codigoUnico
    ) {
    }
}
